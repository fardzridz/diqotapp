//! Extractor tambahan di luar mesin `ytdown` & `tafas` (100% Rust):
//! - Bluesky (video HLS + postingan foto) lewat API publik
//! - Pinterest (video MP4 pin + pin foto) lewat data halaman
//! - Snapchat Spotlight lewat JSON-LD halaman
//! - Facebook & Threads: upaya halaman publik (bila situs menampilkan video tanpa login)
//!
//! Semua hasil dinormalkan ke `Extracted`, lalu dipetakan ke skema probe/download yang sama.

use std::collections::BTreeMap;
use std::fs::File;
use std::io::{Read, Write};
use std::path::Path;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::Arc;
use std::time::Duration;

use reqwest::blocking::Client;
use reqwest::redirect::Policy;
use reqwest::Url;
use serde_json::Value;

use crate::{
    cancelled_json, cleanup_parts, err_json, humanize_error, ok_json, sanitize_file_name,
    DownloadData, DownloadPart, DownloadRequest, ProbeData, ProbeFormat, ProbeItem, ProgressFn,
};

const UA_CHROME: &str = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
const UA_PLAIN: &str = "Mozilla/5.0";

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum CustomSite {
    Bluesky,
    Pinterest,
    Snapchat,
    Facebook,
    Threads,
}

impl CustomSite {
    fn label(self) -> &'static str {
        match self {
            CustomSite::Bluesky => "Bluesky",
            CustomSite::Pinterest => "Pinterest",
            CustomSite::Snapchat => "Snapchat",
            CustomSite::Facebook => "Facebook",
            CustomSite::Threads => "Threads",
        }
    }
}

/// Sumber daya format yang bisa diunduh untuk satu id format.
enum Source {
    Direct {
        url: String,
        headers: Vec<(String, String)>,
        container: String,
        mime: String,
    },
    Hls {
        url: String,
        height: Option<u32>,
        headers: Vec<(String, String)>,
    },
}

struct Extracted {
    title: String,
    duration: f64,
    thumbnails: Vec<String>,
    formats: Vec<ProbeFormat>,
    pictures: Vec<Vec<String>>,
    sources: Vec<(String, Source)>,
}

fn normalize_url(raw: &str) -> String {
    let trimmed = raw.trim();
    if trimmed.contains("://") {
        trimmed.to_string()
    } else {
        format!("https://{trimmed}")
    }
}

pub fn detect(raw: &str) -> Option<CustomSite> {
    let url = normalize_url(raw);
    let parsed = Url::parse(&url).ok()?;
    let host = parsed.host_str()?.to_ascii_lowercase();
    let host = host.strip_prefix("www.").unwrap_or(&host);
    if host == "bsky.app" || host.ends_with(".bsky.app") {
        return Some(CustomSite::Bluesky);
    }
    if host == "pinterest.com" || host.ends_with(".pinterest.com") || host == "pin.it" || host.ends_with(".pin.it") {
        return Some(CustomSite::Pinterest);
    }
    if host == "snapchat.com" || host.ends_with(".snapchat.com") {
        return Some(CustomSite::Snapchat);
    }
    if host == "facebook.com" || host.ends_with(".facebook.com") || host == "fb.watch" || host == "fb.com" || host.ends_with(".fb.com") {
        return Some(CustomSite::Facebook);
    }
    if host == "threads.net" || host.ends_with(".threads.net") || host == "threads.com" || host.ends_with(".threads.com") {
        return Some(CustomSite::Threads);
    }
    None
}

// ---------------------------------------------------------------------------
// HTTP helpers
// ---------------------------------------------------------------------------

fn client_with_ua(ua: &str) -> Result<Client, String> {
    Client::builder()
        .user_agent(ua)
        .connect_timeout(Duration::from_secs(15))
        .timeout(Duration::from_secs(45))
        .redirect(Policy::limited(10))
        .build()
        .map_err(|_| "Situs tidak bisa dihubungi. Periksa koneksi.".to_string())
}

fn status_message(status: u16) -> &'static str {
    match status {
        401 => "Postingan ini butuh akun yang sudah masuk, jadi tidak bisa diunduh.",
        403 | 429 => "Situs memblokir unduhan. Coba lagi nanti.",
        404 | 410 => "Video ini sudah tidak tersedia.",
        _ => "Link ini tidak bisa diunduh.",
    }
}

fn debug_enabled() -> bool {
    std::env::var("DIQOT_ADDON_DEBUG").is_ok()
}

fn get_response(client: &Client, url: &str, headers: &[(&str, &str)]) -> Result<reqwest::blocking::Response, String> {
    let mut req = client.get(url);
    for (name, value) in headers {
        req = req.header(*name, *value);
    }
    let resp = req.send().map_err(|e| humanize_error(&format!("{e}")))?;
    let status = resp.status();
    if !status.is_success() {
        if debug_enabled() {
            let body = resp.text().unwrap_or_default();
            eprintln!("[addon] HTTP {} for {url}: {}", status.as_u16(), body.chars().take(300).collect::<String>());
            return Err(status_message(status.as_u16()).to_string());
        }
        return Err(status_message(status.as_u16()).to_string());
    }
    if debug_enabled() {
        eprintln!("[addon] HTTP {} for {url}", status.as_u16());
    }
    Ok(resp)
}

fn get_text(client: &Client, url: &str, headers: &[(&str, &str)]) -> Result<(String, String), String> {
    let resp = get_response(client, url, headers)?;
    let final_url = resp.url().to_string();
    let text = resp.text().map_err(|e| humanize_error(&format!("{e}")))?;
    Ok((text, final_url))
}

fn get_json(client: &Client, url: &str) -> Result<Value, String> {
    let resp = client.get(url).send().map_err(|e| humanize_error(&format!("{e}")))?;
    let status = resp.status();
    if !status.is_success() {
        if status.as_u16() == 400 {
            return Err("Postingan ini sudah tidak tersedia.".to_string());
        }
        return Err(status_message(status.as_u16()).to_string());
    }
    resp.json::<Value>().map_err(|_| "Jawaban situs tidak dikenali.".to_string())
}

fn stream_download(
    client: &Client,
    url: &str,
    headers: &[(&str, &str)],
    target: &Path,
    progress: &ProgressFn,
    base_done: u64,
) -> Result<u64, String> {
    if let Some(parent) = target.parent() {
        let _ = std::fs::create_dir_all(parent);
    }
    let mut resp = get_response(client, url, headers)?;
    let content_length = resp.content_length().unwrap_or(0);
    let mut file = File::create(target).map_err(|e| format!("Berkas hasil tidak bisa dibuat: {e}"))?;
    let mut buf = [0u8; 64 * 1024];
    let mut done = 0u64;
    loop {
        let read = resp.read(&mut buf).map_err(|e| humanize_error(&format!("{e}")))?;
        if read == 0 {
            break;
        }
        file.write_all(&buf[..read]).map_err(|e| format!("Berkas hasil tidak bisa ditulis: {e}"))?;
        done += read as u64;
        let total = if content_length > 0 { base_done + content_length } else { 0 };
        if !progress(base_done + done, total) {
            drop(file);
            let _ = std::fs::remove_file(target);
            return Err("__cancelled__".to_string());
        }
    }
    drop(file);
    if done == 0 {
        let _ = std::fs::remove_file(target);
        return Err("Unduhan menghasilkan berkas kosong.".to_string());
    }
    Ok(done)
}

// ---------------------------------------------------------------------------
// HLS (tafas)
// ---------------------------------------------------------------------------

struct HlsVariant {
    width: u32,
    height: u32,
    bandwidth: u64,
    codecs: Option<String>,
}

fn map_tafas_error(error: &tafas::error::Error) -> String {
    let raw = format!("{error}");
    let lower = raw.to_ascii_lowercase();
    if lower.contains("403") || lower.contains("forbidden") || lower.contains("refused") {
        "Situs memblokir unduhan. Coba lagi nanti.".to_string()
    } else if lower.contains("404") || lower.contains("not found") {
        "Video ini sudah tidak tersedia.".to_string()
    } else {
        humanize_error(&raw)
    }
}

fn hls_variants(client: &Client, url: &str, headers: &[(&str, &str)]) -> Result<Vec<HlsVariant>, String> {
    let (text, _) = get_text(client, url, headers)?;
    let base = tafas::url::Url::parse(url).map_err(|_| "Alamat HLS tidak valid.".to_string())?;
    match tafas::hls::Playlist::parse(&text, &base).map_err(|_| "Daftar kualitas HLS tidak dikenali.".to_string())? {
        tafas::hls::Playlist::Master(master) => Ok(master
            .variants
            .into_iter()
            .map(|v| HlsVariant { width: v.width, height: v.height, bandwidth: v.bandwidth, codecs: v.codecs })
            .collect()),
        tafas::hls::Playlist::Media(_) => Ok(Vec::new()),
    }
}

fn split_codecs(raw: Option<&str>) -> (Option<String>, Option<String>) {
    let mut video = None;
    let mut audio = None;
    for part in raw.unwrap_or("").split(',') {
        let codec = part.trim();
        if codec.is_empty() {
            continue;
        }
        let lower = codec.to_ascii_lowercase();
        if lower.starts_with("avc") || lower.starts_with("hev") || lower.starts_with("hvc") || lower.starts_with("h265") || lower.starts_with("av01") || lower.starts_with("vp09") || lower.starts_with("vp9") || lower.starts_with("vp8") {
            if video.is_none() {
                video = Some(codec.to_string());
            }
        } else if lower.starts_with("mp4a") || lower.starts_with("aac") || lower.starts_with("opus") || lower.starts_with("vorbis") || lower.starts_with("mp3") {
            if audio.is_none() {
                audio = Some(codec.to_string());
            }
        }
    }
    (video, audio)
}

fn hls_formats(variants: &[HlsVariant]) -> Vec<ProbeFormat> {
    let mut best_by_height: BTreeMap<u32, &HlsVariant> = BTreeMap::new();
    for variant in variants {
        if variant.height == 0 {
            continue;
        }
        match best_by_height.get(&variant.height) {
            Some(existing) if existing.bandwidth >= variant.bandwidth => {}
            _ => {
                best_by_height.insert(variant.height, variant);
            }
        }
    }
    let mut ordered: Vec<&HlsVariant> = best_by_height.into_values().collect();
    ordered.sort_by_key(|v| std::cmp::Reverse(v.height));
    ordered
        .into_iter()
        .map(|variant| {
            let (vcodec, acodec) = split_codecs(variant.codecs.as_deref());
            ProbeFormat {
                id: format!("hls-{}", variant.height),
                kind: "progressive".to_string(),
                container: "mp4".to_string(),
                mime_type: Some("video/mp4".to_string()),
                vcodec: Some(vcodec.unwrap_or_else(|| "avc1".to_string())),
                acodec: Some(acodec.unwrap_or_else(|| "mp4a.40.2".to_string())),
                width: Some(variant.width).filter(|w| *w > 0),
                height: Some(variant.height),
                fps: None,
                kbps: if variant.bandwidth > 0 { Some(variant.bandwidth as f64 / 1000.0) } else { None },
                abr: None,
                size_bytes: None,
                channels: None,
                itag: None,
            }
        })
        .collect()
}

fn download_hls(
    url: &str,
    target: &Path,
    height: Option<u32>,
    headers: &[(String, String)],
    progress: &ProgressFn,
) -> Result<u64, String> {
    let http = tafas::http::Http::new(3, 30, 0).map_err(|_| "Situs tidak bisa dihubungi. Periksa koneksi.".to_string())?;
    let parsed = tafas::url::Url::parse(url).map_err(|_| "Alamat HLS tidak valid.".to_string())?;
    if target.exists() {
        let _ = std::fs::remove_file(target);
    }
    if let Some(parent) = target.parent() {
        let _ = std::fs::create_dir_all(parent);
    }
    if !progress(0, 0) {
        return Err("__cancelled__".to_string());
    }
    let cancelled = Arc::new(AtomicBool::new(false));
    let mut acc = 0u64;
    let cancel_flag = cancelled.clone();
    let mut on_bytes = |chunk: u64| {
        acc = acc.saturating_add(chunk);
        if !progress(acc, 0) {
            cancel_flag.store(true, Ordering::Relaxed);
        }
    };
    let quality = match height {
        Some(h) => tafas::select::Quality::Height(h),
        None => tafas::select::Quality::Best,
    };
    let segments = tafas::hlsfetch::Segments { concurrent: 4, resume: None, ..Default::default() };
    let result = tafas::hlsfetch::fetch(&http, &parsed, headers, quality, segments, target, &mut on_bytes);
    tafas::hlsfetch::forget(target);
    let _ = std::fs::remove_file(format!("{}.part", target.display()));
    match result {
        Ok(report) => {
            if cancelled.load(Ordering::Relaxed) {
                let _ = std::fs::remove_file(target);
                return Err("__cancelled__".to_string());
            }
            if report.bytes == 0 {
                let _ = std::fs::remove_file(target);
                return Err("Unduhan menghasilkan berkas kosong.".to_string());
            }
            let _ = progress(report.bytes, report.bytes);
            Ok(report.bytes)
        }
        Err(error) => {
            let _ = std::fs::remove_file(target);
            Err(map_tafas_error(&error))
        }
    }
}

// ---------------------------------------------------------------------------
// Pictures
// ---------------------------------------------------------------------------

fn sniff_image(head: &[u8]) -> (&'static str, &'static str) {
    fn at(head: &[u8], offset: usize, text: &[u8]) -> bool {
        head.len() >= offset + text.len() && &head[offset..offset + text.len()] == text
    }
    if head.len() >= 3 && head[0] == 0xFF && head[1] == 0xD8 {
        return ("image/jpeg", "jpg");
    }
    if at(head, 1, b"PNG") {
        return ("image/png", "png");
    }
    if at(head, 0, b"RIFF") && at(head, 8, b"WEBP") {
        return ("image/webp", "webp");
    }
    if at(head, 0, b"GIF8") {
        return ("image/gif", "gif");
    }
    if at(head, 4, b"ftypavif") {
        return ("image/avif", "avif");
    }
    if at(head, 4, b"ftyphei") || at(head, 4, b"ftypmif1") {
        return ("image/heif", "heic");
    }
    ("image/jpeg", "jpg")
}

fn download_pictures(
    client: &Client,
    pictures: &[Vec<String>],
    title: &str,
    out_path: &Path,
    progress: &ProgressFn,
) -> String {
    let mut parts: Vec<DownloadPart> = Vec::new();
    let mut done_all = 0u64;
    for (index, sources) in pictures.iter().enumerate() {
        if sources.is_empty() {
            continue;
        }
        let tmp = out_path.join(format!("part-{index}.img"));
        let mut saved: Option<(u64, std::path::PathBuf)> = None;
        for src in sources {
            let _ = std::fs::remove_file(&tmp);
            match stream_download(client, src, &[], &tmp, progress, done_all) {
                Ok(size) => {
                    saved = Some((size, tmp.clone()));
                    break;
                }
                Err(e) if e == "__cancelled__" => {
                    cleanup_parts(&parts);
                    let _ = std::fs::remove_file(&tmp);
                    return cancelled_json();
                }
                Err(_) => {
                    let _ = std::fs::remove_file(&tmp);
                }
            }
        }
        let Some((size, tmp)) = saved else {
            cleanup_parts(&parts);
            return err_json("Foto tidak bisa diunduh.");
        };
        let mut head = [0u8; 16];
        let read = File::open(&tmp).and_then(|mut f| f.read(&mut head)).unwrap_or(0);
        let (mime, ext) = sniff_image(&head[..read]);
        let final_path = out_path.join(format!("part-{index}.{ext}"));
        if final_path != tmp {
            let _ = std::fs::remove_file(&final_path);
            if std::fs::rename(&tmp, &final_path).is_err() {
                let copied = std::fs::copy(&tmp, &final_path).is_ok();
                let _ = std::fs::remove_file(&tmp);
                if !copied {
                    cleanup_parts(&parts);
                    return err_json("Foto tidak bisa disimpan.");
                }
            }
        }
        done_all = done_all.saturating_add(size);
        parts.push(DownloadPart {
            path: final_path.to_string_lossy().to_string(),
            kind: "picture".to_string(),
            container: ext.to_string(),
            mime_type: mime.to_string(),
            size_bytes: size,
        });
    }
    if parts.is_empty() {
        return err_json("Tidak ada foto yang bisa diunduh.");
    }
    let _ = progress(done_all.max(1), done_all.max(1));
    let title = if title.trim().is_empty() { "Foto" } else { title.trim() };
    let container = parts[0].container.clone();
    let data = DownloadData {
        suggested_name: sanitize_file_name(title),
        title: title.to_string(),
        mode: "picture".to_string(),
        parts,
        container,
        needs_merge: false,
    };
    ok_json(data)
}

// ---------------------------------------------------------------------------
// Generic probe/download over `Extracted`
// ---------------------------------------------------------------------------

fn probe_from(url: &str, site: CustomSite, extracted: Extracted) -> ProbeData {
    let kind = if !extracted.formats.is_empty() {
        "video"
    } else if !extracted.pictures.is_empty() {
        "picture"
    } else {
        "video"
    };
    let title = extracted.title;
    let duration = extracted.duration;
    let thumbnails = extracted.thumbnails;
    let item = ProbeItem {
        title: title.clone(),
        duration_seconds: duration,
        thumbnails: thumbnails.clone(),
        formats: extracted.formats,
        pictures: extracted.pictures,
    };
    ProbeData {
        url: url.to_string(),
        title,
        site: site.label().to_string(),
        kind: kind.to_string(),
        duration_seconds: duration,
        thumbnails,
        items: vec![item],
    }
}

fn finish_download(extracted: Extracted, request: &DownloadRequest, out_path: &Path, progress: &ProgressFn) -> String {
    let client = match client_with_ua(UA_CHROME) {
        Ok(c) => c,
        Err(e) => return err_json(&e),
    };
    let picture_request = request.format_ids.is_empty() || request.format_ids.iter().all(|id| id == "picture");
    if picture_request {
        if extracted.pictures.is_empty() {
            if extracted.formats.is_empty() {
                return err_json("Tidak ada foto yang bisa diunduh.");
            }
            return err_json("Pilih satu format terlebih dahulu.");
        }
        return download_pictures(&client, &extracted.pictures, &extracted.title, out_path, progress);
    }
    if request.format_ids.len() != 1 {
        return err_json("Pilih satu format terlebih dahulu.");
    }
    let requested = &request.format_ids[0];
    let Some((_, source)) = extracted.sources.iter().find(|(id, _)| id == requested) else {
        return err_json(&format!("Format {requested} tidak tersedia lagi. Cek ulang link."));
    };
    if !progress(0, 0) {
        return cancelled_json();
    }
    let target = out_path.join("part-0.mp4");
    if target.exists() {
        let _ = std::fs::remove_file(&target);
    }
    let result: Result<u64, String> = match source {
        Source::Direct { url, headers, container, mime } => {
            let hdr: Vec<(&str, &str)> = headers.iter().map(|(a, b)| (a.as_str(), b.as_str())).collect();
            match stream_download(&client, url, &hdr, &target, progress, 0) {
                Ok(size) if container == "mp4" || mime.starts_with("video/") => Ok(size),
                Ok(size) => {
                    let part = DownloadPart {
                        path: target.to_string_lossy().to_string(),
                        kind: "progressive".to_string(),
                        container: container.clone(),
                        mime_type: mime.clone(),
                        size_bytes: size,
                    };
                    let _ = progress(size, size);
                    let title = if extracted.title.trim().is_empty() { "Video".to_string() } else { extracted.title.trim().to_string() };
                    let data = DownloadData {
                        suggested_name: sanitize_file_name(&title),
                        title,
                        mode: request.mode.clone(),
                        parts: vec![part],
                        container: container.clone(),
                        needs_merge: false,
                    };
                    return ok_json(data);
                }
                Err(e) => Err(e),
            }
        }
        Source::Hls { url, height, headers } => download_hls(url, &target, *height, headers, progress),
    };
    match result {
        Ok(size) => {
            let part = DownloadPart {
                path: target.to_string_lossy().to_string(),
                kind: "progressive".to_string(),
                container: "mp4".to_string(),
                mime_type: "video/mp4".to_string(),
                size_bytes: size,
            };
            let title = if extracted.title.trim().is_empty() { "Video".to_string() } else { extracted.title.trim().to_string() };
            let data = DownloadData {
                suggested_name: sanitize_file_name(&title),
                title,
                mode: request.mode.clone(),
                parts: vec![part],
                container: "mp4".to_string(),
                needs_merge: false,
            };
            ok_json(data)
        }
        Err(e) if e == "__cancelled__" => cancelled_json(),
        Err(e) => err_json(&e),
    }
}

fn mp4_format(id: &str, width: Option<u32>, height: Option<u32>, kbps: Option<f64>) -> ProbeFormat {
    ProbeFormat {
        id: id.to_string(),
        kind: "progressive".to_string(),
        container: "mp4".to_string(),
        mime_type: Some("video/mp4".to_string()),
        vcodec: Some("avc1".to_string()),
        acodec: Some("mp4a".to_string()),
        width,
        height,
        fps: None,
        kbps,
        abr: None,
        size_bytes: None,
        channels: None,
        itag: None,
    }
}

// ---------------------------------------------------------------------------
// Bluesky
// ---------------------------------------------------------------------------

fn first_line(title: &str, max_chars: usize) -> String {
    let line = title.lines().map(str::trim).find(|line| !line.is_empty()).unwrap_or("");
    line.chars().take(max_chars).collect::<String>().trim().to_string()
}

fn bsky_media(post: &Value) -> Result<Extracted, String> {
    let text = post["record"]["text"].as_str().unwrap_or("").trim();
    let author = post["author"]["displayName"]
        .as_str()
        .filter(|s| !s.trim().is_empty())
        .or_else(|| post["author"]["handle"].as_str())
        .unwrap_or("Bluesky");
    let title_line = first_line(text, 120);
    let title = if title_line.is_empty() { format!("Postingan {author}") } else { title_line };

    let mut embed = &post["embed"];
    if embed["$type"].as_str() == Some("app.bsky.embed.recordWithMedia#view") {
        embed = &embed["media"];
    }
    let etype = embed["$type"].as_str().unwrap_or("");
    let mut thumbnails: Vec<String> = Vec::new();
    let mut formats: Vec<ProbeFormat> = Vec::new();
    let mut pictures: Vec<Vec<String>> = Vec::new();
    let mut sources: Vec<(String, Source)> = Vec::new();
    let duration = 0.0f64;

    if etype.starts_with("app.bsky.embed.video") {
        if let Some(thumb) = embed["thumbnail"].as_str() {
            thumbnails.push(thumb.to_string());
        }
        if let Some(playlist) = embed["playlist"].as_str() {
            let client = client_with_ua(UA_PLAIN)?;
            let variants = hls_variants(&client, playlist, &[])?;
            formats = hls_formats(&variants);
            if formats.is_empty() {
                // Playlist media langsung (tanpa master).
                let id = "hls-best".to_string();
                let (vcodec, acodec) = (Some("avc1".to_string()), Some("mp4a.40.2".to_string()));
                formats.push(ProbeFormat {
                    id: id.clone(),
                    kind: "progressive".to_string(),
                    container: "mp4".to_string(),
                    mime_type: Some("video/mp4".to_string()),
                    vcodec,
                    acodec,
                    width: None,
                    height: None,
                    fps: None,
                    kbps: None,
                    abr: None,
                    size_bytes: None,
                    channels: None,
                    itag: None,
                });
                sources.push((id, Source::Hls { url: playlist.to_string(), height: None, headers: Vec::new() }));
            } else {
                for format in &formats {
                    let height = format.id.strip_prefix("hls-").and_then(|h| h.parse::<u32>().ok());
                    sources.push((
                        format.id.clone(),
                        Source::Hls { url: playlist.to_string(), height, headers: Vec::new() },
                    ));
                }
            }
        }
    } else if etype.starts_with("app.bsky.embed.images") {
        if let Some(images) = embed["images"].as_array() {
            for image in images {
                let full = image["fullsize"].as_str().or_else(|| image["thumb"].as_str());
                let thumb = image["thumb"].as_str();
                if let Some(full) = full {
                    let mut candidates = vec![full.to_string()];
                    if let Some(thumb) = thumb {
                        if thumb != full {
                            candidates.push(thumb.to_string());
                        }
                    }
                    thumbnails.push(thumb.unwrap_or(full).to_string());
                    pictures.push(candidates);
                }
            }
        }
    } else if etype.starts_with("app.bsky.embed.recordWithMedia") || etype.starts_with("app.bsky.embed.record") {
        // Kutipan tanpa media langsung: coba embed di dalam record.
        let quoted = &embed["record"]["record"]["value"]["embed"];
        let quoted_playlist = quoted["video"]["playlist"].as_str();
        if let Some(playlist) = quoted_playlist {
            let client = client_with_ua(UA_PLAIN)?;
            let variants = hls_variants(&client, playlist, &[])?;
            formats = hls_formats(&variants);
            if let Some(thumb) = embed["record"]["record"]["value"]["embed"]["video"]["thumbnail"].as_str() {
                thumbnails.push(thumb.to_string());
            }
            for format in &formats {
                let height = format.id.strip_prefix("hls-").and_then(|h| h.parse::<u32>().ok());
                sources.push((format.id.clone(), Source::Hls { url: playlist.to_string(), height, headers: Vec::new() }));
            }
        }
    }
    if formats.is_empty() && pictures.is_empty() {
        return Err("Tidak ada video atau foto di postingan ini.".to_string());
    }
    if thumbnails.is_empty() {
        thumbnails = pictures.iter().filter_map(|p| p.first().cloned()).take(5).collect();
    }
    Ok(Extracted { title, duration, thumbnails, formats, pictures, sources })
}

fn extract_bluesky(url: &str) -> Result<Extracted, String> {
    let parsed = Url::parse(url).map_err(|_| "Link Bluesky tidak dikenali.".to_string())?;
    let parts: Vec<String> = parsed.path_segments().map(|s| s.map(str::to_string).collect()).unwrap_or_default();
    let mut actor: Option<String> = None;
    let mut rkey: Option<String> = None;
    for i in 0..parts.len() {
        if parts[i] == "profile" && i + 3 < parts.len() && parts[i + 2] == "post" {
            actor = Some(parts[i + 1].clone());
            rkey = Some(parts[i + 3].clone());
        }
    }
    let actor = actor.ok_or_else(|| "Link postingan Bluesky tidak dikenali.".to_string())?;
    let rkey = rkey.ok_or_else(|| "Link postingan Bluesky tidak dikenali.".to_string())?;
    let client = client_with_ua(UA_PLAIN)?;
    let did = if actor.starts_with("did:") {
        actor
    } else {
        let mut api = Url::parse("https://public.api.bsky.app/xrpc/com.atproto.identity.resolveHandle").unwrap();
        api.query_pairs_mut().append_pair("handle", &actor);
        let value = get_json(&client, api.as_str())?;
        value["did"]
            .as_str()
            .ok_or_else(|| "Akun Bluesky tidak ditemukan.".to_string())?
            .to_string()
    };
    let at_uri = format!("at://{did}/app.bsky.feed.post/{rkey}");
    let mut api = Url::parse("https://public.api.bsky.app/xrpc/app.bsky.feed.getPostThread").unwrap();
    api.query_pairs_mut().append_pair("uri", &at_uri).append_pair("depth", "0");
    let thread = get_json(&client, api.as_str())?;
    let post = &thread["thread"]["post"];
    if post.is_null() {
        return Err("Postingan ini sudah tidak tersedia.".to_string());
    }
    bsky_media(post)
}

// ---------------------------------------------------------------------------
// Pinterest
// ---------------------------------------------------------------------------

fn pinterest_pin_id(url: &Url) -> Option<String> {
    let segments: Vec<&str> = url.path_segments()?.collect();
    for i in 0..segments.len() {
        if segments[i] == "pin" {
            if let Some(segment) = segments.get(i + 1) {
                let trailing: String = segment.chars().rev().take_while(|c| c.is_ascii_digit()).collect::<String>().chars().rev().collect();
                if trailing.len() >= 5 {
                    return Some(trailing);
                }
            }
        }
    }
    None
}

fn pinterest_fetch_once(client: &Client, url: &str) -> Result<Option<(Value, String)>, String> {
    let (html, final_url) = get_text(client, url, &[("Accept-Language", "en-US,en;q=0.9"), ("Cache-Control", "no-cache")])?;
    let id = Url::parse(&final_url)
        .ok()
        .and_then(|u| pinterest_pin_id(&u))
        .or_else(|| Url::parse(url).ok().and_then(|u| pinterest_pin_id(&u)))
        .ok_or_else(|| "Link pin Pinterest tidak dikenali.".to_string())?;
    let marker = "id=\"__PWS_INITIAL_PROPS__\"";
    let Some(pos) = html.find(marker) else {
        return Err("Situs memblokir unduhan. Coba lagi nanti.".to_string());
    };
    let Some(gt) = html[pos..].find('>') else {
        return Err("Jawaban situs tidak dikenali.".to_string());
    };
    let start = pos + gt + 1;
    let Some(end_rel) = html[start..].find("</script>") else {
        return Err("Jawaban situs tidak dikenali.".to_string());
    };
    let body = html[start..start + end_rel].trim();
    let root: Value = serde_json::from_str(body).map_err(|_| "Jawaban situs tidak dikenali.".to_string())?;
    let Some(pins) = root["initialReduxState"]["pins"].as_object() else {
        return Ok(None);
    };
    if debug_enabled() {
        eprintln!("[addon] pinterest id={id} final={final_url} pins={:?}", pins.keys().take(5).collect::<Vec<_>>());
    }
    let pin = pins
        .get(&id)
        .or_else(|| pins.values().find(|pin| pin["images"].is_object() || pin["videos"].is_object()))
        .cloned();
    Ok(pin.map(|pin| (pin, id)))
}

/// Pinterest kadang mengembalikan state kosong (`pins: {}`) di sebagian edge; ulangi beberapa kali.
fn pinterest_fetch(client: &Client, url: &str) -> Result<(Value, String), String> {
    for attempt in 0..5 {
        if let Some(found) = pinterest_fetch_once(client, url)? {
            return Ok(found);
        }
        if attempt < 4 {
            std::thread::sleep(Duration::from_millis(220));
        }
    }
    Err("Pin Pinterest tidak ditemukan.".to_string())
}

fn pinterest_key_height(key: &str) -> Option<u32> {
    let upper = key.to_ascii_uppercase();
    let digits: String = upper.chars().skip_while(|c| !c.is_ascii_digit()).take_while(|c| c.is_ascii_digit()).collect();
    if digits.is_empty() {
        None
    } else {
        digits.parse::<u32>().ok()
    }
}

fn pinterest_media(pin: &Value) -> Result<Extracted, String> {
    let raw_title = pin["title"]
        .as_str()
        .or_else(|| pin["grid_title"].as_str())
        .or_else(|| pin["seo_description"].as_str())
        .or_else(|| pin["description"].as_str())
        .unwrap_or("")
        .trim()
        .to_string();
    let title = if raw_title.is_empty() { "Pinterest".to_string() } else { first_line(&raw_title, 120) };

    let mut formats: Vec<ProbeFormat> = Vec::new();
    let mut sources: Vec<(String, Source)> = Vec::new();
    let mut hls_candidates: Vec<(String, String, Option<u32>)> = Vec::new();
    let mut duration = 0.0f64;
    let mut video_thumbnail: Option<String> = None;

    if let Some(list) = pin["videos"]["video_list"].as_object() {
        let mut entries: Vec<(&String, &Value)> = list.iter().collect();
        entries.sort_by_key(|(key, _)| std::cmp::Reverse(pinterest_key_height(key).unwrap_or(0)));
        for (key, item) in entries {
            let Some(url) = item["url"].as_str() else { continue };
            let width = item["width"].as_u64().unwrap_or(0).min(u32::MAX as u64) as u32;
            let height_json = item["height"].as_u64().unwrap_or(0).min(u32::MAX as u64) as u32;
            let duration_ms = item["duration"].as_f64().unwrap_or(0.0);
            if duration <= 0.0 && duration_ms > 0.0 {
                duration = duration_ms / 1000.0;
            }
            if video_thumbnail.is_none() {
                if let Some(thumb) = item["thumbnail"].as_str() {
                    video_thumbnail = Some(thumb.to_string());
                }
            }
            if url.contains(".mp4") {
                let height = if height_json > 0 { height_json } else { pinterest_key_height(key).unwrap_or(0) };
                let id = format!("pinterest:{key}");
                if formats.iter().any(|f| f.id == id) {
                    continue;
                }
                formats.push(mp4_format(&id, Some(width).filter(|w| *w > 0), Some(height).filter(|h| *h > 0), None));
                sources.push((
                    id,
                    Source::Direct {
                        url: url.to_string(),
                        headers: Vec::new(),
                        container: "mp4".to_string(),
                        mime: "video/mp4".to_string(),
                    },
                ));
            } else if url.contains(".m3u8") && !hls_candidates.iter().any(|(k, _, _)| k == key) {
                hls_candidates.push((key.clone(), url.to_string(), pinterest_key_height(key)));
            }
        }
    }
    if formats.is_empty() {
        for (key, url, height) in hls_candidates {
            let id = format!("pinterest-hls:{key}");
            formats.push(mp4_format(&id, None, height, None));
            sources.push((
                id,
                Source::Hls { url, height, headers: vec![("Referer".to_string(), "https://www.pinterest.com/".to_string())] },
            ));
        }
    }

    let mut thumbnails: Vec<String> = Vec::new();
    let mut pictures: Vec<Vec<String>> = Vec::new();
    if let Some(orig) = pin["images"]["orig"]["url"].as_str() {
        thumbnails.push(orig.to_string());
        if formats.is_empty() {
            let mut candidates = vec![orig.to_string()];
            if let Some(big) = pin["images"]["736x"]["url"].as_str() {
                if big != orig {
                    candidates.push(big.to_string());
                }
            }
            pictures.push(candidates);
        }
    } else if let Some(big) = pin["images"]["736x"]["url"].as_str() {
        thumbnails.push(big.to_string());
        if formats.is_empty() {
            pictures.push(vec![big.to_string()]);
        }
    }
    if thumbnails.is_empty() {
        if let Some(thumb) = video_thumbnail {
            thumbnails.push(thumb);
        }
    }
    if formats.is_empty() && pictures.is_empty() {
        return Err("Tidak ada media di pin ini.".to_string());
    }
    Ok(Extracted { title, duration, thumbnails, formats, pictures, sources })
}

fn extract_pinterest(url: &str) -> Result<Extracted, String> {
    let client = client_with_ua(UA_CHROME)?;
    let (pin, _) = pinterest_fetch(&client, url)?;
    pinterest_media(&pin)
}

// ---------------------------------------------------------------------------
// Snapchat
// ---------------------------------------------------------------------------

fn parse_iso_duration(text: &str) -> f64 {
    let trimmed = text.trim();
    if let Ok(value) = trimmed.parse::<f64>() {
        return value;
    }
    let mut total = 0.0f64;
    let mut number = String::new();
    let mut in_time = false;
    for ch in trimmed.trim_start_matches('P').chars() {
        match ch {
            'T' => in_time = true,
            'H' => {
                total += number.parse::<f64>().unwrap_or(0.0) * 3600.0;
                number.clear();
            }
            'M' if in_time => {
                total += number.parse::<f64>().unwrap_or(0.0) * 60.0;
                number.clear();
            }
            'S' => {
                total += number.parse::<f64>().unwrap_or(0.0);
                number.clear();
            }
            c if c.is_ascii_digit() || c == '.' => number.push(c),
            _ => number.clear(),
        }
    }
    total
}

struct SnapVideo {
    url: String,
    title: String,
    description: String,
    thumbnail: String,
    width: u32,
    height: u32,
    duration: f64,
}

fn snap_from_value(value: &Value) -> Option<SnapVideo> {
    let type_value = &value["@type"];
    let is_video = type_value.as_str() == Some("VideoObject")
        || type_value.as_array().map(|items| items.iter().any(|v| v.as_str() == Some("VideoObject"))).unwrap_or(false);
    if !is_video {
        if let Some(array) = value.as_array() {
            for item in array {
                if let Some(found) = snap_from_value(item) {
                    return Some(found);
                }
            }
        }
        if let Some(graph) = value["@graph"].as_array() {
            for item in graph {
                if let Some(found) = snap_from_value(item) {
                    return Some(found);
                }
            }
        }
        return None;
    }
    let url = value["contentUrl"].as_str()?.to_string();
    let thumbnail = value["thumbnailUrl"]
        .as_str()
        .map(str::to_string)
        .or_else(|| value["thumbnailUrl"].as_array().and_then(|a| a.first()).and_then(|v| v.as_str()).map(str::to_string))
        .unwrap_or_default();
    let number = |key: &str| -> u32 {
        value[key]
            .as_u64()
            .or_else(|| value[key].as_str().and_then(|s| s.parse::<u64>().ok()))
            .unwrap_or(0)
            .min(u32::MAX as u64) as u32
    };
    let duration = value["duration"]
        .as_str()
        .map(parse_iso_duration)
        .or_else(|| value["duration"].as_f64())
        .unwrap_or(0.0);
    Some(SnapVideo {
        url,
        title: value["name"].as_str().unwrap_or("").trim().to_string(),
        description: value["description"].as_str().unwrap_or("").trim().to_string(),
        thumbnail,
        width: number("width"),
        height: number("height"),
        duration,
    })
}

fn json_string_after(html: &str, key: &str) -> Option<String> {
    let needle = format!("\"{key}\":\"");
    let pos = html.find(&needle)?;
    let rest = &html[pos + needle.len()..];
    let mut out = String::new();
    let mut chars = rest.chars().peekable();
    while let Some(ch) = chars.next() {
        if ch == '"' {
            break;
        }
        if ch == '\\' {
            match chars.peek().copied() {
                Some('/') => {
                    chars.next();
                    out.push('/');
                }
                Some('"') => {
                    chars.next();
                    out.push('"');
                }
                Some('u') => {
                    chars.next();
                    let hex: String = chars.by_ref().take(4).collect();
                    if let Ok(code) = u32::from_str_radix(&hex, 16) {
                        if let Some(c) = char::from_u32(code) {
                            out.push(c);
                        }
                    }
                }
                _ => {}
            }
            continue;
        }
        out.push(ch);
    }
    if out.is_empty() { None } else { Some(out) }
}

fn extract_snapchat(url: &str) -> Result<Extracted, String> {
    // Snapchat menolak UA Chrome di halaman Spotlight (403); UA "Mozilla/5.0" polos berhasil.
    let client = client_with_ua(UA_PLAIN)?;
    let (html, _) = get_text(&client, url, &[("Accept", "text/html"), ("Accept-Language", "en-US,en;q=0.9")])?;
    let mut video: Option<SnapVideo> = None;
    let mut cursor = 0usize;
    while let Some(rel) = html[cursor..].find("application/ld+json") {
        let abs = cursor + rel;
        let Some(gt_rel) = html[abs..].find('>') else { break };
        let start = abs + gt_rel + 1;
        let Some(end_rel) = html[start..].find("</script>") else { break };
        let block = html[start..start + end_rel].trim();
        if let Ok(value) = serde_json::from_str::<Value>(block) {
            if let Some(found) = snap_from_value(&value) {
                video = Some(found);
                break;
            }
        }
        cursor = start + end_rel + 9;
    }
    let video = match video {
        Some(found) => found,
        None => match json_string_after(&html, "contentUrl") {
            Some(content_url) => SnapVideo {
                url: content_url,
                title: json_string_after(&html, "embeddedTextCaption").unwrap_or_default(),
                description: String::new(),
                thumbnail: json_string_after(&html, "thumbnailUrl").unwrap_or_default(),
                width: 0,
                height: 0,
                duration: 0.0,
            },
            None => return Err("Video Snapchat tidak ditemukan di halaman ini.".to_string()),
        },
    };
    let title = [video.title.as_str(), video.description.as_str(), "Snapchat Spotlight"]
        .into_iter()
        .find(|v| !v.trim().is_empty())
        .unwrap_or("Snapchat Spotlight")
        .to_string();
    let title = first_line(&title, 120);
    let thumbnails: Vec<String> = if video.thumbnail.is_empty() { Vec::new() } else { vec![video.thumbnail.clone()] };
    let format = ProbeFormat {
        id: "mp4".to_string(),
        kind: "progressive".to_string(),
        container: "mp4".to_string(),
        mime_type: Some("video/mp4".to_string()),
        vcodec: Some("avc1".to_string()),
        acodec: Some("mp4a".to_string()),
        width: Some(video.width).filter(|w| *w > 0),
        height: Some(video.height).filter(|h| *h > 0),
        fps: None,
        kbps: None,
        abr: None,
        size_bytes: None,
        channels: None,
        itag: None,
    };
    let source = Source::Direct {
        url: video.url.clone(),
        headers: vec![("Referer".to_string(), "https://www.snapchat.com/".to_string())],
        container: "mp4".to_string(),
        mime: "video/mp4".to_string(),
    };
    Ok(Extracted {
        title,
        duration: video.duration,
        thumbnails,
        formats: vec![format],
        pictures: Vec::new(),
        sources: vec![("mp4".to_string(), source)],
    })
}

// ---------------------------------------------------------------------------
// Facebook & Threads (upaya halaman publik)
// ---------------------------------------------------------------------------

fn decode_entities(text: &str) -> String {
    text.replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&#x27;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
}

fn html_meta(html: &str, key: &str) -> Option<String> {
    let mut from = 0usize;
    while let Some(pos) = html[from..].find(key) {
        let abs = from + pos;
        let tag_start = html[..abs].rfind("<meta").unwrap_or(abs);
        let tag_end = html[abs..].find('>').map(|p| abs + p).unwrap_or(html.len());
        let tag = &html[tag_start..tag_end];
        if let Some(content_pos) = tag.find("content=") {
            let rest = &tag[content_pos + 8..];
            let quote = rest.chars().next();
            if let Some(quote) = quote {
                if let Some(close) = rest[1..].find(quote) {
                    let value = decode_entities(&rest[1..1 + close]);
                    if !value.trim().is_empty() {
                        return Some(value);
                    }
                }
            }
        }
        from = abs + key.len();
    }
    None
}

fn html_title(html: &str) -> Option<String> {
    let start = html.find("<title")?;
    let gt = html[start..].find('>')? + start + 1;
    let end = html[gt..].find("</title>")? + gt;
    let value = decode_entities(html[gt..end].trim());
    if value.is_empty() { None } else { Some(value) }
}

fn find_media_mp4_urls(html: &str) -> Vec<String> {
    let unescaped = html
        .replace("\\/", "/")
        .replace("\\u0026", "&")
        .replace("\\u0025", "%")
        .replace("\\u003D", "=")
        .replace("\\u003d", "=")
        .replace("\\u003F", "?")
        .replace("\\u003f", "?");
    let mut urls: Vec<String> = Vec::new();
    let mut from = 0usize;
    while let Some(pos) = unescaped[from..].find("https://") {
        let abs = from + pos;
        let rest = &unescaped[abs..];
        let end = rest
            .find(|c: char| c == '"' || c == '\'' || c == '<' || c == '>' || c == '\\' || c.is_whitespace())
            .unwrap_or(rest.len());
        let candidate = &rest[..end];
        let host = candidate.split("://").nth(1).unwrap_or("").split('/').next().unwrap_or("");
        let allowed_host = (host.contains("fbcdn") || host.contains("cdninstagram"))
            && !host.starts_with("static.")
            && !candidate.contains("/rsrc.php");
        if candidate.contains(".mp4") && allowed_host {
            if !urls.iter().any(|u| u == candidate) {
                urls.push(candidate.to_string());
            }
            if urls.len() >= 4 {
                break;
            }
        }
        from = abs + 8;
    }
    urls
}

fn extract_html_media(url: &str, site: CustomSite) -> Result<Extracted, String> {
    let client = client_with_ua(UA_CHROME)?;
    let (html, final_url) = get_text(&client, url, &[("Accept-Language", "en-US,en;q=0.9")])?;
    let fallback_title = site.label();
    let title = html_meta(&html, "og:title")
        .or_else(|| html_title(&html))
        .map(|t| first_line(&t, 120))
        .filter(|t| !t.is_empty())
        .unwrap_or_else(|| fallback_title.to_string());
    let thumbnail = html_meta(&html, "og:image").unwrap_or_default();
    let urls = find_media_mp4_urls(&html);
    if urls.is_empty() {
        return Err(match site {
            CustomSite::Facebook => "Facebook memblokir akses publik untuk link ini. Coba link video publik lain.".to_string(),
            _ => "Postingan Threads ini tidak memuat video publik yang bisa diunduh.".to_string(),
        });
    }
    if debug_enabled() {
        eprintln!("[addon] {} final={} media={:?}", site.label(), final_url, urls.iter().map(|u| u.chars().take(140).collect::<String>()).collect::<Vec<_>>());
    }
    let origin = Url::parse(&final_url).ok().map(|u| u.origin().ascii_serialization());
    let referer = match origin {
        Some(origin) if !origin.is_empty() && origin != "null" => format!("{origin}/"),
        _ => "https://www.facebook.com/".to_string(),
    };
    let mut formats = Vec::new();
    let mut sources = Vec::new();
    for (index, media_url) in urls.into_iter().enumerate() {
        let id = format!("mp4:{index}");
        formats.push(mp4_format(&id, None, None, None));
        sources.push((
            id,
            Source::Direct {
                url: media_url,
                headers: vec![("Referer".to_string(), referer.clone())],
                container: "mp4".to_string(),
                mime: "video/mp4".to_string(),
            },
        ));
    }
    let thumbnails = if thumbnail.is_empty() { Vec::new() } else { vec![thumbnail] };
    Ok(Extracted { title, duration: 0.0, thumbnails, formats, pictures: Vec::new(), sources })
}

// ---------------------------------------------------------------------------
// Entry points
// ---------------------------------------------------------------------------

fn extract(site: CustomSite, url: &str) -> Result<Extracted, String> {
    match site {
        CustomSite::Bluesky => extract_bluesky(url),
        CustomSite::Pinterest => extract_pinterest(url),
        CustomSite::Snapchat => extract_snapchat(url),
        CustomSite::Facebook => extract_html_media(url, site),
        CustomSite::Threads => extract_html_media(url, site),
    }
}

/// Probe untuk situs yang ditangani modul ini; `None` bila URL bukan situs tersebut.
pub fn probe(raw_url: &str) -> Option<String> {
    let site = detect(raw_url)?;
    let url = normalize_url(raw_url);
    let json = match extract(site, &url) {
        Ok(extracted) => ok_json(probe_from(&url, site, extracted)),
        Err(message) => err_json(&message),
    };
    Some(json)
}

/// Unduh untuk situs yang ditangani modul ini; `None` bila URL bukan situs tersebut.
pub fn download(request: &DownloadRequest, out_path: &Path, progress: &ProgressFn) -> Option<String> {
    let site = detect(&request.url)?;
    let url = normalize_url(&request.url);
    let json = match extract(site, &url) {
        Ok(extracted) => finish_download(extracted, request, out_path, progress),
        Err(message) => err_json(&message),
    };
    Some(json)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn detects_supported_hosts() {
        assert_eq!(detect("https://bsky.app/profile/a.bsky.social/post/abc"), Some(CustomSite::Bluesky));
        assert_eq!(detect("pinterest.com/pin/123456/"), Some(CustomSite::Pinterest));
        assert_eq!(detect("https://pin.it/abc"), Some(CustomSite::Pinterest));
        assert_eq!(detect("https://www.snapchat.com/spotlight/W7_x"), Some(CustomSite::Snapchat));
        assert_eq!(detect("https://fb.watch/abc/"), Some(CustomSite::Facebook));
        assert_eq!(detect("https://www.threads.net/@a/post/xyz"), Some(CustomSite::Threads));
        assert_eq!(detect("https://www.youtube.com/watch?v=abc"), None);
        assert_eq!(detect("https://www.dailymotion.com/video/x8pzqor"), None);
    }

    #[test]
    fn parses_iso_duration() {
        assert!((parse_iso_duration("PT5S") - 5.0).abs() < 1e-9);
        assert!((parse_iso_duration("PT1M30.5S") - 90.5).abs() < 1e-9);
        assert!((parse_iso_duration("PT1H2M3S") - 3723.0).abs() < 1e-9);
        assert!((parse_iso_duration("7.5") - 7.5).abs() < 1e-9);
    }

    #[test]
    fn sniffs_image_types() {
        assert_eq!(sniff_image(&[0xFF, 0xD8, 0xFF, 0xE0, 0, 0]), ("image/jpeg", "jpg"));
        assert_eq!(sniff_image(b"\x89PNG\r\n\x1a\n"), ("image/png", "png"));
        assert_eq!(sniff_image(b"RIFF\x00\x00\x00\x00WEBPVP8 "), ("image/webp", "webp"));
        assert_eq!(sniff_image(b"GIF89a"), ("image/gif", "gif"));
    }

    #[test]
    fn parses_pinterest_pin_ids() {
        let url = Url::parse("https://www.pinterest.com/pin/some-slug--288518725620/").unwrap();
        assert_eq!(pinterest_pin_id(&url).as_deref(), Some("288518725620"));
        let url = Url::parse("https://www.pinterest.com/pin/664281013778109217/").unwrap();
        assert_eq!(pinterest_pin_id(&url).as_deref(), Some("664281013778109217"));
        let url = Url::parse("https://www.pinterest.com/ideas/").unwrap();
        assert_eq!(pinterest_pin_id(&url), None);
    }
}
