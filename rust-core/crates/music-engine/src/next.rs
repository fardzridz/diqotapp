//! Parsing respons Innertube `next` (antrean radio/mix "lagu serupa").

use crate::search::{parse_duration_token, text_content, SearchSong};
use crate::MusicError;
use serde_json::Value;

/// Ambil kandidat lagu lanjutan dari `playlistPanelVideoRenderer`, unik sesuai urutan.
pub fn parse_next_response(json: &str) -> Result<Vec<SearchSong>, MusicError> {
    let root: Value =
        serde_json::from_str(json).map_err(|err| MusicError::InvalidJson(err.to_string()))?;
    if !root.is_object() {
        return Err(MusicError::InvalidResponse(
            "respons lagu lanjutan harus berupa objek JSON".to_string(),
        ));
    }

    let mut renderers = Vec::new();
    collect_panels(&root, &mut renderers);

    let mut songs: Vec<SearchSong> = Vec::new();
    for renderer in renderers {
        let Some(video_id) = panel_video_id(renderer) else {
            continue;
        };
        let title = renderer
            .get("title")
            .map(text_content)
            .unwrap_or_default();
        if title.is_empty() {
            continue;
        }
        if songs.iter().any(|song| song.video_id == video_id) {
            continue;
        }
        let artists = renderer
            .get("shortBylineText")
            .map(text_content)
            .filter(|text| !text.trim().is_empty())
            .or_else(|| {
                renderer.get("longBylineText").map(text_content).and_then(|text| {
                    text.split('•')
                        .map(str::trim)
                        .find(|part| !part.is_empty())
                        .map(str::to_string)
                })
            })
            .map(|first| {
                first
                    .split('•')
                    .map(str::trim)
                    .find(|part| !part.is_empty())
                    .map(|part| vec![part.to_string()])
                    .unwrap_or_default()
            })
            .unwrap_or_default();
        let duration_seconds = renderer
            .get("lengthText")
            .map(text_content)
            .and_then(|token| parse_duration_token(&token))
            .unwrap_or(0);
        songs.push(SearchSong {
            video_id,
            title,
            artists,
            duration_seconds,
            thumbnail_url: panel_thumbnail(renderer),
        });
    }
    Ok(songs)
}

fn panel_video_id(renderer: &Value) -> Option<String> {
    const PATHS: [&str; 2] = [
        "/videoId",
        "/navigationEndpoint/watchEndpoint/videoId",
    ];
    for path in PATHS {
        let Some(value) = renderer.pointer(path).and_then(Value::as_str) else {
            continue;
        };
        let trimmed = value.trim();
        if !trimmed.is_empty() {
            return Some(trimmed.to_string());
        }
    }
    None
}

fn panel_thumbnail(renderer: &Value) -> String {
    let Some(items) = renderer
        .pointer("/thumbnail/thumbnails")
        .and_then(Value::as_array)
    else {
        return String::new();
    };
    let mut best: Option<(u64, &str)> = None;
    for item in items {
        let Some(url) = item.get("url").and_then(Value::as_str).map(str::trim) else {
            continue;
        };
        if url.is_empty() {
            continue;
        }
        let width = item.get("width").and_then(Value::as_u64).unwrap_or(0);
        let height = item.get("height").and_then(Value::as_u64).unwrap_or(0);
        let area = width.saturating_mul(height);
        if best.is_none_or(|(best_area, _)| area >= best_area) {
            best = Some((area, url));
        }
    }
    best.map(|(_, url)| url.to_string()).unwrap_or_default()
}

fn collect_panels<'a>(value: &'a Value, out: &mut Vec<&'a Value>) {
    match value {
        Value::Object(map) => {
            if let Some(renderer) = map.get("playlistPanelVideoRenderer") {
                if renderer.is_object() {
                    out.push(renderer);
                }
            }
            for child in map.values() {
                collect_panels(child, out);
            }
        }
        Value::Array(items) => {
            for item in items {
                collect_panels(item, out);
            }
        }
        _ => {}
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const NEXT_FIXTURE: &str = r#"{
      "contents": { "items": [
        { "playlistPanelVideoRenderer": {
            "videoId": "seed",
            "title": { "runs": [ { "text": "Stuck" } ] },
            "shortBylineText": { "runs": [ { "text": "LANY" } ] },
            "longBylineText": { "runs": [ { "text": "LANY" }, { "text": " • " }, { "text": "3,5 jt x ditonton" } ] },
            "lengthText": { "runs": [ { "text": "3.51" } ] },
            "thumbnail": { "thumbnails": [
              { "url": "https://img.example/small.jpg", "width": 400, "height": 225 },
              { "url": "https://img.example/large.jpg", "width": 853, "height": 479 }
            ] }
        } },
        { "playlistPanelVideoRenderer": {
            "title": { "runs": [ { "text": "Hannah Montana" } ] },
            "shortBylineText": { "runs": [ { "text": "Rex Orange County" } ] },
            "lengthText": { "runs": [ { "text": "3:34" } ] },
            "navigationEndpoint": { "watchEndpoint": { "videoId": "next-song" } },
            "thumbnail": { "thumbnails": [
              { "url": "https://img.example/next.jpg", "width": 400, "height": 225 }
            ] }
        } },
        { "playlistPanelVideoRenderer": {
            "videoId": "seed",
            "title": { "runs": [ { "text": "Duplikat" } ] }
        } },
        { "playlistPanelVideoRenderer": {
            "videoId": "no-title"
        } },
        { "playlistPanelVideoRenderer": {
            "videoId": "fallback-artist",
            "title": { "simpleText": "Mean It" },
            "longBylineText": { "runs": [ { "text": "Lauv & LANY" }, { "text": " • " }, { "text": "137 jt x ditonton" } ] }
        } }
      ] }
    }"#;

    #[test]
    fn parses_panel_candidates_and_dedupes() {
        let songs = parse_next_response(NEXT_FIXTURE).expect("respons next valid");
        assert_eq!(songs.len(), 3);

        assert_eq!(songs[0].video_id, "seed");
        assert_eq!(songs[0].title, "Stuck");
        assert_eq!(songs[0].artists, vec!["LANY".to_string()]);
        assert_eq!(songs[0].duration_seconds, 231);
        assert_eq!(songs[0].thumbnail_url, "https://img.example/large.jpg");

        assert_eq!(songs[1].video_id, "next-song");
        assert_eq!(songs[1].title, "Hannah Montana");
        assert_eq!(songs[1].artists, vec!["Rex Orange County".to_string()]);
        assert_eq!(songs[1].duration_seconds, 214);
        assert_eq!(songs[1].thumbnail_url, "https://img.example/next.jpg");

        assert_eq!(songs[2].video_id, "fallback-artist");
        assert_eq!(songs[2].artists, vec!["Lauv & LANY".to_string()]);
    }

    #[test]
    fn rejects_invalid_json_and_non_object() {
        assert!(matches!(
            parse_next_response("{ bukan json"),
            Err(MusicError::InvalidJson(_))
        ));
        assert!(matches!(
            parse_next_response("[]"),
            Err(MusicError::InvalidResponse(_))
        ));
        assert!(parse_next_response(r#"{"contents":{}}"#).unwrap().is_empty());
    }
}
