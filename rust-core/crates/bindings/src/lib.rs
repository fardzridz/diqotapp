//! Jembatan UniFFI untuk far-fajr core.
//!
//! Crate ini adalah satu-satunya pintu masuk yang diekspor ke Kotlin.
//! Tipe domain murni dipetakan ke DTO UniFFI agar core tetap bersih.

use far_fajr_calendar_engine as calendar;
use far_fajr_domain as domain;
use far_fajr_prayer_engine as engine;
use far_fajr_qibla_engine as qibla;
use far_fajr_sholawat_engine as sholawat;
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
pub struct SholawatPassage {
    pub arabic: String,
    pub latin: String,
    pub translation: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatSection {
    pub title: String,
    pub passages: Vec<SholawatPassage>,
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
pub enum FarFajrError {
    #[error("input tidak valid: {reason}")]
    InvalidInput { reason: String },
    #[error("perhitungan tidak didukung: {reason}")]
    Unsupported { reason: String },
    #[error("konten tidak valid: {reason}")]
    InvalidContent { reason: String },
}

impl From<domain::CoreError> for FarFajrError {
    fn from(value: domain::CoreError) -> Self {
        match value {
            domain::CoreError::InvalidDate(message)
            | domain::CoreError::InvalidCoordinates(message)
            | domain::CoreError::InvalidParameter(message) => {
                FarFajrError::InvalidInput { reason: message }
            }
            domain::CoreError::UnsupportedTimeZone(message)
            | domain::CoreError::HighLatitude(message)
            | domain::CoreError::Calculation(message) => {
                FarFajrError::Unsupported { reason: message }
            }
            domain::CoreError::InvalidContent(message) => {
                FarFajrError::InvalidContent { reason: message }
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
                    passages: section
                        .passages
                        .iter()
                        .map(|passage| SholawatPassage {
                            arabic: passage.arabic.clone(),
                            latin: passage.latin.clone(),
                            translation: passage.translation.clone(),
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
    pub fn new(package_json: String) -> Result<Arc<Self>, FarFajrError> {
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

/// Validasi + normalisasi bacaan kustom pengguna di `sholawat-engine`.
#[uniffi::export]
pub fn sholawat_normalize_custom_reading(
    input: SholawatCustomReadingInput,
) -> Result<SholawatCustomReadingInput, FarFajrError> {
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
) -> Result<PrayerSchedule, FarFajrError> {
    compute_prayer_schedule_with_standard(location, date_local, params, TimeStandard::LocalCivil)
}

#[uniffi::export]
pub fn compute_prayer_schedule_with_standard(
    location: GeoPoint,
    date_local: String,
    params: PrayerParams,
    standard: TimeStandard,
) -> Result<PrayerSchedule, FarFajrError> {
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
pub fn calendar_day_info(year: i32, month: u8, day: u8) -> Result<CalendarDayInfo, FarFajrError> {
    let info = calendar::day_info(calendar::GregorianDate::new(year, month, day))?;
    Ok(info.into())
}

#[uniffi::export]
pub fn calendar_gregorian_to_hijri(
    year: i32,
    month: u8,
    day: u8,
) -> Result<CalendarHijriDate, FarFajrError> {
    let date = calendar::gregorian_to_hijri(calendar::GregorianDate::new(year, month, day))?;
    Ok(date.into())
}

#[uniffi::export]
pub fn calendar_hijri_to_gregorian(
    year: i32,
    month: u8,
    day: u8,
) -> Result<CalendarGregorianDate, FarFajrError> {
    let date = calendar::hijri_to_gregorian(calendar::HijriDate::new(year, month, day))?;
    Ok(date.into())
}

#[uniffi::export]
pub fn calendar_build_month(
    mode: CalendarMonthMode,
    year: i32,
    month: u8,
    week_start: CalendarWeekday,
) -> Result<CalendarMonthGrid, FarFajrError> {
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
pub fn compute_qibla(latitude: f64, longitude: f64) -> Result<QiblaResult, FarFajrError> {
    let result = qibla::compute_qibla(latitude, longitude)?;
    Ok(QiblaResult {
        bearing_degrees: result.bearing_degrees,
        distance_km: result.distance_km,
    })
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
        assert!(matches!(err, FarFajrError::InvalidInput { .. }));
        assert!(matches!(
            compute_qibla(f64::NAN, 0.0).unwrap_err(),
            FarFajrError::InvalidInput { .. }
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
        assert!(matches!(err, FarFajrError::InvalidInput { .. }));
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
        assert!(matches!(err, FarFajrError::InvalidInput { .. }));
    }

    #[test]
    fn exposes_sholawat_library_through_ffi_boundary() {
        let json = include_str!(concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/../../../content/sholawat/buku-sholawat-id-v1.json"
        ));
        let library = SholawatLibrary::new(json.to_string()).expect("library sholawat");
        let info = library.package_info();
        assert_eq!(info.package_id, "buku-sholawat-id");
        assert_eq!(info.schema_version, 2);
        assert!(info.reading_count >= 8);

        let all = library.readings(None, None);
        assert_eq!(all.len() as u32, info.reading_count);
        assert!(all
            .iter()
            .all(|reading| reading.kind == SholawatKind::Sholawat
                && reading.jenis == Some(SholawatJenis::Arab)));

        let arab = library.readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Arab));
        assert_eq!(arab.len(), all.len());
        assert!(library
            .readings(Some(SholawatKind::KitabMaulid), None)
            .is_empty());
        assert!(library
            .readings(None, Some(SholawatJenis::Suluk))
            .is_empty());

        let hits = library.search("tibbil".to_string());
        assert_eq!(
            hits.first().map(|hit| hit.id.as_str()),
            Some("sholawat-tibbil-qulub")
        );

        let detail = library
            .reading("sholawat-tibbil-qulub".to_string())
            .expect("detail bacaan");
        assert_eq!(detail.sections.len(), 1);
        assert!(!detail.sections[0].passages[0].arabic.is_empty());
        assert!(detail.sections[0].passages[0]
            .translation
            .contains("kesembuhan"));
        assert_eq!(detail.verification, SholawatVerificationStatus::Draft);

        let ordered = library.readings_by_ids(vec![
            "majelis-ya-nabi-salam-alaika".to_string(),
            "tidak-ada".to_string(),
            "sholawat-fatih".to_string(),
        ]);
        assert_eq!(ordered.len(), 2);
        assert_eq!(ordered[0].kind, SholawatKind::Sholawat);
        assert_eq!(ordered[0].jenis, Some(SholawatJenis::Arab));
        assert_eq!(ordered[1].kind, SholawatKind::Sholawat);
        assert_eq!(ordered[1].jenis, Some(SholawatJenis::Arab));
        assert!(library.reading("tidak-ada".to_string()).is_none());
    }

    #[test]
    fn rejects_invalid_sholawat_package_through_ffi_boundary() {
        let result = SholawatLibrary::new("{ bukan json".to_string());
        match result {
            Ok(_) => panic!("paket tidak valid seharusnya ditolak"),
            Err(FarFajrError::InvalidContent { reason }) => {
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
            FarFajrError::InvalidContent { reason } => {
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
}
