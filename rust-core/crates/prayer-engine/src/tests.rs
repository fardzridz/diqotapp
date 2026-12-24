use super::*;
use diqot_domain::{PrayerIhtiyati, PrayerParams};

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
    let schedule =
        compute_prayer_schedule_with_standard(&geo, "2026-12-18", &params, TimeStandard::Istiwak)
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
    let wis =
        compute_prayer_schedule_with_standard(&geo, "2026-12-18", &params, TimeStandard::Istiwak)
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

#[test]
fn imsak_tracks_scheduled_fajr_and_legacy_anchor_is_explicit() {
    let mut params = PrayerParams::poc_default();
    params.ihtiyati.fajr = 5;
    let gap = |p: &PrayerParams| {
        let s = compute_prayer_schedule(&jakarta(), "2026-12-18", p).unwrap();
        s.times[1].epoch_seconds - s.times[0].epoch_seconds
    };
    assert_eq!(gap(&params), 600);
    params.ihtiyati.imsak = 1;
    assert_eq!(gap(&params), 540);
    params.imsak_from_base = true;
    assert_eq!(gap(&params), 840);
}

#[test]
fn reversed_pairs_are_rejected_with_names() {
    let mut p = PrayerParams::poc_default();
    p.ihtiyati.imsak = 15;
    let failure = |p: &PrayerParams| {
        let Err(CoreError::InvalidParameter(reason)) =
            compute_prayer_schedule(&jakarta(), "2026-12-18", p)
        else {
            panic!("expected invalid schedule")
        };
        reason
    };
    let msg = failure(&p);
    assert!(msg.contains("Imsak") && msg.contains("Subuh"));
    p.ihtiyati.imsak = 0;
    p.maghrib_angle = 20.0;
    let msg = failure(&p);
    assert!(msg.contains("Maghrib") && msg.contains("Isya"));
}

#[test]
fn dhuha_by_angle_is_independent_of_horizon_dip() {
    let mut p = PrayerParams::poc_default();
    let mut high = jakarta();
    high.elevation_m = 768.0;
    let day =
        |geo: &GeoPoint, p: &PrayerParams| compute_prayer_schedule(geo, "2026-12-18", p).unwrap();
    assert_eq!(day(&jakarta(), &p).times[3], day(&high, &p).times[3]);
    p.dhuha_angle = None;
    let s = day(&high, &p);
    assert_eq!(s.times[3].epoch_seconds - s.times[2].epoch_seconds, 900);
}

#[test]
fn rounded_minutes_leave_alarm_instant_intact() {
    let s =
        compute_prayer_schedule(&jakarta(), "2026-12-18", &PrayerParams::poc_default()).unwrap();
    let slot = &s.times[6];
    assert_eq!(slot.local_hhmmss, "18:05:57");
    assert_eq!(slot.local_hhmm, "18:06");
    assert_eq!(slot.epoch_seconds.rem_euclid(60), 57);
    assert_eq!(format_clock_hhmm(86_369), "23:59");
    assert_eq!(format_clock_hhmm(86_370), "00:00");
}

#[test]
fn invalid_advanced_settings_are_rejected() {
    let mut p = PrayerParams::poc_default();
    let check = |p: &PrayerParams| {
        assert!(matches!(
            compute_prayer_schedule(&jakarta(), "2026-12-18", p),
            Err(CoreError::InvalidParameter(_))
        ))
    };
    p.dhuha_angle = Some(f64::NAN);
    check(&p);
    p.dhuha_angle = None;
    p.sunrise_angle = -0.5;
    check(&p);
    p.sunrise_angle = 0.833;
    p.dhuhr_extra_seconds = 60;
    check(&p);
}

#[test]
fn all_profiles_stay_ordered_across_indonesia_in_2026() {
    let profiles = presets();
    assert_eq!(profiles.len(), 6);
    for (latitude, longitude, elevation_m, timezone) in [
        (-6.2088, 106.8456, 8.0, "Asia/Jakarta"),
        (-6.9175, 107.6191, 768.0, "Asia/Jakarta"),
        (-7.65, 112.93, 0.0, "Asia/Jakarta"),
        (-5.1477, 119.4327, 10.0, "Asia/Makassar"),
        (-2.5337, 140.7181, 20.0, "Asia/Jayapura"),
    ] {
        let geo = GeoPoint {
            latitude,
            longitude,
            elevation_m,
            timezone: timezone.into(),
        };
        for day in 1..=365 {
            let date = NaiveDate::from_yo_opt(2026, day).unwrap().to_string();
            for params in &profiles {
                let s = compute_prayer_schedule(&geo, &date, params).unwrap();
                assert!(ensure_schedule_order(&s));
                let gap = s.times[1].epoch_seconds - s.times[0].epoch_seconds;
                if params.falak_table {
                    assert!((599..=601).contains(&gap));
                } else {
                    assert_eq!(gap, 600);
                }
            }
        }
    }
}
