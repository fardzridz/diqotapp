# Layout Bait Sholawat (Arab) — Adaptif, Kashida & Font Kedua

**Status:** Tahap A–D selesai (22 Des 2026) — parser bait, layout adaptif Arab + ornamen pemisah `۞`, kashida otomatis opsional, dan font kedua Scheherazade New.  
**Lingkup:** khusus teks **Arab**. Layout untuk sholawat berbahasa Latin ditunda sesuai arahan.

## Latar belakang

Teks sholawat di diqot terdiri dari beberapa bentuk:

- **Bacaan biasa / salawat utuh** (Ibrahimiyah, Tibbil Qulub, Nariyah, Munjiyat, Fatih): teks prosa — seluruh Arab ditaruh di `shadr` tanpa `ajuz` → tetap single-column rata kanan.
- **Qasidah / lirik bait** (Burdah, Simtudduror, Ya Nabi Salam Alaika): satu bait dalam JSON skema v3 dengan dua hemistich eksplisit — `shadr` (kanan) dan `ajuz` (kiri). Ornamen `۞` dirender oleh UI sebagai penanda batas, bukan lagi disimpan di dalam teks.
- **Konten berbahasa Latin** (jenis Lokal/Suluk): layout khusus ditunda.

`TextAlign.Justify` pada Arab hanya melebarkan spasi antar-kata (bukan kashida) sehingga tidak dipakai untuk bait.

## Yang dikerjakan

### 1. Parser bait (`core:sholawat`, `SholawatBait.kt`)

- **Skema JSON v3:** bait sudah tersimpan eksplisit di `sections[].bait[]` dengan field `number`, `shadr`, `ajuz`, `latin`, `translation` — tidak ada pemisahan regex lagi saat render.
- `data class SholawatBaitLine(shadr, ajuz)` + `isPaired`.
- `fun SholawatBait.toBaitLines()`:
  - bait berpasangan (`shadr` dan `ajuz` sama-sama terisi) menjadi satu `SholawatBaitLine(shadr, ajuz)`;
  - prosa/salawat utuh atau baris tunggal (`ajuz` kosong) mengembalikan daftar kosong → dirender satu kolom rata kanan;
- Paket v2 lama yang masih memakai `passages[].arabic` dengan pemisah `۞`/`*`/`|` dipecah otomatis oleh **parser Rust** saat dibaca (kompatibilitas), lalu ditulis ulang sebagai v3 saat merge.
- Tes: `SholawatBaitTest` (2 tes).

### 2. Layout bait adaptif + ornamen pemisah (`feature:sholawat`, `ReaderBait.kt`)

`ReaderBaitBlock` merender bait qasidah:

- **Ornamen `۞` selalu tampil** sebagai penanda batas hemistich:
  - mode **bertingkat**: `۞` ditempel di **akhir baris shadr** (setelah teks shadr; karena RTL tampil di ujung kiri baris shadr), lalu ajuz di bawahnya rata kiri — tidak ada baris ornamen terpisah di tengah agar rapi dan hemat ruang;
  - mode **dua kolom**: kolom kanan shadr → `۞` di tengah celah → kolom kiri ajuz.
  - Ornamen memakai font Amiri (selalu tersedia glyph `۞`) dengan warna `textTertiary`, ukuran 0.68× teks Arab.
- **Bertingkat (stacked)** — dipakai di HP portrait/font besar; jarak antar-hemistich 2 dp, antar-bait 12 dp.
- **Dua kolom** — `Row` RTL: shadr `weight(1f)` + ornamen 24 dp + ajuz `weight(1f)`, gap 8 dp; shadr rata kanan, ajuz rata kiri.
- **Otomatis (default)** — dua kolom hanya jika lebar konten ≥ 560 dp **dan** semua hemistich berpasangan muat satu baris di lebar kolom (`TextMeasurer`, memperhitungkan ornamen, ukuran sp, bold, font scale); selain itu bertingkat.
- Baris tunggal (tanpa ajuz) satu kolom rata kanan; Latin/terjemahan tetap di bawah blok Arab.

### 3. Kashida otomatis opsional (`core:sholawat/SholawatKashida.kt` + `ReaderBait.kt`)

- `kashidaSlotOffsets(text)` menentukan posisi aman sisipan tatweel `ـ` (U+0640) setelah klaster huruf + harakatnya:
  - hanya antara huruf yang benar-benar menyambung (huruf dual-joining; huruf right-joining seperti `ا د ذ ر ز و ة ى` tidak ditarik ke huruf berikutnya);
  - tidak memecah ligatur lam-alif (`لا`);
  - tidak menyisipi kata yang memuat lafaz `الله` (termasuk `بالله`, `اللهم`).
- `applyKashida(text, slots, counts)` menyusun string tampilan; teks asli di model/pencarian/salinan/backup tidak berubah.
- `fitWithKashida` di UI: hanya aktif saat tampilan **dua kolom**, hemistich muat satu baris, dan lebar teks < lebar kolom. Tatweel disisipkan bergiliran (maks 3 per slot, total maks 18) sampai lebarnya mendekati lebar kolom tanpa melebihi (tidak memicu wrap); hasil di-cache per `(teks, style, lebar kolom)`.
- Preferensi `ReaderPreferences.kashida` (default **nonaktif**), tersimpan di DataStore (`reader_kashida`), ikut backup (`kashida`), toggle di sheet Tampilan bacaan: **`Rapikan kashida (dua kolom)`**.
- Tes: `SholawatKashidaTest` (6 tes).

### 4. Font kedua: Scheherazade New (`core:designsystem`, `core:sholawat`)

- `scheherazade_regular.ttf` + `scheherazade_bold.ttf` dibundel di `core/designsystem/res/font`, lisensi SIL OFL 1.1 di `licenses/scheherazade-new-OFL.txt`; halaman Info/Lisensi Pengaturan diperbarui.
- `ArabicReaderFont.ScheherazadeNew("Scheherazade New")` — sekarang enum punya 2 varian sehingga selector **Font Arab** (`Amiri · Scheherazade New`) otomatis muncul di sheet Tampilan bacaan. Default tetap Amiri.
- `DiqotFonts.arabicScheherazade` + `rememberReaderArabicFontFamily(prefs)` dipakai untuk teks bacaan dan judul Arab di header reader; ornamen `۞` tetap memakai Amiri.
- Preferensi font tersimpan di DataStore & cadangan (`arabicFont`).

### 5. Preferensi tampilan (`ReaderPreferences`)

Field baru yang ikut DataStore + codec cadangan:
- `baitLayout: BaitLayout` (`Auto` default, `TwoColumn`, `Stacked`) → key `reader_bait_layout`.
- `kashida: Boolean` (default `false`) → key `reader_kashida`.
- `arabicFont` sudah ada, kini punya varian `ScheherazadeNew`.

Kontrol di sheet **Tampilan bacaan**: `Susunan bait` + `Rapikan kashida (dua kolom)` + `Font Arab` (2 pilihan).

## Yang ditunda

- **Layout konten berbahasa Latin** (lirik Lokal/Suluk, bait Latin).
- Ornamen/pemisah khusus untuk konten Latin.

## Verifikasi

- Unit test: `SholawatBaitTest` (5) + `SholawatKashidaTest` (6) + update `SholawatUserDataCodecTest` (`baitLayout`, `kashida`, `ScheherazadeNew` roundtrip; default lama) → suite JVM **95 tes lulus di 16 kelas**; Rust tetap 41 tes.
- `scripts/verify.ps1` lulus (Rust fmt/clippy/test + Android unit test + `assembleDebug`).

### Verifikasi di HP fisik (22 Des 2026)

Diuji pada Xiaomi 2602DPT53G (Android 17) dengan APK debug `install -r`:
- **Qasidah Burdah** & **Simtudduror**:
  - Portrait + Otomatis → bertingkat; shadr rata kanan dengan ornamen `۞` di akhir barisnya, ajuz rata kiri di bawahnya (tanpa baris ornamen di tengah).
  - Landscape + Otomatis → dua kolom RTL dengan ornamen `۞` di tengah celah; tiap hemistich muat satu baris.
- Sheet Tampilan bacaan menampilkan `Susunan bait` + toggle `Rapikan kashida (dua kolom)` + selector `Font Arab` (`Amiri · Scheherazade New`) beserta deskripsi; memilih `Dua kolom` manual di portrait tetap berfungsi (teks membungkus dalam kolom).
- Uji preferensi dilakukan bergantian; pengaturan rotasi otomatis ponsel dikembalikan ke semula (`accelerometer_rotation=1`, `user_rotation=0`). Tidak ada `FATAL EXCEPTION` di logcat.
