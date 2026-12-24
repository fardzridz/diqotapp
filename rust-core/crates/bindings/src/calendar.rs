use crate::DiqotError;
use diqot_calendar_engine as calendar;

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
pub fn calendar_day_info(year: i32, month: u8, day: u8) -> Result<CalendarDayInfo, DiqotError> {
    let info = calendar::day_info(calendar::GregorianDate::new(year, month, day))?;
    Ok(info.into())
}

#[uniffi::export]
pub fn calendar_gregorian_to_hijri(
    year: i32,
    month: u8,
    day: u8,
) -> Result<CalendarHijriDate, DiqotError> {
    let date = calendar::gregorian_to_hijri(calendar::GregorianDate::new(year, month, day))?;
    Ok(date.into())
}

#[uniffi::export]
pub fn calendar_hijri_to_gregorian(
    year: i32,
    month: u8,
    day: u8,
) -> Result<CalendarGregorianDate, DiqotError> {
    let date = calendar::hijri_to_gregorian(calendar::HijriDate::new(year, month, day))?;
    Ok(date.into())
}

#[uniffi::export]
pub fn calendar_build_month(
    mode: CalendarMonthMode,
    year: i32,
    month: u8,
    week_start: CalendarWeekday,
) -> Result<CalendarMonthGrid, DiqotError> {
    let grid = calendar::build_month(mode.into(), year, month, week_start.into())?;
    Ok(CalendarMonthGrid {
        mode: grid.mode.into(),
        year: grid.year,
        month: grid.month,
        leading_blanks: grid.leading_blanks,
        days: grid.days.into_iter().map(CalendarDayInfo::from).collect(),
    })
}
