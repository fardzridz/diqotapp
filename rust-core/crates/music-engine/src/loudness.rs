//! Attenuation-only normalization for the current PCM stream.
use ebur128::{EbuR128, Mode};

const TARGET_LUFS: f64 = -16.0;

pub struct Leveler {
    meter: EbuR128,
    channels: usize,
    rate: u32,
    elapsed: usize,
    samples: Vec<i16>,
    goal: f64,
    gain: f64,
    smoothing: f64,
}

impl Leveler {
    pub fn new(channels: u32, rate: u32) -> Option<Self> {
        if !(1..=2).contains(&channels) || !(8000..=192000).contains(&rate) {
            return None;
        }
        Some(Self {
            meter: EbuR128::new(channels, rate, Mode::I | Mode::HISTOGRAM).ok()?,
            channels: channels as usize,
            rate,
            elapsed: 0,
            samples: Vec::new(),
            gain: 1.0,
            goal: 1.0,
            smoothing: 1.0 - (-1.0 / (0.2 * rate as f64)).exp(),
        })
    }

    // Meter the unmodified signal in 100 ms windows regardless of decoder packet size.
    pub fn process(&mut self, pcm: &mut [u8], enabled: bool) {
        let frame_size = self.channels * 2;
        if pcm.len() % frame_size != 0 {
            return;
        }
        let window = self.rate as usize / 10;
        let mut offset = 0;
        while offset < pcm.len() {
            let end = (offset + (window - self.elapsed) * frame_size).min(pcm.len());
            let block = &mut pcm[offset..end];
            self.samples.clear();
            self.samples.extend(
                block
                    .chunks_exact(2)
                    .map(|p| i16::from_le_bytes([p[0], p[1]])),
            );
            let target = if enabled { self.goal } else { 1.0 };
            for frame in block.chunks_exact_mut(frame_size) {
                self.gain += (target - self.gain) * self.smoothing;
                if self.gain > 0.999999 {
                    continue;
                }
                for bytes in frame.chunks_exact_mut(2) {
                    let v = i16::from_le_bytes([bytes[0], bytes[1]]);
                    bytes.copy_from_slice(&((v as f64 * self.gain).round() as i16).to_le_bytes());
                }
            }
            self.elapsed += block.len() / frame_size;
            if self.meter.add_frames_i16(&self.samples).is_err() {
                self.goal = 1.0;
            }
            if self.elapsed == window {
                self.elapsed = 0;
                if let Ok(lufs) = self.meter.loudness_global() {
                    if lufs.is_finite() {
                        self.goal = 10f64.powf((TARGET_LUFS - lufs).min(0.0) / 20.0);
                    }
                }
            }
            offset = end;
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    fn tone(amplitude: f64) -> Vec<u8> {
        (0..48000 * 3)
            .flat_map(|i| {
                let v = ((i as f64 * std::f64::consts::TAU / 48.0).sin() * amplitude) as i16;
                v.to_le_bytes()
            })
            .collect()
    }
    #[test]
    fn attenuates_loud_audio_consistently_and_never_boosts() {
        let mut signal = tone(30000.0);
        let mut split = signal.clone();
        Leveler::new(1, 48000).unwrap().process(&mut signal, true);
        let mut l = Leveler::new(1, 48000).unwrap();
        for chunk in split.chunks_mut(514) {
            l.process(chunk, true);
        }
        assert_eq!(signal, split);
        assert!((0.1..0.4).contains(&l.gain));
        let mut meter = EbuR128::new(1, 48000, Mode::I).unwrap();
        let tail: Vec<_> = signal[192000..]
            .chunks_exact(2)
            .map(|s| i16::from_le_bytes([s[0], s[1]]))
            .collect();
        meter.add_frames_i16(&tail).unwrap();
        assert!((meter.loudness_global().unwrap() - TARGET_LUFS).abs() < 0.5);
        l.process(&mut split, false);
        assert!(l.gain > 0.999);
        for (amp, on) in [(1000.0, true), (0.0, true), (30000.0, false)] {
            let mut s = tone(amp);
            Leveler::new(1, 48000).unwrap().process(&mut s, on);
            assert_eq!(s, tone(amp));
        }
        assert!(Leveler::new(6, 48000).is_none());
    }
}
