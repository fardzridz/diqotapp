# Arsitektur Teknis — far-fajr

**Versi:** 0.1  
**Status:** draft  
**Prinsip:** Rust-powered, Native Android, Offline-first, Modular

---

## 1. Tujuan arsitektur

1. Memisahkan **logika domain/ibadah** dari UI dan API sistem Android.
2. Membuat perhitungan waktu sholat, kalender, kiblat, dan aturan konten **dapat diuji tanpa emulator**.
3. Menjaga UI tetap fleksibel dan cepat dengan Jetpack Compose.
4. Menghindari ketergantungan pada server untuk fungsi inti.
5. Memungkinkan pengembangan bertahap tanpa mengorbankan kualitas.

**Bukan tujuan MVP:** backend, akun, sinkronisasi cloud, multi-platform UI.

---

## 2. Prinsip pembagian bahasa

| Lapisan | Bahasa/Teknologi | Tanggung jawab |
|---|---|---|
| Core Engine | **Rust pure** | Algoritma & logika yang tidak bergantung OS: waktu sholat, posisi matahari, Istiwak/Ghurubiyah, koreksi ketinggian, koreksi parameter, arah kiblat, kalender Hijriyah, konversi tanggal, pasaran Jawa, agenda berulang (aturan), statistik ibadah (olah data), validasi/pencarian data sholawat, logika bisnis murni. |
| Android Platform | **Kotlin** | GPS/lokasi, sensor kompas, AlarmManager/notifikasi, pemutaran audio, foreground service, izin, widget, boot/time change receiver, navigasi, penyimpanan pengaturan, integrasi sistem Android. |
| UI/UX | **Jetpack Compose** | Seluruh layar utama, animasi, transisi, custom design system, state UI. |
| Bridge | **UniFFI** (utama) | Menghasilkan binding Kotlin untuk library Rust; tipe data kuat; error terstruktur. JNI manual hanya jika ada kasus khusus. |

**Catatan penting:** Core Rust adalah **pure Rust**: tidak memanggil API Android, tidak bergantung pada `android` crate, dan tidak menyimpan state UI. Semua input/output berupa data murni.

---

## 3. Diagram tingkat tinggi

```text
┌─────────────────────────────────────────────────────────────┐
│                        Jetpack Compose UI                    │
│  Home · Prayer · Calendar · Sholawat · Qibla · Settings ...  │
└──────────────────────────────┬──────────────────────────────┘
                               │ State / events
┌──────────────────────────────▼──────────────────────────────┐
│                   ViewModel + StateFlow                      │
│             UseCase / Repository (Kotlin)                    │
└───────────────┬──────────────────────────────┬──────────────┘
                │                              │
                │ UniFFI bindings              │ Room / DataStore
┌───────────────▼──────────────┐   ┌───────────▼───────────────┐
│        Pure Rust Core        │   │      Local Storage         │
│ prayer · calendar · qibla    │   │ settings, bookmark, agenda │
│ time · sholawat · domain     │   │ konten sholawat offline    │
└──────────────────────────────┘   └───────────────────────────┘
                ▲
                │ Android platform services (Kotlin)
┌───────────────┴──────────────────────────────────────────────┐
│ AlarmManager · NotificationManager · Fused/Location API       │
│ SensorManager · Media3 · WorkManager · Glance/RemoteViews     │
└──────────────────────────────────────────────────────────────┘
```

---

## 4. Struktur project

Mengikuti struktur yang disepakati di diskusi awal:

```text
far-fajr-app/
│
├── rust-core/
│   ├── Cargo.toml                 # workspace
│   └── crates/
│       ├── prayer-engine/         # jadwal sholat, posisi matahari, parameter
│       ├── calendar-engine/       # Hijriyah, Masehi, pasaran Jawa
│       ├── qibla-engine/          # bearing & jarak ke Ka'bah
│       ├── time-engine/           # zona waktu, WIS/WIB/Ghurubiyah, ihtiyati
│       ├── sholawat-engine/       # model konten, pencarian, normalisasi
│       ├── domain/                # tipe bersama, error, validated types
│       └── bindings/              # UniFFI entry point & generated Kotlin
│
├── android/
│   ├── app/                       # application, MainActivity, DI, navigation graph
│   ├── core/
│   │   ├── designsystem/          # theme, token, komponen dasar
│   │   ├── database/              # Room database, DAO, migrasi
│   │   ├── preferences/           # DataStore settings
│   │   ├── navigation/            # route & navigator
│   │   └── nativebridge/          # wrapper UniFFI, mapping error
│   │
│   ├── platform/
│   │   ├── alarm/                 # exact alarm, reschedule, boot receiver
│   │   ├── notification/          # channel, adzan, imsak, tarhim
│   │   ├── location/              # GPS, manual location, permission
│   │   ├── sensor/                # kompas, akurasi, kalibrasi
│   │   └── widget/                # Glance/RemoteViews (fase 3)
│   │
│   └── feature/
│       ├── home/
│       ├── prayer/
│       ├── calendar/
│       ├── sholawat/
│       ├── qibla/
│       ├── ramadan/
│       ├── agenda/
│       ├── worship/
│       ├── tasbih/
│       └── settings/
│
├── design-system/
│   └── tokens/                    # token referensi (JSON + Kotlin)
│
└── docs/
    ├── product/
    ├── architecture/
    └── design/
```

**Aturan modular:**

- `feature/*` hanya bergantung pada `core/*`, `platform` yang dibutuhkan, dan `nativebridge` — bukan sebaliknya.
- `platform/*` tidak berisi logika perhitungan agama; ia mengeksekusi jadwal dari core.
- `core/designsystem` tidak tahu domain; hanya token & komponen.
- `rust-core` tidak tahu Android/Kotlin.

---

## 5. Kontrak Rust Core (konsep)

### 5.1 Tipe data utama

```rust
pub struct GeoPoint {
    pub latitude: f64,
    pub longitude: f64,
    pub elevation_m: f64,
    pub timezone: String, // IANA, contoh "Asia/Jakarta"
}

pub struct PrayerParams {
    pub method_id: String,
    pub fajr_angle: f64,
    pub isha_angle: f64,
    pub maghrib_angle: f64,
    pub asr_shadow_factor: f64,
    pub imsak_minutes_before_fajr: i32,
    pub dhuha_minutes_after_sunrise: i32,
    pub ihtiyati: PrayerIhtiyati,
    pub altitude_correction: bool,
}

pub struct PrayerSchedule {
    pub date_local: String,       // YYYY-MM-DD
    pub times: Vec<PrayerTime>,
    pub method_summary: String,
}

pub struct PrayerTime {
    pub key: PrayerKey,           // Imsak, Fajr, Sunrise, Dhuha, Dhuhr, Asr, Maghrib, Isha
    pub epoch_seconds: i64,
    pub local_hhmm: String,
    pub local_hhmmss: String,
}
```

### 5.2 Fungsi publik awal

```rust
pub fn compute_prayer_schedule(
    location: GeoPoint,
    date_local: &str,
    params: PrayerParams,
) -> Result<PrayerSchedule, CoreError>;

pub fn compute_qibla(location: GeoPoint) -> Result<QiblaResult, CoreError>;

pub fn hijri_from_gregorian(
    date: GregorianDate,
    method: CalendarMethod,
) -> Result<HijriDate, CoreError>;

pub fn gregorian_from_hijri(
    date: HijriDate,
    method: CalendarMethod,
) -> Result<GregorianDate, CoreError>;
```

Semua error dikembalikan terstruktur (`InvalidDate`, `InvalidCoordinates`, `UnsupportedMethod`, `OutOfRange`, dll.) dan dipetakan ke error UI yang ramah.

### 5.3 Aturan kontrak

- Tidak ada panic untuk input pengguna; validasi di boundary.
- Waktu internal memakai UTC epoch; konversi lokal dilakukan eksplisit.
- Tidak ada ketergantungan pada jam sistem untuk fungsi murni (waktu adalah input).
- Versi kontrak FFI dicatat; perubahan breaking harus disepakati.
- Unit test Rust mencakup batas tanggal, DST, lintang tinggi, Kutub (jika didukung), dan input tidak valid.

---

## 6. Alur data: waktu sholat → adzan

1. Kotlin membaca lokasi (GPS/manual) dan pengaturan pengguna.
2. Repository memanggil `nativebridge` → Rust `compute_prayer_schedule`.
3. Rust mengembalikan `PrayerSchedule` (epoch + label lokal).
4. ViewModel memetakan ke UI state; Compose menampilkan Beranda.
5. `platform/alarm` membaca jadwal dan menjadwalkan `AlarmManager` exact alarm untuk waktu berikutnya.
6. Saat alarm berbunyi, receiver memicu `platform/notification` untuk menampilkan notifikasi dan memutar adzan.
7. Setelah alarm lewat, jadwalkan waktu berikutnya.
8. Boot/timezone/time change → reschedule seluruh alarm yang relevan.
9. Jika izin/optimasi baterai bermasalah → tampilkan diagnostik.

**Prinsip:** Rust menentukan **kapan**; Kotlin mengeksekusi **bagaimana Android membunyikan**.

---

## 7. Penyimpanan data

| Data | Teknologi | Alasan |
|---|---|---|
| Pengaturan aplikasi | Jetpack DataStore | Reaktif, aman untuk preferensi |
| Bookmark, favorit, riwayat baca, agenda, tasbih, jurnal | Room/SQLite | Query terstruktur, migrasi, relasi |
| Konten Buku Sholawat | Paket read-only (SQLite prebuilt atau JSON terkompresi) + Room untuk bookmark | Offline, versi konten terpisah dari data pengguna |
| Data kalender/hari besar | Paket data berversi | Mudah diperbarui tanpa mengubah engine |
| Cache/aset audio | File internal + metadata Room | Kontrol unduhan/penghapusan |
| Backup lokal | JSON berversi | Portabel, dapat divalidasi |

**Aturan:** jangan mencampur konten read-only dengan data pengguna dalam satu tabel tanpa pemisahan versi yang jelas. Konten yang diperbarui tidak boleh menghapus bookmark/favorit.

---

## 8. Platform Android

### 8.1 Alarm & notifikasi

- Gunakan `AlarmManager.setExactAndAllowWhileIdle` (dengan izin yang sesuai) untuk waktu sholat.
- Notification channel terpisah: adzan, imsak, tarhim, pengingat umum, diagnostik.
- Suara adzan diputar lewat `MediaPlayer`/Media3 dengan focus audio dan volume yang benar; siapkan mekanisme stop.
- Reschedule pada `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`.
- Diagnostik membaca status izin notifikasi, exact alarm, battery optimization, dan OEM auto-start.
- Jangan mengandalkan background service terus-menerus; gunakan alarm + receiver + WorkManager untuk pekerjaan terjadwal.

### 8.2 Lokasi & sensor

- Lokasi hanya diproses lokal; tidak dikirim ke server.
- Sediakan input manual untuk pengguna yang menolak GPS.
- Kompas: `SensorManager` rotation vector/accelerometer+magnetometer; deteksi akurasi rendah; fallback panduan kalibrasi.
- Haptic memakai `VibratorManager`/`HapticFeedbackConstants` dengan opsi matikan.

### 8.3 Media & audio

- Media3 untuk audio sholawat/adzan jika diperlukan; dukungan background dengan MediaSession.
- Fokus audio, ducking, dan penghentian suara adzan yang jelas.

### 8.4 Widget (fase 3)

- Jetpack Glance bila memungkinkan; RemoteViews untuk kebutuhan yang belum didukung.
- Widget membaca jadwal dari penyimpanan lokal; jangan menghitung ulang di widget bila bisa dihindari.
- Update saat tanggal/waktu sholat berubah.

---

## 9. Build & toolchain

| Kebutuhan | Pilihan |
|---|---|
| Core | Rust stable, Cargo workspace |
| Android | Kotlin, Gradle Kotlin DSL, Android Studio |
| UI | Jetpack Compose + Material 3 + custom design system |
| Bridge | UniFFI + Cargo NDK |
| NDK | Android NDK (versi dikunci di project) |
| Rust targets | `aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`, `i686-linux-android` (opsional) |
| CI | GitHub Actions opsional: `cargo test`, Gradle unit test, build debug |
| Serialization | Serde (Rust) + kotlinx.serialization untuk data lokal/FFI JSON bila diperlukan |
| Test | Cargo Test, JUnit, Compose UI Test |

**Catatan:** di mesin saat ini `rustc`, `cargo`, `rustup`, Android Studio, Android SDK, dan `adb` sudah ada. Gradle wrapper akan dibuat di project; `cargo-ndk` perlu dipasang saat Fase 0.

---

## 10. Strategi pengujian

### Rust

- Unit test untuk konversi tanggal, Julian day, sudut matahari, pembulatan.
- Golden test jadwal sholat untuk banyak kota/tanggal dengan sumber referensi yang disepakati.
- Property test untuk input ekstrem (lintang tinggi, tanggal leap year, DST, elevasi negatif).
- Test error invalid input.

### Kotlin/UI

- Unit test ViewModel/UseCase dengan fake repository.
- Test mapping error FFI → pesan UI.
- Compose UI test untuk alur onboarding, Beranda, reader sholawat.
- Integration test kecil untuk FFI di perangkat/emulator.

### Perangkat

- Matriks minimal 3–5 OEM utama.
- Skenario: layar mati, Doze, battery saver, reboot, ubah zona waktu, cabut izin, GPS mati, mode pesawat.

---

## 11. Privasi & keamanan

- Tidak ada akun, iklan, analytics, atau SDK pelacak di MVP.
- Lokasi dan data ibadah tersimpan lokal.
- Tidak ada API key/secret di aplikasi.
- Backup lokal bersifat eksplisit; file export tidak berisi token.
- Izin diminta sesuai konteks; tolak izin tidak membuat aplikasi crash.
- Konten read-only ditandatangani/diverifikasi lewat hash paket saat update konten (opsional).
- Self-update APK tidak termasuk MVP; update lewat store.

---

## 12. Keputusan teknis yang harus dikunci di Fase 0

1. Versi Rust, NDK, dan daftar ABI.
2. Format kontrak FFI (record UniFFI vs JSON) dan strategi error.
3. Skema paket konten sholawat & kalender.
4. Metode hisab default dan parameter yang dibawa engine.
5. Skema database Room untuk bookmark/favorit/riwayat.
6. Nama package Kotlin & modul Gradle.
7. Struktur token Compose.

---

## 13. Hal yang sengaja tidak dilakukan

- Tidak menaruh perhitungan waktu sholat di Kotlin/Compose.
- Tidak membuat UI di Rust (egui/Slint) — UI tetap Jetpack Compose.
- Tidak membuat backend/akun di MVP.
- Tidak menyalin kode/aset dari Digital Falak atau Auvalys; hanya mempelajari fitur, arsitektur, dan kualitas UX sebagai referensi.
- Tidak membuat abstraksi berlebihan sebelum ada dua fitur nyata yang membutuhkannya.
