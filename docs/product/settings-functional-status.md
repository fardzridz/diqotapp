# Status Pengaturan Fungsional (Iterasi 24)

**Tanggal:** 21 Desember 2026  
**Lingkup:** seluruh halaman Pengaturan (`feature:settings`) dijadikan fungsional — tidak ada lagi kontrol yang hanya mengubah state lokal atau menampilkan pesan placeholder.

---

## 1. Ringkasan

Sebelum iterasi ini, halaman Tampilan, Umum, Performa, dan Data memakai `PlaceholderSettingsState` (state sementara yang hilang saat layar ditutup) dan 35 aksi memanggil `onPlaceholder(...)` yang hanya menampilkan toast. Sekarang:

- Semua kontrol membaca dan menulis `UserSettings` lewat `SettingsRepository` (DataStore `diqot_settings`), sehingga **bertahan setelah aplikasi ditutup**.
- Setiap kontrol terhubung ke perilaku nyata di komponen UI, design system, alarm, atau data.
- Kontrol yang fiturnya belum ada (bahasa lain, widget, audio adzan, cache palsu, dll.) **dihapus** daripada dibiarkan sebagai tombol kosong.
- Aksi nyata ditambahkan: cadangan/pulihkan lokal (SAF), hapus riwayat, bersihkan cache, detail paket konten, halaman panduan, sumber data, privasi, dan lisensi.

---

## 2. Model data baru (`core:preferences`)

File baru `SettingsExtra.kt` + `SettingsRepository.kt` + `SettingsModels.kt`:

| Bagian | Data | Default |
|---|---|---|
| `AppearanceSettings` | `themeMode` (System/Light/Dark), `heroStyle` (Compact/Full), `gaugeStyle` (Half/Full), `swipeDays`, `heroBackdrop` (Gradient/Solid), `keepScreenOn`, `markNextPrayer`, `shortcutCardStyle` (Glass/Plain), `shortcutTheme` (Jade/Neutral/Night), `tabLabelMode` (All/ActiveOnly/None), `resumeLastTab`, `showImsakDhuha`, `cardSize` (Small/Medium/Large), `lastTabOrdinal` | Ikuti sistem / Penuh / Setengah lingkaran / geser aktif / Gradien jade / layar biasa / sorot aktif / Kaca / Jade / Semua / tidak lanjut tab / Imsak & Dhuha tampil / Sedang |
| `GeneralSettings` | `dateFollowsPhoneZone`, `preAdhanReminder`, `preAdhanMinutes` (1–60, pilihan UI 5/10/15/20), `insertPosition` (End/Top) | true / false / 10 / Di akhir |
| `PerformanceSettings` | `mode` (Auto/Low/Balanced/Max/Custom), `renderQuality` (Normal/Low), `customEffects: EffectFlags` (blur, lens, chromatic, highlight, tab, marquee, haptic, preload), `lastBenchmarkFps`, `lastBenchmarkSummary`, `lastBenchmarkAtMs` | Auto / Normal / semua efek aktif |
| `DataSettings` | `saveReadingHistory` | true |

Helper murni:

- `PerformanceSettings.effective(tier)` — `Auto` memilih preset dari `DeviceTier` (RAM kelas perangkat): Low→Hemat, Mid→Seimbang, High→Maksimal. Preset: **Hemat** (tab+haptic, render Hemat), **Seimbang** (blur, highlight, tab, marquee, haptic), **Maksimal** (semua).
- `selectMode(tier, mode)` — memilih preset; saat masuk Kustom menyalin efek efektif saat ini + render quality sebagai titik awal.
- `withEffect(tier, key, enabled)` — mengubah satu efek, otomatis berpindah ke Kustom dengan render quality yang benar.
- `detectDeviceTier(memoryClassMb, isLowRamDevice)`.

---

## 3. Pemetaan kontrol → efek nyata

### Tampilan (`SettingsAppearancePage`)
- **Tema** → sheet Ikuti sistem / Terang / Gelap; diterapkan langsung di akar `DiqotApp` (`DiqotTheme(darkTheme = …)`) dan ikon status/navigation bar disinkronkan lewat `WindowCompat`.
- **Hero Ringkas/Penuh** → tinggi hero (38% layar min 340 dp vs 45% min 384 dp) dan siluet masjid hanya pada mode Penuh.
- **Gauge Setengah lingkaran/Lingkaran penuh** → `CountdownCenterpiece` menggambar busur 180° atau cincin 360° (diameter 142 dp) di sekitar jam.
- **Latar hero Gradien jade/Warna polos** → gradien tiga tingkat atau satu warna `heroBottom`.
- **Geser jadwal untuk ganti hari** → `detectHorizontalDragGestures` pada bagian jadwal Beranda; geser kiri = besok, kanan = kemarin (dibatasi −1…+1 hari), judul berubah "Jadwal kemarin/hari ini/besok" dan jadwal dihitung ulang via Rust core.
- **Layar tetap menyala** → `view.keepScreenOn` selama aplikasi terbuka.
- **Getaran saat menekan** → flag `haptic` pada `LocalDiqotEffects`; `rememberHapticTick`/`rememberHapticLongPress` tidak bergetar saat mati.
- **Tandai waktu berikutnya** → mematikan sorotan lime + pill "Berikutnya" pada baris lima waktu hero dan daftar jadwal.
- **Kartu Beranda (Kaca/Polos × Jade/Netral/Malam)** → `HomeShortcutGrid` merender 4 kartu pintasan dengan gradien/solid dan palet sesuai pilihan; pratinjau di halaman Tampilan ikut berubah.
- **Nama tab (Semua/Tab aktif/Tanpa nama)** → `DiqotGlassBottomNav` menerima `labelMode`; label tab disembunyikan sesuai mode (pratinjau navigasi ikut berubah).
- **Lanjutkan dari tab terakhir** → tab terakhir disimpan (`lastTabOrdinal`) saat berpindah tab dan dipulihkan saat aplikasi dibuka.
- **Imsak & Dhuha di Beranda** → filter slot Imsak & Dhuha di `HomeScheduleSection` (subjudul berubah "Subuh hingga Isya").
- **Ukuran kartu (Kecil/Sedang/Besar)** → tinggi minimum baris 46/54/64 dp, ukuran tile ikon 30/36/42 dp, padding vertikal 5/8/11 dp.
- **Animasi Liquid Glass** → flag `highlight`: mematikan `InteractiveHighlight`, highlight `drawBackdrop`, dan deformasi tekan di semua permukaan kaca.
- **Animasi marquee lokasi** → flag `marquee`: `FadingMarqueeText` diam (terpotong di batas kontainer) saat mati.
- **Performa** → membuka halaman Performa.

### Umum (`SettingsGeneralPage`)
- **Tanggal ikut zona ponsel** → label Hijriah di Beranda memakai `ZoneId.systemDefault()` (atau zona lokasi bila mati); jadwal sholat tetap memakai zona lokasi.
- **Tampilkan Imsak & Dhuha** → field sama dengan Tampilan (satu sumber kebenaran).
- **Format jam / Standar waktu** → sudah fungsional sejak Fase 1A.
- **Pengingat sebelum adzan + Jarak pengingat** → `PrayerAlarmScheduler` menjadwalkan alarm tambahan (request code terpisah) N menit sebelum Subuh–Isya (bukan Imsak) untuk waktu yang notifikasinya aktif; `PrayerAlarmReceiver` menampilkan notifikasi "Sebentar lagi <waktu>" dengan mode suara/getar/senyap yang sama; perubahan memicu `rescheduleAll()`.
- **Letak bacaan yang ditambahkan** → `MajelisEditorScreen(insertAtTop = …)` menambahkan bacaan baru di awal atau akhir daftar.
- **Buka panduan & FAQ** → halaman `SettingsHelpPage` berisi 7 bagian nyata (lokasi, waktu sholat, solusi notifikasi, pengingat pra-adzan, Buku Sholawat & majelis, cadangan, hemat performa).

### Performa (`SettingsPerformancePage` + `SettingsBenchmark.kt`)
- **Mode performa** → popover Otomatis/Hemat/Seimbang/Maksimal/Kustom; `Auto` menampilkan hasil resolusi (mis. "Otomatis · Seimbang") dan jumlah efek aktif x/9.
- **Rincian** → 8 switch (`Blur`, `Lens`, `Chromatic`, `Highlight`, `Tab`, `Marquee`, `Haptic`, `Preload`) + **Kualitas render** (Normal/Hemat); switch hanya aktif pada mode Kustom.
  - Flag efek disalurkan lewat `LocalDiqotEffects` (`DiqotEffects`) dan dibaca `DiqotGlassSurface`, `LiquidTabs`, `StaticTabs`, `DiqotSwitch`, `DiqotSlider`, `HomeHero` (badge), `HomeTrackerCard`, `SettingsPopover`, serta `FadingMarqueeText` dan haptic.
  - `renderQuality = Hemat` → `rich = false`: melewati `vibrancy()` di seluruh `drawBackdrop` dan melewati bayangan kaca pada `DiqotGlassSurface`.
  - `preload` → paket konten Majmuk dimuat sejak aplikasi dibuka; jika mati, dimuat saat tab Majmuk / Pengaturan / Majelis dibuka.
- **Tes ponsel** → dialog mengukur interval frame nyata via `withFrameNanos` selama 2 detik, menghitung fps rata-rata & persentase frame tersendat (>2× median), merekomendasikan Maksimal (≥55 fps & jendela ≤10%), Seimbang (≥38 fps), atau Hemat; tombol "Terapkan mode …" menyimpan mode + `lastBenchmarkFps/Summary/AtMs` yang tampil di subjudul.

### Data (`SettingsDataPage`)
- **Penyimpanan** → dihitung nyata: ukuran APK (`sourceDir`), aset paket konten, data lokal (`filesDir` + `shared_prefs`), dan cache; total + legenda + ruang kosong via `StatFs`.
- **Paket Konten Majmuk** → membuka `SettingsMajmukPackPage`: switch **Perbarui otomatis**, tombol **Cek pembaruan semua paket**, daftar 5 paket kategori (Sholawat Lengkap baseline + Kitab Maulid, Mahallul Qiyam, Rotib, Yasin & Tahlil) dengan status versi/jumlah bacaan, progress, tombol Unduh/Perbarui/Hapus (atau Kembalikan untuk baseline), total bacaan terpasang, dan tautan ke halaman Sumber data. Detail: `docs/product/majmuk-content-packs.md`.
- **Bersihkan cache aplikasi** → menghapus isi `cacheDir` sungguhan dan menampilkan jumlah yang dibersihkan.
- **Cadangan** → tiga aksi SAF:
  - *Simpan cadangan ke file* → `CreateDocument("application/json")` dengan nama `diqot-cadangan-YYYYMMDD.json`; isi JSON memuat seluruh pengaturan + data Buku Sholawat (favorit, bookmark, riwayat, preferensi baca, majelis).
  - *Pulihkan dari file* → `OpenDocument`, validasi `app == "diqot"` dan `format == 1`, menulis ulang pengaturan + data Buku Sholawat lewat `replaceUserState`, lalu menjadwalkan ulang alarm.
  - *Impor pengaturan saja* → alur sama tetapi hanya mengganti pengaturan.
- **Riwayat** → switch `saveReadingHistory` menggerbangi `recordOpened` di Reader; **Hapus riwayat bacaan…** memakai dialog konfirmasi lalu `SholawatRepository.clearHistory()`.

### Hub, Info, dan halaman baru
- Hub: tombol **Cadangkan data lokal** memicu alur cadangan yang sama; **Buku Sholawat Nusantara → Detail** membuka detail paket; **Hisab & Kalender → Info** membuka halaman Sumber data; **Info diqot** menampilkan versi nyata dari `PackageManager` (versionName dinaikkan ke `0.2.0-poc` agar konsisten).
- `SettingsInfoPages.kt`: `SettingsHelpPage`, `SettingsSourcesPage`, `SettingsPrivacyPage`, `SettingsPackagePage`, `SettingsLicensesPage`.
- Lisensi: sumber tunggal di `licenses/` root (`plus-jakarta-sans-OFL.txt`, `amiri-OFL.txt`, `scheherazade-new-OFL.txt`, `MovingIcons-LICENSE.txt`, `Lucide-LICENSE.txt`, `IconOven-NOTICE.txt`, `AndroidLiquidGlass-Backdrop-APACHE-2.0.txt`, `AndroidLiquidGlass-Backdrop-NOTICE.txt`, `Kyant0-Shapes-APACHE-2.0.txt`, `Kyant0-Shapes-NOTICE.txt`), dibundel ke assets modul `:feature:settings` lewat `sourceSets["main"].assets.srcDir("../../../licenses")`; ditekan → bottom sheet berisi teks lengkap.

---

## 4. Kontrol yang dihapus (tidak punya backend nyata)

Bahasa menu (hanya Indonesia), Gerak layar, Widget layar utama (disabled), Lipat saat menggulir, Ikon (gaya ikon), Penanggalan Hijriah lain, Kabar pembaruan paket, Unduh audio adzan, Lihat/Simpan/Batas cache jadwal, Batas gambar, Hapus cache jadwal, Kosongkan cache gambar, Hapus audio unduhan, Simpan pencarian, dan baris "Gerak layar"/"Lipat saat menggulir". Catatan tentang suara alarm sistem dipertahankan sebagai informasi faktual (bukan kontrol).

---

## 5. File utama yang berubah

- `core/preferences`: `SettingsExtra.kt` (baru), `SettingsModels.kt`, `SettingsRepository.kt`.
- `core/designsystem`: `components/Effects.kt` (baru), `Interactions.kt`, `LensGlass.kt`, `BottomNav.kt`, `BottomNavParts.kt`, `LiquidToggle.kt`, `LiquidSlider.kt`.
- `core/sholawat`: `SholawatRepository.kt` (`clearHistory`, `replaceUserState`).
- `platform/alarm`: `PrayerAlarmScheduler.kt`, `PrayerAlarmReceiver.kt` (pengingat pra-adzan).
- `feature/home`: `HomeScreen.kt`, `HomeHero.kt`, `HomeComponents.kt`, `HomeTrackerCard.kt`, `HomeMarquee.kt`.
- `feature/sholawat`: `MajelisEditorScreen.kt` (`insertAtTop`).
- `feature/settings`: `SettingsScreen.kt`, `SettingsHubPage.kt`, `SettingsAppearancePage.kt`, `SettingsAppearanceParts.kt`, `SettingsGeneralPage.kt`, `SettingsPerformancePage.kt`, `SettingsBenchmark.kt` (baru), `SettingsDataPage.kt`, `SettingsAboutPage.kt`, `SettingsInfoPages.kt` (baru), `SettingsPopover.kt`, `SettingsUiState.kt`, `SettingsDiagnosticsSection.kt`, `SettingsNotificationsSection.kt`, `build.gradle.kts` (+`:core:sholawat`).
- `app`: `DiqotApp.kt`, `MainActivity.kt`, `BackupCodec.kt` (baru), `build.gradle.kts` (versionName `0.2.0-poc`).
- Aset lisensi: sumber tunggal di `licenses/` root, dibundel ke assets `:feature:settings` lewat Gradle (lihat `docs/product/code-audit-phase-1.md`).

Semua file UI tetap < 500 baris (per 21 Des 2026 terbesar `ReaderScreen.kt` & `QiblaScreen.kt` 461, `HomeComponents.kt` 459; `DiqotApp.kt` 424).

---

## 6. Bukti build & uji

- `:app:assembleDebug` sukses — APK final `22.888.424` byte (21 Des 2026 13:24).
- Uji runtime emulator `Medium_Phone_API_36.1` (x86_64 API 36, headless SwiftShader, `wm size 540x1200`, `wm density 210`):
  - **Tema:** Tampilan → Tema → Gelap langsung mengubah seluruh UI ke tema gelap; DataStore mencatat `appearance_theme_mode = Dark`; status bar mengikuti.
  - **Hero/Gauge/Backdrop:** ubah ke Ringkas + Lingkaran penuh + Warna polos → Beranda menampilkan hero lebih pendek, cincin gauge penuh di sekitar jam, latar hijau polos (screenshot `09-home-dark-custom`).
  - **Performa:** halaman menampilkan `OTOMATIS · Seimbang 6/9` (resolusi tier emulator), Tes ponsel menghasilkan "Rata-rata 31 fps dengan 14% frame tersendat. Rekomendasi: mode Hemat", tombol Terapkan menyimpan `performance_mode = Low` + `lastBenchmarkSummary`; pilih Kustom menyalin efek efektif (renderQuality Low) dan switch Kaca buram berhasil diubah (nilai `performance_fx_blur` tersimpan).
  - **Umum:** toggle Pengingat sebelum adzan menampilkan baris Jarak pengingat 10 menit dan memicu reschedule alarm.
  - **Data:** penyimpanan nyata tampil (21,5 MB aplikasi · 15 KB paket konten · 2 KB data lokal · 0 B cache), Hapus riwayat menampilkan dialog konfirmasi dan toast "Riwayat bacaan dihapus."
  - **Cadangan:** Simpan cadangan ke file → DocumentsUI → file `diqot-cadangan-20261221.json` (2.191 byte) berisi JSON lengkap; setelah Tema diubah ke Terang, Pulihkan dari file mengembalikan `themeMode = Dark`, `heroStyle = Compact`, `gaugeStyle = Full`, `performance_mode = Custom` sesuai cadangan.
  - Tidak ada `FATAL EXCEPTION` selama alur tersebut.
- Catatan lingkungan: emulator di host 7,7 GB sering ANR `Input dispatching timed out … FocusEvent(hasFocus=true)` pada peluncuran berikutnya karena software rendering (bukan exception aplikasi; sudah terjadi sejak Iterasi 2). Sesi emulator kedua tidak stabil sehingga verifikasi visual build final untuk dua perubahan kecil terakhir (`rich`/renderQuality Hemat + pemuatan katalog saat Pengaturan/Majelis dibuka) belum diulang; keduanya terkompilasi dan build APK sukses. HP fisik tidak terhubung lewat adb saat pengerjaan.

---

## 7. Batasan & yang belum diuji

- Notifikasi pengingat pra-adzan belum diuji benar-benar berbunyi pada waktu terjadwal (alarm memakai jalur yang sama dengan Phase 1C); perlu diuji di perangkat fisik bersama alarm exact.
- Restore cadangan yang diuji di emulator hanya bagian pengaturan (data Buku Sholawat pada sesi uji kosong); decode/encode favorit/bookmark/majelis sudah diimplementasikan tetapi belum diuji dengan data terisi.
- Suara "adzan" masih bunyi alarm sistem (belum ada aset berlisensi).
- Pilihan "Ikuti sistem" belum diuji berpindah saat tema sistem berubah di tengah jalan (dihitung ulang lewat `isSystemInDarkTheme()`).
- Kalender Hijriah lain, bahasa lain, widget, audio, dan cache gambar/jadwal tetap tidak tersedia (kontrolnya dihapus, bukan disembunyikan).
