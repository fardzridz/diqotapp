//! Aturan pustaka Alhan. URI adalah kunci buram milik Android.
use std::collections::HashSet;

pub struct Entry {
    pub key: String,
    pub mime: String,
    pub title: String,
    pub bytes: i64,
    pub added: i64,
    pub song: bool,
}

#[derive(Default)]
pub struct Group {
    pub keys: Vec<String>,
    pub bytes: i64,
}

pub fn library(mut files: Vec<Entry>, public_songs: Vec<String>, sort: &str) -> [Group; 4] {
    let mut seen: HashSet<String> = public_songs.into_iter().collect();
    let mut groups = [
        Group::default(),
        Group::default(),
        Group::default(),
        Group::default(),
    ];
    files.sort_by_cached_key(|f| {
        (
            if sort == "name" {
                f.title.trim().to_lowercase()
            } else {
                String::new()
            },
            std::cmp::Reverse(if sort == "size" { f.bytes } else { 0 }),
            std::cmp::Reverse(f.added),
            f.key.clone(),
        )
    });
    for f in files {
        if f.key.is_empty() || !seen.insert(f.key.clone()) {
            continue;
        }
        let index = if f.song {
            0
        } else {
            match f
                .mime
                .split('/')
                .next()
                .unwrap_or("")
                .to_ascii_lowercase()
                .as_str()
            {
                "video" => 1,
                "image" => 2,
                "audio" => 3,
                _ => continue,
            }
        };
        let group = &mut groups[index];
        group.bytes = group.bytes.saturating_add(f.bytes.max(0));
        group.keys.push(f.key);
    }
    groups
}

pub fn should_pause(enabled: bool, prayer: &str, reminder: bool, playing: bool) -> bool {
    enabled
        && playing
        && !reminder
        && matches!(prayer, "Fajr" | "Dhuhr" | "Asr" | "Maghrib" | "Isha")
}

pub fn download_allowed(wifi_only: bool, online: bool, wifi: bool) -> bool {
    online && (!wifi_only || wifi)
}

pub fn audio_tier<T>(wifi: bool, offline: bool, wireless: T, mobile: T, download: T) -> T {
    if offline {
        download
    } else if wifi {
        wireless
    } else {
        mobile
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    fn entry(name: &str, mime: &str, bytes: i64) -> Entry {
        Entry {
            key: name.into(),
            title: name.into(),
            mime: mime.into(),
            bytes,
            added: 0,
            song: name.starts_with("song:"),
        }
    }

    #[test]
    fn separates_copies_and_counts_once() {
        let [songs, videos, photos, audio] = library(
            vec![
                entry("song:a", "audio/mp4", 50),
                entry("copy", "audio/mp4", 50),
                entry("mp3", "audio/mpeg", 20),
                entry("mp3", "audio/mpeg", 20),
                entry("clip", "video/webm", 61),
                entry("pic", "image/jpeg", 12),
                entry("bad", "text/html", 8),
            ],
            vec!["copy".into()],
            "new",
        );
        assert_eq!(
            [songs.bytes, videos.bytes, photos.bytes, audio.bytes],
            [50, 61, 12, 20]
        );
        assert_eq!(audio.keys, ["mp3"]);
    }
    #[test]
    fn stable_order_by_date_size_or_title() {
        let list = |sort| {
            library(
                vec![
                    entry("Z", "image/png", 24),
                    entry("a", "image/png", 3),
                    Entry {
                        added: 2,
                        ..entry("b", "image/png", 4)
                    },
                ],
                vec![],
                sort,
            )[2]
            .keys
            .clone()
        };
        assert_eq!(list("name"), ["a", "b", "Z"]);
        assert_eq!(list("size"), ["Z", "b", "a"]);
        assert_eq!(list("new")[0], "b");
    }
    #[test]
    fn pause_only_at_prayer() {
        assert!(should_pause(true, "Fajr", false, true));
        assert!(!should_pause(true, "Imsak", false, true));
        assert!(!should_pause(true, "Fajr", true, true));
        assert!(!should_pause(false, "Asr", false, true));
        assert!(!should_pause(true, "Isha", false, false));
    }
    #[test]
    fn network_preferences() {
        assert!(!download_allowed(true, true, false));
        assert!(!download_allowed(false, false, true));
        assert!(download_allowed(false, true, false));
        assert!(download_allowed(true, true, true));
        assert_eq!(audio_tier(true, false, 1, 2, 3), 1);
        assert_eq!(audio_tier(false, false, 1, 2, 3), 2);
        assert_eq!(audio_tier(true, true, 1, 2, 3), 3);
    }
}
