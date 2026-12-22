# Layout Bait Sholawat (Arab) — Adaptif & Bertingkat

**Status:** Tahap A + B selesai (22 Des 2026) — parser bait + layout adaptif Arab + preferensi tampilan.  
**Lingkup:** khusus teks **Arab** (bait qasidah/kitab). Layout untuk sholawat berbahasa Latin dan kashida otomatis ditunda ke tahap berikutnya.

## Latar belakang

Teks sholawat di far-fajr terdiri dari beberapa bentuk:

- **Bacaan biasa / salawat utuh** (Ibrahimiyah, Tibbil Qulub, Nariyah, Munjiyat, Fatih): satu paragraf Arab panjang tanpa pemisah bait → tetap single-column rata kanan seperti sebelumnya.
- **Qasidah / lirik bait** (Burdah, Simtudduror, Ya Nabi Salam Alaika): satu passage berisi dua hemistich yang dipisahkan ornamen `۞` (U+06DE) — shadr (hemistich kanan) dan ajuz (hemistich kiri).
- **Konten berbahasa Latin** (jenis Lokal/Suluk): layout khusus ditunda; tetap alur yang ada.

Memaksa dua kolom di layar HP sempit atau saat font diperbesar membuat kata terpotong/berantakan; `TextAlign.Justify` pada Arab hanya melebarkan spasi antar-kata (bukan kashida) sehingga tidak dipakai untuk bait.

## Yang dikerjakan

### 1. Parser bait (`core:sholawat`, `SholawatBait.kt`)

- `data class SholawatBaitLine(shadr, ajuz)` + `isPaired`.
- `splitArabicHemistichs(raw): List<SholawatBaitLine>`:
  - memecah teks per baris baru lalu per pemisah hemistich: `۞` (U+06DE, format draf saat ini), `*`, atau `|`;
  - spasi berlebih di-trim; jika ada lebih dari dua bagian, sisanya digabung ke `ajuz`;
  - baris tanpa pemisah di dalam passage yang memiliki bait dipertahankan sebagai baris tunggal (`ajuz` kosong);
  - teks prosa tanpa pemisah (atau pemisah yang tidak membentuk dua sisi) mengembalikan daftar kosong → dirender seperti biasa;
  - konten/format JSON tidak berubah; parser hanya saat tampilan.
- Tes: `SholawatBaitTest` (5 tes) — pemisah `۞`, `*`, `|`, multi-baris + baris tunggal, prosa tanpa pemisah, pemisah tanpa dua sisi.

### 2. Layout bait adaptif (`feature:sholawat`, `ReaderBait.kt`)

`ReaderBaitBlock` menggantikan render satu blok teks Arab ketika passage terdeteksi sebagai bait:

- **Bertingkat (stacked)** — shadr rata kanan, ajuz tepat di bawahnya rata kiri; jarak antar-hemistich 2 dp, antar-bait 12 dp. Dipakai di layar HP portrait dan saat font besar.
- **Dua kolom** — `Row` dengan `LocalLayoutDirection = Rtl` sehingga shadr di kolom kanan dan ajuz di kolom kiri, masing-masing `weight(1f)` + jarak 16 dp; shadr rata kanan, ajuz rata kiri.
- **Otomatis (default)** — dua kolom hanya jika lebar konten ≥ 560 dp **dan** semua hemistich berpasangan muat dalam satu baris di lebar setengah kolom (diukur `TextMeasurer` dengan `softWrap = false`, mengikuti font, ukuran sp, bold, dan font scale perangkat). Jika tidak memenuhi → bertingkat. Di HP portrait otomatis bertingkat; di landscape/tablet lebar berpotensi dua kolom.
- Baris tunggal (tanpa ajuz) selalu satu kolom rata kanan; Latin dan terjemahan tetap di bawah blok Arab dengan jarak yang sama seperti sebelumnya.

### 3. Preferensi tampilan (`ReaderPreferences.baitLayout`)

- Enum `BaitLayout`: `Auto` (default), `TwoColumn`, `Stacked` + label & deskripsi.
- Tersimpan di DataStore (`reader_bait_layout`), ikut codec cadangan (`baitLayout`), dan default `Auto` untuk data lama.
- Kontrol baru di sheet **Tampilan bacaan** (`ReaderSheets.kt`): overline `Susunan bait` + segmented pill `Otomatis · Dua kolom · Bertingkat` + deskripsi. Opsi `Dua kolom`/`Bertingkat` bisa dipilih manual untuk mengalahkan deteksi otomatis.

### 4. Integrasi reader

- `ReaderScreen` meneruskan `prefs.baitLayout` ke `PassageBlock`.
- `PassageBlock` (`ReaderContent.kt`): memilih `ReaderBaitBlock` bila `splitArabicHemistichs` menghasilkan bait; selain itu tetap `Text` Arab rata kanan. Aturan field kosong & mode tampilan (Lengkap / Arab + Latin / Arab saja) tidak berubah.

## Yang ditunda / belum

- **Kashida otomatis** (`\u0640`) untuk meratakan dua kolom: hanya relevan di baris tunggal dua kolom; butuh aturan huruf sambung, skip ligatur/lam-alif, hati-hati harakat, cache ukur, dan toggle terpisah. Belum dikerjakan.
- **Layout konten Latin** (lirik Lokal/Suluk, bait Latin): ditunda sesuai arahan.
- **Font kedua** (mis. Scheherazade New, OFL): belum ditambahkan; selector font tetap muncul otomatis bila varian enum > 1.

## Verifikasi

- Unit test: `SholawatBaitTest` (5) + update `SholawatUserDataCodecTest` (`baitLayout` encode/decode & default lama) → suite JVM **88 tes lulus di 15 kelas**; Rust tetap 41 tes.
- `scripts/verify.ps1` lulus (Rust fmt/clippy/test + Android unit test + `assembleDebug`).

### Verifikasi di HP fisik (22 Des 2026)

Diuji pada Xiaomi 2602DPT53G (Android 17) dengan APK debug terpasang `install -r`:
- **Qasidah Burdah** (3 bait) dan **Simtudduror** tampil terpisah shadr/ajuz; simbol pemisah `۞` tidak muncul lagi.
- **Portrait + Otomatis**: bertingkat — shadr rata kanan, ajuz di bawahnya rata kiri, rapi tanpa kata terpotong (diuji pada font 31 sp).
- **Landscape + Otomatis**: otomatis menjadi dua kolom RTL — shadr di kolom kanan, ajuz di kolom kiri, tiap hemistich muat satu baris.
- **Sheet Tampilan bacaan**: seksi `Susunan bait` tampil (`Otomatis · Dua kolom · Bertingkat`) beserta deskripsi; memilih `Dua kolom` manual di portrait menampilkan dua kolom sejajar (kata membungkus di dalam kolomnya masing-masing).
- Preferensi `Susunan bait` dikembalikan ke `Otomatis` setelah uji; tidak ada `FATAL EXCEPTION` di logcat.
- Catatan: teks prosa/salawat utuh (tanpa pemisah) tidak berubah dan tetap satu kolom.
