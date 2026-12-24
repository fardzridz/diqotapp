# Pengunduh Video — Add-on Rust Murni

Fitur **Pengunduh Video** di tab **Download** Modul Alhan. Alurnya sengaja dibuat mirip
add-on Video Downloader AbsentMotion: pengguna mengunduh add-on sekali saat pertama memakai,
lalu bisa menempel link dan menyimpan video/audio. Bedanya, **seluruh mesinnya Rust murni**
(tidak ada Python/yt-dlp).

## Arsitektur

```
APK (kecil)                                   Add-on (diunduh sekali, Rust juga)
┌─────────────────────────────────────┐       ┌──────────────────────────────────────┐
│ UI Compose (tab Download)           │       │ content/downloader/addon-<abi>.so    │
│ VideoDownloaderController (Kotlin)  │       │  crate: diqot-downloader-addon       │
│ Core: MediaExtractor/MediaMuxer     │       │  • probe (ytdown: YouTube, TikTok,   │
│ Host Rust (diqot-bindings):         │ dlopen│    Instagram, X/Twitter, Reddit)     │
│  • loader libloading + cek SHA/ABI  │──────>│    (tafas: Vimeo, Twitch + HLS/mux)  │
│  • UniFFI: downloaderProbe/Start/   │       │  • pilih format & unduh (reqwest +   │
│    Progress/Cancel/AddonCheck       │       │    tokio + rustls)                   │
│                                     │       │  • decipher JS embedded (boa_engine) │
└─────────────────────────────────────┘       └──────────────────────────────────────┘
```

- **Host Rust** (`rust-core/crates/bindings/src/downloader.rs`): memuat `.so` add-on lewat
  `libloading` (`dlopen`), memanggil ABI C (`diqot_addon_version`, `diqot_addon_probe`,
  `diqot_addon_download`, `diqot_addon_free`), menjalankan unduhan di thread latar dan
  mengekspos progres via UniFFI (`downloaderAddonCheck`, `downloaderProbe`,
  `downloaderStart`, `downloaderProgress`, `downloaderCancel`).
- **Add-on Rust** (`rust-core/crates/downloader-addon`): crate `cdylib` berisi dua mesin:
  `ytdown` (YouTube/TikTok/Instagram/X/Reddit + `boa_engine` untuk cipher JS) dan `tafas`
  (Vimeo & Twitch, termasuk HLS→MP4 dan mux MP4 Rust murni). Semua respons JSON
  (`{"ok":true,"data":...}` / `{"ok":false,"error":"..."}`).
- **Penggabungan & simpan** (`VideoDownloaderMedia.kt`): video-only + audio-only digabung
  dengan `MediaExtractor`/`MediaMuxer` Android (stream copy, tanpa FFmpeg — pendekatan yang
  sama dengan AbsentMotion), lalu dipublikasikan ke MediaStore:
  `Movies/Diqot` (video) atau `Music/Diqot` (audio).

## Alur add-on
1. Buka **Alhan → Download**. Bagian **Pengunduh Video** tampil di atas daftar unduhan musik.
2. Saat belum terpasang muncul tombol **Unduh add-on (±X MB)** → dialog konfirmasi.
3. App mengambil `content/downloader/addon-manifest.json` (`VideoDownloaderDefaults.MANIFEST_URL`,
   GitHub raw repo `fardzridz/diqotapp`), memilih artefak sesuai `Build.SUPPORTED_ABIS`
   (`arm64-v8a`, `armeabi-v7a`, `x86_64`), mengunduh `.so`, memverifikasi **ukuran + SHA-256**,
   menyimpan di `filesDir/downloader/addon-<abi>.so`, lalu memuatnya lewat host Rust.
4. Bila manifest utama gagal dan build **debuggable**, dicoba fallback server lokal:
   `http://10.0.2.2:8765/addon-manifest.json` (emulator) lalu
   `http://localhost:8765/addon-manifest.json` (HP asli dengan `adb reverse tcp:8765 tcp:8765`).
   Cleartext hanya diizinkan untuk loopback (`10.0.2.2`, `localhost`, `127.0.0.1`) lewat
   `network_security_config`.
5. Add-on bisa dihapus kapan saja dari bagian Pengunduh Video. **Update harian otomatis**
   (setara `updateIfDue` AbsentMotion): maksimal 1×/24 jam app memeriksa manifest; bila ada
   versi baru, artefak diunduh ke `addon-<abi>.so.next` (SHA-256), lalu ditukar saat start
   berikutnya dengan cadangan `.prev` dan **rollback otomatis** bila versi baru gagal dimuat.

## Format manifest
```json
{
  "format": 1,
  "version": "1.0.3",
  "releasedAt": "2026-12-24",
  "artifacts": {
    "arm64-v8a":  { "url": "addon-arm64-v8a.so",  "sha256": "<64 hex>", "sizeBytes": 14709312 },
    "armeabi-v7a":{ "url": "addon-armeabi-v7a.so","sha256": "<64 hex>", "sizeBytes": 9475004 },
    "x86_64":     { "url": "addon-x86_64.so",     "sha256": "<64 hex>", "sizeBytes": 16716256 }
  }
}
```
`url` boleh relatif terhadap lokasi manifest (mendukung GitHub raw dan server lokal).
Hash aktual ada di `content/downloader/addon-manifest.json` hasil `build-downloader-addon.ps1`.

## Build & pasang artefak
```powershell
# 1. Build add-on 3 ABI + strip + tulis manifest ke content/downloader/
.\scripts\build-downloader-addon.ps1

# 2. Setelah host Rust berubah: regenerasi binding UniFFI + library Android
.\scripts\generate-uniffi-bindings.ps1
.\scripts\build-rust-android.ps1

# 3. Build APK
cd android; .\gradlew.bat :app:assembleDebug
```
Folder `content/downloader/` (manifest + 3 `.so`) sudah di-commit dan di-push ke `main` repo
`fardzridz/diqotapp`; perangkat lain mengunduh add-on langsung dari URL produksi
`https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/downloader/addon-manifest.json`
(versi aktif `1.0.3`). Setiap kali artefak add-on diubah, jalankan ulang skrip di atas, commit,
dan push agar hash di manifest ikut terbarui.

## Fitur UI (tab Download)
- Kartu add-on: status memuat / belum terpasang (tombol unduh + ukuran) / progres unduh /
  siap (versi, perbarui, hapus add-on) / error + coba lagi.
- Input link + tombol **Tempel** (clipboard) + **Hapus link**; deteksi otomatis link
  YouTube/TikTok/Instagram/X/Reddit (debounce 500 ms).
- Pratinjau: thumbnail, judul, situs · durasi · jenis, jumlah format.
- Pilihan mode: **Video + audio**, **Video saja**, **Audio saja**.
- Pilihan kualitas: label resolusi/fps atau bitrate + detail codec/container + estimasi
  ukuran; default ≤1080p (audio: bitrate tertinggi).
- Progres unduh (persen/byte), tombol **Batal**, status "Menggabungkan & menyimpan…",
  hasil tersimpan (nama file, lokasi `Movies/Diqot`/`Music/Diqot`, ukuran), pesan error.
- **Foreground service `dataSync`** + notifikasi progres dengan aksi **Batal** + wake lock,
  layar tetap menyala selama unduhan di layar Download; bila app di latar saat selesai,
  muncul notifikasi "Unduhan selesai"/"Unduhan tidak selesai" (setara `DownloadRun`).
- Filter **AV1**: format AV1 hanya ditawarkan bila perangkat punya dekoder AV1 hardware
  (setara `av1Hardware` AbsentMotion).
- Audio-only: bila tidak ada stream audio terpisah, otomatis mengambil audio dari format
  progresif (label "Kualitas asli", diekstrak via MediaExtractor/MediaMuxer).
- Daftar **Didukung** + **Dukungan sebagian** yang bisa diketuk untuk melihat limitnya,
  plus pengingat hak cipta.

## Batasan saat ini
- Playlist/collection belum didukung (add-on mengembalikan pesan untuk playlist; tempel link
  satu video).
- Konten yang butuh login/cookie (Instagram/TikTok/X/Reddit tertentu) akan gagal dengan pesan
  (AbsentMotion juga tidak menyediakan input cookie/login).
- Extractor yang ada: **7 situs** — YouTube, TikTok, Instagram, X, Reddit (`ytdown`) serta
  Vimeo & Twitch (`tafas`). Situs AbsentMotion yang belum ada extractor Rust-nya: Facebook,
  Pinterest, Dailymotion, Threads, Bluesky, Snapchat. (Vimeo dapat terblokir DNS ISP tertentu;
  Twitch didukung untuk clip/VOD.)
- Audio-only non-AAC tetap disimpan asli (`.webm`), belum di-reencode ke AAC `.m4a` seperti
  AbsentMotion; postingan foto belum didukung.
