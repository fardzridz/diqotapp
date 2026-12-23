# Pipeline Konten Buku Sholawat

**Status:** v3 (skema `schemaVersion: 3`: `kind` + `jenis` + `bait[]` eksplisit `shadr`/`ajuz`; pembaca tetap menerima v2 lama)  
**Sumber tunggal (paket Sholawat Lengkap di GitHub):** `content/majmuk/sholawat-lengkap.json` (dulu `content/sholawat/buku-sholawat-id-v1.json`; paket kategori lain di `content/majmuk/<packId>.json` — lihat [`majmuk-content-packs.md`](majmuk-content-packs.md))  
**Edisi saat ini:** `0.5.0-draft`, **274 bacaan** (`kind=sholawat`): **256 tunggal** (`jenis=arab`) + **18 suluk** (`jenis=suluk`), total **2.928 bait**, semuanya berstatus `draft`, disimpan dalam skema v3 dan diunduh dari manifest GitHub (tidak dibundel di APK). Sumber: repositori GitHub `afaf-tech/sholawat-json` (MIT), diunduh langsung dari GitHub (tanpa CDN/API). 50 qosidah Thobiby Qolby dari v0.3.0-draft sudah dihapus lagi (teks Arab tanpa harakat); ID-nya dicatat di `removedIds` (`content/majmuk/sholawat-lengkap.removed.json`, total 72 id bersama 22 id uji v0.2.1) dan menunggu sumber pengganti berharakat.

Dokumen ini menjelaskan cara paket konten Buku Sholawat disimpan, divalidasi, dicari, dan diperbarui. Rencana besar revamp fitur Sholawat ada di [`sholawat-revamp-plan.md`](sholawat-revamp-plan.md).

---

## 1. Alur besar

```text
content/majmuk/sholawat-lengkap.json (di GitHub raw; TIDAK dibundel ke APK)
        │
        ├── cargo test --workspace (Rust) ── validasi skema + pencarian nyata
        │
        └── scripts/build-majmuk-manifest.ps1 ── manifest pusat (sha256 + ukuran + removedIds)
                    │
                    ▼
        Pengguna menekan "Unduh paket" → SholawatRepository mengunduh paket ke files/majmuk/packs/
                    │
                    ▼
        SholawatNativeBridge.open(json)  ── UniFFI ──▶ SholawatLibrary (Rust)
                                                         parse + validasi + indeks cari
                    ▼
        Katalog, pencarian, detail bacaan dilayani Rust core
```

- Konten bersifat **read-only** di perangkat dan tidak butuh internet.
- Data pengguna (favorit, bookmark, riwayat, preferensi baca, daftar majelis, dan nanti tag/catatan/konten kustom) **tidak** masuk paket konten; semuanya disimpan lokal di DataStore `diqot_sholawat`.
- Setiap bacaan punya `id` stabil. Jangan mengganti `id` bacaan yang sudah dirilis karena bookmark, favorit, riwayat, dan kumpulan pengguna merujuk ke `id` tersebut.
- Sejak skema v2, bacaan tidak lagi memakai `category` (harian/qasidah/majelis/maulid/pilihan). Klasifikasi dipisah menjadi **`kind`** (menu/ koleksi) dan **`jenis`** (jenis teks untuk `kind=sholawat`).
- Sejak skema v3, bait qasidah disimpan eksplisit di `sections[].bait[]` (`number`, `shadr`, `ajuz`, `latin`, `translation`) — tanpa delimiter `۞` di dalam string dan tanpa pemecahan regex di reader. Parser Rust masih membaca paket v2 lama (passage dipecah otomatis menjadi bait) lalu hasil merge selalu ditulis ulang ke v3.

---

## 2. Skema paket (`schemaVersion: 3`)

Semua field memakai camelCase. Parser Rust memakai `deny_unknown_fields`, jadi typo nama field (termasuk field lama `category`) akan ditolak, bukan diam-diam diabaikan. Engine menulis `schemaVersion: 3`; paket `schemaVersion: 2` lama masih dibaca untuk kompatibilitas lalu dikonversi ke v3 di memori (dan ditulis ulang sebagai v3 saat merge).

### 2.1 Metadata paket

| Field | Wajib | Aturan |
|---|---|---|
| `schemaVersion` | ya | Harus `3` (atau `2` untuk paket lama yang dibaca sebagai kompatibilitas). Versi lain ditolak. |
| `packageId` | ya | Slug paket, edisi awal `buku-sholawat-id`. |
| `packageVersion` | ya | Semver + penanda status, misal `0.4.0-draft`. Naikkan setiap konten berubah. |
| `title` | ya | Judul paket, misal `Buku Sholawat Nusantara`. |
| `locale` | ya | Kode locale, misal `id-ID`. |
| `updatedAt` | ya | Tanggal pembaruan paket, format `YYYY-MM-DD`. |
| `notes` | tidak | Catatan status/kurasi yang ditampilkan di katalog. |
| `readings` | ya | Minimal satu bacaan. |

### 2.2 Bacaan (`readings[]`)

| Field | Wajib | Aturan |
|---|---|---|
| `id` | ya | Slug unik: huruf kecil, angka, tanda hubung; tidak diawali/diakhiri tanda hubung; tanpa `--`. |
| `title` | ya | Judul Indonesia/Latin. |
| `arabicTitle` | ya | Judul Arab asli. |
| `kind` | ya | Salah satu: `sholawat`, `kitab_maulid`, `mahallul_qiyam`, `rotib`, `yasin_tahlil`. |
| `jenis` | wajib untuk `kind=sholawat`; tidak boleh ada untuk kind lain | Salah satu: `suluk`, `arab`, `lokal`. |
| `summary` | ya | Ringkasan singkat untuk kartu katalog (disarankan 1 kalimat). |
| `author` | ya | Penyusun atau penisbatan; tulis jujur bila masih umum, misal `Teks masyhur di pesantren Nusantara`. |
| `source` | ya | Sumber teks/rujukan dan catatan bila redaksi belum diverifikasi. |
| `attribution` | ya | Siapa yang membuat transliterasi/terjemahan dan statusnya. |
| `license` | ya | Status lisensi teks dan terjemahan. |
| `verification` | ya | `draft`, `reviewed`, atau `verified` (lihat bagian 4). |
| `tags` | tidak | Kata kunci pencarian kurasi; duplikat dan kosong dibuang otomatis. (Tag pribadi pengguna disimpan terpisah di DataStore.) |
| `sections[]` | ya | Minimal satu bagian. Setiap bagian wajib punya `title` dan minimal satu `bait`. Untuk `kitab_maulid`, tiap section = bab/fasl kitab. |

#### Arti `kind`

| `kind` | Menu di aplikasi | Bentuk konten |
|---|---|---|
| `sholawat` | Sholawat Lengkap (Teks Hadroh) | Satu bacaan sholawat; wajib punya `jenis`. |
| `kitab_maulid` | Kitab Maulid | Satu bacaan = satu kitab; `sections[]` = bab (mis. `BAB 1 · ...`). Tanpa `jenis`. |
| `mahallul_qiyam` | Mahallul Qiyam | Satu bacaan per versi (mis. Diba'i, Simtudduror). Tanpa `jenis`. |
| `rotib` | Rotib | Satu bacaan per versi (mis. Rotibul Haddad, Rotibul Attas). Tanpa `jenis`. |
| `yasin_tahlil` | Yasin & Tahlil | Satu bacaan per teks (Surat Yasin, Tahlil). Tanpa `jenis`. |

#### Arti `jenis` (khusus `kind=sholawat`)

| `jenis` | Chip di Sholawat Lengkap | Isi |
|---|---|---|
| `suluk` | Suluk | Teks suluk/syair Jawa. |
| `arab` | Arab | Teks Arab (boleh dengan Latin & terjemahan). |
| `lokal` | Lokal | Teks/lirik Indonesia atau daerah. |

### 2.3 Bait (`sections[].bait[]`)

| Field | Wajib | Aturan |
|---|---|---|
| `number` | ya | Nomor urut bait dalam section, bilangan bulat ≥ 1, urut menaik tanpa duplikat. |
| `shadr` | ya | Teks utama / hemistich kanan (berharakat bila tersedia); untuk teks prosa/salawat utuh, seluruh teks Arab ditaruh di sini. Tidak boleh kosong. |
| `ajuz` | tidak | Hemistich kiri untuk bait qasidah berpasangan; kosong/tidak ditulis untuk prosa atau baris tunggal. |
| `latin` | tidak | Transliterasi Latin untuk bait tersebut; boleh kosong/tidak ditulis bila sumber belum menyediakan. Jangan dicampur dengan terjemahan. |
| `translation` | tidak | Terjemahan Indonesia untuk bait tersebut; boleh kosong/tidak ditulis bila sumber belum menyediakan. |

Semua field teks di-trim saat parsing. Validasi menolak `id` duplikat, `kind`/`jenis`/status tak dikenal, `jenis` hilang untuk `sholawat`, `jenis` hadir untuk kind lain, bagian tanpa bait, `number` ≤ 0 atau tidak urut menaik, `shadr` kosong, dan paket tanpa bacaan. `ajuz`, `latin`, dan `translation` boleh kosong.

**Contoh bait qasidah:**

```json
{
  "title": "Bait pembuka",
  "bait": [
    {
      "number": 1,
      "shadr": "مَوْلَايَ صَلِّ وَسَلِّمْ دَائِمًا أَبَدًا",
      "ajuz": "عَلَى حَبِيبِكَ خَيْرِ الْخَلْقِ كُلِّهِمِ",
      "latin": "Mawlaya shalli wa sallim da'iman abadan, 'ala habibika khairil khalqi kullihimi",
      "translation": "Ya Tuhanku, limpahkanlah sholawat dan salam selamanya kepada kekasih-Mu, sebaik-baik seluruh makhluk."
    }
  ]
}
```

Reader menampilkan bait berpasangan (`ajuz` tidak kosong) dengan layout bertingkat atau dua kolom adaptif; bait tanpa `ajuz` (prosa/salawat utuh atau baris tunggal) dirender satu kolom rata kanan. Detail: [`sholawat-bait-layout.md`](sholawat-bait-layout.md).

---

## 3. Pencarian, filter, dan normalisasi (Rust)

Semua pencarian katalog terjadi di `sholawat-engine` (`SholawatLibrary.search`), bukan di UI.

- **Daftar per kind/jenis:** `SholawatLibrary.readings(kind, jenis)` memfilter sesuai urutan paket. `SholawatCatalog.readings(kind, jenis)` di Kotlin meneruskan keduanya.
- **Pencarian** (`search`) tetap lintas semua bacaan; pemanggil memfilter `kind`/`jenis`/tag sesuai konteks layar.
- **Huruf Latin:** lowercase, tanda baca menjadi pemisah spasi, diakritik Latin umum dilipat (`Qaṣīdah` menjadi `qasidah`). Sinonim Nusantara dikelompokkan, misal `sholawat/shalawat/salawat/solawat/selawat`, `syifa/shifa`, `bushiri/busiri`, `nariyah/naariyah`, `tafrijiyah/tafrijiah`, `maulid/mawlid`, `qasidah/kasidah`.
- **Huruf Arab:** harakat/tatweel dibuang, bentuk alef (`أ إ آ ٱ`) disamakan menjadi `ا`, `ى/ي/ئ` disamakan, `ة/ه` disamakan, angka Arab dinormalkan. Query `اللهم صل على محمد` cocok dengan teks berharakat.
- **Multi-kata:** semua kata query harus cocok (AND).
- **Urutan skor:** judul persis > judul > tag > penulis > ringkasan > judul bagian > transliterasi Latin > terjemahan. Query kosong mengembalikan seluruh katalog sesuai urutan paket.
- Query yang mengandung huruf Arab otomatis mencari di korpus Arab.

Tips kurasi: isi `tags` dengan istilah yang lazim diucapkan pengguna (nama lain bacaan, tokoh, tema) agar pencarian mudah.

---

## 4. Alur impor dan verifikasi konten

### 4.1 Menambah atau mengubah bacaan

1. Edit paket kategori terkait di `content/majmuk/<packId>.json` (mis. `sholawat-lengkap.json`). Untuk kategori lain, tambahkan file baru dengan `kind` yang sesuai; untuk menghapus bacaan resmi buat `content/majmuk/<packId>.removed.json`.
2. Naikkan `packageVersion` dan perbarui `updatedAt`, lalu jalankan `scripts/build-majmuk-manifest.ps1` untuk memperbarui `content/majmuk/manifest.json` (sha256, ukuran, removedIds).
3. Jalankan validasi dan test:
   ```powershell
   cd rust-core
   cargo test --workspace
   ```
   Test `shipped_package_is_valid_draft_schema_v3` memvalidasi paket asli (schema v3, seluruh edisi awal `kind=sholawat` + `jenis=arab`, semua `draft`, nomor bait urut, `shadr` terisi, dan bait Burdah berpasangan `shadr`/`ajuz`) serta mengecek beberapa query pencarian. `sholawat-engine` juga menguji validasi `kind`/`jenis` lewat fixture.
4. Build ulang:
   - Jika hanya mengubah JSON konten di GitHub: tidak perlu build APK — cukup push JSON + manifest baru; pengguna mengunduh ulang dari aplikasi.
   - Jika mengubah tipe/engine Rust: regenerate binding (`scripts/generate-uniffi-bindings.ps1`) dan build ulang library Android (`scripts/build-rust-android.ps1`) sebelum build APK.
5. Uji manual di perangkat fisik: katalog, chip jenis, pencarian, reader, bookmark, favorit, riwayat, majelis.

### 4.2 Status verifikasi

| Status | Arti | Syarat |
|---|---|---|
| `draft` | Draf internal, belum direview. | Boleh dibundel untuk pengujian, tetapi UI wajib menampilkan label draf dan paket tidak boleh diklaim terverifikasi. |
| `reviewed` | Sudah dicek satu reviewer konten. | Reviewer mencatat nama/tanggal, rujukan yang dipakai (mushaf/kitab), dan temuan di log review. |
| `verified` | Siap rilis. | Dua reviewer atau reviewer + pembimbing ilmu agama menyetujui teks, harakat, transliterasi, terjemahan, sumber, dan atribusi. |

Aturan saat ini:

- Semua bacaan edisi awal **wajib** berstatus `draft`; test Rust akan gagal bila ada bacaan berstatus selain `draft` (penjaga sampai proses review tersedia).
- Reader menampilkan kartu **Sumber & atribusi** di akhir bacaan dan label `Draf, belum direview` di katalog/reader.
- Jangan menaikkan status sebelum catatan review nyata ada. Jangan mengarang nama reviewer, kitab rujukan, atau klaim keabsahan.

### 4.3 Log review (template)

Simpan catatan review di `docs/product/sholawat-review-log.md` saat review dimulai. Format minimal:

```text
| Tanggal | Reading ID | Status | Reviewer | Rujukan | Catatan |
|---|---|---|---|---|---|
| YYYY-MM-DD | sholawat-tibbil-qulub | draft → reviewed | (nama) | (kitab/halaman) | (temuan) |
```

---

## 5. Kondisi edisi saat ini (`0.5.0-draft`, skema v3)

Tersedia online di `content/majmuk/sholawat-lengkap.json` (diunduh dari manifest GitHub, **tidak dibundel di APK**): **274 bacaan, semuanya `kind=sholawat`, status `draft`, 2.928 bait**, dengan struktur `sections[].bait[]` eksplisit (`number`, `shadr`, `ajuz`, `latin`, `translation`):

- **256 sholawat tunggal** (`jenis=arab`, ID `tunggal-<slug>`) — 2.757 bait; diambil dari `sholawat/tunggal/*.json` repositori GitHub [`afaf-tech/sholawat-json`](https://github.com/afaf-tech/sholawat-json) (MIT, © Fatih Al Fikri), diunduh langsung dari GitHub (bukan CDN/API).
- **18 suluk** (`jenis=suluk`, ID `suluk-<slug>`) — 171 bait; diambil dari `sholawat/suluk/*.json` repositori yang sama.
- Teks Arab dinormalkan (NFKC, `ی/ک → ي/ك`, `ﷲ/ﷺ` diurai ke ejaan Arab standar); harakat dari sumber dipertahankan. Bait dipecah dari pemisah sumber (`—` antar-bait, `۞`/`*`/`۝` antar-hemistich, baris baru untuk Alqolbu Mutayyam); penanda `*`/`۞`/`۝` pada latin & terjemahan diseragamkan menjadi `—`.
- Sumber/atribusi tiap bacaan mencantumkan sumber asli (`terjemahkitab.com`, `qasidah.nuonline.id`, `kitabkuning.id`, `dutaislam.or.id`, `jabar.nu.or.id`, dst.), penerjemah, penyampai, dan path file di repo `afaf-tech/sholawat-json`.
- **Kekurangan di data sumber (dibiarkan kosong, bukan placeholder):** 332 bait belum ada terjemahan Indonesia dan 25 bait belum ada transliterasi Latin (terutama lanjutan bait dari stanza multi-bait); 12 bacaan tanpa nama terjemahan memakai judul Latin. Semua tetap `draft`, belum direview ahli.
- **Riwayat pembersihan konten (kumulatif di `removed.json` = 80 id):**
  - 22 id uji `rea-majmukSholawat` v0.2.1-draft (Arab salah) → dihapus.
  - 50 id `qosidah-*` Thobiby Qolby v0.3.0-draft (tanpa harakat) → dihapus.
  - 8 bacaan contoh awal v0.4.0-draft (`sholawat-ibrahimiyah`, `sholawat-tibbil-qulub`, `sholawat-nariyah`, `sholawat-munjiyat`, `sholawat-fatih`, `qasidah-burdah`, `maulid-simtudduror`, `majelis-ya-nabi-salam-alaika`) → dihapus; ID baru memakai awalan `tunggal-`/`suluk-` sehingga tidak bentrok dengan `removedIds`.

Belum diimpor / masih menunggu kurasi:

- Kitab Burdah, Diba, dan Simtudduror dari repo yang sama (tersedia di folder `sholawat/burdah`, `sholawat/diba`, `sholawat/simtudduror`) — belum masuk paket ini.
- Konten untuk menu **Kitab Maulid** (`kind=kitab_maulid`), **Mahallul Qiyam**, **Rotib**, dan **Yasin & Tahlil** — belum ada paketnya di manifest.
- Bacaan `jenis=lokal` — chip sudah tersedia; isinya menyusul.
- Audio sholawat/majelis (butuh lisensi terpisah).

Semua transliterasi dan terjemahan pada edisi saat ini adalah draf dan belum direview ahli.

---

## 6. Lisensi font

Font bacaan Arab **Amiri** (Regular + Bold), font bacaan Arab pilihan kedua **Scheherazade New** (Regular + Bold), dan font Latin **Plus Jakarta Sans** (variable) dibundel dari Google Fonts dengan lisensi SIL Open Font License 1.1. Salinan lisensi ada di [`licenses/amiri-OFL.txt`](../../licenses/amiri-OFL.txt), [`licenses/scheherazade-new-OFL.txt`](../../licenses/scheherazade-new-OFL.txt), dan [`licenses/plus-jakarta-sans-OFL.txt`](../../licenses/plus-jakarta-sans-OFL.txt). Pemilihan font Arab diatur pembaca di sheet Tampilan bacaan (default Amiri). Font UI Arab Noto Naskh Arabic belum dibundel; sementara memakai Amiri.
