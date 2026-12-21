//! Tipe domain murni far-fajr. Tidak bergantung pada Android atau UniFFI.

use thiserror::Error;

#[derive(Debug, Clone, PartialEq)]
pub struct GeoPoint {
    pub latitude: f64,
    pub longitude: f64,
    pub elevation_m: f64,
    /// Nama zona waktu IANA, contoh: "Asia/Jakarta".
    pub timezone: String,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub enum PrayerKey {
    Imsak,
    Fajr,
    Sunrise,
    Dhuha,
    Dhuhr,
    Asr,
    Maghrib,
    Isha,
}

impl PrayerKey {
    pub const ALL: [PrayerKey; 8] = [
        PrayerKey::Imsak,
        PrayerKey::Fajr,
        PrayerKey::Sunrise,
        PrayerKey::Dhuha,
        PrayerKey::Dhuhr,
        PrayerKey::Asr,
        PrayerKey::Maghrib,
        PrayerKey::Isha,
    ];

    pub fn label_id(self) -> &'static str {
        match self {
            PrayerKey::Imsak => "Imsak",
            PrayerKey::Fajr => "Subuh",
            PrayerKey::Sunrise => "Terbit",
            PrayerKey::Dhuha => "Dhuha",
            PrayerKey::Dhuhr => "Dzuhur",
            PrayerKey::Asr => "Ashar",
            PrayerKey::Maghrib => "Maghrib",
            PrayerKey::Isha => "Isya",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct PrayerIhtiyati {
    pub imsak: i32,
    pub fajr: i32,
    pub sunrise: i32,
    pub dhuha: i32,
    pub dhuhr: i32,
    pub asr: i32,
    pub maghrib: i32,
    pub isha: i32,
}

impl Default for PrayerIhtiyati {
    fn default() -> Self {
        // Default POC; parameter final harus divalidasi bersama ahli falak.
        Self {
            imsak: 0,
            fajr: 2,
            sunrise: 0,
            dhuha: 0,
            dhuhr: 2,
            asr: 2,
            maghrib: 2,
            isha: 2,
        }
    }
}

#[derive(Debug, Clone, PartialEq)]
pub struct PrayerParams {
    pub method_id: String,
    pub fajr_angle: f64,
    pub isha_angle: f64,
    pub maghrib_angle: f64,
    pub asr_shadow_factor: f64,
    pub imsak_minutes_before_fajr: i32,
    pub dhuha_minutes_after_sunrise: i32,
    pub ihtiyati: PrayerIhtiyati,
    pub altitude_correction: bool,
}

impl PrayerParams {
    /// Preset POC awal. Bukan klaim metode resmi; wajib ditinjau ahli falak.
    pub fn poc_default() -> Self {
        Self {
            method_id: "far-fajr-poc".to_string(),
            fajr_angle: 20.0,
            isha_angle: 18.0,
            maghrib_angle: 0.833,
            asr_shadow_factor: 1.0,
            imsak_minutes_before_fajr: 10,
            dhuha_minutes_after_sunrise: 15,
            ihtiyati: PrayerIhtiyati::default(),
            altitude_correction: true,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub enum TimeStandard {
    LocalCivil,
    Istiwak,
    Ghurubiyah,
}

impl TimeStandard {
    pub fn label_id(self) -> &'static str {
        match self {
            TimeStandard::LocalCivil => "Waktu Setempat",
            TimeStandard::Istiwak => "Istiwak (WIS)",
            TimeStandard::Ghurubiyah => "Ghurubiyah",
        }
    }
}

#[derive(Debug, Clone, PartialEq)]
pub struct PrayerTime {
    pub key: PrayerKey,
    /// Instan absolut (detik epoch UTC) untuk countdown/alarm; tidak berubah oleh standar tampilan.
    pub epoch_seconds: i64,
    /// Jam sipil lokal (WIB/WITA/WIT) dalam format HH:MM dan HH:MM:SS.
    pub local_hhmm: String,
    pub local_hhmmss: String,
    /// Jam tampilan sesuai TimeStandard yang dipilih.
    pub display_hhmm: String,
    pub display_hhmmss: String,
}

#[derive(Debug, Clone, PartialEq)]
pub struct PrayerSchedule {
    pub date_local: String,
    pub times: Vec<PrayerTime>,
    pub method_summary: String,
    pub time_standard: TimeStandard,
    /// Offset detik yang ditambahkan ke jam sipil lokal untuk mendapatkan jam tampilan.
    pub display_offset_seconds: i64,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub enum SholawatCategory {
    Maulid,
    Qasidah,
    Majelis,
    Harian,
    Pilihan,
}

impl SholawatCategory {
    pub const ALL: [SholawatCategory; 5] = [
        SholawatCategory::Maulid,
        SholawatCategory::Qasidah,
        SholawatCategory::Majelis,
        SholawatCategory::Harian,
        SholawatCategory::Pilihan,
    ];

    pub fn from_key(value: &str) -> Option<Self> {
        match value {
            "maulid" => Some(SholawatCategory::Maulid),
            "qasidah" => Some(SholawatCategory::Qasidah),
            "majelis" => Some(SholawatCategory::Majelis),
            "harian" => Some(SholawatCategory::Harian),
            "pilihan" => Some(SholawatCategory::Pilihan),
            _ => None,
        }
    }

    pub fn key(self) -> &'static str {
        match self {
            SholawatCategory::Maulid => "maulid",
            SholawatCategory::Qasidah => "qasidah",
            SholawatCategory::Majelis => "majelis",
            SholawatCategory::Harian => "harian",
            SholawatCategory::Pilihan => "pilihan",
        }
    }

    pub fn label_id(self) -> &'static str {
        match self {
            SholawatCategory::Maulid => "Maulid",
            SholawatCategory::Qasidah => "Qasidah",
            SholawatCategory::Majelis => "Majelis",
            SholawatCategory::Harian => "Harian",
            SholawatCategory::Pilihan => "Pilihan",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum VerificationStatus {
    Draft,
    Reviewed,
    Verified,
}

impl VerificationStatus {
    pub fn from_key(value: &str) -> Option<Self> {
        match value {
            "draft" => Some(VerificationStatus::Draft),
            "reviewed" => Some(VerificationStatus::Reviewed),
            "verified" => Some(VerificationStatus::Verified),
            _ => None,
        }
    }

    pub fn key(self) -> &'static str {
        match self {
            VerificationStatus::Draft => "draft",
            VerificationStatus::Reviewed => "reviewed",
            VerificationStatus::Verified => "verified",
        }
    }

    pub fn label_id(self) -> &'static str {
        match self {
            VerificationStatus::Draft => "Draf",
            VerificationStatus::Reviewed => "Sudah ditinjau",
            VerificationStatus::Verified => "Terverifikasi",
        }
    }
}

#[derive(Debug, Clone, PartialEq)]
pub struct SholawatPassage {
    pub arabic: String,
    pub latin: String,
    pub translation: String,
}

#[derive(Debug, Clone, PartialEq)]
pub struct SholawatSection {
    pub title: String,
    pub passages: Vec<SholawatPassage>,
}

#[derive(Debug, Clone, PartialEq)]
pub struct SholawatReading {
    pub id: String,
    pub title: String,
    pub arabic_title: String,
    pub category: SholawatCategory,
    pub summary: String,
    pub author: String,
    pub source: String,
    pub attribution: String,
    pub license: String,
    pub verification: VerificationStatus,
    pub tags: Vec<String>,
    pub sections: Vec<SholawatSection>,
}

impl SholawatReading {
    pub fn passage_count(&self) -> usize {
        self.sections
            .iter()
            .map(|section| section.passages.len())
            .sum()
    }

    pub fn section_count(&self) -> usize {
        self.sections.len()
    }
}

#[derive(Debug, Clone, PartialEq)]
pub struct SholawatPackage {
    pub schema_version: u32,
    pub package_id: String,
    pub package_version: String,
    pub title: String,
    pub locale: String,
    pub updated_at: String,
    pub notes: String,
    pub readings: Vec<SholawatReading>,
}

impl SholawatPackage {
    pub fn passage_count(&self) -> usize {
        self.readings
            .iter()
            .map(SholawatReading::passage_count)
            .sum()
    }
}

#[derive(Debug, Error, Clone, PartialEq, Eq)]
pub enum CoreError {
    #[error("tanggal tidak valid: {0}")]
    InvalidDate(String),
    #[error("koordinat tidak valid: {0}")]
    InvalidCoordinates(String),
    #[error("parameter waktu sholat tidak valid: {0}")]
    InvalidParameter(String),
    #[error("zona waktu tidak didukung: {0}")]
    UnsupportedTimeZone(String),
    #[error("perhitungan tidak didukung pada lintang ini: {0}")]
    HighLatitude(String),
    #[error("kesalahan perhitungan: {0}")]
    Calculation(String),
    #[error("konten sholawat tidak valid: {0}")]
    InvalidContent(String),
}
