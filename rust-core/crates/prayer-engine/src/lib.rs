//! Mesin perhitungan waktu sholat diqot.
//!
//! Implementasi POC Fase 0 memakai pendekatan astronomi NOAA/Meeus yang
//! disederhanakan. Parameter default belum diklaim sebagai metode resmi;
//! validasi ahli falak dan golden test multi-kota tetap diperlukan sebelum rilis.

use chrono::{Duration, LocalResult, NaiveDate, NaiveDateTime, Offset, TimeZone, Timelike};
use chrono_tz::Tz;
use diqot_domain::{
    CoreError, GeoPoint, PrayerKey, PrayerParams, PrayerSchedule, PrayerTime, TimeStandard,
};
use std::str::FromStr;

mod falak;
mod presets;
pub use presets::presets;

const J2000_JD: f64 = 2451545.0;
const UNIX_EPOCH_JD: f64 = 2440587.5;
const SECONDS_PER_DAY: i64 = 86_400;

/// Titik masuk utama: hitung jadwal sholat satu hari lokal dengan standar waktu setempat.
pub fn compute_prayer_schedule(
    geo: &GeoPoint,
    date_local: &str,
    params: &PrayerParams,
) -> Result<PrayerSchedule, CoreError> {
    compute_prayer_schedule_with_standard(geo, date_local, params, TimeStandard::LocalCivil)
}

/// Hitung jadwal sholat dan konversi jam tampilannya ke standar waktu yang dipilih.
///
/// Konvensi tampilan:
/// - `LocalCivil`: jam sipil zona waktu (WIB/WITA/WIT).
/// - `Istiwak`: waktu matahari hakiki dengan zawal (solar noon) = 12:00:00.
/// - `Ghurubiyah`: waktu berbasis Maghrib dengan sunset dasar = 12:00:00.
///   Profil tabel mengikuti jam 00 Digital Falak untuk acuan WIS dan Ghurubiyah.
///   Instan absolut (`epoch_seconds`) tidak berubah; hanya jam tampilan yang dikonversi.
pub fn compute_prayer_schedule_with_standard(
    geo: &GeoPoint,
    date_local: &str,
    params: &PrayerParams,
    standard: TimeStandard,
) -> Result<PrayerSchedule, CoreError> {
    validate_inputs(geo, params)?;

    let date = NaiveDate::parse_from_str(date_local, "%Y-%m-%d").map_err(|_| {
        CoreError::InvalidDate(format!("format harus YYYY-MM-DD, diterima: {date_local}"))
    })?;
    let tz = Tz::from_str(&geo.timezone)
        .map_err(|_| CoreError::UnsupportedTimeZone(geo.timezone.clone()))?;

    let noon = date
        .and_hms_opt(12, 0, 0)
        .ok_or_else(|| CoreError::InvalidDate(date_local.to_string()))?;
    let offset_seconds = resolve_offset_seconds(&tz, noon)
        .ok_or_else(|| CoreError::UnsupportedTimeZone(geo.timezone.clone()))?;
    let daily = if params.falak_table {
        falak::calculate(geo, date, offset_seconds, params, standard)?
    } else {
        noaa_times(geo, date, offset_seconds, params, standard)?
    };
    let display_offset_seconds = daily.display_offset;

    let midnight = date
        .and_hms_opt(0, 0, 0)
        .ok_or_else(|| CoreError::InvalidDate(date_local.to_string()))?;

    let mut times = Vec::with_capacity(PrayerKey::ALL.len());
    for (key, total_seconds) in PrayerKey::ALL.into_iter().zip(daily.local_seconds) {
        let local_naive = midnight + Duration::seconds(total_seconds);
        let epoch_seconds = resolve_epoch_seconds(&tz, local_naive, offset_seconds);
        let display_seconds = shift_time_of_day(
            local_naive.hour() as i64 * 3600
                + local_naive.minute() as i64 * 60
                + local_naive.second() as i64,
            display_offset_seconds,
        );
        times.push(PrayerTime {
            key,
            epoch_seconds,
            local_hhmm: format_clock_hhmm(total_seconds),
            local_hhmmss: format_hhmmss(local_naive),
            display_hhmm: format_clock_hhmm(display_seconds),
            display_hhmmss: format_clock_hhmmss(display_seconds),
        });
    }

    if let Some(pair) = reversed_pair(&times) {
        return Err(CoreError::InvalidParameter(format!(
            "{} jatuh setelah {} pada {}. Periksa sudut, interval dan ihtiyati.",
            pair[0].key.label_id(),
            pair[1].key.label_id(),
            date
        )));
    }
    let dhuha_method = match params.dhuha_angle {
        Some(angle) => format!("+{angle}°"),
        None => format!(
            "{} menit setelah terbit dasar",
            params.dhuha_minutes_after_sunrise
        ),
    };
    let margin = &params.ihtiyati;
    let method_summary =
        format!(
        "{} · {} · Subuh −{}° · Isya −{}° · Terbit −{}° · Maghrib −{}° · Dhuha {} · Ashar {}×\n\
         Ihtiyati Subuh, Dzuhur, Ashar, Maghrib, Isya (detik)  {:+} / {:+} / {:+} / {:+} / {:+}",
        params.method_id,
        if params.falak_table { "Tabel Digital Falak 2.4.7" } else { "NOAA/Meeus" },
        params.fajr_angle,
        params.isha_angle,
        params.sunrise_angle,
        params.maghrib_angle,
        dhuha_method,
        params.asr_shadow_factor,
        margin.fajr * 60,
        margin.dhuhr * 60 + params.dhuhr_extra_seconds,
        margin.asr * 60,
        margin.maghrib * 60,
        margin.isha * 60
    );

    Ok(PrayerSchedule {
        date_local: date.format("%Y-%m-%d").to_string(),
        times,
        method_summary,
        time_standard: standard,
        display_offset_seconds,
    })
}

struct DailyTimes {
    // Urutan mengikuti PrayerKey::ALL. Detik dapat melampaui batas tanggal sipil.
    local_seconds: [i64; 8],
    display_offset: i64,
}

fn noaa_times(
    geo: &GeoPoint,
    date: NaiveDate,
    offset_seconds: i32,
    params: &PrayerParams,
    standard: TimeStandard,
) -> Result<DailyTimes, CoreError> {
    let offset_hours = offset_seconds as f64 / 3600.0;

    // Evaluasi posisi matahari pada tengah hari lokal (dikonversi ke UTC).
    let jd0 = julian_day_at_00_utc(date);
    let jd_eval = jd0 + (12.0 - offset_hours) / 24.0;
    let solar = solar_position(jd_eval);

    let solar_noon = 12.0 - solar.equation_of_time_min / 60.0 - geo.longitude / 15.0 + offset_hours;

    let altitude_dip_deg = if params.altitude_correction {
        elevation_dip_deg(geo.elevation_m, params.falak_dip)
    } else {
        0.0
    };

    let fajr_alt = -params.fajr_angle;
    let sunrise_alt = -(params.sunrise_angle + altitude_dip_deg);
    let maghrib_alt = -(params.maghrib_angle + altitude_dip_deg);
    let isha_alt = -params.isha_angle;
    let asr_alt = asr_altitude_deg(
        geo.latitude,
        solar.declination_deg,
        params.asr_shadow_factor,
    );

    let fajr_hour_angle = hour_angle_deg(geo.latitude, solar.declination_deg, fajr_alt)?;
    let sunrise_hour_angle = hour_angle_deg(geo.latitude, solar.declination_deg, sunrise_alt)?;
    let asr_hour_angle = hour_angle_deg(geo.latitude, solar.declination_deg, asr_alt)?;
    let maghrib_hour_angle = hour_angle_deg(geo.latitude, solar.declination_deg, maghrib_alt)?;
    let isha_hour_angle = hour_angle_deg(geo.latitude, solar.declination_deg, isha_alt)?;

    let fajr_base = solar_noon - fajr_hour_angle / 15.0;
    let sunrise_base = solar_noon - sunrise_hour_angle / 15.0;
    let dhuhr_base = solar_noon;
    let asr_base = solar_noon + asr_hour_angle / 15.0;
    let maghrib_base = solar_noon + maghrib_hour_angle / 15.0;
    let isha_base = solar_noon + isha_hour_angle / 15.0;

    let display_offset_seconds: i64 = match standard {
        TimeStandard::LocalCivil => 0,
        TimeStandard::Istiwak => 12 * 3600 - (solar_noon * 3600.0).round() as i64,
        TimeStandard::Ghurubiyah => 12 * 3600 - (maghrib_base * 3600.0).round() as i64,
    };

    let fajr = fajr_base + params.ihtiyati.fajr as f64 / 60.0;
    let imsak_anchor = if params.imsak_from_base {
        fajr_base
    } else {
        fajr
    };
    let dhuha_base = match params.dhuha_angle {
        Some(altitude) => {
            solar_noon - hour_angle_deg(geo.latitude, solar.declination_deg, altitude)? / 15.0
        }
        None => sunrise_base + params.dhuha_minutes_after_sunrise as f64 / 60.0,
    };
    let hours = [
        imsak_anchor + (params.ihtiyati.imsak - params.imsak_minutes_before_fajr) as f64 / 60.0,
        fajr,
        sunrise_base + params.ihtiyati.sunrise as f64 / 60.0,
        dhuha_base + params.ihtiyati.dhuha as f64 / 60.0,
        dhuhr_base + (params.ihtiyati.dhuhr * 60 + params.dhuhr_extra_seconds) as f64 / 3600.0,
        asr_base + params.ihtiyati.asr as f64 / 60.0,
        maghrib_base + params.ihtiyati.maghrib as f64 / 60.0,
        isha_base + params.ihtiyati.isha as f64 / 60.0,
    ];

    Ok(DailyTimes {
        local_seconds: hours.map(|time| (time * 3600.0).round() as i64),
        display_offset: display_offset_seconds,
    })
}

fn validate_inputs(geo: &GeoPoint, params: &PrayerParams) -> Result<(), CoreError> {
    if !geo.latitude.is_finite() || !(-90.0..=90.0).contains(&geo.latitude) {
        return Err(CoreError::InvalidCoordinates(format!(
            "lintang harus -90..90, diterima {}",
            geo.latitude
        )));
    }
    if !geo.longitude.is_finite() || !(-180.0..=180.0).contains(&geo.longitude) {
        return Err(CoreError::InvalidCoordinates(format!(
            "bujur harus -180..180, diterima {}",
            geo.longitude
        )));
    }
    if !geo.elevation_m.is_finite() || !(-500.0..=9000.0).contains(&geo.elevation_m) {
        return Err(CoreError::InvalidCoordinates(format!(
            "ketinggian harus -500..9000 m, diterima {}",
            geo.elevation_m
        )));
    }
    if geo.timezone.trim().is_empty() {
        return Err(CoreError::UnsupportedTimeZone("kosong".to_string()));
    }
    if !(0.0..=30.0).contains(&params.sunrise_angle) {
        return Err(CoreError::InvalidParameter(
            "Sudut terbit harus 0–30°.".into(),
        ));
    }
    if params
        .dhuha_angle
        .is_some_and(|angle| !(0.5..=30.0).contains(&angle))
    {
        return Err(CoreError::InvalidParameter(
            "Sudut Dhuha harus 0,5–30°.".into(),
        ));
    }
    if !(-59..=59).contains(&params.dhuhr_extra_seconds) {
        return Err(CoreError::InvalidParameter(
            "Koreksi detik Dzuhur harus −59 sampai 59.".into(),
        ));
    }
    if !params.fajr_angle.is_finite() || !(0.5..=30.0).contains(&params.fajr_angle) {
        return Err(CoreError::InvalidParameter(
            "fajr_angle harus 0.5..30 derajat".to_string(),
        ));
    }
    if !params.isha_angle.is_finite() || !(0.5..=30.0).contains(&params.isha_angle) {
        return Err(CoreError::InvalidParameter(
            "isha_angle harus 0.5..30 derajat".to_string(),
        ));
    }
    if !params.maghrib_angle.is_finite() || !(0.0..=30.0).contains(&params.maghrib_angle) {
        return Err(CoreError::InvalidParameter(
            "maghrib_angle harus 0..30 derajat".to_string(),
        ));
    }
    if !params.asr_shadow_factor.is_finite() || !(0.5..=5.0).contains(&params.asr_shadow_factor) {
        return Err(CoreError::InvalidParameter(
            "asr_shadow_factor harus 0.5..5".to_string(),
        ));
    }
    if !(0..=60).contains(&params.imsak_minutes_before_fajr) {
        return Err(CoreError::InvalidParameter(
            "imsak_minutes_before_fajr harus 0..60".to_string(),
        ));
    }
    if !(0..=120).contains(&params.dhuha_minutes_after_sunrise) {
        return Err(CoreError::InvalidParameter(
            "dhuha_minutes_after_sunrise harus 0..120".to_string(),
        ));
    }
    for (name, value) in [
        ("imsak", params.ihtiyati.imsak),
        ("fajr", params.ihtiyati.fajr),
        ("sunrise", params.ihtiyati.sunrise),
        ("dhuha", params.ihtiyati.dhuha),
        ("dhuhr", params.ihtiyati.dhuhr),
        ("asr", params.ihtiyati.asr),
        ("maghrib", params.ihtiyati.maghrib),
        ("isha", params.ihtiyati.isha),
    ] {
        if !(-30..=30).contains(&value) {
            return Err(CoreError::InvalidParameter(format!(
                "ihtiyati {name} harus -30..30 menit"
            )));
        }
    }
    Ok(())
}

fn julian_day_at_00_utc(date: NaiveDate) -> f64 {
    let unix_epoch = NaiveDate::from_ymd_opt(1970, 1, 1).expect("valid epoch date");
    let days = date.signed_duration_since(unix_epoch).num_days() as f64;
    UNIX_EPOCH_JD + days
}

struct SolarPosition {
    declination_deg: f64,
    equation_of_time_min: f64,
}

/// Pendekatan NOAA Solar Calculator (Meeus, sederhana).
fn solar_position(jd: f64) -> SolarPosition {
    let t = (jd - J2000_JD) / 36525.0;

    let geom_mean_long = (280.46646 + t * (36000.76983 + t * 0.0003032)).rem_euclid(360.0);
    let geom_mean_anom = 357.52911 + t * (35999.05029 - 0.0001537 * t);
    let eccent = 0.016708634 - t * (0.000042037 + 0.0000001267 * t);

    let m_rad = geom_mean_anom.to_radians();
    let eq_center = m_rad.sin() * (1.914602 - t * (0.004817 + 0.000014 * t))
        + (2.0 * m_rad).sin() * (0.019993 - 0.000101 * t)
        + (3.0 * m_rad).sin() * 0.000289;

    let true_long = geom_mean_long + eq_center;
    let omega = 125.04 - 1934.136 * t;
    let app_long = true_long - 0.00569 - 0.00478 * omega.to_radians().sin();

    let mean_obliq =
        23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0;
    let obliq_corr = mean_obliq + 0.00256 * omega.to_radians().cos();

    let declination_deg = (obliq_corr.to_radians().sin() * app_long.to_radians().sin())
        .asin()
        .to_degrees();

    let y = (obliq_corr.to_radians() / 2.0).tan().powi(2);
    let l0 = geom_mean_long.to_radians();
    let eq_time_rad = y * (2.0 * l0).sin() - 2.0 * eccent * m_rad.sin()
        + 4.0 * eccent * y * m_rad.sin() * (2.0 * l0).cos()
        - 0.5 * y * y * (4.0 * l0).sin()
        - 1.25 * eccent * eccent * (2.0 * m_rad).sin();
    let equation_of_time_min = 4.0 * eq_time_rad.to_degrees();

    SolarPosition {
        declination_deg,
        equation_of_time_min,
    }
}

/// Sudut jam (derajat) ketika matahari berada pada altitude tertentu.
fn hour_angle_deg(
    latitude_deg: f64,
    declination_deg: f64,
    altitude_deg: f64,
) -> Result<f64, CoreError> {
    let lat = latitude_deg.to_radians();
    let dec = declination_deg.to_radians();
    let alt = altitude_deg.to_radians();

    let denom = lat.cos() * dec.cos();
    if denom.abs() < 1e-9 {
        return Err(CoreError::HighLatitude(
            "cos(lintang) atau cos(deklinasi) mendekati nol".to_string(),
        ));
    }
    let cos_h = (alt.sin() - lat.sin() * dec.sin()) / denom;
    if !cos_h.is_finite() || !(-1.0..=1.0).contains(&cos_h) {
        return Err(CoreError::HighLatitude(
            "matahari tidak mencapai ketinggian yang diminta pada tanggal ini".to_string(),
        ));
    }
    Ok(cos_h.clamp(-1.0, 1.0).acos().to_degrees())
}

fn asr_altitude_deg(latitude_deg: f64, declination_deg: f64, shadow_factor: f64) -> f64 {
    let lat = latitude_deg.to_radians();
    let dec = declination_deg.to_radians();
    let sun_noon_zenith_diff = (lat - dec).tan().abs();
    let cot_alt = shadow_factor + sun_noon_zenith_diff;
    (1.0 / cot_alt).atan().to_degrees()
}

fn elevation_dip_deg(elevation_m: f64, falak: bool) -> f64 {
    let coefficient = if falak { 1.76 / 60.0 } else { 0.0347 };
    coefficient * elevation_m.max(0.0).sqrt()
}

fn resolve_offset_seconds(tz: &Tz, naive: NaiveDateTime) -> Option<i32> {
    match tz.from_local_datetime(&naive) {
        LocalResult::Single(dt) => Some(dt.offset().fix().local_minus_utc()),
        LocalResult::Ambiguous(a, _) => Some(a.offset().fix().local_minus_utc()),
        LocalResult::None => None,
    }
}

fn resolve_epoch_seconds(tz: &Tz, naive: NaiveDateTime, fallback_offset_seconds: i32) -> i64 {
    match tz.from_local_datetime(&naive) {
        LocalResult::Single(dt) => dt.timestamp(),
        LocalResult::Ambiguous(a, _) => a.timestamp(),
        LocalResult::None => naive.and_utc().timestamp() - fallback_offset_seconds as i64,
    }
}

fn format_hhmmss(dt: NaiveDateTime) -> String {
    format!("{:02}:{:02}:{:02}", dt.hour(), dt.minute(), dt.second())
}

fn shift_time_of_day(seconds_of_day: i64, offset_seconds: i64) -> i64 {
    (seconds_of_day + offset_seconds).rem_euclid(SECONDS_PER_DAY)
}

fn format_clock_hhmm(seconds_of_day: i64) -> String {
    let normalized = (seconds_of_day + 30).rem_euclid(SECONDS_PER_DAY);
    let hours = normalized / 3600;
    let minutes = (normalized % 3600) / 60;
    format!("{hours:02}:{minutes:02}")
}

fn format_clock_hhmmss(seconds_of_day: i64) -> String {
    let normalized = seconds_of_day.rem_euclid(SECONDS_PER_DAY);
    let hours = normalized / 3600;
    let minutes = (normalized % 3600) / 60;
    let seconds = normalized % 60;
    format!("{hours:02}:{minutes:02}:{seconds:02}")
}

fn reversed_pair(times: &[PrayerTime]) -> Option<&[PrayerTime]> {
    times
        .windows(2)
        .find(|pair| pair[0].epoch_seconds > pair[1].epoch_seconds)
}

pub fn ensure_schedule_order(schedule: &PrayerSchedule) -> bool {
    reversed_pair(&schedule.times).is_none()
}

#[cfg(test)]
mod tests;
