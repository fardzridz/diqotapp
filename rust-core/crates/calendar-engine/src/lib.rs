//! Mesin kalender Hijriah (Umm al-Qura), Masehi, dan pasaran Jawa.
//!
//! - Konversi Hijriah ↔ Masehi memakai tabel bulan Umm al-Qura tahun 1300–1600 H
//!   (`umalqura_data.rs`), rentang 12 November 1882 – 25 November 2174 M.
//! - Pasaran Jawa memakai siklus 5 hari (Legi, Pahing, Pon, Wage, Kliwon) yang
//!   berjangkar pada 17 Agustus 1945 = Jumat Legi (JDN 2.431.685).
//! - Hari besar Islam dihitung dari tanggal Hijriah; penetapan resmi awal Ramadhan,
//!   Idul Fitri, dan Idul Adha di Indonesia tetap mengikuti keputusan pemerintah.

use far_fajr_domain::CoreError;

mod umalqura_data;

use umalqura_data::UMM_AL_QURA_YEAR_BITS;

pub const HIJRI_MIN_YEAR: i32 = 1300;
pub const HIJRI_MAX_YEAR: i32 = 1600;
/// JDN 1 Muharram 1300 H = 12 November 1882 M.
pub const JDN_MIN: i64 = 2_408_762;
/// JDN 30 Dzulhijjah 1600 H = 25 November 2174 M.
pub const JDN_MAX: i64 = 2_515_426;
/// JDN tanggal 1 Januari 1970 (epoch Unix).
const JDN_UNIX_EPOCH: i64 = 2_440_588;

#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord)]
pub struct GregorianDate {
    pub year: i32,
    pub month: u8,
    pub day: u8,
}

impl GregorianDate {
    pub fn new(year: i32, month: u8, day: u8) -> Self {
        Self { year, month, day }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord)]
pub struct HijriDate {
    pub year: i32,
    pub month: u8,
    pub day: u8,
}

impl HijriDate {
    pub fn new(year: i32, month: u8, day: u8) -> Self {
        Self { year, month, day }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Pasaran {
    Legi,
    Pahing,
    Pon,
    Wage,
    Kliwon,
}

impl Pasaran {
    pub fn label_id(self) -> &'static str {
        match self {
            Pasaran::Legi => "Legi",
            Pasaran::Pahing => "Pahing",
            Pasaran::Pon => "Pon",
            Pasaran::Wage => "Wage",
            Pasaran::Kliwon => "Kliwon",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Weekday {
    Sunday,
    Monday,
    Tuesday,
    Wednesday,
    Thursday,
    Friday,
    Saturday,
}

impl Weekday {
    pub fn label_id(self) -> &'static str {
        match self {
            Weekday::Sunday => "Ahad",
            Weekday::Monday => "Senin",
            Weekday::Tuesday => "Selasa",
            Weekday::Wednesday => "Rabu",
            Weekday::Thursday => "Kamis",
            Weekday::Friday => "Jumat",
            Weekday::Saturday => "Sabtu",
        }
    }

    /// Selisih hari dari `week_start` (0–6); dipakai untuk padding awal grid bulanan.
    pub fn index_from(self, week_start: Weekday) -> i64 {
        (self as i64 - week_start as i64).rem_euclid(7)
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum MonthMode {
    Hijri,
    Gregorian,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum CalendarEventKind {
    Holiday,
    Observance,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct CalendarEvent {
    pub id: &'static str,
    pub title: &'static str,
    pub description: &'static str,
    pub source: &'static str,
    pub kind: CalendarEventKind,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DayInfo {
    pub gregorian: GregorianDate,
    pub hijri: HijriDate,
    pub weekday: Weekday,
    pub pasaran: Pasaran,
    pub events: Vec<CalendarEvent>,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct MonthGrid {
    pub mode: MonthMode,
    pub year: i32,
    pub month: u8,
    /// Jumlah sel kosong sebelum tanggal 1 menurut `week_start`.
    pub leading_blanks: u8,
    /// Hari-hari di dalam bulan tersebut (selalu lengkap dari tanggal 1 sampai akhir bulan).
    pub days: Vec<DayInfo>,
}

struct EventDef {
    id: &'static str,
    hijri_month: u8,
    hijri_day: u8,
    title: &'static str,
    description: &'static str,
    source: &'static str,
    kind: CalendarEventKind,
}

const EVENTS: &[EventDef] = &[
    EventDef {
        id: "tahun-baru-hijriah",
        hijri_month: 1,
        hijri_day: 1,
        title: "Tahun Baru Hijriah",
        description: "Awal tahun kalender Hijriah (1 Muharram). Dalam tradisi Jawa dikenal sebagai Satu Suro.",
        source: "Kalender Hijriah Umm al-Qura 1300–1600 H.",
        kind: CalendarEventKind::Holiday,
    },
    EventDef {
        id: "asyura",
        hijri_month: 1,
        hijri_day: 10,
        title: "Hari Asyura",
        description: "Puasa sunah Asyura pada 10 Muharram.",
        source: "Tradisi puasa Asyura (hadis sahih); tanggal mengikuti kalender Umm al-Qura.",
        kind: CalendarEventKind::Observance,
    },
    EventDef {
        id: "maulid-nabi",
        hijri_month: 3,
        hijri_day: 12,
        title: "Maulid Nabi Muhammad SAW",
        description: "Peringatan kelahiran Nabi Muhammad SAW pada 12 Rabiul Awal.",
        source: "Kalender Hijriah Umm al-Qura; tanggal libur nasional Indonesia ditetapkan pemerintah.",
        kind: CalendarEventKind::Holiday,
    },
    EventDef {
        id: "isra-mikraj",
        hijri_month: 7,
        hijri_day: 27,
        title: "Isra Mikraj",
        description: "Peringatan peristiwa Isra dan Mikraj Nabi Muhammad SAW pada 27 Rajab.",
        source: "Kalender Hijriah Umm al-Qura; tanggal libur nasional Indonesia ditetapkan pemerintah.",
        kind: CalendarEventKind::Holiday,
    },
    EventDef {
        id: "awal-ramadhan",
        hijri_month: 9,
        hijri_day: 1,
        title: "Awal Ramadhan",
        description: "Awal bulan puasa Ramadhan (1 Ramadhan).",
        source: "Kalender Hijriah Umm al-Qura; penetapan awal Ramadhan di Indonesia mengikuti keputusan pemerintah dan ormas.",
        kind: CalendarEventKind::Observance,
    },
    EventDef {
        id: "nuzulul-quran",
        hijri_month: 9,
        hijri_day: 17,
        title: "Nuzulul Qur'an",
        description: "Peringatan turunnya Al-Qur'an pada 17 Ramadhan.",
        source: "Kalender Hijriah Umm al-Qura; peringatan keagamaan.",
        kind: CalendarEventKind::Observance,
    },
    EventDef {
        id: "idul-fitri",
        hijri_month: 10,
        hijri_day: 1,
        title: "Idul Fitri",
        description: "Hari raya Idul Fitri (1 Syawal).",
        source: "Kalender Hijriah Umm al-Qura; tanggal libur nasional Indonesia ditetapkan pemerintah.",
        kind: CalendarEventKind::Holiday,
    },
    EventDef {
        id: "puasa-arafah",
        hijri_month: 12,
        hijri_day: 9,
        title: "Puasa Arafah",
        description: "Puasa sunah pada 9 Dzulhijjah bagi yang tidak berhaji.",
        source: "Tradisi puasa Arafah (hadis); tanggal mengikuti kalender Umm al-Qura.",
        kind: CalendarEventKind::Observance,
    },
    EventDef {
        id: "idul-adha",
        hijri_month: 12,
        hijri_day: 10,
        title: "Idul Adha",
        description: "Hari raya Idul Adha (10 Dzulhijjah).",
        source: "Kalender Hijriah Umm al-Qura; tanggal libur nasional Indonesia ditetapkan pemerintah.",
        kind: CalendarEventKind::Holiday,
    },
];

/// Daftar hari besar/peringatan Islam untuk satu tanggal Hijriah (bisa lebih dari satu).
pub fn events_for_hijri_date(date: HijriDate) -> Vec<CalendarEvent> {
    EVENTS
        .iter()
        .filter(|event| event.hijri_month == date.month && event.hijri_day == date.day)
        .map(|event| CalendarEvent {
            id: event.id,
            title: event.title,
            description: event.description,
            source: event.source,
            kind: event.kind,
        })
        .collect()
}

fn invalid(message: impl Into<String>) -> CoreError {
    CoreError::InvalidDate(message.into())
}

pub fn is_gregorian_leap_year(year: i32) -> bool {
    (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
}

pub fn days_in_gregorian_month(year: i32, month: u8) -> Result<u8, CoreError> {
    if !(1..=9999).contains(&year) {
        return Err(invalid(format!("tahun Masehi di luar rentang: {year}")));
    }
    match month {
        1 | 3 | 5 | 7 | 8 | 10 | 12 => Ok(31),
        4 | 6 | 9 | 11 => Ok(30),
        2 => Ok(if is_gregorian_leap_year(year) { 29 } else { 28 }),
        _ => Err(invalid(format!("bulan Masehi tidak valid: {month}"))),
    }
}

fn validate_gregorian(date: GregorianDate) -> Result<(), CoreError> {
    let max_day = days_in_gregorian_month(date.year, date.month)?;
    if date.day == 0 || date.day > max_day {
        return Err(invalid(format!(
            "tanggal Masehi tidak valid: {}-{:02}-{:02}",
            date.year, date.month, date.day
        )));
    }
    Ok(())
}

/// JDN (Julian Day Number) untuk tanggal Masehi proleptic Gregorian.
/// Algoritma days_from_civil (Howard Hinnant), epoch 1970-01-01 = JDN 2.440.588.
pub fn gregorian_to_jdn(date: GregorianDate) -> Result<i64, CoreError> {
    validate_gregorian(date)?;
    let m = date.month as i64;
    let d = date.day as i64;
    let y = date.year as i64 - if m <= 2 { 1 } else { 0 };
    let era = if y >= 0 { y } else { y - 399 } / 400;
    let yoe = y - era * 400;
    let mp = (m + 9) % 12;
    let doy = (153 * mp + 2) / 5 + d - 1;
    let doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
    let days_since_epoch = era * 146_097 + doe - 719_468;
    Ok(days_since_epoch + JDN_UNIX_EPOCH)
}

pub fn jdn_to_gregorian(jdn: i64) -> Result<GregorianDate, CoreError> {
    // civil_from_days (Howard Hinnant): z = hari sejak 1970-01-01 + 719468.
    let z = jdn - JDN_UNIX_EPOCH + 719_468;
    let era = if z >= 0 { z } else { z - 146_096 } / 146_097;
    let doe = z - era * 146_097;
    let yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365;
    let mut y = yoe + era * 400;
    let doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    let mp = (5 * doy + 2) / 153;
    let d = doy - (153 * mp + 2) / 5 + 1;
    let m = mp + if mp < 10 { 3 } else { -9 };
    y += if m <= 2 { 1 } else { 0 };
    if !(1..=9999).contains(&y) {
        return Err(invalid(format!(
            "JDN di luar rentang Masehi yang didukung: {jdn}"
        )));
    }
    Ok(GregorianDate::new(y as i32, m as u8, d as u8))
}

fn validate_hijri_year(year: i32) -> Result<usize, CoreError> {
    if !(HIJRI_MIN_YEAR..=HIJRI_MAX_YEAR).contains(&year) {
        return Err(invalid(format!(
            "tahun Hijriah di luar rentang Umm al-Qura {HIJRI_MIN_YEAR}–{HIJRI_MAX_YEAR} H: {year}"
        )));
    }
    Ok((year - HIJRI_MIN_YEAR) as usize)
}

fn validate_hijri_month(month: u8) -> Result<(), CoreError> {
    if !(1..=12).contains(&month) {
        return Err(invalid(format!("bulan Hijriah tidak valid: {month}")));
    }
    Ok(())
}

/// Panjang bulan Hijriah (29 atau 30 hari) menurut data Umm al-Qura.
pub fn hijri_month_length(year: i32, month: u8) -> Result<u8, CoreError> {
    validate_hijri_month(month)?;
    let index = validate_hijri_year(year)?;
    let bits = UMM_AL_QURA_YEAR_BITS[index];
    Ok(if (bits >> (month - 1)) & 1 == 1 {
        30
    } else {
        29
    })
}

pub fn hijri_year_length(year: i32) -> Result<u16, CoreError> {
    let index = validate_hijri_year(year)?;
    let bits = UMM_AL_QURA_YEAR_BITS[index];
    let thirty_day_months = bits.count_ones() as u16;
    Ok(29 * 12 + thirty_day_months)
}

pub fn hijri_to_jdn(date: HijriDate) -> Result<i64, CoreError> {
    let index = validate_hijri_year(date.year)?;
    validate_hijri_month(date.month)?;
    let month_len = hijri_month_length(date.year, date.month)?;
    if date.day == 0 || date.day > month_len {
        return Err(invalid(format!(
            "tanggal Hijriah tidak valid: {}-{:02}-{:02}",
            date.year, date.month, date.day
        )));
    }
    let mut days = 0i64;
    for &bits in UMM_AL_QURA_YEAR_BITS.iter().take(index) {
        days += 29 * 12 + bits.count_ones() as i64;
    }
    for month in 1..date.month {
        days += hijri_month_length(date.year, month)? as i64;
    }
    days += date.day as i64 - 1;
    Ok(JDN_MIN + days)
}

pub fn jdn_to_hijri(jdn: i64) -> Result<HijriDate, CoreError> {
    if !(JDN_MIN..=JDN_MAX).contains(&jdn) {
        return Err(invalid(format!(
            "tanggal di luar rentang kalender Umm al-Qura {HIJRI_MIN_YEAR}–{HIJRI_MAX_YEAR} H"
        )));
    }
    let mut remaining = jdn - JDN_MIN;
    let mut year = HIJRI_MIN_YEAR;
    loop {
        let year_len = hijri_year_length(year)? as i64;
        if remaining < year_len {
            break;
        }
        remaining -= year_len;
        year += 1;
    }
    let mut month = 1u8;
    loop {
        let month_len = hijri_month_length(year, month)? as i64;
        if remaining < month_len {
            break;
        }
        remaining -= month_len;
        month += 1;
    }
    Ok(HijriDate::new(year, month, remaining as u8 + 1))
}

pub fn gregorian_to_hijri(date: GregorianDate) -> Result<HijriDate, CoreError> {
    jdn_to_hijri(gregorian_to_jdn(date)?)
}

pub fn hijri_to_gregorian(date: HijriDate) -> Result<GregorianDate, CoreError> {
    jdn_to_gregorian(hijri_to_jdn(date)?)
}

/// Hari dalam pekan: JDN mod 7 → 0 = Senin, …, 5 = Sabtu, 6 = Ahad.
pub fn weekday_for_jdn(jdn: i64) -> Weekday {
    match jdn.rem_euclid(7) {
        0 => Weekday::Monday,
        1 => Weekday::Tuesday,
        2 => Weekday::Wednesday,
        3 => Weekday::Thursday,
        4 => Weekday::Friday,
        5 => Weekday::Saturday,
        _ => Weekday::Sunday,
    }
}

/// Pasaran Jawa: siklus 5 hari berjangkar 17 Agustus 1945 = Jumat Legi (JDN 2.431.685, mod 5 = 0).
pub fn pasaran_for_jdn(jdn: i64) -> Pasaran {
    match jdn.rem_euclid(5) {
        0 => Pasaran::Legi,
        1 => Pasaran::Pahing,
        2 => Pasaran::Pon,
        3 => Pasaran::Wage,
        _ => Pasaran::Kliwon,
    }
}

fn day_info_from_jdn(jdn: i64) -> Result<DayInfo, CoreError> {
    let gregorian = jdn_to_gregorian(jdn)?;
    let hijri = jdn_to_hijri(jdn)?;
    Ok(DayInfo {
        gregorian,
        hijri,
        weekday: weekday_for_jdn(jdn),
        pasaran: pasaran_for_jdn(jdn),
        events: events_for_hijri_date(hijri),
    })
}

/// Informasi lengkap satu tanggal Masehi: Hijriah, hari, pasaran, dan hari besar.
pub fn day_info(date: GregorianDate) -> Result<DayInfo, CoreError> {
    let jdn = gregorian_to_jdn(date)?;
    day_info_from_jdn(jdn)
}

fn check_gregorian_in_hijri_range(
    year: i32,
    month: u8,
    first_jdn: i64,
    day_count: u8,
) -> Result<(), CoreError> {
    let last_jdn = first_jdn + day_count as i64 - 1;
    if first_jdn < JDN_MIN || last_jdn > JDN_MAX {
        return Err(invalid(format!(
            "bulan Masehi {year}-{month:02} berada di luar rentang kalender Umm al-Qura 1300–1600 H"
        )));
    }
    Ok(())
}

/// Bangun data bulanan untuk tampilan kalender.
/// `days` selalu berisi hari-hari di dalam bulan tampilan; `leading_blanks` adalah jumlah
/// sel kosong sebelum tanggal 1 sesuai `week_start`.
pub fn build_month(
    mode: MonthMode,
    year: i32,
    month: u8,
    week_start: Weekday,
) -> Result<MonthGrid, CoreError> {
    let (first_jdn, day_count) = match mode {
        MonthMode::Hijri => {
            validate_hijri_year(year)?;
            validate_hijri_month(month)?;
            let first = hijri_to_jdn(HijriDate::new(year, month, 1))?;
            (first, hijri_month_length(year, month)?)
        }
        MonthMode::Gregorian => {
            let count = days_in_gregorian_month(year, month)?;
            let first = gregorian_to_jdn(GregorianDate::new(year, month, 1))?;
            check_gregorian_in_hijri_range(year, month, first, count)?;
            (first, count)
        }
    };
    let leading_blanks = weekday_for_jdn(first_jdn).index_from(week_start) as u8;
    let mut days = Vec::with_capacity(day_count as usize);
    for offset in 0..day_count as i64 {
        days.push(day_info_from_jdn(first_jdn + offset)?);
    }
    Ok(MonthGrid {
        mode,
        year,
        month,
        leading_blanks,
        days,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn invalid(message: &str) -> CoreError {
        CoreError::InvalidDate(message.to_string())
    }

    fn g(year: i32, month: u8, day: u8) -> GregorianDate {
        GregorianDate::new(year, month, day)
    }

    fn h(year: i32, month: u8, day: u8) -> HijriDate {
        HijriDate::new(year, month, day)
    }

    #[test]
    fn range_boundaries_match_umalqura() {
        // 1 Muharram 1300 H = 12 November 1882; 30 Dzulhijjah 1600 H = 25 November 2174.
        assert_eq!(gregorian_to_hijri(g(1882, 11, 12)).unwrap(), h(1300, 1, 1));
        assert_eq!(hijri_to_gregorian(h(1300, 1, 1)).unwrap(), g(1882, 11, 12));
        assert_eq!(
            hijri_to_gregorian(h(1600, 12, 30)).unwrap(),
            g(2174, 11, 25)
        );
        assert_eq!(
            gregorian_to_hijri(g(2174, 11, 25)).unwrap(),
            h(1600, 12, 30)
        );
        assert!(gregorian_to_hijri(g(1882, 11, 11)).is_err());
        assert!(gregorian_to_hijri(g(2174, 11, 26)).is_err());
        assert!(gregorian_to_hijri(g(1300, 1, 1)).is_err());
        assert!(gregorian_to_jdn(g(2026, 12, 21)).is_ok());
        assert_eq!(gregorian_to_jdn(g(1882, 11, 12)).unwrap(), JDN_MIN);
        assert_eq!(gregorian_to_jdn(g(2174, 11, 25)).unwrap(), JDN_MAX);
    }

    #[test]
    fn known_umalqura_reference_dates() {
        let cases = [
            (g(2026, 12, 21), h(1448, 7, 12)),
            (g(2025, 3, 1), h(1446, 9, 1)),
            (g(2025, 3, 30), h(1446, 10, 1)),
            (g(2026, 2, 17), h(1447, 8, 29)),
            (g(2026, 2, 18), h(1447, 9, 1)),
            (g(2026, 6, 16), h(1448, 1, 1)),
            (g(2026, 6, 17), h(1448, 1, 2)),
            (g(2027, 2, 7), h(1448, 8, 30)),
            (g(2026, 12, 31), h(1448, 7, 22)),
            (g(2027, 1, 1), h(1448, 7, 23)),
            (g(1945, 8, 17), h(1364, 9, 9)),
            (g(2000, 1, 1), h(1420, 9, 24)),
        ];
        for (gregorian, hijri) in cases {
            assert_eq!(
                gregorian_to_hijri(gregorian).unwrap(),
                hijri,
                "gregorian {gregorian:?}"
            );
            assert_eq!(
                hijri_to_gregorian(hijri).unwrap(),
                gregorian,
                "hijri {hijri:?}"
            );
        }
    }

    #[test]
    fn roundtrips_daily_across_several_years() {
        // Uji dua arah untuk setiap hari dari 1 Muharram 1440 H sampai akhir 1450 H.
        let mut jdn = hijri_to_jdn(h(1440, 1, 1)).unwrap();
        let end = hijri_to_jdn(h(1450, 12, hijri_month_length(1450, 12).unwrap())).unwrap();
        while jdn <= end {
            let hijri = jdn_to_hijri(jdn).unwrap();
            let back = hijri_to_jdn(hijri).unwrap();
            assert_eq!(back, jdn, "hijri roundtrip at jdn {jdn}");
            let gregorian = jdn_to_gregorian(jdn).unwrap();
            assert_eq!(
                gregorian_to_jdn(gregorian).unwrap(),
                jdn,
                "gregorian roundtrip at jdn {jdn}"
            );
            assert_eq!(gregorian_to_hijri(gregorian).unwrap(), hijri);
            jdn += 1;
        }
    }

    #[test]
    fn month_and_year_lengths_follow_table() {
        assert_eq!(hijri_year_length(1448).unwrap(), 355);
        assert_eq!(hijri_year_length(1446).unwrap(), 354);
        assert_eq!(hijri_year_length(1300).unwrap(), 354);
        assert_eq!(hijri_year_length(1600).unwrap(), 354);
        // 0xADA = 1010 1101 1010: Rajab (7) 30 hari, Sya'ban (8) 30 hari, Ramadhan (9) 29 hari.
        assert_eq!(hijri_month_length(1448, 7).unwrap(), 30);
        assert_eq!(hijri_month_length(1448, 8).unwrap(), 30);
        assert_eq!(hijri_month_length(1448, 9).unwrap(), 29);
        // 1446 Ramadhan = 1 Mar 2025 s.d. 29 Mar 2025 (29 hari); Syawal = 30 Mar 2025.
        assert_eq!(hijri_month_length(1446, 9).unwrap(), 29);
        assert_eq!(hijri_month_length(1600, 12).unwrap(), 30);
        assert_eq!(
            hijri_month_length(1299, 1).unwrap_err(),
            invalid("tahun Hijriah di luar rentang Umm al-Qura 1300–1600 H: 1299")
        );
        assert!(hijri_month_length(1448, 13).is_err());
    }

    #[test]
    fn rejects_invalid_dates() {
        assert!(gregorian_to_jdn(g(2026, 2, 29)).is_err());
        assert!(gregorian_to_jdn(g(2026, 13, 1)).is_err());
        assert!(gregorian_to_jdn(g(2026, 4, 31)).is_err());
        assert!(hijri_to_jdn(h(1448, 9, 30)).is_err()); // Ramadhan 1448 hanya 29 hari
        assert!(hijri_to_jdn(h(1448, 13, 1)).is_err());
        assert!(hijri_to_jdn(h(1448, 0, 1)).is_err());
        assert!(day_info(g(1800, 1, 1)).is_err()); // di luar rentang Umm al-Qura
    }

    #[test]
    fn weekdays_and_pasaran_anchor() {
        // 17 Agustus 1945 = Jumat Legi (jangkar pasaran).
        let jdn_1945 = gregorian_to_jdn(g(1945, 8, 17)).unwrap();
        assert_eq!(jdn_1945, 2_431_685);
        assert_eq!(weekday_for_jdn(jdn_1945), Weekday::Friday);
        assert_eq!(pasaran_for_jdn(jdn_1945), Pasaran::Legi);
        // 18 Agustus 1945 = Sabtu Pahing.
        assert_eq!(pasaran_for_jdn(jdn_1945 + 1), Pasaran::Pahing);
        assert_eq!(weekday_for_jdn(jdn_1945 + 1), Weekday::Saturday);
        // 21 Desember 2026 = Senin Pahing.
        let info = day_info(g(2026, 12, 21)).unwrap();
        assert_eq!(info.weekday, Weekday::Monday);
        assert_eq!(info.pasaran, Pasaran::Pahing);
        // 1 Januari 2000 = Sabtu Legi (JDN 2.451.545, selisih 19.860 hari dari 17 Agustus 1945 → mod 5 = 0).
        let info_2000 = day_info(g(2000, 1, 1)).unwrap();
        assert_eq!(info_2000.weekday, Weekday::Saturday);
        assert_eq!(info_2000.pasaran, Pasaran::Legi);
        // Siklus 5 hari berurutan.
        assert_eq!(pasaran_for_jdn(0), Pasaran::Legi);
        assert_eq!(pasaran_for_jdn(1), Pasaran::Pahing);
        assert_eq!(pasaran_for_jdn(2), Pasaran::Pon);
        assert_eq!(pasaran_for_jdn(3), Pasaran::Wage);
        assert_eq!(pasaran_for_jdn(4), Pasaran::Kliwon);
        assert_eq!(pasaran_for_jdn(5), Pasaran::Legi);
        assert_eq!(Weekday::Monday.index_from(Weekday::Sunday), 1);
        assert_eq!(Weekday::Sunday.index_from(Weekday::Monday), 6);
    }

    #[test]
    fn events_follow_hijri_dates() {
        let ids = |date: HijriDate| -> Vec<&'static str> {
            events_for_hijri_date(date)
                .into_iter()
                .map(|event| event.id)
                .collect()
        };
        assert_eq!(ids(h(1448, 1, 1)), vec!["tahun-baru-hijriah"]);
        assert_eq!(ids(h(1448, 1, 10)), vec!["asyura"]);
        assert_eq!(ids(h(1448, 3, 12)), vec!["maulid-nabi"]);
        assert_eq!(ids(h(1448, 7, 27)), vec!["isra-mikraj"]);
        assert_eq!(ids(h(1448, 9, 1)), vec!["awal-ramadhan"]);
        assert_eq!(ids(h(1448, 9, 17)), vec!["nuzulul-quran"]);
        assert_eq!(ids(h(1448, 10, 1)), vec!["idul-fitri"]);
        assert_eq!(ids(h(1448, 12, 9)), vec!["puasa-arafah"]);
        assert_eq!(ids(h(1448, 12, 10)), vec!["idul-adha"]);
        assert!(ids(h(1448, 7, 12)).is_empty());

        // 27 Rajab 1448 H = 5 Januari 2027 M; hari besar ikut terbawa di DayInfo.
        let isra = day_info(g(2027, 1, 5)).unwrap();
        assert_eq!(isra.hijri, h(1448, 7, 27));
        assert_eq!(isra.events.len(), 1);
        assert_eq!(isra.events[0].title, "Isra Mikraj");
        assert_eq!(isra.events[0].kind, CalendarEventKind::Holiday);
        // 1 Syawal 1448 H = 9 Maret 2027 M (perkiraan Umm al-Qura).
        let fitri = day_info(g(2027, 3, 9)).unwrap();
        assert_eq!(fitri.hijri, h(1448, 10, 1));
        assert_eq!(fitri.events[0].id, "idul-fitri");
    }

    #[test]
    fn builds_hijri_month_grid() {
        // Rajab 1448 H: 1 Rajab = 10 Desember 2026 (Kamis); 30 hari; mulai Ahad → 4 sel kosong.
        let grid = build_month(MonthMode::Hijri, 1448, 7, Weekday::Sunday).unwrap();
        assert_eq!(grid.leading_blanks, 4);
        assert_eq!(grid.days.len(), 30);
        assert_eq!(grid.days[0].gregorian, g(2026, 12, 10));
        assert_eq!(grid.days[0].hijri, h(1448, 7, 1));
        assert_eq!(grid.days[0].weekday, Weekday::Thursday);
        assert_eq!(grid.days[11].gregorian, g(2026, 12, 21));
        assert_eq!(grid.days[11].pasaran, Pasaran::Pahing);
        assert_eq!(grid.days[29].gregorian, g(2027, 1, 8));
        assert!(grid.days[26]
            .events
            .iter()
            .any(|event| event.id == "isra-mikraj"));
        assert_eq!(grid.days[26].gregorian, g(2027, 1, 5));

        // Mulai Senin → 3 sel kosong (Sen, Sel, Rab sebelum Kamis).
        let monday_grid = build_month(MonthMode::Hijri, 1448, 7, Weekday::Monday).unwrap();
        assert_eq!(monday_grid.leading_blanks, 3);
    }

    #[test]
    fn builds_gregorian_month_grid() {
        // Desember 2026 dimulai hari Selasa; 31 hari.
        let grid = build_month(MonthMode::Gregorian, 2026, 12, Weekday::Sunday).unwrap();
        assert_eq!(grid.leading_blanks, 2);
        assert_eq!(grid.days.len(), 31);
        assert_eq!(grid.days[0].gregorian, g(2026, 12, 1));
        assert_eq!(grid.days[0].weekday, Weekday::Tuesday);
        assert_eq!(grid.days[0].hijri, h(1448, 6, 21)); // 1 Des 2026 = 21 Jumadil Akhir 1448
        assert_eq!(grid.days[20].gregorian, g(2026, 12, 21));
        assert_eq!(grid.days[20].hijri, h(1448, 7, 12));
        assert_eq!(grid.days[31 - 1].hijri, h(1448, 7, 22));

        // Februari 2028 kabisat (29 hari).
        let leap = build_month(MonthMode::Gregorian, 2028, 2, Weekday::Sunday).unwrap();
        assert_eq!(leap.days.len(), 29);

        // Di luar rentang Umm al-Qura ditolak.
        assert!(build_month(MonthMode::Gregorian, 1800, 1, Weekday::Sunday).is_err());
        assert!(build_month(MonthMode::Hijri, 1299, 12, Weekday::Sunday).is_err());
        // Batas akhir: Dzulhijjah 1600 H tetap bisa dibangun.
        let last = build_month(MonthMode::Hijri, 1600, 12, Weekday::Sunday).unwrap();
        assert_eq!(last.days.len(), 30);
        assert_eq!(last.days[29].gregorian, g(2174, 11, 25));
    }
}
