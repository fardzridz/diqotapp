# Rencana Revamp Fitur Sholawat far-fajr

**Status:** Tahap 0–7 selesai — revamp Sholawat tuntas dan terverifikasi di HP fisik  
**Tanggal:** 22 Desember 2026  
**Sumber referensi:** analisis Majmuk Sholawat 1.0.5 di `../rea-majmukSholawat/Majmuk-Sholawat-REA-Report.md` (di luar repo) + diskusi produk.

Dokumen ini adalah **single source of truth** untuk revamp fitur Sholawat. Setiap tahap implementasi wajib mengacu ke sini dan memperbarui bagian **Status Tahap** di akhir dokumen.

---

## 1. Ringkasan keputusan

1. **Tab Sholawat jadi hub** dengan pilihan jenis bacaan: **Sholawat Lengkap (Teks Hadroh)**, **Kitab Maulid**, **Mahallul Qiyam**, **Rotib**, **Yasin & Tahlil**.
2. **Sholawat Lengkap** mengikuti halaman *Sholawat Lengkap / Teks Hadroh* Majmuk:
   - tab **Semua Sholawat** | **Kumpulan Kustom**;
   - cari judul/isi + tombol **Tag**;
   - chip jenis teks **Semua · Suluk · Arab · Lokal** (bukan Harian/Qasidah/Maulid/Majelis/Pilihan);
   - daftar bernomor, pensil aksi, badge jenis, bintang favorit;
   - FAB **+ Tambah Sholawat** (konten kustom pribadi).
3. **Favorit** pindah dari chip kategori ke tombol **★ Favorit** di header hub, membuka halaman Favorit lintas jenis dengan pencarian di favorit.
4. **Kumpulan Kustom** (setara "Majelis" lama) + **Catatan** pindah ke tab kedua di dalam Sholawat Lengkap.
5. **Reader** dirombak: antrean geser kiri/kanan + counter `n/total`, **Daftar Isi**, panel **Tampilan bacaan** (font Arab/Latin, bold Arab/Latin, layar penuh), **"Berikutnya untukmu"**, tetap kartu **Sumber & atribusi**.
6. **Auto-scroll dihapus total** (tombol play, slider kecepatan, preferensi, kode, tes, docs).
7. **Tag pribadi**, **alias judul**, **catatan pribadi**, **catatan kumpulan**, **salin daftar kumpulan**, **konten kustom** ditambahkan.
8. **Tidak menyalin data/konten Majmuk** (760 sholawat, 8 kitab, dll.). Konten tetap hasil kurasi far-fajr. Menu yang belum punya konten menampilkan empty state jujur.

---

## 2. Prinsip & batasan

- **Tanpa data Majmuk**: tidak ada teks, judul, kitab, tag bawaan, atau kumpulan contoh yang disalin.
- **Tanpa audio lokal**: Pustaka Suara, rekam mikrofon, pemutar audio, audio per sholawat, "Sholawat Lanjutan/Suluk next songs", mode pemutaran: **tidak diambil**.
- **Tanpa iklan / in-app update / rating Play Store / share aplikasi**.
- **Mode Malam ikut tema global** (`Settings → Tampilan`), tidak ada toggle tema kedua di reader.
- **Semua font dibundel + lisensi jelas**. Tidak ada unduhan font daring.
- **Konten terverifikasi tetap jujur**: label draf/terverifikasi dan kartu Sumber & atribusi tetap ada. Konten kustom diberi label **"Kustom, belum diverifikasi"**.
- **Larangan placeholder mati**: setiap kontrol harus berfungsi; fitur yang belum ada datanya memakai empty state yang menjelaskan.
- **Aturan kode far-fajr**: tanpa border, token desain saja (`FarFajrColors`, `FarFajrSpacing`, `FarFajrTheme`), file UI < 500 baris, fitur hanya bergantung ke `core/*`/`platform/*`, data pengguna di DataStore + codec backup.

---

## 3. Peta navigasi

```text
Tab Sholawat (HUB, root tab)
├─ header: [★ Favorit]  → overlay Favorit
├─ cari global (semua jenis)
├─ "Lanjut membaca" + sheet Riwayat
├─ menu jenis:
│   ├─ Sholawat Lengkap  → overlay SholawatLengkap
│   │     ├─ tab Semua Sholawat
│   │     ├─ tab Kumpulan Kustom
│   │     │     ├─ kartu kumpulan → overlay KumpulanDetail(listId)
│   │     │     ├─ editor kumpulan → overlay KumpulanEditor(listId?)
│   │     │     ├─ kartu catatan → overlay NoteEditor(noteId?)
│   │     │     └─ buat catatan → overlay NoteEditor(noteId = null)
│   │     └─ FAB + Tambah Sholawat → overlay SholawatCustomForm(readingId?)
│   ├─ Kitab Maulid      → overlay SholawatKindList(KitabMaulid)
│   ├─ Mahallul Qiyam    → overlay SholawatKindList(MahallulQiyam)
│   ├─ Rotib             → overlay SholawatKindList(Rotib)
│   └─ Yasin & Tahlil    → overlay SholawatKindList(YasinTahlil)
└─ overlay Reader(readingId, sesi) dari semua daftar di atas
```

Semua subhalaman adalah **overlay** (pola sama dengan `MajelisList`/`Reader` sekarang), sehingga bottom nav tersembunyi saat fokus membaca/mengelola.

---

## 4. Spesifikasi layar & alur

### 4.1 Tab Sholawat (Hub)

Susunan dari atas:

1. **Header ringkas (poles 22 Des 2026)**:
   - satu baris: judul `Sholawat` (displayLarge, kiri) + pill kaca **`★ Favorit`/`★ N`** (kanan, `contentDescription = "Favorit, N tersimpan"`, membuka overlay Favorit). Overline `Buku Sholawat Nusantara` dan subjudul deskripsi **dihapus**.
   - tombol kaca kecil (ikon `BookOpen`) muncul di **kiri tombol Favorit** saat kartu "Lanjut membaca" disembunyikan; tap untuk menampilkan kartu lagi.
2. **Kolom cari global** (`Cari di semua bacaan...`, tetap):
   - query kosong: tampilkan kartu resume (jika ada) + kartu unggulan Sholawat Lengkap + grid 4 jenis bacaan + kartu kurasi.
   - query terisi: ganti konten dengan daftar `Hasil pencarian` lintas jenis; tap membuka reader dengan antrean = hasil pencarian. Kosong → empty state pencarian.
3. **Kartu "Lanjut membaca" ringkas** (hanya saat query kosong dan ada riwayat):
   - satu baris padat: ikon buku 36 dp + overline `Lanjut membaca` + judul + `jenis · dibuka <waktu>`, tombol teks `Riwayat` (sheet riwayat), dan tombol **X** (`Sembunyikan lanjut membaca`).
   - tombol X melipat kartu dengan animasi (`fade + shrinkVertically`); kartu pindah menjadi tombol kaca kecil di kiri tombol Favorit dengan animasi `fade + scaleIn` + `animateContentSize`. Tap tombol kecil mengembalikan kartu dengan animasi kebalikannya. Status disembunyikan lokal (`rememberSaveable`).
4. **Kartu unggulan + grid jenis (tanpa heading `Jenis bacaan`)**:
   - heading `Jenis bacaan` **dihapus**.
   - **Kartu unggulan gradient jade** `Sholawat Lengkap`, subjudul `Teks Hadroh · Arab, lokal, suluk`, keterangan **`N sholawat`** (jumlah `kind=sholawat` + konten kustom; sebelumnya `N teks`).
   - **Grid 2×2 ringkas** (4 kartu horizontal: ikon tile 32 dp + judul 1 baris + deskripsi marquee 1 baris, tinggi seragam):
     | Menu | `kind` | Judul | Keterangan |
     |---|---|---|---|
     | Sholawat Lengkap | `sholawat` | Sholawat Lengkap | `Teks Hadroh · Arab, lokal, suluk` + `N teks` |
     | Kitab Maulid | `kitab_maulid` | Kitab Maulid | `N kitab` atau `Menunggu kurasi` |
     | Mahallul Qiyam | `mahallul_qiyam` | Mahallul Qiyam | `Diba'i & Simtudduror` + `N teks`/`Menunggu kurasi` |
     | Rotib | `rotib` | Rotib | `Haddad & Al-Attas` + `N teks`/`Menunggu kurasi` |
     | Yasin & Tahlil | `yasin_tahlil` | Yasin & Tahlil | `Surat Yasin & Tahlil` + `N teks`/`Menunggu kurasi` |
   - Grid berisi 4 menu selain kartu unggulan (2×2 simetris); teks keterangan yang panjang (mis. `Diba'i & Simtudduror · Menunggu kurasi`) berjalan sebagai marquee satu baris (`SholawatHubMarquee.kt`) — tepi kiri teks solid, hanya tepi kanan yang memudar transparan (`BlendMode.DstIn` gradient).
5. **Kartu kurasi ringkas** `Edisi awal · Draf` + `Konten masih dalam kurasi` + tautan `Sumber & atribusi` (sheet `SourceInfoSheet`, tetap) + catatan maks 2 baris (ellipsis) + baris versi/jumlah; padding & jarak dirapatkan.
6. Jarak antarbagian LazyColumn hub dirapatkan (`FarFajrSpacing.Md`), padding atas `Md`.

Perilaku:
- Klik menu dengan `N = 0` tetap membuka halamannya; halaman menampilkan empty state jujur + tombol `Buka Sholawat Lengkap`.
- Kartu unggulan selalu membuka `SholawatLengkap` (walaupun draf).

### 4.2 Sholawat Lengkap (Teks Hadroh)

Top bar (poles 22 Des 2026): `← Sholawat Lengkap` + tombol kaca bulat **`+`** di kanan (ikon `Plus`, `contentDescription = "Tambah Sholawat"`) → membuka overlay `SholawatCustomForm(null)`. **FAB bawah `+ Tambah Sholawat` dihapus total.**

**Tab bawah** (pindah dari atas ke bawah layar, poles 22 Des 2026): pill **Liquid Glass** mengambang di tengah bawah (`FarFajrGlassSurface` bentuk pill) berisi dua tab dengan ikon:
- `Semua Sholawat` (default, ikon buku)
- `Kumpulan Kustom` (ikon folder)
- Tab aktif memakai pill `primary` + ikon/teks `onPrimary`; tidak aktif transparan + `textSecondary`.
- Konten daftar memakai bottom padding 96 dp agar tidak tertutup pill; tombol aksi bawah tab Kumpulan Kustom dinaikkan di atas pill.

#### Tab Semua Sholawat

Urutan dari atas:

1. **Baris cari + Tag**:
   - `FarFajrSearchField` placeholder `Cari judul atau isi sholawat...`
   - tombol pill kaca `Tag` (ikon tag; kalau ada filter aktif: `Tag · N`).
   - tap `Tag` → sheet **Filter tag** (§4.9).
2. **Chip jenis teks** (single-select, horizontal): `Semua` · `Suluk` · `Arab` · `Lokal`.
   - Ukuran lebih kecil (poles 22 Des 2026): tinggi visual 34 dp, `padding` horizontal 12 dp, teks `labelMedium`, jarak antar-chip 6 dp. Chip aktif pill primary.
3. **Chip tag aktif** (hanya jika ada): pill `#nama ×` kecil (tinggi 34 dp, `labelMedium`, ikon silang 12 dp, latar `accentSoft`) + tombol teks `Reset` polos (tinggi 34 dp, tanpa pill kaca), konsisten dengan chip jenis.
4. **Daftar bernomor ringkas** (LazyColumn, jarak antar-baris 8 dp), setiap baris:
   ```
   1   Judul tampilan (alias kalau ada)              ★   ✎
       Arab · #tag1 #tag2
   ```
   - nomor urut (1..N) setelah filter/pencarian (labelSmall, lebar 22 dp);
   - judul = alias pribadi kalau ada, kalau tidak judul asli (`titleSmall`, 1 baris + ellipsis);
   - bintang favorit & pensil aksi (48 dp touch target); pensil membuka **sheet Aksi bacaan** (§4.2.1);
   - baris kedua: **label jenis (`Arab`/`Lokal`/`Suluk`) dan penanda `Kustom` kini teks kecil light abu-abu tanpa pill** (`labelSmall`, `fontWeight = W400`, warna `textTertiary`) + maksimal 2 tag pribadi (teks kecil);
   - kartu lebih rapat: padding 10/2/6/6 dp;
   - tap baris → Reader dengan **antrean = hasil daftar yang sedang tampil**.
5. **Tombol tambah** hanya di top bar (lihat di atas); tidak ada FAB di bawah.

Aturan data & pencarian:
- Sumber daftar = bacaan `kind=sholawat` dari Rust core **digabung** konten kustom pengguna (`customReadings`), diurutkan alfabetis berdasarkan judul tampilan (case-insensitive).
- Filter digabung **AND**: `query` + `jenis` + `tag terpilih`.
- `query` ke katalog memakai `catalog.search(query)` Rust; konten kustom difilter di Kotlin dengan normalisasi sederhana (judul/isi).
- Empty state:
  - query kosong, tanpa isi: `Belum ada teks sholawat` (jarang).
  - hasil kosong karena query: `Belum ada yang cocok` + tombol `Hapus pencarian`.
  - hasil kosong karena chip jenis: `Belum ada teks <Jenis>` + `Lihat semua jenis`.
  - hasil kosong karena kombinasi tag: `Tidak ada teks dengan kombinasi tag ini` + `Reset tag`.

#### 4.2.1 Sheet Aksi bacaan (tombol pensil)

Bottom sheet dengan 3 aksi:

1. **Ubah judul tampilan** → dialog field (prefill alias atau judul asli, maks 60 karakter) + tombol `Simpan`; kalau alias ada, tampil tombol `Kembalikan ke judul asli`. Alias disimpan di `editedTitles[readingId]`; judul asli di konten tidak berubah. Di reader, kalau alias aktif, kartu Sumber menampilkan baris `Judul asli: <title>`.
2. **Beri tag** → daftar chip tag pribadi (multi-pilih, langsung tersimpan) + tombol `+ Tag baru` (dialog nama tag; setelah dibuat langsung terpasang).
3. **Tambah ke kumpulan** → daftar kumpulan (toggle keanggotaan; satu bacaan boleh di beberapa kumpulan) + `+ Buat kumpulan baru` (dialog nama; langsung dibuat & bacaan dimasukkan).

Khusus bacaan kustom, sheet ini mendapat 2 aksi tambahan: `Edit konten` → `SholawatCustomForm(readingId)` dan `Hapus konten` (konfirmasi; bacaan hilang dari daftar, referensinya di favorit/tag/kumpulan dibersihkan).

#### 4.2.2 Tab Kumpulan Kustom

Isi tab = gabungan Kumpulan + Catatan (padanan "Kumpulan Kustom / Kumpulan & Catatan" Majmuk).

```text
N Kumpulan & Catatan                          [ ≡ Daftar ]

KUMPULAN
┌──────────────┐  ┌──────────────┐
│ (6) [folder] │  │ (5) [folder] │
│ Pembukaan    │  │ Pernikahan   │
│ 6 bacaan     │  │ 5 bacaan     │
└──────────────┘  └──────────────┘
...
CATATAN
┌──────────────────────────────────────────┐
│ Judul catatan · Kumpulan: Pembukaan      │
│ cuplikan isi ...                         │
└──────────────────────────────────────────┘
...
```

- Header jumlah `N Kumpulan & Catatan` + tombol toggle `Daftar` (ganti tampilan kartu grid ↔ daftar; status lokal `rememberSaveable`).
- Kartu kumpulan: badge jumlah item, ikon folder, nama, `N bacaan`, ikon catatan kalau ada catatan; tap → overlay `KumpulanDetail(listId)`; menu 3 titik (⋮): `Ubah`, `Salin daftar`, `Hapus` (konfirmasi).
- Daftar catatan di bawah: judul, cuplikan, kumpulan terkait, waktu diubah; tap → `NoteEditor(noteId)`.
- **Tombol sticky bawah dihapus total (poles 22 Des 2026)**: `Buat Catatan` dan `Buat Kumpulan` pindah ke tombol **`+` di top bar**. Saat tab Kumpulan Kustom aktif, tap `+` membuka **popover menu spring** yang mekar dari tombol (komponen `FarFajrPopoverHost`/`FarFajrPopoverMenu`/`FarFajrPopoverActionItem` di `core:designsystem`, dipakai juga oleh Pengaturan) berisi dua aksi: `Buat Catatan` (ikon pensil, → `NoteEditor(null)`) dan `Buat Kumpulan` (ikon folder, → `KumpulanEditor(null)`). Tap `+` lagi/scrim/back menutup popover. Di tab Semua Sholawat, `+` tetap langsung membuka `SholawatCustomForm(null)`.
- Empty state kalau keduanya kosong: `Belum ada kumpulan atau catatan` + deskripsi singkat; aksi buat lewat tombol `+` di atas.

#### 4.2.3 Form Tambah / Edit Sholawat (konten kustom)

Overlay `SholawatCustomForm(readingId?)`:

- `Judul Sholawat` (wajib, maks 80; placeholder `Contoh: ...`).
- `Kategori / Jenis`: pill pilihan `SULUK` · `ARAB` · `LOKAL` (single-select; default `ARAB`).
- Field teks adaptif berdasarkan jenis:
  - `ARAB`: `Teks Arab` (wajib, multi-line) · `Latin` (opsional) · `Arti` (opsional).
  - `LOKAL` / `SULUK`: `Teks / Lirik` (wajib, multi-line) · `Arti` (opsional).
- Tombol simpan: `Tambah ke Sholawat Lengkap` (mode tambah) / `Simpan perubahan` (mode edit).
- Validasi: judul wajib; teks utama wajib; batas karakter (judul 80, tiap field teks 4000).
- Tanpa lampiran gambar dan tanpa panduan `*` (ditunda).
- Setelah simpan: muncul di daftar Semua Sholawat dengan badge jenis + `KUSTOM`; di reader berlabel `Kustom, belum diverifikasi`; ikut favorit, tag, kumpulan, riwayat, bookmark, pencarian, backup/restore.

### 4.3 Kitab Maulid

Overlay `SholawatKindList(kind=kitab_maulid)`:

- Top bar: `← Kitab Maulid` + keterangan `N kitab`.
- Daftar kartu kitab:
  ```
  [ikon kitab]  Maulid Barzanji
                Syekh Ja'far Al-Barzanji
                20 bab · [Draf, belum direview]
                ringkasan satu baris ...
  ```
  `N bab` = jumlah `sections`. Badge verifikasi sama seperti katalog.
- Tap → Reader (`sections[]` = bab; header bagian memakai teks bagian dari konten, mis. `BAB 1 · ...`; sheet daftar isi berjudul `Daftar Isi Kitab`); antrean = daftar kitab.
- Konten kosong: empty state `Belum ada kitab maulid terverifikasi` + penjelasan bahwa teks menunggu kurasi + tombol `Buka Sholawat Lengkap`.
- 8 draf far-fajr saat ini **tidak** dipindah ke sini; semuanya `kind=sholawat`, `jenis=arab`. Kitab Maulid terisi setelah konten kurasi tersedia.

### 4.4 Mahallul Qiyam, Rotib, Yasin & Tahlil

Semua memakai overlay yang sama `SholawatKindList(kind)`:

| Menu | `kind` | Judul halaman | Subjudul/keterangan |
|---|---|---|---|
| Mahallul Qiyam | `mahallul_qiyam` | Mahallul Qiyam | `Diba'i & Simtudduror` |
| Rotib | `rotib` | Rotib | `Haddad & Al-Attas` |
| Yasin & Tahlil | `yasin_tahlil` | Yasin & Tahlil | `Surat Yasin & Tahlil` |

- Kartu = bacaan biasa (judul, penulis/penisbatan, ringkasan, badge verifikasi).
- Tap → Reader dengan antrean = daftar jenis tersebut.
- Empty state sama pola: `Belum ada teks terverifikasi untuk bagian ini` + tombol `Buka Sholawat Lengkap`.

### 4.5 Favorit

Overlay dari pill `★` di header hub:

- Top bar `← Favorit`.
- Field cari `Cari di favorit...` (cari di judul/isi bacaan favorit; favorit kustom juga ikut).
- Daftar bacaan favorit lintas jenis/kustom (urutan: alfabetis judul), badge jenis/kind + badge verifikasi/kustom.
- Tap → Reader dengan antrean = daftar favorit yang sedang tampil.
- Empty state: `Belum ada favorit` + `Tekan bintang saat membaca untuk menyimpan bacaan di sini.` + tombol `Lihat semua bacaan` (kembali ke hub).
- Tidak ada favorit untuk kumpulan/catatan.

### 4.6 Reader

Berlaku untuk semua `kind` dan konten kustom.

**Top bar** (pill kaca): kembali · judul (1 baris) · subjudul · aksi `[☆ favorit] [🔖 bookmark] [☰ daftar isi]`.
- Subjudul:
  - katalog: `"<label kind> · <author>"` (mis. `Sholawat · Penyusun`, `Kitab Maulid · Syekh ...`).
  - mode kumpulan: `"Kumpulan <nama> · <posisi> dari <total>"` (gaya lama `Majelis <nama>` diganti `Kumpulan`).
- Judul & subjudul top bar memakai marquee satu baris (`RightFadeMarqueeText`) bila panjang: tepi kiri solid, tepi kanan memudar transparan (poles 22 Des 2026).
- Tombol layar penuh **dihapus dari top bar**, pindah ke sheet Tampilan bacaan.

**Isi** (poles 22 Des 2026):
- Header bacaan kini **hanya judul Arab** (mis. `قصيدة البردة`) bila ada; overline jenis, badge draf/verifikasi, judul besar, dan baris penulis **dihapus total** karena judul/penulis sudah diwakili top bar.
- Blok bacaan: `PassageBlock` hanya merender field yang tidak kosong (Arab, Latin, arti) sesuai `displayMode`. Untuk konten kustom jenis Lokal/Suluk, teks utama tampil di slot Latin.
- Bagian (`sections`) dengan header judul bagian bergaya **light** (`bodyMedium`, `W400`, `textSecondary`).
- **Sumber & atribusi** kini tombol **pill kecil** dengan ikon info (`ReaderSourceButton`) di akhir bacaan; tap membuka sheet `ReaderSourceSheet` berisi semua informasi: penyusun/penisbatan, sumber teks, atribusi, lisensi, `Judul asli` kalau alias aktif, status konten (`Draf, belum direview ahli` / `Kustom, belum diverifikasi`), catatan draf/kustom, versi & jumlah paket, tombol `Tutup`. Untuk konten kustom: penyusun `Konten pribadi pengguna`, sumber/atribusi/lisensi `-`.
- **"BERIKUTNYA UNTUKMU"** setelah tombol Sumber & atribusi (kalau ada kandidat): maksimal 3 kartu bernomor, tiap kartu judul + badge jenis/kind; tap membuka bacaan itu dengan antrean yang sama (kalau antrean cuma 1, pakai antrean daftar jenisnya).

**Antrean & geser**:
- `ReaderSession(readingIds, kumpulanId?, kumpulanName?)` menggantikan `MajelisSession`.
- Antrean berasal dari daftar asal: hasil Sholawat Lengkap (setelah filter/cari), daftar kitab, daftar jenis lain, favorit, hasil cari hub, urutan kumpulan (mode kumpulan), seluruh `kind=sholawat` dari riwayat.
- Geser horizontal di area konten (di luar area gesture balik sistem) = bacaan sebelumnya/berikutnya; tidak memutar di ujung.
- Counter `n/total` tampil di bar bawah saat `total > 1`.
- Pindah bacaan: `onRecordOpened`, reset scroll ke atas, tutup sheet, hentikan state lain.

**Bar bawah** (pill kaca): `[‹] [Aa] [›]` + counter `n/total` (jika > 1). **Tidak ada tombol play/auto-scroll.**

**Sheet Daftar Isi** (`☰`):
- Judul `Daftar isi` (atau `Daftar Isi Kitab` untuk `kitab_maulid`).
- Daftar bernomor bagian: judul bagian + `N potongan`; bagian aktif (dari posisi scroll) disorot titik aksen/primary.
- Tap → `animateScrollToItem` ke header bagian tersebut. Tutup otomatis.

**Sheet Tampilan bacaan** (`Aa`):
- Mode tampilan: `Lengkap` · `Arab + Latin` · `Arab saja` (tetap).
- Font Arab: `Amiri` + font kedua (hanya tampil jika sudah dibundel & lisensi beres; default Amiri).
- Font Latin & arti: `Inter` + font kedua (hanya tampil jika sudah dibundel & lisensi beres; default Inter).
- Toggle `Tebalkan teks Arab` dan `Tebalkan teks Latin & arti` (default nonaktif; `fontWeight` Normal ↔ Bold).
- Slider `Ukuran huruf Arab` dan `Ukuran huruf Latin & arti` (tetap).
- Switch `Layar tetap menyala` (tetap).
- Tombol `Layar penuh` (tonal, full width) → masuk mode layar penuh seperti sekarang (keluar lewat pill `Keluar layar penuh`).
- Tombol `Selesai`.
- **Dihapus**: slider `Kecepatan auto-scroll`.

**Dihapus total dari kode**: `autoScrollSpeed`, `autoScrollPlaying`, `SpeedControlRow`, `LaunchedEffect` auto-scroll, ikon Play/Pause, string terkait, tes/docs yang menyebut auto-scroll.

### 4.7 Kumpulan Kustom (detail, editor, salin)

- **KumpulanDetail(listId)** (gaya `CollectionDetailPage` Majmuk):
  - top bar `← <Nama Kumpulan>` + aksi kanan: `+` (tambah bacaan) dan menu ⋮ (`Ubah nama`, `Salin daftar`, `Hapus kumpulan`).
  - daftar bernomor bacaan dengan drag handle (urutan kustom) dan tombol hapus (lingkaran minus); tap item → Reader mode kumpulan mulai dari item itu.
  - field/area `Catatan kumpulan` (teks maks 500) + tombol edit.
  - tombol utama `Mulai` (buka bacaan pertama dalam mode kumpulan; teks lebih besar via `forMajelisMode`).
  - `Salin daftar`: clipboard berisi:
    ```text
    <Nama Kumpulan>
    1. <judul tampilan>
    2. <judul tampilan>
    ...
    Catatan: <catatan kumpulan>   (kalau ada)
    far-fajr · Buku Sholawat
    ```
    + snackbar `Daftar kumpulan disalin.`
  - Kumpulan kosong: `Kumpulan masih kosong` + tombol `Tambah bacaan`.
- **KumpulanEditor(listId?)** (perluas `MajelisEditorScreen` yang sudah ada):
  - nama kumpulan (maks 40, wajib, unik tidak diwajibkan),
  - pilih bacaan dari katalog + konten kustom (search; sudah ada),
  - urutan kustom (drag; sudah ada),
  - field baru `Catatan kumpulan` (maks 500; multi-line),
  - simpan/hapus.
- Internal data tetap memakai `MajelisList` + key DataStore `majelis_lists_json` (menambah field `note`) agar backup lama tetap valid; label UI memakai istilah **Kumpulan**.

### 4.8 Catatan pribadi

- `SholawatNote(id, title, body, majelisId?, updatedAtEpochMs)`.
- **NoteEditor(noteId?)**:
  - top bar `← Catatan` + tombol `Simpan` (dan ⋮ `Hapus` jika edit).
  - field `Judul catatan` (maks 60; kalau kosong saat simpan → simpan sebagai `Tanpa judul`? lebih baik validasi: judul wajib diisi; body boleh kosong? minimal salah satu terisi).
  - field `Isi catatan` multi-line (maks 2000, teks biasa, tanpa rich text).
  - pilihan `Kaitkan ke kumpulan` (opsional; satu kumpulan dari daftar; ada opsi `Tidak dikaitkan`).
  - simpan → kembali; hapus → konfirmasi `Hapus catatan?`.
- Di tab Kumpulan Kustom, daftar catatan tampil di bawah daftar kumpulan; `Buat Catatan` membuka `NoteEditor(null)`.
- Kalau kumpulan yang dikaitkan dihapus, `majelisId` catatan dibersihkan (catatan tidak ikut terhapus).

### 4.9 Sheet tag

**Filter tag** (dari tombol `Tag`):
- Judul `Filter tag`.
- Kalau belum ada tag: `Belum ada tag` + deskripsi singkat + tombol `Buat tag`.
- Daftar tag: checkbox/baris `#nama` + `N bacaan`; multi-pilih (AND); perubahan langsung diterapkan ke daftar di belakang.
- Footer: `Kelola tag` (tonal) + `Selesai` (primary/tonal).

**Kelola tag**:
- Judul `Kelola tag`.
- Tombol `+ Tambah` → dialog `Tambah tag` (input nama, maks 24, tanpa `#`, huruf kecil, unik case-insensitive; karakter: huruf, angka, tanda hubung).
- Tiap baris: `#nama` + `N bacaan`, ikon pensil (ubah nama) dan tempat sampah (hapus).
- Hapus tag → konfirmasi `Hapus tag "#nama"? Tag ini akan dilepas dari semua bacaan.` → tag dihapus dari `userTags`, semua `readingTags`, dan filter aktif.
- Batas maksimum 30 tag.

---

## 5. Aturan filter, pencarian, antrean, rekomendasi

- **Filter Sholawat Lengkap**: AND antara `query`, `jenis` (kalau bukan Semua), `selectedTagIds` (semua tag harus ada di bacaan). Favorit tidak lewat chip (halaman Favorit sendiri).
- **Pencarian katalog** dilayani `SholawatLibrary::search` Rust (normalisasi Latin & Arab, skor) lalu difilter `kind`/`jenis`/tag di Kotlin. Konten kustom dicari di Kotlin (judul/isi, case-insensitive).
- **Pencarian hub** lintas semua kind + konten kustom.
- **Antrean reader**: ditentukan pemanggil (`ReaderSession.readingIds`). Semua daftar memberi antrean = daftar yang sedang tampil. Mode kumpulan aktif kalau `kumpulanId != null` (prefs `forMajelisMode()`, back → `KumpulanDetail`).
- **Fungsi murni** di `core:sholawat` (diuji JVM):
  - `nextReadingsFor(readingId, queueIds, allByKind, jenisById, limit = 3)`:
    1. item setelah `readingId` di `queueIds` (tanpa memutar), maksimal `limit`;
    2. kalau kurang: bacaan lain satu `kind` (untuk `sholawat` utamakan `jenis` sama) yang belum ada di daftar, urutan katalog;
    3. keluarkan `readingId` sendiri dan duplikat.
  - `filterReadings(...)` untuk jenis/tag/query/custom merge.
  - `formatKumpulanShareText(...)`.

---

## 6. Skema konten v2 & Rust engine

### 6.1 Perubahan skema (`content/sholawat/buku-sholawat-id-v1.json` → naik `schemaVersion: 2`)

`ReadingFile` baru:

| Field | Wajib | Aturan |
|---|---|---|
| `id`, `title`, `arabicTitle`, `summary`, `author`, `source`, `attribution`, `license`, `verification`, `sections`, `tags` | sama seperti v1 | tetap |
| `kind` | ya | `sholawat` \| `kitab_maulid` \| `mahallul_qiyam` \| `rotib` \| `yasin_tahlil` |
| `jenis` | wajib jika `kind=sholawat`; tidak ada untuk kind lain | `arab` \| `lokal` \| `suluk` |
| `category` | **dihapus** | digantikan `kind` + `jenis` |

- `sections[]`: untuk `kitab_maulid` tiap section = bab; untuk `sholawat` = bagian bacaan; tetap minimal 1 section & 1 passage.
- Paket konten yang dibundel: 8 draf lama dimigrasikan ke `kind=sholawat`, `jenis=arab`.
- `SUPPORTED_SCHEMA_VERSION = 2`; engine menolak `schemaVersion != 2`.

### 6.2 Perubahan Rust (`domain` + `sholawat-engine`)

- `far-fajr-domain`:
  - hapus `SholawatCategory`; tambah `SholawatKind` (`from_key`, `key`, `label`) dan `SholawatJenis` (`from_key`, `key`, `label`: `Arab`, `Lokal`, `Suluk`).
  - `SholawatReading`: field `kind: SholawatKind`, `jenis: Option<SholawatJenis>` (hanya untuk sholawat), `category` dihapus.
  - `SholawatReadingSummary` / `SholawatReadingDetail` UniFFI: ikut expose `kind`, `jenis` (mapping di `SholawatNativeBridge.kt`).
- `sholawat-engine`:
  - `ReadingFile` + validasi `kind`/`jenis` (jenis wajib untuk sholawat; ditolak untuk kind lain; enum tak dikenal ditolak).
  - `SholawatLibrary::readings(kind: Option<SholawatKind>, jenis: Option<SholawatJenis>)` (sudah diimplementasikan di Tahap 1; Kotlin: `SholawatCatalog.readings(kind, jenis)`).
  - `search` tetap lintas semua bacaan (pemanggil memfilter `kind`).
  - Validasi paket: jumlah bacaan minimal 1 tetap; tidak mewajibkan setiap kind terisi (menu boleh kosong sampai kurasi).
  - Update semua unit test Rust + test paket konten yang dibundel.
- Regenerasi binding: `scripts/generate-uniffi-bindings.ps1`, update `SholawatNativeBridge.kt`.
- Dokumentasi pipeline konten (`docs/product/sholawat-content-pipeline.md`) diperbarui ke v2.

### 6.3 Konten kustom (bukan bagian paket Rust)

- Disimpan di data pengguna (`customReadings`), bukan di JSON konten terverifikasi.
- Bentuk:
  ```kotlin
  data class SholawatCustomReading(
      val id: String,              // "custom-<epochMs>-<acak>"
      val title: String,           // maks 80
      val jenis: SholawatJenis,    // Arab | Lokal | Suluk
      val primaryText: String,     // maks 4000 (Arab untuk jenis Arab; lirik untuk Lokal/Suluk)
      val latin: String = "",      // maks 4000 (opsional; untuk jenis Arab)
      val translation: String = "",// maks 4000 (opsional)
      val createdAtEpochMs: Long,
      val updatedAtEpochMs: Long,
  )
  ```
- Saat ditampilkan di Reader, dipetakan menjadi `SholawatReadingDetail` sintetis:
  - section tunggal berjudul `Teks`; satu passage: `arabic = primaryText` (jenis Arab) atau `latin = primaryText` (Lokal/Suluk), `latin`/`translation` diisi sesuai isian;
  - `kind = Sholawat`, `jenis = jenis`, `author = "Konten pribadi"`, `source/attribution/license = "Konten kustom pengguna, bukan teks terverifikasi"`, `verification = Draft` + flag UI `isCustom = true` (badge `Kustom, belum diverifikasi`).
- `PassageBlock` diubah agar melewati field kosong.

---

## 7. Model data pengguna & DataStore

Semua di `SholawatUserState` (DataStore `far_fajr_sholawat`, codec `SholawatUserDataCodec`).

| Data | Model | Batas | Key DataStore |
|---|---|---|---|
| Favorit | `favorites: Set<String>` | existing | `favorites` |
| Bookmark | `bookmarks: List<SholawatBookmark>` | 60 | `bookmarks_json` |
| Riwayat | `history: List<SholawatHistoryEntry>` | 20 | `history_json` |
| Preferensi baca | `readerPreferences` (lihat bawah) | - | beberapa key `reader_*` |
| Kumpulan | `majelisLists: List<MajelisList>` + field baru `note: String = ""` | 20 list; nama 40; note 500 | `majelis_lists_json` |
| Tag pribadi | `userTags: List<UserTag(id, name)>` | 30; nama 1..24, lowercase, unik, tanpa `#` | `user_tags_json` |
| Tag per bacaan | `readingTags: Map<String, Set<String>>` (readingId → tagId) | 8 tag per bacaan; buang tagId/readingId yatim saat decode | `reading_tags_json` |
| Catatan pribadi | `notes: List<SholawatNote(id, title, body, majelisId?, updatedAtEpochMs)>` | 100; judul 1..60; body 0..2000; `majelisId` dibersihkan kalau list hilang | `notes_json` |
| Konten kustom | `customReadings: List<SholawatCustomReading>` | 50; judul 80; teks 4000/field | `custom_readings_json` |
| Alias judul | `editedTitles: Map<String, String>` (readingId → alias) | alias 1..60; kosong = hapus alias | `edited_titles_json` |

`ReaderPreferences` baru:
- tetap: `displayMode`, `arabicSizeSp`, `latinSizeSp`, `keepScreenOn`.
- **hapus**: `autoScrollSpeed`.
- tambah: `arabicFont: ArabicReaderFont = Amiri`, `latinFont: LatinReaderFont = Inter`, `boldArabic: Boolean = false`, `boldLatin: Boolean = false`.
- key DataStore baru: `reader_arabic_font`, `reader_latin_font`, `reader_bold_arabic`, `reader_bold_latin`; key lama `reader_auto_scroll_speed` diabaikan saat decode.

Aturan umum:
- Semua decode wajib **toleran data rusak/hilang** (default), semua encode memotong ke batas.
- `SholawatUserDataCodec.encodeUserState/decodeUserState` mencakup semua field baru; backup lama (tanpa field baru) tetap valid; `BackupCodec` tidak perlu format baru (memakai codec ini).
- `SholawatRepository.replaceUserState` menulis semua key baru; `Hapus data` di Pengaturan tetap membersihkan seluruh DataStore `far_fajr_sholawat` (pastikan key baru ikut terhapus / pakai `clear()`).
- `SholawatRepository` tambah method: `addUserTag`, `renameUserTag`, `deleteUserTag`, `setReadingTag`, `saveNote`, `deleteNote`, `saveCustomReading`, `deleteCustomReading`, `setEditedTitle`, `clearEditedTitle`; semua `suspend` + DataStore edit.
- Saat `deleteCustomReading`: hapus juga id dari favorites, readingTags, editedTitles, dan semua `majelisLists.readingIds`; bookmark & riwayat untuk id boleh ikut dibersihkan.

---

## 8. Rencana file & arsitektur

### Rust
- `rust-core/crates/domain/src/lib.rs`: `SholawatKind`, `SholawatJenis`, update `SholawatReading`.
- `rust-core/crates/sholawat-engine/src/lib.rs`: skema v2, validasi, API, tes.
- `content/sholawat/buku-sholawat-id-v1.json`: migrasi 8 draf ke `kind=sholawat`, `jenis=arab`, hapus `category`.
- Bindings UniFFI regenerate.

### `core:sholawat`
- `SholawatModels.kt`: model baru (`UserTag`, `SholawatNote`, `SholawatCustomReading`, enum font, `ReaderPreferences` baru, `MajelisList.note`, `ReaderSession` dipindah/digeneralisasi).
- `SholawatUserDataCodec.kt`: encode/decode baru + limits + sanitasi.
- `SholawatRepository.kt`: key & method baru; `replaceUserState`; clear.
- `SholawatCatalog.kt`: wrapper `readings(kind, jenis)`.
- `SholawatFilters.kt` (baru): filter bacaan (jenis/tag/query/custom), `nextReadingsFor`, `formatKumpulanShareText`, helper alias/tag; tes JVM.
- `SholawatUserDataCodecTest.kt`, `SholawatFiltersTest.kt` (baru).

### `core:nativebridge`
- `SholawatNativeBridge.kt`: mapping `SholawatKind`/`SholawatJenis` + summary/detail.

### `core:designsystem`
- (jika font kedua disetujui) tambah font + famil di `FarFajrTheme.kt`, lisensi di `licenses/`, sumber asset di `feature:settings`.

### `feature:sholawat`
Pecah file agar < 500 baris:
- `SholawatHubScreen.kt` + `SholawatHubComponents.kt` (header, resume, menu kartu, hasil cari global, kartu kurasi).
- `SholawatLengkapScreen.kt` (tabs, search+tag, chip jenis, daftar bernomor, FAB).
- `SholawatLengkapComponents.kt` (row bacaan, chip tag aktif, empty states).
- `SholawatTagSheets.kt` (filter tag, kelola tag, dialog tambah/rename/hapus).
- `ReadingActionSheet.kt` (aksi pensil: alias/tag/kumpulan/edit/hapus kustom).
- `SholawatCustomFormScreen.kt` (form tambah/edit kustom).
- `SholawatKindListScreen.kt` (Kitab Maulid/Mahallul Qiyam/Rotib/Yasin & Tahlil + kitab card).
- `FavoritesScreen.kt` (favorit lintas jenis + search).
- `KumpulanKustomSection.kt` (isi tab kedua: kartu kumpulan + daftar catatan + tombol buat).
- `KumpulanDetailScreen.kt`, `KumpulanEditorScreen.kt` (adaptasi `MajelisEditorScreen` + catatan + salin).
- `NoteEditorScreen.kt`, `NoteListComponents.kt`.
- `ReaderScreen.kt` (antrean, geser, hapus auto-scroll, next-for-you, sesi kumpulan).
- `ReaderChrome.kt` (top bar 3 ikon, bottom bar `‹ Aa ›` + counter, hapus SpeedControlRow).
- `ReaderSheets.kt` (Tampilan bacaan baru, Daftar isi, Bookmark).
- `ReaderContent.kt` (skip field kosong, alias-asli, kustom).
- `SholawatSuggestions.kt` bisa di `core:sholawat`.
- Hapus/timpa file lama yang tidak terpakai (`SholawatCatalogScreen.kt` lama → diganti `SholawatLengkapScreen.kt`, `CatalogComponents.kt`/`CatalogSheets.kt` ditata ulang, `MajelisListScreen.kt` → `KumpulanDetailScreen.kt` dll.).

### `app`
- `AppNavigation.kt`: `AppTab.Sholawat` tetap; overlay baru + codec simpan-state (`SholawatLengkap`, `SholawatKindList(kind)`, `Favorit`, `KumpulanDetail`, `KumpulanEditor`, `NoteEditor`, `SholawatCustomForm`, `Reader` dengan sesi/antrean). Decode tetap menerima key lama (`majelis_list`, `majelis_editor`, `reader_majelis`) agar state lama tidak rusak.
- `AppOverlayHost.kt`: wiring layar-layar baru.
- `FarFajrApp.kt`: katalog, user state, aksi-aksi baru, hub sebagai isi tab Sholawat.
- `BackupCodec.kt`: tidak berubah format (otomatis via codec); update tes.
- `ProfileScreen.kt` + `FarFajrApp.kt`: label stat `Majelis` → `Kumpulan` (default; lihat §9).

### Docs
- `docs/product/sholawat-content-pipeline.md`: skema v2.
- `docs/product/sholawat-revamp-plan.md` (dokumen ini, perbarui Status Tahap).
- `docs/product/phase-1e-status.md` atau dokumen status baru setelah selesai; `README.md` indeks docs.

---

## 9. Keputusan terbuka (kecil)

| Hal | Default sementara | Perlu keputusan |
|---|---|---|
| Font kedua reader | Belum ditampilkan (hanya Amiri Regular + Bold dan Inter variable) sampai ada font berlisensi jelas yang dibundel. Enum `ArabicReaderFont`/`LatinReaderFont` sudah ada dengan satu varian; selector hanya muncul bila varian > 1 | LPMQ Isep Misbah (jika lisensi jelas) atau font OFL (mis. Scheherazade New / Noto Naskh Arabic; Latin: Poppins) |
| Label `Majelis` di halaman Saya | Diganti `Kumpulan` agar konsisten | Selesai (Tahap 5) |
| Lampiran gambar di konten kustom | Tidak ada dulu | Bisa menyusul |
| Draf Simtudduror | Tetap di Sholawat Lengkap (`jenis=arab`) | Pindah ke Kitab Maulid hanya setelah ada kitab lengkap terkurasi |
| Pill Favorit di subhalaman Sholawat Lengkap | Tidak ada (cukup di hub) | Bisa ditambah kalau perlu |

---

## 10. Tahapan pengerjaan

Setiap tahap wajib: tes relevan lulus, `scripts/verify.ps1` lulus (untuk perubahan kode), update dokumen status, commit terpisah.

- [x] **Tahap 0 — Dokumen** (selesai): rencana ini ditulis dan disetujui sebagai acuan.
- [x] **Tahap 1 — Skema konten v2 & mesin Rust** (selesai 22 Des 2026)
  - `SholawatKind` + `SholawatJenis` di domain, engine skema v2 + validasi + tes.
  - Migrasi `content/sholawat/buku-sholawat-id-v1.json` (8 draf → `kind=sholawat`, `jenis=arab`; hapus `category`; `schemaVersion: 2`, `packageVersion: 0.2.0-draft`).
  - Binding UniFFI + `SholawatNativeBridge.kt` + `SholawatCatalog.readings(kind, jenis)`.
  - UI lama disesuaikan minimal: chip katalog sementara jadi Semua · Suluk · Arab · Lokal · Favorit; label kategori diganti label jenis/kind.
  - `docs/product/sholawat-content-pipeline.md` diperbarui ke v2.
  - Verifikasi: `scripts/verify.ps1` lulus (41 test Rust, 53 test JVM, APK debug). HP fisik belum terhubung saat verifikasi; uji perangkat menyusul.
- [x] **Tahap 2 — Data pengguna & backup** (selesai 22 Des 2026)
  - Model baru: `UserTag`, `SholawatNote`, `SholawatCustomReading`, alias judul (`editedTitles`), `MajelisList.note`, `ArabicReaderFont`/`LatinReaderFont` (satu varian terdaftar: Amiri & Inter), `boldArabic`/`boldLatin`; `autoScrollSpeed` dihapus dari `ReaderPreferences`.
  - Codec + limits + sanitasi + DataStore keys baru (`user_tags_json`, `reading_tags_json`, `notes_json`, `custom_readings_json`, `edited_titles_json`, key font/bold) + method `SholawatRepository` (tag, catatan, konten kustom, alias, hapus kustom membersihkan referensi, hapus kumpulan membersihkan tautan catatan) + `replaceUserState` + clear.
  - Auto-scroll dihapus total dari kode UI, prefs, codec, dan tes (tombol play, `SpeedControlRow`, slider kecepatan).
  - Fungsi murni `SholawatFilters.kt` (gabung katalog+kustom, filter jenis+tag, urut alias, pencarian kustom, `nextReadingIds`, `formatKumpulanShareText`, `newSholawatEntityId`) + `SholawatFiltersTest` (7 tes); tes codec diperluas (10 tes) termasuk kompatibilitas backup lama.
  - Verifikasi: `scripts/verify.ps1` lulus (41 test Rust, 63 test JVM, APK debug). HP fisik belum terhubung; uji perangkat menyusul.
- [x] **Tahap 3 — Navigasi, Hub, Favorit, daftar jenis** (selesai 22 Des 2026)
  - Overlay baru: `SholawatLengkap` (sementara membungkus katalog lama + top bar kembali; diganti total di Tahap 4), `SholawatKindList(kind)`, `Favorites`, `Reader(readingId, session, returnTo)`. Codec simpan-state diperluas (termasuk `reader_queue`, `reader_single`, legacy `reader_majelis`, potong antrean maks 120 id dengan bacaan aktif tetap ikut).
  - `ReaderSession(readingIds, listId?, listName?)` menggantikan `MajelisSession`; `ReaderReturn` (Hub/SholawatLengkap/Favorites/KindList) menentukan tujuan kembali. Reader menampilkan tombol sebelumnya/berikutnya + posisi `n/total` untuk sesi dengan >1 bacaan.
  - `SholawatHubScreen`: header `★ Favorit`, cari global lintas jenis + konten kustom, "Lanjut membaca" + Riwayat (alias/kustom/kind), kartu unggulan gradient **Sholawat Lengkap**, grid 2×2 Kitab Maulid/Mahallul Qiyam/Rotib/Yasin & Tahlil (empty state jujur), kartu kurasi + Sumber & atribusi.
  - `FavoritesScreen` lintas jenis + cari di favorit; `SholawatKindListScreen` generik untuk 4 jenis (kartu kitab `N bab`, empty state + tombol Buka Sholawat Lengkap); ikon `BookOpen` baru di design system.
  - Tes `AppNavigationStateTest` diperluas (roundtrip semua overlay, legacy `reader_majelis`, pemotongan antrean). Verifikasi: `scripts/verify.ps1` lulus (41 test Rust, 65 test JVM, APK debug). Hub sudah tampil di HP fisik; uji alur overlay lanjut menyusul.
- [x] **Tahap 4 — Sholawat Lengkap (Teks Hadroh)** (selesai 22 Des 2026)
  - `SholawatLengkapScreen` baru (menggantikan `SholawatCatalogScreen` lama yang dihapus): top bar + tab **Semua Sholawat | Kumpulan Kustom**, baris cari + tombol `Tag` (badge jumlah filter), chip jenis **Semua · Suluk · Arab · Lokal**, chip tag aktif + Reset, daftar bernomor (bintang favorit, pensil aksi, badge jenis/kustom/tag), empty state per konteks, FAB `+ Tambah Sholawat`.
  - **Filter tag & Kelola tag** (`SholawatTagSheets.kt`): multi-pilih AND + hitungan bacaan per tag; kelola tambah/ubah/hapus dengan validasi & konfirmasi lepas dari semua bacaan; dialog input dengan error dari repository.
  - **Sheet Aksi bacaan** (`ReadingActionSheet.kt`): ubah judul tampilan (alias pribadi + kembalikan judul asli), beri tag (toggle + tag baru langsung terpasang), tambah ke kumpulan (toggle + buat kumpulan baru berisi bacaan), edit/hapus konten kustom (konfirmasi + bersihkan referensi).
  - **Form Tambah/Edit Sholawat kustom** (`SholawatCustomFormScreen.kt`, overlay `SholawatCustomForm(readingId?)`): judul, kategori/jenis Suluk/Arab/Lokal, teks adaptif (Arab: Teks Arab + Latin + Arti; Lokal/Suluk: Teks/Lirik + Arti), validasi, simpan ke Sholawat Lengkap, info label kustom.
  - **Konten kustom di Reader**: `SholawatCustomMapping.kt` (`toReaderDetail`, `isCustomReadingId`), `AppOverlayHost` resolve bacaan katalog atau kustom; `PassageBlock` melewati field kosong; badge/status `Kustom, belum diverifikasi`; alias ikut di judul.
  - **Tab Kumpulan Kustom (tahap awal)**: daftar kumpulan + mulai (reader mode kumpulan, kembali ke tab Kumpulan via `ReaderReturn.SholawatLengkapKumpulan`), ubah/buat lewat `MajelisEditor` dengan `returnToKumpulanTab`. Catatan, detail kumpulan baru, salin daftar, editor catatan menyusul Tahap 5.
  - `AppNavigation`: `SholawatLengkap(initialTab)`, `SholawatCustomForm(readingId?)`, `MajelisEditor(returnToKumpulanTab)`, `ReaderReturn.SholawatLengkapKumpulan`; format simpan-state baru `reader_kumpulan` (returnTo ikut) + legacy `reader_majelis` tetap terbaca. Tes navigasi diperluas; tambah `SholawatCustomMappingTest` (3 tes).
  - `CatalogComponents` lama dipangkas jadi `CurationCard`; `CatalogSheets` (Sumber & atribusi, Riwayat) dipertahankan. Ikon baru `Tag`.
  - Verifikasi: `scripts/verify.ps1` lulus (41 test Rust, 68 test JVM, APK debug). APK terpasang di HP (`install -r`); saat itu layar HP sedang dipakai aplikasi lain jadi uji visual layar baru menyusul saat HP bebas.
- [x] **Tahap 5 — Kumpulan Kustom & Catatan** (selesai 22 Des 2026)
  - **Tab Kumpulan Kustom** (`KumpulanKustomTab.kt`): header `N Kumpulan & Catatan` + toggle **Kartu/Daftar** (kartu grid 2 kolom atau baris daftar), kartu kumpulan menampilkan jumlah bacaan + penanda catatan dengan menu `⋮` (**Ubah** → editor, **Salin daftar** ke clipboard + toast, **Hapus** dengan konfirmasi), daftar catatan (judul, cuplikan, kumpulan terkait, waktu diubah; tap → editor), tombol bawah `Buat Catatan` + `Buat Kumpulan`, empty state jujur.
  - **Detail kumpulan** (`KumpulanDetailScreen.kt`): top bar `← <nama>` + `+` (sheet tambah bacaan dengan pencarian, mengecualikan yang sudah ada) + `⋮` (Ubah nama, Salin daftar, Hapus kumpulan); kartu catatan kumpulan bisa diketuk untuk edit (maks 500); daftar bacaan bernomor dengan tekan-tahan-geser (haptic + kartu terangkat), tombol hapus, dan aksi aksesibilitas naik/turun; tap bacaan → reader mode kumpulan mulai dari bacaan itu; tombol `Mulai`; kumpulan kosong → empty state `Kumpulan masih kosong` + `Tambah bacaan`; setelah hapus → kembali ke tab Kumpulan.
  - **Editor kumpulan** (`KumpulanEditorScreen.kt`, pengganti `MajelisEditorScreen`): nama (maks 40, wajib), catatan kumpulan (maks 500), pilih bacaan dari katalog + konten kustom (alias-aware) dengan pencarian, urutan kustom tekan-tahan-geser, simpan/hapus, menghormati pengaturan `Letak bacaan baru` (atas/akhir). Label UI memakai istilah **Kumpulan**; model & key DataStore internal tetap `MajelisList`/`majelis_lists_json`.
  - **Editor catatan** (`NoteEditorScreen.kt`): judul (maks 60, wajib), isi multi-line (maks 2000), pilihan `Kaitkan ke kumpulan` (satu kumpulan atau `Tidak dikaitkan`), tombol simpan, ikon hapus di top bar + konfirmasi `Hapus catatan?`; catatan yatim mengikuti pembersihan `majelisId` saat kumpulan dihapus.
  - **Komponen** (`KumpulanComponents.kt`): `KumpulanSelectedRow`, `KumpulanAddRow`, `KumpulanActionSheet`, `KumpulanRenameDialog`, `KumpulanNoteDialog`, `copyKumpulanText` (memakai `formatKumpulanShareText`). File lama `MajelisListScreen.kt`, `MajelisEditorScreen.kt`, `MajelisComponents.kt` dihapus.
  - **Navigasi & state**: overlay `KumpulanDetail(listId)`, `KumpulanEditor(listId?, returnToDetail)`, `NoteEditor(noteId?)` menggantikan `MajelisList`/`MajelisEditor`; codec simpan-state key baru `kumpulan_detail`, `kumpulan_editor`, `note_editor` + key lama `majelis_list`/`majelis_editor`/`majelis_editor_kumpulan` tetap terbaca (dipetakan ke overlay baru); reader mode kumpulan kembali ke `KumpulanDetail(listId)`. Ikon baru `Folder` dan `More`.
  - **Alias di reader**: judul bacaan katalog kini juga memakai alias pribadi di `AppOverlayHost`.
  - **Halaman Saya**: statistik `Majelis` diganti `Kumpulan` (tetap menghitung daftar kumpulan).
  - Verifikasi: `scripts/verify.ps1` lulus (41 test Rust, 69 test JVM, APK debug).
- [x] **Tahap 6 — Reader baru** (selesai 22 Des 2026)
  - **Top bar** (`ReaderChrome.kt`): kembali · judul (alias-aware) · subjudul (`<label kind> · <author>` untuk katalog, `Kumpulan <nama> · <posisi> dari <total>` untuk mode kumpulan) · 3 aksi kaca `[☆ favorit] [🔖 bookmark] [☰ daftar isi]`; tombol layar penuh pindah ke sheet Tampilan bacaan. Ikon `Pause` dihapus (ikon `Play` hanya tersisa untuk tombol `Mulai` kumpulan).
  - **Konten** (`ReaderContent.kt`): `PassageBlock` melewati field kosong; teks Arab memakai Amiri Regular + **Amiri Bold** baru (SIL OFL, `amiri_bold.ttf`), Latin/arti memakai Inter variable dengan `boldLatin` (W700) atau W400; toggle `boldArabic` memakai `FontWeight.Bold`. `SourceFooterCard` menerima `originalTitle` dan menampilkan baris `Judul asli` saat alias aktif; untuk konten kustom menampilkan penyusun `Konten pribadi pengguna`, sumber/atribusi/lisensi `-`, dan status `Kustom, belum diverifikasi`.
  - **Antrean, geser & counter** (`ReaderScreen.kt`): geser horizontal kiri/kanan di area konten (mulai minimal 24 dp dari tepi layar agar tidak bentrok gesture balik sistem, ambang 72 dp, dominan horizontal, tidak memutar di ujung) memanggil bacaan sebelumnya/berikutnya; tombol bar bawah `‹ Aa ›` + counter `n/total` saat total > 1; pindah bacaan menutup semua sheet, reset posisi scroll ke atas, mencatat riwayat, mempertahankan sesi/returnTo. Mode layar penuh & layar tetap menyala diekstrak ke `ReaderEffects.kt`.
  - **"BERIKUTNYA UNTUKMU"** (`SholawatSuggestions.kt` + `ReaderNextForYou.kt`): maks 3 kartu bernomor setelah kartu Sumber & atribusi; urutan dari item setelah bacaan saat ini di antrean lalu fallback (jenis sama dulu, lalu satu kind, termasuk konten kustom; alias-aware). Tap membuka bacaan dengan sesi yang sama (atau antrean daftar jenis bila sesi tunggal/kosong; di mode kumpulan hanya sisa antrean kumpulan). Fungsi murni `readerQueueIdsFor`, `readerFallbackIds`, `readerSuggestions` + `SholawatSuggestionsTest` (3 tes).
  - **Sheet Daftar Isi** (`ReaderTocSheet.kt`): judul `Daftar isi` atau `Daftar Isi Kitab` untuk `kitab_maulid`; daftar bernomor bagian + `N potongan`; bagian aktif dari posisi scroll disorot (latar aksen + nomor primary + titik); tap → `animateScrollToItem` ke header bagian dan sheet tertutup.
  - **Sheet Tampilan bacaan** (`ReaderSheets.kt`): mode tampilan; selector font Arab/Latin hanya dirender bila varian enum > 1 (saat ini hanya Amiri/Inter, jadi tersembunyi); toggle `Tebalkan teks Arab` dan `Tebalkan teks Latin & arti`; slider ukuran; switch `Layar tetap menyala`; tombol tonal `Layar penuh` (menutup sheet lalu masuk layar penuh imersif); tombol `Selesai`. Tidak ada slider auto-scroll.
  - **Kumpulan di reader**: kembali dari mode kumpulan → `KumpulanDetail(listId)`; rekomendasi dibatasi ke sisa antrean kumpulan agar tidak keluar dari mode kumpulan.
  - Verifikasi: `scripts/verify.ps1` lulus (41 test Rust, 72 test JVM, APK debug). HP fisik sedang tidak terhubung saat penutupan tahap ini.
- [x] **Tahap 7 — Poles, verifikasi, dokumentasi** (selesai 22 Des 2026)
  - **Uji di HP fisik** (Xiaomi 2602DPT53G, Android 17, tanpa emulator) dengan APK debug terpasang `install -r` (data pengguna lama aman): hub Sholawat, Sholawat Lengkap (daftar 8 draf + cari/tag), sheet Filter tag & Kelola tag (buat `#tes` lalu hapus + konfirmasi), tab Kumpulan Kustom, buat catatan + simpan + buka + hapus, buat kumpulan (`Kumpulan tes` berisi Sholawat Fatih) + buka detail + `Mulai` reader mode kumpulan (teks lebih besar, tombol kembali ke detail) + hapus kumpulan, buat konten kustom Lokal (`Tes kustom` dengan lirik + arti) + tampil di daftar dengan badge `Lokal` + `Kustom` + buka reader + hapus lewat sheet aksi, reader geser kiri/kanan + counter `n/total`, daftar isi, sheet Tampilan bacaan, toggle tebal Arab (Amiri Bold terverifikasi lewat perbandingan piksel), layar penuh, "Berikutnya untukmu". Semua item uji dibersihkan kembali; preferensi tebal Arab dikembalikan nonaktif. Tidak ada `FATAL EXCEPTION` di logcat.
  - **Perbaikan hasil uji HP**:
    - `ReaderContent.kt` — konten non-Arab (Lokal/Suluk) tidak lagi kosong saat mode tampilan `Arab saja`; teks utama (slot Latin) tetap dirender bila passage tidak punya teks Arab, dan jarak antar-blok dihitung dari isi yang benar-benar tampil.
    - `ReaderScreen.kt` — padding atas area baca saat layar penuh dinaikkan ke 96 dp agar pill `Keluar layar penuh` tidak menimpa overline/header konten.
  - Verifikasi akhir: `scripts/verify.ps1` lulus (41 test Rust, 72 test JVM, APK debug).

---

## 11. Matriks fitur Majmuk → far-fajr

| Fitur Majmuk | Status di far-fajr | Catatan |
|---|---|---|
| Sholawat Lengkap (Teks Hadroh) dengan tab Semua Sholawat / Kumpulan Kustom | Diambil | Tab kedua = Kumpulan Kustom (kumpulan + catatan) |
| Cari judul/isi + tombol Tag | Diambil | Tag pribadi, tanpa tag bawaan |
| Chip Semua / Suluk / Arab / Lokal | Diambil | Jadi field `jenis` di skema v2 |
| Daftar bernomor, pensil, badge jenis | Diambil | Ikon audio diganti bintang favorit |
| FAB Tambah Sholawat + form | Diadaptasi | Field teks menyesuaikan model passage; tanpa gambar & panduan `*` |
| Kumpulan Kustom (folder, Buat Note, Buat Kumpulan) | Diadaptasi | Tanpa data contoh; detail kumpulan + catatan + salin |
| Tag bawaan `#syekher` dkk. | Tidak | User bebas membuat tag sendiri |
| Halaman detail geser `n/total`, BERIKUTNYA UNTUKMU, daftar isi, opsi font | Diadaptasi | Tanpa audio, Mode Malam ikut tema global, tanpa ornamen `*`/`×n` |
| Auto-scroll | Tidak | Dihapus total |
| Audio lokal, rekam mikrofon, pemutar, lanjutan/Suluk | Tidak | Sesuai keputusan |
| Iklan, in-app update, rating, share aplikasi | Tidak | far-fajr bebas iklan |
| Backup internal ke storage publik | Tidak | Pakai backup/restore JSON far-fajr |
| Data 760 sholawat, 8 kitab, Yasin/Tahlil, Rotib, Qiyam, kutipan | Tidak | Konten menyusul lewat kurasi |
| Kitab Maulid / Mahallul Qiyam / Rotib / Yasin & Tahlil (menu) | Diambil | Struktur menu + kind; konten menyusul |
| Favorit lintas bacaan | Diadaptasi | Halaman Favorit dari header ★ + cari di favorit |

---

## 12. Status tahap

| Tahap | Status | Catatan |
|---|---|---|
| 0. Dokumen | Selesai (22 Des 2026) | Dokumen ini |
| 1. Skema v2 & Rust | Selesai (22 Des 2026) | Domain + engine v2, 8 draf `kind=sholawat`/`jenis=arab`, binding UniFFI + jniLibs Android, UI lama disesuaikan minimal |
| 2. Data pengguna & backup | Selesai (22 Des 2026) | Model + codec + DataStore + repository + pure helpers + tes; auto-scroll dihapus |
| 3. Navigasi, Hub, Favorit, daftar jenis | Selesai (22 Des 2026) | Hub, Favorit, daftar jenis, `ReaderSession` + `ReaderReturn`, codec simpan-state; Sholawat Lengkap masih katalog lama (Tahap 4) |
| 4. Sholawat Lengkap | Selesai (22 Des 2026) | Layar baru, Tag, Aksi bacaan, konten kustom + reader kustom, tab Kumpulan Kustom awal |
| 5. Kumpulan Kustom & Catatan | Selesai (22 Des 2026) | Tab Kumpulan & Catatan (kartu/daftar), detail/edit/hapus/salin kumpulan, editor catatan + kaitkan kumpulan, label `Kumpulan` di Saya |
| 6. Reader baru | Selesai (22 Des 2026) | Antrean geser + counter, top bar 3 aksi, Daftar isi, Berikutnya untukmu, sheet Tampilan bacaan (bold, font, layar penuh), judul asli alias & footer kustom, Amiri Bold |
| 7. Poles & verifikasi | Selesai (22 Des 2026) | Uji HP fisik semua alur + perbaikan konten non-Arab di mode `Arab saja` dan overlap pill layar penuh; docs & verifikasi akhir |
