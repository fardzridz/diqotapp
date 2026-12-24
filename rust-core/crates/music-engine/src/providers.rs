//! Provider identities remain compatible with existing playlist and queue keys.
use crate::SearchSong;
use std::collections::HashSet;

const DEVICE: &str = "device_audio_";
const VIDEO: &str = "youtube_video_";

#[derive(Debug, PartialEq, Eq)]
pub enum Source<'a> {
    Music(&'a str),
    Device { row: i64, added: i64 },
    Video(&'a str),
}

pub(crate) fn video_id(s: &str) -> bool {
    s.len() == 11
        && s.bytes()
            .all(|b| b.is_ascii_alphanumeric() || matches!(b, b'-' | b'_'))
}

pub fn source(key: &str) -> Option<Source<'_>> {
    if let Some(s) = key.strip_prefix(DEVICE) {
        let (a, b) = s.split_once('_')?;
        let (row, added) = (a.parse::<i64>().ok()?, b.parse::<i64>().ok()?);
        return (row > 0 && added >= 0).then_some(Source::Device { row, added });
    }
    if let Some(s) = key.strip_prefix(VIDEO) {
        return video_id(s).then_some(Source::Video(s));
    }
    (!key.is_empty()
        && key.len() <= 64
        && key
            .bytes()
            .all(|b| b.is_ascii_alphanumeric() || matches!(b, b'-' | b'_')))
    .then_some(Source::Music(key))
}

pub struct DeviceRow {
    pub row: i64,
    pub added: i64,
    pub title: String,
    pub artist: String,
    pub filename: String,
    pub duration_ms: i64,
}

pub fn device_library(rows: Vec<DeviceRow>) -> Vec<SearchSong> {
    let mut seen = HashSet::new();
    let mut songs: Vec<_> = rows
        .into_iter()
        .filter_map(|row| {
            if row.row <= 0 || row.added < 0 || !seen.insert(row.row) {
                return None;
            }
            let mut title = row.title.trim();
            if title.is_empty() || title == "<unknown>" {
                title = row
                    .filename
                    .rsplit_once('.')
                    .map_or(&*row.filename, |v| v.0)
                    .trim();
            }
            if title.is_empty() {
                return None;
            }
            let artist = row.artist.trim();
            Some(SearchSong {
                video_id: format!("{DEVICE}{}_{}", row.row, row.added),
                title: title.chars().take(250).collect(),
                artists: if artist.is_empty() || artist == "<unknown>" {
                    vec![]
                } else {
                    vec![artist.chars().take(160).collect()]
                },
                duration_seconds: (row.duration_ms / 1000).clamp(0, 86400) as u32,
                thumbnail_url: format!("content://media/external/audio/media/{}", row.row),
            })
        })
        .collect();
    songs.sort_by_cached_key(|s| s.title.to_lowercase());
    songs
}

pub fn matching_indices(query: &str, songs: &[SearchSong]) -> Vec<u32> {
    let normalized = query.trim().to_lowercase();
    let mut hits: Vec<_> = songs
        .iter()
        .enumerate()
        .filter_map(|(i, s)| {
            let title = s.title.to_lowercase();
            let text = format!("{} {}", title, s.artists.join(" ").to_lowercase());
            normalized
                .split_whitespace()
                .all(|t| text.contains(t))
                .then_some((
                    title != normalized,
                    !title.starts_with(&normalized),
                    i as u32,
                ))
        })
        .collect();
    hits.sort_unstable();
    hits.into_iter().map(|(_, _, i)| i).collect()
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn separates_sources_and_searches_local_metadata() {
        let row = |id| DeviceRow {
            row: id,
            added: 99,
            title: "".into(),
            artist: "Az Zahir".into(),
            filename: "Padang Bulan.flac".into(),
            duration_ms: 3100,
        };
        let list = device_library(vec![row(7), row(7), row(-1)]);
        assert_eq!(list.len(), 1);
        assert_eq!(list[0].title, "Padang Bulan");
        assert_eq!(matching_indices("ZAhir bulan", &list), vec![0]);
        assert!(matching_indices("not here", &list).is_empty());
        assert_eq!(
            source(&list[0].video_id),
            Some(Source::Device { row: 7, added: 99 })
        );
        assert_eq!(source("device_audio_0_0"), None);
        assert_eq!(source("device_audio_3_5/.."), None);
        assert!(matches!(source("oldTrack123"), Some(Source::Music(_))));
    }
}
