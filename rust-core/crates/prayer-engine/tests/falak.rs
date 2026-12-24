use diqot_domain::{GeoPoint, TimeStandard};
use diqot_prayer_engine::{compute_prayer_schedule_with_standard, presets};

// Hasil ce0.b dari APK 2.4.7 di emulator Android API 36, sebelum format HH:mm.
// Kasus Pasuruan 12 Mei penting karena dua pemotongan detik menyisakan 599 detik.
#[test]
fn matches_android_falak_clocks_to_the_second() {
    let mut params = presets()
        .into_iter()
        .find(|p| p.method_id == "falak-19.8-17.8")
        .unwrap();
    assert!(params.falak_table);
    let mut months = [false; 12];
    for row in include_str!("falak_247.csv").lines().skip(1) {
        let fields: Vec<_> = row.split(',').collect();
        assert_eq!(fields.len(), 31);
        let geo = GeoPoint {
            latitude: fields[1].parse().unwrap(),
            longitude: fields[2].parse().unwrap(),
            elevation_m: fields[3].parse().unwrap(),
            timezone: fields[4].to_string(),
        };
        let date = fields[5];
        months[date[5..7].parse::<usize>().unwrap() - 1] = true;
        params.altitude_correction = fields[6] == "1";
        let mut epochs = [0; 8];
        for (index, standard) in [
            TimeStandard::LocalCivil,
            TimeStandard::Istiwak,
            TimeStandard::Ghurubiyah,
        ]
        .into_iter()
        .enumerate()
        {
            let day = compute_prayer_schedule_with_standard(&geo, date, &params, standard).unwrap();
            assert_eq!(day.times.len(), 8);
            for (i, slot) in day.times.iter().enumerate() {
                assert_eq!(
                    slot.display_hhmmss,
                    fields[7 + index * 8 + i],
                    "{} {date} {standard:?} {:?}",
                    fields[0],
                    slot.key
                );
                assert_eq!(slot.local_hhmmss, fields[7 + i]);
                if index == 0 {
                    epochs[i] = slot.epoch_seconds;
                } else {
                    assert_eq!(slot.epoch_seconds, epochs[i]);
                }
            }
        }
    }
    assert!(months.into_iter().all(|covered| covered));
}
