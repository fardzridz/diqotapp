//! Native video search and selection for the same IDs as the audio queue.
use crate::{providers::video_id, search::parse_duration_token, MusicError, SearchSong};
use serde_json::Value;
use std::collections::HashSet;

fn text(v: &Value) -> String {
    if let Some(s) = v["simpleText"].as_str() {
        return s.trim().to_owned();
    }
    v["runs"]
        .as_array()
        .into_iter()
        .flatten()
        .filter_map(|run| run["text"].as_str())
        .collect::<String>()
        .trim()
        .to_owned()
}

pub fn search(json: &str) -> Result<Vec<SearchSong>, MusicError> {
    search_rows(json, false)
}

pub fn verified_clips(json: &str) -> Result<Vec<SearchSong>, MusicError> {
    search_rows(json, true)
}

fn search_rows(json: &str, verified_only: bool) -> Result<Vec<SearchSong>, MusicError> {
    let root: Value = serde_json::from_str(json)
        .map_err(|_| MusicError::InvalidJson("Hasil YouTube tidak valid".into()))?;
    let sections = root
        .pointer(
            "/contents/twoColumnSearchResultsRenderer/primaryContents/sectionListRenderer/contents",
        )
        .or_else(|| root.pointer("/contents/sectionListRenderer/contents"))
        .and_then(Value::as_array)
        .ok_or_else(|| MusicError::InvalidResponse("Pencarian YouTube tidak tersedia".into()))?;
    let mut seen = HashSet::new();
    Ok(sections
        .iter()
        .filter_map(|s| s["itemSectionRenderer"]["contents"].as_array())
        .flatten()
        .filter_map(|item| {
            let v = item.get("videoRenderer")?;
            if verified_only
                && !v["ownerBadges"]
                    .as_array()
                    .into_iter()
                    .flatten()
                    .any(|badge| {
                        matches!(
                            badge["metadataBadgeRenderer"]["style"].as_str(),
                            Some("BADGE_STYLE_TYPE_VERIFIED" | "BADGE_STYLE_TYPE_VERIFIED_ARTIST")
                        )
                    })
            {
                return None;
            }
            let id = v["videoId"].as_str()?;
            let title = text(&v["title"]);
            if !video_id(id) || title.is_empty() || !seen.insert(id) {
                return None;
            }
            let artist = ["ownerText", "longBylineText", "shortBylineText"]
                .iter()
                .map(|key| text(&v[*key]))
                .find(|s| !s.is_empty());
            Some(SearchSong {
                video_id: id.into(),
                title,
                artists: artist.into_iter().collect(),
                thumbnail_url: format!("https://i.ytimg.com/vi/{id}/mqdefault.jpg"),
                duration_seconds: parse_duration_token(&text(&v["lengthText"])).unwrap_or_default(),
            })
        })
        .collect())
}

/// Require an available, matching player response. Never derive missing URLs.
pub fn stream(json: &str, id: &str) -> Option<String> {
    let root: Value = serde_json::from_str(json).ok()?;
    if !video_id(id)
        || root["videoDetails"]["videoId"] != id
        || root["playabilityStatus"]["status"] != "OK"
    {
        return None;
    }
    root["streamingData"]["adaptiveFormats"]
        .as_array()?
        .iter()
        .filter_map(|f| {
            let mime = f["mimeType"].as_str()?;
            let avc = mime.starts_with("video/mp4") && mime.contains("avc1");
            if !(avc || mime.starts_with("video/webm") && mime.contains("vp9")) {
                return None;
            }
            let height = f["height"].as_u64()?;
            let url = f["url"].as_str()?;
            let host = url.strip_prefix("https://")?.split_once('/')?.0;
            if !(1..=720).contains(&height)
                || !host.ends_with(".googlevideo.com")
                || !host
                    .bytes()
                    .all(|b| b.is_ascii_alphanumeric() || b".-".contains(&b))
            {
                return None;
            }
            Some((
                (height, avc, f["bitrate"].as_u64().unwrap_or_default()),
                url,
            ))
        })
        .max_by_key(|(rank, _)| *rank)
        .map(|(_, url)| url.to_owned())
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn automatic_search_excludes_unverified_uploads() {
        let fan = json!({"videoRenderer":{"videoId":"aaaaaaaaaaa","title":{"simpleText":"Official Music Video"}}});
        let label = json!({"videoRenderer":{"videoId":"bbbbbbbbbbb","title":{"simpleText":"Official Music Video"},
            "ownerBadges":[{"metadataBadgeRenderer":{"style":"BADGE_STYLE_TYPE_VERIFIED"}}]}});
        let result=json!({"contents":{"sectionListRenderer":{"contents":[{"itemSectionRenderer":{"contents":[fan,label]}}]}}}).to_string();
        assert_eq!(search(&result).unwrap().len(), 2);
        let clips = verified_clips(&result).unwrap();
        assert_eq!(clips.len(), 1);
        assert_eq!(clips[0].video_id, "bbbbbbbbbbb");
    }

    #[test]
    fn results_keep_order_and_reuse_online_ids() {
        let row = json!({"videoRenderer":{"videoId":"abcDEF_1-23","title":{"runs":[{"text":"A"},{"text":" & B"}]},
            "ownerText":{"simpleText":"Channel"},"lengthText":{"simpleText":"1:02:03"}}});
        let root = json!({"contents":{"twoColumnSearchResultsRenderer":{"primaryContents":{"sectionListRenderer":{"contents":[
            {"itemSectionRenderer":{"contents":[{"adSlotRenderer":{}},row,row,{"videoRenderer":{"videoId":"bad/id","title":{"simpleText":"X"}}}]}}
        ]}}}}});
        let items = search(&root.to_string()).unwrap();
        assert_eq!(items.len(), 1);
        assert_eq!(items[0].video_id, "abcDEF_1-23");
        assert_eq!(items[0].artists, ["Channel"]);
        assert_eq!(items[0].title, "A & B");
        assert_eq!(items[0].duration_seconds, 3723);
        assert!(search("{}").is_err());
    }

    #[test]
    fn selects_direct_720p_and_rejects_unavailable_or_wrong_video() {
        let id = "abcdefghijk";
        let f = |h| json!({"mimeType":"video/mp4; codecs=\"avc1\"","height":h,"url":format!("https://x.googlevideo.com/{h}")});
        let mut root = json!({"videoDetails":{"videoId":id},"playabilityStatus":{"status":"OK"},
            "streamingData":{"adaptiveFormats":[f(360),f(720),f(1080)]}});
        assert_eq!(
            stream(&root.to_string(), id).unwrap(),
            "https://x.googlevideo.com/720"
        );
        assert_eq!(stream(&root.to_string(), "aaaaaaaaaaa"), None);
        root["playabilityStatus"]["status"] = json!("LOGIN_REQUIRED");
        assert_eq!(stream(&root.to_string(), id), None);
        root["playabilityStatus"]["status"] = json!("OK");
        root["streamingData"]["adaptiveFormats"] = json!([{"height":720,"mimeType":"video/mp4; codecs=\"avc1\"","url":"file:///x"}, {"height":720,"mimeType":"video/mp4; codecs=\"avc1\"","signatureCipher":"X"}]);
        assert_eq!(stream(&root.to_string(), id), None);
    }
}
