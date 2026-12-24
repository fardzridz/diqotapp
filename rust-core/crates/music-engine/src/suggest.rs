//! Parsing saran pencarian Innertube (`music/get_search_suggestions`).
//!
//! Respons berisi beberapa bagian: saran teks (`searchSuggestionRenderer`) dan kartu
//! musik (lagu/artis/playlist). Parser ini mengambil saran teks saja, unik, sesuai urutan.

use crate::MusicError;
use serde_json::Value;

/// Parse respons `music/get_search_suggestions` menjadi daftar saran teks.
pub fn parse_search_suggestions(json: &str) -> Result<Vec<String>, MusicError> {
    let root: Value =
        serde_json::from_str(json).map_err(|err| MusicError::InvalidJson(err.to_string()))?;
    if !root.is_object() {
        return Err(MusicError::InvalidResponse(
            "respons saran harus berupa objek JSON".to_string(),
        ));
    }

    let mut renderers = Vec::new();
    collect_suggestions(&root, &mut renderers);

    let mut suggestions: Vec<String> = Vec::new();
    let mut seen: Vec<String> = Vec::new();
    for renderer in renderers {
        let Some(text) = suggestion_text(renderer) else {
            continue;
        };
        let key = text.to_lowercase();
        if seen.iter().any(|existing| existing == &key) {
            continue;
        }
        seen.push(key);
        suggestions.push(text);
    }
    Ok(suggestions)
}

fn collect_suggestions<'a>(value: &'a Value, out: &mut Vec<&'a Value>) {
    match value {
        Value::Object(map) => {
            if let Some(renderer) = map.get("searchSuggestionRenderer") {
                if renderer.is_object() {
                    out.push(renderer);
                }
            }
            for child in map.values() {
                collect_suggestions(child, out);
            }
        }
        Value::Array(items) => {
            for item in items {
                collect_suggestions(item, out);
            }
        }
        _ => {}
    }
}

fn suggestion_text(renderer: &Value) -> Option<String> {
    let from_runs = renderer
        .get("suggestion")
        .map(text_value)
        .unwrap_or_default();
    let fallback = renderer
        .pointer("/navigationEndpoint/searchEndpoint/query")
        .and_then(Value::as_str)
        .unwrap_or("");
    let trimmed = if from_runs.trim().is_empty() {
        fallback.trim()
    } else {
        from_runs.trim()
    };
    if trimmed.is_empty() {
        None
    } else {
        Some(trimmed.to_string())
    }
}

fn text_value(value: &Value) -> String {
    if let Some(runs) = value.get("runs").and_then(Value::as_array) {
        return runs
            .iter()
            .filter_map(|run| run.get("text").and_then(Value::as_str))
            .collect();
    }
    value
        .get("simpleText")
        .and_then(Value::as_str)
        .unwrap_or("")
        .to_string()
}

#[cfg(test)]
mod tests {
    use super::*;

    const SUGGESTION_FIXTURE: &str = r#"{
      "contents": [
        {
          "searchSuggestionsSectionRenderer": {
            "contents": [
              { "searchSuggestionRenderer": {
                  "suggestion": { "runs": [
                    { "text": "maher", "bold": true }, { "text": " zain" }
                  ] },
                  "navigationEndpoint": { "searchEndpoint": { "query": "maher zain" } }
              } },
              { "searchSuggestionRenderer": {
                  "suggestion": { "simpleText": "maher zain full album" }
              } },
              { "searchSuggestionRenderer": {
                  "navigationEndpoint": { "searchEndpoint": { "query": "Maher Zain qalbi fil madina" } }
              } },
              { "searchSuggestionRenderer": {
                  "suggestion": { "runs": [ { "text": "  " } ] }
              } }
            ]
          }
        },
        {
          "searchSuggestionsSectionRenderer": {
            "contents": [
              { "musicResponsiveListItemRenderer": {
                  "playlistItemData": { "videoId": "E6Fmal_PeM8" },
                  "flexColumns": [
                    { "musicResponsiveListItemFlexColumnRenderer": { "text": { "simpleText": "For the Rest of My Life" } } }
                  ]
              } },
              { "searchSuggestionRenderer": {
                  "suggestion": { "runs": [ { "text": "MAHER ZAIN" } ] }
              } }
            ]
          }
        }
      ]
    }"#;

    #[test]
    fn parses_text_suggestions_in_order_and_dedupes() {
        let suggestions = parse_search_suggestions(SUGGESTION_FIXTURE).expect("saran valid");
        assert_eq!(
            suggestions,
            vec![
                "maher zain",
                "maher zain full album",
                "Maher Zain qalbi fil madina",
            ]
        );
    }

    #[test]
    fn empty_or_unknown_response_returns_no_suggestions() {
        assert!(parse_search_suggestions(r#"{"contents":[]}"#)
            .unwrap()
            .is_empty());
        assert!(parse_search_suggestions(r#"{}"#).unwrap().is_empty());
    }

    #[test]
    fn rejects_invalid_json_and_non_object() {
        assert!(matches!(
            parse_search_suggestions("{ bukan json"),
            Err(MusicError::InvalidJson(_))
        ));
        assert!(matches!(
            parse_search_suggestions("[]"),
            Err(MusicError::InvalidResponse(_))
        ));
    }
}
