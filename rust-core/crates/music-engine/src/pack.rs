//! Validasi manifest & paket data modul Musik (format 1).
//!
//! Paket modul adalah data JSON (bukan kode): konfigurasi klien YouTube Music
//! (Innertube), konfigurasi audio, kategori beranda, dan flag fitur.

use crate::MusicError;
use serde::Deserialize;
use std::collections::BTreeMap;

/// Format manifest & paket yang didukung engine ini.
pub const SUPPORTED_MODULE_FORMAT: u32 = 1;

const MAX_MANIFEST_CHARS: usize = 8_192;
const MAX_PACK_CHARS: usize = 512_000;
const MAX_PACK_BYTES: u64 = 2 * 1024 * 1024;
const MAX_QUERIES: usize = 20;
const MAX_QUERY_CHARS: usize = 80;
const MAX_ITAGS: usize = 32;
const MAX_FLAGS: usize = 32;

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct ManifestFile {
    format: u32,
    version: String,
    pack_url: String,
    sha256: String,
    size_bytes: u64,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct PackFile {
    format: u32,
    module_id: String,
    version: String,
    released_at: String,
    min_app_version: String,
    youtube_music: YoutubeMusicFile,
    #[serde(default)]
    audio: AudioFile,
    #[serde(default)]
    home: HomeFile,
    #[serde(default)]
    flags: BTreeMap<String, bool>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct YoutubeMusicFile {
    client_name: u32,
    client_version: String,
    user_agent: String,
    #[serde(default)]
    visitor_data: Option<String>,
    #[serde(default)]
    client_label: Option<String>,
    #[serde(default)]
    client_host: Option<String>,
    #[serde(default)]
    player: Option<PlayerClientFile>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct PlayerClientFile {
    client_name: u32,
    client_label: String,
    client_version: String,
    user_agent: String,
    host: String,
    #[serde(default)]
    visitor_data: Option<String>,
    #[serde(default)]
    device_make: Option<String>,
    #[serde(default)]
    device_model: Option<String>,
    #[serde(default)]
    os_name: Option<String>,
    #[serde(default)]
    os_version: Option<String>,
}

#[derive(Debug, Default, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct AudioFile {
    #[serde(default)]
    preferred_itags: Vec<u32>,
}

#[derive(Debug, Default, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct HomeFile {
    #[serde(default)]
    queries: Vec<String>,
}

/// Manifest paket modul (file kecil di URL statis).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct MusicModuleManifest {
    pub format: u32,
    pub version: String,
    pub pack_url: String,
    pub sha256: String,
    pub size_bytes: u64,
}

/// Klien Innertube alternatif untuk endpoint `player` (mis. IOS_PRODUCER) bila klien utama ditolak.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PlayerClientConfig {
    pub client_name: u32,
    pub client_label: String,
    pub client_version: String,
    pub user_agent: String,
    pub host: String,
    pub visitor_data: Option<String>,
    pub device_make: Option<String>,
    pub device_model: Option<String>,
    pub os_name: Option<String>,
    pub os_version: Option<String>,
}

/// Konfigurasi klien YouTube Music (Innertube) dari paket modul.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct YoutubeMusicConfig {
    pub client_name: u32,
    pub client_version: String,
    pub user_agent: String,
    pub visitor_data: Option<String>,
    /// Nama klien di `context.client.clientName` (default `WEB_REMIX`).
    pub client_label: String,
    /// Host endpoint Innertube pencarian (default `music.youtube.com`).
    pub client_host: String,
    /// Klien khusus endpoint `player` bila klien utama ditolak.
    pub player: Option<PlayerClientConfig>,
}

/// Konfigurasi audio dari paket modul.
#[derive(Debug, Clone, PartialEq, Eq, Default)]
pub struct MusicAudioConfig {
    pub preferred_itags: Vec<u32>,
}

/// Konfigurasi beranda dari paket modul.
#[derive(Debug, Clone, PartialEq, Eq, Default)]
pub struct MusicHomeConfig {
    pub queries: Vec<String>,
}

/// Paket data modul Musik yang sudah tervalidasi dan dinormalisasi.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct MusicPack {
    pub format: u32,
    pub module_id: String,
    pub version: String,
    pub released_at: String,
    pub min_app_version: String,
    pub youtube_music: YoutubeMusicConfig,
    pub audio: MusicAudioConfig,
    pub home: MusicHomeConfig,
    pub flags: BTreeMap<String, bool>,
}

fn invalid(reason: impl Into<String>) -> MusicError {
    MusicError::InvalidPack(reason.into())
}

fn require_text(raw: &str, label: &str, max_chars: usize) -> Result<String, MusicError> {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return Err(invalid(format!("{label} wajib diisi")));
    }
    if trimmed.chars().count() > max_chars {
        return Err(invalid(format!("{label} maksimal {max_chars} karakter")));
    }
    if trimmed.chars().any(char::is_control) {
        return Err(invalid(format!("{label} mengandung karakter tidak valid")));
    }
    Ok(trimmed.to_string())
}

fn optional_text(
    raw: Option<&str>,
    label: &str,
    max_chars: usize,
) -> Result<Option<String>, MusicError> {
    match raw.map(str::trim) {
        Some(value) if !value.is_empty() => {
            if value.chars().count() > max_chars || value.chars().any(char::is_control) {
                return Err(invalid(format!("{label} tidak valid")));
            }
            Ok(Some(value.to_string()))
        }
        _ => Ok(None),
    }
}

fn validate_host(raw: &str, label: &str) -> Result<String, MusicError> {
    let trimmed = raw.trim();
    let valid = !trimmed.is_empty()
        && trimmed.len() <= 100
        && trimmed
            .bytes()
            .all(|byte| byte.is_ascii_alphanumeric() || matches!(byte, b'.' | b'-'))
        && !trimmed.starts_with('.')
        && !trimmed.ends_with('.');
    if !valid {
        return Err(invalid(format!(
            "{label} harus berupa nama host tanpa skema (mis. music.youtube.com)"
        )));
    }
    Ok(trimmed.to_string())
}

fn validate_player_client(file: &PlayerClientFile) -> Result<PlayerClientConfig, MusicError> {
    if !(1..=1000).contains(&file.client_name) {
        return Err(invalid("youtubeMusic.player.clientName tidak valid"));
    }
    Ok(PlayerClientConfig {
        client_name: file.client_name,
        client_label: require_text(&file.client_label, "youtubeMusic.player.clientLabel", 32)?,
        client_version: require_text(
            &file.client_version,
            "youtubeMusic.player.clientVersion",
            64,
        )?,
        user_agent: require_text(&file.user_agent, "youtubeMusic.player.userAgent", 300)?,
        host: validate_host(&file.host, "youtubeMusic.player.host")?,
        visitor_data: optional_text(
            file.visitor_data.as_deref(),
            "youtubeMusic.player.visitorData",
            256,
        )?,
        device_make: optional_text(
            file.device_make.as_deref(),
            "youtubeMusic.player.deviceMake",
            64,
        )?,
        device_model: optional_text(
            file.device_model.as_deref(),
            "youtubeMusic.player.deviceModel",
            64,
        )?,
        os_name: optional_text(file.os_name.as_deref(), "youtubeMusic.player.osName", 64)?,
        os_version: optional_text(
            file.os_version.as_deref(),
            "youtubeMusic.player.osVersion",
            64,
        )?,
    })
}

/// Parse dan validasi manifest paket modul. `sha256` dinormalisasi ke huruf kecil.
pub fn parse_module_manifest(json: &str) -> Result<MusicModuleManifest, MusicError> {
    if json.len() > MAX_MANIFEST_CHARS {
        return Err(invalid("manifest terlalu besar"));
    }
    let file: ManifestFile = serde_json::from_str(json)
        .map_err(|err| invalid(format!("gagal membaca JSON manifest: {err}")))?;

    if file.format != SUPPORTED_MODULE_FORMAT {
        return Err(invalid(format!(
            "format manifest {} tidak didukung; versi yang didukung: {}",
            file.format, SUPPORTED_MODULE_FORMAT
        )));
    }
    let version = require_text(&file.version, "version", 32)?;

    let pack_url = file.pack_url.trim();
    let host = pack_url
        .strip_prefix("https://")
        .and_then(|rest| rest.split('/').next())
        .unwrap_or("");
    if pack_url.len() > 2048
        || host.is_empty()
        || host.contains(char::is_whitespace)
        || pack_url.chars().any(char::is_control)
    {
        return Err(invalid("packUrl harus berupa URL https:// yang valid"));
    }

    let sha256 = file.sha256.trim().to_ascii_lowercase();
    if sha256.len() != 64 || !sha256.bytes().all(|byte| byte.is_ascii_hexdigit()) {
        return Err(invalid("sha256 harus berupa 64 karakter heksadesimal"));
    }
    if file.size_bytes == 0 || file.size_bytes > MAX_PACK_BYTES {
        return Err(invalid(format!(
            "sizeBytes harus di antara 1 dan {MAX_PACK_BYTES} byte"
        )));
    }

    Ok(MusicModuleManifest {
        format: file.format,
        version,
        pack_url: pack_url.to_string(),
        sha256,
        size_bytes: file.size_bytes,
    })
}

/// Parse, validasi, dan normalisasi paket data modul Musik (format 1).
pub fn validate_music_pack(json: &str) -> Result<MusicPack, MusicError> {
    if json.len() > MAX_PACK_CHARS {
        return Err(invalid("paket modul terlalu besar"));
    }
    let file: PackFile = serde_json::from_str(json)
        .map_err(|err| invalid(format!("gagal membaca JSON paket: {err}")))?;

    if file.format != SUPPORTED_MODULE_FORMAT {
        return Err(invalid(format!(
            "format paket {} tidak didukung; versi yang didukung: {}",
            file.format, SUPPORTED_MODULE_FORMAT
        )));
    }
    if file.module_id.trim() != "music" {
        return Err(invalid("moduleId harus \"music\""));
    }
    let version = require_text(&file.version, "version", 32)?;
    let released_at = require_text(&file.released_at, "releasedAt", 32)?;
    let min_app_version = require_text(&file.min_app_version, "minAppVersion", 32)?;

    let youtube = &file.youtube_music;
    if !(1..=1000).contains(&youtube.client_name) {
        return Err(invalid("youtubeMusic.clientName tidak valid"));
    }
    let client_version = require_text(&youtube.client_version, "youtubeMusic.clientVersion", 64)?;
    let user_agent = require_text(&youtube.user_agent, "youtubeMusic.userAgent", 300)?;
    let visitor_data = match youtube.visitor_data.as_deref().map(str::trim) {
        Some(raw) if !raw.is_empty() => {
            if raw.chars().count() > 256 || raw.chars().any(char::is_control) {
                return Err(invalid("youtubeMusic.visitorData tidak valid"));
            }
            Some(raw.to_string())
        }
        _ => None,
    };
    let client_label = match youtube.client_label.as_deref().map(str::trim) {
        Some(raw) if !raw.is_empty() => require_text(raw, "youtubeMusic.clientLabel", 32)?,
        _ => "WEB_REMIX".to_string(),
    };
    let client_host = match youtube.client_host.as_deref().map(str::trim) {
        Some(raw) if !raw.is_empty() => validate_host(raw, "youtubeMusic.clientHost")?,
        _ => "music.youtube.com".to_string(),
    };
    let player = match &youtube.player {
        Some(file) => Some(validate_player_client(file)?),
        None => None,
    };

    let mut preferred_itags = Vec::new();
    for itag in file.audio.preferred_itags {
        if itag == 0 || itag > 10_000 {
            return Err(invalid(format!(
                "audio.preferredItags berisi itag tidak valid: {itag}"
            )));
        }
        if !preferred_itags.contains(&itag) {
            if preferred_itags.len() >= MAX_ITAGS {
                return Err(invalid(format!(
                    "audio.preferredItags maksimal {MAX_ITAGS} entri"
                )));
            }
            preferred_itags.push(itag);
        }
    }

    let mut queries: Vec<String> = Vec::new();
    for raw in file.home.queries {
        let query = raw.trim();
        if query.is_empty() {
            continue;
        }
        if query.chars().count() > MAX_QUERY_CHARS {
            return Err(invalid(format!(
                "home.queries berisi kueri lebih dari {MAX_QUERY_CHARS} karakter"
            )));
        }
        if query.chars().any(char::is_control) {
            return Err(invalid("home.queries mengandung karakter tidak valid"));
        }
        if !queries.iter().any(|existing| existing == query) {
            if queries.len() >= MAX_QUERIES {
                return Err(invalid(format!(
                    "home.queries maksimal {MAX_QUERIES} entri"
                )));
            }
            queries.push(query.to_string());
        }
    }

    if file.flags.len() > MAX_FLAGS {
        return Err(invalid(format!("flags maksimal {MAX_FLAGS} entri")));
    }
    let mut flags = BTreeMap::new();
    for (raw_key, enabled) in file.flags {
        let key = raw_key.trim();
        if key.is_empty() || key.chars().count() > 40 || key.chars().any(char::is_control) {
            return Err(invalid("flags berisi nama yang tidak valid"));
        }
        flags.insert(key.to_string(), enabled);
    }

    Ok(MusicPack {
        format: file.format,
        module_id: "music".to_string(),
        version,
        released_at,
        min_app_version,
        youtube_music: YoutubeMusicConfig {
            client_name: youtube.client_name,
            client_version,
            user_agent,
            visitor_data,
            client_label,
            client_host,
            player,
        },
        audio: MusicAudioConfig { preferred_itags },
        home: MusicHomeConfig { queries },
        flags,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    const VALID_SHA: &str = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    fn manifest_json() -> String {
        format!(
            r#"{{
              "format": 1,
              "version": "1.0.0",
              "packUrl": "https://example.com/diqot/music-module.json",
              "sha256": "{VALID_SHA}",
              "sizeBytes": 1234
            }}"#
        )
    }

    fn pack_json() -> String {
        r#"{
          "format": 1,
          "moduleId": "music",
          "version": "1.0.0",
          "releasedAt": "2026-12-23",
          "minAppVersion": "0.2.0",
          "youtubeMusic": {
            "clientName": 67,
            "clientVersion": "1.20260707.12.00",
            "userAgent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
            "visitorData": null
          },
          "audio": { "preferredItags": [140, 251, 140] },
          "home": { "queries": ["  Lagu populer Indonesia  ", "", "Lagu populer Indonesia", "Murottal"] },
          "flags": { "offline_download": true }
        }"#
        .to_string()
    }

    #[test]
    fn parses_valid_manifest() {
        let manifest = parse_module_manifest(&manifest_json()).expect("manifest valid");
        assert_eq!(manifest.format, 1);
        assert_eq!(manifest.version, "1.0.0");
        assert_eq!(manifest.sha256, VALID_SHA);
        assert_eq!(manifest.size_bytes, 1234);
    }

    #[test]
    fn rejects_invalid_manifest() {
        let uppercase = manifest_json().replace(VALID_SHA, &VALID_SHA.to_ascii_uppercase());
        assert_eq!(
            parse_module_manifest(&uppercase)
                .expect("hash huruf besar")
                .sha256,
            VALID_SHA
        );

        let insecure = manifest_json().replace("https://", "http://");
        assert!(matches!(
            parse_module_manifest(&insecure),
            Err(MusicError::InvalidPack(_))
        ));

        let bad_hash = manifest_json().replace(VALID_SHA, "xyz");
        assert!(matches!(
            parse_module_manifest(&bad_hash),
            Err(MusicError::InvalidPack(_))
        ));

        let zero_size = manifest_json().replace("1234", "0");
        assert!(matches!(
            parse_module_manifest(&zero_size),
            Err(MusicError::InvalidPack(_))
        ));

        let unsupported = manifest_json().replace("\"format\": 1", "\"format\": 2");
        assert!(matches!(
            parse_module_manifest(&unsupported),
            Err(MusicError::InvalidPack(_))
        ));

        assert!(matches!(
            parse_module_manifest("{ bukan json"),
            Err(MusicError::InvalidPack(_))
        ));
    }

    #[test]
    fn validates_and_normalizes_pack() {
        let pack = validate_music_pack(&pack_json()).expect("paket valid");
        assert_eq!(pack.module_id, "music");
        assert_eq!(pack.version, "1.0.0");
        assert_eq!(pack.youtube_music.client_name, 67);
        assert_eq!(pack.youtube_music.visitor_data, None);
        assert_eq!(pack.youtube_music.client_label, "WEB_REMIX");
        assert_eq!(pack.youtube_music.client_host, "music.youtube.com");
        assert_eq!(pack.youtube_music.player, None);
        assert_eq!(pack.audio.preferred_itags, vec![140, 251]);
        assert_eq!(
            pack.home.queries,
            vec!["Lagu populer Indonesia", "Murottal"]
        );
        assert_eq!(pack.flags.get("offline_download"), Some(&true));
    }

    #[test]
    fn validates_player_fallback_client_and_hosts() {
        let json = pack_json().replace(
            "\"visitorData\": null",
            r#""visitorData": null,
            "clientLabel": "WEB_REMIX",
            "clientHost": "music.youtube.com",
            "player": {
              "clientName": 92,
              "clientLabel": "IOS_PRODUCER",
              "clientVersion": "0.147.945",
              "userAgent": "com.google.ios.youtubeproducer/0.147.945",
              "host": "www.youtube.com",
              "deviceMake": "Apple",
              "deviceModel": "iPhone16,2",
              "osName": "iPhone",
              "osVersion": "18.3.2.22D82"
            }"#,
        );
        let pack = validate_music_pack(&json).expect("paket dengan player fallback valid");
        let player = pack.youtube_music.player.expect("player fallback");
        assert_eq!(player.client_name, 92);
        assert_eq!(player.client_label, "IOS_PRODUCER");
        assert_eq!(player.host, "www.youtube.com");
        assert_eq!(player.device_model.as_deref(), Some("iPhone16,2"));
        assert_eq!(player.visitor_data, None);

        let bad_host = json.replace("\"host\": \"www.youtube.com\"", "\"host\": \"https://x\"");
        assert!(matches!(
            validate_music_pack(&bad_host),
            Err(MusicError::InvalidPack(_))
        ));
        let bad_label = json.replace(
            "\"clientLabel\": \"IOS_PRODUCER\"",
            "\"clientLabel\": \" \"",
        );
        assert!(matches!(
            validate_music_pack(&bad_label),
            Err(MusicError::InvalidPack(_))
        ));
    }

    #[test]
    fn rejects_invalid_pack() {
        assert!(matches!(
            validate_music_pack("{ bukan json"),
            Err(MusicError::InvalidPack(_))
        ));

        let wrong_id = pack_json().replace("\"moduleId\": \"music\"", "\"moduleId\": \"radio\"");
        assert!(matches!(
            validate_music_pack(&wrong_id),
            Err(MusicError::InvalidPack(_))
        ));

        let bad_client = pack_json().replace("\"clientName\": 67", "\"clientName\": 0");
        assert!(matches!(
            validate_music_pack(&bad_client),
            Err(MusicError::InvalidPack(_))
        ));

        let blank_version = pack_json().replace("\"version\": \"1.0.0\"", "\"version\": \"   \"");
        assert!(matches!(
            validate_music_pack(&blank_version),
            Err(MusicError::InvalidPack(_))
        ));

        let unknown_field = pack_json().replace("\"flags\":", "\"extra\": true, \"flags\":");
        assert!(matches!(
            validate_music_pack(&unknown_field),
            Err(MusicError::InvalidPack(_))
        ));
    }
}
