use crate::{DiqotError, MusicSong};
use diqot_music_engine::{
    loudness::Leveler,
    providers::{self, Source},
};
use std::sync::{Arc, Mutex};

#[derive(uniffi::Record)]
pub struct MusicDeviceRow {
    pub row: i64,
    pub added: i64,
    pub title: String,
    pub artist: String,
    pub filename: String,
    pub duration_ms: i64,
}

#[derive(uniffi::Record)]
pub struct MusicDeviceKey {
    pub row: i64,
    pub added: i64,
}

#[uniffi::export]
pub fn music_device_key(key: String) -> Option<MusicDeviceKey> {
    match providers::source(&key) {
        Some(Source::Device { row, added }) => Some(MusicDeviceKey { row, added }),
        _ => None,
    }
}

#[uniffi::export]
pub fn music_online_track(key: String) -> bool {
    matches!(providers::source(&key), Some(Source::Music(_)))
}

#[uniffi::export]
pub fn music_device_library(rows: Vec<MusicDeviceRow>) -> Vec<MusicSong> {
    providers::device_library(
        rows.into_iter()
            .map(|r| providers::DeviceRow {
                row: r.row,
                added: r.added,
                title: r.title,
                artist: r.artist,
                filename: r.filename,
                duration_ms: r.duration_ms,
            })
            .collect(),
    )
    .into_iter()
    .map(Into::into)
    .collect()
}

#[uniffi::export]
pub fn music_matching_indices(query: String, songs: Vec<MusicSong>) -> Vec<u32> {
    providers::matching_indices(
        &query,
        &songs.into_iter().map(Into::into).collect::<Vec<_>>(),
    )
}

#[uniffi::export]
pub fn music_youtube_results(json: String) -> Result<Vec<MusicSong>, DiqotError> {
    Ok(diqot_music_engine::video::search(&json)?
        .into_iter()
        .map(Into::into)
        .collect())
}

#[uniffi::export]
pub fn music_video_stream(json: String, id: String) -> Option<String> {
    diqot_music_engine::video::stream(&json, &id)
}

#[derive(uniffi::Object)]
pub struct MusicClip(diqot_music_engine::clip::Clip);

#[uniffi::export]
impl MusicClip {
    pub fn video_id(&self) -> String {
        self.0.id.clone()
    }
    pub fn position_ms(&self, ms: i64) -> i64 {
        diqot_music_engine::clip::position(&self.0.segments, ms)
    }
}

#[uniffi::export]
pub fn music_clip_lookup(json: String, song: MusicSong, direct: bool) -> Option<Arc<MusicClip>> {
    diqot_music_engine::clip::lookup(&json, &song.into(), direct)
        .map(|clip| Arc::new(MusicClip(clip)))
}

#[uniffi::export]
pub fn music_clip_match(song: MusicSong, json: String) -> Option<Arc<MusicClip>> {
    let verified = diqot_music_engine::video::verified_clips(&json).ok()?;
    diqot_music_engine::clip::search_match(&song.into(), &verified)
        .map(|clip| Arc::new(MusicClip(clip)))
}

#[derive(uniffi::Object)]
pub struct MusicLeveler(Mutex<Option<Leveler>>);

#[uniffi::export]
impl MusicLeveler {
    #[uniffi::constructor]
    pub fn new(channels: u32, rate: u32) -> Arc<Self> {
        Arc::new(Self(Mutex::new(Leveler::new(channels, rate))))
    }
    pub fn process(&self, mut pcm: Vec<u8>, enabled: bool) -> Vec<u8> {
        if let Ok(mut guard) = self.0.lock() {
            if let Some(meter) = guard.as_mut() {
                meter.process(&mut pcm, enabled);
            }
        }
        pcm
    }
}
