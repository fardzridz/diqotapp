# Paket Konten Majmuk (per kategori, Model B)

**Status:** selesai — 5 paket konten terpisah + manifest pusat + unduh/perbarui/hapus dari UI + merge per-ID (Model B) + `removedIds` eksplisit. Hosting manifest: `https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/majmuk/manifest.json` (repo GitHub `fardzridz/diqotapp` sudah **public**; branch `hosting-test` berisi paket uji online). Terverifikasi online di HP fisik.  
**Tanggal:** 23 Desember 2026  
**Terkait:** [`sholawat-content-pipeline.md`](sholawat-content-pipeline.md) (skema konten v2), [`music-module-plan.md`](music-module-plan.md) (pola unduh modul Alhan yang ditiru).

Dokumen ini menjelaskan paket konten di tab **Majmuk** menggantikan satu file bundel tunggal: tiap kategori (`Sholawat Lengkap`, `Kitab Maulid`, `Mahallul Qiyam`, `Rotib`, `Yasin & Tahlil`) punya paket JSON sendiri yang bisa diunduh dan diperbarui tanpa rilis APK.

---

## 1. Daftar paket (1 paket = 1 `SholawatKind`)

| `packId` | `kind` | Judul | Awal di perangkat |
|---|---|---|---|
| `sholawat-lengkap` | `sholawat` | Sholawat Lengkap | **Dibundel** dari aset `majmuk/sholawat-lengkap.json` (v0.3.0-draft: 58 bacaan draf) — bisa diperbarui dari manifest |
| `kitab-maulid` | `kitab_maulid` | Kitab Maulid | Belum terpasang → gate unduh di halaman kategori |
| `mahallul-qiyam` | `mahallul_qiyam` | Mahallul Qiyam | Belum terpasang → gate unduh |
| `rotib` | `rotib` | Rotib | Belum terpasang → gate unduh |
| `yasin-tahlil` | `yasin_tahlil` | Yasin & Tahlil | Belum terpasang → gate unduh |

Deskripsi statis ada di `MajmukPacks.all` (`:core:sholawat/MajmukPacks.kt`). Satu paket hanya boleh memuat bacaan dengan `kind` yang sama (divalidasi Rust saat merge).

## 2. Manifest pusat

Satu file `content/majmuk/manifest.json` di URL statis (konstanta `MajmukDefaults.MANIFEST_URL` di `:core:sholawat` → `https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/majmuk/manifest.json`):

```json
{
  "format": 1,
  "module": "majmuk",
  "updatedAt": "2026-12-23",
  "packs": [
    {
      "id": "sholawat-lengkap",
      "title": "Sholawat Lengkap",
      "kind": "sholawat",
      "version": "0.3.0-draft",
      "releasedAt": "2026-12-23",
      "minAppVersion": "0.2.0",
      "packUrl": "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/majmuk/sholawat-lengkap.json",
      "sha256": "<64 hex>",
      "sizeBytes": 312424,
      "removedIds": ["aantum-tadruna", "... 22 id uji lama ..."]
    }
  ]
}
```

Validasi manifest di Rust (`sholawat_majmuk::parse_manifest`, diekspor sebagai `parse_majmuk_manifest`): `format == 1`, `module == "majmuk"`, `packs` 1–16 entri, `id` slug unik, `title` non-kosong, `kind` dikenal & tidak duplikat antar paket, `version`/`releasedAt`/`minAppVersion` non-kosong, `packUrl` harus `https://`, `sha256` 64 heksadesimal, `sizeBytes` 1–8 MB, `removedIds` id bacaan valid (maks 256, duplikat dibuang).

## 3. Aturan pembaruan — Model B (gabung per ID)

Saat paket baru diunduh, app tidak menimpa paket lama begitu saja. Rust (`merge_package_json`, FFI `sholawat_merge_pack`) membandingkan paket lama dan paket baru per `id` bacaan:

| Kondisi | Tindakan |
|---|---|
| `id` baru (tidak ada di paket lama) | Ditambahkan |
| `id` sama, isi sama/berubah | Isi diambil dari paket baru, posisi lama dipertahankan; favorit/bookmark/riwayat/kumpulan/catatan/tag tetap karena `id` stabil |
| `id` lama tidak ada di paket baru | **Dipertahankan** (tidak dihapus) |
| `id` ada di `removedIds` manifest paket | Dihapus (penghapusan resmi eksplisit) |

- Metadata paket gabungan (`packageId`, `packageVersion`, `title`, `locale`, `updatedAt`, `notes`, `schemaVersion`) diambil dari paket baru.
- Paket baru yang hanya berisi tambahan (mis. 1 bacaan baru) tetap aman: bacaan lama tidak hilang.
- Paket lama yang rusak atau beda `kind` diabaikan sehingga pembaruan tetap bisa memasang paket baru dengan bersih. `packageId` lama boleh berbeda (mis. aset bawaan `buku-sholawat-id` → paket manifest `sholawat-lengkap`).
- Hasil gabungan harus tetap valid: minimal 1 bacaan tersisa, semua bacaan sekind, divalidasi ulang `validate_package`. Paket yang semua bacaannya dihapus lewat `removedIds` akan ditolak.
- Versi paket hasil gabungan (`packageVersion` di JSON) harus sama dengan `version` manifest; jika beda, paket ditolak ("Versi paket konten tidak cocok dengan manifest.").

## 4. Alur di aplikasi

1. **Gate kategori** (`SholawatKindListScreen` + `SholawatPackUi.kt`): bila paket belum terpasang, halaman kategori menampilkan ikon, judul "Paket {Kategori} belum terpasang", penjelasan, tombol **Unduh paket {Kategori}**, progress (FetchingManifest → Downloading %/ukuran → Verifying → Merging), error + **Coba lagi**.
2. **Instalasi**: ambil manifest (atau pakai cache runtime) → unduh paket (batas 8 MB) → cek `sizeBytes` + SHA-256 → merge Rust dengan paket lama (untuk baseline: aset bawaan/ file terpasang) → validasi hasil → tulis atomik `filesDir/majmuk/packs/<packId>.json.part` → rename → simpan metadata di DataStore `diqot_sholawat` (`majmuk_packs_meta_json`) → `invalidateCatalog()`.
3. **Katalog agregat**: `SholawatRepository.catalog()` membuka satu handle Rust per paket (baseline selalu ada + paket terpasang), lalu `SholawatCatalog` menggabungkan `readings`, `search`, `readingsByIds`, `reading` lintas paket. File paket rusak/hilang dibersihkan metadatanya; baseline jatuh ke aset bawaan.
4. **Kartu info paket** di halaman kategori terpasang: versi, jumlah bacaan, tanggal, status bawaan, badge "Pembaruan tersedia", tombol **Perbarui**, **Cek pembaruan**, serta **Hapus paket** (konfirmasi; untuk baseline berubah menjadi **Kembalikan** ke aset bawaan). Data pengguna tidak dihapus.
5. **Hub Majmuk**: tile kategori menampilkan "Belum terunduh · ketuk untuk mengunduh" / "N bacaan" / "Pembaruan tersedia"; kartu unggulan Sholawat Lengkap juga menampilkan status pembaruan.
6. **Pengaturan → Data → Paket Konten Majmuk**: daftar 5 paket dengan status masing-masing, tombol Unduh/Perbarui/Hapus, switch **Perbarui otomatis**, tombol **Cek pembaruan semua paket**, dan info total bacaan terpasang.
7. **Perbarui otomatis**: saat tab Majmuk dibuka (setelah katalog siap), bila switch aktif: cek manifest (TTL 10 menit di memori) lalu diam-diam perbarui paket yang **sudah ada di perangkat** (baseline + paket terpasang) yang versinya lebih lama. Kategori yang belum pernah diunduh tidak dipasang otomatis. Kegagalan jaringan diabaikan (paket lama tetap utuh).
8. **Hapus paket**: file pack + metadata dihapus, katalog di-invalidate; baseline kembali ke aset bawaan. Favorit/riwayat/kumpulan tetap disimpan (ID tetap) dan muncul lagi bila paket dipasang kembali.
9. **Cadangan**: paket konten dan status pemasangannya **tidak** ikut cadangan pengguna (sama seperti modul Alhan); pengaturan, favorit, riwayat, bookmark, kumpulan, catatan, tag, konten kustom tetap ikut `BackupCodec`.

## 5. Pipeline publisher

1. Edit `content/majmuk/<packId>.json` (skema v2, satu `kind` per file). Naikkan `packageVersion` dan `updatedAt`.
2. Untuk menghapus bacaan resmi, buat `content/majmuk/<packId>.removed.json` berisi array id, mis. `["id-lama"]` (kumulatif terhadap versi terpasang pengguna).
3. Jalankan:
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts/build-majmuk-manifest.ps1 -BaseUrl "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/majmuk"
   ```
   Script memvalidasi `schemaVersion: 2`, satu `kind` per file, minimal 1 bacaan, lalu menulis `content/majmuk/manifest.json` berisi `sha256` + `sizeBytes` + `removedIds`.
4. Unggah semua file paket + `manifest.json` ke URL statis; samakan `MajmukDefaults.MANIFEST_URL` dengan URL manifest.
5. Untuk menambah kategori/bacaan baru tidak perlu rilis APK — cukup naikkan versi paket di manifest.

**Konten `main` v0.3.0-draft (23 Des 2026):** setelah 22 bacaan uji hasil ekstraksi `rea-majmukSholawat` di v0.2.1-draft dihapus (lewat `content/majmuk/sholawat-lengkap.removed.json` + `removedIds` manifest, tetap dipertahankan agar perangkat lama ikut bersih), paket diisi ulang dari sumber orisinal **Thobiby Qolby** — `https://pecintahabibana.wordpress.com/teks-qosidah/`. Diambil **50 qosidah pertama** dari daftar situs (A'rif Bihubbillah s.d. Ana Dhoifak): **58 bacaan draf, 801 potongan** = 8 bacaan contoh awal + 50 qosidah baru ber-ID awalan `qosidah-` (mis. `qosidah-addinu-lana`, `qosidah-ahmad-ya-habibi`, `qosidah-amin-tadzakkuri-jiiroonin-bidzii-salami`) agar tidak bentrok dengan 22 id uji lama di `removedIds`. Teks Arab dinormalkan (NFKC, `گ/ک → ك`, `ی → ي`, pemisah hemistich `۞`); transliterasi dan terjemahan diambil dari halaman sumber. **11 qosidah** belum lengkap terjemahannya di sumber (9 di antaranya tanpa terjemahan sama sekali, 2 hanya 1–2 potongan) dan diberi penanda `(terjemahan belum tersedia di sumber)`; semua status tetap `draft` dan belum direview ahli. `sha256=7bc6a463bc6b72940166bbbdda33df0b7d20ee5f87632bb1d1ef594593010ba8`, `sizeBytes=312424`. Script `build-majmuk-manifest.ps1` membaca `sholawat-lengkap.removed.json` sebagai array `removedIds` (22 id); test Rust `shipped_pack_cleans_old_bad_readings_and_keeps_new_qosidah` menyimulasikan merge dari paket v0.2.1-draft berisi 22 id salah → tersisa 58 bacaan yang benar.

**Branch `hosting-test` (paket uji online):** berisi 4 paket kategori dengan 1 bacaan draf berlabel "Uji" (`kitab-maulid.json`, `mahallul-qiyam.json`, `rotib.json`, `yasin-tahlil.json`) dan `sholawat-lengkap.json` **v0.2.1-draft yang hanya membawa 1 bacaan tambahan** (`sholawat-uji-tambahan`) — sengaja tidak menyertakan 8 bacaan lama untuk membuktikan merge Model B dengan baseline aset. Manifest ujinya: `https://raw.githubusercontent.com/fardzridz/diqotapp/hosting-test/content/majmuk/manifest.json`. Branch `main` berisi `sholawat-lengkap` v0.3.0-draft (58 draf: 8 contoh awal + 50 qosidah Thobiby Qolby); 4 paket kategori lain menunggu konten terkurasi.

## 6. Peta file

- Rust: `rust-core/crates/sholawat-engine/src/majmuk.rs` (manifest + merge + serialisasi JSON; 23 tes engine), `lib.rs` (re-export), `rust-core/crates/bindings/src/lib.rs` (`MajmukManifest`, `MajmukPackManifest`, `parse_majmuk_manifest`, `sholawat_merge_pack` + tes FFI).
- Bridge: `android/core/nativebridge/.../SholawatNativeBridge.kt` (`MajmukManifestInfo`, `MajmukPackManifestInfo`, `parseMajmukManifest`, `mergeMajmukPack`).
- Core: `android/core/sholawat/.../MajmukPacks.kt` (descriptor, defaults, model status/task/aksi), `MajmukPackInstaller.kt` (fetcher HTTPS, SHA-256, versi, installer), `MajmukPackCodec.kt` (metadata DataStore), `SholawatCatalog.kt` (katalog agregat multi-handle), `SholawatRepository.kt` (load/hapus/unduh/auto-update/`packsState`). Tes JVM: `MajmukPackInstallerTest` (7 tes).
- UI: `feature/sholawat/.../SholawatPackUi.kt` (gate, progress, kartu info paket + dialog), `SholawatKindListScreen.kt`, `SholawatHubScreen.kt`, `SholawatHubComponents.kt`; `feature/settings/.../SettingsMajmukPackPage.kt`, `SettingsScreen.kt`, `SettingsDataPage.kt`, `SettingsHubPage.kt`.
- App: `DiqotApp.kt` (`packsState`, `MajmukPackActions`, reload katalog saat signature paket berubah, auto-update saat tab Majmuk dibuka), `AppOverlayHost.kt` (teruskan state/aksi ke Pengaturan, daftar kategori, package info Reader per bacaan).
- Konten & script: `content/majmuk/sholawat-lengkap.json` (dulu `content/sholawat/buku-sholawat-id-v1.json`), `content/majmuk/sholawat-lengkap.removed.json` (daftar 22 id uji lama yang dihapus → `removedIds` manifest), `content/majmuk/manifest.json` (contoh hasil), `scripts/build-majmuk-manifest.ps1`.

## 7. Verifikasi

- **Rust:** `cargo test --workspace` 76 tes lulus (24 `sholawat-engine` termasuk 11 tes `majmuk` + tes paket terkirim `v0.3.0-draft`; 11 bindings termasuk tes FFI `parse_majmuk_manifest` + `sholawat_merge_pack`); `cargo fmt --check` & `clippy -D warnings` bersih. Tes `shipped_pack_cleans_old_bad_readings_and_keeps_new_qosidah` membuktikan merge dari paket v0.2.1-draft berisi 22 id salah + `removedIds` 22 id menghasilkan 58 bacaan yang benar.
- **Kotlin JVM:** 132 tes lulus di 22 kelas, termasuk 7 tes `MajmukPackInstallerTest` (perbandingan versi, ukuran/SHA-256, manifest, merge argumen Model B, error jaringan, codec metadata).
- **`scripts/verify.ps1`** lulus (Rust + regenerasi binding + native lib + Gradle `testDebugUnitTest :app:assembleDebug`).
- **Uji HP fisik (Xiaomi 2602DPT53G / Android 17):** hub Majmuk menampilkan tile kategori "Belum terunduh" dan kartu Sholawat Lengkap "8 sholawat"; tap Kitab Maulid membuka gate "Paket Kitab Maulid belum terpasang" + tombol "Unduh paket Kitab Maulid"; Pengaturan → Data → Paket Konten Majmuk menampilkan 5 paket (Sholawat Lengkap "Bawaan aplikasi · v0.2.0-draft · 8 bacaan"), switch Perbarui otomatis, dan tombol Cek pembaruan; simulasi paket terpasang (file `files/majmuk/packs/kitab-maulid.json` + metadata DataStore): hub menampilkan "1 kitab", halaman Kitab Maulid menampilkan kartu info paket ("v1.0.0 · 1 bacaan · 2026-12-23", Cek pembaruan, Hapus paket), bacaan "Maulid Uji" bisa dibuka di Reader, dan Hapus paket → konfirmasi → kembali ke gate dengan file + metadata terhapus sementara riwayat bacaan (`history_json`) tetap tersimpan. Tidak ada `FATAL EXCEPTION`.
- **Uji online (23 Des 2026, branch `hosting-test`):** repo `fardzridz/diqotapp` dijadikan public; APK uji dengan `MANIFEST_URL` branch `hosting-test` dipasang di HP setelah data aplikasi dibersihkan.
  1. Buka tab Majmuk → auto-update mengambil manifest raw GitHub (HTTP 200), mendeteksi `sholawat-lengkap` v0.2.1-draft, mengunduh paket yang **hanya berisi 1 bacaan tambahan**, verifikasi ukuran + SHA-256, lalu Rust merge dengan baseline aset 8 bacaan → hub menampilkan **9 sholawat** dan info `0.2.1-draft · 9 bacaan · 12 potongan` (8 lama tetap, 1 baru masuk; metadata `files/datastore/diqot_sholawat.preferences_pb` mencatat `readingCount: 9`).
  2. Tap tile Kitab Maulid → gate "Paket Kitab Maulid belum terpasang" → tap **Unduh paket Kitab Maulid** → file `files/majmuk/packs/kitab-maulid.json` tersimpan, halaman menampilkan kartu info `v1.0.0 · 1 bacaan · 2026-12-23` + tombol Cek pembaruan / Hapus paket, daftar "Maulid Uji Paket" tampil dan bisa dibuka di Reader.
  3. Pengaturan → Data → Paket Konten Majmuk menampilkan status terpasang: Sholawat Lengkap `v0.2.1-draft · 9 bacaan` (Kembalikan ke bawaan), Kitab Maulid `v1.0.0 · 1 bacaan` (Hapus paket), 3 kategori lain "Belum terunduh"; tombol **Cek pembaruan semua paket** → "Semua paket konten sudah terbaru."; **Hapus paket** via Pengaturan → dialog konfirmasi → file & metadata terhapus, kartu kembali "Belum terunduh" + tombol "Unduh paket".
  4. Sebelum repo public, manifest URL membalas 404 dan UI menampilkan "Gagal mengunduh manifest Majmuk: Server membalas HTTP 404." + "Coba lagi" dengan rapi.
  5. Tidak ada `FATAL EXCEPTION` di logcat. Setelah uji, APK final di-build ulang dengan `MANIFEST_URL` kembali ke `main`; data uji di HP dibersihkan.

## 8. Batasan saat ini

- `MajmukDefaults.MANIFEST_URL` menunjuk ke raw GitHub `fardzridz/diqotapp` branch `main` (`content/majmuk/manifest.json`); repo sudah publik. Branch `hosting-test` berisi paket uji online dan bisa dipakai untuk mencoba alur unduh/update dengan mengubah sementara konstanta ke URL branch tersebut.
- `content/majmuk/` di branch `main` memuat `sholawat-lengkap.json` (v0.3.0-draft, 58 bacaan draf: 8 contoh awal + 50 qosidah Thobiby Qolby) beserta `sholawat-lengkap.removed.json` (22 id uji lama yang dihapus) dan `manifest.json`. 4 paket kategori lain menunggu konten terkurasi (file JSON-nya cukup ditambahkan lalu jalankan script manifest). Paket uji ada di branch `hosting-test`. Transliterasi/terjemahan 50 qosidah baru masih draf dan belum direview ahli; 11 qosidah belum lengkap terjemahannya di sumber.
- Auto-update hanya menyentuh paket yang sudah terpasang; tidak ada unduhan latar saat aplikasi mati.
- Paket konten bukan bagian cadangan pengguna.
