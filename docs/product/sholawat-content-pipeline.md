# Pipeline Konten Buku Sholawat

**Status:** v2 (skema `schemaVersion: 2`, `kind` + `jenis`)  
**Sumber tunggal (paket bawaan Sholawat Lengkap):** `content/majmuk/sholawat-lengkap.json` (dulu `content/sholawat/buku-sholawat-id-v1.json`; paket kategori lain di `content/majmuk/<packId>.json` — lihat [`majmuk-content-packs.md`](majmuk-content-packs.md))  
**Edisi saat ini:** `0.3.0-draft`, **58 bacaan** (`kind=sholawat`, `jenis=arab`), 801 potongan, semuanya berstatus `draft` = 8 bacaan contoh awal + 50 qosidah dari Thobiby Qolby (`pecintahabibana.wordpress.com/teks-qosidah/`) yang diunduh lewat manifest Majmuk.

Dokumen ini menjelaskan cara paket konten Buku Sholawat disimpan, divalidasi, dicari, dan diperbarui. Rencana besar revamp fitur Sholawat ada di [`sholawat-revamp-plan.md`](sholawat-revamp-plan.md).

---

## 1. Alur besar

```text
content/majmuk/sholawat-lengkap.json (paket bawaan; paket lain lewat manifest)
        │
        ├── cargo test --workspace (Rust) ── validasi skema + pencarian nyata
        │
        └── Android sourceSets (feature:sholawat) ── dibundel ke APK sebagai assets/majmuk/sholawat-lengkap.json
                    │
                    ▼
        SholawatRepository (Kotlin) membaca aset bawaan + paket terpasang di files/majmuk/packs/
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

---

## 2. Skema paket (`schemaVersion: 2`)

Semua field memakai camelCase. Parser Rust memakai `deny_unknown_fields`, jadi typo nama field (termasuk field lama `category`) akan ditolak, bukan diam-diam diabaikan. Engine hanya menerima `schemaVersion: 2`.

### 2.1 Metadata paket

| Field | Wajib | Aturan |
|---|---|---|
| `schemaVersion` | ya | Harus `2`. Versi lain ditolak. |
| `packageId` | ya | Slug paket, edisi awal `buku-sholawat-id`. |
| `packageVersion` | ya | Semver + penanda status, misal `0.2.0-draft`. Naikkan setiap konten berubah. |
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
| `sections[]` | ya | Minimal satu bagian. Setiap bagian wajib punya `title` dan minimal satu passage. Untuk `kitab_maulid`, tiap section = bab kitab. |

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

### 2.3 Potongan bacaan (`sections[].passages[]`)

| Field | Wajib | Aturan |
|---|---|---|
| `arabic` | ya | Teks Arab asli, boleh berharakat. |
| `latin` | ya | Transliterasi Latin. Jangan dicampur dengan terjemahan. |
| `translation` | ya | Terjemahan Indonesia. |

Semua field teks di-trim saat parsing dan ditolak bila kosong. Validasi juga menolak `id` duplikat, `kind`/`jenis`/status tak dikenal, `jenis` hilang untuk `sholawat`, `jenis` hadir untuk kind lain, bagian tanpa passage, dan paket tanpa bacaan.

**Pemisah hemistich bait (khusus tampilan Arab):** untuk passage berbentuk bait qasidah (shadr/ajuz), tulis kedua hemistich dalam satu string `arabic` dengan pemisah `۞` (U+06DE, dipakai draf Burdah/Simtudduror/Ya Nabi), `*`, atau `|`. Reader (`splitArabicHemistichs`) akan memecahnya menjadi shadr (kanan) dan ajuz (kiri) lalu menampilkan layout bertingkat atau dua kolom secara adaptif. Passage prosa/salawat utuh **tanpa** pemisah tetap dirender satu kolom rata kanan. Beberapa bait boleh dipisah baris baru (`\n`) dengan masing-masing baris memakai pemisah. Detail: [`sholawat-bait-layout.md`](sholawat-bait-layout.md).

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
   Test `shipped_package_is_valid_draft_schema_v2` memvalidasi paket asli (schema v2, seluruh edisi awal `kind=sholawat` + `jenis=arab`, semua `draft`) dan mengecek beberapa query pencarian. `sholawat-engine` juga menguji validasi `kind`/`jenis` lewat fixture.
4. Build ulang:
   - Jika hanya mengubah JSON konten: `powershell -ExecutionPolicy Bypass -File scripts/build-android.ps1`.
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

## 5. Kondisi edisi saat ini (`0.3.0-draft`)

Sudah dibundel di paket `content/majmuk/sholawat-lengkap.json`: **58 bacaan, semuanya `kind=sholawat`, `jenis=arab`, status `draft`, 801 potongan**:

- **8 bacaan contoh awal:** Sholawat Ibrahimiyah, Sholawat Tibbil Qulub, Sholawat Nariyah, Sholawat Munjiyat, Sholawat Fatih, Qasidah Burdah (potongan pembuka), Simtudduror (satu baris pembuka), Ya Nabi Salam Alaika.
- **50 qosidah dari halaman Thobiby Qolby** (`https://pecintahabibana.wordpress.com/teks-qosidah/`, diambil 50 entri pertama daftar situs, ber-ID awalan `qosidah-`): A'rif Bihubbillah, Abaz-Zahro, Addinu Lana, Adimishsholata 'Alal Habib, Aghitsna Ya Rasulallah, Ahbaabi Ya Ahbaabi, Ahdhiru Qulubakum (Maulid ad-Diba'i), Ahlan Wa Sahlan Binnabi, Ahmad Ya Habibi, Ahmad Ya Habibi (Ya Abaz-Zahro), Ahmad Ya Rosyiqol Qod, 'Aini Lighoiri Jamalikum, 'Ainul 'Uyun Muhammad, Ajib Da'iyal Maula, Ajmal Dzikro, Ajmaltu Fi Washfil Habibi (Simtudduror), Aktsir Bidzikrillah, Aktsir Ukhoyya, Al-Islam Sallim Ya Salam, Ala Ya Allah Binadhroh, Ala Ya Allah Ya Robb, Ala Ya Rosulallah, 'Alaika Bitaqwallah, 'Alaina, 'Alal Madinah, Alfa Salam, Alfa Shollallah, Alhamdulillah, Alhamdulillahil Qowiyyi Sulthonuh (Simtudduror), Alhamdulillahil Qowiyyil Gholib (Maulid ad-Diba'i), Al-Kaunu Adlo'a, Allah Allah Almadad, Allah Allah Ya Qoshid Baitallah, Allahu Allah Lamma Nadani, Allahu Allah (Allah Allah Al-Madad), Allahu Allahu Shofat Lii, Allah Allah Washsholatu 'Alal Mukhtar, Allah Allahu Ya Allah Ya Robbi Sholli 'Alal Mukhtar, Allahu Robbi, Allahu Binurihi Tajalla, Allohumma Sholli Wasallim 'ala, Alqolbu Mutayyam, Al-Hijrah, Al-Jannatu Wa Na'imuha Sa'dun (Maulid al-Barzanji), Al-Madad, Amin Tadzakkuri Jiiroonin Bidzii Salami (Qasidah Burdah), An Tudkhilana Robbil Jannah, Ana Masyghulun bi Laila, Anal Faqiiru Ilaika Ya Robb, Ana Dhoifak.
- **Teks:** Arab, transliterasi, dan terjemahan disalin dari halaman sumber; normalisasi Arab sebatas NFKC, `گ/ک → ك`, `ی → ي`, dan penyeragaman pemisah hemistich `۞`. Sumber/atribusi tiap bacaan mencantumkan judul halaman + URL postingan Thobiby Qolby.
- **Belum lengkap di sumber:** 9 qosidah belum memiliki terjemahan di halaman sumber dan 2 qosidah hanya sebagian (Basmalah, refrain) — diberi penanda `(terjemahan belum tersedia di sumber)`. Semua bacaan tetap `draft` dan belum direview ahli.
- **22 id uji lama** dari v0.2.1-draft (hasil ekstraksi `rea-majmukSholawat` yang Arabnya salah) dihapus dan dicatat di `content/majmuk/sholawat-lengkap.removed.json` → `removedIds` manifest agar perangkat lama ikut bersih saat merge Model B.

Belum dibundel dan masih menunggu kurasi/verifikasi:

- Teks lengkap Qasidah Burdah (160 bait), Diba, Barzanji, Simtudduror, Qasidah Mudhariyah, dan bacaan majelis lain (Syubbanul Muslimin, Az-Zahir, Ahbabul Musthofa, majelis Nusantara) di luar potongan yang sudah ada.
- Konten untuk menu **Kitab Maulid** (`kind=kitab_maulid`), **Mahallul Qiyam**, **Rotib**, dan **Yasin & Tahlil** — menu sudah didukung skema & engine, isinya kosong sampai ada teks terkurasi.
- Bacaan `jenis=suluk` dan `jenis=lokal` — chip sudah tersedia; isinya menyusul.
- Audio sholawat/majelis (butuh lisensi terpisah).

Semua transliterasi dan terjemahan pada edisi saat ini adalah draf dan belum direview ahli.

---

## 6. Lisensi font

Font bacaan Arab **Amiri** (Regular + Bold), font bacaan Arab pilihan kedua **Scheherazade New** (Regular + Bold), dan font Latin **Plus Jakarta Sans** (variable) dibundel dari Google Fonts dengan lisensi SIL Open Font License 1.1. Salinan lisensi ada di [`licenses/amiri-OFL.txt`](../../licenses/amiri-OFL.txt), [`licenses/scheherazade-new-OFL.txt`](../../licenses/scheherazade-new-OFL.txt), dan [`licenses/plus-jakarta-sans-OFL.txt`](../../licenses/plus-jakarta-sans-OFL.txt). Pemilihan font Arab diatur pembaca di sheet Tampilan bacaan (default Amiri). Font UI Arab Noto Naskh Arabic belum dibundel; sementara memakai Amiri.
