//! Mesin perhitungan waktu sholat far-fajr.
//!
//! Implementasi POC Fase 0 memakai pendekatan astronomi NOAA/Meeus yang
//! disederhanakan. Parameter default belum diklaim sebagai metode resmi;
//! validasi ahli falak dan golden test multi-kota tetap diperlukan sebelum rilis.

use chrono::{
    DateTime, Datelike, Duration, LocalResult, NaiveDate, NaiveDateTime, Offset, TimeZone, Timelike,
};
use chrono_tz::Tz;
use far_fajr_domain::{
    CoreError, GeoPoint, PrayerKey, PrayerParams, PrayerSchedule, PrayerTime, TimeStandard,
};
use std::str::FromStr;

const J2000_JD: f64 = 2451545.0;
const UNIX_EPOCH_JD: f64 = 2440587.5;
const SUNRISE_ALTITUDE_DEG: f64 = 0.833;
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
    let offset_hours = offset_seconds as f64 / 3600.0;

    // Evaluasi posisi matahari pada tengah hari lokal (dikonversi ke UTC).
    let jd0 = julian_day_at_00_utc(date);
    let jd_eval = jd0 + (12.0 - offset_hours) / 24.0;
    let solar = solar_position(jd_eval);

    let solar_noon = 12.0 - solar.equation_of_time_min / 60.0 - geo.longitude / 15.0 + offset_hours;

    let altitude_dip_deg = if params.altitude_correction {
        elevation_dip_deg(geo.elevation_m)
    } else {
        0.0
    };

    let fajr_alt = -params.fajr_angle;
    let sunrise_alt = -(SUNRISE_ALTITUDE_DEG + altitude_dip_deg);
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

    let hours_by_key = [
        (
            PrayerKey::Imsak,
            fajr_base - params.imsak_minutes_before_fajr as f64 / 60.0
                + params.ihtiyati.imsak as f64 / 60.0,
        ),
        (
            PrayerKey::Fajr,
            fajr_base + params.ihtiyati.fajr as f64 / 60.0,
        ),
        (
            PrayerKey::Sunrise,
            sunrise_base + params.ihtiyati.sunrise as f64 / 60.0,
        ),
        (
            PrayerKey::Dhuha,
            sunrise_base
                + params.dhuha_minutes_after_sunrise as f64 / 60.0
                + params.ihtiyati.dhuha as f64 / 60.0,
        ),
        (
            PrayerKey::Dhuhr,
            dhuhr_base + params.ihtiyati.dhuhr as f64 / 60.0,
        ),
        (PrayerKey::Asr, asr_base + params.ihtiyati.asr as f64 / 60.0),
        (
            PrayerKey::Maghrib,
            maghrib_base + params.ihtiyati.maghrib as f64 / 60.0,
        ),
        (
            PrayerKey::Isha,
            isha_base + params.ihtiyati.isha as f64 / 60.0,
        ),
    ];

    let midnight = date
        .and_hms_opt(0, 0, 0)
        .ok_or_else(|| CoreError::InvalidDate(date_local.to_string()))?;

    let mut times = Vec::with_capacity(hours_by_key.len());
    for (key, hours) in hours_by_key {
        let total_seconds = (hours * 3600.0).round() as i64;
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
            local_hhmm: format_hhmm(local_naive),
            local_hhmmss: format_hhmmss(local_naive),
            display_hhmm: format_clock_hhmm(display_seconds),
            display_hhmmss: format_clock_hhmmss(display_seconds),
        });
    }

    let method_summary = format!(
        "{} · Fajr -{:.1}° · Isya -{:.1}° · Maghrib {:.1}° · Ashar {:.1}× · ihtiyati Fajr/Dzuhur/Ashar/Maghrib/Isya {}/{}/{}/{}/{} mnt",
        params.method_id,
        params.fajr_angle,
        params.isha_angle,
        params.maghrib_angle,
        params.asr_shadow_factor,
        params.ihtiyati.fajr,
        params.ihtiyati.dhuhr,
        params.ihtiyati.asr,
        params.ihtiyati.maghrib,
        params.ihtiyati.isha
    );

    Ok(PrayerSchedule {
        date_local: date.format("%Y-%m-%d").to_string(),
        times,
        method_summary,
        time_standard: standard,
        display_offset_seconds,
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

fn elevation_dip_deg(elevation_m: f64) -> f64 {
    0.0347 * elevation_m.max(0.0).sqrt()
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

fn format_hhmm(dt: NaiveDateTime) -> String {
    format!("{:02}:{:02}", dt.hour(), dt.minute())
}

fn format_hhmmss(dt: NaiveDateTime) -> String {
    format!("{:02}:{:02}:{:02}", dt.hour(), dt.minute(), dt.second())
}

fn shift_time_of_day(seconds_of_day: i64, offset_seconds: i64) -> i64 {
    (seconds_of_day + offset_seconds).rem_euclid(SECONDS_PER_DAY)
}

fn format_clock_hhmm(seconds_of_day: i64) -> String {
    let normalized = seconds_of_day.rem_euclid(SECONDS_PER_DAY);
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

/// Helper untuk memastikan hasil memiliki urutan waktu yang wajar.
pub fn ensure_schedule_order(schedule: &PrayerSchedule) -> bool {
    schedule
        .times
        .windows(2)
        .all(|w| w[0].epoch_seconds <= w[1].epoch_seconds)
}

// Menghindari unused import warning pada build tertentu.
#[allow(dead_code)]
fn _chrono_types_used(_: Option<DateTime<Tz>>, _: Option<NaiveDate>) {
    let _ = NaiveDate::from_ymd_opt(2000, 1, 1).map(|d| d.day());
}

#[cfg(test)]
mod tests {
    use super::*;
    use far_fajr_domain::{PrayerIhtiyati, PrayerParams};

    fn jakarta() -> GeoPoint {
        GeoPoint {
            latitude: -6.2088,
            longitude: 106.8456,
            elevation_m: 8.0,
            timezone: "Asia/Jakarta".to_string(),
        }
    }

    #[test]
    fn julian_day_known_epochs() {
        let j2000 = NaiveDate::from_ymd_opt(2000, 1, 1).unwrap();
        assert!((julian_day_at_00_utc(j2000) - 2451544.5).abs() < 1e-9);
        let unix = NaiveDate::from_ymd_opt(1970, 1, 1).unwrap();
        assert!((julian_day_at_00_utc(unix) - UNIX_EPOCH_JD).abs() < 1e-9);
    }

    #[test]
    fn jakarta_schedule_is_ordered_and_plausible() {
        let geo = jakarta();
        let params = PrayerParams::poc_default();
        let schedule = compute_prayer_schedule(&geo, "2026-12-18", &params).unwrap();

        assert_eq!(schedule.times.len(), 8);
        assert!(ensure_schedule_order(&schedule));
        let keys: Vec<PrayerKey> = schedule.times.iter().map(|t| t.key).collect();
        assert_eq!(keys, PrayerKey::ALL.to_vec());

        let by_key = |key: PrayerKey| schedule.times.iter().find(|t| t.key == key).unwrap();
        let fajr = by_key(PrayerKey::Fajr);
        let sunrise = by_key(PrayerKey::Sunrise);
        let dhuhr = by_key(PrayerKey::Dhuhr);
        let asr = by_key(PrayerKey::Asr);
        let maghrib = by_key(PrayerKey::Maghrib);
        let isha = by_key(PrayerKey::Isha);

        // Rentang wajar Jakarta (WIB) untuk 18 Des 2026.
        assert!(
            fajr.local_hhmm.starts_with("04:"),
            "fajr={}",
            fajr.local_hhmm
        );
        assert!(
            sunrise.local_hhmm.starts_with("05:"),
            "sunrise={}",
            sunrise.local_hhmm
        );
        assert!(
            dhuhr.local_hhmm.starts_with("11:"),
            "dhuhr={}",
            dhuhr.local_hhmm
        );
        assert!(asr.local_hhmm.starts_with("15:"), "asr={}", asr.local_hhmm);
        assert!(
            maghrib.local_hhmm.starts_with("18:"),
            "maghrib={}",
            maghrib.local_hhmm
        );
        assert!(
            isha.local_hhmm.starts_with("19:"),
            "isha={}",
            isha.local_hhmm
        );
        assert!(fajr.epoch_seconds < sunrise.epoch_seconds);
        assert!(dhuhr.epoch_seconds < asr.epoch_seconds);
        assert!(asr.epoch_seconds < maghrib.epoch_seconds);
        assert!(maghrib.epoch_seconds < isha.epoch_seconds);
    }

    #[test]
    fn asr_hanafi_is_later_than_shafi() {
        let geo = jakarta();
        let mut shafi = PrayerParams::poc_default();
        shafi.asr_shadow_factor = 1.0;
        let mut hanafi = PrayerParams::poc_default();
        hanafi.asr_shadow_factor = 2.0;

        let a = compute_prayer_schedule(&geo, "2026-12-18", &shafi).unwrap();
        let b = compute_prayer_schedule(&geo, "2026-12-18", &hanafi).unwrap();
        let asr_a = a.times.iter().find(|t| t.key == PrayerKey::Asr).unwrap();
        let asr_b = b.times.iter().find(|t| t.key == PrayerKey::Asr).unwrap();
        assert!(asr_b.epoch_seconds > asr_a.epoch_seconds);
    }

    #[test]
    fn ihtiyati_shifts_times_as_expected() {
        let geo = jakarta();
        let mut zero = PrayerParams::poc_default();
        zero.ihtiyati = PrayerIhtiyati {
            imsak: 0,
            fajr: 0,
            sunrise: 0,
            dhuha: 0,
            dhuhr: 0,
            asr: 0,
            maghrib: 0,
            isha: 0,
        };
        let shifted_params = PrayerParams::poc_default();
        let base = compute_prayer_schedule(&geo, "2026-12-18", &zero).unwrap();
        let shifted = compute_prayer_schedule(&geo, "2026-12-18", &shifted_params).unwrap();
        for key in [
            PrayerKey::Fajr,
            PrayerKey::Dhuhr,
            PrayerKey::Asr,
            PrayerKey::Maghrib,
            PrayerKey::Isha,
        ] {
            let a = base.times.iter().find(|t| t.key == key).unwrap();
            let b = shifted.times.iter().find(|t| t.key == key).unwrap();
            assert_eq!(b.epoch_seconds - a.epoch_seconds, 120, "key={key:?}");
        }
    }

    #[test]
    fn altitude_correction_moves_sunrise_earlier_and_maghrib_later() {
        let mut low = jakarta();
        low.elevation_m = 0.0;
        let mut high = jakarta();
        high.elevation_m = 1500.0;

        let a = compute_prayer_schedule(&low, "2026-12-18", &PrayerParams::poc_default()).unwrap();
        let b = compute_prayer_schedule(&high, "2026-12-18", &PrayerParams::poc_default()).unwrap();
        let sunrise_a = a
            .times
            .iter()
            .find(|t| t.key == PrayerKey::Sunrise)
            .unwrap();
        let sunrise_b = b
            .times
            .iter()
            .find(|t| t.key == PrayerKey::Sunrise)
            .unwrap();
        let maghrib_a = a
            .times
            .iter()
            .find(|t| t.key == PrayerKey::Maghrib)
            .unwrap();
        let maghrib_b = b
            .times
            .iter()
            .find(|t| t.key == PrayerKey::Maghrib)
            .unwrap();
        assert!(sunrise_b.epoch_seconds < sunrise_a.epoch_seconds);
        assert!(maghrib_b.epoch_seconds > maghrib_a.epoch_seconds);
    }

    #[test]
    fn rejects_invalid_inputs() {
        let mut geo = jakarta();
        geo.latitude = 200.0;
        assert!(matches!(
            compute_prayer_schedule(&geo, "2026-12-18", &PrayerParams::poc_default()),
            Err(CoreError::InvalidCoordinates(_))
        ));

        let geo = jakarta();
        assert!(matches!(
            compute_prayer_schedule(&geo, "18-12-2026", &PrayerParams::poc_default()),
            Err(CoreError::InvalidDate(_))
        ));

        let mut bad_tz = jakarta();
        bad_tz.timezone = "Mars/Olympus".to_string();
        assert!(matches!(
            compute_prayer_schedule(&bad_tz, "2026-12-18", &PrayerParams::poc_default()),
            Err(CoreError::UnsupportedTimeZone(_))
        ));
    }

    #[test]
    fn high_latitude_summer_can_fail_gracefully() {
        let geo = GeoPoint {
            latitude: 70.0,
            longitude: 25.0,
            elevation_m: 0.0,
            timezone: "Europe/Oslo".to_string(),
        };
        let result = compute_prayer_schedule(&geo, "2026-06-21", &PrayerParams::poc_default());
        // Pada lintang ini matahari tidak mencapai sudut Fajr/Isya; engine harus memberi error, bukan panic.
        assert!(matches!(result, Err(CoreError::HighLatitude(_))));
    }

    fn zero_ihtiyati_params() -> PrayerParams {
        let mut params = PrayerParams::poc_default();
        params.ihtiyati = PrayerIhtiyati {
            imsak: 0,
            fajr: 0,
            sunrise: 0,
            dhuha: 0,
            dhuhr: 0,
            asr: 0,
            maghrib: 0,
            isha: 0,
        };
        params.altitude_correction = false;
        params
    }

    #[test]
    fn istiwak_places_zawal_at_twelve() {
        let geo = jakarta();
        let params = zero_ihtiyati_params();
        let schedule = compute_prayer_schedule_with_standard(
            &geo,
            "2026-12-18",
            &params,
            TimeStandard::Istiwak,
        )
        .unwrap();
        let dhuhr = schedule
            .times
            .iter()
            .find(|t| t.key == PrayerKey::Dhuhr)
            .unwrap();
        assert_eq!(dhuhr.display_hhmm, "12:00");
        assert!(schedule.display_offset_seconds > 0);
    }

    #[test]
    fn ghurubiyah_places_base_maghrib_at_twelve() {
        let geo = jakarta();
        let params = zero_ihtiyati_params();
        let schedule = compute_prayer_schedule_with_standard(
            &geo,
            "2026-12-18",
            &params,
            TimeStandard::Ghurubiyah,
        )
        .unwrap();
        let maghrib = schedule
            .times
            .iter()
            .find(|t| t.key == PrayerKey::Maghrib)
            .unwrap();
        assert_eq!(maghrib.display_hhmm, "12:00");
        assert!(maghrib.display_hhmmss.starts_with("12:00"));
    }

    #[test]
    fn display_standard_does_not_change_epoch_instants() {
        let geo = jakarta();
        let params = PrayerParams::poc_default();
        let local = compute_prayer_schedule_with_standard(
            &geo,
            "2026-12-18",
            &params,
            TimeStandard::LocalCivil,
        )
        .unwrap();
        let wis = compute_prayer_schedule_with_standard(
            &geo,
            "2026-12-18",
            &params,
            TimeStandard::Istiwak,
        )
        .unwrap();
        let grb = compute_prayer_schedule_with_standard(
            &geo,
            "2026-12-18",
            &params,
            TimeStandard::Ghurubiyah,
        )
        .unwrap();
        for i in 0..local.times.len() {
            assert_eq!(local.times[i].epoch_seconds, wis.times[i].epoch_seconds);
            assert_eq!(local.times[i].epoch_seconds, grb.times[i].epoch_seconds);
            assert_eq!(local.times[i].local_hhmm, wis.times[i].local_hhmm);
        }
    }

    fn parse_hhmmss(value: &str) -> i64 {
        let parts: Vec<i64> = value
            .split(':')
            .map(|p| p.parse::<i64>().unwrap())
            .collect();
        parts[0] * 3600 + parts[1] * 60 + parts[2]
    }

    fn parse_hhmm_as_seconds(value: &str) -> i64 {
        let parts: Vec<i64> = value
            .split(':')
            .map(|p| p.parse::<i64>().unwrap())
            .collect();
        parts[0] * 3600 + parts[1] * 60
    }

    /// Referensi solar (bukan golden fikih): sunrise, solar noon, sunset Jakarta
    /// dari timeanddate.com (diakses 19 Des 2026), dibulatkan ke menit.
    /// Toleransi 90 detik untuk pembulatan/refraksi. Validasi metode fikih tetap perlu ahli.
    #[test]
    fn golden_solar_reference_jakarta_december_2026() {
        let geo = GeoPoint {
            latitude: -6.2088,
            longitude: 106.8456,
            elevation_m: 0.0,
            timezone: "Asia/Jakarta".to_string(),
        };
        let params = zero_ihtiyati_params();
        let references = [
            ("2026-12-01", "05:28", "11:41", "17:55"),
            ("2026-12-18", "05:34", "11:49", "18:03"),
            ("2026-12-21", "05:36", "11:50", "18:05"),
            ("2026-12-31", "05:41", "11:55", "18:09"),
        ];
        for (date, ref_sunrise, ref_noon, ref_sunset) in references {
            let schedule = compute_prayer_schedule(&geo, date, &params).unwrap();
            let get = |key: PrayerKey| schedule.times.iter().find(|t| t.key == key).unwrap();
            for (key, reference) in [
                (PrayerKey::Sunrise, ref_sunrise),
                (PrayerKey::Dhuhr, ref_noon),
                (PrayerKey::Maghrib, ref_sunset),
            ] {
                let actual = parse_hhmmss(&get(key).local_hhmmss);
                let expected = parse_hhmm_as_seconds(reference);
                let diff = (actual - expected).abs();
                assert!(
                    diff <= 90,
                    "date={date} key={key:?} actual={} reference={reference} diff={diff}s",
                    get(key).local_hhmmss
                );
            }
        }
    }
}
