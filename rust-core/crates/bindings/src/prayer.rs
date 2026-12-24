use crate::DiqotError;
use diqot_domain as domain;
use diqot_prayer_engine as engine;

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
    pub sunrise_angle: f64,
    pub dhuha_angle: Option<f64>,
    pub dhuhr_extra_seconds: i32,
    pub falak_dip: bool,
    pub falak_table: bool,
    pub imsak_from_base: bool,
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

#[uniffi::export]
pub fn prayer_presets() -> Vec<PrayerParams> {
    engine::presets().into_iter().map(Into::into).collect()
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
            sunrise_angle: value.sunrise_angle,
            dhuha_angle: value.dhuha_angle,
            dhuhr_extra_seconds: value.dhuhr_extra_seconds,
            falak_dip: value.falak_dip,
            falak_table: value.falak_table,
            imsak_from_base: value.imsak_from_base,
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
            sunrise_angle: value.sunrise_angle,
            dhuha_angle: value.dhuha_angle,
            dhuhr_extra_seconds: value.dhuhr_extra_seconds,
            falak_dip: value.falak_dip,
            falak_table: value.falak_table,
            imsak_from_base: value.imsak_from_base,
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
