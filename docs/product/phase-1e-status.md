# Status Fase 1E: Buku Sholawat Reader v1

**Tanggal:** 19 Desember 2026  
**Status:** reader v1 berfungsi end-to-end (katalog, pencarian, reader, bookmark/favorit/riwayat, auto-scroll, layar penuh, mode majelis, offline). Paket konten masih **edisi awal draf** (8 bacaan, belum direview ahli); teks lengkap karya besar belum dibundel.

---

## 1. Yang sudah selesai

### Rust core

- **`domain`**: tipe `SholawatCategory`, `VerificationStatus`, `SholawatPackage`, `SholawatReading`, `SholawatSection`, `SholawatPassage`, dan varian error `CoreError::InvalidContent`.
- **`sholawat-engine`**:
  - Parser JSON paket konten v1 dengan `deny_unknown_fields`.
  - Validasi ketat: metadata wajib, `id` slug unik, kategori/status dikenal, bagian dan potongan tidak kosong, semua field teks wajib terisi.
  - Normalisasi Latin (lowercase, tanda baca, diakritik, sinonim Nusantara) dan Arab (buang harakat/tatweel, samakan alef/ya/ta marbutah).
  - Pencarian berperingkat (judul, tag, penulis, ringkasan, judul bagian, transliterasi, terjemahan, korpus Arab), filter kategori, lookup per id, dan ambil bacaan sesuai urutan id (untuk daftar majelis).
  - **9 unit test** termasuk validasi paket asli dan query Latin/Arab.
- **`bindings`**: objek UniFFI `SholawatLibrary` (stateful, parse sekali) dengan `packageInfo`, `readings(category?)`, `search(query)`, `readingsByIds(ids)`, `reading(id)`; DTO `SholawatPackageInfo`, `SholawatReadingSummary`, `SholawatReadingDetail`, `SholawatSection`, `SholawatPassage`; error `InvalidContent`. **2 test tambahan** (total bindings 5 test).

### Paket konten

- Sumber tunggal: `content/sholawat/buku-sholawat-id-v1.json` (`schemaVersion: 1`, `packageVersion: 0.1.0-draft`).
- Dibundel ke APK lewat `sourceSets` modul `:feature:sholawat` dan diverifikasi ada di `assets/sholawat/buku-sholawat-id-v1.json`.
- **8 bacaan, 11 potongan, 5 kategori**:
  - Harian: Sholawat Ibrahimiyah, Tibbil Qulub, Nariyah, Munjiyat.
  - Pilihan: Sholawat Fatih.
  - Qasidah: Qasidah Burdah (potongan pembuka 3 bait).
  - Maulid: Simtudduror (1 baris pembuka).
  - Majelis: Ya Nabi Salam Alaika (2 bait hadrah).
- Semua bacaan berstatus `draft`; setiap bacaan membawa `author`, `source`, `attribution`, `license`, dan `tags`.
- Skema, alur impor, dan alur review didokumentasikan di [`sholawat-content-pipeline.md`](sholawat-content-pipeline.md).

### Android `:core:sholawat`

- `SholawatNativeBridge` di `:core:nativebridge` (wrapper UniFFI, tanpa import `uniffi.*` di fitur/UI).
- `SholawatRepository`:
  - Memuat dan meng-cache katalog dari assets melalui Rust core (`SholawatNativeBridge.open`).
  - DataStore `far_fajr_sholawat`: favorit, bookmark (posisi potongan + cuplikan), riwayat (maks 20), preferensi baca, daftar majelis (maks 20).
  - Codec JSON toleran data rusak (`SholawatUserDataCodec`).

### Android `:feature:sholawat`

- **Katalog**:
  - Header editorial "Buku Sholawat", pencarian judul/penggalan bacaan, chip kategori (Semua, Maulid, Qasidah, Majelis, Harian, Pilihan, Favorit).
  - Kartu "Lanjut membaca" + sheet riwayat baca; kartu bacaan dengan judul Arab, kategori, status draf, penanda favorit.
  - Empty state berbeda untuk pencarian kosong, favorit kosong, kategori kosong, dan katalog kosong.
  - Catatan kurasi + sheet "Sumber & atribusi" (metadata paket, status draf, lisensi font Amiri).
- **Reader**:
  - Toolbar minimal: kembali, judul/subjudul, favorit, bookmark, layar penuh.
  - Teks Arab RTL dengan font **Amiri** (dibundel, OFL), Latin, dan terjemahan; pemisah halus.
  - Mode tampilan: Lengkap, Arab + Latin, Arab saja.
  - Slider ukuran huruf Arab 22–48 sp dan Latin/arti 14–24 sp, line-height proporsional; preferensi tersimpan otomatis.
  - Auto-scroll halus per frame, kecepatan 0.5x–3.0x, sentuhan apa pun menjeda, slider kecepatan muncul saat aktif.
  - Layar penuh imersif (system bars disembunyikan), tetap bisa auto-scroll; sentuhan memunculkan tombol "Keluar layar penuh"; Back keluar dari layar penuh lebih dulu.
  - Opsi "Layar tetap menyala" (`FLAG_KEEP_SCREEN_ON`).
  - Sheet bookmark: simpan posisi saat ini, daftar bookmark dengan cuplikan, buka bookmark, hapus; bilah "Bookmark · Buka" di atas konten.
  - Kartu "Sumber & atribusi" di akhir bacaan: penyusun, sumber, atribusi, lisensi, status, peringatan draf, metadata paket.
- **Mode majelis**:
  - Daftar majelis: buat, mulai, ubah, hapus (dengan dialog konfirmasi).
  - Editor: nama (maks 40 karakter), pilih bacaan, atur urutan naik/turun, hapus item, validasi input.
  - Reader majelis: teks minimum lebih besar (Arab 34 sp, Latin 18 sp), tombol sebelumnya/berikutnya, indikator posisi `n/total`, judul daftar di subjudul toolbar.
- **Beranda**: kartu shortcut "Buku Sholawat" yang membuka katalog.

### Design system & lisensi

- Font **Amiri Regular** dibundel di `:core:designsystem` (`res/font/amiri_regular.ttf`), diekspos lewat `FarFajrTheme.fonts.arabicReading`; lisensi di `docs/licenses/Amiri-OFL.txt`.
- Tidak ada warna/font utama yang di-hardcode di layar sholawat; semua memakai token `FarFajrTheme`/`FarFajrPalette`/`FarFajrSpacing`/`FarFajrRadius`.
- Ikon garis custom far-fajr (24 grid, stroke 1.8, ujung rounded) dibuat lokal di `SholawatIcons.kt`; tidak menambah pustaka ikon eksternal.

---

## 2. Bukti build & test

- `cargo test --workspace`: **25 test lulus** (11 prayer-engine, 9 sholawat-engine, 5 bindings), 0 gagal.
- `scripts/generate-uniffi-bindings.ps1`: sukses, binding Kotlin memuat `SholawatLibrary` dan `FarFajrException.InvalidContent`.
- `scripts/build-rust-android.ps1`: sukses untuk `arm64-v8a`, `armeabi-v7a`, `x86_64`.
- `:app:assembleDebug`: sukses. APK debug memuat `assets/sholawat/buku-sholawat-id-v1.json`, `res/font/amiri_regular.ttf`, dan 3 `libfar_fajr_core.so`.

---

## 3. Bukti runtime (emulator x86_64 API 36, 19 Des 2026)

Alur yang diuji langsung lewat interaksi UI dan dump `uiautomator`:

| Alur | Hasil |
|---|---|
| Beranda (terang & gelap) | Kartu "Buku Sholawat" tampil; ketuk membuka katalog. |
| Katalog | 8 bacaan, 5 kategori, status "Draf, belum direview"; mode gelap dan terang dirender benar. |
| Pencarian | Ketik `tibbil` (via input bertahap karena emulator lambat) menghasilkan 1 bacaan Sholawat Tibbil Qulub; query salah (`ttii`) menampilkan empty state "Belum ada yang cocok" dan tombol "Hapus pencarian". |
| Filter chip | Pilihan menampilkan Sholawat Fatih; Favorit menampilkan 1 bacaan (Tibbil Qulub) setelah difavoritkan. |
| Reader | Teks Arab Amiri, Latin, terjemahan, dan kartu sumber tampil; 39 sp terlihat jelas. |
| Preferensi tampilan | Mode diubah ke "Arab + Latin", ukuran Arab ke 39 sp, "Layar tetap menyala" aktif; setelah force-stop + reinstall APK, mode dan ukuran tetap tersimpan (terjemahan tidak tampil, tinggi teks Arab membesar). |
| Favorit | Bintang di toolbar mengisi; chip Favorit menampilkan bacaan; tetap tersimpan setelah restart. |
| Bookmark | Simpan posisi menampilkan "Tersimpan (1)" dengan cuplikan; bilah "Bookmark · Bacaan · potongan 1" + tombol "Buka" muncul di reader; bertahan setelah restart. |
| Auto-scroll | Tombol putar menggulir konten ke bawah, baris "Kecepatan 1.0x" muncul; sentuhan pada teks menjeda (ikon kembali ke Play, baris kecepatan hilang). |
| Layar penuh | Toolbar, kontrol, dan system bars tersembunyi; tap memunculkan pill "Keluar layar penuh"; tap pill keluar dari layar penuh; tombol Back juga keluar dari layar penuh lebih dulu. |
| Riwayat | Sheet "Riwayat baca" menampilkan bacaan terakhir dan waktu relatif. |
| Majelis | Buat daftar "Rutinan malam Jumat", tambah Fatih lalu Burdah, naikkan Burdah (urutan tersimpan), simpan, "Mulai" membuka reader majelis 1/2 (Burdah) lalu tombol berikutnya ke 2/2 (Fatih), Back kembali ke daftar lalu katalog; hapus daftar lewat editor menampilkan dialog konfirmasi dan kembali ke empty state. |
| Persistensi | Setelah `am force-stop` dan `adb install -r`, "Lanjut membaca" menunjuk bacaan terakhir, favorit, bookmark, preferensi baca, dan daftar majelis tetap ada. |
| Stabilitas | Tidak ada `FATAL EXCEPTION` aplikasi di logcat. Emulator sesekali mengalami ANR sistem (SystemUI/launcher) karena RAM host penuh; setelah emulator dijalankan ulang bersih semua alur lolos. |

Screenshot bukti:

- `docs/design/preview/home-fase1e-sholawat.png`
- `docs/design/preview/catalog-fase1e-light.png`
- `docs/design/preview/catalog-fase1e-dark.png`
- `docs/design/preview/reader-fase1e-light.png`
- `docs/design/preview/reader-fase1e-display-sheet.png`
- `docs/design/preview/reader-fase1e-bookmarks.png`
- `docs/design/preview/majelis-fase1e-list.png`
- `docs/design/preview/majelis-fase1e-reader.png`

---

## 4. Batasan & yang belum selesai

- **Konten:** edisi awal hanya 8 bacaan draf. Teks lengkap Burdah, Diba, Barzanji, Simtudduror, Qasidah Mudhariyah, dan bacaan majelis lain belum dibundel. Semua teks, transliterasi, dan terjemahan perlu direview ahli sebelum rilis.
- **Font:** Amiri sudah dibundel; Plus Jakarta Sans (Latin) dan Noto Naskh Arabic (UI Arab) masih fallback sistem.
- **Tema:** reader dan katalog mengikuti tema sistem; toggle tema di dalam aplikasi masuk Fase 1G.
- **Bookmark:** satu bacaan bisa punya beberapa bookmark di potongan berbeda (maks total 60); membuka reader tidak otomatis melompat, pengguna menekan tombol "Buka" di bilah bookmark.
- **Majelis:** data model mendukung banyak daftar; pengujian runtime mencakup satu siklus daftar penuh (buat, tambah, urutkan, simpan, mulai, navigasi, hapus). Penggantian nama daftar dari editor belum diuji ulang terpisah setelah menghapus daftar uji.
- **Pencarian Latin:** bergantung pada padanan sinonim di engine; variasi transliterasi yang tidak ada di kelompok sinonim bisa tidak cocok.
- **Audio sholawat, widget, backup/restore** belum ada.
- **Emulator:** ANR sistem akibat host RAM rendah sempat mengganggu; belum diuji pada perangkat fisik.

---

## 5. Berikutnya

1. Kurasi dan review konten: mulai dari bacaan harian, lalu potongan/teks lengkap karya besar; catat di log review dan naikkan status hanya setelah review nyata.
2. Lanjut fitur MVP: kalender Hijriyah + pasaran, lalu arah kiblat (atau siapkan audio adzan bila aset berlisensi tersedia).
3. Bundling Plus Jakarta Sans + Noto Naskh Arabic dan toggle tema di Pengaturan (Fase 1G).
4. Uji reader di perangkat fisik (font scale besar, layar kecil, TalkBack).
