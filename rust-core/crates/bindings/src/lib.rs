//! Jembatan UniFFI untuk diqot core.
//!
//! Crate ini adalah satu-satunya pintu masuk yang diekspor ke Kotlin.
//! Tipe domain murni dipetakan ke DTO UniFFI agar core tetap bersih.

use diqot_domain as domain;
use diqot_qibla_engine as qibla;

uniffi::setup_scaffolding!();

mod app_update;
mod calendar;
mod downloader;
mod music;
mod library;
mod sources;
mod prayer;
mod readings;
#[cfg(test)]
mod tests;

pub use app_update::*;
pub use calendar::*;
pub use downloader::*;
pub use music::*;
pub use library::*;
pub use sources::*;
pub use prayer::*;
pub use readings::*;

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum DiqotError {
    #[error("input tidak valid: {reason}")]
    InvalidInput { reason: String },
    #[error("perhitungan tidak didukung: {reason}")]
    Unsupported { reason: String },
    #[error("konten tidak valid: {reason}")]
    InvalidContent { reason: String },
}

impl From<domain::CoreError> for DiqotError {
    fn from(value: domain::CoreError) -> Self {
        match value {
            domain::CoreError::InvalidDate(message)
            | domain::CoreError::InvalidCoordinates(message)
            | domain::CoreError::InvalidParameter(message) => {
                DiqotError::InvalidInput { reason: message }
            }
            domain::CoreError::UnsupportedTimeZone(message)
            | domain::CoreError::HighLatitude(message)
            | domain::CoreError::Calculation(message) => {
                DiqotError::Unsupported { reason: message }
            }
            domain::CoreError::InvalidContent(message) => {
                DiqotError::InvalidContent { reason: message }
            }
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, uniffi::Record)]
pub struct QiblaResult {
    /// Arah kiblat dari Utara sejati, derajat 0–360 searah jarum jam.
    pub bearing_degrees: f64,
    /// Jarak lingkaran besar ke Ka'bah (km).
    pub distance_km: f64,
}

#[uniffi::export]
pub fn compute_qibla(latitude: f64, longitude: f64) -> Result<QiblaResult, DiqotError> {
    let result = qibla::compute_qibla(latitude, longitude)?;
    Ok(QiblaResult {
        bearing_degrees: result.bearing_degrees,
        distance_km: result.distance_km,
    })
}
