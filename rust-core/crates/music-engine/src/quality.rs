//! Pemilihan format sumber, tanpa dependensi Android atau codec perangkat.
use std::collections::BTreeMap;

#[derive(Default)]
pub struct Format {
    pub id: String,
    pub kind: String,
    pub container: String,
    pub video: String,
    pub audio: String,
    pub side: i32,
    pub fps: f64,
    pub kbps: Option<f64>,
    pub abr: Option<f64>,
    pub size: i64,
    pub channels: i32,
}

pub struct Quality {
    pub ids: Vec<String>,
    pub container: String,
    pub side: i32,
    pub label: String,
    pub detail: String,
    pub bytes: i64,
}

fn codec(video: &str) -> (i32, &'static str) {
    match video {
        v if v.starts_with("avc") || v.starts_with("h264") => (5, "H.264"),
        v if v.starts_with("hev") || v.starts_with("hvc") || v.starts_with("h265") => (4, "H.265"),
        v if v.starts_with("av01") || v == "av1" => (3, "AV1"),
        v if v.starts_with("vp09") || v.starts_with("vp9") => (2, "VP9"),
        v if v.starts_with("vp8") => (1, "VP8"),
        _ => (0, ""),
    }
}

impl Format {
    fn audio_label(&self) -> &'static str {
        match self.audio.as_str() {
            a if a.starts_with("mp4a") || a.starts_with("aac") => "AAC",
            a if a.starts_with("opus") => "Opus",
            a if a.starts_with("vorbis") => "Vorbis",
            a if a.starts_with("mp3") => "MP3",
            _ => "",
        }
    }
    fn aac(&self) -> bool {
        self.container == "m4a" || self.audio_label() == "AAC"
    }
    fn bitrate(&self) -> f64 {
        self.abr.or(self.kbps).unwrap_or_default()
    }
    fn bytes(&self, duration: f64) -> i64 {
        if self.size > 0 {
            return self.size;
        }
        (self.kbps.or(self.abr).unwrap_or_default().max(0.) * 125. * duration.max(0.)) as i64
    }
}

fn audio_options(formats: &[Format], duration: f64) -> Vec<Quality> {
    let mut streams: Vec<_> = formats
        .iter()
        .filter(|f| f.kind == "audio" && f.channels <= 2)
        .collect();
    if streams.iter().any(|f| f.aac()) {
        streams.retain(|f| f.aac());
    }
    if streams.is_empty() {
        let best = formats
            .iter()
            .rev()
            .filter(|f| f.kind == "progressive" && matches!(f.container.as_str(), "mp4" | "webm"))
            .max_by(|a, b| {
                (a.aac(), a.kbps.unwrap_or_default(), a.size)
                    .partial_cmp(&(b.aac(), b.kbps.unwrap_or_default(), b.size))
                    .unwrap_or(std::cmp::Ordering::Equal)
            });
        if let Some(f) = best {
            streams.push(f);
        }
    }
    streams.sort_by(|a, b| {
        b.size
            .cmp(&a.size)
            .then_with(|| b.bitrate().total_cmp(&a.bitrate()))
    });
    let mut groups = BTreeMap::new();
    for f in streams {
        groups.entry((f.bitrate() / 8.) as i32).or_insert(f);
    }
    groups
        .into_values()
        .rev()
        .map(|f| {
            let progressive = f.kind == "progressive";
            let container = if progressive {
                &f.container
            } else if f.aac() {
                "m4a"
            } else {
                "webm"
            };
            let mut detail = vec![if container == "webm" {
                "WebM".into()
            } else {
                container.to_uppercase()
            }];
            if !f.audio_label().is_empty() {
                detail.push(f.audio_label().into());
            }
            if progressive {
                detail.push("dari video".into());
            }
            Quality {
                ids: vec![f.id.clone()],
                container: container.into(),
                side: 0,
                label: if progressive || f.bitrate() <= 0. {
                    "Kualitas asli".into()
                } else {
                    format!("{} kbps", f.bitrate().round())
                },
                detail: detail.join(" · "),
                bytes: f.bytes(duration),
            }
        })
        .collect()
}

fn resolution(side: i32) -> i32 {
    if side <= 0 {
        return 0;
    }
    [4320, 2160, 1440, 1080, 720, 540, 480, 360, 240]
        .into_iter()
        .find(|&p| i64::from(side) * 100 >= i64::from(p) * 92)
        .unwrap_or(144)
}

pub fn qualities(mut formats: Vec<Format>, mode: &str, av1: bool, duration: f64) -> Vec<Quality> {
    if !av1 {
        formats.retain(|f| codec(&f.video).1 != "AV1");
    }
    if mode == "audio" {
        return audio_options(&formats, duration);
    }
    let best = |aac: bool| {
        formats
            .iter()
            .rev()
            .filter(|f| {
                f.kind == "audio"
                    && if aac {
                        f.aac()
                    } else {
                        f.container == "weba" || matches!(f.audio_label(), "Opus" | "Vorbis")
                    }
            })
            .max_by(|a, b| {
                let score = |f: &Format| ((1..=2).contains(&f.channels), f.bitrate(), f.size);
                score(a)
                    .partial_cmp(&score(b))
                    .unwrap_or(std::cmp::Ordering::Equal)
            })
    };
    let (aac, opus) = (best(true), best(false));
    let mut groups = BTreeMap::new();
    for f in formats
        .iter()
        .filter(|f| matches!(f.kind.as_str(), "video" | "progressive"))
    {
        let (rank, name) = codec(&f.video);
        let webm = f.container == "webm" || matches!(name, "VP8" | "VP9");
        let container = if webm { "webm" } else { "mp4" };
        let mut ids = vec![f.id.clone()];
        let mut detail = vec![container.to_uppercase()];
        if !name.is_empty() {
            detail.push(name.into());
        }
        let mut kbps = f.kbps.unwrap_or_default();
        let mut bytes = f.bytes(duration);
        if mode == "both" {
            let track = if f.kind == "progressive" {
                f
            } else {
                let compatible = if webm {
                    opus
                } else if f.container == "mp4" || matches!(name, "H.264" | "H.265") {
                    aac
                } else {
                    None
                };
                let Some(audio) = compatible else {
                    continue;
                };
                ids.push(audio.id.clone());
                kbps += audio.bitrate();
                let extra = audio.bytes(duration);
                bytes = if bytes > 0 && extra > 0 {
                    bytes.saturating_add(extra)
                } else {
                    0
                };
                audio
            };
            if !track.audio_label().is_empty() {
                detail.push(track.audio_label().into());
            }
            if ids.len() > 1 {
                detail.push("2 bagian".into());
            }
        }
        let side = resolution(f.side);
        let fps = if f.fps >= 48. {
            f.fps.round().min(240.) as i32
        } else {
            0
        };
        let score = (rank, ids.len() == 1, kbps, bytes);
        let key = (side, fps);
        if groups.get(&key).is_some_and(|(old, _)| *old >= score) {
            continue;
        }
        let mut label = if side > 0 {
            format!("{side}p")
        } else {
            "Video".into()
        };
        if fps > 0 {
            label.push_str(&format!(" · {fps}fps"));
        }
        groups.insert(
            key,
            (
                score,
                Quality {
                    ids,
                    container: container.into(),
                    side,
                    label,
                    detail: detail.join(" · "),
                    bytes,
                },
            ),
        );
    }
    let sized = groups.keys().any(|&(side, _)| side > 0);
    groups
        .into_values()
        .rev()
        .map(|(_, q)| q)
        .filter(|q| !sized || q.side > 0)
        .collect()
}

pub fn preferred(sides: &[i32], limit: i32) -> i32 {
    if sides.is_empty() {
        return -1;
    }
    let ceiling = if limit > 0 { limit } else { 1080 };
    sides
        .iter()
        .position(|&s| s > 0 && s <= ceiling)
        .or_else(|| sides.iter().position(|&s| s == *sides.last().unwrap()))
        .unwrap_or(0) as i32
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn respects_ceiling_and_original_audio() {
        assert_eq!(preferred(&[2160, 1080, 720, 360], 720), 2);
        assert_eq!(preferred(&[2160, 1080], 480), 1);
        assert_eq!(preferred(&[0, 0], 0), 0);
        assert_eq!(preferred(&[], 720), -1);
    }
    #[test]
    fn pairs_only_compatible_tracks() {
        let video = Format {
            id: "v".into(),
            kind: "video".into(),
            side: 704,
            container: "mp4".into(),
            size: 42,
            ..Default::default()
        };
        let audio = Format {
            id: "a".into(),
            kind: "audio".into(),
            container: "m4a".into(),
            size: 8,
            ..Default::default()
        };
        let q = qualities(vec![video, audio], "both", true, 0.);
        assert_eq!(q[0].ids, ["v", "a"]);
        assert_eq!(q[0].bytes, 50);
        assert_eq!(q[0].label, "720p");
    }
}
