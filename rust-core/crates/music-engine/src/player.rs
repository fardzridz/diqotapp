//! Parsing respons Innertube `player` dan pemilihan format audio.
//!
//! URL audio berasal langsung dari `streamingData.adaptiveFormats` (server Google);
//! engine hanya memilih format murni berdasarkan tier kualitas.

use crate::MusicError;
use serde_json::Value;

/// Tier kualitas audio yang dipilih pengguna.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AudioTier {
    /// Hemat data: bitrate terendah.
    Hemat,
    /// Seimbang: paling dekat 128 kbps.
    Sedang,
    /// Kualitas tertinggi yang tersedia.
    Tinggi,
}

/// Satu format audio dari `streamingData.adaptiveFormats`.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct AudioFormat {
    pub url: String,
    pub itag: u32,
    pub mime_type: String,
    pub bitrate: u32,
    pub sample_rate: u32,
    pub channels: u32,
    pub audio_quality: String,
    pub content_length: u64,
    pub expires_at_epoch_seconds: u64,
}

/// Hasil parse respons `player` yang siap dipakai pemutar.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PlayerResult {
    pub video_id: String,
    pub title: String,
    pub author: String,
    pub duration_seconds: u32,
    pub audio_formats: Vec<AudioFormat>,
}

const TARGET_BITRATE: u32 = 128_000;

/// Parse respons Innertube `player`.
///
/// Mengembalikan [`MusicError::StreamUnavailable`] bila `playabilityStatus.status`
/// bukan `OK` atau tidak ada format audio sama sekali.
pub fn parse_player_response(json: &str) -> Result<PlayerResult, MusicError> {
    let root: Value =
        serde_json::from_str(json).map_err(|err| MusicError::InvalidJson(err.to_string()))?;
    if !root.is_object() {
        return Err(MusicError::InvalidResponse(
            "respons pemutar harus berupa objek JSON".to_string(),
        ));
    }

    let status = root
        .pointer("/playabilityStatus/status")
        .and_then(Value::as_str)
        .unwrap_or("")
        .trim();
    if !status.is_empty() && !status.eq_ignore_ascii_case("OK") {
        let reason = root
            .pointer("/playabilityStatus/reason")
            .and_then(Value::as_str)
            .map(str::trim)
            .filter(|reason| !reason.is_empty())
            .unwrap_or(status);
        return Err(MusicError::StreamUnavailable(reason.to_string()));
    }

    let mut audio_formats = Vec::new();
    if let Some(items) = root
        .pointer("/streamingData/adaptiveFormats")
        .and_then(Value::as_array)
    {
        for item in items {
            if let Some(format) = parse_audio_format(item) {
                audio_formats.push(format);
            }
        }
    }
    if audio_formats.is_empty() {
        return Err(MusicError::StreamUnavailable(
            "format audio tidak ditemukan pada respons pemutar".to_string(),
        ));
    }

    let video_details = root.get("videoDetails");
    let video_id = text_field(video_details, "videoId");
    let title = text_field(video_details, "title");
    let author = text_field(video_details, "author");
    let duration_seconds =
        value_u64(video_details.and_then(|details| details.get("lengthSeconds")))
            .map(|value| value.min(u64::from(u32::MAX)) as u32)
            .unwrap_or(0);

    Ok(PlayerResult {
        video_id,
        title,
        author,
        duration_seconds,
        audio_formats,
    })
}

fn parse_audio_format(item: &Value) -> Option<AudioFormat> {
    let mime_type = item.get("mimeType").and_then(Value::as_str)?.trim();
    if !mime_type.to_ascii_lowercase().starts_with("audio/") {
        return None;
    }
    let url = item.get("url").and_then(Value::as_str)?.trim();
    if url.is_empty() {
        return None;
    }
    let itag = u32::try_from(value_u64(item.get("itag"))?).ok()?;
    let bitrate = value_u64(item.get("bitrate"))
        .unwrap_or(0)
        .min(u64::from(u32::MAX)) as u32;
    let sample_rate = value_u64(item.get("audioSampleRate"))
        .unwrap_or(0)
        .min(u64::from(u32::MAX)) as u32;
    let channels = value_u64(item.get("audioChannels"))
        .unwrap_or(0)
        .min(u64::from(u32::MAX)) as u32;
    let audio_quality = item
        .get("audioQuality")
        .and_then(Value::as_str)
        .unwrap_or("")
        .trim()
        .to_string();
    let content_length = value_u64(item.get("contentLength")).unwrap_or(0);

    Some(AudioFormat {
        url: url.to_string(),
        itag,
        mime_type: mime_type.to_string(),
        bitrate,
        sample_rate,
        channels,
        audio_quality,
        content_length,
        expires_at_epoch_seconds: expire_from_url(url),
    })
}

fn text_field(container: Option<&Value>, key: &str) -> String {
    container
        .and_then(|value| value.get(key))
        .and_then(Value::as_str)
        .unwrap_or("")
        .trim()
        .to_string()
}

fn value_u64(value: Option<&Value>) -> Option<u64> {
    match value? {
        Value::Number(number) => number
            .as_u64()
            .or_else(|| number.as_f64().filter(|n| *n >= 0.0).map(|n| n as u64)),
        Value::String(text) => text.trim().parse::<u64>().ok(),
        _ => None,
    }
}

fn expire_from_url(url: &str) -> u64 {
    let Some(query) = url.split('?').nth(1) else {
        return 0;
    };
    let query = query.split('#').next().unwrap_or(query);
    for pair in query.split('&') {
        let Some((key, value)) = pair.split_once('=') else {
            continue;
        };
        if (key == "expire" || key == "exp") && value.bytes().all(|byte| byte.is_ascii_digit()) {
            if let Ok(parsed) = value.parse::<u64>() {
                return parsed;
            }
        }
    }
    0
}

/// Rank playable sources together. A container alone says nothing about quality.
/// Unknown rates are a last resort. At comparable rates prefer stereo and Opus.
pub fn select_audio_format(formats: &[AudioFormat], tier: AudioTier) -> Option<AudioFormat> {
    use std::cmp::Reverse;
    let mut pool: Vec<_> = formats.iter().filter(|f| is_selectable(f)).collect();
    let supported = |f: &&AudioFormat| {
        let mime = f.mime_type.to_ascii_lowercase();
        matches!(
            mime.split(';').next().unwrap_or("").trim(),
            "audio/mp4"
                | "audio/webm"
                | "audio/opus"
                | "audio/ogg"
                | "audio/mpeg"
                | "audio/aac"
                | "audio/flac"
        )
    };
    if pool.iter().any(supported) {
        pool.retain(supported);
    }
    if pool.iter().any(|f| f.bitrate > 0) {
        pool.retain(|f| f.bitrate > 0);
    }
    let distance = |f: &AudioFormat| match tier {
        AudioTier::Hemat => f.bitrate,
        AudioTier::Sedang => f.bitrate.abs_diff(TARGET_BITRATE),
        AudioTier::Tinggi => u32::MAX - f.bitrate,
    };
    let best = pool.iter().map(|f| distance(f)).min()?;
    let tolerance = if tier == AudioTier::Tinggi { 8000 } else { 0 };
    pool.into_iter()
        .filter(|f| distance(f) - best <= tolerance)
        .min_by_key(|f| {
            (
                f.channels != 2,
                !f.mime_type.to_ascii_lowercase().contains("opus"),
                distance(f),
                f.bitrate,
                Reverse(f.sample_rate),
                f.itag,
            )
        })
        .cloned()
}

fn is_selectable(format: &AudioFormat) -> bool {
    !format.url.trim().is_empty()
        && format
            .mime_type
            .trim()
            .to_ascii_lowercase()
            .starts_with("audio/")
}

#[cfg(test)]
mod tests {
    use super::*;

    const PLAYER_FIXTURE: &str = r#"{
      "playabilityStatus": { "status": "OK" },
      "videoDetails": {
        "videoId": "vid-123",
        "title": "Lagu Uji",
        "author": "Artis Uji",
        "lengthSeconds": "215"
      },
      "streamingData": {
        "adaptiveFormats": [
          {
            "itag": 139,
            "mimeType": "audio/mp4; codecs=\"mp4a.40.5\"",
            "bitrate": 49031,
            "audioSampleRate": "22050",
            "audioChannels": 2,
            "audioQuality": "AUDIO_QUALITY_LOW",
            "contentLength": "1316725",
            "url": "https://rr1.googlevideo.com/videoplayback?id=1&expire=1798000000&itag=139"
          },
          {
            "itag": 251,
            "mimeType": "audio/webm; codecs=\"opus\"",
            "bitrate": 160000,
            "audioSampleRate": "48000",
            "audioChannels": 2,
            "audioQuality": "AUDIO_QUALITY_MEDIUM",
            "url": "https://rr1.googlevideo.com/videoplayback?id=2&expire=1798000100"
          },
          {
            "itag": 140,
            "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"",
            "bitrate": 129748,
            "audioSampleRate": "44100",
            "audioChannels": 2,
            "audioQuality": "AUDIO_QUALITY_MEDIUM",
            "contentLength": "3488921",
            "url": "https://rr1.googlevideo.com/videoplayback?id=3&expire=1798000200"
          },
          {
            "itag": 141,
            "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"",
            "bitrate": 256000,
            "audioSampleRate": "44100",
            "audioChannels": 2,
            "audioQuality": "AUDIO_QUALITY_HIGH",
            "url": "https://rr1.googlevideo.com/videoplayback?id=4&expire=1798000300"
          },
          {
            "itag": 137,
            "mimeType": "video/mp4; codecs=\"avc1.640028\"",
            "bitrate": 2100000,
            "url": "https://rr1.googlevideo.com/videoplayback?id=5"
          }
        ]
      }
    }"#;

    fn sample_formats() -> Vec<AudioFormat> {
        parse_player_response(PLAYER_FIXTURE)
            .expect("respons pemutar valid")
            .audio_formats
    }

    #[test]
    fn parses_player_audio_formats_and_metadata() {
        let result = parse_player_response(PLAYER_FIXTURE).expect("respons pemutar valid");
        assert_eq!(result.video_id, "vid-123");
        assert_eq!(result.title, "Lagu Uji");
        assert_eq!(result.author, "Artis Uji");
        assert_eq!(result.duration_seconds, 215);
        assert_eq!(result.audio_formats.len(), 4);

        let first = &result.audio_formats[0];
        assert_eq!(first.itag, 139);
        assert_eq!(first.mime_type, "audio/mp4; codecs=\"mp4a.40.5\"");
        assert_eq!(first.bitrate, 49_031);
        assert_eq!(first.sample_rate, 22_050);
        assert_eq!(first.channels, 2);
        assert_eq!(first.audio_quality, "AUDIO_QUALITY_LOW");
        assert_eq!(first.content_length, 1_316_725);
        assert_eq!(first.expires_at_epoch_seconds, 1_798_000_000);
    }

    #[test]
    fn selects_audio_format_by_tier() {
        let formats = sample_formats();
        assert_eq!(
            select_audio_format(&formats, AudioTier::Hemat).map(|f| f.itag),
            Some(139)
        );
        assert_eq!(
            select_audio_format(&formats, AudioTier::Sedang).map(|f| f.itag),
            Some(140)
        );
        // Tinggi: 256 kbps m4a (itag 141), bukan webm 160 kbps.
        assert_eq!(
            select_audio_format(&formats, AudioTier::Tinggi).map(|f| f.itag),
            Some(141)
        );
    }

    #[test]
    fn ranks_across_containers() {
        let source = sample_formats();
        let mut aac = source.iter().find(|f| f.itag == 140).unwrap().clone();
        let mut opus = source.iter().find(|f| f.itag == 251).unwrap().clone();
        let pick = |a: &AudioFormat, b: &AudioFormat, tier| {
            select_audio_format(&[a.clone(), b.clone()], tier)
                .unwrap()
                .itag
        };
        assert_eq!(pick(&aac, &opus, AudioTier::Tinggi), 251);
        aac.bitrate = 48_000;
        assert_eq!(pick(&aac, &opus, AudioTier::Tinggi), 251);
        aac.bitrate = 256_000;
        opus.bitrate = 64_000;
        assert_eq!(pick(&aac, &opus, AudioTier::Hemat), 251);
        assert_eq!(pick(&aac, &opus, AudioTier::Tinggi), 140);
        aac.bitrate = 0;
        assert_eq!(pick(&aac, &opus, AudioTier::Hemat), 251);
        aac.bitrate = 68_000;
        assert_eq!(pick(&aac, &opus, AudioTier::Tinggi), 251);
        opus.channels = 1;
        assert_eq!(pick(&aac, &opus, AudioTier::Tinggi), 140);
    }

    #[test]
    fn falls_back_to_non_mp4_when_needed() {
        let formats = sample_formats();
        let webm_only: Vec<AudioFormat> = formats
            .into_iter()
            .filter(|format| format.mime_type.starts_with("audio/webm"))
            .collect();
        assert_eq!(
            select_audio_format(&webm_only, AudioTier::Sedang).map(|f| f.itag),
            Some(251)
        );
        assert!(select_audio_format(&[], AudioTier::Sedang).is_none());
    }

    #[test]
    fn rejects_unavailable_or_empty_player() {
        let unavailable =
            r#"{"playabilityStatus":{"status":"UNPLAYABLE","reason":"Video tidak tersedia"}}"#;
        match parse_player_response(unavailable) {
            Err(MusicError::StreamUnavailable(reason)) => {
                assert_eq!(reason, "Video tidak tersedia")
            }
            other => panic!("hasil tidak terduga: {other:?}"),
        }

        let no_audio =
            r#"{"playabilityStatus":{"status":"OK"},"streamingData":{"adaptiveFormats":[]}}"#;
        assert!(matches!(
            parse_player_response(no_audio),
            Err(MusicError::StreamUnavailable(_))
        ));
        assert!(matches!(
            parse_player_response("{ bukan json"),
            Err(MusicError::InvalidJson(_))
        ));
    }
}
