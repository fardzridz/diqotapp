//! Jembatan UniFFI untuk far-fajr core.
//!
//! Crate ini adalah satu-satunya pintu masuk yang diekspor ke Kotlin.
//! Tipe domain murni dipetakan ke DTO UniFFI agar core tetap bersih.

use far_fajr_domain as domain;
use far_fajr_prayer_engine as engine;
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
pub enum SholawatCategory {
    Maulid,
    Qasidah,
    Majelis,
    Harian,
    Pilihan,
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
    pub category: SholawatCategory,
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
    pub category: SholawatCategory,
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

impl From<SholawatCategory> for domain::SholawatCategory {
    fn from(value: SholawatCategory) -> Self {
        match value {
            SholawatCategory::Maulid => domain::SholawatCategory::Maulid,
            SholawatCategory::Qasidah => domain::SholawatCategory::Qasidah,
            SholawatCategory::Majelis => domain::SholawatCategory::Majelis,
            SholawatCategory::Harian => domain::SholawatCategory::Harian,
            SholawatCategory::Pilihan => domain::SholawatCategory::Pilihan,
        }
    }
}

impl From<domain::SholawatCategory> for SholawatCategory {
    fn from(value: domain::SholawatCategory) -> Self {
        match value {
            domain::SholawatCategory::Maulid => SholawatCategory::Maulid,
            domain::SholawatCategory::Qasidah => SholawatCategory::Qasidah,
            domain::SholawatCategory::Majelis => SholawatCategory::Majelis,
            domain::SholawatCategory::Harian => SholawatCategory::Harian,
            domain::SholawatCategory::Pilihan => SholawatCategory::Pilihan,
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
            category: value.category.into(),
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
            category: value.category.into(),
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

    pub fn readings(&self, category: Option<SholawatCategory>) -> Vec<SholawatReadingSummary> {
        self.inner
            .readings(category.map(Into::into))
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

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn exports_schedule_through_ffi_boundary() {
        let location = GeoPoint {
            latitude: -6.2088,
            longitude: 106.8456,
            elevation_m: 8.0,
            timezone: "Asia/Jakarta".to_string(),
        };
        let schedule = compute_prayer_schedule(
            location,
            "2026-12-18".to_string(),
            default_prayer_params(),
        )
        .expect("schedule");
        assert_eq!(schedule.times.len(), 8);
        assert_eq!(schedule.date_local, "2026-12-18");
        assert!(schedule.method_summary.contains("far-fajr-poc"));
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
        let err = compute_prayer_schedule(
            location,
            "2026-12-18".to_string(),
            default_prayer_params(),
        )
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
        assert_eq!(info.schema_version, 1);
        assert!(info.reading_count >= 8);

        let all = library.readings(None);
        assert_eq!(all.len() as u32, info.reading_count);

        let qasidah = library.readings(Some(SholawatCategory::Qasidah));
        assert_eq!(qasidah.len(), 1);
        assert_eq!(qasidah[0].id, "qasidah-burdah");

        let hits = library.search("tibbil".to_string());
        assert_eq!(hits.first().map(|hit| hit.id.as_str()), Some("sholawat-tibbil-qulub"));

        let detail = library
            .reading("sholawat-tibbil-qulub".to_string())
            .expect("detail bacaan");
        assert_eq!(detail.sections.len(), 1);
        assert!(!detail.sections[0].passages[0].arabic.is_empty());
        assert!(detail.sections[0].passages[0].translation.contains("kesembuhan"));
        assert_eq!(detail.verification, SholawatVerificationStatus::Draft);

        let ordered = library.readings_by_ids(vec![
            "majelis-ya-nabi-salam-alaika".to_string(),
            "tidak-ada".to_string(),
            "sholawat-fatih".to_string(),
        ]);
        assert_eq!(ordered.len(), 2);
        assert_eq!(ordered[0].category, SholawatCategory::Majelis);
        assert_eq!(ordered[1].category, SholawatCategory::Pilihan);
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
}

