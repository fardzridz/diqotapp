# Audit Kode — Tahap 1 (Pembersihan Cepat)

**Tanggal:** 21 Desember 2026  
**Lingkup:** pembersihan crate/dependency/simbol mati, konsolidasi lisensi, perbaikan kualitas kecil, sinkronisasi dokumentasi, dan pemecahan file >500 baris. Tidak mengubah perilaku fitur.

---

## 1. Yang dikerjakan

### Rust core
- `cargo fmt --all` merapikan 7 file crate (bindings, calendar-engine + data, domain, prayer-engine, qibla-engine, sholawat-engine).
- 3 warning clippy dibereskan: indentasi doc list di `prayer-engine/src/lib.rs`, `assert!(…)` di test prayer-engine, `group.contains(&token)` di `sholawat-engine/src/lib.rs`.
- Crate placeholder `rust-core/crates/time-engine` dihapus dari workspace dan direktori (standar waktu sudah ditangani `prayer-engine`).

### Dependency & simbol mati
- `haze` dihapus dari `libs.versions.toml` dan `:core:designsystem` (tidak pernah dipakai; APK debug turun ±2,5 MB).
- `androidx-lifecycle-runtime-ktx` dihapus dari `:app` dan katalog versi (0 import `androidx.lifecycle`).
- `SettingsSliderRow` dihapus dari `SettingsRows.kt` (tidak pernah dipanggil) beserta import `FarFajrSlider` yang tidak terpakai di `SettingsComponents.kt`.
- `EXTRA_PRE_ADHAN_MINUTES` dihapus dari `PrayerAlarmScheduler.kt`.
- `design-system/tokens/FarFajrTokens.kt` (salinan starter basi) dihapus; JSON token + `Tokens.kt` aktif tetap sumber acuan.
- `.gitignore`: tambah `.kotlin/`.

### Lisensi satu sumber
- Semua teks lisensi pihak ketiga sekarang di `licenses/` root: `inter-OFL.txt`, `amiri-OFL.txt`, `AndroidLiquidGlass-Backdrop-APACHE-2.0.txt`, `AndroidLiquidGlass-Backdrop-NOTICE.txt`.
- `:feature:settings` membundelnya lewat `sourceSets["main"].assets.srcDir("../../../licenses")`; `SettingsInfoPages.kt` membaca path aset baru. Duplikat di `feature/settings/src/main/assets/licenses/` dan `docs/licenses/Amiri-OFL.txt` dihapus.

### Perbaikan kecil
- `SettingsLocationSection`: `!!` pada lintang/bujur/ketinggian diganti smart-cast setelah guard non-null.
- `SettingsDataPage`:
  - Statistik penyimpanan tidak lagi menghitung ganda paket konten (sebelumnya ukuran asset dijumlahkan lagi di atas ukuran APK); baris legenda menjadi "Aplikasi + paket konten".
  - Perhitungan ukuran folder + ruang kosong dipindah ke `Dispatchers.IO` via `LaunchedEffect` dengan status "Menghitung…".
  - "Bersihkan cache aplikasi" berjalan di IO dan memeriksa hasil `deleteRecursively()`.
- `SettingsRows.kt` import `FarFajrSpacing` tak terpakai dihapus.

### Pemecahan file >500 baris
| File lama | Baris | Dipecah menjadi |
|---|---:|---|
| `app/.../FarFajrApp.kt` | 523 | `FarFajrApp.kt` 404 · `AppNavigation.kt` 24 · `AppOverlayHost.kt` 166 |
| `feature/home/.../HomeHero.kt` | 511 | `HomeHero.kt` 297 · `HomeHeroCenter.kt` 238 |
| `feature/settings/.../SettingsPopover.kt` | 503 | `SettingsPopover.kt` 337 · `SettingsPopoverState.kt` 56 · `SettingsPopoverItems.kt` 130 |

File UI terbesar sekarang `HomeScreen.kt` (483 baris); semua file Kotlin non-generated/non-vendored < 500 baris.

### Dokumentasi
- `README.md`: kalimat status baris 4 yang terduplikasi dirapikan; klaim "semua file UI < 500 baris (terbesar 459)" diperbarui; daftar stack & struktur disesuaikan dengan aktual (`time-engine` dihapus, `licenses/` ditambah, modul rencana ditandai); tautan `FarFajrTokens.kt` diganti `Tokens.kt`.
- `docs/architecture/architecture.md`: ditandai versi 0.2 dengan catatan aktual vs rencana (tanpa ViewModel/Room/Navigation/Hilt/WorkManager/Media3/Glance; widget RemoteViews menghitung dari DataStore + Rust; penyimpanan aktual termasuk tracker SharedPreferences; status pengujian Rust 40 test + fmt/clippy bersih, Android belum ada test/CI).
- `docs/product/settings-functional-status.md` dan `docs/product/sholawat-content-pipeline.md`: path lisensi diperbarui; catatan font latin disesuaikan (Inter sudah dibundel).

---

## 2. Bukti verifikasi

- `cargo fmt --all -- --check` → exit 0.
- `cargo clippy --workspace --all-targets -- -D warnings` → bersih.
- `cargo test --workspace` → 40 test lulus (11 prayer, 9 sholawat, 9 calendar, 4 qibla, 7 bindings).
- `:app:assembleDebug --no-daemon` → `BUILD SUCCESSFUL`; APK final `22.760.187` byte (21 Des 2026 16:03).
- Isi APK diverifikasi memuat `assets/inter-OFL.txt`, `assets/amiri-OFL.txt`, `assets/AndroidLiquidGlass-Backdrop-APACHE-2.0.txt`, `assets/AndroidLiquidGlass-Backdrop-NOTICE.txt`.
- Smoke test emulator x86_64 API 36 (headless SwiftShader, 540×1200 @ 210 dpi): Beranda tampil normal (hero, 5 waktu, tracker, shortcut, jadwal), buka Pengaturan (overlay + aksi berjalan), buka Data (penyimpanan tampil `21,7 MB dipakai far-fajr` — ukuran APK, tanpa hitung ganda; data lokal 24 B; ruang kosong terbaca; paket konten 8 bacaan), kembali ke Beranda, buka Kalender (Rajab 1448 H, 10 Des 2026 – 8 Jan 2027), kembali ke Beranda; tidak ada `FATAL EXCEPTION`. HP fisik tidak terhubung saat tahap ini.

---

## 3. Belum dikerjakan (Tahap 2 & 3)

- Tahap 2: modul `:core:common` untuk mapper pengaturan → native & formatter (hilangkan duplikasi Home/Alarm/Widget/Calendar), satu codec Sholawat + BackupCodec, tracker sholat pindah ke DataStore (reactive, prune, backup, clear), receiver blocking dipindah ke IO, perbaikan fallback listener kompas, perbaikan "today" basi, loading state agar tidak kilat lokasi default.
- Tahap 3: unit test JVM + CI, state holder/ViewModel, `rememberSaveable`, backup hardening, lifecycle `SholawatCatalog`, token bayangan.
