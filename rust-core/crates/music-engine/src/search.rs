//! Parsing respons Innertube `search` (klien WEB_REMIX) menjadi daftar lagu.
//!
//! Parser sengaja toleran terhadap variasi pembungkus respons: semua node
//! `musicResponsiveListItemRenderer` di pohon JSON diambil, lalu hanya baris yang
//! punya `videoId` (lagu/video) yang dipertahankan; album/playlist/artis dilewati.

use crate::MusicError;
use serde_json::Value;
use std::cmp::Ordering;

/// Filter jenis hasil pencarian (token `params` Innertube, sama dengan Auvalys).
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SearchFilter {
    /// Hanya lagu (default): hasil paling banyak & semuanya playable.
    Songs,
    /// Video musik.
    Videos,
    /// Semua jenis (campuran lagu, video, album, playlist, artis).
    All,
}

/// Token `params` untuk endpoint `search` sesuai filter.
///
/// Nilai diambil dari enum filter Auvalys 5.0.5 (`fv8`). `All` mengembalikan `None`
/// sehingga request tidak menyertakan field `params`.
pub fn search_filter_params(filter: SearchFilter) -> Option<&'static str> {
    match filter {
        SearchFilter::Songs => Some("EgWKAQIIAWoSEAQQAxAFEAkQChAVEA4QEBAR"),
        SearchFilter::Videos => Some("EgWKAQIQAWoSEAQQAxAFEAkQChAVEA4QEBAR"),
        SearchFilter::All => None,
    }
}

/// Satu lagu hasil pencarian (video YouTube Music).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct SearchSong {
    pub video_id: String,
    pub title: String,
    pub artists: Vec<String>,
    pub duration_seconds: u32,
    pub thumbnail_url: String,
}

/// Parse respons Innertube `search` menjadi daftar lagu unik (urutan dipertahankan).
pub fn parse_search_response(json: &str) -> Result<Vec<SearchSong>, MusicError> {
    let root: Value =
        serde_json::from_str(json).map_err(|err| MusicError::InvalidJson(err.to_string()))?;
    if !root.is_object() {
        return Err(MusicError::InvalidResponse(
            "respons pencarian harus berupa objek JSON".to_string(),
        ));
    }

    let mut renderers = Vec::new();
    collect_renderers(&root, &mut renderers);

    let mut songs: Vec<SearchSong> = Vec::new();
    for renderer in renderers {
        let Some(song) = parse_song(renderer) else {
            continue;
        };
        if songs
            .iter()
            .any(|existing| existing.video_id == song.video_id)
        {
            continue;
        }
        songs.push(song);
    }
    Ok(songs)
}

fn collect_renderers<'a>(value: &'a Value, out: &mut Vec<&'a Value>) {
    match value {
        Value::Object(map) => {
            if let Some(renderer) = map.get("musicResponsiveListItemRenderer") {
                if renderer.is_object() {
                    out.push(renderer);
                }
            }
            for child in map.values() {
                collect_renderers(child, out);
            }
        }
        Value::Array(items) => {
            for item in items {
                collect_renderers(item, out);
            }
        }
        _ => {}
    }
}

pub(crate) fn parse_song(renderer: &Value) -> Option<SearchSong> {
    let video_id = find_video_id(renderer)?;
    let title = flex_column_text(renderer, 0);
    if title.is_empty() {
        return None;
    }

    let segments = subtitle_segments(renderer);
    if segments
        .first()
        .is_some_and(|segment| is_skipped_type(segment))
    {
        return None;
    }
    let duration_seconds = segments
        .iter()
        .rev()
        .find_map(|segment| parse_duration_token(segment))
        .unwrap_or(0);

    // Bentuk live WEB_REMIX: ["Lagu", "Artis"] / ["Video", "Kanal", "x ditonton"] → ambil segmen
    // setelah label tipe. Bentuk tanpa label (hasil filter lagu): ["Artis", "Album", "3:45"].
    let artist_start = if segments
        .first()
        .is_some_and(|segment| is_playable_type(segment))
    {
        1
    } else {
        0
    };
    let artists: Vec<String> = segments
        .iter()
        .skip(artist_start)
        .filter(|segment| parse_duration_token(segment).is_none() && !is_metadata_segment(segment))
        .take(1)
        .cloned()
        .collect();

    Some(SearchSong {
        video_id,
        title,
        artists,
        duration_seconds,
        thumbnail_url: thumbnail_url(renderer),
    })
}

fn is_playable_type(segment: &str) -> bool {
    matches!(segment.trim().to_lowercase().as_str(), "lagu" | "video")
}

fn is_skipped_type(segment: &str) -> bool {
    matches!(
        segment.trim().to_lowercase().as_str(),
        "episode" | "podcast" | "acara" | "playlist" | "album" | "profil" | "tangga lagu"
    )
}

fn is_metadata_segment(segment: &str) -> bool {
    let lower = segment.to_lowercase();
    lower.contains("x ditonton")
        || lower.contains("audiens bulanan")
        || lower.contains("pemutaran")
        || lower.contains("jt x")
        || lower.ends_with(" lagu")
}

fn find_video_id(renderer: &Value) -> Option<String> {
    const PATHS: [&str; 3] = [
        "/playlistItemData/videoId",
        "/navigationEndpoint/watchEndpoint/videoId",
        "/overlay/musicItemThumbnailOverlayRenderer/content/musicPlayButtonRenderer/playNavigationEndpoint/watchEndpoint/videoId",
    ];
    for path in PATHS {
        if let Some(value) = renderer.pointer(path).and_then(Value::as_str) {
            let trimmed = value.trim();
            if !trimmed.is_empty() {
                return Some(trimmed.to_string());
            }
        }
    }
    None
}

fn flex_column_text(renderer: &Value, index: usize) -> String {
    let Some(text) = renderer
        .get("flexColumns")
        .and_then(Value::as_array)
        .and_then(|columns| columns.get(index))
        .and_then(|column| column.pointer("/musicResponsiveListItemFlexColumnRenderer/text"))
    else {
        return String::new();
    };
    text_content(text)
}

pub(crate) fn text_content(text: &Value) -> String {
    if let Some(runs) = text.get("runs").and_then(Value::as_array) {
        let joined: String = runs
            .iter()
            .filter_map(|run| run.get("text").and_then(Value::as_str))
            .collect();
        let trimmed = joined.trim();
        if !trimmed.is_empty() {
            return trimmed.to_string();
        }
    }
    text.get("simpleText")
        .and_then(Value::as_str)
        .unwrap_or("")
        .trim()
        .to_string()
}

fn subtitle_segments(renderer: &Value) -> Vec<String> {
    let mut segments = Vec::new();
    if let Some(columns) = renderer.get("flexColumns").and_then(Value::as_array) {
        for column in columns.iter().skip(1) {
            if let Some(text) = column.pointer("/musicResponsiveListItemFlexColumnRenderer/text") {
                segments.extend(column_segments(text));
            }
        }
    }
    if let Some(columns) = renderer.get("fixedColumns").and_then(Value::as_array) {
        for column in columns {
            if let Some(text) = column.pointer("/musicResponsiveListItemFixedColumnRenderer/text") {
                segments.extend(column_segments(text));
            }
        }
    }
    segments
}

fn column_segments(text: &Value) -> Vec<String> {
    let mut segments = Vec::new();
    let mut current = String::new();

    if let Some(runs) = text.get("runs").and_then(Value::as_array) {
        for run in runs {
            let raw = run.get("text").and_then(Value::as_str).unwrap_or("");
            for (index, part) in raw.split('•').enumerate() {
                if index > 0 {
                    push_segment(&mut current, &mut segments);
                }
                current.push_str(part);
            }
        }
    } else if let Some(simple) = text.get("simpleText").and_then(Value::as_str) {
        for part in simple.split('•') {
            let trimmed = part.trim();
            if !trimmed.is_empty() {
                segments.push(trimmed.to_string());
            }
        }
        return segments;
    }
    push_segment(&mut current, &mut segments);
    segments
}

fn push_segment(current: &mut String, segments: &mut Vec<String>) {
    let trimmed = current.trim();
    if !trimmed.is_empty() {
        segments.push(trimmed.to_string());
    }
    current.clear();
}

pub(crate) fn parse_duration_token(token: &str) -> Option<u32> {
    let trimmed = token.trim();
    // `id-ID` pada halaman tangga lagu/album memakai titik (`3.51`), pencarian memakai titik dua.
    let parts: Vec<&str> = trimmed.split([':', '.']).collect();
    if parts.len() != 2 && parts.len() != 3 {
        return None;
    }
    let mut numbers = Vec::with_capacity(parts.len());
    for part in &parts {
        if part.is_empty() || !part.bytes().all(|byte| byte.is_ascii_digit()) {
            return None;
        }
        numbers.push(part.parse::<u32>().ok()?);
    }
    match numbers.as_slice() {
        [minutes, seconds] if *seconds < 60 => minutes.checked_mul(60)?.checked_add(*seconds),
        [hours, minutes, seconds] if *minutes < 60 && *seconds < 60 => hours
            .checked_mul(3600)?
            .checked_add(minutes.checked_mul(60)?)?
            .checked_add(*seconds),
        _ => None,
    }
}

pub(crate) fn thumbnail_url(renderer: &Value) -> String {
    const PATHS: [&str; 2] = [
        "/thumbnail/musicThumbnailRenderer/thumbnail/thumbnails",
        "/thumbnailRenderer/musicThumbnailRenderer/thumbnail/thumbnails",
    ];
    for path in PATHS {
        let Some(items) = renderer.pointer(path).and_then(Value::as_array) else {
            continue;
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
        if let Some((_, url)) = best {
            return url.to_string();
        }
    }
    String::new()
}

/// Susun ulang hasil pencarian: kecocokan kata kunci lebih dulu, lalu lagu individual
/// sebelum kandidat kompilasi yang kecocokannya setara. Urutan relatif hasil dengan
/// kecocokan sama dipertahankan (stabil).
///
/// Deteksi kompilasi mengikuti pola Auvalys: judul dengan 3+ bagian dipisah ` / ` atau
/// ` | `, penanda kompilasi yang jelas pada judul, atau durasi outlier dibanding hasil lain.
pub fn rank_search_results(query: &str, songs: &[SearchSong]) -> Vec<SearchSong> {
    let query_tokens = query_tokens(query);
    let mut ranked: Vec<(usize, &SearchSong, f64, bool)> = songs
        .iter()
        .enumerate()
        .map(|(index, song)| {
            let score = match_score(&query_tokens, song);
            let compilation = is_compilation_candidate(song, songs, index);
            (index, song, score, compilation)
        })
        .collect();
    ranked.sort_by(|left, right| {
        right
            .2
            .partial_cmp(&left.2)
            .unwrap_or(Ordering::Equal)
            .then_with(|| left.3.cmp(&right.3))
            .then_with(|| left.0.cmp(&right.0))
    });
    ranked.into_iter().map(|(_, song, _, _)| song.clone()).collect()
}

fn query_tokens(text: &str) -> Vec<String> {
    let mut tokens: Vec<String> = Vec::new();
    for token in text
        .split(|ch: char| !ch.is_alphanumeric())
        .filter(|part| !part.is_empty())
        .map(str::to_lowercase)
    {
        if !tokens.iter().any(|existing| existing == &token) {
            tokens.push(token);
        }
    }
    tokens
}

fn match_score(query: &[String], song: &SearchSong) -> f64 {
    if query.is_empty() {
        return 0.0;
    }
    let haystack = query_tokens(
        &format!("{} {}", song.title, song.artists.join(" ")),
    );
    let matched = query
        .iter()
        .filter(|token| haystack.iter().any(|word| word == *token))
        .count();
    matched as f64 / query.len() as f64
}

fn is_compilation_candidate(song: &SearchSong, songs: &[SearchSong], index: usize) -> bool {
    let title = song.title.to_lowercase();
    if has_compilation_keyword(&title) || has_many_title_separators(&song.title) {
        return true;
    }
    let duration = song.duration_seconds;
    if duration == 0 {
        return false;
    }
    let mut others: Vec<u32> = songs
        .iter()
        .enumerate()
        .filter(|(other_index, other)| {
            *other_index != index
                && other.video_id != song.video_id
                && other.duration_seconds > 0
        })
        .map(|(_, other)| other.duration_seconds)
        .collect();
    if others.is_empty() {
        return false;
    }
    if others.len() >= 4 {
        others.sort_unstable();
        let q1 = quantile(&others, 0.25);
        let q3 = quantile(&others, 0.75);
        let threshold = q3 + 3.0 * (q3 - q1);
        if f64::from(duration) > threshold {
            return true;
        }
    }
    let max_other = others.iter().copied().max().unwrap_or(0);
    duration > max_other.saturating_mul(3)
}

fn has_compilation_keyword(title_lower: &str) -> bool {
    const MARKERS: [&str; 14] = [
        "full album",
        "kumpulan lagu",
        "kompilasi",
        "compilation",
        "nonstop",
        "non stop",
        "playlist",
        "best of",
        "greatest hits",
        "tanpa iklan",
        "sepanjang masa",
        "album lengkap",
        "top hits",
        "mix lagu",
    ];
    MARKERS.iter().any(|marker| title_lower.contains(marker))
}

fn has_many_title_separators(title: &str) -> bool {
    let chars: Vec<char> = title.chars().collect();
    if chars.len() < 3 {
        return false;
    }
    let separators = (1..chars.len() - 1)
        .filter(|&index| {
            (chars[index] == '/' || chars[index] == '|')
                && chars[index - 1].is_whitespace()
                && chars[index + 1].is_whitespace()
        })
        .count();
    separators >= 2
}

fn quantile(sorted: &[u32], fraction: f64) -> f64 {
    let position = (sorted.len() - 1) as f64 * fraction;
    let lower = position.floor() as usize;
    let upper = position.ceil() as usize;
    let weight = position - lower as f64;
    f64::from(sorted[lower])
        + (f64::from(sorted[upper]) - f64::from(sorted[lower])) * weight
}

#[cfg(test)]
mod tests {
    use super::*;

    fn rank_song(id: &str, title: &str, artist: &str, duration: u32) -> SearchSong {
        SearchSong {
            video_id: id.to_string(),
            title: title.to_string(),
            artists: vec![artist.to_string()],
            duration_seconds: duration,
            thumbnail_url: String::new(),
        }
    }

    #[test]
    fn ranks_individual_song_before_equal_match_compilation() {
        let songs = vec![
            rank_song("album", "Maher Zain Full Album Terbaik", "Maher Zain", 3600),
            rank_song("single", "Rahmatun Lil'Alameen", "Maher Zain", 240),
            rank_song("other", "For The Rest Of My Life", "Maher Zain", 230),
        ];
        let ranked = rank_search_results("maher zain", &songs);
        let ids: Vec<&str> = ranked.iter().map(|song| song.video_id.as_str()).collect();
        assert_eq!(ids, vec!["single", "other", "album"]);
    }

    #[test]
    fn better_keyword_match_stays_ahead_of_compilation() {
        let songs = vec![
            rank_song("album", "Maher Zain Full Album", "Maher Zain", 3600),
            rank_song("single", "Rahmatun Lil'Alameen", "Maher Zain", 240),
        ];
        let ranked = rank_search_results("rahmatun lil'alameen maher zain", &songs);
        assert_eq!(ranked[0].video_id, "single");
        // Tanpa kecocokan kata kunci, urutan stabil dipertahankan.
        let unrelated = rank_search_results("zzz", &songs);
        assert_eq!(unrelated[0].video_id, "single");
    }

    #[test]
    fn detects_title_separators_and_duration_outliers() {
        let songs = vec![
            rank_song("outlier", "Lagu Panjang", "Artis", 1800),
            rank_song("separator", "Lagu Satu / Lagu Dua / Lagu Tiga", "Artis", 200),
            rank_song("a", "Lagu A", "Artis", 180),
            rank_song("b", "Lagu B", "Artis", 190),
            rank_song("c", "Lagu C", "Artis", 210),
        ];
        let ranked = rank_search_results("lagu", &songs);
        let ids: Vec<&str> = ranked.iter().map(|song| song.video_id.as_str()).collect();
        assert_eq!(ids, vec!["a", "b", "c", "outlier", "separator"]);
    }

    #[test]
    fn does_not_flag_remix_as_compilation() {
        let songs = vec![
            rank_song("remix", "Lagu Remix", "Artis", 210),
            rank_song("normal", "Lagu Biasa", "Artis", 200),
        ];
        let ranked = rank_search_results("lagu", &songs);
        assert_eq!(ranked[0].video_id, "remix");
    }

    #[test]
    fn empty_songs_and_empty_query_are_safe() {
        assert!(rank_search_results("maher", &[]).is_empty());
        let songs = vec![rank_song("a", "Satu", "Artis", 200), rank_song("b", "Dua", "Artis", 210)];
        let ranked = rank_search_results("   ", &songs);
        assert_eq!(ranked, songs);
    }

    const SEARCH_FIXTURE: &str = r#"{
      "contents": {
        "tabbedSearchResultsRenderer": {
          "tabs": [
            {
              "tabRenderer": {
                "content": {
                  "sectionListRenderer": {
                    "contents": [
                      {
                        "musicShelfRenderer": {
                          "contents": [
                            {
                              "musicResponsiveListItemRenderer": {
                                "playlistItemData": { "videoId": "song-one" },
                                "thumbnail": {
                                  "musicThumbnailRenderer": {
                                    "thumbnail": {
                                      "thumbnails": [
                                        { "url": "https://img.example/small.jpg", "width": 60, "height": 60 },
                                        { "url": "https://img.example/large.jpg", "width": 544, "height": 544 }
                                      ]
                                    }
                                  }
                                },
                                "flexColumns": [
                                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Lagu Pertama" } ] } } },
                                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                                    { "text": "Artis Satu" },
                                    { "text": " • " },
                                    { "text": "Album A" },
                                    { "text": " • " },
                                    { "text": "4:07" }
                                  ] } } }
                                ],
                                "navigationEndpoint": { "watchEndpoint": { "videoId": "song-one" } }
                              }
                            },
                            {
                              "musicResponsiveListItemRenderer": {
                                "playlistItemData": { "videoId": "song-two" },
                                "flexColumns": [
                                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Lagu Kedua" } ] } } },
                                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "simpleText": "Artis Dua • 1:02:03" } } }
                                ],
                                "fixedColumns": [
                                  { "musicResponsiveListItemFixedColumnRenderer": { "text": { "runs": [ { "text": "1:02:03" } ] } } }
                                ],
                                "thumbnailRenderer": {
                                  "musicThumbnailRenderer": {
                                    "thumbnail": {
                                      "thumbnails": [
                                        { "url": "https://img.example/second.jpg" }
                                      ]
                                    }
                                  }
                                }
                              }
                            },
                            {
                              "musicResponsiveListItemRenderer": {
                                "playlistItemData": { "videoId": "song-one" },
                                "flexColumns": [
                                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Lagu Pertama (duplikat)" } ] } } }
                                ]
                              }
                            }
                          ]
                        }
                      },
                      {
                        "musicShelfRenderer": {
                          "contents": [
                            {
                              "musicResponsiveListItemRenderer": {
                                "navigationEndpoint": { "browseEndpoint": { "browseId": "MPREb_album" } },
                                "flexColumns": [
                                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Sebuah Album" } ] } } },
                                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Album" }, { "text": " • " }, { "text": "2024" } ] } } }
                                ]
                              }
                            }
                          ]
                        }
                      }
                    ]
                  }
                }
              }
            }
          ]
        }
      }
    }"#;

    #[test]
    fn parses_songs_skips_non_songs_and_dedupes() {
        let songs = parse_search_response(SEARCH_FIXTURE).expect("respons pencarian valid");
        assert_eq!(songs.len(), 2);

        assert_eq!(songs[0].video_id, "song-one");
        assert_eq!(songs[0].title, "Lagu Pertama");
        assert_eq!(songs[0].artists, vec!["Artis Satu".to_string()]);
        assert_eq!(songs[0].duration_seconds, 247);
        assert_eq!(songs[0].thumbnail_url, "https://img.example/large.jpg");

        assert_eq!(songs[1].video_id, "song-two");
        assert_eq!(songs[1].title, "Lagu Kedua");
        assert_eq!(songs[1].artists, vec!["Artis Dua".to_string()]);
        assert_eq!(songs[1].duration_seconds, 3723);
        assert_eq!(songs[1].thumbnail_url, "https://img.example/second.jpg");
    }

    #[test]
    fn parses_live_web_remix_rows_with_type_labels() {
        let json = r#"{
          "contents": {
            "sectionListRenderer": { "contents": [ { "musicShelfRenderer": { "contents": [
              { "musicResponsiveListItemRenderer": {
                "playlistItemData": { "videoId": "song-live" },
                "flexColumns": [
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Surat Cinta Untuk Starla" } ] } } },
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                    { "text": "Lagu" }, { "text": " • " }, { "text": "Virgoun" }
                  ] } } }
                ]
              } },
              { "musicResponsiveListItemRenderer": {
                "playlistItemData": { "videoId": "video-live" },
                "flexColumns": [
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Video Musik" } ] } } },
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                    { "text": "Video" }, { "text": " • " }, { "text": "DICARI MUSIC" }, { "text": " • " }, { "text": "40 jt x ditonton" }
                  ] } } }
                ]
              } },
              { "musicResponsiveListItemRenderer": {
                "playlistItemData": { "videoId": "episode-live" },
                "flexColumns": [
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Podcast Episode" } ] } } },
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                    { "text": "Episode" }, { "text": " • " }, { "text": "7 Nov 2025" }
                  ] } } }
                ]
              } },
              { "musicResponsiveListItemRenderer": {
                "playlistItemData": { "videoId": "multi-artist" },
                "flexColumns": [
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Sesi Potret" } ] } } },
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                    { "text": "Lagu" }, { "text": " • " }, { "text": "eńau" }, { "text": " & " }, { "text": "Ari Lesmana" }
                  ] } } }
                ]
              } }
            ] } } ] }
          }
        }"#;
        let songs = parse_search_response(json).expect("respons live valid");
        assert_eq!(songs.len(), 3);

        assert_eq!(songs[0].video_id, "song-live");
        assert_eq!(songs[0].artists, vec!["Virgoun".to_string()]);
        assert_eq!(songs[0].duration_seconds, 0);

        assert_eq!(songs[1].video_id, "video-live");
        assert_eq!(songs[1].artists, vec!["DICARI MUSIC".to_string()]);

        assert_eq!(songs[2].video_id, "multi-artist");
        assert_eq!(songs[2].artists, vec!["eńau & Ari Lesmana".to_string()]);
    }

    #[test]
    fn search_filters_match_innertube_tokens() {
        assert_eq!(
            search_filter_params(SearchFilter::Songs),
            Some("EgWKAQIIAWoSEAQQAxAFEAkQChAVEA4QEBAR")
        );
        assert_eq!(
            search_filter_params(SearchFilter::Videos),
            Some("EgWKAQIQAWoSEAQQAxAFEAkQChAVEA4QEBAR")
        );
        assert_eq!(search_filter_params(SearchFilter::All), None);
    }

    #[test]
    fn parses_songs_filter_rows_without_type_label_and_with_fixed_duration() {
        let json = r#"{
          "contents": {
            "sectionListRenderer": { "contents": [ { "musicShelfRenderer": { "contents": [
              { "musicResponsiveListItemRenderer": {
                "playlistItemData": { "videoId": "song-a" },
                "flexColumns": [
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Cinta" } ] } } },
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                    { "text": "Vina Panduwinata" },
                    { "text": " • " },
                    { "text": "Cinta" },
                    { "text": " • " },
                    { "text": "3:12" }
                  ] } } }
                ]
              } },
              { "musicResponsiveListItemRenderer": {
                "playlistItemData": { "videoId": "song-b" },
                "flexColumns": [
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Lagu Lain" } ] } } },
                  { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                    { "text": "Artis A" }, { "text": " & " }, { "text": "Artis B" }
                  ] } } }
                ],
                "fixedColumns": [
                  { "musicResponsiveListItemFixedColumnRenderer": { "text": { "runs": [ { "text": "4:05" } ] } } }
                ]
              } }
            ] } } ] }
          }
        }"#;
        let songs = parse_search_response(json).expect("respons filter lagu valid");
        assert_eq!(songs.len(), 2);
        assert_eq!(songs[0].video_id, "song-a");
        assert_eq!(songs[0].title, "Cinta");
        assert_eq!(songs[0].artists, vec!["Vina Panduwinata".to_string()]);
        assert_eq!(songs[0].duration_seconds, 192);
        assert_eq!(songs[1].video_id, "song-b");
        assert_eq!(songs[1].artists, vec!["Artis A & Artis B".to_string()]);
        assert_eq!(songs[1].duration_seconds, 245);
    }

    #[test]
    fn parses_empty_result_without_error() {
        let songs = parse_search_response(r#"{"contents":{}}"#).expect("respons kosong");
        assert!(songs.is_empty());
    }

    #[test]
    fn rejects_invalid_json_and_non_object() {
        assert!(matches!(
            parse_search_response("{ bukan json"),
            Err(MusicError::InvalidJson(_))
        ));
        assert!(matches!(
            parse_search_response("[]"),
            Err(MusicError::InvalidResponse(_))
        ));
    }

    #[test]
    fn parses_duration_tokens() {
        assert_eq!(parse_duration_token("3:45"), Some(225));
        assert_eq!(parse_duration_token("0:07"), Some(7));
        assert_eq!(parse_duration_token("1:02:03"), Some(3723));
        assert_eq!(parse_duration_token("3.51"), Some(231));
        assert_eq!(parse_duration_token("1.02.03"), Some(3723));
        assert_eq!(parse_duration_token("3:75"), None);
        assert_eq!(parse_duration_token("3.75"), None);
        assert_eq!(parse_duration_token("1:75:00"), None);
        assert_eq!(parse_duration_token("Album"), None);
        assert_eq!(parse_duration_token(""), None);
    }
}
