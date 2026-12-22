# Audit Penggunaan Rust & Perbaikan Celah Non-UI

Tanggal: 22 Desember 2026

## Ringkasan

Seluruh logika domain inti far-fajr sudah dihitung oleh Rust core di `rust-core/crates/`
dan dipanggil dari Kotlin lewat UniFFI (`core:nativebridge`):

| Domain | Engine Rust | Jalur pemakaian |
|---|---|---|
| Waktu sholat (8 waktu, ihtiyati, elevasi, standar tampilan) | `prayer-engine` | Beranda, widget, alarm |
| Kalender Hijriah Umm al-Qura, pasaran Jawa, hari besar, grid bulanan | `calendar-engine` | Layar Kalender, label Hijriah Beranda/widget |
| Arah kiblat & jarak Ka'bah | `qibla-engine` | Layar Kiblat |
| Katalog, validasi paket, pencarian Sholawat | `sholawat-engine` | Hub, Sholawat Lengkap, Favorit, Reader |

UI Compose/design system, DataStore, alarm/notifikasi, widget RemoteViews, GPS, sensor kompas,
dan format tampilan tetap di Kotlin.

## Celah yang Dipindahkan ke Rust

1. **Validasi + normalisasi konten kustom Sholawat**
   - `sholawat_engine::normalize_custom_reading`: trim, batas 80/4000 karakter, wajib judul &
     teks utama, mengosongkan transliterasi Latin untuk bacaan non-Arab (`suluk`/`lokal`).
   - Diekspor sebagai `sholawat_normalize_custom_reading` dan dipakai
     `SholawatRepository.saveCustomReading`; form kustom tidak lagi menduplikasi aturan validasi.
2. **Pencarian konten kustom Sholawat**
   - `sholawat_engine::custom_reading_matches_query`: normalisasi Latin/Arab (harakat, tatweel,
     alef/ya/ta marbutah), pelipatan diakritik Latin, sinonim Nusantara, dan AND antar kata —
     sama dengan pencarian katalog.
   - Diekspor sebagai `sholawat_custom_reading_matches`; dipakai Hub, Favorit, Sholawat Lengkap,
     dan picker kumpulan.
3. **Picker Tambah Bacaan di Editor/Detail Kumpulan**
   - `searchSholawatItems()` memakai `catalog.search()` (Rust) + pencarian kustom Rust,
     menggantikan filter manual `lowercase().contains()` di Kotlin.

## Perbaikan Integrasi Lain

- **Notifikasi alarm**: `PrayerAlarmScheduler` menjadwalkan alarm dengan standar waktu pilihan
  pengguna dan mengirim jam tampilan dari Rust (`displayHhmm` + format 12/24 jam) ke
  `PrayerAlarmReceiver`, sehingga notifikasi sama dengan Beranda/widget.
- **Widget tengah malam**: `PrayerWidgetUpdater` menjadwalkan refresh pada waktu sholat
  berikutnya **atau** tengah malam zona jadwal/tanggal, mana yang lebih dulu; tanggal Hijriah
  dan jadwal "hari ini" tidak basi setelah Isya.
- **Tracker sholat**: prune 60 hari di `WorshipTrackerRepository.toggle` memakai tanggal catatan
  (`dateZone` pengguna), bukan zona ponsel default.
- **Default parameter**: `PrayerParams::poc_default()` memakai `methodId = "indonesia-20-18"`
  (sama dengan default pengaturan); `PrayerNativeBridge.defaultParams()` mengembalikan tipe
  wrapper `PrayerCalculationConfig`, bukan tipe UniFFI.
- **Sinkronisasi Rust ↔ Android**:
  - Binding UniFFI diregenerasi (`generate-uniffi-bindings.ps1`), native library di
    `core:nativebridge/src/main/jniLibs` dibangun ulang untuk `arm64-v8a`, `armeabi-v7a`, `x86_64`.
  - CI Rust job mengecek binding Kotlin tidak drift (`uniffi-bindgen ... --no-format` + `git diff`).
  - `scripts/verify.ps1` menjalankan regenerasi binding + build native library sebelum Gradle.

## Batasan yang Masih Ada

- Parameter hisab di `prayer-engine` masih POC/pembanding dan perlu validasi ahli falak.
- Lintang tinggi yang tidak mencapai sudut Fajr/Isya mengembalikan error `HighLatitude` (belum ada
  jadwal alternatif); untuk Indonesia tidak menjadi masalah.
- Kalender Umm al-Qura dibatasi 1300–1600 H.
- `hijriDateLabel()` masih punya fallback senyap ke `java.time.chrono.HijrahDate` bila Rust gagal.
- CI saat ini mengecek drift binding Kotlin; rebuild `.so` Android dilakukan di `verify.ps1`
  lokal (butuh NDK + cargo-ndk).

## Verifikasi

- `cargo fmt --all -- --check`, `cargo clippy --workspace --all-targets -- -D warnings`,
  `cargo test --workspace` → **45 test Rust lulus**.
- `gradlew testDebugUnitTest :app:assembleDebug --no-daemon` → **94 test JVM lulus + APK debug**.
- Uji HP fisik (Xiaomi 2602DPT53G) untuk smoke test Beranda, Sholawat, kustom, kumpulan, dan
  pemuatan katalog dari native core.
