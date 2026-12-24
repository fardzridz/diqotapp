//! Keputusan radio Alhan. Android memasok kejadian Media3 dan menjalankan permintaan HTTP.
use crate::{RepeatMode, SearchSong};
use std::collections::HashSet;

/// Periksa saat memulai permintaan dan sekali lagi sebelum memakai responsnya.
pub fn autoplay_allowed(
    enabled: bool,
    ended: bool,
    play_when_ready: bool,
    stopped_by_timer: bool,
    repeat: RepeatMode,
    requested_revision: i64,
    active_revision: i64,
) -> bool {
    enabled
        && ended
        && play_when_ready
        && !stopped_by_timer
        && repeat == RepeatMode::Off
        && requested_revision == active_revision
}

/// Pertahankan peringkat penyedia. Lagu awal, antrean dan riwayat sesi tidak diulang.
pub fn recommendations(
    songs: Vec<SearchSong>,
    seed: &str,
    queued: &[String],
    played: &[String],
) -> Vec<SearchSong> {
    let mut seen: HashSet<String> = queued
        .iter()
        .chain(played)
        .map(|id| id.trim().to_owned())
        .collect();
    seen.insert(seed.trim().to_owned());
    songs
        .into_iter()
        .filter_map(|mut song| {
            let id = song.video_id.trim();
            if !(1..=64).contains(&id.len())
                || !id
                    .bytes()
                    .all(|b| b.is_ascii_alphanumeric() || b == b'_' || b == b'-')
                || !seen.insert(id.to_owned())
            {
                return None;
            }
            song.video_id = id.to_owned();
            Some(song)
        })
        .take(50)
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;
    use RepeatMode::{All, Off, One};

    #[test]
    fn only_a_natural_end_of_the_same_session_can_continue() {
        assert!(autoplay_allowed(true, true, true, false, Off, 7, 7));
        // A new request for the very same song still invalidates the old response.
        assert!(!autoplay_allowed(true, true, true, false, Off, 7, 8));
        assert!(!autoplay_allowed(true, true, true, true, Off, 7, 7));
        assert!(!autoplay_allowed(true, true, false, false, Off, 7, 7));
        assert!(!autoplay_allowed(false, true, true, false, Off, 7, 7));
        assert!(!autoplay_allowed(true, false, true, false, Off, 7, 7));
        for repeat in [All, One] {
            assert!(!autoplay_allowed(true, true, true, false, repeat, 7, 7));
        }
    }

    fn song(id: &str) -> SearchSong {
        SearchSong {
            video_id: id.to_string(),
            title: id.to_string(),
            artists: vec![],
            duration_seconds: 0,
            thumbnail_url: String::new(),
        }
    }

    #[test]
    fn skip_seed_queue_history_and_invalid_ids_in_provider_order() {
        let songs = [
            " seed ", "seen", " B-2 ", "queued", "B-2", "", "../x", "A_1",
        ]
        .map(song)
        .to_vec();
        let result = recommendations(songs, "seed", &["queued".into()], &["seen".into()]);
        assert_eq!(
            result.into_iter().map(|s| s.video_id).collect::<Vec<_>>(),
            ["B-2", "A_1"]
        );
        assert!(recommendations(vec![song("a")], "a", &[], &[]).is_empty());
    }

    #[test]
    fn cap_is_applied_after_exclusions() {
        let songs = (0..80).map(|i| song(&i.to_string())).collect();
        let result = recommendations(songs, "0", &[], &[]);
        assert_eq!(result.len(), 50);
        assert_eq!(result[49].video_id, "50");
    }
}
