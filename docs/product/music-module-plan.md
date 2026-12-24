# Rencana Modul Alhan (Musik) Diqot

**Status:** v1 selesai — Tahap 0–6 selesai; **pembaruan v3 (24 Des 2026):** lagu yang diketuk langsung diputar tanpa menunggu seluruh daftar (metadata ke antrean Media3, audio di-resolve malas lewat `ResolvingDataSource`), menu lagu (putar setelah ini, tambah di akhir, putar lagu serupa, favorit, playlist, unduh, bagikan) dengan aturan antrean di Rust (`queue_start`, `queue_insert_index`), pemulihan sesi lengkap (metadata antrean, posisi, acak, ulang), saran pencarian + hasil terbaik (`parse_search_suggestions`, `rank_search_results`), beranda **khusus Islami** (Populer Islami & Rilis terbaru Islami dari pencarian bertema Islami yang disaring Rust `filter_islamic_songs`; pencarian biasa tetap bebas), saran pencarian satu baris yang digeser horizontal, kartu "Lanjut putar" dihapus dari beranda karena diwakili mini player, serta putar otomatis lagu serupa (`next` radio `RDAMVM<id>` + `parse_next_response`) dengan sakelar di Pengaturan. Paket modul 1.1.0 memakai pilihan Islami. 41 tes `music-engine` lulus. **Pembaruan v4 (24 Des 2026):** Mini Player kapsul blur cover universal API 26+ (downscale 32x32 + box blur CPU + scrim 45% + border tipis), menyatu dengan BottomNav saat scroll ke bawah (`DiqotMorphBottomBar`: expanded tetap Beranda terpisah + kapsul 3 tab dengan Mini Player 8 dp di atasnya; collapsed menjadi satu kapsul `[ikon tab aktif | Mini Player]`), inset bawah 188 dp, fade scrim 96 dp di belakang bar, `NestedScrollConnection` ambang 12 dp dengan guard konten pendek, dan `snap()` saat animasi dimatikan. **Pembaruan v5 (24 Des 2026):** Mini Player dapat ditutup dengan geser ke bawah (hentikan audio, kosongkan antrean, hapus sesi tersimpan, bar mekar kembali) atau tombol Tutup pemutar di Sedang Diputar; ketuk atau geser ke atas Mini Player membuka Sedang Diputar dengan transisi mekar dari bawah (`OverlayMotion.Expand`, scale + slide dari bottom center). **Pembaruan v6 (24 Des 2026):** halaman Sedang Diputar didesain ulang full-bleed + latar ambient dari warna dominan sampul, top bar kaca (drag handle, "Lagu sekarang", kapsul Output/Bagikan/Menu), seekbar ramping, badge bitrate (AAC/Opus · kbps), kontrol filled, kapsul "Setelah ini" + acak/ulang, menu konteks kaca, sheet Kualitas & Info Lagu, serta sheet Output & Timer Tidur (volume pemutar + preset timer). Transisi Mini Player ↔ Sedang Diputar kini morph interaktif berbasis satu `morphProgress` di DiqotApp: drag naik dari Mini Player atau drag turun dari top bar mengikuti jari real-time, judul/artwork/ambient/foreground berinterpolasi, Back menutup ke Mini Player, dan mode tanpa animasi memakai snap. **Pembaruan v6.1 (24 Des 2026):** thumbnail YouTube Music (`=w120-h120-...` / `hqdefault`) ditulis ulang ke resolusi tinggi (480 px default, 1440 px untuk sampul full-bleed) dengan cache memori berbatas byte + fallback placeholder; latar ambient memakai tekstur cover blur tipis; kapsul kaca top bar & \"Setelah ini\" memakai mirror latar sungguhan (blur/refraksi/kilau Kyant0) dengan tint lebih transparan sehingga latar tembus; bagian bawah sampul di-mask `DstIn` agar memudar transparan ke latar ambient. **pembaruan v2 (24 Des 2026):** pencarian dengan filter jenis (`params` Auvalys: Lagu/Video/Semua) + fallback, antrean bergaya Auvalys (filter Semua/Belum diputar/Sudah diputar + mode Ubah: Pilih semua/Pilih yang sudah diputar, Putar berikutnya/Nanti/Keluarkan; logika Rust `queue_filter_indices`/`queue_reorder`/`queue_remove`), timer tidur (15/30/45/60 menit atau sampai lagu selesai), playlist pribadi (buat/tambah/putar/hapus, ikut cadangan), unduhan cepat via `Range` + resume, salinan publik `Music/Diqot` via MediaStore + bagikan via FileProvider. **Nama tab (23 Des 2026):** tab `Sholawat` → **`Majmuk`** (judul hub `Majmuk`) dan tombol/tab `Musik` → **`Alhan`** (judul tab `Alhan`, gate `Modul Alhan`); nama internal kode (`Music*`, `music-engine`, `:feature:music`, DataStore `diqot_music`, bagian cadangan `music`) tidak berubah.  
**Tanggal:** 23 Desember 2026  
**Referensi:** diskusi produk + verifikasi langsung kode Auvalys 5.0.5 di `../rea-avalys/decompile-jadx/` (di luar repo aplikasi).

Dokumen ini adalah **single source of truth** untuk Modul Alhan. Setiap tahap implementasi wajib mengacu ke sini dan memperbarui bagian **Status Tahap** di akhir dokumen.

---

## 1. Ringkasan keputusan

1. **Tombol Cari di bottom nav diganti tombol Alhan.** Tidak ada lagi tombol Cari bulat; pencarian Buku Sholawat tetap ada di dalam tab Majmuk.
2. **Bottom nav bermorph halus** antara dua keadaan:
   - **Normal:** pill kaca 3 tab `Beranda · Majmuk · Saya` + tombol bulat **Alhan**.
   - **Mode Alhan:** 3 tab menyusut menjadi **1 ikon Beranda di kiri**, tombol Alhan melebar menjadi pill kaca berisi **3 tab: Alhan · Download · Pengaturan**.
3. **Gate "Unduh modul Alhan":** kode fitur sudah ada di APK; yang diunduh saat pertama kali membuka Alhan adalah **paket data modul** (JSON) dari URL statis + verifikasi SHA-256. Setelah terpasang, fitur Alhan terbuka. Tidak ada unduhan kode/DEX/APK.
4. **Sumber lagu = YouTube Music langsung via Innertube** (jalan yang sama dengan Auvalys): `music.youtube.com/youtubei/v1/search|player|browse|next` dengan klien `WEB_REMIX`. **Tidak memakai server Auvalys, API key Auvalys, atau backend sendiri.**
5. **Spotify / Apple Music / iTunes impor dan login akun tidak masuk v1.** Cukup cari & putar lagu.
6. **Fitur v1 simpel:** cari & putar lagu, mini player + Now Playing, antrean dasar (acak/ulang), unduh untuk offline, tab Download, tab Pengaturan, favorit & riwayat pencarian ringan.
7. **Rust `music-engine`** memegang logika murni: parsing respons Innertube, pemilihan format audio, antrean (next/prev/shuffle/repeat), validasi paket modul. **Kotlin** memegang HTTP client, Media3 ExoPlayer, notifikasi, dan penyimpanan.
8. **Data pengguna di DataStore `diqot_music`.** Hanya pengaturan musik/Alhan, favorit, dan riwayat pencarian yang ikut cadangan lokal; status modul dan file audio unduhan tidak ikut backup.

### Non-goal v1

Login akun (Google/Spotify/Apple), impor tautan/playlist Spotify/Apple, lirik & terjemahan, equalizer/AutoEq, Hi-Fi FLAC, Dengar Bersama/live, Tebak Lagu, poster, Pulau/Dynamic Island, widget musik, timer tidur, scan musik lokal, playlist buatan pengguna, unduhan latar yang tahan proses dimatikan. Boleh masuk v2 setelah v1 stabil.

---

## 2. Bukti teknis Auvalys (acuan sumber lagu)

Diverifikasi langsung di `rea-avalys/decompile-jadx/defpackage/` — bukan dari laporan REA saja:

| File | Fakta |
|---|---|
| `ia1.java` | Klien Innertube `WEB_REMIX` (id 67, versi `1.20260707.12.00`) host `music.youtube.com`; ada juga `WEB` (id 1), `VISIONOS`, `IOS_PRODUCER`. |
| `mrb.java` | POST ke `https://<host>/youtubei/v1/<endpoint>` dengan header `X-YouTube-Client-Name`, `X-YouTube-Client-Version`, `Origin`, `Referer`; bila login menambah cookie + `SAPISIDHASH`. |
| `gp6.java` | Endpoint yang dipanggil: `search`, `browse`, `next`, `player`. |
| `ny6.java` | `player` → membaca `playabilityStatus`, `streamingData.adaptiveFormats` (format `audio/*`: `url`, `itag`, `bitrate`, `audioSampleRate`, `audioChannels`, `audioQuality`, `expire`), format video, `loudnessDb`, `videoDetails` (`lengthSeconds`, `title`, `author`). URL audio langsung ke server Google (googlevideo). |
| `tw9.java` | Resolver stream: jalur YouTube/Innertube adalah utama; `auvalys-api` (`srv.auvalys.id/search` + `/stream/<id>?quality=`) hanya fallback opsional dan dilabeli sumber "Hi-Fi" (`playback_source_hifi` di `strings_by_prefix/playback.txt`). |
| `el9.java`, `iw.java`, `sf0.java` | Spotify (`api-partner.spotify.com/pathfinder/v2/query`), Apple Music (`amp-api.music.apple.com`), iTunes Search (`itunes.apple.com/search`) — untuk impor/katalog/metadata, bukan pemutar utama. |

**Konsekuensi untuk diqot:** tidak ada server lagu milik sendiri. Aplikasi memanggil Innertube langsung dari perangkat. Ini integrasi tidak resmi: ada risiko ToS dan API bisa berubah. Mitigasi teknis: konfigurasi klien (`clientName`, `clientVersion`, `userAgent`) disimpan di paket modul supaya bisa diperbarui tanpa rilis APK; error ditampilkan jelas; tidak ada rahasia yang di-hardcode.

**Hasil uji live (23 Des 2026):** pencarian `POST https://music.youtube.com/youtubei/v1/search` dengan klien `WEB_REMIX` (id 67, versi `1.20260707.12.00`, header `X-YouTube-Client-Name: 67`, `Origin`/`Referer: https://music.youtube.com`) berhasil (HTTP 200, hasil campuran `Lagu` & `Video` → parser Rust menghasilkan 13 lagu dengan judul/artis/cover benar). Sebaliknya `POST /youtubei/v1/player` dengan `WEB_REMIX` (maupun `WEB`, `VISIONOS`, dengan/tanpa `visitorData`, API key, atau `playbackContext`) kini ditolak YouTube (`playabilityStatus.status = "UNPLAYABLE"`, alasan "Halaman perlu dimuat ulang."), sedangkan klien **`IOS_PRODUCER`** (id 92, versi `0.147.945`, host `www.youtube.com`, `deviceMake: Apple`, `deviceModel: iPhone16,2`, `osName: iPhone`, `osVersion: 18.3.2.22D82`) menghasilkan `status: "OK"` + `adaptiveFormats` audio (itag 139 ~50 kbps untuk Hemat, itag 140 ~131 kbps untuk Sedang/Tinggi). Karena itu paket modul mendukung `youtubeMusic.clientLabel`, `youtubeMusic.clientHost`, dan blok opsional `youtubeMusic.player` (klien fallback untuk endpoint `player`, dicoba lebih dulu lalu fallback ke klien utama). Konfigurasi ini bisa diubah lewat paket modul tanpa rilis APK.

---

## 3. Navigasi & bottom bar morph

```text
Bottom bar NORMAL  : [ Beranda | Majmuk | Saya ]  (kapsul kaca)   ( Alhan )  ← tombol bulat
                              │ tap Alhan (spring morph)
                              ▼
Bottom bar ALHAN   : ( Beranda )   [ Alhan | Download | Pengaturan ]  (kapsul kaca)
                              │ tap Beranda (spring morph balik)
                              ▼
Bottom bar NORMAL
```

- **Normal:** `DiqotGlassBottomNav` yang ada, `onSearch`/tombol Cari dihapus dan diganti tombol bulat **Alhan** (ikon `Music`). Label tab Sholawat diganti **Majmuk** (nama produk konten "Buku Sholawat" tetap). State `searchActive`/`searchFocusToken` di `AppNavigationState` dibersihkan bila tidak lagi dipakai.
- **Mode Alhan (modul belum terpasang):** pill kaca hanya berisi segmen `Alhan` (satu tab); konten menampilkan halaman gate. Setelah modul terpasang, `Download` dan `Pengaturan` muncul dengan animasi lebar/alpha.
- **Mode Alhan (terpasang):** pill berisi 3 tab `Alhan · Download · Pengaturan`, item aktif berupa kapsul seperti bottom nav sekarang.
- **Konten mode Alhan adalah root layer**, bukan overlay: bottom bar tetap terlihat; konten berada di atasnya dalam `AnimatedContent`.
- **State navigasi:** `AppNavigationState` mendapat `rootMode: RootMode` (`Normal`, `Music(tab = MusicTab.Alhan)`) dan ikut `AppNavigationStateSaver` (encode `normal` / `music:<tab>`), dengan tes roundtrip. Nilai simpan lama `music:Musik` tetap terbaca dan dipetakan ke `Alhan`.
- **Tombol Beranda di bar mode Alhan:** kembali ke bottom bar normal + tab Beranda.
- **Back sistem:** di mode Alhan kembali ke tab `Alhan` dulu; bila sudah di `Alhan`, kembali ke Beranda (normal). Konsisten dengan perilaku back tab non-Beranda saat ini.
- **Now Playing:** overlay `AppOverlay.NowPlaying` (push penuh, bottom bar tersembunyi), didaftarkan di `AppNavigation.kt`, `AppOverlayHost.kt`, dan `AppTransitions.kt` (depth 2, motion `Push`, `overlayContentKey = "now-playing"`).
- **Motion:** perubahan bar memakai pegas (`spring(dampingRatio = 0.82f, stiffness = 420f)`), lebar pill/weight dianimasikan, isi tab lama fade/scale keluar dan isi baru masuk bertahap. Menghormati `LocalDiqotEffects.current.tab`: bila animasi dimatikan (mode Hemat), pergantian instan.

---

## 4. Gate "Unduh Modul Alhan"

### 4.1 Status modul

```text
NotInstalled → Downloading(progress) → Verifying → Installed(version, installedAtMs)
                                             │
                                             └──→ Failed(message) → Coba lagi
```

### 4.2 Halaman gate

- Judul `Modul Alhan`, ikon lingkaran tonal, teks **"Modul Alhan belum terpasang"**, deskripsi singkat: unduh paket modul sekali untuk mengaktifkan pencarian, pemutar, dan unduhan lagu.
- Tombol utama **`Unduh modul Alhan`**.
- Saat mengunduh: progress bar + persen + ukuran terunduh.
- Gagal/offline: pesan jelas (mis. "Tidak ada koneksi internet.") + tombol `Coba lagi`.
- `BackHandler` → kembali ke Beranda.
- Tanpa paket modul tidak ada panggilan jaringan musik sama sekali.

### 4.3 Yang diunduh (paket data, bukan kode)

1. **Manifest** `music-module-manifest.json` di URL statis: `https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/alhan/music-module-manifest.json` (satu konstanta `MusicDefaults.MANIFEST_URL`; sumber di repo `content/alhan/music-module.json` + `scripts/build-alhan-manifest.ps1`):
   ```json
   { "format": 1, "version": "1.0.0", "packUrl": "https://.../music-module.json", "sha256": "<hex>", "sizeBytes": 1234 }
   ```
2. **Paket** `music-module.json` (format 1):
   ```json
   {
     "format": 1,
     "moduleId": "music",
     "version": "1.0.0",
     "releasedAt": "2026-12-23",
     "minAppVersion": "0.2.0",
     "youtubeMusic": {
       "clientName": 67,
       "clientVersion": "1.20260707.12.00",
       "userAgent": "Mozilla/5.0 ...",
       "visitorData": null,
       "clientLabel": "WEB_REMIX",
       "clientHost": "music.youtube.com",
       "player": {
         "clientName": 92,
         "clientLabel": "IOS_PRODUCER",
         "clientVersion": "0.147.945",
         "userAgent": "com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
         "host": "www.youtube.com",
         "deviceMake": "Apple",
         "deviceModel": "iPhone16,2",
         "osName": "iPhone",
         "osVersion": "18.3.2.22D82"
       }
     },
     "audio": { "preferredItags": [] },
     "home": { "queries": ["Lagu populer Indonesia", "..."] },
     "flags": {}
   }
   ```
3. Alur: unduh manifest → unduh paket → cek `sizeBytes` + SHA-256 → validasi skema di Rust (`validate_music_pack`) → simpan paket + metadata di DataStore `diqot_music` (`music_module_json`, `music_module_meta_json`) → status `Installed`.
4. Tidak ada fallback diam-diam ke paket bawaan; gate harus jujur. Internet wajib untuk pemasangan pertama.
5. URL manifest = satu konstanta di `:core:music` (`MusicDefaults.MANIFEST_URL`) = raw GitHub `fardzridz/diqotapp` (`content/alhan/music-module-manifest.json`).

---

## 5. Spesifikasi tab & fitur v1

### 5.1 Tab Alhan

- Header `Alhan` (displayLarge) + `DiqotSearchField` "Cari lagu atau artis".
- **Query kosong:** chip/kartu kategori kurasi dari paket (`home.queries`), riwayat pencarian terakhir (maks 10, bisa dihapus), dan seksi **Favorit** bila ada. Bila ada sesi terakhir, tampil kartu "Lanjut putar".
- **Query terisi:** panggil Innertube `search` → daftar hasil (cover 48 dp, judul, artis, durasi). Tap lagu → resolve `player` → putar dengan antrean = hasil pencarian. Loading, kosong, dan error punya state jelas.
- **Mini player** persisten di atas bottom bar selama ada sesi (cover, judul, artis, play/pause, next, progress tipis), tampil di ketiga tab mode Alhan; tap membuka overlay `NowPlaying`.
- **Now Playing:** cover besar, judul/artis, slider seek (`DiqotSlider`), prev/play/next, tombol acak, ulang (`Mati · Semua · Satu`), tombol favorit, tombol unduh/hapus unduhan, label kualitas aktif.
- **Antrean:** next/prev, lanjut otomatis; bila stream gagal/kedaluwarsa → resolve ulang `player` sekali lalu lanjut.
- **Favorit & riwayat pencarian** disimpan lokal (metadata ringan).

### 5.2 Tab Download

- Ringkasan penyimpanan: jumlah lagu terunduh + total ukuran.
- Daftar unduhan: cover, judul, artis, kualitas/ukuran; aksi putar (file lokal, tanpa jaringan), hapus per entri.
- Unduhan berjalan: progress, batal, gagal → coba lagi.
- File audio di `filesDir/music/audio/<videoId>.<ext>` (app-private, tanpa izin penyimpanan); cover cache di `cacheDir/music/covers`.
- File hilang/rusak → entri ditandai dan ditawari unduh ulang.
- Unduhan berjalan selama aplikasi hidup (v1); status tersimpan di DataStore sehingga tidak ada entri palsu setelah gagal.

### 5.3 Tab Pengaturan

- **Kualitas audio:** `Hemat · Sedang · Tinggi` (default `Sedang`, memilih format audio dari `adaptiveFormats` berdasarkan tier/bitrate).
- **Hanya unduh lewat Wi-Fi** (default aktif; unduhan ditolak dengan pesan bila di data seluler).
- **Simpan riwayat pencarian** (toggle) + **Hapus riwayat pencarian**.
- **Hapus cache cover**.
- **Hapus semua unduhan** (dialog konfirmasi `DiqotConfirmDialog`).
- **Info modul:** versi paket, tanggal unduh, tombol **Cek pembaruan modul** (ambil manifest; versi lebih baru → unduh & ganti; sama → pesan "Modul sudah terbaru"), **Hapus modul** (konfirmasi; kembali ke gate; paket modul + file audio unduhan dihapus).
- Catatan kaki jujur: "Sumber lagu: YouTube Music (tidak resmi)."

---

## 6. Arsitektur & modul

### 6.1 Rust `rust-core/crates/music-engine`

Pure Rust — tanpa Android, tanpa jaringan, tanpa IO. Tipe diekspor lewat `bindings` (UniFFI), dibungkus `MusicNativeBridge.kt` di `:core:nativebridge`; fitur tidak mengimpor `uniffi.*`.

| Fungsi | Tanggung jawab |
|---|---|
| `parse_search_response` | Respons `search` → daftar lagu (`video_id`, `title`, `artists`, `duration_seconds`, `thumbnail_url`). |
| `parse_player_response` | Respons `player` → status/error, judul, author, durasi, daftar `audio_formats` (`url`, `itag`, `mime`, `bitrate`, `sample_rate`, `channels`, `audio_quality`). |
| `select_audio_format` | Pilih format audio terbaik sesuai tier (`Hemat`/`Sedang`/`Tinggi`). |
| `parse_module_manifest` / `validate_music_pack` | Validasi + normalisasi manifest dan paket modul; error terstruktur. |
| Logika antrean | `build_queue`, next/prev, `shuffle_order(seed)`, perilaku `RepeatMode` (`Off`/`All`/`One`). |

- File kecil dan rapi (satu file per tanggung jawab, < ~300 baris), tanpa dependency berat.
- Unit test Rust dengan fixture JSON ringkas: search, player (beberapa format audio), pilih format per tier, antrean + repeat + shuffle deterministik, validasi paket valid/invalid.

### 6.2 Kotlin

| Modul | Isi |
|---|---|
| `:core:music` | `MusicModels.kt`, `MusicLogic.kt`, `MusicCodec.kt` (`org.json`, sanitasi), `MusicRepository.kt` (DataStore `diqot_music`), `MusicModuleInstaller.kt` (manifest + pack + SHA-256 + validasi Rust), `MusicApiClient.kt` (POST Innertube via HTTP client; header klien dari paket modul; mapping error ramah), `MusicDownloader.kt` (stream ke file + progress/batal). |
| `:platform:media` | `MusicPlaybackService.kt` (`MediaSessionService` + ExoPlayer Media3, foreground `mediaPlayback`, channel notifikasi "Pemutaran", kontrol lockscreen/headset, audio focus) dan `MusicPlayerController.kt` (jembatan UI ↔ service: state, antrean, play/pause/next/prev/seek, repeat, shuffle). |
| `:feature:music` | `MusicRootScreen.kt`, `MusicGateScreen.kt`, `MusicTabScreen.kt`, `MusicDownloadsTab.kt`, `MusicSettingsTab.kt`, `NowPlayingScreen.kt`, `MiniPlayer.kt`, `MusicArtwork.kt`, `MusicComponents.kt`, `MusicTransitions.kt`, `MusicFormat.kt`, `MusicUiModels.kt` (`MusicTab`, `MusicDownloadTask`, `MusicActions`). |
| `:core:designsystem` | Dukungan dua mode bottom bar + morph (di `BottomNav.kt` atau komponen saudara); ikon baru di `DiqotIconSpecs`/`DiqotIcons` (mis. `Music`, `Pause`, `SkipBack`, `SkipForward`, `Shuffle`, `Repeat`, `Repeat1` — ikon dari Moving Icons/Lucide, lisensi dicatat). |
| `:app` | `AppNavigation.kt` (`RootMode`, `MusicTab`, saver), `MusicAppController.kt` (`rememberMusicAppController`: repository, downloader, pemutar, `MusicActions`, efek sesi terakhir), `DiqotApp.kt` (mode root, bar morph, overlay, cadangan), `AppOverlayHost.kt` + `AppTransitions.kt` (`NowPlaying`), `BackupCodec.kt` (bagian `music`), manifest izin. |
| Gradle | `settings.gradle.kts` (modul baru), `libs.versions.toml` + `app/build.gradle.kts` (Media3 ExoPlayer/Session/Common, HTTP client). |

### 6.3 Izin & manifest baru

- `android.permission.INTERNET`
- `android.permission.ACCESS_NETWORK_STATE`
- `android.permission.FOREGROUND_SERVICE`
- `android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `POST_NOTIFICATIONS` sudah ada di manifest aplikasi.
- Service `MusicPlaybackService` (`foregroundServiceType="mediaPlayback"`, intent-filter `androidx.media3.session.MediaSessionService`).
- HTTPS saja (cleartext tetap diblokir); host: `music.youtube.com`, `*.googlevideo.com`, host thumbnail.

---

## 7. Data, penyimpanan & cadangan

| Data | Tempat | Ikut backup? |
|---|---|---|
| Paket modul + metadata pemasangan | DataStore `diqot_music` (`music_module_json`, `music_module_meta_json`) | Tidak — tiap perangkat memasang modul sendiri lewat gate |
| Pengaturan musik, favorit, riwayat pencarian | DataStore `diqot_music` (`music_state_json`, lewat `MusicCodec`) | Ya — bagian `music` di `BackupCodec` (`restoreBackup` penuh) |
| Metadata unduhan (lagu, ukuran, kualitas, waktu) | DataStore `diqot_music` (`music_state_json`) | Tidak |
| File audio unduhan | `filesDir/music/audio/` | Tidak |
| Cache cover | `cacheDir/music/covers/` | Tidak |

- Backup lama tanpa bagian `music` tetap terbaca dan memakai default.
- Restore "pengaturan saja" tidak menyentuh data musik.

---

## 8. Risiko & batasan

- **Innertube tidak resmi:** bisa berubah/blokir/butuh penanganan baru; risiko ToS YouTube (keputusan produk, sama seperti Auvalys). Mitigasi: config klien di paket modul, pesan error jelas, resolve ulang sekali.
- **Butuh internet** untuk cari/stream; offline hanya untuk lagu yang sudah diunduh.
- **Unduhan v1** berjalan saat aplikasi hidup (belum foreground service khusus unduhan).
- **Kualitas** tanpa Hi-Fi/FLAC di v1; hanya format audio m4a dari `adaptiveFormats` sesuai tier.
- **Tanpa server diqot:** tidak ada akun/sinkron; semua data lokal.

---

## 9. Status tahap

| Tahap | Isi | Status |
|---|---|---|
| 0 | Dokumen rencana ini (`docs/product/music-module-plan.md`) | **Selesai** |
| 1 | Rust `music-engine` + binding UniFFI + `MusicNativeBridge` + tes | **Selesai** |
| 2 | `:core:music` (model, logic, codec, repository, installer, API client) + tes JVM | **Selesai** |
| 3 | Mode root Alhan + bottom bar morph + gate "Unduh modul" | **Selesai** |
| 4 | `:platform:media` + tab Alhan + mini player + Now Playing | **Selesai** |
| 5 | Tab Download + unduh/putar offline | **Selesai** |
| 6 | Tab Pengaturan + backup + poles + verifikasi (`scripts/verify.ps1`, HP fisik) + README | **Selesai** |

### Catatan implementasi Tahap 1 (23 Des 2026)

- Crate baru `rust-core/crates/music-engine/`: `lib.rs` (tipe error `MusicError`), `search.rs` (`parse_search_response` → `SearchSong`), `player.rs` (`parse_player_response`, `select_audio_format`, `AudioFormat`, `AudioTier`), `pack.rs` (`parse_module_manifest`, `validate_music_pack`, `MusicPack`, `MusicModuleManifest`, `SUPPORTED_MODULE_FORMAT = 1`), `queue.rs` (`shuffle_order` xorshift64* deterministik, `queue_next_index`, `queue_prev_index`, `RepeatMode`).
- Ekspor UniFFI di `rust-core/crates/bindings/src/lib.rs`: `music_parse_search_response`, `music_parse_player_response`, `music_select_audio_format`, `music_parse_module_manifest`, `music_validate_pack`, `music_shuffle_order`, `music_queue_next_index`, `music_queue_prev_index` + record/enum `Music*`. `MusicError::StreamUnavailable` → `DiqotError::Unsupported`; error konten/JSON → `DiqotError::InvalidContent`.
- Binding Kotlin digenerate ulang (`scripts/generate-uniffi-bindings.ps1`); wrapper `android/core/nativebridge/.../MusicNativeBridge.kt` (data class `MusicSong`, `MusicAudioFormat`, `MusicPlayerResult`, `MusicModuleManifest`, `MusicModulePack`, `MusicYoutubeConfig`, `MusicAudioConfig`, `MusicHomeConfig`; enum `MusicAudioTier`, `MusicRepeatMode`; semua fungsi mengembalikan `Result`).
- Tes: **15 tes `music-engine`** + **2 tes bindings baru** (total Rust 62 tes) lulus; `cargo fmt --check` & `clippy -D warnings` bersih; `:core:nativebridge:compileDebugKotlin` sukses.

### Catatan implementasi Tahap 2 (23 Des 2026)

- Modul baru `:core:music` terdaftar di `android/settings.gradle.kts`; bergantung pada `api(project(":core:nativebridge"))`, DataStore, coroutines.
- File di `android/core/music/src/main/kotlin/id/far/diqot/core/music/`:
  - `MusicModels.kt` — `MusicDefaults` (termasuk `MANIFEST_URL`, sekarang menunjuk raw GitHub `fardzridz/diqotapp/content/alhan/music-module-manifest.json`), `MusicSettings`, `MusicFavorite`, `MusicDownload`, `MusicSearchHistoryEntry`, `MusicLastPlayed`, `MusicUserState`, `MusicBackup`, `MusicModuleInfo`, `MusicModuleState` (`NotInstalled`/`Installed`).
  - `MusicLogic.kt` — normalisasi teks/kueri, validasi video ID, ekstensi & nama file audio aman (`m4a`/`webm`/`mp3`/…), format durasi/ukuran/bitrate, aturan unduh Wi-Fi (`canStartMusicDownload`), perbandingan versi modul (`isNewerMusicVersion`), dan `sanitizeMusicState` (batas favorit 200, riwayat 10, unduhan 500, dedupe, urutan, nama file, posisi sesi terakhir).
  - `MusicCodec.kt` — JSON `org.json` untuk `music_state_json`, `music_module_info_json`, serta helper cadangan (`toBackup`/`encodeBackup`/`decodeBackup`: hanya pengaturan, favorit, riwayat pencarian).
  - `MusicRepository.kt` — DataStore `diqot_music` (`music_state_json`, `music_module_pack_json`, `music_module_info_json`); `userState` + `moduleState` (validasi ulang paket lewat Rust saat dibaca); aksi tulis favorit, riwayat, unduhan, sesi terakhir, pemasangan/penghapusan modul, dan `restoreUserData`.
  - `MusicModuleInstaller.kt` — `MusicModuleFetcher` + `HttpMusicModuleFetcher` (batas ukuran, progres byte), `sha256Hex`, `verifyModulePackBytes`, `checkUpdate`, `prepareInstall` (manifest → paket → cek ukuran/SHA-256 → validasi Rust → cek versi cocok) yang mengembalikan `PreparedMusicModule` (disimpan lewat repository oleh pemanggil).
  - `MusicApiClient.kt` — transport `HttpURLConnection` HTTPS, builder body Innertube `search`/`player` + header `WEB_REMIX`, `search` dan `resolveStream` (parse + pilih format lewat `MusicNativeBridge`), pemetaan error jaringan ke pesan Indonesia.
- Tes JVM baru: **22 tes di 4 kelas** (`MusicLogicTest` 7, `MusicCodecTest` 6, `MusicModuleInstallerTest` 5, `MusicApiClientTest` 4) lulus lewat `:core:music:testDebugUnitTest`.
- Hosting paket modul: `MusicDefaults.MANIFEST_URL` menunjuk raw GitHub `fardzridz/diqotapp` (`content/alhan/music-module-manifest.json`), repo sudah publik. Sumber paket: `content/alhan/music-module.json` + `scripts/build-alhan-manifest.ps1`.

### Catatan implementasi Tahap 3 (23 Des 2026)

- **Bottom bar morph** (`core/designsystem/.../components/BottomNav.kt`): `DiqotMorphBottomBar` + `DiqotBottomBarMode { Normal, Music }`. Tombol Cari diganti tombol bulat **Alhan**; saat mode Alhan, pill 3 tab menyusut menjadi tombol bulat Beranda di kiri dan tombol Alhan melebar menjadi pill tab modul. Pill tab di kedua mode tetap memakai **`LiquidTabs` asli Kyant0** (kapsul aktif `DampedDragAnimation` yang bisa ditekan/digeser, lensa refraksi + chromatic aberration, highlight interaktif, lapisan tab ber-tint tersembunyi) — `LiquidTabs` mendapat parameter `enabled` agar lapisan yang sedang memudar mencabut semua pointer input (memperbaiki bug awal di mana lapisan alpha 0 menghalangi klik tombol Alhan). `StaticTabs` dipertahankan di `BottomNavParts.kt` untuk fallback saat animasi tab mati; `SearchCircleButton` diganti `BarCircleButton` (kaca bulat + highlight + label). Saat morph, lebar kedua slot dianimasikan pegas (`dampingRatio 0.82`, `stiffness 380`), lapisan lama/baru bersilang di dalam klip pil, dan permukaan kaca transisi `morphVeil` (puncak di tengah, 0 di kedua keadaan diam) menjaga bentuk pil tetap mulus. **Klip pil hanya dipasang selama fase morph**; pada keadaan diam tidak ada klip sehingga kapsul pressed/drag Kyant0 (skala 1,39×) beserta lensa, highlight, dan bayangannya tidak terpotong. Konten lama memudar pada 45% awal morph dan konten baru muncul pada 30–85% agar tepi yang menyusut/melebar tidak tampak sebagai potongan tab (terverifikasi frame pressed di HP fisik). Saat `LocalDiqotEffects.current.tab == false`, bar dirender statis tanpa animasi. Ikon `music` (Lucide) ditambahkan di `DiqotIconSpecs.kt` + `DiqotIcons.Music`.
- **Navigasi** (`app/.../AppNavigation.kt`): `RootMode` (`Normal` atau `Music(tab: MusicTab)`), aksi `enterMusic()`, `selectMusicTab()`, `exitMusic()` (kembali ke bottom bar normal + tab Beranda), encode/decode `normal` / `music:<tab>` di `AppNavigationStateSaver`. `MusicTab` (`Alhan`, `Download`, `Pengaturan`) didefinisikan di `:feature:music` (`MusicUiModels.kt`).
- **Modul `:feature:music`** (terdaftar di Gradle): `MusicRootScreen` (gate ↔ konten tab dengan `AnimatedContent` + `musicTabTransition`), `MusicGateScreen` (ikon, judul "Modul Alhan belum terpasang", deskripsi, kartu progres unduhan/`LinearProgressIndicator`, kartu error + tombol `Coba lagi`, tombol `Unduh modul Alhan`, catatan sumber lagu), `MusicTabScreen`/`MusicDownloadsTab`/`MusicSettingsTab` (kerangka Tahap 3; tab Pengaturan menampilkan info modul nyata: versi, tanggal rilis, versi minimum, waktu pasang), `MusicActions(installModule)`, `MusicFormat`.
- **Wiring `DiqotApp.kt`**: `MusicRepository` + `MusicModuleInstaller`; state `musicModuleState` (`collectAsState(initial = null)`), progres lewat `MutableStateFlow`, error & flag installing; root `AnimatedContent(nav.rootMode)` dengan `rootModeTransition` (`AppTransitions.kt`); `DiqotMorphBottomBar` di provider `LocalDiqotPageMirror`; daftar tab mode Alhan mengembang dari 1 (`Alhan`) menjadi 3 setelah modul terpasang; `BackHandler` mode Alhan (kembali ke tab Alhan dulu, lalu ke Beranda); swipe tab normal dinonaktifkan di mode Alhan; tab dipaksa `Alhan` bila modul belum terpasang.
- **Manifest & Gradle**: izin `INTERNET` dan `ACCESS_NETWORK_STATE` ditambahkan di `android/app/src/main/AndroidManifest.xml`; `:core:music` + `:feature:music` masuk dependensi `:app`.
- **Verifikasi**: `:app:testDebugUnitTest` lulus (termasuk 2 tes baru di `AppNavigationStateTest`: roundtrip encode/decode `RootMode` dan transisi `enterMusic`/`selectMusicTab`/`exitMusic`); `:core:music` tetap 22 tes lulus. Tab Alhan/Download/Pengaturan masih kerangka sampai Tahap 4–6; unduhan modul nyata membutuhkan `MusicDefaults.MANIFEST_URL` diisi URL hosting yang sebenarnya.
- **Uji HP fisik (23 Des 2026, Xiaomi 2602DPT53G / Android 17)**: bottom bar normal tampil `Beranda · Majmuk · Saya` + tombol bulat `Alhan` (tombol Cari hilang); tap tab `Majmuk` memindahkan kapsul liquid; **drag kapsul** dari `Majmuk` ke `Beranda` mengganti tab dengan animasi kapsul; tap `Alhan` masuk mode Alhan → gate "Modul Alhan belum terpasang" + bar berubah jadi tombol bulat `Beranda` + pill `Alhan`; tap `Unduh modul Alhan` menampilkan kartu error rapi (`Gagal mengunduh modul: Server membalas HTTP 404.` karena URL placeholder) + tombol `Coba lagi`; tap `Beranda` di bar musik kembali ke Beranda dengan bar normal; tombol Back sistem di gate juga kembali ke Beranda; tidak ada `FATAL EXCEPTION` di logcat. Keadaan 3 tab Alhan setelah modul terpasang belum bisa diuji di HP karena URL hosting paket modul belum ditentukan.

### Catatan implementasi Tahap 4 (23 Des 2026)

- **Modul baru `:platform:media`**: `MusicPlaybackService` (`MediaSessionService` + ExoPlayer Media3 `1.11.2`, `foregroundServiceType="mediaPlayback"`, notifikasi channel "Pemutaran", kontrol lockscreen/headset, audio focus) dan `MusicPlayerController` di atas `MediaController` (`MusicNowPlaying`, `MusicPlayerState`, `MusicStreamResolver`, `playSongs`, `playDownloads`, `retry`, `togglePlayPause`, `next`, `previous`, `seekTo`, `toggleShuffle`, `cycleRepeat`, `stop`). State pemutar mengalir ke UI lewat `StateFlow<MusicPlayerState>`; seluruh stream antrean di-resolve paralel; lagu terunduh diputar dari file lokal.
- **Ikon baru** di `core:designsystem` (`DiqotIconSpecs.kt` + `DiqotIcons.kt`): `music`, `pause`, `skip-back`, `skip-forward`, `shuffle`, `repeat`, `repeat-1`, `heart`, `heart-filled`.
- **`:feature:music`**: `MusicUiModels.kt` (`MusicTab`, `MusicDownloadTask`, `MusicActions`), `MusicArtwork.kt` (pemuatan cover + `LruCache` memori + cache disk `cacheDir/music/covers`), `MusicComponents.kt` (`MusicSongRow`, `MusicInfoRow`, `musicTabBottomInset`), `MiniPlayer.kt`, `NowPlayingScreen.kt` (cover besar, judul/artis, slider seek, prev/putar/next, acak, ulang `Mati/Semua/Satu`, favorit, unduh/hapus/coba lagi/batal + persen & progress, retry error), `MusicTabScreen.kt` (pencarian dengan debounce, chip kategori dari paket, riwayat pencarian, favorit, kartu "Lanjut putar", daftar hasil), `MusicRootScreen.kt` (mini player persisten di atas bottom bar + `AnimatedContent` tab), `MusicFormat.kt`, `MusicTransitions.kt`.
- **Overlay Now Playing**: `AppOverlay.NowPlaying` di `AppNavigation.kt` (encode/decode `now_playing`), `AppTransitions.kt` (depth 2, push penuh, `overlayContentKey = "now-playing"`), `AppOverlayHost.kt` (kembali otomatis bila tidak ada lagu aktif).
- **Manifest & Gradle**: izin `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK` ditambahkan; `:platform:media` terdaftar di `settings.gradle.kts` dan `app/build.gradle.kts`; Media3 `1.11.2` di `libs.versions.toml`.
- **Perbaikan dari uji HP:** `LaunchedEffect` kolektor di `LiquidTabs` (`BottomNav.kt`) berumur sepanjang komposisi sehingga sempat menangkap `enabled=false` dari komposisi pertama (lapisan pill tab Alhan tidak pernah memanggil `onSelect`); diperbaiki memakai `rememberUpdatedState(enabled)` + `rememberUpdatedState(onSelect)`. Setelah perbaikan, perpindahan tab `Alhan · Download · Pengaturan` di mode Alhan berjalan dan terverifikasi di HP.

### Catatan implementasi Tahap 5 (23 Des 2026)

- **`MusicDownloader`** (`:core:music`): unduh ke `filesDir/music/audio/<videoId>.<ext>.part` lalu rename atomik; batas `MusicDefaults.MAX_DOWNLOAD_SIZE_BYTES`; progress callback byte; **pembatalan coroutine** dihentikan di sela potongan 16 KB berikutnya (`Job.ensureActive()`), `.part` dihapus, dan `CancellationException` diteruskan (bukan diubah jadi error biasa). Tes `MusicDownloaderTest` (5 tes, termasuk `cancellationStopsFetchAndDeletesPartialFile`).
- **Tugas unduhan in-memory** `MusicDownloadTask` di `:feature:music` + alur di `MusicAppController.kt` (`:app`): cek Wi-Fi only/koneksi (`canDownloadNow` → `canStartMusicDownload`), resolve stream sesuai tier, simpan metadata lewat `MusicRepository.saveDownload`, error jelas + "Coba lagi". Diperbaiki dari uji HP: callback progres tidak lagi menghidupkan kembali tugas yang sudah dibatalkan (`existing?.copy(...)`) dan error saat job sudah tidak aktif diperlakukan sebagai pembatalan.
- **Tab Download** (`MusicDownloadsTab.kt`): ringkasan penyimpanan (`n lagu · ukuran`), kartu tugas berjalan/gagal (progress bar, `Batal`, `Coba lagi`), daftar "Tersimpan di perangkat" (putar dari file lokal, hapus per entri dengan dialog konfirmasi), empty state.
- **Now Playing**: tombol unduh menampilkan state `Unduh untuk offline` → `Mengunduh… n%` + progress bar + `Batal mengunduh` → `Terunduh · Hapus dari perangkat`; error unduhan (mis. bukan Wi-Fi saat Wi-Fi-only aktif) tampil dengan `Coba unduh lagi`.
- **Uji HP (airplane mode):** setelah unduhan selesai (`files/music/audio/XJ75HvkZjHg.m4a`, 4.8 MB, 131 kbps), mode pesawat diaktifkan lalu lagu di tab Download diketuk → `MediaSession` `PLAYING` dari file lokal tanpa jaringan; setelah mode pesawat dimatikan pemutaran tetap berjalan. Pembatalan unduhan menghapus `.part` dan UI kembali ke `Unduh untuk offline` tanpa tugas hantu.

### Catatan implementasi Tahap 6 (23 Des 2026)

- **Tab Pengaturan** (`MusicSettingsTab.kt`): kualitas audio (`Hemat · Sedang · Tinggi`), switch `Hanya unduh lewat Wi-Fi` & `Simpan riwayat pencarian`, `Hapus riwayat pencarian (n)`, `Hapus cache cover`, `Hapus semua unduhan (n)` (dialog konfirmasi), info modul (versi, tanggal rilis, versi aplikasi minimum, waktu pasang), `Cek pembaruan modul` (pesan hasil/error), `Hapus modul` (dialog konfirmasi → pemutar dihentikan, tugas unduhan dibatalkan, file audio + metadata unduhan + paket modul dihapus, kembali ke gate).
- **Cadangan**: `BackupCodec` menyimpan bagian `music` (`settings`, `favorites`, `searchHistory`; tanpa unduhan & sesi terakhir). `exportBackup` mengisi `MusicCodec.toBackup(musicUserState)`; `restoreBackup` penuh memanggil `musicRepository.restoreUserData(payload.music)` (restore "pengaturan saja" tidak menyentuh musik). Teks subtitle halaman Data di `SettingsDataPage.kt` menyebut Alhan. Tes `BackupCodecTest` (7 tes) mencakup roundtrip musik + cadangan lama tanpa `music` → default.
- **Uji HP backup/restore:** ekspor cadangan lewat Pengaturan → Data → `Simpan cadangan ke file` (`Download/diqot-cadangan-20261223.json`, 4850 byte, berisi bagian `music` dengan `quality: "Tinggi"`, `wifiOnlyDownload: false`, 1 favorit, tanpa unduhan); lalu kualitas diubah ke `Hemat` dan favorit dihapus → `Pulihkan dari file` memilih file tersebut → kualitas kembali `Tinggi` dan favorit `CINTA DALAM DIAM` muncul lagi di tab Alhan.
- **Uji HP alur lain:** Wi-Fi-only menolak unduhan di seluler dengan pesan yang menyebut Pengaturan; setelah Wi-Fi tersambung unduhan memperlihatkan progres di Now Playing dan tab Download; `Batal`, `Coba lagi` saat offline, hapus unduhan per entri (dialog → Batal mempertahankan unduhan), `Hapus semua unduhan` (konfirmasi → `0`, file audio kosong), `Hapus riwayat pencarian` (`(0)`), `Hapus cache cover` (folder cache cover terhapus), `Cek pembaruan modul` menampilkan pesan error HTTP 404 (placeholder `MANIFEST_URL`), `Hapus modul` mengembalikan ke gate dan menghentikan pemutaran; pencarian → tap hasil → antrean `Berikutnya` berpindah lagu (`Tanda Cinta` → `Cinta`), seek slider berfungsi, acak/ulang bersiklus (`Putar acak` ↔ `Matikan acak`, `Ulang mati` → `Ulang semua lagu` → `Ulang satu lagu`), playback latar belakang berjalan dengan service `MusicPlaybackService` foreground + notifikasi judul/artis, tidak ada `FATAL EXCEPTION`.
- **Pemecahan file (prinsip UI ramping):** `LiquidTabs` dipindah dari `BottomNav.kt` ke `LiquidTabs.kt` (`BottomNav.kt` 392 baris, `LiquidTabs.kt` 389 baris); seluruh wiring musik dari `DiqotApp.kt` diekstrak ke `MusicAppController.kt` (`rememberMusicAppController`) sehingga `DiqotApp.kt` turun dari 903 → 605 baris (sisa file wiring root aplikasi; sebelumnya 515 baris). Semua file baru di `:platform:media`, `:feature:music`, `:core:music` di bawah 500 baris.
- **Verifikasi akhir:** `scripts/verify.ps1` lulus (Rust `fmt --check`, `clippy -D warnings`, `cargo test --workspace` 64 tes termasuk 17 tes `music-engine` + 10 tes bindings; regenerasi binding UniFFI; build native Android; Gradle `testDebugUnitTest :app:assembleDebug`). Tes JVM `:core:music` **28 tes** (5 API client termasuk fallback klien `player`, 6 codec, 5 downloader termasuk pembatalan, 7 logic, 5 installer); `:app` 16 tes (9 `AppNavigationStateTest` + 7 `BackupCodecTest`).
- **Catatan uji HP:** sebelum hosting tersedia, state "modul terpasang" untuk uji HP disuntikkan ke DataStore debug lewat `adb run-as` (paket uji memakai klien `WEB_REMIX` + fallback `IOS_PRODUCER`). Sejak hosting GitHub public (`content/alhan/`), alur pasang modul nyata dari gate diuji online di HP (lihat catatan hosting online).

### Penyesuaian nama tab: Majmuk & Alhan (23 Des 2026)

- **Tab `Sholawat` → `Majmuk`:** label bottom nav (`AppTab.Sholawat("Majmuk", ...)`), judul hub (`HubHeader` di `SholawatHubComponents.kt`), pratinjau tab di Pengaturan → Tampilan (`SettingsAppearanceParts.kt`), dan teks bantuan paket konten (`SettingsInfoPages.kt`). Nama produk/konten "Buku Sholawat", "Sholawat Lengkap", "Tambah Sholawat", dsb. tidak diubah.
- **Tombol/tab `Musik` → `Alhan`:** label tombol bulat bottom nav (`DiqotNavItem("Alhan", ...)` di `DiqotApp.kt`), tab internal `MusicTab.Alhan("Alhan")` (sebelumnya `MusicTab.Musik`), judul tab (`MusicTabScreen.kt` → `Alhan`), gate `Modul Alhan belum terpasang` / `Unduh modul Alhan`, dialog `Hapus modul Alhan?`, overline `Data Alhan`, kosong Now Playing "Pilih lagu dari tab Alhan…", serta subtitle cadangan di `SettingsDataPage.kt`. Fallback artis kosong diganti "Tanpa artis". Merek "YouTube Music" pada catatan kaki tetap.
- **Kompatibilitas state:** `decodeRootModeForSave("music:Musik")` tetap dipetakan ke `MusicTab.Alhan` (tes ditambahkan di `AppNavigationStateTest`); nama internal lain (`RootMode.Music`, `music-engine`, `Music*`, DataStore `diqot_music`, bagian cadangan `music`) tidak diubah.
- **Dokumen:** `README.md`, `docs/product/music-module-plan.md`, dan dokumen produk lain yang menyebut nama tab disesuaikan.

### Pembaruan v2 (24 Des 2026)

- **Pencarian stabil & banyak hasil:** request `search` menyertakan token `params` dari Rust (`search_filter_params`, sama dengan filter Auvalys 5.0.5): Lagu `EgWKAQII…`, Video `EgWKAQIQA…`, Semua tanpa `params`. Default UI **Lagu** (20–30 hasil playable untuk query umum); bila hasil kosong otomatis fallback sekali ke tanpa `params`. Chip filter **Lagu · Video · Semua** di bawah kolom cari.
- **Antrean ala Auvalys:** `MusicPlayerState` membawa `queue`, `playedQueueIds`, timer tidur. Rust `queue_filter_indices`, `queue_reorder`, `queue_remove` menghitung indeks filter (Semua/Belum diputar/Sudah diputar), pemindahan ke setelah lagu aktif (`Next`) atau akhir (`End`), dan pengeluaran lagu. Sheet **Antrean** di Now Playing: filter, mode **Ubah** (Pilih semua/Batalkan semua, Pilih yang sudah diputar, `N dipilih`), aksi **Berikutnya / Nanti / Keluarkan**; tap lagu saat tidak mengubah = lompat ke lagu itu.
- **Timer tidur:** 15/30/45/60 menit (countdown di baris Now Playing) atau **Sampai lagu ini selesai**; berhenti otomatis (pause) saat waktu habis/lagu selesai; opsi **Matikan timer** saat aktif.
- **Playlist pribadi:** `MusicPlaylist` di `MusicUserState` + backup (`MusicCodec`), repository buat/tambah/keluarkan/hapus, section **Playlist** di tab Alhan, sheet detail (Putar semua, putar per lagu, keluarkan, hapus), sheet **Tambah ke playlist** dari hasil cari/favorit/Now Playing, ikon `+` di `MusicSongRow`. Playlist ikut cadangan penuh.
- **Unduhan cepat:** `MusicDownloader` mengirim `Range: bytes=<existing>-` (fresh `bytes=0-`) sehingga googlevideo mengirim penuh (~3,9 MB dalam ~1 detik vs ~32 KB/s tanpa Range), buffer 128 KB, progress di-throttle (~150 ms/256 KB), resume `.part`.
- **Penyimpanan publik & bagikan:** setelah unduhan selesai, salinan dipublikasikan via MediaStore ke **`Music/Diqot`** (`MusicPublicStore`, API 29+, tanpa izin tambahan) dengan nama `Judul - Artis.m4a`; `MusicDownload.publicUri` disimpan. Hapus unduhan/modul menghapus salinan publik. Tombol **Bagikan** di tab Download & Now Playing memakai `FileProvider` (`${applicationId}.musicfiles`) → chooser Android. File publik terlihat di pengelola berkas dan bisa diputar aplikasi musik lain.
- **Notifikasi Alhan:** playback notification sudah via Media3 (`MusicPlaybackService`, channel `default_channel_id`); **unduhan** memakai foreground service `MusicDownloadService` (tipe `dataSync`, channel **Unduhan Alhan**): progres persen/ukuran + tombol **Batal** + notifikasi **Unduhan selesai** (auto-cancel, ikut dihapus saat unduhan dihapus); **timer tidur** menampilkan notifikasi ongoing channel **Timer tidur Alhan** berisi "Berhenti pukul HH:mm" / "Berhenti setelah lagu ini selesai" + tombol **Matikan timer** (`MusicSleepTimerReceiver`). Belum termasuk: Kabar rilis artis (butuh browse/rilis YouTube) dan notifikasi pembaruan modul otomatis.
- **Unduhan chunked Range:** file panjang juga diunduh per potongan 4 MiB (`Range: bytes=start-end`) karena `Range: bytes=0-` terbukti masih di-throttle ±32 KB/s untuk file besar (61 MB Juz 30 selesai cepat; resume `.part` tetap jalan).
- **Verifikasi:** `scripts/verify.ps1` lulus (Rust fmt/clippy/test termasuk 22 tes `music-engine`, regenerasi binding UniFFI + native lib Android, unit test Android termasuk tes filter pencarian & playlist codec/backup, `assembleDebug`); uji HP fisik (port adb 35201): cari "cinta" → 20 hasil Lagu/Video, antrean filter + pilih + Nanti memindahkan lagu ke akhir, timer 15 menit countdown + Matikan timer, playlist buat/tambah/putar/hapus, unduh 3,9 MB selesai cepat + file `/sdcard/Music/Diqot/Cinta - Vina Panduwinata.m4a`, chooser Bagikan terbuka, hapus unduhan membersihkan file publik.

### Catatan hosting online Modul Alhan (23 Des 2026)

- Paket modul + manifest di-host di repo GitHub publik `fardzridz/diqotapp`: `content/alhan/music-module.json` (format 1, `version: 1.0.0`, klien `WEB_REMIX` id 67 `1.20260707.12.00` + `visitorData` + fallback `IOS_PRODUCER` id 92 `0.147.945`, `home.queries`, `preferredItags: []`) dan `content/alhan/music-module-manifest.json` (`sha256: 7168293a27883b499174c3c553d28d58dd8a85b0d19de487ae517d1c60bf0c6b`, `sizeBytes: 1036`). `MusicDefaults.MANIFEST_URL` = `https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/alhan/music-module-manifest.json`.
- Script `scripts/build-alhan-manifest.ps1` membaca `content/alhan/music-module.json` lalu menulis manifest (version dari paket, packUrl raw GitHub, sha256, sizeBytes). Untuk rilis paket baru: ubah `content/alhan/music-module.json` (naikkan `version` bila perlu), jalankan script, commit & push; pengguna dapat pembaruan lewat tombol "Cek pembaruan modul".
- **Uji online di HP (23 Des 2026):** data aplikasi dibersihkan → buka Alhan → gate "Modul Alhan belum terpasang" → tap "Unduh modul Alhan" → manifest + paket diunduh dari raw GitHub, lolos SHA-256 + validasi Rust, tersimpan di DataStore `diqot_music` → pill 3 tab `Alhan · Download · Pengaturan` muncul. Cari "cinta" → 8 hasil → putar "Tanda Cinta" (Kaleb J) → `MediaSession` `PLAYING` live dari paket online (klien `WEB_REMIX` + fallback `IOS_PRODUCER`). Pengaturan → "Cek pembaruan modul" → notice "Modul sudah versi terbaru (1.0.0).". Tidak ada `FATAL EXCEPTION`.

---

## 10. Rencana file

```text
rust-core/crates/music-engine/
  Cargo.toml
  src/lib.rs (dipecah per tanggung jawab bila perlu)
rust-core/crates/bindings/src/lib.rs            # + ekspor tipe/fungsi music
android/core/nativebridge/.../MusicNativeBridge.kt
android/core/music/
  build.gradle.kts
  src/main/kotlin/id/far/diqot/core/music/
    MusicModels.kt, MusicLogic.kt, MusicCodec.kt, MusicRepository.kt,
    MusicModuleInstaller.kt, MusicApiClient.kt, MusicDownloader.kt
  src/test/kotlin/id/far/diqot/core/music/...Test.kt
android/platform/media/
  build.gradle.kts, src/main/AndroidManifest.xml
  src/main/kotlin/id/far/diqot/platform/media/
    MusicPlaybackService.kt, MusicPlayerController.kt
android/feature/music/
  build.gradle.kts
  src/main/kotlin/id/far/diqot/feature/music/
    MusicRootScreen.kt, MusicGateScreen.kt, MusicTabScreen.kt,
    MusicDownloadsTab.kt, MusicSettingsTab.kt, NowPlayingScreen.kt,
    MiniPlayer.kt, MusicComponents.kt, MusicTransitions.kt,
    MusicUiState.kt, MusicActions.kt
android/app/src/main/kotlin/id/far/diqot/app/
  AppNavigation.kt, DiqotApp.kt, AppOverlayHost.kt, AppTransitions.kt, BackupCodec.kt
android/core/designsystem/.../components/BottomNav.kt   # + mode Alhan morph
android/core/designsystem/.../DiqotIcons.kt, DiqotIconSpecs.kt
android/gradle/libs.versions.toml, android/settings.gradle.kts, android/app/build.gradle.kts
```

---

## 11. Pertanyaan terbuka

1. **URL hosting manifest + paket modul** — **selesai**: di-host di raw GitHub `fardzridz/diqotapp` (`https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/alhan/music-module-manifest.json` + `content/alhan/music-module.json`), repo sudah publik. Untuk rilis konten baru cukup perbarui `content/alhan/music-module.json` (naikkan `version`), jalankan `scripts/build-alhan-manifest.ps1`, lalu push.
2. **Ikon & label tab final** — ikon `Music` (garis Lucide/Moving Icons), label `Alhan`, `Download`, `Pengaturan` (tab `Sholawat` → `Majmuk`).
3. **Timer tidur / playlist pengguna** — default tidak masuk v1; tambah di v2 bila perlu.
