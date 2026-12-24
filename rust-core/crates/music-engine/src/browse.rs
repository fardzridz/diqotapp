//! Parsing respons Innertube `browse` untuk beranda Alhan:
//! kartu tangga lagu/rilisan baru, serta halaman daftar lagu (playlist, tangga lagu, album).

use crate::search::{parse_song, text_content, thumbnail_url, SearchSong};
use crate::MusicError;
use serde_json::Value;

/// Kartu ringkas dari halaman browse (tangga lagu atau album rilisan baru).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct BrowseCard {
    pub browse_id: String,
    pub title: String,
    pub subtitle: String,
    pub thumbnail_url: String,
}

/// Halaman kumpulan lagu (playlist, tangga lagu, atau album).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct CollectionDetail {
    pub title: String,
    pub subtitle: String,
    pub artist: String,
    pub thumbnail_url: String,
    pub songs: Vec<SearchSong>,
}

/// Parse kartu `musicTwoRowItemRenderer` dari respons `FEmusic_charts` / rilis baru.
pub fn parse_browse_cards_response(json: &str) -> Result<Vec<BrowseCard>, MusicError> {
    let root = parse_root(json, "kartu browse")?;
    let mut renderers = Vec::new();
    collect_by_key(&root, "musicTwoRowItemRenderer", &mut renderers);

    let mut cards: Vec<BrowseCard> = Vec::new();
    for renderer in renderers {
        let Some(browse_id) = card_browse_id(renderer) else {
            continue;
        };
        let title = renderer
            .get("title")
            .map(text_content)
            .unwrap_or_default();
        if title.is_empty() {
            continue;
        }
        if cards.iter().any(|card| card.browse_id == browse_id) {
            continue;
        }
        let subtitle = renderer
            .get("subtitle")
            .map(text_content)
            .unwrap_or_default();
        cards.push(BrowseCard {
            browse_id,
            title,
            subtitle,
            thumbnail_url: thumbnail_url(renderer),
        });
    }
    Ok(cards)
}

fn card_browse_id(renderer: &Value) -> Option<String> {
    const PATHS: [&str; 3] = [
        "/navigationEndpoint/browseEndpoint/browseId",
        "/title/runs/0/navigationEndpoint/browseEndpoint/browseId",
        "/thumbnailRenderer/musicThumbnailRenderer/thumbnailCrop/navigationEndpoint/browseEndpoint/browseId",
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

/// Parse halaman playlist/album/tangga lagu: metadata header + daftar lagu unik.
pub fn parse_collection_response(json: &str) -> Result<CollectionDetail, MusicError> {
    let root = parse_root(json, "koleksi")?;

    let mut headers = Vec::new();
    collect_by_key(&root, "musicResponsiveHeaderRenderer", &mut headers);
    let header = headers.first().copied();

    let mut title = header
        .and_then(|value| value.get("title"))
        .map(text_content)
        .unwrap_or_default();
    let subtitle = header
        .and_then(|value| value.get("subtitle"))
        .map(text_content)
        .unwrap_or_default();
    let artist = header
        .and_then(|value| value.get("straplineTextOne"))
        .map(text_content)
        .unwrap_or_default();

    if title.is_empty() {
        title = root
            .pointer("/microformat/microformatDataRenderer/title")
            .and_then(Value::as_str)
            .unwrap_or("")
            .trim()
            .to_string();
    }
    if title.is_empty() {
        title = root
            .pointer("/header/musicHeaderRenderer/title")
            .map(text_content)
            .unwrap_or_default();
    }

    let mut thumbnail = header.map(thumbnail_url).unwrap_or_default();
    if thumbnail.is_empty() {
        thumbnail = root
            .pointer("/microformat/microformatDataRenderer/thumbnail/thumbnails")
            .and_then(Value::as_array)
            .and_then(|items| {
                items
                    .iter()
                    .max_by_key(|item| {
                        let width = item.get("width").and_then(Value::as_u64).unwrap_or(0);
                        let height = item.get("height").and_then(Value::as_u64).unwrap_or(0);
                        width.saturating_mul(height)
                    })
                    .and_then(|item| item.get("url").and_then(Value::as_str))
            })
            .map(str::to_string)
            .unwrap_or_default();
    }

    let mut renderers = Vec::new();
    collect_by_key(&root, "musicResponsiveListItemRenderer", &mut renderers);
    let mut songs: Vec<SearchSong> = Vec::new();
    for renderer in renderers {
        let Some(mut song) = parse_song(renderer) else {
            continue;
        };
        if songs.iter().any(|existing| existing.video_id == song.video_id) {
            continue;
        }
        if song.artists.is_empty() && !artist.is_empty() {
            song.artists = vec![artist.clone()];
        }
        if song.thumbnail_url.is_empty() && !thumbnail.is_empty() {
            song.thumbnail_url = thumbnail.clone();
        }
        songs.push(song);
    }

    Ok(CollectionDetail {
        title,
        subtitle,
        artist,
        thumbnail_url: thumbnail,
        songs,
    })
}

fn parse_root(json: &str, label: &str) -> Result<Value, MusicError> {
    let root: Value =
        serde_json::from_str(json).map_err(|err| MusicError::InvalidJson(err.to_string()))?;
    if !root.is_object() {
        return Err(MusicError::InvalidResponse(format!(
            "respons {label} harus berupa objek JSON"
        )));
    }
    Ok(root)
}

fn collect_by_key<'a>(value: &'a Value, key: &str, out: &mut Vec<&'a Value>) {
    match value {
        Value::Object(map) => {
            if let Some(renderer) = map.get(key) {
                if renderer.is_object() {
                    out.push(renderer);
                }
            }
            for child in map.values() {
                collect_by_key(child, key, out);
            }
        }
        Value::Array(items) => {
            for item in items {
                collect_by_key(item, key, out);
            }
        }
        _ => {}
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const CARDS_FIXTURE: &str = r#"{
      "contents": { "items": [
        { "musicTwoRowItemRenderer": {
            "thumbnailRenderer": { "musicThumbnailRenderer": { "thumbnail": { "thumbnails": [
              { "url": "https://img.example/small.jpg", "width": 60, "height": 60 },
              { "url": "https://img.example/large.jpg", "width": 544, "height": 544 }
            ] } } },
            "title": { "runs": [ { "text": "Dahlia" } ] },
            "subtitle": { "runs": [ { "text": "Single" }, { "text": " • " }, { "text": "Maman Fvndy" } ] },
            "navigationEndpoint": { "browseEndpoint": { "browseId": "MPREb_album" } }
        } },
        { "musicTwoRowItemRenderer": {
            "title": { "runs": [ { "text": "Dahlia (duplikat)" } ] },
            "navigationEndpoint": { "browseEndpoint": { "browseId": "MPREb_album" } }
        } },
        { "musicTwoRowItemRenderer": {
            "title": { "runs": [ { "text": "Tanpa tujuan" } ] }
        } }
      ] }
    }"#;

    const COLLECTION_FIXTURE: &str = r#"{
      "header": { "musicResponsiveHeaderRenderer": {
        "title": { "runs": [ { "text": "Trending 20 Indonesia" } ] },
        "subtitle": { "runs": [ { "text": "Tangga lagu" }, { "text": " • " }, { "text": "2026" } ] },
        "straplineTextOne": { "runs": [ { "text": "" } ] },
        "thumbnail": { "musicThumbnailRenderer": { "thumbnail": { "thumbnails": [
          { "url": "https://img.example/s.jpg", "width": 60, "height": 60 },
          { "url": "https://img.example/l.jpg", "width": 544, "height": 544 }
        ] } } }
      } },
      "contents": { "items": [
        { "musicResponsiveListItemRenderer": {
            "playlistItemData": { "videoId": "song-one" },
            "thumbnail": { "musicThumbnailRenderer": { "thumbnail": { "thumbnails": [
              { "url": "https://img.example/one.jpg", "width": 400, "height": 225 }
            ] } } },
            "flexColumns": [
              { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Stuck" } ] } } },
              { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "LANY" } ] } } },
              { "musicResponsiveListItemFlexColumnRenderer": { "text": {} } }
            ],
            "fixedColumns": [
              { "musicResponsiveListItemFixedColumnRenderer": { "text": { "runs": [ { "text": "3.51" } ] } } }
            ]
        } },
        { "musicResponsiveListItemRenderer": {
            "playlistItemData": { "videoId": "song-one" },
            "flexColumns": [
              { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Duplikat" } ] } } }
            ]
        } }
      ] }
    }"#;

    const ALBUM_FIXTURE: &str = r#"{
      "header": { "musicResponsiveHeaderRenderer": {
        "title": { "runs": [ { "text": "Dahlia" } ] },
        "subtitle": { "runs": [ { "text": "Single" }, { "text": " • " }, { "text": "2026" } ] },
        "straplineTextOne": { "runs": [ { "text": "Maman Fvndy" } ] }
      } },
      "contents": { "musicShelfRenderer": { "contents": [
        { "musicResponsiveListItemRenderer": {
            "playlistItemData": { "videoId": "album-song" },
            "flexColumns": [
              { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Dahlia" } ] } } },
              { "musicResponsiveListItemFlexColumnRenderer": { "text": {} } },
              { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "173 rb pemutaran" } ] } } }
            ],
            "fixedColumns": [
              { "musicResponsiveListItemFixedColumnRenderer": { "text": { "runs": [ { "text": "4.38" } ] } } }
            ]
        } }
      ] } }
    }"#;

    #[test]
    fn parses_browse_cards_and_skips_duplicates_without_target() {
        let cards = parse_browse_cards_response(CARDS_FIXTURE).expect("kartu valid");
        assert_eq!(cards.len(), 1);
        assert_eq!(cards[0].browse_id, "MPREb_album");
        assert_eq!(cards[0].title, "Dahlia");
        assert_eq!(cards[0].subtitle, "Single • Maman Fvndy");
        assert_eq!(cards[0].thumbnail_url, "https://img.example/large.jpg");
    }

    #[test]
    fn parses_chart_collection_with_dot_durations_and_artists() {
        let detail = parse_collection_response(COLLECTION_FIXTURE).expect("koleksi valid");
        assert_eq!(detail.title, "Trending 20 Indonesia");
        assert_eq!(detail.subtitle, "Tangga lagu • 2026");
        assert!(detail.artist.is_empty());
        assert_eq!(detail.thumbnail_url, "https://img.example/l.jpg");
        assert_eq!(detail.songs.len(), 1);
        let song = &detail.songs[0];
        assert_eq!(song.video_id, "song-one");
        assert_eq!(song.title, "Stuck");
        assert_eq!(song.artists, vec!["LANY".to_string()]);
        assert_eq!(song.duration_seconds, 231);
        assert_eq!(song.thumbnail_url, "https://img.example/one.jpg");
    }

    #[test]
    fn parses_album_collection_and_fills_artist_from_header() {
        let detail = parse_collection_response(ALBUM_FIXTURE).expect("album valid");
        assert_eq!(detail.title, "Dahlia");
        assert_eq!(detail.artist, "Maman Fvndy");
        assert_eq!(detail.songs.len(), 1);
        let song = &detail.songs[0];
        assert_eq!(song.video_id, "album-song");
        assert_eq!(song.artists, vec!["Maman Fvndy".to_string()]);
        assert_eq!(song.duration_seconds, 278);
    }

    #[test]
    fn rejects_invalid_json_and_non_object() {
        assert!(matches!(
            parse_browse_cards_response("{ bukan json"),
            Err(MusicError::InvalidJson(_))
        ));
        assert!(matches!(
            parse_collection_response("[]"),
            Err(MusicError::InvalidResponse(_))
        ));
        assert!(parse_browse_cards_response(r#"{"contents":{}}"#)
            .unwrap()
            .is_empty());
        let empty = parse_collection_response(r#"{}"#).unwrap();
        assert!(empty.title.is_empty());
        assert!(empty.songs.is_empty());
    }
}
