//! Jembatan UniFFI untuk diqot core.
//!
//! Crate ini adalah satu-satunya pintu masuk yang diekspor ke Kotlin.
//! Tipe domain murni dipetakan ke DTO UniFFI agar core tetap bersih.

use diqot_calendar_engine as calendar;
use diqot_domain as domain;
use diqot_music_engine as music;
use diqot_prayer_engine as engine;
use diqot_qibla_engine as qibla;
use diqot_sholawat_engine as sholawat;
use std::sync::Arc;

uniffi::setup_scaffolding!();

#[derive(Debug, Clone, uniffi::Record)]
pub struct GeoPoint {
    pub latitude: f64,
    pub longitude: f64,
    pub elevation_m: f64,
    pub timezone: String,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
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

#[derive(Debug, Clone, Copy, uniffi::Record)]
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

#[derive(Debug, Clone, uniffi::Record)]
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

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum TimeStandard {
    LocalCivil,
    Istiwak,
    Ghurubiyah,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct PrayerTime {
    pub key: PrayerKey,
    pub epoch_seconds: i64,
    pub local_hhmm: String,
    pub local_hhmmss: String,
    pub display_hhmm: String,
    pub display_hhmmss: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct PrayerSchedule {
    pub date_local: String,
    pub times: Vec<PrayerTime>,
    pub method_summary: String,
    pub time_standard: TimeStandard,
    pub display_offset_seconds: i64,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum SholawatKind {
    Sholawat,
    KitabMaulid,
    MahallulQiyam,
    Rotib,
    YasinTahlil,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum SholawatJenis {
    Suluk,
    Arab,
    Lokal,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum SholawatVerificationStatus {
    Draft,
    Reviewed,
    Verified,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatPackageInfo {
    pub schema_version: u32,
    pub package_id: String,
    pub package_version: String,
    pub title: String,
    pub locale: String,
    pub updated_at: String,
    pub notes: String,
    pub reading_count: u32,
    pub passage_count: u32,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatReadingSummary {
    pub id: String,
    pub title: String,
    pub arabic_title: String,
    pub kind: SholawatKind,
    pub jenis: Option<SholawatJenis>,
    pub summary: String,
    pub author: String,
    pub verification: SholawatVerificationStatus,
    pub tags: Vec<String>,
    pub section_count: u32,
    pub passage_count: u32,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatBait {
    pub number: u32,
    pub shadr: String,
    pub ajuz: String,
    pub latin: String,
    pub translation: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatSection {
    pub title: String,
    pub bait: Vec<SholawatBait>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatReadingDetail {
    pub id: String,
    pub title: String,
    pub arabic_title: String,
    pub kind: SholawatKind,
    pub jenis: Option<SholawatJenis>,
    pub summary: String,
    pub author: String,
    pub source: String,
    pub attribution: String,
    pub license: String,
    pub verification: SholawatVerificationStatus,
    pub tags: Vec<String>,
    pub section_count: u32,
    pub passage_count: u32,
    pub sections: Vec<SholawatSection>,
}

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum DiqotError {
    #[error("input tidak valid: {reason}")]
    InvalidInput { reason: String },
    #[error("perhitungan tidak didukung: {reason}")]
    Unsupported { reason: String },
    #[error("konten tidak valid: {reason}")]
    InvalidContent { reason: String },
}

impl From<domain::CoreError> for DiqotError {
    fn from(value: domain::CoreError) -> Self {
        match value {
            domain::CoreError::InvalidDate(message)
            | domain::CoreError::InvalidCoordinates(message)
            | domain::CoreError::InvalidParameter(message) => {
                DiqotError::InvalidInput { reason: message }
            }
            domain::CoreError::UnsupportedTimeZone(message)
            | domain::CoreError::HighLatitude(message)
            | domain::CoreError::Calculation(message) => {
                DiqotError::Unsupported { reason: message }
            }
            domain::CoreError::InvalidContent(message) => {
                DiqotError::InvalidContent { reason: message }
            }
        }
    }
}

impl From<SholawatKind> for domain::SholawatKind {
    fn from(value: SholawatKind) -> Self {
        match value {
            SholawatKind::Sholawat => domain::SholawatKind::Sholawat,
            SholawatKind::KitabMaulid => domain::SholawatKind::KitabMaulid,
            SholawatKind::MahallulQiyam => domain::SholawatKind::MahallulQiyam,
            SholawatKind::Rotib => domain::SholawatKind::Rotib,
            SholawatKind::YasinTahlil => domain::SholawatKind::YasinTahlil,
        }
    }
}

impl From<domain::SholawatKind> for SholawatKind {
    fn from(value: domain::SholawatKind) -> Self {
        match value {
            domain::SholawatKind::Sholawat => SholawatKind::Sholawat,
            domain::SholawatKind::KitabMaulid => SholawatKind::KitabMaulid,
            domain::SholawatKind::MahallulQiyam => SholawatKind::MahallulQiyam,
            domain::SholawatKind::Rotib => SholawatKind::Rotib,
            domain::SholawatKind::YasinTahlil => SholawatKind::YasinTahlil,
        }
    }
}

impl From<SholawatJenis> for domain::SholawatJenis {
    fn from(value: SholawatJenis) -> Self {
        match value {
            SholawatJenis::Suluk => domain::SholawatJenis::Suluk,
            SholawatJenis::Arab => domain::SholawatJenis::Arab,
            SholawatJenis::Lokal => domain::SholawatJenis::Lokal,
        }
    }
}

impl From<domain::SholawatJenis> for SholawatJenis {
    fn from(value: domain::SholawatJenis) -> Self {
        match value {
            domain::SholawatJenis::Suluk => SholawatJenis::Suluk,
            domain::SholawatJenis::Arab => SholawatJenis::Arab,
            domain::SholawatJenis::Lokal => SholawatJenis::Lokal,
        }
    }
}

impl From<domain::VerificationStatus> for SholawatVerificationStatus {
    fn from(value: domain::VerificationStatus) -> Self {
        match value {
            domain::VerificationStatus::Draft => SholawatVerificationStatus::Draft,
            domain::VerificationStatus::Reviewed => SholawatVerificationStatus::Reviewed,
            domain::VerificationStatus::Verified => SholawatVerificationStatus::Verified,
        }
    }
}

impl From<&domain::SholawatReading> for SholawatReadingSummary {
    fn from(value: &domain::SholawatReading) -> Self {
        Self {
            id: value.id.clone(),
            title: value.title.clone(),
            arabic_title: value.arabic_title.clone(),
            kind: value.kind.into(),
            jenis: value.jenis.map(Into::into),
            summary: value.summary.clone(),
            author: value.author.clone(),
            verification: value.verification.into(),
            tags: value.tags.clone(),
            section_count: value.section_count() as u32,
            passage_count: value.passage_count() as u32,
        }
    }
}

impl From<&domain::SholawatReading> for SholawatReadingDetail {
    fn from(value: &domain::SholawatReading) -> Self {
        Self {
            id: value.id.clone(),
            title: value.title.clone(),
            arabic_title: value.arabic_title.clone(),
            kind: value.kind.into(),
            jenis: value.jenis.map(Into::into),
            summary: value.summary.clone(),
            author: value.author.clone(),
            source: value.source.clone(),
            attribution: value.attribution.clone(),
            license: value.license.clone(),
            verification: value.verification.into(),
            tags: value.tags.clone(),
            section_count: value.section_count() as u32,
            passage_count: value.passage_count() as u32,
            sections: value
                .sections
                .iter()
                .map(|section| SholawatSection {
                    title: section.title.clone(),
                    bait: section
                        .bait
                        .iter()
                        .map(|bait| SholawatBait {
                            number: bait.number,
                            shadr: bait.shadr.clone(),
                            ajuz: bait.ajuz.clone(),
                            latin: bait.latin.clone(),
                            translation: bait.translation.clone(),
                        })
                        .collect(),
                })
                .collect(),
        }
    }
}

/// Library sholawat stateful: JSON paket di-parse sekali, lalu katalog dan
/// pencarian dilayani dari memori Rust.
#[derive(uniffi::Object)]
pub struct SholawatLibrary {
    inner: sholawat::SholawatLibrary,
}

#[uniffi::export]
impl SholawatLibrary {
    #[uniffi::constructor]
    pub fn new(package_json: String) -> Result<Arc<Self>, DiqotError> {
        let inner = sholawat::SholawatLibrary::from_json(&package_json)?;
        Ok(Arc::new(Self { inner }))
    }

    pub fn package_info(&self) -> SholawatPackageInfo {
        let package = self.inner.package();
        SholawatPackageInfo {
            schema_version: package.schema_version,
            package_id: package.package_id.clone(),
            package_version: package.package_version.clone(),
            title: package.title.clone(),
            locale: package.locale.clone(),
            updated_at: package.updated_at.clone(),
            notes: package.notes.clone(),
            reading_count: package.readings.len() as u32,
            passage_count: package.passage_count() as u32,
        }
    }

    pub fn readings(
        &self,
        kind: Option<SholawatKind>,
        jenis: Option<SholawatJenis>,
    ) -> Vec<SholawatReadingSummary> {
        self.inner
            .readings(kind.map(Into::into), jenis.map(Into::into))
            .into_iter()
            .map(SholawatReadingSummary::from)
            .collect()
    }

    pub fn search(&self, query: String) -> Vec<SholawatReadingSummary> {
        self.inner
            .search(&query)
            .into_iter()
            .map(SholawatReadingSummary::from)
            .collect()
    }

    pub fn readings_by_ids(&self, ids: Vec<String>) -> Vec<SholawatReadingSummary> {
        self.inner
            .readings_by_ids(&ids)
            .into_iter()
            .map(SholawatReadingSummary::from)
            .collect()
    }

    pub fn reading(&self, id: String) -> Option<SholawatReadingDetail> {
        self.inner.reading(&id).map(SholawatReadingDetail::from)
    }
}

/// Isian bacaan kustom buatan pengguna yang melewati validasi/pencarian Rust.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct SholawatCustomReadingInput {
    pub title: String,
    pub jenis: SholawatJenis,
    pub primary_text: String,
    pub latin: String,
    pub translation: String,
}

impl From<domain::SholawatCustomReading> for SholawatCustomReadingInput {
    fn from(value: domain::SholawatCustomReading) -> Self {
        Self {
            title: value.title,
            jenis: value.jenis.into(),
            primary_text: value.primary_text,
            latin: value.latin,
            translation: value.translation,
        }
    }
}

impl From<SholawatCustomReadingInput> for domain::SholawatCustomReading {
    fn from(value: SholawatCustomReadingInput) -> Self {
        Self {
            title: value.title,
            jenis: value.jenis.into(),
            primary_text: value.primary_text,
            latin: value.latin,
            translation: value.translation,
        }
    }
}

/// Satu paket konten Majmuk di manifest pusat.
#[derive(Debug, Clone, uniffi::Record)]
pub struct MajmukPackManifest {
    pub id: String,
    pub title: String,
    pub kind: SholawatKind,
    pub version: String,
    pub released_at: String,
    pub min_app_version: String,
    pub pack_url: String,
    pub sha256: String,
    pub size_bytes: u64,
    pub removed_ids: Vec<String>,
}

/// Manifest pusat paket konten Majmuk (format 1).
#[derive(Debug, Clone, uniffi::Record)]
pub struct MajmukManifest {
    pub format: u32,
    pub updated_at: String,
    pub packs: Vec<MajmukPackManifest>,
}

impl From<sholawat::MajmukPackManifest> for MajmukPackManifest {
    fn from(value: sholawat::MajmukPackManifest) -> Self {
        Self {
            id: value.id,
            title: value.title,
            kind: value.kind.into(),
            version: value.version,
            released_at: value.released_at,
            min_app_version: value.min_app_version,
            pack_url: value.pack_url,
            sha256: value.sha256,
            size_bytes: value.size_bytes,
            removed_ids: value.removed_ids,
        }
    }
}

impl From<sholawat::MajmukManifest> for MajmukManifest {
    fn from(value: sholawat::MajmukManifest) -> Self {
        Self {
            format: value.format,
            updated_at: value.updated_at,
            packs: value.packs.into_iter().map(Into::into).collect(),
        }
    }
}

/// Parse dan validasi manifest pusat paket konten Majmuk.
#[uniffi::export]
pub fn parse_majmuk_manifest(manifest_json: String) -> Result<MajmukManifest, DiqotError> {
    let manifest = sholawat::parse_majmuk_manifest(&manifest_json)?;
    Ok(manifest.into())
}

/// Gabungkan paket konten Majmuk lama dengan paket baru (Model B: tambah/update per id,
/// id lama dipertahankan kecuali tercantum di `removed_ids`). Paket lama opsional.
#[uniffi::export]
pub fn sholawat_merge_pack(
    old_package_json: Option<String>,
    new_package_json: String,
    kind: SholawatKind,
    removed_ids: Vec<String>,
) -> Result<String, DiqotError> {
    let merged = sholawat::merge_package_json(
        old_package_json.as_deref(),
        &new_package_json,
        kind.into(),
        &removed_ids,
    )?;
    Ok(merged)
}

/// Validasi + normalisasi bacaan kustom pengguna di `sholawat-engine`.
#[uniffi::export]
pub fn sholawat_normalize_custom_reading(
    input: SholawatCustomReadingInput,
) -> Result<SholawatCustomReadingInput, DiqotError> {
    let normalized = sholawat::normalize_custom_reading(
        &input.title,
        input.jenis.into(),
        &input.primary_text,
        &input.latin,
        &input.translation,
    )?;
    Ok(normalized.into())
}

/// Cocokkan query dengan bacaan kustom memakai normalisasi & sinonim katalog Rust.
#[uniffi::export]
pub fn sholawat_custom_reading_matches(query: String, input: SholawatCustomReadingInput) -> bool {
    let reading: domain::SholawatCustomReading = input.into();
    sholawat::custom_reading_matches_query(&query, &reading)
}

#[uniffi::export]
pub fn default_prayer_params() -> PrayerParams {
    let params = domain::PrayerParams::poc_default();
    PrayerParams::from(params)
}

#[uniffi::export]
pub fn compute_prayer_schedule(
    location: GeoPoint,
    date_local: String,
    params: PrayerParams,
) -> Result<PrayerSchedule, DiqotError> {
    compute_prayer_schedule_with_standard(location, date_local, params, TimeStandard::LocalCivil)
}

#[uniffi::export]
pub fn compute_prayer_schedule_with_standard(
    location: GeoPoint,
    date_local: String,
    params: PrayerParams,
    standard: TimeStandard,
) -> Result<PrayerSchedule, DiqotError> {
    let geo = domain::GeoPoint {
        latitude: location.latitude,
        longitude: location.longitude,
        elevation_m: location.elevation_m,
        timezone: location.timezone,
    };
    let schedule = engine::compute_prayer_schedule_with_standard(
        &geo,
        &date_local,
        &params.into(),
        standard.into(),
    )?;
    Ok(PrayerSchedule::from(schedule))
}

impl From<domain::PrayerParams> for PrayerParams {
    fn from(value: domain::PrayerParams) -> Self {
        Self {
            method_id: value.method_id,
            fajr_angle: value.fajr_angle,
            isha_angle: value.isha_angle,
            maghrib_angle: value.maghrib_angle,
            asr_shadow_factor: value.asr_shadow_factor,
            imsak_minutes_before_fajr: value.imsak_minutes_before_fajr,
            dhuha_minutes_after_sunrise: value.dhuha_minutes_after_sunrise,
            ihtiyati: PrayerIhtiyati::from(value.ihtiyati),
            altitude_correction: value.altitude_correction,
        }
    }
}

impl From<PrayerParams> for domain::PrayerParams {
    fn from(value: PrayerParams) -> Self {
        Self {
            method_id: value.method_id,
            fajr_angle: value.fajr_angle,
            isha_angle: value.isha_angle,
            maghrib_angle: value.maghrib_angle,
            asr_shadow_factor: value.asr_shadow_factor,
            imsak_minutes_before_fajr: value.imsak_minutes_before_fajr,
            dhuha_minutes_after_sunrise: value.dhuha_minutes_after_sunrise,
            ihtiyati: value.ihtiyati.into(),
            altitude_correction: value.altitude_correction,
        }
    }
}

impl From<domain::PrayerIhtiyati> for PrayerIhtiyati {
    fn from(value: domain::PrayerIhtiyati) -> Self {
        Self {
            imsak: value.imsak,
            fajr: value.fajr,
            sunrise: value.sunrise,
            dhuha: value.dhuha,
            dhuhr: value.dhuhr,
            asr: value.asr,
            maghrib: value.maghrib,
            isha: value.isha,
        }
    }
}

impl From<PrayerIhtiyati> for domain::PrayerIhtiyati {
    fn from(value: PrayerIhtiyati) -> Self {
        Self {
            imsak: value.imsak,
            fajr: value.fajr,
            sunrise: value.sunrise,
            dhuha: value.dhuha,
            dhuhr: value.dhuhr,
            asr: value.asr,
            maghrib: value.maghrib,
            isha: value.isha,
        }
    }
}

impl From<domain::PrayerKey> for PrayerKey {
    fn from(value: domain::PrayerKey) -> Self {
        match value {
            domain::PrayerKey::Imsak => PrayerKey::Imsak,
            domain::PrayerKey::Fajr => PrayerKey::Fajr,
            domain::PrayerKey::Sunrise => PrayerKey::Sunrise,
            domain::PrayerKey::Dhuha => PrayerKey::Dhuha,
            domain::PrayerKey::Dhuhr => PrayerKey::Dhuhr,
            domain::PrayerKey::Asr => PrayerKey::Asr,
            domain::PrayerKey::Maghrib => PrayerKey::Maghrib,
            domain::PrayerKey::Isha => PrayerKey::Isha,
        }
    }
}

impl From<domain::PrayerTime> for PrayerTime {
    fn from(value: domain::PrayerTime) -> Self {
        Self {
            key: value.key.into(),
            epoch_seconds: value.epoch_seconds,
            local_hhmm: value.local_hhmm,
            local_hhmmss: value.local_hhmmss,
            display_hhmm: value.display_hhmm,
            display_hhmmss: value.display_hhmmss,
        }
    }
}

impl From<domain::TimeStandard> for TimeStandard {
    fn from(value: domain::TimeStandard) -> Self {
        match value {
            domain::TimeStandard::LocalCivil => TimeStandard::LocalCivil,
            domain::TimeStandard::Istiwak => TimeStandard::Istiwak,
            domain::TimeStandard::Ghurubiyah => TimeStandard::Ghurubiyah,
        }
    }
}

impl From<TimeStandard> for domain::TimeStandard {
    fn from(value: TimeStandard) -> Self {
        match value {
            TimeStandard::LocalCivil => domain::TimeStandard::LocalCivil,
            TimeStandard::Istiwak => domain::TimeStandard::Istiwak,
            TimeStandard::Ghurubiyah => domain::TimeStandard::Ghurubiyah,
        }
    }
}

impl From<domain::PrayerSchedule> for PrayerSchedule {
    fn from(value: domain::PrayerSchedule) -> Self {
        Self {
            date_local: value.date_local,
            times: value.times.into_iter().map(PrayerTime::from).collect(),
            method_summary: value.method_summary,
            time_standard: value.time_standard.into(),
            display_offset_seconds: value.display_offset_seconds,
        }
    }
}

// --- Kalender Hijriah/Masehi, pasaran Jawa, dan hari besar ---

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct CalendarGregorianDate {
    pub year: i32,
    pub month: u8,
    pub day: u8,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct CalendarHijriDate {
    pub year: i32,
    pub month: u8,
    pub day: u8,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum CalendarPasaran {
    Legi,
    Pahing,
    Pon,
    Wage,
    Kliwon,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum CalendarWeekday {
    Sunday,
    Monday,
    Tuesday,
    Wednesday,
    Thursday,
    Friday,
    Saturday,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum CalendarMonthMode {
    Hijri,
    Gregorian,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum CalendarEventKind {
    Holiday,
    Observance,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct CalendarEvent {
    pub id: String,
    pub title: String,
    pub description: String,
    pub source: String,
    pub kind: CalendarEventKind,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct CalendarDayInfo {
    pub gregorian: CalendarGregorianDate,
    pub hijri: CalendarHijriDate,
    pub weekday: CalendarWeekday,
    pub pasaran: CalendarPasaran,
    pub events: Vec<CalendarEvent>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct CalendarMonthGrid {
    pub mode: CalendarMonthMode,
    pub year: i32,
    pub month: u8,
    pub leading_blanks: u8,
    pub days: Vec<CalendarDayInfo>,
}

impl From<calendar::GregorianDate> for CalendarGregorianDate {
    fn from(value: calendar::GregorianDate) -> Self {
        Self {
            year: value.year,
            month: value.month,
            day: value.day,
        }
    }
}

impl From<CalendarGregorianDate> for calendar::GregorianDate {
    fn from(value: CalendarGregorianDate) -> Self {
        calendar::GregorianDate::new(value.year, value.month, value.day)
    }
}

impl From<calendar::HijriDate> for CalendarHijriDate {
    fn from(value: calendar::HijriDate) -> Self {
        Self {
            year: value.year,
            month: value.month,
            day: value.day,
        }
    }
}

impl From<CalendarHijriDate> for calendar::HijriDate {
    fn from(value: CalendarHijriDate) -> Self {
        calendar::HijriDate::new(value.year, value.month, value.day)
    }
}

impl From<calendar::Pasaran> for CalendarPasaran {
    fn from(value: calendar::Pasaran) -> Self {
        match value {
            calendar::Pasaran::Legi => CalendarPasaran::Legi,
            calendar::Pasaran::Pahing => CalendarPasaran::Pahing,
            calendar::Pasaran::Pon => CalendarPasaran::Pon,
            calendar::Pasaran::Wage => CalendarPasaran::Wage,
            calendar::Pasaran::Kliwon => CalendarPasaran::Kliwon,
        }
    }
}

impl From<calendar::Weekday> for CalendarWeekday {
    fn from(value: calendar::Weekday) -> Self {
        match value {
            calendar::Weekday::Sunday => CalendarWeekday::Sunday,
            calendar::Weekday::Monday => CalendarWeekday::Monday,
            calendar::Weekday::Tuesday => CalendarWeekday::Tuesday,
            calendar::Weekday::Wednesday => CalendarWeekday::Wednesday,
            calendar::Weekday::Thursday => CalendarWeekday::Thursday,
            calendar::Weekday::Friday => CalendarWeekday::Friday,
            calendar::Weekday::Saturday => CalendarWeekday::Saturday,
        }
    }
}

impl From<CalendarWeekday> for calendar::Weekday {
    fn from(value: CalendarWeekday) -> Self {
        match value {
            CalendarWeekday::Sunday => calendar::Weekday::Sunday,
            CalendarWeekday::Monday => calendar::Weekday::Monday,
            CalendarWeekday::Tuesday => calendar::Weekday::Tuesday,
            CalendarWeekday::Wednesday => calendar::Weekday::Wednesday,
            CalendarWeekday::Thursday => calendar::Weekday::Thursday,
            CalendarWeekday::Friday => calendar::Weekday::Friday,
            CalendarWeekday::Saturday => calendar::Weekday::Saturday,
        }
    }
}

impl From<calendar::MonthMode> for CalendarMonthMode {
    fn from(value: calendar::MonthMode) -> Self {
        match value {
            calendar::MonthMode::Hijri => CalendarMonthMode::Hijri,
            calendar::MonthMode::Gregorian => CalendarMonthMode::Gregorian,
        }
    }
}

impl From<CalendarMonthMode> for calendar::MonthMode {
    fn from(value: CalendarMonthMode) -> Self {
        match value {
            CalendarMonthMode::Hijri => calendar::MonthMode::Hijri,
            CalendarMonthMode::Gregorian => calendar::MonthMode::Gregorian,
        }
    }
}

impl From<calendar::CalendarEventKind> for CalendarEventKind {
    fn from(value: calendar::CalendarEventKind) -> Self {
        match value {
            calendar::CalendarEventKind::Holiday => CalendarEventKind::Holiday,
            calendar::CalendarEventKind::Observance => CalendarEventKind::Observance,
        }
    }
}

impl From<calendar::CalendarEvent> for CalendarEvent {
    fn from(value: calendar::CalendarEvent) -> Self {
        Self {
            id: value.id.to_string(),
            title: value.title.to_string(),
            description: value.description.to_string(),
            source: value.source.to_string(),
            kind: value.kind.into(),
        }
    }
}

impl From<calendar::DayInfo> for CalendarDayInfo {
    fn from(value: calendar::DayInfo) -> Self {
        Self {
            gregorian: value.gregorian.into(),
            hijri: value.hijri.into(),
            weekday: value.weekday.into(),
            pasaran: value.pasaran.into(),
            events: value.events.into_iter().map(CalendarEvent::from).collect(),
        }
    }
}

#[uniffi::export]
pub fn calendar_day_info(year: i32, month: u8, day: u8) -> Result<CalendarDayInfo, DiqotError> {
    let info = calendar::day_info(calendar::GregorianDate::new(year, month, day))?;
    Ok(info.into())
}

#[uniffi::export]
pub fn calendar_gregorian_to_hijri(
    year: i32,
    month: u8,
    day: u8,
) -> Result<CalendarHijriDate, DiqotError> {
    let date = calendar::gregorian_to_hijri(calendar::GregorianDate::new(year, month, day))?;
    Ok(date.into())
}

#[uniffi::export]
pub fn calendar_hijri_to_gregorian(
    year: i32,
    month: u8,
    day: u8,
) -> Result<CalendarGregorianDate, DiqotError> {
    let date = calendar::hijri_to_gregorian(calendar::HijriDate::new(year, month, day))?;
    Ok(date.into())
}

#[uniffi::export]
pub fn calendar_build_month(
    mode: CalendarMonthMode,
    year: i32,
    month: u8,
    week_start: CalendarWeekday,
) -> Result<CalendarMonthGrid, DiqotError> {
    let grid = calendar::build_month(mode.into(), year, month, week_start.into())?;
    Ok(CalendarMonthGrid {
        mode: grid.mode.into(),
        year: grid.year,
        month: grid.month,
        leading_blanks: grid.leading_blanks,
        days: grid.days.into_iter().map(CalendarDayInfo::from).collect(),
    })
}

// --- Arah kiblat & jarak ke Ka'bah ---

#[derive(Debug, Clone, Copy, PartialEq, uniffi::Record)]
pub struct QiblaResult {
    /// Arah kiblat dari Utara sejati, derajat 0–360 searah jarum jam.
    pub bearing_degrees: f64,
    /// Jarak lingkaran besar ke Ka'bah (km).
    pub distance_km: f64,
}

#[uniffi::export]
pub fn compute_qibla(latitude: f64, longitude: f64) -> Result<QiblaResult, DiqotError> {
    let result = qibla::compute_qibla(latitude, longitude)?;
    Ok(QiblaResult {
        bearing_degrees: result.bearing_degrees,
        distance_km: result.distance_km,
    })
}

// --- Modul Musik: parsing Innertube, pemilihan format audio, paket modul, antrean ---

impl From<music::MusicError> for DiqotError {
    fn from(value: music::MusicError) -> Self {
        let reason = value.to_string();
        match value {
            music::MusicError::StreamUnavailable(_) => DiqotError::Unsupported { reason },
            music::MusicError::InvalidJson(_)
            | music::MusicError::InvalidResponse(_)
            | music::MusicError::InvalidPack(_) => DiqotError::InvalidContent { reason },
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicAudioTier {
    Hemat,
    Sedang,
    Tinggi,
}

impl From<MusicAudioTier> for music::AudioTier {
    fn from(value: MusicAudioTier) -> Self {
        match value {
            MusicAudioTier::Hemat => music::AudioTier::Hemat,
            MusicAudioTier::Sedang => music::AudioTier::Sedang,
            MusicAudioTier::Tinggi => music::AudioTier::Tinggi,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicRepeatMode {
    Off,
    All,
    One,
}

impl From<MusicRepeatMode> for music::RepeatMode {
    fn from(value: MusicRepeatMode) -> Self {
        match value {
            MusicRepeatMode::Off => music::RepeatMode::Off,
            MusicRepeatMode::All => music::RepeatMode::All,
            MusicRepeatMode::One => music::RepeatMode::One,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicSearchFilter {
    Songs,
    Videos,
    All,
}

impl From<MusicSearchFilter> for music::SearchFilter {
    fn from(value: MusicSearchFilter) -> Self {
        match value {
            MusicSearchFilter::Songs => music::SearchFilter::Songs,
            MusicSearchFilter::Videos => music::SearchFilter::Videos,
            MusicSearchFilter::All => music::SearchFilter::All,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicQueueFilter {
    All,
    Upcoming,
    Played,
}

impl From<MusicQueueFilter> for music::QueueFilter {
    fn from(value: MusicQueueFilter) -> Self {
        match value {
            MusicQueueFilter::All => music::QueueFilter::All,
            MusicQueueFilter::Upcoming => music::QueueFilter::Upcoming,
            MusicQueueFilter::Played => music::QueueFilter::Played,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicQueueMove {
    Next,
    End,
}

impl From<MusicQueueMove> for music::QueueMove {
    fn from(value: MusicQueueMove) -> Self {
        match value {
            MusicQueueMove::Next => music::QueueMove::Next,
            MusicQueueMove::End => music::QueueMove::End,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicSong {
    pub video_id: String,
    pub title: String,
    pub artists: Vec<String>,
    pub duration_seconds: u32,
    pub thumbnail_url: String,
}

impl From<music::SearchSong> for MusicSong {
    fn from(value: music::SearchSong) -> Self {
        Self {
            video_id: value.video_id,
            title: value.title,
            artists: value.artists,
            duration_seconds: value.duration_seconds,
            thumbnail_url: value.thumbnail_url,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicAudioFormat {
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

impl From<music::AudioFormat> for MusicAudioFormat {
    fn from(value: music::AudioFormat) -> Self {
        Self {
            url: value.url,
            itag: value.itag,
            mime_type: value.mime_type,
            bitrate: value.bitrate,
            sample_rate: value.sample_rate,
            channels: value.channels,
            audio_quality: value.audio_quality,
            content_length: value.content_length,
            expires_at_epoch_seconds: value.expires_at_epoch_seconds,
        }
    }
}

impl From<MusicAudioFormat> for music::AudioFormat {
    fn from(value: MusicAudioFormat) -> Self {
        Self {
            url: value.url,
            itag: value.itag,
            mime_type: value.mime_type,
            bitrate: value.bitrate,
            sample_rate: value.sample_rate,
            channels: value.channels,
            audio_quality: value.audio_quality,
            content_length: value.content_length,
            expires_at_epoch_seconds: value.expires_at_epoch_seconds,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicPlayerResult {
    pub video_id: String,
    pub title: String,
    pub author: String,
    pub duration_seconds: u32,
    pub audio_formats: Vec<MusicAudioFormat>,
}

impl From<music::PlayerResult> for MusicPlayerResult {
    fn from(value: music::PlayerResult) -> Self {
        Self {
            video_id: value.video_id,
            title: value.title,
            author: value.author,
            duration_seconds: value.duration_seconds,
            audio_formats: value
                .audio_formats
                .into_iter()
                .map(MusicAudioFormat::from)
                .collect(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicModuleManifest {
    pub format: u32,
    pub version: String,
    pub pack_url: String,
    pub sha256: String,
    pub size_bytes: u64,
}

impl From<music::MusicModuleManifest> for MusicModuleManifest {
    fn from(value: music::MusicModuleManifest) -> Self {
        Self {
            format: value.format,
            version: value.version,
            pack_url: value.pack_url,
            sha256: value.sha256,
            size_bytes: value.size_bytes,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicPlayerClientConfig {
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

impl From<music::PlayerClientConfig> for MusicPlayerClientConfig {
    fn from(value: music::PlayerClientConfig) -> Self {
        Self {
            client_name: value.client_name,
            client_label: value.client_label,
            client_version: value.client_version,
            user_agent: value.user_agent,
            host: value.host,
            visitor_data: value.visitor_data,
            device_make: value.device_make,
            device_model: value.device_model,
            os_name: value.os_name,
            os_version: value.os_version,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicYoutubeConfig {
    pub client_name: u32,
    pub client_version: String,
    pub user_agent: String,
    pub visitor_data: Option<String>,
    pub client_label: String,
    pub client_host: String,
    pub player: Option<MusicPlayerClientConfig>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicAudioConfig {
    pub preferred_itags: Vec<u32>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicHomeConfig {
    pub queries: Vec<String>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicModulePack {
    pub format: u32,
    pub module_id: String,
    pub version: String,
    pub released_at: String,
    pub min_app_version: String,
    pub youtube_music: MusicYoutubeConfig,
    pub audio: MusicAudioConfig,
    pub home: MusicHomeConfig,
    pub flags: std::collections::HashMap<String, bool>,
}

impl From<music::MusicPack> for MusicModulePack {
    fn from(value: music::MusicPack) -> Self {
        Self {
            format: value.format,
            module_id: value.module_id,
            version: value.version,
            released_at: value.released_at,
            min_app_version: value.min_app_version,
            youtube_music: MusicYoutubeConfig {
                client_name: value.youtube_music.client_name,
                client_version: value.youtube_music.client_version,
                user_agent: value.youtube_music.user_agent,
                visitor_data: value.youtube_music.visitor_data,
                client_label: value.youtube_music.client_label,
                client_host: value.youtube_music.client_host,
                player: value
                    .youtube_music
                    .player
                    .map(MusicPlayerClientConfig::from),
            },
            audio: MusicAudioConfig {
                preferred_itags: value.audio.preferred_itags,
            },
            home: MusicHomeConfig {
                queries: value.home.queries,
            },
            flags: value.flags.into_iter().collect(),
        }
    }
}

#[uniffi::export]
pub fn music_parse_search_response(json: String) -> Result<Vec<MusicSong>, DiqotError> {
    let songs = music::parse_search_response(&json)?;
    Ok(songs.into_iter().map(MusicSong::from).collect())
}

#[uniffi::export]
pub fn music_parse_player_response(json: String) -> Result<MusicPlayerResult, DiqotError> {
    let result = music::parse_player_response(&json)?;
    Ok(result.into())
}

#[uniffi::export]
pub fn music_select_audio_format(
    formats: Vec<MusicAudioFormat>,
    tier: MusicAudioTier,
) -> Option<MusicAudioFormat> {
    let inner: Vec<music::AudioFormat> = formats.into_iter().map(Into::into).collect();
    music::select_audio_format(&inner, tier.into()).map(MusicAudioFormat::from)
}

#[uniffi::export]
pub fn music_parse_module_manifest(json: String) -> Result<MusicModuleManifest, DiqotError> {
    let manifest = music::parse_module_manifest(&json)?;
    Ok(manifest.into())
}

#[uniffi::export]
pub fn music_validate_pack(json: String) -> Result<MusicModulePack, DiqotError> {
    let pack = music::validate_music_pack(&json)?;
    Ok(pack.into())
}

#[uniffi::export]
pub fn music_shuffle_order(len: u32, seed: u64) -> Vec<u32> {
    music::shuffle_order(len, seed)
}

#[uniffi::export]
pub fn music_queue_next_index(
    current_index: i64,
    len: u32,
    repeat: MusicRepeatMode,
    auto_advance: bool,
) -> Option<u32> {
    music::queue_next_index(current_index, len, repeat.into(), auto_advance)
}

#[uniffi::export]
pub fn music_queue_prev_index(
    current_index: i64,
    len: u32,
    repeat: MusicRepeatMode,
) -> Option<u32> {
    music::queue_prev_index(current_index, len, repeat.into())
}

#[uniffi::export]
pub fn music_search_filter_params(filter: MusicSearchFilter) -> Option<String> {
    music::search_filter_params(filter.into()).map(str::to_string)
}

#[uniffi::export]
pub fn music_queue_filter_indices(
    played: Vec<bool>,
    current_index: i64,
    filter: MusicQueueFilter,
) -> Vec<u32> {
    music::queue_filter_indices(&played, current_index, filter.into())
}

#[uniffi::export]
pub fn music_queue_reorder(
    ids: Vec<String>,
    current_id: Option<String>,
    selected_ids: Vec<String>,
    mode: MusicQueueMove,
) -> Vec<String> {
    music::queue_reorder(&ids, current_id.as_deref(), &selected_ids, mode.into())
}

#[uniffi::export]
pub fn music_queue_remove(ids: Vec<String>, selected_ids: Vec<String>) -> Vec<String> {
    music::queue_remove(&ids, &selected_ids)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn exports_qibla_through_ffi_boundary() {
        let result = compute_qibla(-6.2088, 106.8456).expect("qibla Jakarta");
        assert!((result.bearing_degrees - 295.1517).abs() < 0.05);
        assert!((result.distance_km - 7920.14).abs() < 1.0);

        let err = compute_qibla(999.0, 0.0).unwrap_err();
        assert!(matches!(err, DiqotError::InvalidInput { .. }));
        assert!(matches!(
            compute_qibla(f64::NAN, 0.0).unwrap_err(),
            DiqotError::InvalidInput { .. }
        ));
    }

    #[test]
    fn exports_calendar_through_ffi_boundary() {
        let info = calendar_day_info(2026, 12, 21).expect("day info");
        assert_eq!(
            info.hijri,
            CalendarHijriDate {
                year: 1448,
                month: 7,
                day: 12
            }
        );
        assert_eq!(info.weekday, CalendarWeekday::Monday);
        assert_eq!(info.pasaran, CalendarPasaran::Pahing);
        assert!(info.events.is_empty());

        assert_eq!(
            calendar_gregorian_to_hijri(2027, 1, 5).unwrap(),
            CalendarHijriDate {
                year: 1448,
                month: 7,
                day: 27
            }
        );
        assert_eq!(
            calendar_hijri_to_gregorian(1448, 10, 1).unwrap(),
            CalendarGregorianDate {
                year: 2027,
                month: 3,
                day: 9
            }
        );

        let grid = calendar_build_month(CalendarMonthMode::Hijri, 1448, 7, CalendarWeekday::Sunday)
            .expect("grid Hijriah");
        assert_eq!(grid.days.len(), 30);
        assert_eq!(grid.leading_blanks, 4);
        assert_eq!(
            grid.days[0].gregorian,
            CalendarGregorianDate {
                year: 2026,
                month: 12,
                day: 10
            }
        );
        assert_eq!(
            grid.days[26].hijri,
            CalendarHijriDate {
                year: 1448,
                month: 7,
                day: 27
            }
        );
        assert_eq!(grid.days[26].events.len(), 1);
        assert_eq!(grid.days[26].events[0].id, "isra-mikraj");
        assert_eq!(grid.days[26].events[0].kind, CalendarEventKind::Holiday);

        let gregorian = calendar_build_month(
            CalendarMonthMode::Gregorian,
            2026,
            12,
            CalendarWeekday::Sunday,
        )
        .expect("grid Masehi");
        assert_eq!(gregorian.days.len(), 31);
        assert_eq!(gregorian.leading_blanks, 2);

        let err = calendar_day_info(1800, 1, 1).unwrap_err();
        assert!(matches!(err, DiqotError::InvalidInput { .. }));
    }

    #[test]
    fn exports_schedule_through_ffi_boundary() {
        let location = GeoPoint {
            latitude: -6.2088,
            longitude: 106.8456,
            elevation_m: 8.0,
            timezone: "Asia/Jakarta".to_string(),
        };
        let schedule =
            compute_prayer_schedule(location, "2026-12-18".to_string(), default_prayer_params())
                .expect("schedule");
        assert_eq!(schedule.times.len(), 8);
        assert_eq!(schedule.date_local, "2026-12-18");
        assert!(schedule.method_summary.contains("indonesia-20-18"));
        assert_eq!(schedule.time_standard, TimeStandard::LocalCivil);
        assert_eq!(schedule.times[0].display_hhmm, schedule.times[0].local_hhmm);
    }

    #[test]
    fn exports_istiwak_standard_through_ffi_boundary() {
        let location = GeoPoint {
            latitude: -6.2088,
            longitude: 106.8456,
            elevation_m: 8.0,
            timezone: "Asia/Jakarta".to_string(),
        };
        let schedule = compute_prayer_schedule_with_standard(
            location,
            "2026-12-18".to_string(),
            default_prayer_params(),
            TimeStandard::Istiwak,
        )
        .expect("schedule");
        assert_eq!(schedule.time_standard, TimeStandard::Istiwak);
        assert_ne!(schedule.display_offset_seconds, 0);
        assert_ne!(schedule.times[0].display_hhmm, schedule.times[0].local_hhmm);
    }

    #[test]
    fn maps_domain_error() {
        let location = GeoPoint {
            latitude: 999.0,
            longitude: 0.0,
            elevation_m: 0.0,
            timezone: "Asia/Jakarta".to_string(),
        };
        let err =
            compute_prayer_schedule(location, "2026-12-18".to_string(), default_prayer_params())
                .unwrap_err();
        assert!(matches!(err, DiqotError::InvalidInput { .. }));
    }

    #[test]
    fn exposes_sholawat_library_through_ffi_boundary() {
        let json = include_str!(concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/../../../content/majmuk/sholawat-lengkap.json"
        ));
        let library = SholawatLibrary::new(json.to_string()).expect("library sholawat");
        let info = library.package_info();
        assert_eq!(info.package_id, "buku-sholawat-id");
        assert_eq!(info.schema_version, 3);
        assert!(info.reading_count >= 274);

        let all = library.readings(None, None);
        assert_eq!(all.len() as u32, info.reading_count);
        assert!(all.iter().all(|reading| {
            reading.kind == SholawatKind::Sholawat
                && (reading.jenis == Some(SholawatJenis::Arab)
                    || reading.jenis == Some(SholawatJenis::Suluk))
        }));

        let arab = library.readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Arab));
        assert_eq!(arab.len(), 256);
        let suluk = library.readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Suluk));
        assert_eq!(suluk.len(), 18);
        assert!(library
            .readings(Some(SholawatKind::KitabMaulid), None)
            .is_empty());

        let hits = library.search("addinu lana".to_string());
        assert_eq!(
            hits.first().map(|hit| hit.id.as_str()),
            Some("tunggal-addinu-lana")
        );

        let detail = library
            .reading("tunggal-addinu-lana".to_string())
            .expect("detail bacaan");
        assert_eq!(detail.sections.len(), 1);
        assert_eq!(detail.sections[0].bait[0].number, 1);
        assert!(!detail.sections[0].bait[0].shadr.is_empty());
        assert!(detail.sections[0].bait[0].translation.contains("hak"));
        assert_eq!(detail.verification, SholawatVerificationStatus::Draft);

        let paired_reading = library
            .reading("tunggal-adimis-sholata-alal-habib".to_string())
            .expect("detail Adimish Sholata");
        let paired = &paired_reading.sections[0].bait[0];
        assert_eq!(paired.number, 1);
        assert!(!paired.shadr.is_empty());
        assert!(!paired.ajuz.is_empty());

        let ordered = library.readings_by_ids(vec![
            "tunggal-ya-nabi-salam-alaika".to_string(),
            "tidak-ada".to_string(),
            "suluk-adimishsholata-alal-habib".to_string(),
        ]);
        assert_eq!(ordered.len(), 2);
        assert_eq!(ordered[0].kind, SholawatKind::Sholawat);
        assert_eq!(ordered[0].jenis, Some(SholawatJenis::Arab));
        assert_eq!(ordered[1].kind, SholawatKind::Sholawat);
        assert_eq!(ordered[1].jenis, Some(SholawatJenis::Suluk));
        assert!(library.reading("tidak-ada".to_string()).is_none());
    }

    fn majmuk_pack_json(
        package_id: &str,
        version: &str,
        kind: &str,
        items: &[(&str, &str)],
    ) -> String {
        let readings = items
            .iter()
            .map(|(id, title)| {
                format!(
                    r#"{{"id":"{id}","title":"{title}","arabicTitle":"عنوان","kind":"{kind}","summary":"Ringkasan","author":"Penulis","source":"Sumber","attribution":"Atribusi","license":"CC0","verification":"draft","tags":[],"sections":[{{"title":"Bagian","bait":[{{"number":1,"shadr":"نص","latin":"teks","translation":"arti"}}]}}]}}"#
                )
            })
            .collect::<Vec<_>>()
            .join(",");
        format!(
            r#"{{"schemaVersion":3,"packageId":"{package_id}","packageVersion":"{version}","title":"Paket Uji","locale":"id-ID","updatedAt":"2026-12-23","notes":"uji","readings":[{readings}]}}"#
        )
    }

    #[test]
    fn parses_majmuk_manifest_and_merges_packs_through_ffi_boundary() {
        let sha = "b".repeat(64);
        let manifest_json = format!(
            r#"{{"format":1,"module":"majmuk","updatedAt":"2026-12-23","packs":[{{"id":"rotib","title":"Rotib","kind":"rotib","version":"1.1.0","releasedAt":"2026-12-23","minAppVersion":"0.2.0","packUrl":"https://example.com/majmuk/rotib.json","sha256":"{sha}","sizeBytes":2048,"removedIds":["rotib-lama"]}}]}}"#
        );
        let manifest = parse_majmuk_manifest(manifest_json).expect("manifest Majmuk valid");
        assert_eq!(manifest.format, 1);
        assert_eq!(manifest.packs.len(), 1);
        let pack = &manifest.packs[0];
        assert_eq!(pack.id, "rotib");
        assert_eq!(pack.kind, SholawatKind::Rotib);
        assert_eq!(pack.version, "1.1.0");
        assert_eq!(pack.removed_ids, vec!["rotib-lama".to_string()]);
        assert!(matches!(
            parse_majmuk_manifest("{ bukan json".to_string()),
            Err(DiqotError::InvalidContent { .. })
        ));

        let old = majmuk_pack_json("rotib", "1.0.0", "rotib", &[("rotib-a", "Rotib A")]);
        let new = majmuk_pack_json("rotib", "1.1.0", "rotib", &[("rotib-b", "Rotib B")]);
        let merged =
            sholawat_merge_pack(Some(old.clone()), new.clone(), SholawatKind::Rotib, vec![])
                .expect("merge sukses");
        let library = SholawatLibrary::new(merged).expect("hasil merge bisa dibuka");
        let all = library.readings(Some(SholawatKind::Rotib), None);
        let ids: Vec<&str> = all.iter().map(|reading| reading.id.as_str()).collect();
        assert_eq!(ids, vec!["rotib-a", "rotib-b"]);
        assert_eq!(library.package_info().package_version, "1.1.0");

        let removed = sholawat_merge_pack(
            Some(old),
            new,
            SholawatKind::Rotib,
            vec!["rotib-a".to_string()],
        )
        .expect("merge dengan removedIds");
        let library = SholawatLibrary::new(removed).expect("bisa dibuka");
        let remaining: Vec<String> = library
            .readings(Some(SholawatKind::Rotib), None)
            .into_iter()
            .map(|reading| reading.id)
            .collect();
        assert_eq!(remaining, vec!["rotib-b".to_string()]);
    }

    #[test]
    fn rejects_invalid_sholawat_package_through_ffi_boundary() {
        let result = SholawatLibrary::new("{ bukan json".to_string());
        match result {
            Ok(_) => panic!("paket tidak valid seharusnya ditolak"),
            Err(DiqotError::InvalidContent { reason }) => {
                assert!(!reason.is_empty());
            }
            Err(other) => panic!("varian error tidak terduga: {other:?}"),
        }
    }

    #[test]
    fn exports_custom_reading_validation_and_search_through_ffi_boundary() {
        let input = SholawatCustomReadingInput {
            title: "  Sholawat Pagi  ".to_string(),
            jenis: SholawatJenis::Arab,
            primary_text: "  اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ  ".to_string(),
            latin: "  Allahumma shalli 'ala Muhammad  ".to_string(),
            translation: "  Ya Allah limpahkan sholawat  ".to_string(),
        };
        let clean = sholawat_normalize_custom_reading(input).expect("normalisasi bacaan kustom");
        assert_eq!(clean.title, "Sholawat Pagi");
        assert_eq!(clean.primary_text, "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ");
        assert_eq!(clean.latin, "Allahumma shalli 'ala Muhammad");
        assert_eq!(clean.translation, "Ya Allah limpahkan sholawat");

        assert!(sholawat_custom_reading_matches(
            "salawat".to_string(),
            clean.clone()
        ));
        assert!(sholawat_custom_reading_matches(
            "اللهم صل علي محمد".to_string(),
            clean.clone()
        ));
        assert!(sholawat_custom_reading_matches(
            "limpahkan".to_string(),
            clean.clone()
        ));
        assert!(!sholawat_custom_reading_matches(
            "tidakada".to_string(),
            clean.clone()
        ));

        let blank_title = SholawatCustomReadingInput {
            title: "   ".to_string(),
            ..clean
        };
        let err = sholawat_normalize_custom_reading(blank_title).unwrap_err();
        match err {
            DiqotError::InvalidContent { reason } => {
                assert!(reason.contains("Judul sholawat wajib diisi."));
            }
            other => panic!("varian error tidak terduga: {other:?}"),
        }

        let non_arab = SholawatCustomReadingInput {
            title: "Lirik".to_string(),
            jenis: SholawatJenis::Lokal,
            primary_text: "Teks lokal".to_string(),
            latin: "harus dibuang".to_string(),
            translation: "arti".to_string(),
        };
        let clean_non_arab =
            sholawat_normalize_custom_reading(non_arab).expect("normalisasi bacaan lokal");
        assert!(clean_non_arab.latin.is_empty());
        assert_eq!(clean_non_arab.primary_text, "Teks lokal");
    }

    #[test]
    fn exports_music_search_and_player_parsing_through_ffi_boundary() {
        let search_json = r#"{
          "contents": { "sectionListRenderer": { "contents": [ { "musicShelfRenderer": { "contents": [
            { "musicResponsiveListItemRenderer": {
              "playlistItemData": { "videoId": "abc" },
              "thumbnail": { "musicThumbnailRenderer": { "thumbnail": { "thumbnails": [
                { "url": "https://img.example/big.jpg", "width": 544, "height": 544 }
              ] } } },
              "flexColumns": [
                { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Judul" } ] } } },
                { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                  { "text": "Artis" }, { "text": " • " }, { "text": "Album" }, { "text": " • " }, { "text": "3:20" }
                ] } } }
              ]
            } }
          ] } } ] } }
        }"#;
        let songs = music_parse_search_response(search_json.to_string()).expect("pencarian");
        assert_eq!(songs.len(), 1);
        assert_eq!(songs[0].video_id, "abc");
        assert_eq!(songs[0].title, "Judul");
        assert_eq!(songs[0].artists, vec!["Artis".to_string()]);
        assert_eq!(songs[0].duration_seconds, 200);
        assert_eq!(songs[0].thumbnail_url, "https://img.example/big.jpg");

        let player_json = r#"{
          "playabilityStatus": { "status": "OK" },
          "videoDetails": { "videoId": "abc", "title": "Judul", "author": "Artis", "lengthSeconds": "200" },
          "streamingData": { "adaptiveFormats": [
            { "itag": 140, "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"", "bitrate": 129748, "audioSampleRate": "44100", "audioChannels": 2, "url": "https://rr1.googlevideo.com/videoplayback?expire=1798000200" },
            { "itag": 251, "mimeType": "audio/webm; codecs=\"opus\"", "bitrate": 160000, "audioSampleRate": "48000", "audioChannels": 2, "url": "https://rr1.googlevideo.com/videoplayback?expire=1798000100" },
            { "itag": 141, "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"", "bitrate": 256000, "audioSampleRate": "44100", "audioChannels": 2, "url": "https://rr1.googlevideo.com/videoplayback?expire=1798000300" }
          ] }
        }"#;
        let player = music_parse_player_response(player_json.to_string()).expect("pemutar");
        assert_eq!(player.video_id, "abc");
        assert_eq!(player.title, "Judul");
        assert_eq!(player.author, "Artis");
        assert_eq!(player.duration_seconds, 200);
        assert_eq!(player.audio_formats.len(), 3);
        assert_eq!(
            player.audio_formats[0].expires_at_epoch_seconds,
            1_798_000_200
        );

        assert_eq!(
            music_select_audio_format(player.audio_formats.clone(), MusicAudioTier::Sedang)
                .map(|format| format.itag),
            Some(140)
        );
        assert_eq!(
            music_select_audio_format(player.audio_formats.clone(), MusicAudioTier::Tinggi)
                .map(|format| format.itag),
            Some(141)
        );
        assert_eq!(
            music_select_audio_format(player.audio_formats, MusicAudioTier::Hemat)
                .map(|format| format.itag),
            Some(140)
        );

        assert!(matches!(
            music_parse_search_response("{ bukan json".to_string()).unwrap_err(),
            DiqotError::InvalidContent { .. }
        ));
        let unavailable =
            r#"{"playabilityStatus":{"status":"LOGIN_REQUIRED","reason":"Perlu masuk"}}"#;
        assert!(matches!(
            music_parse_player_response(unavailable.to_string()).unwrap_err(),
            DiqotError::Unsupported { .. }
        ));
    }

    #[test]
    fn exports_music_module_pack_and_queue_through_ffi_boundary() {
        let manifest_json = r#"{
          "format": 1,
          "version": "1.0.0",
          "packUrl": "https://example.com/music-module.json",
          "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
          "sizeBytes": 2048
        }"#;
        let manifest = music_parse_module_manifest(manifest_json.to_string()).expect("manifest");
        assert_eq!(manifest.version, "1.0.0");
        assert_eq!(manifest.size_bytes, 2048);

        let pack_json = r#"{
          "format": 1,
          "moduleId": "music",
          "version": "1.0.0",
          "releasedAt": "2026-12-23",
          "minAppVersion": "0.2.0",
          "youtubeMusic": {
            "clientName": 67,
            "clientVersion": "1.20260707.12.00",
            "userAgent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)",
            "visitorData": "visitor-1"
          },
          "home": { "queries": ["Lagu populer Indonesia"] },
          "flags": { "offline_download": true }
        }"#;
        let pack = music_validate_pack(pack_json.to_string()).expect("paket modul");
        assert_eq!(pack.module_id, "music");
        assert_eq!(pack.youtube_music.client_name, 67);
        assert_eq!(
            pack.youtube_music.visitor_data.as_deref(),
            Some("visitor-1")
        );
        assert_eq!(
            pack.home.queries,
            vec!["Lagu populer Indonesia".to_string()]
        );
        assert_eq!(pack.flags.get("offline_download"), Some(&true));

        assert!(matches!(
            music_validate_pack("{}".to_string()).unwrap_err(),
            DiqotError::InvalidContent { .. }
        ));

        assert_eq!(music_shuffle_order(5, 7), music::shuffle_order(5, 7));
        assert_eq!(
            music_queue_next_index(4, 5, MusicRepeatMode::Off, true),
            None
        );
        assert_eq!(
            music_queue_next_index(4, 5, MusicRepeatMode::All, true),
            Some(0)
        );
        assert_eq!(
            music_queue_next_index(2, 5, MusicRepeatMode::One, true),
            Some(2)
        );
        assert_eq!(music_queue_prev_index(0, 5, MusicRepeatMode::All), Some(4));
        assert_eq!(music_queue_prev_index(0, 5, MusicRepeatMode::Off), Some(0));
    }
}
