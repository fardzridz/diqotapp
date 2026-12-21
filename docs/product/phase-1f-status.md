# Status Fase 1F — Arah Kiblat

**Tanggal:** 21 Desember 2026  
**Lingkup:** `qibla-engine` (Rust), binding UniFFI, `QiblaNativeBridge`, modul `:platform:sensor` (`CompassProvider`), fitur `:feature:qibla`, integrasi Beranda.

---

## 1. Ringkasan

Fase 1F menghadirkan layar **Arah Kiblat** yang menghitung bearing & jarak ke Ka'bah secara offline di Rust core, lalu menampilkan kompas real-time dari sensor perangkat dengan koreksi deklinasi magnetik, indikator visual, haptic saat mendekati/menghadap kiblat, serta peringatan kalibrasi dan fallback tanpa sensor.

---

## 2. Rust core: `qibla-engine`

File: `rust-core/crates/qibla-engine/src/lib.rs` (Cargo.toml menambah dependensi `far-fajr-domain`).

- Konstanta: `KAABA_LATITUDE = 21.422487`, `KAABA_LONGITUDE = 39.826206`, `EARTH_RADIUS_KM = 6371.0088`.
- `compute_qibla(latitude, longitude) -> Result<QiblaResult, CoreError>`:
  - Validasi lintang −90…90, bujur −180…180, harus finite → selain itu `CoreError::InvalidCoordinates`.
  - **Bearing**: initial great-circle bearing `atan2(sin Δλ · cos φ2, cos φ1 · sin φ2 − sin φ1 · cos φ2 · cos Δλ)`, dinormalisasi ke 0–360° searah jarum jam dari Utara sejati.
  - **Jarak**: haversine dengan radius rata-rata Bumi → km.
  - Di titik Ka'bah (jarak < 1 m) mengembalikan bearing 0°, jarak 0 km (tanpa NaN).
- `QiblaResult { bearing_degrees, distance_km }`.

### Unit test (4 test, semua lulus)
- Jakarta (−6,2088; 106,8456): 295,1517° / 7.920,14 km (referensi publik ±295,15° / ±7.920 km).
- London 118,9872° / 4.793,78 km; New York 58,4817° / 10.306,32 km; Tokyo 292,9987° / 9.471,86 km; Bandung 295,1673° / 8.030,98 km; Surabaya 294,0345° / 8.561,74 km.
- Simetri: di utara Ka'bah pada bujur sama → 180°; di ekuator pada bujur Ka'bah → 0°; di inti Ka'bah → jarak 0; hasil selalu finite pada rentang 0–360° untuk berbagai koordinat ekstrem.
- Penolakan koordinat tidak valid (lintang 91, bujur 181, NaN, dll.).

---

## 3. Binding UniFFI & wrapper Kotlin

- `bindings/Cargo.toml` menambah `far-fajr-qibla-engine`; `bindings/src/lib.rs` mengekspor record `QiblaResult { bearing_degrees, distance_km }` dan fungsi `compute_qibla(latitude, longitude) -> Result<QiblaResult, FarFajrError>`.
- Test FFI `exports_qibla_through_ffi_boundary` (bagian dari 7 test bindings): Jakarta ≈ 295,1517° / 7.920,14 km; input tidak valid → `FarFajrError::InvalidInput`.
- Binding Kotlin di-generate ulang via `scripts/generate-uniffi-bindings.ps1`; native library Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) dibangun ulang via `scripts/build-rust-android.ps1`.
- `core/nativebridge/.../QiblaNativeBridge.kt`: `QiblaDirection(bearingDegrees, distanceKm)`, `InvalidQiblaInputException`, `QiblaNativeBridge.compute(latitude, longitude)`.

---

## 4. Sensor kompas: `:platform:sensor`

Modul baru `android/platform/sensor` (`CompassProvider.kt`), didaftarkan di `settings.gradle.kts` dan `app/build.gradle.kts`.

- `hasCompass()`: true bila ada `TYPE_ROTATION_VECTOR`, atau ada `TYPE_ACCELEROMETER` + `TYPE_MAGNETIC_FIELD`.
- `readings(latitude, longitude, altitudeMeters): Flow<CompassReading>` (`callbackFlow`):
  - Prioritas `TYPE_ROTATION_VECTOR` (`getRotationMatrixFromVector`), fallback akselerometer + magnetometer (`getRotationMatrix`), lalu `getOrientation` → azimuth magnetik.
  - **Koreksi Utara sejati**: `GeomagneticField(lat, lon, alt, time).declination` ditambahkan ke azimuth magnetik (deklinasi timur positif). Dihitung saat aliran dimulai.
  - **Low-pass filter** pada selisih sudut (`HEADING_SMOOTHING = 0,16` per event, `SENSOR_DELAY_GAME`) agar jarum tidak bergetar dan aman terhadap lompatan 359°→0°.
  - Mengirim `CompassReading(trueHeadingDegrees, magneticHeadingDegrees, declinationDegrees, accuracy)`; `accuracy` dipetakan dari `SensorEvent.accuracy` / `onAccuracyChanged` ke `High/Medium/Low/Unreliable`.
  - Listener di-unregister di `awaitClose`.

---

## 5. UI: `feature:qibla`

Modul baru `android/feature/qibla`; ikon `FarFajrIcons.Compass` ditambahkan ke design system.

- **`QiblaScreen.kt`** (424 baris):
  - Menghitung `QiblaNativeBridge.compute(location.latitude, location.longitude)`; error ditampilkan sebagai kartu pesan.
  - Mengumpulkan `CompassProvider.readings(...)`; bila tidak ada sensor, aliran tidak dijalankan dan UI menampilkan kartu "Sensor kompas tidak tersedia".
  - **Haptic**: `LaunchedEffect(near, aligned)` — `rememberHapticLongPress()` saat pertama kali masuk zona sejajar (`|Δ| ≤ 4°`), `rememberHapticTick()` saat pertama kali masuk zona dekat (`|Δ| ≤ 12°`); hanya saat berpindah zona (tidak bergetar terus-menerus). Menghormati pengaturan getaran global (`LocalFarFajrEffects`).
  - **Status banner**: "Menunggu data kompas…" → "Putar ponsel ke kanan/kiri N°" → "Hampir menghadap kiblat · putar kanan/kiri N°" → "Sudah menghadap kiblat" (latar `accentSoft`), dengan baris "Arah ponsel N°".
  - **Kartu info**: Lokasi (nama + koordinat format Indonesia, mis. "6,21° LS · 106,85° BT"), Jarak ke Ka'bah ("7.920 km"), Arah dari Utara sejati ("295,2° · Barat Laut").
  - **Peringatan kalibrasi**: kartu "Akurasi kompas rendah" + panduan menggerakkan ponsel membentuk angka 8 dan menjauh dari logam/magnet saat `accuracy == Low/Unreliable`.
  - Catatan kaki sumber & batasan sensor.
- **`QiblaCompass.kt`** (182 baris): `QiblaCompassDial` berbasis Canvas:
  - Piringan `canvas` + tick tiap 15° (utama 90°, sedang 45°) + huruf U/T/S/B yang berputar mengikuti `heading − worldAngle`.
  - Penunjuk tetap di puncak dial (segitiga) = arah pandang atas ponsel.
  - Panah + lencana Ka'bah (lingkaran `accentText` dengan siluet kubus & pita) pada sudut layar `bearing − heading`; saat `aligned` lencana membesar (spring), muncul cincin & halo lime, penunjuk berubah aksen.
  - Teks tengah (Composable overlay): "Arah kiblat", bearing besar (mis. "295,2°"), "dari Utara · Barat Laut".
- **`QiblaFormat.kt`**: `signedAngleDelta` (−180…180), format derajat/jarak/koordinat Locale `id-ID`, label 8 arah mata angin (Utara, Timur Laut, …, Barat Laut).

### Integrasi Beranda
- `HomeShortcutGrid`: baris kedua ubin diganti menjadi **Kiblat** (ikon `Compass`) + **Pengaturan**; baris pertama tetap Buku Sholawat + Kalender. Ubin "Majelis" dihapus dari Beranda (Majelis tetap diakses dari tab Sholawat). `HomeScreen` tidak lagi menerima `onOpenMajelis`/`majelisEnabled`; `FarFajrApp` juga membersihkan state `pendingMajelisOpen` yang tidak terpakai.
- `FarFajrApp`: overlay baru `AppOverlay.Qibla` → `QiblaScreen(location = settings.location, onBack = …)`.
- Teks Pengaturan → Panduan & FAQ dan Sumber data mendapat bagian "Arah kiblat".

Semua file UI < 500 baris (`FarFajrApp.kt` 488, `HomeHero.kt` 494, `QiblaScreen.kt` 424, `QiblaCompass.kt` 182).

---

## 6. Bukti build & uji

- `cargo test --workspace`: **40 test lulus** — 11 prayer-engine, 9 sholawat-engine, 9 calendar-engine, **4 qibla-engine**, **7 bindings**.
- `scripts/generate-uniffi-bindings.ps1` sukses; `scripts/build-rust-android.ps1` sukses untuk `arm64-v8a`, `armeabi-v7a`, `x86_64`.
- `:app:assembleDebug` sukses — APK `25.238.858` byte (21 Des 2026 14:53).
- Uji runtime emulator `Medium_Phone_API_36.1` (x86_64 API 36, headless SwiftShader, `wm size 540x1200`, `wm density 210`, data aplikasi bersih):
  - Beranda menampilkan ubin **Kiblat** (ikon kompas) di baris kedua.
  - Ketuk Kiblat → layar **Arah Kiblat** dengan heading emulator 0°: pusat "295,2° / dari Utara · Barat Laut"; status **"Putar ponsel ke kiri 65°"** + "Arah ponsel 0°"; info Lokasi "Jakarta, Indonesia / 6,21° LS · 106,85° BT", "Jarak ke Ka'bah 7.920 km", "Arah dari Utara sejati 295,2° · Barat Laut"; dial menghadap Utara di atas, panah & lencana Ka'bah menunjuk ke arah barat laut.
  - Sensor emulator diputar dengan mengubah vektor `magnetic-field` (setara heading 295°–296°): dial ikut berputar (U pindah ke kanan atas), panah & lencana Ka'bah naik ke puncak dial, muncul halo + cincin lime, status berubah menjadi **"Sudah menghadap kiblat"** dengan latar lime dan "Arah ponsel 296°".
  - Heading diubah ke ±286°: status menjadi **"Hampir menghadap kiblat · putar kanan 9°"** + "Arah ponsel 286°".
  - Tombol kembali mengembalikan ke Beranda. Tidak ada `FATAL EXCEPTION`/ANR selama alur uji tersebut.
- Catatan: nilai sensor diemulasikan lewat emulator console (`adb emu sensor set magnetic-field …`), bukan dengan memutar ponsel fisik. Getaran haptic tidak dapat dirasakan di emulator.

---

## 7. Batasan

- Belum diuji di HP fisik dengan sensor kompas nyata; akurasi aktual, kehalusan filter, dan rasa getar saat mendekati/menghadap kiblat perlu diverifikasi di perangkat.
- Koreksi deklinasi memakai `GeomagneticField` bawaan Android (model WMM sesuai versi OS); di perangkat lama akurasi deklinasi dapat berkurang.
- Kompas bergantung pada magnetometer; benda logam/magnet di sekitar dapat menyimpangkan arah. Peringatan kalibrasi hanya muncul saat status akurasi sensor Low/Unreliable, bukan deteksi otomatis gangguan magnet eksternal.
- Tidak ada pemilihan mazhab/kiblat alternatif; bearing memakai metode lingkaran besar (great-circle) standar.
- Pengujian runtime hanya di emulator x86_64 (tema terang); tema gelap memakai token yang sama dan belum diambil tangkapan layarnya untuk layar ini.
- Layanan lokasi tidak dipicu dari layar Kiblat; koordinat memakai lokasi tersimpan di Pengaturan → Lokasi.
