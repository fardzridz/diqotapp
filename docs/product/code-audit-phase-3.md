# Audit Kode — Tahap 3 (Tes, CI, State Holder, Hardening)

**Tanggal:** 21 Desember 2026  
**Lingkup:** menambah unit test JVM + CI, memindahkan state navigasi ke state holder `rememberSaveable`, hardening `BackupCodec`, lifecycle katalog Sholawat, dan token bayangan; melengkapi dokumentasi audit.

---

## 1. Yang dikerjakan

### Unit test JVM (49 test, 8 kelas)
Dependensi: `junit:junit:4.13.2` untuk semua modul yang diuji, `org.json:json:20240303` untuk tes codec di `:core:sholawat` dan `:app`.
- `core:common` — `IslamicFormatTest` (8): format tanggal Hijriah + bulan, format jam 12/24 (tengah malam/siang/sore, input invalid), label Jumat untuk Dzuhur, badge zona WIB/WITA/WIT/W.S/WIS/Ghurubiyah; `PrayerMappingTest` (5): pemetaan lokasi, konfigurasi hisab + ihtiyati, standar waktu native, 5 waktu wajib, default.
- `core:preferences` — `SettingsDateTimeTest` (4): nama lokasi generik, `timezoneOrSystem` valid/fallback, `dateZone` mengikuti "Tanggal ikut zona ponsel", sanitasi entri tracker.
- `core:sholawat` — `SholawatUserDataCodecTest` (7): round-trip state utuh, bentuk field JSON, round-trip codec per field, JSON rusak → kosong, entri invalid diabaikan + preferensi dinormalisasi, batas daftar, state kosong.
- `feature:settings` — `SettingsDraftTest` (7): round-trip default, desimal koma, validasi rentang sudut/faktor/imsak/dhuha, pesan input non-angka, validasi & batas ihtiyati, methodId kosong → `custom`, format angka.
- `feature:calendar` — `CalendarFormatTest` (7): format Hijriah via common, format Masehi, judul bulan, rentang Masehi/Hijriah (hari sama, satu bulan, lintas bulan, lintas tahun), `shiftMonth` batas tahun, label jenis hari besar.
- `app` — `BackupCodecTest` (7): round-trip pengaturan + Sholawat + tracker, cadangan lama tanpa field baru → default, app tag/versi salah ditolak, file terlalu besar ditolak sebelum parsing, koordinat/hisab/general invalid disanitasi, tracker invalid difilter, jumlah tanggal tracker dibatasi 370 terbaru; `AppNavigationStateTest` (4): encode/decode semua varian overlay (termasuk Reader + `MajelisSession`), bagian tidak dikenal → null, `selectTab` membersihkan pencarian di luar tab Sholawat, buka/tutup overlay.

### CI & skrip verifikasi
- `.github/workflows/ci.yml`: job **rust** (`cargo fmt --check`, `cargo clippy --workspace --all-targets -- -D warnings`, `cargo test --workspace`) dan job **android** (JDK 17, `./gradlew testDebugUnitTest :app:assembleDebug --no-daemon`).
- `scripts/verify.ps1`: menjalankan rangkaian yang sama secara lokal (Rust + Gradle).

### State navigasi `rememberSaveable`
- `AppNavigation.kt`: kelas `@Stable AppNavigationState` (tab, overlay, status & token pencarian) + `encodeOverlayForSave`/`decodeOverlayForSave` + `AppNavigationStateSaver` (list saver datar).
- `FarFajrApp`: state `tab`/`overlay`/`searchActive`/`searchFocusToken` diganti `nav = rememberSaveable(saver = AppNavigationStateSaver) { AppNavigationState() }`; `tabRestored` juga `rememberSaveable`. Pemulihan tab terakhir, pencarian, dan overlay (termasuk sesi majelis) bertahan saat process death.

### Hardening backup & lifecycle katalog
- `BackupCodec`: batas ukuran `MAX_BACKUP_CHARS = 512_000`, sanitasi lokasi (nama ≤200 karakter, lintang/bujur/ketinggian finite & dalam rentang, zona waktu IANA valid), sanitasi parameter hisab (sudut/faktor/ihtiyati/imsak/dhuha), tracker hanya menerima 5 waktu wajib dan maksimal `MAX_TRACKER_DATES = 370` tanggal terbaru.
- `SholawatRepository`: tambah flag `closed`, `close()` yang menutup handle native lewat lock, dan penolakan muat katalog setelah ditutup; `FarFajrApp` memanggil `close()` di `DisposableEffect.onDispose`.
- `WorshipTrackerRepository.sanitizeTrackerEntries` diekstrak sebagai fungsi murni (dipakai `replaceAll` + diuji).

### Token bayangan
- `FarFajrPalette.Shadow` + `FarFajrColors.shadow` (terang & gelap); pemakaian `Color.Black.copy(...)` di `HomeHeroCenter`, `HomeTrackerCard`, dan `SettingsPopover` diganti `colors.shadow.copy(...)`. Tidak ada lagi `Color(0x`/`Color.Black` di fitur/app.

### Dokumentasi
- `README.md`: status Tahap 3, 49 unit test JVM, bagian **Verifikasi otomatis** (`scripts/verify.ps1` + CI), tautan dokumen Tahap 3.
- `docs/architecture/architecture.md`: state navigasi `AppNavigationState`, status test/CI aktual, target test yang tersisa.
- `docs/product/code-audit-phase-2.md`: tindak lanjut Tahap 3.

---

## 2. Bukti verifikasi

- `scripts/verify.ps1` → exit 0: `cargo fmt --check`, `cargo clippy -D warnings`, 40 test Rust, 49 unit test JVM Android, `:app:assembleDebug` **BUILD SUCCESSFUL**.
- APK final `23.227.230` byte (21 Des 2026 16:35).
- Smoke test emulator x86_64 API 36 (540×1200 @ 210 dpi):
  - Beranda tampil normal; buka Pengaturan (Akun far-fajr, Waktu Sholat, Tampilan, Data).
  - Tekan Home → proses di-kill paksa (`run-as id.farfajr.app kill -9`, PID berubah 2162 → 4453) → task dibawa ke depan: overlay Pengaturan **tetap terbuka** (state navigasi `rememberSaveable` berhasil dipulihkan).
  - Kembali → tab **Saya** → tab **Beranda** → buka **Kalender** (Rajab 1448 H, 10 Des 2026 – 8 Jan 2027) → kembali. Tidak ada `FATAL EXCEPTION`.
- HP fisik tetap belum terhubung; uji widget/alarm real-time di perangkat fisik tetap perlu dilakukan manual.
- Catatan: setelah iterasi halaman Saya, ditambahkan 4 test `PrayerTrackerSummaryTest` sehingga total unit test JVM menjadi 53.

---

## 3. Catatan / belum tercakup

- Compose UI test / instrumentation test (`androidTest`) belum ada; unit test di atas fokus pada logika murni.
- Job Android di CI belum dijalankan di GitHub sungguhan (belum di-push); pastikan runner menyediakan Android SDK platform 36 saat push pertama.
- Verifikasi manual di HP fisik: penempatan/resize widget, alarm & notifikasi waktu sholat, kompas dengan sensor nyata, migrasi tracker dari SharedPreferences lama (kode migrasi ada; diuji tidak lewat emulator karena data lama tidak dibuat).
