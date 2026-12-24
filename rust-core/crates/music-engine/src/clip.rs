//! Match a track to a clip without changing the audio queue or its clock.
use crate::{providers::video_id, search::text_content, SearchSong};
use serde_json::Value;

#[derive(Debug, Default)]
pub struct Clip {
    pub id: String,
    pub segments: Vec<(i64, i64, i64)>,
}

fn kind(item: &Value) -> &str {
    item.pointer("/navigationEndpoint/watchEndpoint/watchEndpointMusicSupportedConfigs/watchEndpointMusicConfig/musicVideoType")
        .or_else(|| item.get("musicVideoType")).and_then(Value::as_str).unwrap_or("")
}

fn normalize(s: &str) -> String {
    s.split(|c: char| !c.is_alphanumeric())
        .filter(|s| !s.is_empty())
        .collect::<Vec<_>>()
        .join(" ")
        .to_lowercase()
}

fn still(title: &str) -> bool {
    let t = format!(" {} ", normalize(title));
    [
        " audio ",
        " lyric ",
        " lyrics ",
        " lirik ",
        " visualizer ",
        " visualiser ",
        " art track ",
        " full album ",
        " cover art ",
        " instrumental version ",
    ]
    .iter()
    .any(|v| t.contains(v))
}

fn official(title: &str) -> bool {
    let t = normalize(title);
    [
        "official music video",
        "official video",
        "official mv",
        "video klip resmi",
        "video musik resmi",
        "official music clip",
    ]
    .iter()
    .any(|v| t.contains(v))
}

fn number(v: &Value) -> Option<i64> {
    v.as_i64()
        .or_else(|| v.as_str()?.parse().ok())
        .filter(|n| (0..=86_400_000).contains(n))
}

fn pair(node: &Value, id: &str) -> Option<Clip> {
    let primary = &node["primaryRenderer"]["playlistPanelVideoRenderer"];
    if primary["videoId"] != id || kind(primary) == "MUSIC_VIDEO_TYPE_OMV" {
        return None;
    }
    node["counterpart"].as_array()?.iter().find_map(|link| {
        let item = &link["counterpartRenderer"]["playlistPanelVideoRenderer"];
        let other = item["videoId"].as_str()?;
        let title = text_content(&item["title"]);
        if !video_id(other)
            || other == id
            || still(&title)
            || !matches!(kind(item), "" | "MUSIC_VIDEO_TYPE_OMV")
        {
            return None;
        }
        let mut segments: Vec<_> = link["segmentMap"]["segment"]
            .as_array()
            .into_iter()
            .flatten()
            .filter_map(|s| {
                let a = number(&s["primaryVideoStartTimeMilliseconds"])?;
                let b = number(&s["counterpartVideoStartTimeMilliseconds"])?;
                let len = number(&s["durationMilliseconds"])?;
                (len > 0).then_some((a, b, len))
            })
            .collect();
        segments.sort_unstable();
        Some(Clip {
            id: other.into(),
            segments,
        })
    })
}

fn find(node: &Value, id: &str, art: &mut bool) -> Option<Clip> {
    match node {
        Value::Object(map) => {
            if let Some(wrapper) = map.get("playlistPanelVideoWrapperRenderer") {
                if let Some(clip) = pair(wrapper, id) {
                    return Some(clip);
                }
            }
            if let Some(item) = map
                .get("playlistPanelVideoRenderer")
                .filter(|item| item["videoId"] == id)
            {
                match kind(item) {
                    "MUSIC_VIDEO_TYPE_OMV" if !still(&text_content(&item["title"])) => {
                        return Some(Clip {
                            id: id.into(),
                            ..Default::default()
                        })
                    }
                    "MUSIC_VIDEO_TYPE_ATV" | "MUSIC_VIDEO_TYPE_PODCAST_EPISODE" => *art = true,
                    _ => {}
                }
            }
            map.values().find_map(|v| find(v, id, art))
        }
        Value::Array(arr) => arr.iter().find_map(|v| find(v, id, art)),
        _ => None,
    }
}

pub fn lookup(json: &str, song: &SearchSong, direct: bool) -> Option<Clip> {
    if !video_id(&song.video_id) {
        return None;
    }
    let mut art = false;
    if let Ok(root) = serde_json::from_str::<Value>(json) {
        if let Some(clip) = find(&root, &song.video_id, &mut art) {
            return Some(clip);
        }
    }
    let topic = song
        .artists
        .iter()
        .any(|a| a.to_lowercase().ends_with(" - topic"));
    (!art && !topic && !still(&song.title) && (direct || official(&song.title))).then(|| Clip {
        id: song.video_id.clone(),
        ..Default::default()
    })
}

pub fn search_match(song: &SearchSong, results: &[SearchSong]) -> Option<Clip> {
    let title = normalize(song.title.split(['(', '[']).next()?);
    let artist = normalize(
        song.artists
            .first()?
            .split(['&', ','])
            .next()?
            .trim_end_matches(" - Topic"),
    );
    if title.is_empty() || artist.is_empty() || song.duration_seconds == 0 {
        return None;
    }
    results
        .iter()
        .filter_map(|r| {
            if r.video_id == song.video_id
                || !video_id(&r.video_id)
                || !official(&r.title)
                || still(&r.title)
            {
                return None;
            }
            let delta = r.duration_seconds.abs_diff(song.duration_seconds);
            let name = format!(" {} ", normalize(&r.title));
            let channel = format!(" {} ", normalize(&r.artists.join(" ")));
            let author = format!(" {artist} ");
            if delta > 60.min(song.duration_seconds / 4)
                || r.duration_seconds.saturating_add(10) < song.duration_seconds
                || !name.contains(&format!(" {title} "))
                || !(channel.contains(&author) || name.contains(&author))
            {
                return None;
            }
            for word in [
                " remix ",
                " live ",
                " cover ",
                " karaoke ",
                " sped up ",
                " slowed ",
                " reaction ",
                " fan made ",
                " acoustic ",
                " vocals only ",
                " behind the scenes ",
                " teaser ",
                " trailer ",
            ] {
                if name.contains(word) && !format!(" {} ", normalize(&song.title)).contains(word) {
                    return None;
                }
            }
            Some(((delta, !channel.contains(&author)), r))
        })
        .min_by_key(|(rank, _)| *rank)
        .map(|(_, r)| Clip {
            id: r.video_id.clone(),
            ..Default::default()
        })
}

pub fn position(segments: &[(i64, i64, i64)], ms: i64) -> i64 {
    let entry = segments
        .iter()
        .find(|&&(start, _, len)| ms >= start && ms < start.saturating_add(len))
        .or_else(|| segments.iter().rev().find(|&&(start, _, _)| start <= ms))
        .or_else(|| segments.first());
    entry
        .map_or(ms, |&(start, offset, _)| {
            ms.saturating_sub(start).saturating_add(offset)
        })
        .max(0)
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;
    fn song(title: &str, id: &str) -> SearchSong {
        SearchSong {
            title: title.into(),
            video_id: id.into(),
            artists: vec!["Maher Zain".into()],
            duration_seconds: 205,
            thumbnail_url: String::new(),
        }
    }
    #[test]
    fn matches_only_current_track_and_maps_intro_and_break() {
        let s = song("Qalbi Fil Madinah", "aaaaaaaaaaa");
        let wrapper=json!({"playlistPanelVideoWrapperRenderer":{
            "primaryRenderer":{"playlistPanelVideoRenderer":{"videoId":s.video_id,"musicVideoType":"MUSIC_VIDEO_TYPE_ATV"}},
            "counterpart":[{"counterpartRenderer":{"playlistPanelVideoRenderer":{"videoId":"bbbbbbbbbbb","musicVideoType":"MUSIC_VIDEO_TYPE_OMV"}},
                "segmentMap":{"segment":[{"primaryVideoStartTimeMilliseconds":"5000","counterpartVideoStartTimeMilliseconds":"8000","durationMilliseconds":"1000"},
                {"primaryVideoStartTimeMilliseconds":0,"counterpartVideoStartTimeMilliseconds":1000,"durationMilliseconds":5000}]}}]
        }}).to_string();
        let c = lookup(&wrapper, &s, false).unwrap();
        assert_eq!(c.id, "bbbbbbbbbbb");
        assert_eq!(position(&c.segments, 4000), 5000);
        assert_eq!(position(&c.segments, 5000), 8000);
        assert!(lookup(&wrapper, &song("B", "ccccccccccc"), false).is_none());
    }
    #[test]
    fn missing_pair_does_not_turn_an_album_cover_into_video() {
        let s = song("Qalbi Fil Madinah", "aaaaaaaaaaa");
        assert!(lookup("{}", &s, false).is_none());
        assert!(lookup(r#"{"playlistPanelVideoRenderer":{"videoId":"aaaaaaaaaaa","musicVideoType":"MUSIC_VIDEO_TYPE_ATV"}}"#,&s,true).is_none());
        assert!(lookup("{}", &song("Official Audio", "aaaaaaaaaaa"), true).is_none());
        assert!(lookup("{}", &song("Tutorial", "aaaaaaaaaaa"), true).is_some());
    }
    #[test]
    fn fallback_needs_title_artist_version_and_duration() {
        let s = song("Qalbi Fil Madinah", "aaaaaaaaaaa");
        let mut bad = vec![
            song("Qalbi Fil Madinah (Official Lyric Video)", "bbbbbbbbbbb"),
            song("Qalbi Fil Madinah live (Official Video)", "ccccccccccc"),
            song("Qalbi Fil Madinah (Official Music Video)", "ddddddddddd"),
            song("Qalbi Fil Madinah (Official Video)", "eeeeeeeeeee"),
        ];
        bad[2].artists = vec!["Other".into()];
        bad[3].duration_seconds = 420;
        assert!(search_match(&s, &bad).is_none());
        bad.push(song(
            "Maher Zain - Qalbi Fil Madinah (Official Music Video)",
            "fffffffffff",
        ));
        assert_eq!(search_match(&s, &bad).unwrap().id, "fffffffffff");
    }
}
