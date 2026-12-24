use crate::MusicAudioTier;
use diqot_music_engine::{library, quality};

#[derive(uniffi::Record)]
pub struct LibraryFile {
    pub key: String,
    pub mime: String,
    pub title: String,
    pub bytes: i64,
    pub added: i64,
    pub song: bool,
}
#[derive(uniffi::Record)]
pub struct LibraryGroup {
    pub keys: Vec<String>,
    pub bytes: i64,
}

#[uniffi::export]
pub fn music_library(
    files: Vec<LibraryFile>,
    public_songs: Vec<String>,
    sort: String,
) -> Vec<LibraryGroup> {
    let files = files
        .into_iter()
        .map(|f| library::Entry {
            key: f.key,
            mime: f.mime,
            title: f.title,
            bytes: f.bytes,
            added: f.added,
            song: f.song,
        })
        .collect();
    library::library(files, public_songs, &sort)
        .into_iter()
        .map(|g| LibraryGroup {
            keys: g.keys,
            bytes: g.bytes,
        })
        .collect()
}

#[uniffi::export]
pub fn music_pause_at_prayer(enabled: bool, prayer: String, reminder: bool, playing: bool) -> bool {
    library::should_pause(enabled, &prayer, reminder, playing)
}
#[uniffi::export]
pub fn music_download_allowed(wifi_only: bool, online: bool, wifi: bool) -> bool {
    library::download_allowed(wifi_only, online, wifi)
}
#[uniffi::export]
pub fn music_tier(
    wifi: bool,
    offline: bool,
    wireless: MusicAudioTier,
    mobile: MusicAudioTier,
    download: MusicAudioTier,
) -> MusicAudioTier {
    library::audio_tier(wifi, offline, wireless, mobile, download)
}
#[derive(uniffi::Record)]
pub struct SourceFormat {
    pub id: String,
    pub kind: String,
    pub container: String,
    pub video: String,
    pub audio: String,
    pub side: i32,
    pub fps: f64,
    pub kbps: Option<f64>,
    pub abr: Option<f64>,
    pub size: i64,
    pub channels: i32,
}
#[derive(uniffi::Record)]
pub struct SourceQuality {
    pub ids: Vec<String>,
    pub container: String,
    pub side: i32,
    pub label: String,
    pub detail: String,
    pub bytes: i64,
}
#[uniffi::export]
pub fn music_qualities(
    formats: Vec<SourceFormat>,
    mode: String,
    av1: bool,
    duration: f64,
) -> Vec<SourceQuality> {
    let formats = formats
        .into_iter()
        .map(|f| quality::Format {
            id: f.id,
            kind: f.kind,
            container: f.container,
            video: f.video.to_ascii_lowercase(),
            audio: f.audio.to_ascii_lowercase(),
            side: f.side,
            fps: f.fps,
            kbps: f.kbps,
            abr: f.abr,
            size: f.size,
            channels: f.channels,
        })
        .collect();
    quality::qualities(formats, &mode, av1, duration)
        .into_iter()
        .map(|q| SourceQuality {
            ids: q.ids,
            container: q.container,
            side: q.side,
            label: q.label,
            detail: q.detail,
            bytes: q.bytes,
        })
        .collect()
}
#[uniffi::export]
pub fn music_preferred_quality(sides: Vec<i32>, limit: i32) -> i32 {
    quality::preferred(&sides, limit)
}
