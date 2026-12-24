//! Jalur jadwal harian Digital Falak 2.4.7 untuk sudut yang dicapai Matahari.
//! Urutan operasi f32, termasuk konversi bolak-balik ke derajat, memengaruhi detik.
mod table;

use super::{DailyTimes, SECONDS_PER_DAY};
use chrono::{Datelike, NaiveDate};
use diqot_domain::{CoreError, GeoPoint, PrayerParams, TimeStandard};
use std::f64::consts::PI;

fn radians(x: f32) -> f64 {
    f64::from(x / 180.0) * PI
}

fn degrees(x: f64) -> f32 {
    (x / PI * 180.0) as f32
}

fn sin(x: f32) -> f32 {
    radians(x).sin() as f32
}

fn cos(x: f32) -> f32 {
    radians(x).cos() as f32
}

fn asin(x: f32) -> f32 {
    degrees(f64::from(x).asin())
}

fn hour_angle(cosine: f32) -> Result<f32, CoreError> {
    if !(-1.0..=1.0).contains(&cosine) {
        return Err(CoreError::HighLatitude(
            "Matahari tidak mencapai sudut profil Falak pada tanggal ini.".into(),
        ));
    }
    Ok(degrees(f64::from(cosine).acos()) / 15.0)
}

// Calendar mengisi jam, menit dan detik satu per satu. Mengalikan langsung
// dengan 3600 dapat menghasilkan detik yang berbeda di batas menit.
fn clock_seconds(hours: f32) -> i64 {
    let h = hours.trunc();
    let minutes = (hours - h) * 60.0;
    let m = minutes.trunc();
    h as i64 * 3600 + m as i64 * 60 + ((minutes - m) * 60.0) as i64
}

fn declination(date: NaiveDate) -> f32 {
    const ADJUSTMENT: [u32; 12] = [9, 10, 8, 10, 9, 6, 7, 7, 7, 6, 7, 7];
    let phase = (date.month() * 30 + date.day() + ADJUSTMENT[date.month0() as usize] + 240) % 360;
    asin(sin(23.45) * sin(phase as f32))
}

fn wis_shift(date: NaiveDate, longitude: f32, offset_seconds: i32) -> i64 {
    let entry = table::EQUATION_OF_TIME[date.month0() as usize][date.day0() as usize];
    let equation = (f32::from(entry % 60) / 60.0 + f32::from(entry / 60)) / 60.0;
    let offset_minutes = offset_seconds / 60;
    let zone = (offset_minutes % 60) as f32 / 60.0 + offset_minutes as f32 / 60.0;
    let diff = equation + (longitude - zone * 15.0) / 15.0;
    clock_seconds(if diff < 0.0 { diff - 12.0 } else { diff + 12.0 })
}

pub(super) fn calculate(
    geo: &GeoPoint,
    date: NaiveDate,
    offset_seconds: i32,
    params: &PrayerParams,
    standard: TimeStandard,
) -> Result<DailyTimes, CoreError> {
    let latitude = geo.latitude as f32;
    let dec = declination(date);
    let p = sin(asin(sin(latitude) * sin(dec)));
    let q = sin(asin(cos(latitude) * cos(dec)));
    let dip = if params.altitude_correction {
        super::elevation_dip_deg(f64::from(geo.elevation_m as f32), params.falak_dip) as f32
    } else {
        0.0
    };
    let shadow = radians((dec - latitude).abs()).tan() as f32 + params.asr_shadow_factor as f32;
    let asr = degrees(f64::from(shadow / (shadow * shadow)).atan());
    let margin = params.ihtiyati;
    let minutes = |value: i32| value as f32 / 60.0;

    // Dalam WIS versi tabel, kulminasi adalah 00:00. Jam pagi mendahului
    // kulminasi dan masih berada pada putaran 24 jam sebelumnya.
    let dawn = hour_angle((p + sin(params.fajr_angle as f32)) / q)? + 12.0;
    let fajr = dawn + minutes(margin.fajr);
    let anchor = if params.imsak_from_base { dawn } else { fajr };
    let sunrise = hour_angle((p + sin(params.sunrise_angle as f32 + dip)) / q)? + 12.0;
    let dhuha = match params.dhuha_angle {
        Some(angle) => hour_angle(-(sin(angle as f32) - p) / q)? + 12.0,
        None => sunrise + minutes(params.dhuha_minutes_after_sunrise),
    };
    let sunset = hour_angle(-((p + sin(params.maghrib_angle as f32 + dip)) / q))?;
    let maghrib = sunset + minutes(margin.maghrib);
    let wis = [
        anchor - minutes(params.imsak_minutes_before_fajr) + minutes(margin.imsak),
        fajr,
        sunrise + minutes(margin.sunrise),
        dhuha + minutes(margin.dhuha),
        (margin.dhuhr * 60 + params.dhuhr_extra_seconds) as f32 / 3600.0,
        hour_angle((sin(asr) - p) / q)? + minutes(margin.asr),
        maghrib,
        hour_angle(-((p + sin(params.isha_angle as f32)) / q))? + minutes(margin.isha),
    ]
    .map(clock_seconds);

    let shift = wis_shift(date, geo.longitude as f32, offset_seconds);
    let noon = (-shift).rem_euclid(SECONDS_PER_DAY);
    let mut local_seconds = wis.map(|time| time + noon);
    for morning in &mut local_seconds[..4] {
        *morning -= SECONDS_PER_DAY;
    }
    let display_offset = match standard {
        TimeStandard::LocalCivil => 0,
        TimeStandard::Istiwak => shift,
        TimeStandard::Ghurubiyah => shift - wis[6] + i64::from(margin.maghrib) * 60,
    };
    Ok(DailyTimes {
        local_seconds,
        display_offset,
    })
}
