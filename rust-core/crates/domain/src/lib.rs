//! Tipe domain murni diqot. Tidak bergantung pada Android atau UniFFI.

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
    pub sunrise_angle: f64,
    /// None memakai interval dari terbit dasar, Some memakai tinggi pusat Matahari.
    pub dhuha_angle: Option<f64>,
    pub dhuhr_extra_seconds: i32,
    pub falak_dip: bool,
    pub falak_table: bool,
    /// Untuk kompatibilitas dengan interval kustom sebelum ihtiyati Subuh.
    pub imsak_from_base: bool,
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
            method_id: "indonesia-20-18".to_string(),
            fajr_angle: 20.0,
            isha_angle: 18.0,
            maghrib_angle: 0.833,
            sunrise_angle: 0.833,
            dhuha_angle: Some(4.5),
            dhuhr_extra_seconds: 0,
            falak_dip: false,
            falak_table: false,
            imsak_from_base: false,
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
    /// HH:MM dibulatkan ke menit terdekat. HH:MM:SS mengikuti detik alarm.
    pub local_hhmm: String,
    pub local_hhmmss: String,
    /// Jam sesuai TimeStandard, dengan aturan pembulatan yang sama.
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

/// Jenis koleksi bacaan pada fitur Sholawat (menu di hub Sholawat).
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub enum SholawatKind {
    Sholawat,
    KitabMaulid,
    MahallulQiyam,
    Rotib,
    YasinTahlil,
}

impl SholawatKind {
    pub const ALL: [SholawatKind; 5] = [
        SholawatKind::Sholawat,
        SholawatKind::KitabMaulid,
        SholawatKind::MahallulQiyam,
        SholawatKind::Rotib,
        SholawatKind::YasinTahlil,
    ];

    pub fn from_key(value: &str) -> Option<Self> {
        match value {
            "sholawat" => Some(SholawatKind::Sholawat),
            "kitab_maulid" => Some(SholawatKind::KitabMaulid),
            "mahallul_qiyam" => Some(SholawatKind::MahallulQiyam),
            "rotib" => Some(SholawatKind::Rotib),
            "yasin_tahlil" => Some(SholawatKind::YasinTahlil),
            _ => None,
        }
    }

    pub fn key(self) -> &'static str {
        match self {
            SholawatKind::Sholawat => "sholawat",
            SholawatKind::KitabMaulid => "kitab_maulid",
            SholawatKind::MahallulQiyam => "mahallul_qiyam",
            SholawatKind::Rotib => "rotib",
            SholawatKind::YasinTahlil => "yasin_tahlil",
        }
    }

    pub fn label_id(self) -> &'static str {
        match self {
            SholawatKind::Sholawat => "Sholawat",
            SholawatKind::KitabMaulid => "Kitab Maulid",
            SholawatKind::MahallulQiyam => "Mahallul Qiyam",
            SholawatKind::Rotib => "Rotib",
            SholawatKind::YasinTahlil => "Yasin & Tahlil",
        }
    }
}

/// Jenis teks untuk bacaan ber-kind `sholawat` (chip Semua/Suluk/Arab/Lokal).
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub enum SholawatJenis {
    Suluk,
    Arab,
    Lokal,
}

impl SholawatJenis {
    pub const ALL: [SholawatJenis; 3] = [
        SholawatJenis::Suluk,
        SholawatJenis::Arab,
        SholawatJenis::Lokal,
    ];

    pub fn from_key(value: &str) -> Option<Self> {
        match value {
            "suluk" => Some(SholawatJenis::Suluk),
            "arab" => Some(SholawatJenis::Arab),
            "lokal" => Some(SholawatJenis::Lokal),
            _ => None,
        }
    }

    pub fn key(self) -> &'static str {
        match self {
            SholawatJenis::Suluk => "suluk",
            SholawatJenis::Arab => "arab",
            SholawatJenis::Lokal => "lokal",
        }
    }

    pub fn label_id(self) -> &'static str {
        match self {
            SholawatJenis::Suluk => "Suluk",
            SholawatJenis::Arab => "Arab",
            SholawatJenis::Lokal => "Lokal",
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

/// Satu bait/potongan bacaan (skema v3).
/// - `shadr` = teks utama / hemistich kanan (wajib)
/// - `ajuz` = hemistich kiri (kosong untuk teks prosa atau bait satu baris)
/// - `latin` & `translation` boleh kosong bila sumber belum menyediakan.
#[derive(Debug, Clone, PartialEq)]
pub struct SholawatBait {
    pub number: u32,
    pub shadr: String,
    pub ajuz: String,
    pub latin: String,
    pub translation: String,
}

#[derive(Debug, Clone, PartialEq)]
pub struct SholawatSection {
    pub title: String,
    pub bait: Vec<SholawatBait>,
}

#[derive(Debug, Clone, PartialEq)]
pub struct SholawatReading {
    pub id: String,
    pub title: String,
    pub arabic_title: String,
    pub kind: SholawatKind,
    /// Wajib untuk `kind == Sholawat`, `None` untuk kind lain.
    pub jenis: Option<SholawatJenis>,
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
    /// Jumlah bait/potongan di seluruh bagian.
    pub fn passage_count(&self) -> usize {
        self.sections.iter().map(|section| section.bait.len()).sum()
    }

    pub fn section_count(&self) -> usize {
        self.sections.len()
    }
}

/// Isian bacaan kustom buatan pengguna (sudah divalidasi/dinormalisasi oleh `sholawat-engine`).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct SholawatCustomReading {
    pub title: String,
    pub jenis: SholawatJenis,
    pub primary_text: String,
    pub latin: String,
    pub translation: String,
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
