# Arsitektur Teknis — Diqot

**Versi:** 0.2  
**Status:** draft (disinkronkan dengan implementasi 21 Desember 2026)  
**Prinsip:** Rust-powered, Native Android, Offline-first, Modular

> **Catatan aktual:** dokumen ini memisahkan rancangan jangka panjang dari yang sudah berjalan. Per 21 Desember 2026 belum ada ViewModel/UseCase, Room, Navigation Compose, Hilt, WorkManager, Media3, maupun Glance; state aplikasi dipegang `DiqotApp` + repository DataStore, sedangkan state navigasi ada di `AppNavigationState` dengan `rememberSaveable`; widget memakai RemoteViews dan menghitung jadwal dari pengaturan + Rust core saat diperbarui.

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
│  Home · Calendar · Qibla · Sholawat · Profile · Settings     │
└──────────────────────────────┬──────────────────────────────┘
                               │ State / events (Compose state)
┌──────────────────────────────▼──────────────────────────────┐
│  AppNavigationState (rememberSaveable) + Repository + Flow   │
│          (ViewModel / UseCase direncanakan, belum ada)       │
└───────────────┬──────────────────────────────┬──────────────┘
                │                              │
                │ UniFFI bindings              │ DataStore (settings, sholawat)
┌───────────────▼──────────────┐   ┌───────────▼───────────────┐
│        Pure Rust Core        │   │      Local Storage         │
│ prayer · calendar · qibla    │   │ settings, sholawat, tracker│
│ sholawat · domain            │   │ konten sholawat offline    │
└──────────────────────────────┘   └───────────────────────────┘
                ▲
                │ Android platform services (Kotlin)
┌───────────────┴──────────────────────────────────────────────┐
│ AlarmManager · NotificationManager · LocationManager          │
│ SensorManager · RemoteViews (Media3/WorkManager/Glance rencana)│
└──────────────────────────────────────────────────────────────┘
```

---

## 4. Struktur project

Struktur aktual per 21 Desember 2026 (modul bertanda `rencana` belum ada):

```text
diqot-app/
│
├── rust-core/
│   ├── Cargo.toml                 # workspace
│   └── crates/
│       ├── prayer-engine/         # jadwal sholat + konversi standar waktu (WIS/Ghurubiyah)
│       ├── calendar-engine/       # Hijriyah Umm al-Qura, Masehi, pasaran Jawa, hari besar
│       ├── qibla-engine/          # bearing & jarak ke Ka'bah
│       ├── sholawat-engine/       # model konten, pencarian, normalisasi
│       ├── domain/                # tipe bersama, error
│       └── bindings/              # UniFFI entry point + facade
│
├── content/majmuk/                # paket konten Majmuk per kategori (baseline dibundel + manifest pusat)
├── licenses/                      # sumber tunggal lisensi pihak ketiga (dibundel ke assets)
├── android/
│   ├── app/                       # MainActivity, DiqotApp, AppNavigation (state holder + Saver), AppOverlayHost, BackupCodec
│   ├── core/
│   │   ├── designsystem/          # theme, token, komponen, Backdrop in-tree, popover spring (DiqotPopoverHost dipakai Pengaturan & Sholawat)
│   │   ├── common/                # mapper pengaturan → native, formatter Hijriah/jam/label, ringkasan tracker mingguan
│   │   ├── nativebridge/          # wrapper UniFFI + generated Kotlin
│   │   ├── preferences/           # DataStore settings + tracker sholat + helper tanggal/zona
│   │   ├── sholawat/              # repository katalog, DataStore + codec JSON data pengguna
│   │   ├── tasbih/                # model, logika murni, codec JSON, repository DataStore Tasbih Digital
│   │   ├── database/              # rencana (Room)
│   │   └── navigation/            # rencana (navigasi masih di DiqotApp)
│   │
│   ├── platform/
│   │   ├── alarm/                 # exact alarm, reschedule, boot/timezone receiver
│   │   ├── notification/          # channel adzan_sound/vibrate/silent + stop action
│   │   ├── location/              # GPS LocationManager + reverse geocoding
│   │   ├── sensor/                # CompassProvider (rotation vector / accel + magnetometer)
│   │   └── widget/                # RemoteViews Jadwal Sholat + updater + refresh alarm
│   │
│   └── feature/
│       ├── home/                  # Beranda (hero, jadwal, shortcut, tracker sholat)
│       ├── calendar/              # Kalender Hijriah/Masehi + pasaran + hari besar
│       ├── qibla/                 # Arah Kiblat
│       ├── sholawat/              # hub, Sholawat Lengkap, Favorit, kumpulan & catatan, kustom, reader
│       ├── tasbih/                # Tasbih Digital (counter, target, dzikir, riwayat, layar penuh)
│       ├── profile/               # tab Saya
│       ├── settings/              # pengaturan + halaman info
│       └── prayer/ ramadan/ agenda/ worship/   # rencana
│
├── design-system/tokens/          # token referensi JSON (implementasi di core:designsystem)
└── docs/                          # produk, arsitektur, desain
```

**Aturan modular:**

- `feature/*` hanya bergantung pada `core/*`, `platform` yang dibutuhkan, dan `nativebridge` — bukan sebaliknya.
- `platform/*` tidak berisi logika perhitungan agama; ia mengeksekusi jadwal dari core.
- `core/designsystem` tidak tahu domain; hanya token & komponen.
- `rust-core` tidak tahu Android/Kotlin.

---

## 5. Kontrak Rust Core (konsep)

> **Catatan:** blok di bawah adalah kontrak konsep awal. Tanda tangan aktual (termasuk `compute_prayer_schedule_with_standard`, fungsi kalender, dan tipe record UniFFI) ada di `rust-core/crates/bindings/src/lib.rs` dan hasil generate `android/core/nativebridge/src/main/kotlin/uniffi/diqot_core/diqot_core.kt`.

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
4. Compose (`feature/home`) memanggil `PrayerNativeBridge.computeDay` lewat `remember` dan memetakan hasilnya ke UI state (ViewModel belum dipakai); Beranda menampilkan jadwal.
5. `platform/alarm` membaca jadwal dan menjadwalkan `AlarmManager` exact alarm untuk waktu berikutnya.
6. Saat alarm berbunyi, receiver memicu `platform/notification` untuk menampilkan notifikasi (suara saat ini alarm sistem; rekaman adzan belum dibundel).
7. Setelah alarm lewat, jadwalkan waktu berikutnya.
8. Boot/timezone/time change → reschedule seluruh alarm yang relevan.
9. Jika izin/optimasi baterai bermasalah → tampilkan diagnostik.

**Prinsip:** Rust menentukan **kapan**; Kotlin mengeksekusi **bagaimana Android membunyikan**.

---

## 7. Penyimpanan data

| Data | Teknologi (aktual 21 Des 2026) | Catatan |
|---|---|---|
| Pengaturan aplikasi | Jetpack DataStore (`diqot_settings`) | Reaktif, satu `SettingsRepository` |
| Favorit, bookmark, riwayat baca, preferensi reader, kumpulan (internal `MajelisList`), catatan, tag, konten kustom, alias judul | Jetpack DataStore (`diqot_sholawat`) | Bukan Room; serialisasi JSON per field; ikut backup lokal |
| Konten Majmuk | JSON read-only per kategori di `content/majmuk/` (hosting GitHub raw): semua 5 paket diunduh pengguna dari manifest pusat + diverifikasi SHA-256 (tidak ada konten dibundel di APK), di-parse Rust core (`sholawat-engine` + merge Model B, skema v3 bait eksplisit) | Versi konten terpisah dari data pengguna; paket konten tidak ikut cadangan |
| Tracker sholat harian Beranda | Jetpack DataStore (`diqot_worship`, `WorshipTrackerRepository`) | Reaktif; key >60 hari dipangkas; ikut backup/restore; bisa dihapus dari Pengaturan → Data; migrasi otomatis dari SharedPreferences lama |
| Tasbih Digital (sesi berjalan + riwayat) | Jetpack DataStore (`diqot_tasbih`, `TasbihRepository`) | Satu key JSON `tasbih_state_json` via `TasbihCodec`; sanitasi batas; ikut backup/restore |
| Agenda, jurnal, cache audio | Belum ada (rencana Room/Media3) | Ditambahkan saat fiturnya dikerjakan |
| Backup lokal | JSON berversi (`BackupCodec` di `:app`) | Berisi pengaturan + data Buku Sholawat (codec tunggal `SholawatUserDataCodec`) + tracker sholat + Tasbih Digital (`tasbih`) |

**Aturan:** konten read-only dan data pengguna tidak boleh tercampur; konten yang diperbarui tidak boleh menghapus bookmark/favorit.

---

## 8. Platform Android

### 8.1 Alarm & notifikasi

- Gunakan `AlarmManager.setExactAndAllowWhileIdle` (dengan izin yang sesuai) untuk waktu sholat; fallback `setAndAllowWhileIdle` bila izin exact alarm belum diberikan.
- Notification channel yang ada: `adzan_sound_v1`, `adzan_vibrate_v1`, `adzan_silent_v1` (mode Mati/Senyap/Getar/Suara). Channel tambahan (imsak/tarhim/diagnostik) belum dibuat.
- Suara saat ini memakai alarm sistem sebagai placeholder; pemutaran adzan berlisensi lewat Media3 direncanakan.
- Reschedule pada `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`. Receiver (`AlarmRescheduleReceiver`, `PrayerAlarmReceiver`) menjalankan pekerjaan di `Dispatchers.IO` lewat `goAsync()`; `PrayerAlarmScheduler.rescheduleAll()` suspend (tanpa `runBlocking` di main thread).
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

- Implementasi saat ini memakai **RemoteViews** (`:platform:widget`), bukan Glance.
- Saat diperbarui, widget membaca pengaturan dari DataStore lalu menghitung jadwal via `PrayerNativeBridge` + tanggal Hijriah via `CalendarNativeBridge` (dipilih agar RemoteViews tidak perlu menyimpan cache jadwal terpisah).
- Diperbarui saat ditambah/di-update, saat pengaturan berubah, saat boot/waktu/zona berubah, dan lewat alarm internal setelah waktu sholat berikutnya.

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
| CI | GitHub Actions (`.github/workflows/ci.yml`): `cargo fmt --check`, `cargo clippy -D warnings`, `cargo test`, `gradlew testDebugUnitTest :app:assembleDebug`; lokal lewat `scripts/verify.ps1` |
| Serialization | JSON manual via `org.json` di Kotlin: `SholawatUserDataCodec` (satu-satunya codec data Sholawat, dipakai DataStore & `BackupCodec`); Rust memakai parser JSON internal untuk paket sholawat |
| Test | Cargo Test (41 test lulus) + 95 unit test JVM Android lulus (16 kelas: codec Sholawat, filter/salin kumpulan Sholawat, parser bait/hemistich Arab, slot & penerapan kashida, rekomendasi "Berikutnya untukmu" & antrean jenis, pemetaan konten kustom, logika & codec Tasbih Digital, formatter, mapper, draft, tanggal, ringkasan tracker, backup, navigasi termasuk antrean reader & overlay kumpulan/catatan/Tasbih, kalender); Compose UI/instrumentation test belum ada |

**Catatan:** Gradle wrapper sudah ada di `android/`; script build ada di `scripts/` (`build-android.ps1`, `build-rust-android.ps1`, `generate-uniffi-bindings.ps1`). `cargo-ndk` dibutuhkan untuk build native library Android.

---

## 10. Strategi pengujian

### Status aktual (22 Des 2026)

- **Rust:** 41 unit test lulus (11 prayer-engine, 10 sholawat-engine, 9 calendar-engine, 4 qibla-engine, 7 bindings); `cargo fmt --all -- --check` dan `cargo clippy --workspace --all-targets -- -D warnings` bersih.
- **Android/Kotlin:** 95 unit test JVM lulus di 16 kelas (`core:common`, `core:preferences`, `core:sholawat`, `core:tasbih`, `feature:calendar`, `feature:settings`, `app`); CI GitHub Actions dan `scripts/verify.ps1` tersedia. Compose UI test / instrumentation test (`androidTest`) belum ada.

### Rust (target)

- Unit test untuk konversi tanggal, Julian day, sudut matahari, pembulatan (sebagian sudah ada).
- Golden test jadwal sholat untuk banyak kota/tanggal dengan sumber referensi yang disepakati.
- Property test untuk input ekstrem (lintang tinggi, tanggal leap year, DST, elevasi negatif).
- Test error invalid input.

### Kotlin/UI (status & target)

- Sudah ada: unit test JVM untuk codec JSON (Sholawat + `BackupCodec`), `SettingsDraft.parse`, formatter Hijriah/jam/label, mapper pengaturan → native, helper tanggal/zona + sanitasi tracker, encoder state navigasi, dan format kalender.
- Belum ada: test mapping error FFI → pesan UI, snapshot widget dengan fake repository, Compose UI test (Beranda, Kalender, Kiblat, reader sholawat), integration test FFI di perangkat/emulator.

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
