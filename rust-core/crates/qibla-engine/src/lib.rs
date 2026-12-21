//! Mesin arah kiblat dan jarak ke Ka'bah.
//!
//! - Bearing awal (initial great-circle bearing) dari koordinat pengamat ke Ka'bah,
//!   diukur searah jarum jam dari Utara sejati (0–360°).
//! - Jarak lingkaran besar (haversine) dengan radius rata-rata Bumi 6371,0088 km.
//! - Koordinat Ka'bah: 21,422487° LU, 39,826206° BT (Masjidil Haram, Makkah).
//! - Koreksi deklinasi magnetik (Utara magnetik → Utara sejati) dilakukan di sisi
//!   Android memakai `GeomagneticField` karena bergantung pada model medan magnet bumi.

use far_fajr_domain::CoreError;

/// Koordinat Ka'bah (Masjidil Haram, Makkah).
pub const KAABA_LATITUDE: f64 = 21.422487;
pub const KAABA_LONGITUDE: f64 = 39.826206;

/// Radius rata-rata Bumi (km) untuk jarak lingkaran besar.
pub const EARTH_RADIUS_KM: f64 = 6371.0088;

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct QiblaResult {
    /// Arah kiblat dari Utara sejati, derajat 0–360 searah jarum jam.
    pub bearing_degrees: f64,
    /// Jarak lingkaran besar ke Ka'bah dalam kilometer.
    pub distance_km: f64,
}

/// Hitung arah kiblat dan jarak ke Ka'bah dari lintang/bujur pengamat (derajat WGS84).
pub fn compute_qibla(latitude: f64, longitude: f64) -> Result<QiblaResult, CoreError> {
    if !latitude.is_finite() || !(-90.0..=90.0).contains(&latitude) {
        return Err(CoreError::InvalidCoordinates(format!(
            "lintang tidak valid: {latitude} (harus -90 sampai 90)"
        )));
    }
    if !longitude.is_finite() || !(-180.0..=180.0).contains(&longitude) {
        return Err(CoreError::InvalidCoordinates(format!(
            "bujur tidak valid: {longitude} (harus -180 sampai 180)"
        )));
    }

    let phi1 = latitude.to_radians();
    let phi2 = KAABA_LATITUDE.to_radians();
    let delta_lambda = (KAABA_LONGITUDE - longitude).to_radians();

    // Initial great-circle bearing.
    let y = delta_lambda.sin() * phi2.cos();
    let x = phi1.cos() * phi2.sin() - phi1.sin() * phi2.cos() * delta_lambda.cos();
    let mut bearing_degrees = y.atan2(x).to_degrees();
    if bearing_degrees < 0.0 {
        bearing_degrees += 360.0;
    }

    // Jarak haversine.
    let delta_phi = phi2 - phi1;
    let a = (delta_phi / 2.0).sin().powi(2)
        + phi1.cos() * phi2.cos() * (delta_lambda / 2.0).sin().powi(2);
    let c = 2.0 * a.sqrt().clamp(0.0, 1.0).asin();
    let distance_km = EARTH_RADIUS_KM * c;

    if distance_km < 0.001 {
        // Di Ka'bah itu sendiri: arah tidak terdefinisi; kembalikan 0° dan jarak 0.
        return Ok(QiblaResult {
            bearing_degrees: 0.0,
            distance_km: 0.0,
        });
    }

    Ok(QiblaResult {
        bearing_degrees,
        distance_km,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn assert_close(actual: f64, expected: f64, tolerance: f64, label: &str) {
        assert!(
            (actual - expected).abs() <= tolerance,
            "{label}: actual {actual}, expected {expected} (±{tolerance})"
        );
    }

    #[test]
    fn jakarta_qibla_matches_public_reference() {
        // Jakarta: arah kiblat publik ±295,15° dari Utara; jarak ke Makkah ±7.920 km.
        let result = compute_qibla(-6.2088, 106.8456).unwrap();
        assert_close(result.bearing_degrees, 295.1517, 0.05, "bearing Jakarta");
        assert_close(result.distance_km, 7920.14, 1.0, "distance Jakarta");
    }

    #[test]
    fn other_cities_match_public_reference() {
        // London ±118,99°, New York ±58,48°, Tokyo ±293,00°, Bandung ±295,17°.
        let cases = [
            ("London", 51.5074, -0.1278, 118.9872, 4793.78),
            ("New York", 40.7128, -74.0060, 58.4817, 10306.32),
            ("Tokyo", 35.6762, 139.6503, 292.9987, 9471.86),
            ("Bandung", -6.9175, 107.6191, 295.1673, 8030.98),
            ("Surabaya", -7.2575, 112.7521, 294.0345, 8561.74),
        ];
        for (name, lat, lon, expected_bearing, expected_distance) in cases {
            let result = compute_qibla(lat, lon).unwrap();
            assert_close(result.bearing_degrees, expected_bearing, 0.05, name);
            assert_close(result.distance_km, expected_distance, 1.0, name);
            assert!((0.0..360.0).contains(&result.bearing_degrees));
        }
    }

    #[test]
    fn cardinal_symmetry_around_kaaba() {
        // Di utara Ka'bah pada bujur yang sama → kiblat tepat ke Selatan (180°).
        let north = compute_qibla(30.0, KAABA_LONGITUDE).unwrap();
        assert_close(north.bearing_degrees, 180.0, 1e-6, "utara Ka'bah");
        assert!((north.distance_km - 953.78).abs() < 1.0);

        // Di inti Ka'bah → jarak 0 dan bearing 0 (tidak NaN).
        let at_kaaba = compute_qibla(KAABA_LATITUDE, KAABA_LONGITUDE).unwrap();
        assert_eq!(at_kaaba.distance_km, 0.0);
        assert_eq!(at_kaaba.bearing_degrees, 0.0);

        // Di ekuator pada bujur Ka'bah → kiblat tepat ke Utara (0°).
        let equator = compute_qibla(0.0, KAABA_LONGITUDE).unwrap();
        assert_close(equator.bearing_degrees, 0.0, 1e-6, "ekuator");
        assert!((equator.distance_km - 2382.08).abs() < 1.0);

        // Selalu di rentang 0–360.
        for (lat, lon) in [
            (-89.9, 0.0),
            (89.9, 0.0),
            (0.0, -179.0),
            (0.0, 179.0),
            (-45.0, -120.0),
        ] {
            let result = compute_qibla(lat, lon).unwrap();
            assert!(result.bearing_degrees.is_finite());
            assert!((0.0..360.0).contains(&result.bearing_degrees));
            assert!(result.distance_km > 0.0 && result.distance_km < 20100.0);
        }
    }

    #[test]
    fn rejects_invalid_coordinates() {
        assert!(matches!(
            compute_qibla(91.0, 0.0),
            Err(CoreError::InvalidCoordinates(_))
        ));
        assert!(matches!(
            compute_qibla(-90.1, 0.0),
            Err(CoreError::InvalidCoordinates(_))
        ));
        assert!(matches!(
            compute_qibla(0.0, 181.0),
            Err(CoreError::InvalidCoordinates(_))
        ));
        assert!(matches!(
            compute_qibla(0.0, -180.5),
            Err(CoreError::InvalidCoordinates(_))
        ));
        assert!(matches!(
            compute_qibla(f64::NAN, 0.0),
            Err(CoreError::InvalidCoordinates(_))
        ));
        assert!(compute_qibla(-90.0, -180.0).is_ok());
        assert!(compute_qibla(90.0, 180.0).is_ok());
    }
}
