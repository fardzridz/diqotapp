use diqot_domain::{PrayerIhtiyati, PrayerParams};

pub fn presets() -> Vec<PrayerParams> {
    let indonesia = PrayerParams::poc_default();
    let falak = PrayerParams {
        method_id: "falak-19.8-17.8".into(),
        fajr_angle: 19.8,
        isha_angle: 17.8,
        sunrise_angle: 0.808,
        maghrib_angle: 0.808,
        dhuhr_extra_seconds: 30,
        falak_dip: true,
        falak_table: true,
        altitude_correction: false,
        ihtiyati: PrayerIhtiyati {
            imsak: 0,
            fajr: 3,
            sunrise: -2,
            dhuha: 3,
            dhuhr: 3,
            asr: 3,
            maghrib: 3,
            isha: 3,
        },
        ..indonesia.clone()
    };
    let mut result = vec![indonesia, falak];
    for (id, fajr_angle, isha_angle) in [
        ("mwl-18-17", 18.0, 17.0),
        ("isna-15-15", 15.0, 15.0),
        ("egypt-19.5-17.5", 19.5, 17.5),
        ("karachi-18-18", 18.0, 18.0),
    ] {
        result.push(PrayerParams {
            method_id: id.into(),
            fajr_angle,
            isha_angle,
            dhuha_angle: None,
            ihtiyati: PrayerIhtiyati {
                imsak: 0,
                fajr: 0,
                sunrise: 0,
                dhuha: 0,
                dhuhr: 0,
                asr: 0,
                maghrib: 0,
                isha: 0,
            },
            ..PrayerParams::poc_default()
        });
    }
    result
}
