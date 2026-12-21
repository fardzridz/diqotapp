# Pipeline Konten Buku Sholawat

> **Catatan:** dokumen ini menjelaskan skema v1 yang masih berlaku sampai Tahap 1 revamp dikerjakan. Rencana skema v2 (`kind` + `jenis`, tanpa `category`) ada di [`sholawat-revamp-plan.md`](sholawat-revamp-plan.md) §6.

**Status:** v1 (skema `schemaVersion: 1`)  
**Sumber tunggal:** `content/sholawat/buku-sholawat-id-v1.json`  
**Edisi awal:** `0.1.0-draft`, 8 bacaan, 11 potongan, semuanya berstatus `draft`.

Dokumen ini menjelaskan cara paket konten Buku Sholawat disimpan, divalidasi, dicari, dan diperbarui.

---

## 1. Alur besar

```text
content/sholawat/buku-sholawat-id-v1.json
        │
        ├── cargo test --workspace (Rust) ── validasi skema + pencarian nyata
        │
        └── Android sourceSets (feature:sholawat) ── dibundel ke APK sebagai assets/sholawat/...
                    │
                    ▼
        SholawatRepository (Kotlin) membaca assets
                    │
                    ▼
        SholawatNativeBridge.open(json)  ── UniFFI ──▶ SholawatLibrary (Rust)
                                                         parse + validasi + indeks cari
                    ▼
        Katalog, pencarian, detail bacaan dilayani Rust core
```

- Konten bersifat **read-only** di perangkat dan tidak butuh internet.
- Data pengguna (favorit, bookmark, riwayat, preferensi baca, daftar majelis) **tidak** masuk paket konten; semuanya disimpan lokal di DataStore `far_fajr_sholawat`.
- Setiap bacaan punya `id` stabil. Jangan mengganti `id` bacaan yang sudah dirilis karena bookmark, favorit, riwayat, dan daftar majelis pengguna merujuk ke `id` tersebut.

---

## 2. Skema paket (`schemaVersion: 1`)

Semua field memakai camelCase. Parser Rust memakai `deny_unknown_fields`, jadi typo nama field akan ditolak, bukan diam-diam diabaikan.

### 2.1 Metadata paket

| Field | Wajib | Aturan |
|---|---|---|
| `schemaVersion` | ya | Harus `1`. Versi lain ditolak sampai engine diperbarui. |
| `packageId` | ya | Slug paket, edisi awal `buku-sholawat-id`. |
| `packageVersion` | ya | Semver + penanda status, misal `0.1.0-draft`. Naikkan setiap konten berubah. |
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
| `category` | ya | Salah satu: `maulid`, `qasidah`, `majelis`, `harian`, `pilihan`. |
| `summary` | ya | Ringkasan singkat untuk kartu katalog (disarankan 1 kalimat). |
| `author` | ya | Penyusun atau penisbatan; tulis jujur bila masih umum, misal `Teks masyhur di pesantren Nusantara`. |
| `source` | ya | Sumber teks/rujukan dan catatan bila redaksi belum diverifikasi. |
| `attribution` | ya | Siapa yang membuat transliterasi/terjemahan dan statusnya. |
| `license` | ya | Status lisensi teks dan terjemahan. |
| `verification` | ya | `draft`, `reviewed`, atau `verified` (lihat bagian 4). |
| `tags` | tidak | Kata kunci pencarian; duplikat dan kosong dibuang otomatis. |
| `sections[]` | ya | Minimal satu bagian. Setiap bagian wajib punya `title` dan minimal satu passage. |

### 2.3 Potongan bacaan (`sections[].passages[]`)

| Field | Wajib | Aturan |
|---|---|---|
| `arabic` | ya | Teks Arab asli, boleh berharakat. |
| `latin` | ya | Transliterasi Latin. Jangan dicampur dengan terjemahan. |
| `translation` | ya | Terjemahan Indonesia. |

Semua field teks di-trim saat parsing dan ditolak bila kosong. Validasi juga menolak `id` duplikat, kategori/status tak dikenal, bagian tanpa passage, dan paket tanpa bacaan.

---

## 3. Pencarian dan normalisasi (Rust)

Semua pencarian terjadi di `sholawat-engine` (`SholawatLibrary.search`), bukan di UI.

- **Huruf Latin:** lowercase, tanda baca menjadi pemisah spasi, diakritik Latin umum dilipat (`Qaṣīdah` menjadi `qasidah`). Sinonim Nusantara dikelompokkan, misal `sholawat/shalawat/salawat/solawat/selawat`, `syifa/shifa`, `bushiri/busiri`, `nariyah/naariyah`, `tafrijiyah/tafrijiah`, `maulid/mawlid`, `qasidah/kasidah`.
- **Huruf Arab:** harakat/tatweel dibuang, bentuk alef (`أ إ آ ٱ`) disamakan menjadi `ا`, `ى/ي/ئ` disamakan, `ة/ه` disamakan, angka Arab dinormalkan. Query `اللهم صل على محمد` cocok dengan teks berharakat.
- **Multi-kata:** semua kata query harus cocok (AND).
- **Urutan skor:** judul persis > judul > tag > penulis > ringkasan > judul bagian > transliterasi Latin > terjemahan. Query kosong mengembalikan seluruh katalog sesuai urutan paket.
- Query yang mengandung huruf Arab otomatis mencari di korpus Arab.

Tips kurasi: isi `tags` dengan istilah yang lazim diucapkan pengguna (nama lain bacaan, tokoh, tema) agar pencarian mudah.

---

## 4. Alur impor dan verifikasi konten

### 4.1 Menambah atau mengubah bacaan

1. Edit `content/sholawat/buku-sholawat-id-v1.json`.
2. Naikkan `packageVersion` dan perbarui `updatedAt`.
3. Jalankan validasi dan test:
   ```powershell
   cd rust-core
   cargo test --workspace
   ```
   Test `shipped_package_is_valid_draft_with_all_categories` memvalidasi paket asli, memastikan semua kategori punya bacaan, dan mengecek beberapa query pencarian.
4. Build ulang APK (tidak perlu regenerate binding UniFFI bila hanya mengubah JSON):
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts/build-android.ps1
   ```
5. Uji manual di perangkat/emulator: katalog, pencarian, reader, bookmark, favorit, riwayat, majelis.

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

## 5. Kondisi edisi awal (`0.1.0-draft`)

Sudah dibundel (8 bacaan, semuanya draf):

- **Harian:** Sholawat Ibrahimiyah, Sholawat Tibbil Qulub, Sholawat Nariyah, Sholawat Munjiyat.
- **Pilihan:** Sholawat Fatih.
- **Qasidah:** Qasidah Burdah, **potongan pembuka saja** (3 bait, karya Imam al-Bushiri; teks lengkap 160 bait belum dibundel).
- **Maulid:** Simtudduror, **satu baris pembuka saja** (teks lengkap belum dibundel).
- **Majelis:** Ya Nabi Salam Alaika (2 bait hadrah masyhur).

Belum dibundel dan masih menunggu kurasi/verifikasi:

- Teks lengkap Qasidah Burdah, Diba, Barzanji, Simtudduror, Qasidah Mudhariyah, dan bacaan majelis lain (Syubbanul Muslimin, Az-Zahir, Ahbabul Musthofa, majelis Nusantara).
- Teks lengkap apa pun yang belum dapat dipastikan redaksinya.
- Audio sholawat/majelis (butuh lisensi terpisah).

Semua transliterasi dan terjemahan pada edisi awal adalah draf internal far-fajr dan belum direview ahli.

---

## 6. Lisensi font

Font bacaan Arab **Amiri** dan font Latin **Inter** dibundel dari Google Fonts dengan lisensi SIL Open Font License 1.1. Salinan lisensi ada di [`licenses/amiri-OFL.txt`](../../licenses/amiri-OFL.txt) dan [`licenses/inter-OFL.txt`](../../licenses/inter-OFL.txt). Font UI Arab Noto Naskh Arabic belum dibundel; sementara memakai fallback sistem.
