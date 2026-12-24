//! Add-on Rust murni untuk fitur Pengunduh Video Diqot.
//!
//! Add-on ini diunduh terpisah oleh aplikasi (seperti model add-on AbsentMotion, tetapi
//! seluruh mesinnya Rust: tanpa Python/yt-dlp). Isi:
//! - `probe`: resolve link YouTube/TikTok/Instagram/X/Reddit menjadi metadata + daftar format.
//! - `download`: unduh format terpilih (progresif, video-only, audio-only, atau pasangan
//!   video+audio terpisah) ke berkas sementara yang nanti digabung/dipublikasikan host.
//!
//! ABI C yang diekspor dipanggil host lewat `dlopen`:
//! - [`diqot_addon_version`]
//! - [`diqot_addon_probe`]
//! - [`diqot_addon_download`]
//! - [`diqot_addon_free`]
//!
//! Semua respons berupa string JSON: `{"ok":true,"data":...}` atau `{"ok":false,"error":"..."}`.

use std::ffi::{c_char, c_void, CStr, CString};
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{Arc, OnceLock};
use std::time::Duration;

use serde::{Deserialize, Serialize};
use ytdown::{Container, Format, FormatKind, MediaInfo, VideoInfo, Ytdown};

mod custom;

/// Versi ABI/protokol add-on. Dinaikkan bila skema JSON berubah tidak kompatibel.
pub const ADDON_ABI_VERSION: u32 = 1;

/// Callback progres dari host. `done`/`total` dalam byte; kembalikan bukan-nol untuk batal.
pub type ProgressCallback = Option<unsafe extern "C" fn(done: u64, total: u64, user_data: *mut c_void) -> i32>;

fn runtime() -> Result<&'static tokio::runtime::Runtime, String> {
    static RUNTIME: OnceLock<tokio::runtime::Runtime> = OnceLock::new();
    if let Some(rt) = RUNTIME.get() {
        return Ok(rt);
    }
    let created = tokio::runtime::Builder::new_multi_thread()
        .worker_threads(2)
        .enable_all()
        .build()
        .map_err(|e| format!("runtime tokio gagal dibuat: {e}"))?;
    let _ = RUNTIME.set(created);
    RUNTIME.get().ok_or_else(|| "runtime tokio tidak tersedia".to_string())
}

fn client() -> Result<Ytdown, String> {
    Ytdown::builder()
        .build()
        .map_err(|e| format!("klien HTTP gagal dibuat: {e}"))
}

#[derive(Debug, Serialize)]
pub(crate) struct ProbeData {
    pub(crate) url: String,
    pub(crate) title: String,
    pub(crate) site: String,
    pub(crate) kind: String,
    #[serde(rename = "durationSeconds")]
    pub(crate) duration_seconds: f64,
    pub(crate) thumbnails: Vec<String>,
    pub(crate) items: Vec<ProbeItem>,
}

#[derive(Debug, Serialize)]
pub(crate) struct ProbeItem {
    pub(crate) title: String,
    #[serde(rename = "durationSeconds")]
    pub(crate) duration_seconds: f64,
    pub(crate) thumbnails: Vec<String>,
    pub(crate) formats: Vec<ProbeFormat>,
    pub(crate) pictures: Vec<Vec<String>>,
}

#[derive(Debug, Serialize)]
pub(crate) struct ProbeFormat {
    pub(crate) id: String,
    pub(crate) kind: String,
    pub(crate) container: String,
    #[serde(rename = "mimeType", skip_serializing_if = "Option::is_none")]
    pub(crate) mime_type: Option<String>,
    #[serde(rename = "vcodec", skip_serializing_if = "Option::is_none")]
    pub(crate) vcodec: Option<String>,
    #[serde(rename = "acodec", skip_serializing_if = "Option::is_none")]
    pub(crate) acodec: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub(crate) width: Option<u32>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub(crate) height: Option<u32>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub(crate) fps: Option<f64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub(crate) kbps: Option<f64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub(crate) abr: Option<f64>,
    #[serde(rename = "sizeBytes", skip_serializing_if = "Option::is_none")]
    pub(crate) size_bytes: Option<u64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub(crate) channels: Option<u8>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub(crate) itag: Option<u32>,
}

#[derive(Debug, Deserialize)]
pub(crate) struct DownloadRequest {
    pub(crate) url: String,
    #[serde(default = "default_mode")]
    pub(crate) mode: String,
    #[serde(rename = "formatIds")]
    pub(crate) format_ids: Vec<String>,
}

fn default_mode() -> String {
    "both".to_string()
}

#[derive(Debug, Serialize)]
pub(crate) struct DownloadPart {
    pub(crate) path: String,
    pub(crate) kind: String,
    pub(crate) container: String,
    #[serde(rename = "mimeType")]
    pub(crate) mime_type: String,
    #[serde(rename = "sizeBytes")]
    pub(crate) size_bytes: u64,
}

#[derive(Debug, Serialize)]
pub(crate) struct DownloadData {
    pub(crate) title: String,
    #[serde(rename = "suggestedName")]
    pub(crate) suggested_name: String,
    pub(crate) mode: String,
    pub(crate) parts: Vec<DownloadPart>,
    /// Container akhir yang disarankan untuk hasil gabungan (`mp4` atau `webm`).
    pub(crate) container: String,
    #[serde(rename = "needsMerge")]
    pub(crate) needs_merge: bool,
}

pub(crate) fn ok_json<T: Serialize>(data: T) -> String {
    serde_json::json!({ "ok": true, "data": data }).to_string()
}

pub(crate) fn err_json(message: &str) -> String {
    serde_json::json!({ "ok": false, "error": message }).to_string()
}

pub(crate) fn cancelled_json() -> String {
    serde_json::json!({ "ok": false, "cancelled": true, "error": "Dibatalkan." }).to_string()
}

fn site_for_url(url: &str) -> (&'static str, &'static str) {
    let lower = url.to_ascii_lowercase();
    let host = lower
        .split_once("://")
        .map(|(_, rest)| rest)
        .unwrap_or(&lower)
        .split('/')
        .next()
        .unwrap_or("")
        .trim_start_matches("www.");
    if host == "youtu.be" || host.ends_with("youtube.com") || host.ends_with("youtube-nocookie.com") || host == "music.youtube.com" {
        return ("YouTube", "video");
    }
    if host.ends_with("tiktok.com") {
        return ("TikTok", "video");
    }
    if host.ends_with("instagram.com") || host.ends_with("instagr.am") {
        return ("Instagram", "video");
    }
    if host == "x.com" || host.ends_with("twitter.com") {
        return ("X", "video");
    }
    if host.ends_with("reddit.com") || host == "redd.it" || host.ends_with("v.redd.it") {
        return ("Reddit", "video");
    }
    if host.ends_with("vimeo.com") {
        return ("Vimeo", "video");
    }
    if host.ends_with("twitch.tv") {
        return ("Twitch", "video");
    }
    ("Video", "video")
}

/// URL yang ditangani mesin `tafas` (Vimeo, Twitch) alih-alih `ytdown`.
fn is_tafas_url(url: &str) -> bool {
    matches!(tafas::site(url.trim()), Some(tafas::Site::Vimeo) | Some(tafas::Site::Twitch))
}

fn tafas_container_name(container: tafas::model::Container) -> &'static str {
    match container {
        tafas::model::Container::Mp4 | tafas::model::Container::Hls | tafas::model::Container::Ts => "mp4",
        tafas::model::Container::Webm => "webm",
        tafas::model::Container::Mp3 => "mp3",
        tafas::model::Container::Jpeg => "jpg",
        _ => "bin",
    }
}

fn tafas_probe_format(format: &tafas::Format, index: usize) -> Option<ProbeFormat> {
    if format.url.is_none() {
        return None;
    }
    let kind = match format.kind {
        tafas::model::StreamKind::Muxed => "progressive",
        tafas::model::StreamKind::Video => "video",
        tafas::model::StreamKind::Audio => "audio",
    };
    let container = tafas_container_name(format.container).to_string();
    let codec_text = format.codec.to_ascii_lowercase();
    let is_video_codec = codec_text.starts_with("avc")
        || codec_text.starts_with("hev")
        || codec_text.starts_with("hvc")
        || codec_text.starts_with("h264")
        || codec_text.starts_with("h265")
        || codec_text.starts_with("av01")
        || codec_text.starts_with("vp8")
        || codec_text.starts_with("vp9")
        || codec_text.starts_with("vp09");
    let is_audio_codec = codec_text.starts_with("mp4a")
        || codec_text.starts_with("aac")
        || codec_text.starts_with("opus")
        || codec_text.starts_with("vorbis")
        || codec_text.starts_with("mp3");
    let vcodec = if is_video_codec { Some(format.codec.clone()) } else { None };
    let acodec = if is_audio_codec { Some(format.codec.clone()) } else { None };
    let id = if format.id.trim().is_empty() {
        format!("idx:{index}")
    } else {
        format.id.clone()
    };
    Some(ProbeFormat {
        id,
        kind: kind.to_string(),
        container,
        mime_type: None,
        vcodec,
        acodec,
        width: Some(format.width).filter(|w| *w > 0),
        height: Some(format.height).filter(|h| *h > 0),
        fps: if format.fps > 0 { Some(format.fps as f64) } else { None },
        kbps: if format.bitrate > 0 { Some(format.bitrate as f64 / 1000.0) } else { None },
        abr: if kind == "audio" && format.bitrate > 0 {
            Some(format.bitrate as f64 / 1000.0)
        } else {
            None
        },
        size_bytes: format.bytes.filter(|b| *b > 0),
        channels: None,
        itag: None,
    })
}

fn probe_tafas(url: &str) -> String {
    match tafas::inspect(url) {
        Ok(media) => {
            let (site, _) = site_for_url(url);
            let site_name = match media.site {
                tafas::Site::Vimeo => "Vimeo",
                tafas::Site::Twitch => "Twitch",
                _ => site,
            };
            let thumbnails: Vec<String> = media
                .thumbnail
                .as_ref()
                .map(|image| image.url.clone())
                .into_iter()
                .filter(|url| !url.trim().is_empty())
                .collect();
            let formats: Vec<ProbeFormat> = media
                .formats
                .iter()
                .enumerate()
                .filter_map(|(index, format)| tafas_probe_format(format, index))
                .collect();
            if formats.is_empty() {
                return err_json("Tidak ada yang bisa diunduh dari link ini.");
            }
            let duration = media.duration.unwrap_or(0) as f64;
            let title = media.title.trim().to_string();
            let item = ProbeItem {
                title: title.clone(),
                duration_seconds: duration,
                thumbnails: thumbnails.clone(),
                formats,
                pictures: Vec::new(),
            };
            let data = ProbeData {
                url: url.to_string(),
                title,
                site: site_name.to_string(),
                kind: "video".to_string(),
                duration_seconds: duration,
                thumbnails,
                items: vec![item],
            };
            ok_json(data)
        }
        Err(error) => err_json(&humanize_error(&format!("{error}"))),
    }
}

fn container_name(container: &Option<Container>) -> &'static str {
    match container {
        Some(Container::Mp4) => "mp4",
        Some(Container::WebM) => "webm",
        Some(Container::M4a) => "m4a",
        Some(Container::Weba) => "weba",
        Some(Container::Other(_)) => "other",
        _ => "other",
    }
}

fn format_kind(format: &Format) -> &'static str {
    match format.kind() {
        FormatKind::Progressive => "progressive",
        FormatKind::VideoOnly => "video",
        FormatKind::AudioOnly => "audio",
        _ => "unknown",
    }
}

fn format_id(format: &Format, index: usize) -> String {
    match format.itag {
        Some(itag) => format!("itag:{itag}"),
        None => format!("idx:{index}"),
    }
}

fn thumbnail_urls(video: &VideoInfo) -> Vec<String> {
    let mut items: Vec<&ytdown::Thumbnail> = video.thumbnails.iter().collect();
    items.sort_by_key(|thumb| {
        let width = thumb.width.unwrap_or(0) as u64;
        let height = thumb.height.unwrap_or(0) as u64;
        std::cmp::Reverse(width.saturating_mul(height))
    });
    let mut result = Vec::new();
    for thumb in items {
        let url = thumb.url.trim().to_string();
        if !url.is_empty() && !result.contains(&url) {
            result.push(url);
        }
        if result.len() >= 5 {
            break;
        }
    }
    result
}

fn probe_format(format: &Format, index: usize) -> Option<ProbeFormat> {
    let kind = format_kind(format);
    if kind == "unknown" {
        return None;
    }
    let container = container_name(&format.container).to_string();
    let video = format.video.as_ref();
    let audio = format.audio.as_ref();
    let is_audio_only = kind == "audio";
    Some(ProbeFormat {
        id: format_id(format, index),
        kind: kind.to_string(),
        container,
        mime_type: format.mime_type.clone(),
        vcodec: video.map(|v| v.codec.clone()),
        acodec: audio.map(|a| a.codec.clone()),
        width: video.and_then(|v| v.width),
        height: video.and_then(|v| v.height),
        fps: video.and_then(|v| v.fps),
        kbps: format.bitrate.map(|bps| bps as f64 / 1000.0),
        abr: if is_audio_only {
            audio.and_then(|a| a.bitrate).map(|bps| bps as f64 / 1000.0)
        } else {
            None
        },
        size_bytes: format.filesize.filter(|size| *size > 0),
        channels: audio.and_then(|a| a.channels),
        itag: format.itag,
    })
}

fn describe_video(url: &str, video: &VideoInfo) -> ProbeData {
    let (site, kind) = site_for_url(url);
    let duration = video.duration.map(|d| d.as_secs_f64()).unwrap_or(0.0);
    let thumbnails = thumbnail_urls(video);
    let formats = video
        .formats
        .iter()
        .enumerate()
        .filter_map(|(i, f)| probe_format(f, i))
        .collect::<Vec<_>>();
    let item = ProbeItem {
        title: video.title.clone(),
        duration_seconds: duration,
        thumbnails: thumbnails.clone(),
        formats,
        pictures: Vec::new(),
    };
    ProbeData {
        url: url.to_string(),
        title: video.title.clone(),
        site: site.to_string(),
        kind: kind.to_string(),
        duration_seconds: duration,
        thumbnails,
        items: vec![item],
    }
}

/// Inti probe: resolve URL menjadi JSON LinkInfo.
pub fn probe_json(url: &str) -> String {
    let url = url.trim();
    if url.is_empty() {
        return err_json("Link kosong.");
    }
    if let Some(custom_json) = custom::probe(url) {
        return custom_json;
    }
    if is_tafas_url(url) {
        return probe_tafas(url);
    }
    let rt = match runtime() {
        Ok(rt) => rt,
        Err(e) => return err_json(&e),
    };
    let yt = match client() {
        Ok(yt) => yt,
        Err(e) => return err_json(&e),
    };
    match rt.block_on(yt.resolve(url)) {
        Ok(MediaInfo::Single(video)) => ok_json(describe_video(url, &video)),
        Ok(MediaInfo::Collection(_)) => {
            err_json("Playlist tidak bisa diunduh. Buka satu video dan salin link-nya.")
        }
        Err(e) => err_json(&humanize_error(&format!("{e:?}"))),
    }
}

pub(crate) fn humanize_error(raw: &str) -> String {
    let text = raw.to_ascii_lowercase();
    let message = if text.contains("unsupported") {
        "Link ini tidak bisa diunduh.".to_string()
    } else if text.contains("not a bot") || text.contains("429") {
        "YouTube meminta konfirmasi bukan bot. Ini sering terjadi di VPN: matikan atau coba lagi nanti.".to_string()
    } else if text.contains("sign in") || text.contains("login") || text.contains("log in") || text.contains("authentication") || text.contains("cookies") || text.contains("age-restricted") || text.contains("confirm your age") {
        "Postingan ini butuh akun yang sudah masuk, jadi tidak bisa diunduh.".to_string()
    } else if text.contains("private") {
        "Video ini bersifat privat.".to_string()
    } else if text.contains("unavailable") || text.contains("removed") || text.contains("not found") || text.contains("404") || text.contains("does not exist") || text.contains("has been deleted") {
        "Video ini sudah tidak tersedia.".to_string()
    } else if text.contains("no video") || text.contains("no media") || text.contains("nothing to download") {
        "Tidak ada yang bisa diunduh dari link ini.".to_string()
    } else if text.contains("timed out") || text.contains("connect") || text.contains("network") || text.contains("dns") {
        "Situs tidak bisa dihubungi. Periksa koneksi.".to_string()
    } else if text.contains("403") || text.contains("blocked") || text.contains("rate") || text.contains("tls fingerprint") || text.contains("impersonat") {
        "Situs memblokir unduhan. Coba lagi nanti.".to_string()
    } else {
        "Link ini tidak bisa diunduh.".to_string()
    };
    message
}

fn select_format<'a>(video: &'a VideoInfo, id: &str) -> Result<&'a Format, String> {
    if let Some(itag_text) = id.strip_prefix("itag:") {
        if let Ok(itag) = itag_text.parse::<u32>() {
            if let Some(found) = video.formats.iter().find(|f| f.itag == Some(itag)) {
                return Ok(found);
            }
        }
    } else if let Some(index_text) = id.strip_prefix("idx:") {
        if let Ok(index) = index_text.parse::<usize>() {
            if let Some(found) = video.formats.get(index) {
                return Ok(found);
            }
        }
    }
    Err(format!("Format {id} tidak tersedia lagi. Cek ulang link."))
}

fn extension_for(format: &Format) -> Result<&'static str, String> {
    match &format.container {
        Some(Container::Mp4) => Ok(if format.audio.is_some() && format.video.is_none() { "m4a" } else { "mp4" }),
        Some(Container::WebM) => Ok("webm"),
        Some(Container::M4a) => Ok("m4a"),
        Some(Container::Weba) => Ok("webm"),
        Some(Container::Other(ext)) => match ext.to_ascii_lowercase().as_str() {
            "mp4" => Ok("mp4"),
            "webm" => Ok("webm"),
            "m4a" => Ok("m4a"),
            "mp3" => Ok("mp3"),
            _ => Ok("bin"),
        },
        _ => {
            let mime = format.mime_type.clone().unwrap_or_default();
            if mime.starts_with("audio/mp4") || mime.starts_with("audio/m4a") {
                Ok("m4a")
            } else if mime.starts_with("audio/webm") {
                Ok("webm")
            } else if mime.starts_with("video/webm") {
                Ok("webm")
            } else if mime.starts_with("video/") || mime.starts_with("audio/") {
                Ok("mp4")
            } else {
                Err("Format tidak memiliki container yang dikenali.".to_string())
            }
        }
    }
}

fn part_mime(format: &Format, kind: &str, extension: &str) -> String {
    if let Some(mime) = format.mime_type.clone() {
        let base = mime.split(';').next().unwrap_or("").trim().to_string();
        if !base.is_empty() {
            return base;
        }
    }
    match (kind, extension) {
        ("audio", "m4a") => "audio/mp4".to_string(),
        ("audio", "webm") => "audio/webm".to_string(),
        (_, "webm") => "video/webm".to_string(),
        _ => "video/mp4".to_string(),
    }
}

pub(crate) fn sanitize_file_name(title: &str) -> String {
    let filtered: String = title
        .chars()
        .map(|c| match c {
            '\\' | '/' | ':' | '*' | '?' | '"' | '<' | '>' | '|' => ' ',
            c if c.is_control() => ' ',
            c => c,
        })
        .collect();
    let collapsed = filtered.split_whitespace().collect::<Vec<_>>().join(" ");
    let trimmed = collapsed.trim_matches('.').trim();
    let limited: String = trimmed.chars().take(80).collect();
    if limited.trim().is_empty() {
        "Video".to_string()
    } else {
        limited.trim().to_string()
    }
}

pub(crate) type ProgressFn = Arc<dyn Fn(u64, u64) -> bool + Send + Sync>;

async fn download_one(
    yt: &Ytdown,
    format: &Format,
    target: &Path,
    base_bytes: u64,
    weight: u64,
    total_expected: u64,
    cancelled: Arc<AtomicBool>,
    progress: ProgressFn,
) -> Result<(), String> {
    if target.exists() {
        let _ = tokio::fs::remove_file(target).await;
    }
    if let Some(parent) = target.parent() {
        tokio::fs::create_dir_all(parent)
            .await
            .map_err(|e| format!("gagal membuat folder unduhan: {e}"))?;
    }
    let own_expected = format.filesize.unwrap_or(0);
    let expected_for_part = if weight > 0 { weight } else { own_expected };
    let base = base_bytes;
    let total_for_cb = if total_expected > 0 { total_expected } else { 0 };
    let progress_for_builder = progress.clone();
    let cancelled_for_builder = cancelled.clone();
    let mut future = Box::pin(async move {
        yt.download(format, target)
            .concurrency(2)
            .resume(false)
            .progress(move |snapshot| {
                let downloaded = snapshot.bytes_downloaded;
                let part_total = snapshot
                    .total_bytes
                    .filter(|v| *v > 0)
                    .or_else(|| Some(expected_for_part).filter(|v| *v > 0));
                let done_weighted = match part_total {
                    Some(total) => {
                        let fraction = (downloaded as f64 / total as f64).clamp(0.0, 1.0);
                        base.saturating_add((fraction * expected_for_part as f64) as u64)
                    }
                    None => base.saturating_add(downloaded),
                };
                let total = if total_for_cb > 0 {
                    total_for_cb
                } else {
                    part_total.unwrap_or(0).saturating_add(done_weighted.saturating_sub(downloaded))
                };
                if !progress_for_builder(done_weighted, total) {
                    cancelled_for_builder.store(true, Ordering::Relaxed);
                }
            })
            .await
    });
    let result = loop {
        tokio::select! {
            res = &mut future => break res,
            _ = tokio::time::sleep(Duration::from_millis(120)) => {
                if cancelled.load(Ordering::Relaxed) {
                    let _ = tokio::fs::remove_file(target).await;
                    return Err("__cancelled__".to_string());
                }
            }
        }
    };
    if cancelled.load(Ordering::Relaxed) {
        let _ = tokio::fs::remove_file(target).await;
        return Err("__cancelled__".to_string());
    }
    result.map_err(|e| humanize_error(&format!("{e:?}")))?;
    let size = tokio::fs::metadata(target)
        .await
        .map_err(|e| format!("berkas hasil tidak ditemukan: {e}"))?
        .len();
    if size == 0 {
        let _ = tokio::fs::remove_file(target).await;
        return Err("Unduhan menghasilkan berkas kosong.".to_string());
    }
    if !progress(
        base.saturating_add(weight.max(size)),
        total_expected.max(weight.max(size)),
    ) {
        cancelled.store(true, Ordering::Relaxed);
    }
    Ok(())
}

fn tafas_mime(kind: &str, container: &str) -> &'static str {
    match (kind, container) {
        ("audio", "mp4" | "m4a") => "audio/mp4",
        ("audio", "webm") => "audio/webm",
        ("audio", "mp3") => "audio/mpeg",
        (_, "webm") => "video/webm",
        _ => "video/mp4",
    }
}

/// Unduh lewat mesin `tafas` (Vimeo/Twitch): tafas melakukan fetch + HLS→MP4 / mux sendiri.
fn download_tafas(request: &DownloadRequest, out_path: &Path, progress: &ProgressFn) -> String {
    let url = request.url.trim();
    let media = match tafas::inspect(url) {
        Ok(media) => media,
        Err(error) => return err_json(&humanize_error(&format!("{error}"))),
    };
    let playable: Vec<&tafas::Format> = media
        .formats
        .iter()
        .filter(|format| format.url.is_some())
        .collect();
    if playable.is_empty() {
        return err_json("Tidak ada yang bisa diunduh dari link ini.");
    }
    let mut chosen: Vec<&tafas::Format> = Vec::new();
    for requested in &request.format_ids {
        let found = playable.iter().copied().enumerate().find_map(|(index, format)| {
            let id = if format.id.trim().is_empty() {
                format!("idx:{index}")
            } else {
                format.id.clone()
            };
            (id == *requested).then_some(format)
        });
        match found {
            Some(format) => chosen.push(format),
            None => return err_json(&format!("Format {requested} tidak tersedia lagi. Cek ulang link.")),
        }
    }
    if chosen.len() == 2 {
        let ok_pair = (chosen[0].kind == tafas::model::StreamKind::Video
            && chosen[1].kind == tafas::model::StreamKind::Audio)
            || (chosen[1].kind == tafas::model::StreamKind::Video
                && chosen[0].kind == tafas::model::StreamKind::Audio);
        if !ok_pair {
            return err_json("Pasangan format harus terdiri dari satu video dan satu audio.");
        }
    }
    if !progress(0, 0) {
        return cancelled_json();
    }
    let mut parts: Vec<DownloadPart> = Vec::new();
    for (part_index, format) in chosen.iter().enumerate() {
        let kind = match format.kind {
            tafas::model::StreamKind::Muxed => "progressive",
            tafas::model::StreamKind::Video => "video",
            tafas::model::StreamKind::Audio => "audio",
        };
        let container = tafas_container_name(format.container);
        let extension = match container {
            "webm" => "webm",
            "mp3" => "mp3",
            "jpg" => "jpg",
            _ => "mp4",
        };
        let target = out_path.join(format!("part-{part_index}.{extension}"));
        if target.exists() {
            let _ = std::fs::remove_file(&target);
        }
        let options = tafas::download::Options {
            output: Some(target.clone()),
            format: if format.id.trim().is_empty() {
                None
            } else {
                Some(format.id.clone())
            },
            overwrite: true,
            quiet: true,
            no_progress: true,
            ..Default::default()
        };
        let exit_code = tafas::download::run(&[url.to_string()], &options);
        let size = std::fs::metadata(&target).map(|meta| meta.len()).unwrap_or(0);
        if exit_code != 0 || size == 0 {
            let _ = std::fs::remove_file(&target);
            cleanup_parts(&parts);
            return err_json("Link ini tidak bisa diunduh.");
        }
        let part_container = match (kind, container) {
            ("audio", "mp4") => "m4a".to_string(),
            ("audio", "webm") => "weba".to_string(),
            ("audio", "mp3") => "mp3".to_string(),
            (_, "webm") => "webm".to_string(),
            _ => "mp4".to_string(),
        };
        parts.push(DownloadPart {
            path: target.to_string_lossy().to_string(),
            kind: kind.to_string(),
            container: part_container.clone(),
            mime_type: tafas_mime(kind, &part_container).to_string(),
            size_bytes: size,
        });
    }
    let _ = progress(1, 1);
    let needs_merge = parts.len() == 2
        && parts.iter().any(|part| part.kind == "video")
        && parts.iter().any(|part| part.kind == "audio");
    let container = if needs_merge {
        parts
            .iter()
            .find(|part| part.kind == "video")
            .map(|part| if part.container == "webm" { "webm".to_string() } else { "mp4".to_string() })
            .unwrap_or_else(|| "mp4".to_string())
    } else {
        match parts[0].kind.as_str() {
            "audio" => match parts[0].container.as_str() {
                "weba" | "webm" => "webm".to_string(),
                other => other.to_string(),
            },
            _ => match parts[0].container.as_str() {
                "webm" => "webm".to_string(),
                _ => "mp4".to_string(),
            },
        }
    };
    let title = if media.title.trim().is_empty() {
        "Video".to_string()
    } else {
        media.title.trim().to_string()
    };
    let data = DownloadData {
        suggested_name: sanitize_file_name(&title),
        title,
        mode: request.mode.clone(),
        parts,
        container,
        needs_merge,
    };
    ok_json(data)
}

/// Unduh dengan callback berbasis `Arc` (internal untuk FFI, aman lintas thread).
fn download_with_progress(request_json: &str, out_dir: &str, progress: ProgressFn) -> String {
    let request: DownloadRequest = match serde_json::from_str(request_json) {
        Ok(req) => req,
        Err(e) => return err_json(&format!("Permintaan tidak valid: {e}")),
    };
    if request.url.trim().is_empty() {
        return err_json("Link kosong.");
    }
    let out_path = PathBuf::from(out_dir);
    if let Err(e) = std::fs::create_dir_all(&out_path) {
        return err_json(&format!("Folder unduhan tidak bisa dibuat: {e}"));
    }
    if let Some(custom_json) = custom::download(&request, &out_path, &progress) {
        return custom_json;
    }
    if request.format_ids.is_empty() || request.format_ids.len() > 2 {
        return err_json("Pilih satu atau dua format terlebih dahulu.");
    }
    if is_tafas_url(request.url.trim()) {
        return download_tafas(&request, &out_path, &progress);
    }
    let rt = match runtime() {
        Ok(rt) => rt,
        Err(e) => return err_json(&e),
    };
    let yt = match client() {
        Ok(yt) => yt,
        Err(e) => return err_json(&e),
    };
    let resolved = match rt.block_on(yt.resolve(request.url.trim())) {
        Ok(MediaInfo::Single(video)) => video,
        Ok(MediaInfo::Collection(_)) => {
            return err_json("Playlist tidak bisa diunduh. Buka satu video dan salin link-nya.");
        }
        Err(e) => return err_json(&humanize_error(&format!("{e:?}"))),
    };

    let mut chosen: Vec<&Format> = Vec::new();
    for id in &request.format_ids {
        match select_format(&resolved, id) {
            Ok(format) => chosen.push(format),
            Err(e) => return err_json(&e),
        }
    }
    if chosen.len() == 2 {
        let first_video = chosen[0].video.is_some();
        let second_video = chosen[1].video.is_some();
        if first_video == second_video {
            return err_json("Pasangan format harus terdiri dari satu video dan satu audio.");
        }
    }

    // Perkiraan bobot progres: ukuran berkas bila ada, lalu estimasi bitrate × durasi.
    let duration = resolved.duration.map(|d| d.as_secs_f64()).unwrap_or(0.0);
    let weights: Vec<u64> = chosen
        .iter()
        .map(|f| {
            if let Some(size) = f.filesize.filter(|s| *s > 0) {
                size
            } else {
                let bps = f.bitrate.unwrap_or(0) as f64;
                if bps > 4000.0 && duration > 0.0 {
                    ((bps / 8.0) * duration) as u64
                } else {
                    1
                }
            }
        })
        .collect();
    let all_sizes_known = chosen.iter().all(|f| f.filesize.is_some_and(|s| s > 0));
    let total_expected: u64 = if all_sizes_known { weights.iter().sum() } else { 0 };
    let total_cb = if total_expected > 0 { total_expected } else { weights.iter().sum::<u64>().max(1) };

    let cancelled = Arc::new(AtomicBool::new(false));
    let mut parts: Vec<DownloadPart> = Vec::new();
    let mut base = 0u64;
    for (index, format) in chosen.iter().enumerate() {
        let kind = format_kind(format);
        let extension = match extension_for(format) {
            Ok(ext) => ext,
            Err(e) => return err_json(&e),
        };
        let target = out_path.join(format!("part-{index}.{extension}"));
        let mime = part_mime(format, kind, extension);
        let part_container = match (kind, extension) {
            ("audio", "m4a") => "m4a".to_string(),
            ("audio", "webm") => "weba".to_string(),
            (_, "webm") => "webm".to_string(),
            (_, "mp4") => "mp4".to_string(),
            _ => extension.to_string(),
        };
        let weight = weights[index];
        let outcome = rt.block_on(download_one(
            &yt,
            format,
            &target,
            base,
            weight,
            total_cb,
            cancelled.clone(),
            progress.clone(),
        ));
        match outcome {
            Ok(()) => {
                let size = std::fs::metadata(&target).map(|m| m.len()).unwrap_or(0);
                parts.push(DownloadPart {
                    path: target.to_string_lossy().to_string(),
                    kind: kind.to_string(),
                    container: part_container,
                    mime_type: mime,
                    size_bytes: size,
                });
                base = base.saturating_add(weight.max(size));
            }
            Err(e) if e == "__cancelled__" => {
                cleanup_parts(&parts);
                let _ = std::fs::remove_file(&target);
                return cancelled_json();
            }
            Err(e) => {
                cleanup_parts(&parts);
                let _ = std::fs::remove_file(&target);
                return err_json(&e);
            }
        }
    }
    if parts.is_empty() {
        return err_json("Tidak ada berkas yang berhasil diunduh.");
    }
    let needs_merge = parts.len() == 2 && parts.iter().any(|p| p.kind == "video") && parts.iter().any(|p| p.kind == "audio");
    let container = if needs_merge {
        parts
            .iter()
            .find(|p| p.kind == "video")
            .map(|p| if p.container == "webm" { "webm".to_string() } else { "mp4".to_string() })
            .unwrap_or_else(|| "mp4".to_string())
    } else {
        match parts[0].container.as_str() {
            "m4a" => "m4a".to_string(),
            "weba" | "webm" => "webm".to_string(),
            "mp4" => "mp4".to_string(),
            other => other.to_string(),
        }
    };
    let title = if resolved.title.trim().is_empty() {
        "Video".to_string()
    } else {
        resolved.title.trim().to_string()
    };
    let data = DownloadData {
        suggested_name: sanitize_file_name(&title),
        title,
        mode: request.mode,
        parts,
        container,
        needs_merge,
    };
    ok_json(data)
}

/// Inti unduhan untuk pemanggil lokal (tes/contoh): callback sinkron biasa.
pub fn download_json(
    request_json: &str,
    out_dir: &str,
    progress: impl FnMut(u64, u64) -> bool + Send + 'static,
) -> String {
    let progress = Arc::new(std::sync::Mutex::new(progress));
    let callback: ProgressFn = Arc::new(move |done, total| {
        progress
            .lock()
            .map(|mut inner| inner(done, total))
            .unwrap_or(false)
    });
    download_with_progress(request_json, out_dir, callback)
}

pub(crate) fn cleanup_parts(parts: &[DownloadPart]) {
    for part in parts {
        let _ = std::fs::remove_file(&part.path);
    }
}

fn json_to_c_string(json: String) -> *mut c_char {
    let clean = json.replace('\0', " ");
    CString::new(clean)
        .unwrap_or_else(|_| CString::new("{\"ok\":false,\"error\":\"JSON tidak valid\"}").unwrap())
        .into_raw()
}

unsafe fn read_c_string(ptr: *const c_char) -> Option<String> {
    if ptr.is_null() {
        return None;
    }
    CStr::from_ptr(ptr).to_str().ok().map(|s| s.to_string())
}

/// Versi ABI add-on.
#[no_mangle]
pub extern "C" fn diqot_addon_version() -> u32 {
    ADDON_ABI_VERSION
}

/// Bebaskan string hasil dari add-on.
///
/// # Safety
/// `ptr` harus berasal dari fungsi add-on ini dan belum dibebaskan.
#[no_mangle]
pub unsafe extern "C" fn diqot_addon_free(ptr: *mut c_char) {
    if !ptr.is_null() {
        let _ = CString::from_raw(ptr);
    }
}

/// Probe link menjadi JSON metadata + format.
///
/// # Safety
/// `url` harus pointer string C UTF-8 yang valid selama pemanggilan.
#[no_mangle]
pub unsafe extern "C" fn diqot_addon_probe(url: *const c_char) -> *mut c_char {
    let outcome = catch_unwind(AssertUnwindSafe(|| {
        let Some(url) = read_c_string(url) else {
            return err_json("Parameter link tidak valid.");
        };
        probe_json(&url)
    }))
    .unwrap_or_else(|_| err_json("Add-on mengalami kesalahan internal saat membaca link."));
    json_to_c_string(outcome)
}

/// Unduh format terpilih ke `out_dir`.
///
/// # Safety
/// `request_json` dan `out_dir` harus pointer string C UTF-8 yang valid. `progress_cb`
/// (bila ada) dipanggil dari thread pemanggil; `user_data` diteruskan apa adanya.
#[no_mangle]
pub unsafe extern "C" fn diqot_addon_download(
    request_json: *const c_char,
    out_dir: *const c_char,
    progress_cb: ProgressCallback,
    user_data: *mut c_void,
) -> *mut c_char {
    let outcome = catch_unwind(AssertUnwindSafe(|| {
        let Some(request) = read_c_string(request_json) else {
            return err_json("Permintaan unduhan tidak valid.");
        };
        let Some(out_dir) = read_c_string(out_dir) else {
            return err_json("Folder unduhan tidak valid.");
        };
        let host_progress = HostProgress {
            callback: progress_cb,
            user_data: user_data as usize,
        };
        let progress: ProgressFn = Arc::new(move |done, total| {
            let Some(callback) = host_progress.callback else {
                return true;
            };
            // Callback host dibuat untuk tidak panic; tetap dijaga bila ada bug FFI.
            catch_unwind(AssertUnwindSafe(|| unsafe {
                callback(done, total, host_progress.user_data as *mut c_void)
            }))
            .map(|code| code == 0)
            .unwrap_or(false)
        });
        download_with_progress(&request, &out_dir, progress)
    }))
    .unwrap_or_else(|_| err_json("Add-on mengalami kesalahan internal saat mengunduh."));
    json_to_c_string(outcome)
}

struct HostProgress {
    callback: ProgressCallback,
    user_data: usize,
}

// Pointer `user_data` hanya diteruskan kembali ke callback host yang sama pada thread yang sama.
unsafe impl Send for HostProgress {}
unsafe impl Sync for HostProgress {}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn site_detection_covers_supported_hosts() {
        assert_eq!(site_for_url("https://youtu.be/abc").0, "YouTube");
        assert_eq!(site_for_url("https://music.youtube.com/watch?v=abc").0, "YouTube");
        assert_eq!(site_for_url("https://www.tiktok.com/@a/video/1").0, "TikTok");
        assert_eq!(site_for_url("https://www.instagram.com/reel/xyz").0, "Instagram");
        assert_eq!(site_for_url("https://x.com/a/status/1").0, "X");
        assert_eq!(site_for_url("https://www.reddit.com/r/a/comments/1/x").0, "Reddit");
        assert_eq!(site_for_url("https://example.com/v").0, "Video");
    }

    #[test]
    fn sanitizes_file_names() {
        assert_eq!(sanitize_file_name("  A/B: C?  "), "A B C");
        assert_eq!(sanitize_file_name("///"), "Video");
        assert_eq!(sanitize_file_name(""), "Video");
    }

    #[test]
    fn rejects_invalid_requests() {
        let result = download_json("{}", "target", |_, _| true);
        assert!(result.contains("\"ok\":false"));
        let result = probe_json("   ");
        assert!(result.contains("\"ok\":false"));
    }

    #[test]
    fn version_is_stable() {
        assert_eq!(diqot_addon_version(), 1);
    }
}
