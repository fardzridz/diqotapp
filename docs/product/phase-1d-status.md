# Status Fase 1D — Kalender Hijriah, Masehi, Pasaran Jawa & Hari Besar

**Tanggal:** 21 Desember 2026  
**Lingkup:** `calendar-engine` (Rust), binding UniFFI, wrapper `CalendarNativeBridge`, fitur `:feature:calendar`, integrasi Beranda.

---

## 1. Ringkasan

Fase 1D menghadirkan kalender bulanan Hijriah (Umm al-Qura) dan Masehi lengkap dengan pasaran Jawa, weton, dan hari besar/peringatan Islam. Semua logika kalender berada di Rust core dan diuji unit; UI hanya memformat dan menampilkan data dari core.

---

## 2. Rust core: `calendar-engine`

File: `rust-core/crates/calendar-engine/src/lib.rs` + `umalqura_data.rs` (data) + tests di `lib.rs`.

### Data Umm al-Qura
- Tabel bulan Umm al-Qura **tahun 1300–1600 H** (301 tahun) disimpan sebagai `[u16; 301]`; bit ke-(bulan−1) = 1 berarti bulan 30 hari, 0 berarti 29 hari.
- Rentang yang didukung: **1 Muharram 1300 H = 12 November 1882** (JDN 2.408.762) sampai **30 Dzulhijjah 1600 H = 25 November 2174** (JDN 2.515.426); total 106.665 hari.
- Data dicocokkan dengan kronologi Umm al-Qura pada JDK/Android (`java.time HijrahDate`), dan diverifikasi ulang lewat test referensi (mis. 21 Des 2026 = 12 Rajab 1448 H; 1 Ramadhan 1446 = 1 Mar 2025; 1 Syawal 1446 = 30 Mar 2025; 1 Muharram 1448 = 16 Jun 2026).
- Di luar rentang → `CoreError::InvalidDate` (dipetakan ke `FarFajrError::InvalidInput`).

### API utama
- `gregorian_to_jdn` / `jdn_to_gregorian` (algoritma Howard Hinnant, epoch JDN 2.440.588).
- `hijri_month_length`, `hijri_year_length`, `hijri_to_jdn`, `jdn_to_hijri`, `gregorian_to_hijri`, `hijri_to_gregorian`.
- `weekday_for_jdn` (Senin–Ahad), `pasaran_for_jdn`.
- `events_for_hijri_date`, `day_info(GregorianDate)` → `DayInfo { gregorian, hijri, weekday, pasaran, events }`.
- `build_month(mode, year, month, week_start)` → `MonthGrid { mode, year, month, leading_blanks, days }` untuk mode `Hijri`/`Gregorian`.

### Pasaran Jawa
- Siklus 5 hari: **Legi → Pahing → Pon → Wage → Kliwon**.
- Rumus: `JDN mod 5` → 0 Legi, 1 Pahing, 2 Pon, 3 Wage, 4 Kliwon.
- Jangkar: **17 Agustus 1945 = Jumat Legi** (JDN 2.431.685, mod 5 = 0). Contoh uji: 21 Des 2026 = Senin Pahing; 1 Januari 2000 = Sabtu Legi.

### Hari besar & peringatan (9 entri)
| Tanggal Hijriah | Judul | Jenis | Sumber |
|---|---|---|---|
| 1 Muharram | Tahun Baru Hijriah | Hari besar | Kalender Hijriah Umm al-Qura 1300–1600 H |
| 10 Muharram | Hari Asyura | Peringatan | Tradisi puasa Asyura (hadis sahih); tanggal Umm al-Qura |
| 12 Rabiul Awal | Maulid Nabi Muhammad SAW | Hari besar | Umm al-Qura; libur nasional Indonesia ditetapkan pemerintah |
| 27 Rajab | Isra Mikraj | Hari besar | Umm al-Qura; libur nasional Indonesia ditetapkan pemerintah |
| 1 Ramadhan | Awal Ramadhan | Peringatan | Umm al-Qura; penetapan di Indonesia mengikuti pemerintah & ormas |
| 17 Ramadhan | Nuzulul Qur'an | Peringatan | Umm al-Qura; peringatan keagamaan |
| 1 Syawal | Idul Fitri | Hari besar | Umm al-Qura; libur nasional Indonesia ditetapkan pemerintah |
| 9 Dzulhijjah | Puasa Arafah | Peringatan | Tradisi puasa Arafah (hadis); tanggal Umm al-Qura |
| 10 Dzulhijjah | Idul Adha | Hari besar | Umm al-Qura; libur nasional Indonesia ditetapkan pemerintah |

Catatan: aplikasi **tidak** mengklaim tanggal resmi pemerintah; teks sumber di UI menyatakan hal ini.

### Unit test (9 test, semua lulus)
Batas rentang, tanggal referensi Umm al-Qura, roundtrip harian 1440–1450 H (±4.000 hari), panjang bulan/tahun (1448 = 355 hari; Ramadhan 1448 = 29 hari; Sya'ban 1448 = 30 hari), penolakan tanggal tidak valid, hari & jangkar pasaran, hari besar per tanggal + terbawa di `DayInfo`, grid bulan Hijriah (Rajab 1448: mulai Kamis → 4 sel kosong, 30 hari, 27 Rajab = 5 Jan 2027 dengan event Isra Mikraj), grid Masehi (Desember 2026 mulai Selasa → 2 sel kosong, 31 hari; Februari 2028 = 29 hari; batas akhir 1600 H).

---

## 3. Binding UniFFI & wrapper Kotlin

- `bindings/Cargo.toml` menambah `far-fajr-calendar-engine`; `bindings/src/lib.rs` mengekspor:
  - Record: `CalendarGregorianDate`, `CalendarHijriDate`, `CalendarEvent`, `CalendarDayInfo`, `CalendarMonthGrid`.
  - Enum: `CalendarPasaran`, `CalendarWeekday`, `CalendarMonthMode`, `CalendarEventKind`.
  - Fungsi: `calendar_day_info`, `calendar_gregorian_to_hijri`, `calendar_hijri_to_gregorian`, `calendar_build_month`.
  - Test FFI: `exports_calendar_through_ffi_boundary` (bagian dari 6 test bindings).
- Binding Kotlin di-generate ulang via `scripts/generate-uniffi-bindings.ps1`; native library Android (`arm64-v8a`, `armeabi-v7a`, `x86_64`) dibangun ulang via `scripts/build-rust-android.ps1`.
- `core/nativebridge/.../CalendarNativeBridge.kt`: wrapper dengan tipe bersih (`CalendarGregorianDate`, `CalendarHijriDate`, `CalendarPasaran`, `CalendarWeekday`, `CalendarMonthMode`, `CalendarEvent`, `CalendarDayInfo`, `CalendarMonthGrid`) dan `InvalidCalendarDateException`.

---

## 4. UI: `feature:calendar`

Modul baru `android/feature/calendar` (didaftarkan di `settings.gradle.kts` dan `app/build.gradle.kts`), ditambah ikon `FarFajrIcons.Calendar`.

- **`CalendarScreen.kt`** (246 baris): overlay penuh dengan tombol kembali kaca, judul "Kalender", segmented **Hijriah | Masehi**, tombol **Hari ini**, kartu navigasi bulan (chevron kiri/kanan + judul + subjudul rentang), kartu grid, kartu detail tanggal, daftar hari besar bulan, dan catatan kaki sumber. Navigasi bulan divalidasi ke engine (tidak bisa keluar rentang 1300–1600 H). Perpindahan mode memakai bulan dari tanggal yang sedang dipilih; "Hari ini" kembali ke bulan & tanggal hari ini di mode aktif.
- **`CalendarComponents.kt`** (356 baris):
  - `CalendarMonthCard`: header Ahad–Sabtu (Jumat diaksen), grid 7 kolom tanpa border; sel = tanggal utama (Hijriah/Masehi), tanggal kalender lain, dan nama pasaran; hari ini = tile `primary` + teks `onPrimary`, tanggal terpilih = `accentSoft`, hari besar = titik aksen.
  - `CalendarDayDetailCard`: tanggal Hijriah (judul), hari + tanggal Masehi, tag **Weton <hari> <pasaran>**, serta tiap hari besar (judul, tag Hari besar/Peringatan, deskripsi, sumber).
  - `CalendarMonthEventsSection`: daftar hari besar/peringatan pada bulan tampilan; tiap baris dapat diketuk untuk memilih tanggal tersebut.
- **`CalendarFormat.kt`**: nama bulan Hijriah & Masehi Indonesia, format tanggal/rentang, `shiftMonth`, label jenis hari besar.
- **Integrasi Beranda**:
  - `HomeShortcutGrid`: ubin kedua baris pertama diganti dari "Cari Sholawat" menjadi **"Kalender"** (ikon kalender); baris kedua tetap Majelis & Pengaturan. Pencarian Sholawat tetap tersedia lewat tombol Cari bulat di bottom bar. Pratinjau di Pengaturan → Tampilan ikut diperbarui.
  - `HomeHero`: label tanggal Hijriah di bar atas kini dapat diketuk untuk membuka Kalender.
  - `HomeScreen.formatHijriDate`: memakai `CalendarNativeBridge.gregorianToHijri` (Rust core) sehingga tanggal di Beranda identik dengan Kalender; fallback ke `java.time` bila perlu.
  - `FarFajrApp`: overlay baru `AppOverlay.Calendar`; tanggal "hari ini" dihitung dari pengaturan **Tanggal ikut zona ponsel** (zona ponsel atau zona lokasi).
- **Teks info**: halaman Panduan & FAQ dan Sumber data di Pengaturan diperbarui menjelaskan Kalender, pasaran, dan sumber Umm al-Qura.

Semua file UI baru < 500 baris; `FarFajrApp.kt` tetap 497 baris dan `HomeHero.kt` dipadatkan kembali di bawah 500 baris.

---

## 5. Bukti build & uji

- `cargo test --workspace`: **35 test lulus** — 11 prayer-engine, 9 sholawat-engine, **9 calendar-engine**, **6 bindings**.
- `scripts/generate-uniffi-bindings.ps1` sukses; `scripts/build-rust-android.ps1` sukses untuk `arm64-v8a`, `armeabi-v7a`, `x86_64`.
- `:app:assembleDebug` sukses — APK `25.235.759` byte (21 Des 2026 14:26), berisi `lib/x86_64/libfar_fajr_core.so` terbaru.
- Uji runtime emulator `Medium_Phone_API_36.1` (x86_64 API 36, headless SwiftShader, `wm size 540x1200`, `wm density 210`, data aplikasi bersih):
  - Beranda: ubin **Kalender** tampil di baris pertama; bar atas menampilkan **12 Rajab 1448 H**.
  - Ketuk ubin Kalender → layar **Rajab 1448 H** dengan subjudul **10 Des 2026 – 8 Jan 2027**, header Ahad–Sabtu, sel 1 Rajab = 10 Des 2026 (Legi) sampai 30 Rajab = 8 Jan 2027; hari ini **12 Rajab 1448 H / 21 Des 2026 / Senin Pahing** disorot gelap; titik hari besar tampak pada 27 Rajab.
  - Ketuk 27 Rajab → kartu detail: **27 Rajab 1448 H**, **Selasa, 5 Januari 2027**, **Weton Selasa Pahing**, **Isra Mikraj** + tag "Hari besar" + deskripsi + sumber; daftar "Hari besar & peringatan" menampilkan Isra Mikraj pada 27 Rajab 1448 H · Selasa, 5 Januari 2027.
  - Chevron kanan → **Sya'ban 1448 H**.
  - Segmen **Masehi** → **Januari 2027** dengan subjudul **23 Rajab – 23 Sya'ban 1448 H**; sel menampilkan tanggal Masehi sebagai angka utama, tanggal Hijriah sebagai angka kecil, dan pasaran; 5 Januari tersorot lime dengan titik hari besar.
  - Tombol **Hari ini** di mode Masehi → **Desember 2026**, subjudul **21 Jumadil Akhir – 22 Rajab 1448 H**.
  - Tombol kembali → Beranda; mengetuk tanggal Hijriah di bar atas Beranda → Kalender terbuka.
  - Tidak ada `FATAL EXCEPTION` atau ANR selama alur uji tersebut.
- Catatan lingkungan: emulator di host 7,7 GB beberapa kali ANR `Input dispatching timed out … FocusEvent` saat peluncuran pertama setelah boot (software rendering; bukan exception aplikasi) dan perlu satu-dua kali percobaan ulang. HP fisik tidak terhubung lewat adb saat pengerjaan.

---

## 6. Batasan

- Hanya kalender **Umm al-Qura** (1300–1600 H); kalender takwim/rukyat atau hisab lain belum tersedia.
- Belum ada data **hari libur nasional Indonesia** per tahun; daftar hari besar berisi hari besar/peringatan Islam dengan tanggal Hijriah tetap.
- Tanggal resmi awal Ramadhan, Idul Fitri, dan Idul Adha di Indonesia dapat berbeda ±1 hari dari perkiraan Umm al-Qura dan mengikuti keputusan pemerintah; aplikasi menyatakan ini di UI.
- Pasaran Jawa memakai satu jangkar (17 Agustus 1945 = Jumat Legi) yang selaras dengan kalender Jawa umum; belum diuji terhadap tabel primbon/takwim cetak.
- Tampilan "hari ini" dihitung saat komposisi; bila aplikasi dibiarkan terbuka melewati tengah malam tanpa interaksi, tanggal hari ini baru diperbarui setelah ada perubahan state.
- Uji visual hanya di emulator (tema terang); tema gelap memakai token yang sama dan belum diambil tangkapan layarnya untuk layar Kalender.
