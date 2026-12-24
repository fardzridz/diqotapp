//! Diqot's own APK feed. Module data and other GitHub assets are never installable.
use crate::DiqotError;
use serde_json::Value;

const DOWNLOAD: &str = "https://github.com/fardzridz/diqotapp/releases/download/";
const MAX_APK_SIZE: i64 = 512 * 1024 * 1024;

#[derive(Debug, uniffi::Record)]
pub struct AppRelease {
    pub code: i32,
    pub version: String,
    pub size: i64,
    pub sha256: String,
    pub url: String,
}

fn number(s: &str) -> bool {
    !s.is_empty() && s.len() <= 9 && s.bytes().all(|b| b.is_ascii_digit())
}

fn version(tag: &str, preview: bool) -> Option<&str> {
    let v = tag.strip_prefix('v')?;
    let base = if preview {
        let (base, n) = v.split_once("-beta.")?;
        if !number(n) {
            return None;
        }
        base
    } else {
        v
    };
    (base.split('.').count() == 3 && base.split('.').all(number)).then_some(v)
}

#[uniffi::export]
pub fn app_latest_release(
    json: String,
    installed: i32,
    debug: bool,
    include_beta: bool,
) -> Result<Option<AppRelease>, DiqotError> {
    let invalid = || DiqotError::InvalidContent {
        reason: "Data pembaruan Diqot tidak valid.".into(),
    };
    let releases: Vec<Value> = serde_json::from_str(&json).map_err(|_| invalid())?;
    let prefix = if debug {
        "diqot-debug-"
    } else {
        "diqot-release-"
    };
    let mut latest: Option<AppRelease> = None;
    for release in releases {
        if release["draft"] != false {
            continue;
        }
        let Some(preview) = release["prerelease"].as_bool() else {
            continue;
        };
        if preview && !include_beta {
            continue;
        }
        let tag = release["tag_name"].as_str().unwrap_or_default();
        let Some(v) = version(tag, preview) else {
            continue;
        };
        for file in release["assets"].as_array().into_iter().flatten() {
            let name = file["name"].as_str().unwrap_or_default();
            let Some(code) = name
                .strip_prefix(prefix)
                .and_then(|s| s.strip_suffix(".apk"))
                .filter(|s| s.bytes().all(|b| b.is_ascii_digit()))
                .and_then(|s| s.parse::<i32>().ok())
            else {
                continue;
            };
            if code <= installed || latest.as_ref().is_some_and(|r| r.code >= code) {
                continue;
            }
            let url = format!("{DOWNLOAD}{tag}/{name}");
            let size = file["size"].as_i64().ok_or_else(invalid)?;
            let digest = file["digest"]
                .as_str()
                .and_then(|s| s.strip_prefix("sha256:"))
                .ok_or_else(invalid)?;
            if file["state"] != "uploaded"
                || file["browser_download_url"] != url
                || !(1..=MAX_APK_SIZE).contains(&size)
                || digest.len() != 64
                || !digest.bytes().all(|b| b.is_ascii_hexdigit())
            {
                return Err(invalid());
            }
            latest = Some(AppRelease {
                code,
                version: v.into(),
                size,
                sha256: digest.to_ascii_lowercase(),
                url,
            });
        }
    }
    Ok(latest)
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;
    fn entry(tag: &str, name: &str) -> Value {
        json!({"tag_name":tag,"prerelease":tag.contains("beta"),"draft":false,
        "assets":[{"name":name,"size":4000,"digest":format!("sha256:{}","a".repeat(64)),
        "state":"uploaded","browser_download_url":format!("{DOWNLOAD}{tag}/{name}")}]})
    }
    #[test]
    fn chooses_highest_code_only_in_matching_channel() {
        let mut draft = entry("v2.0.0", "diqot-release-22.apk");
        draft["draft"] = json!(true);
        let feed = json!([
            entry("v0.2.0-beta.1", "diqot-release-5.apk"),
            draft,
            entry("v0.1.0", "diqot-release-3.apk"),
            entry("v0.2.0-beta.1", "diqot-debug-9.apk"),
            entry("v0.0.8", "diqot-release-2.apk")
        ])
        .to_string();
        let check = |code, debug, beta| {
            app_latest_release(feed.clone(), code, debug, beta)
                .unwrap()
                .map(|r| r.code)
        };
        assert_eq!(check(1, false, true), Some(5));
        assert_eq!(check(1, false, false), Some(3));
        assert_eq!(check(5, false, true), None);
        assert_eq!(check(6, true, true), Some(9));
        assert_eq!(check(1, true, false), None);
    }
    #[test]
    fn rejects_spoofed_or_incomplete_assets() {
        for (field, v) in [
            ("digest", json!(null)),
            ("digest", json!("sha256:xyz")),
            ("size", json!(0)),
            ("size", json!(MAX_APK_SIZE + 1)),
            ("browser_download_url", json!("https://example.org/x.apk")),
        ] {
            let mut r = entry("v0.2.0-beta.1", "diqot-debug-2.apk");
            r["assets"][0][field] = v;
            assert!(app_latest_release(json!([r]).to_string(), 1, true, true).is_err());
        }
        assert!(app_latest_release("{}".into(), 1, false, true).is_err());
        assert!(app_latest_release("[]".into(), 1, false, true)
            .unwrap()
            .is_none());
        assert!(version("v1.0.0/../bad", false).is_none());
        assert!(version("v1.0.0-beta.1", false).is_none());
    }
}
