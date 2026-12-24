# Diqot

> **Nama:** Diqot — Digital Miqot · dibuat oleh Farid (Far). `applicationId` final: `id.far.diqot.app` (namespace `id.far.diqot.*`).  
> **Status:** Fase 0 selesai; Fase 1A selesai; Fase 1C selesai untuk infrastruktur notifikasi & alarm (suara adzan masih placeholder alarm sistem); **Fase 1D selesai**: Kalender Hijriah Umm al-Qura + Masehi + Pasaran Jawa + hari besar lewat Rust `calendar-engine` dan layar `feature:calendar`; Fase 1E selesai untuk Buku Sholawat reader v1 dengan paket konten edisi awal (8 bacaan draf); **Fase 1F selesai**: Arah Kiblat lewat Rust `qibla-engine`, kompas real-time dengan koreksi deklinasi, haptic mendekati kiblat, peringatan kalibrasi sensor; **Widget Jadwal Sholat (Fase 3 awal) selesai**: widget RemoteViews 4×2 dengan waktu sholat berikutnya, hitung mundur Chronometer, progres, 5 waktu hari ini, tanggal Hijriah, dan penyegaran otomatis; **paritas UI Auvalys + Liquid Glass (iterasi 2–23) selesai** (token exact, Plus Jakarta Sans variable, bottom bar LiquidBottomTabs, komponen Backdrop in-tree, popover Pengaturan); **pengaturan fungsional (iterasi 24) selesai**: seluruh kontrol Pengaturan tersimpan di DataStore dan benar-benar mengubah perilaku aplikasi (tema Terang/Gelap/Sistem, hero/gauge, efek performa, pengingat pra-adzan, cadangan lokal, riwayat, halaman info).; **tahap 1 audit kode selesai**: crate/dependency/simbol mati dibersihkan, lisensi satu sumber di `licenses/`, file UI kembali di bawah 500 baris, Rust `fmt` + `clippy -D warnings` bersih.; **tahap 2 audit kode selesai**: modul `:core:common` memusatkan mapper pengaturan → native & formatter (Beranda/Alarm/Widget/Kalender), codec Sholawat + cadangan disatukan, catatan sholat pindah ke DataStore (ikut cadangan, bisa dihapus, migrasi data lama), receiver alarm non-blocking, fallback kompas diperbaiki, tanggal Kalender tidak basi, dan Beranda menunggu pengaturan selesai dimuat.; **tahap 3 audit kode selesai**: 49 unit test JVM + CI GitHub Actions + `scripts/verify.ps1`, state navigasi `AppNavigationState` dengan `rememberSaveable`, hardening backup (batas ukuran/validasi koordinat/pemetaan cadangan), lifecycle katalog Sholawat ditutup saat komposisi dibuang, dan token bayangan `shadow`.; **halaman Saya dirapikan**: ringkasan catatan sholat 7 hari, koleksi Buku Sholawat 4 statistik, satu pintu Pengaturan, footer versi dari PackageManager.; **revamp Sholawat Tahap 1–7 selesai (terverifikasi di HP fisik)**: skema konten v2 (`kind` + `jenis`), data pengguna baru (tag pribadi, catatan, konten kustom, alias judul, preferensi font/bold), auto-scroll dihapus, tab Sholawat (kini tab Majmuk) jadi hub dengan menu jenis bacaan + halaman Favorit + antrean reader (`ReaderSession`), layar **Sholawat Lengkap (Teks Hadroh)** baru dengan tab Semua Sholawat/Kumpulan Kustom, cari + Tag, chip jenis, daftar bernomor, sheet aksi bacaan, form konten kustom, **Kumpulan Kustom & Catatan** lengkap (detail, editor, salin daftar, catatan pribadi, label `Kumpulan` di halaman Saya), serta **Reader baru** (geser antrean, counter `n/total`, top bar 3 aksi, Daftar Isi, "Berikutnya untukmu", sheet Tampilan bacaan dengan font tebal & layar penuh, judul asli alias di kartu sumber); **Tasbih Digital selesai & terverifikasi di HP fisik**: hitungan + target 33/99/100/kustom, pilihan dzikir preset/kustom, undo/reset/simpan, riwayat sesi, layar penuh, tersimpan di DataStore & ikut cadangan lokal.  
> **Tanggal:** 22 Desember 2026

Aplikasi Islami Android yang berfokus pada **ketepatan waktu sholat**, **Buku Sholawat Nusantara**, dan **pengalaman yang tenang serta mudah dipakai semua kalangan**.

## Yang sudah berjalan (Fase 1A + 1C + 1D + 1E + 1F + Widget)

- **Splash & Onboarding first-install** (`:app`, `:feature:onboarding`): splash native jade `#006450` dengan emblem Diqot vector (buku → 6 batang waveform → busur jam 12–6 → wordmark "Diqot · Digital Miqot") beranimasi lembut dan menghormati pengaturan "hapus animasi"; setelah splash, instalasi baru melihat intro 3 halaman fitur berilustrasi Storyset (atribusi tersimpan di `licenses/illustrations/storyset/` + halaman Lisensi) lalu 3 langkah izin wajib yang tidak bisa dilewati — **Lokasi**, **Notifikasi**, **Alarm tepat waktu** — dengan panduan "Buka Pengaturan" bila izin ditolak permanen. Flag `onboarding_done` di DataStore; bisa diulang dari Pengaturan → Info Diqot → **Lihat intro lagi**. Kredit ilustrasi: [`docs/design/illustration-credits.md`](docs/design/illustration-credits.md).
- **Beranda ringkas satu layar**: hero (nama desa saja di kiri atas — ketuk untuk sheet **Info lokasi**: koordinat, ketinggian, zona waktu, akurasi, sumber GPS/internet, waktu diperbarui, tombol Perbarui lokasi; tanggal Hijriah; gauge + jam + hitung mundur; 5 waktu hari ini; kartu catatan sholat) lalu 3 tombol ikon polos berwarna jade + label hitam tanpa kartu (**Kiblat · Tasbih · Kalender**); daftar jadwal lengkap (Imsak–Isya, geser kemarin/besok, ukuran kartu, footnote metode) pindah ke bottom sheet **"Jadwal lengkap"** yang dibuka dari pil "Menuju …" atau baris lima waktu di hero. Pengaturan hanya di tab Saya; kartu "Sholawat & doa harian" dihapus.
- **Lokasi otomatis**: lokasi perangkat diambil otomatis saat konten aplikasi tampil & kembali ke depan (`AutoLocationSync` via `LaunchedEffect` + observer `ON_RESUME`, ambang pindah 250 m, throttle 15 dtk) lalu jadwal & alarm dihitung ulang — tanpa input manual. `DeviceLocationProvider` mengumpulkan fix GPS + Network dan memilih akurasi terbaik (bukan fix pertama). Nama tempat: desa/kelurahan dari OpenStreetMap (Nominatim, atribusi `licenses/OpenStreetMap-ATTRIBUTION.txt`), kecamatan & kabupaten/kota dari Geocoder perangkat; fallback ke Geocoder bila offline. Pengaturan → Lokasi hanya menampilkan lokasi aktif + tombol "Perbarui lokasi sekarang".
- **Gradien jade terang 45% atas** (`DiqotJadeTopGradient` di `DiqotScaffold`/`DiqotLazyScaffold`) untuk halaman **Majmuk**, **Saya**, dan **Pengaturan** (root + subhalaman).
- **Sumber & atribusi Majmuk**: tombol ikon info di header (kartu kurasi di bawah dihapus); sheet dirapikan menjadi ringkasan paket (versi, isi, diperbarui), catatan kurasi, status konten, dan lisensi.
- **Profil hisab** tersedia di Saya → Pengaturan → Waktu Sholat. Indonesia tetap menjadi bawaan. Profil Falak memakai mesin tabel Rust yang kompatibel dengan jadwal harian Digital Falak 2.4.7. [Parameter, migrasi dan hasil pengujian](docs/product/prayer-validation-plan.md).
- Rust core: `prayer-engine` menghitung 8 waktu dengan timezone IANA (`chrono-tz`), ihtiyati per waktu, koreksi ketinggian, faktor Ashar, dan konversi tampilan Istiwak/Ghurubiyah.
- Rust core: `calendar-engine` mengonversi Hijriah (Umm al-Qura, tabel 1300–1600 H) ↔ Masehi, menghitung pasaran Jawa (siklus 5 hari, jangkar 17 Agustus 1945 = Jumat Legi), menyusun grid bulanan, dan menyediakan 9 hari besar/peringatan Islam bersumber.
- Rust core: `qibla-engine` menghitung bearing lingkaran besar dari Utara sejati (0–360°) dan jarak ke Ka'bah (haversine, km) dari koordinat pengamat.
- Rust core: `sholawat-engine` mem-parse dan memvalidasi paket konten JSON berversi skema v3 (`bait` eksplisit `shadr`/`ajuz`, `kind` + `jenis`; paket v2 lama tetap dibaca sebagai kompatibilitas lalu ditulis ulang ke v3), menormalisasi teks Latin/Arab, melayani katalog, filter kind/jenis, lookup, dan pencarian berperingkat, serta memvalidasi/menormalisasi dan mencari **konten kustom pengguna** dengan normalisasi + sinonim yang sama.
- **91 tes Rust lulus** (18 prayer-engine, 26 sholawat-engine, 9 calendar-engine, 4 qibla-engine, 22 music-engine, 12 bindings), termasuk golden solar reference Jakarta Desember 2026 (timeanddate.com, toleransi 90 detik), test konversi standar waktu, roundtrip harian Hijriah↔Masehi 1440–1450 H, jangkar pasaran, referensi arah kiblat beberapa kota, validasi paket konten Sholawat skema v3 (+ kompatibilitas baca v2), validasi + pencarian konten kustom, serta parser Innertube, pemilihan format audio, antrean, dan validasi paket modul musik.
- **138 unit test JVM Android lulus di 23 kelas** (codec Sholawat & cadangan, filter/salin kumpulan Sholawat, parser bait/hemistich Arab, slot & penerapan kashida, pemetaan konten kustom ke reader, rekomendasi "Berikutnya untukmu" & antrean jenis, logika & codec Tasbih Digital, formatter Hijriah/jam/label, mapper pengaturan → native, draft pengaturan hisab, helper tanggal/zona, ringkasan catatan sholat mingguan, encoder state navigasi termasuk antrean reader, overlay kumpulan/catatan/Tasbih, Now Playing & mode Musik beserta key lama, format kalender, logika/codec/API client/downloader/installer Modul Musik, installer/codec/versi paket Majmuk, cadangan termasuk bagian musik), dijalankan lewat `scripts/verify.ps1` dan CI `.github/workflows/ci.yml`.
- UniFFI + native library untuk `arm64-v8a`, `armeabi-v7a`, `x86_64`.
- **Pengaturan** (`feature:settings`): hub 3 grup (**Ibadah · Tampilan · Sistem**) + **Info Diqot** (versi dinamis); semua pemilih opsi memakai `SettingsNavRow` + `DiqotSingleChoiceSheet` kaca (tanpa popover); **Waktu Sholat** (preset metode + parameter lanjutan dilipat), **Notifikasi & Adzan** (mode per waktu + pengingat sebelum adzan), **Tampilan** (tema, pratinjau hero, jam & jadwal, ukuran kartu, layar & navigasi), **Performa** (mode, tes ponsel, kualitas render), **Umum**, **Data** (penyimpanan, paket konten, cadangan via sheet, riwayat & catatan), **Diagnostik** (status izin auto-refresh saat resume + tes notifikasi), serta **Panduan & FAQ / Privasi / Sumber data** ringkas.
- **Notifikasi & alarm** (`platform:notification`, `platform:alarm`): 3 channel (suara/getar/senyap), exact alarm untuk Subuh–Isya (Imsak opsional), reschedule otomatis saat pengaturan berubah, receiver boot/timezone/time change, aksi Hentikan, tes notifikasi. **Suara masih placeholder alarm sistem.**
- **Buku Sholawat** (`core:sholawat`, `feature:sholawat`) — revamp selesai Tahap 1–7, terverifikasi di HP fisik (lihat [`docs/product/sholawat-revamp-plan.md`](docs/product/sholawat-revamp-plan.md)):
  - **Hub Sholawat**: header ringkas `Sholawat` + tombol **Favorit** (bintang + jumlah), pencarian lintas jenis via Rust core, kartu **"Lanjut membaca"** ringkas dengan tombol **X** yang melipat kartu menjadi tombol kaca kecil di kiri tombol Favorit (animasi fade/scale/expand, tap untuk buka lagi) + sheet Riwayat, kartu unggulan **Sholawat Lengkap (Teks Hadroh)** dengan jumlah `N sholawat`, grid 4 jenis bacaan ringkas (**Kitab Maulid**, **Mahallul Qiyam**, **Rotib**, **Yasin & Tahlil**) dengan deskripsi marquee 1 baris (fade hanya di kanan), serta kartu kurasi ringkas + sheet Sumber & atribusi.
  - **Favorit**: halaman tersendiri lintas jenis (katalog + konten kustom) dengan pencarian di favorit.
  - **Reader baru**: antrean bacaan dari daftar asal (hasil Sholawat Lengkap, Favorit, daftar jenis, kumpulan, riwayat) dengan **geser kiri/kanan** (tanpa memutar di ujung, aman dari gesture balik sistem) + tombol sebelumnya/berikutnya + counter `n/total` saat total > 1; top bar kaca 3 aksi (favorit, bookmark, daftar isi); bar bawah kaca `‹ Aa ›`; **Sheet Daftar Isi** (nomor bagian, jumlah potongan, bagian aktif disorot, tap lompat); **"BERIKUTNYA UNTUKMU"** maks 3 kartu bernomor setelah Sumber & atribusi (tap membuka bacaan dengan antrean yang sama atau antrean daftar jenisnya); **Sheet Tampilan bacaan** (mode Lengkap / Arab + Latin / Arab saja, toggle tebal teks Arab dan Latin & arti, font selector hanya muncul bila varian > 1, slider ukuran huruf Arab 22–48 sp dan Latin 14–24 sp, layar tetap menyala, tombol **Layar penuh** imersif); teks non-Arab (konten Lokal/Suluk) tetap tampil walau mode `Arab saja`; **layout bait Arab adaptif**: passage qasidah dengan pemisah hemistich (`۞`/`*`/`|`) dipecah menjadi shadr (kanan) dan ajuz (kiri) dengan ornamen **`۞` tetap tampil** sebagai penanda batas (di akhir baris shadr saat bertingkat, di celah tengah saat dua kolom); otomatis bertingkat di HP portrait/font besar (shadr rata kanan, ajuz di bawahnya rata kiri) dan dua kolom RTL bila lebar cukup & tiap hemistich muat satu baris; pilihan `Susunan bait: Otomatis · Dua kolom · Bertingkat` + toggle `Rapikan kashida (dua kolom)` (sisip tatweel `ـ` hanya di slot aman: huruf sambung, tanpa memecah lam-alif/`الله`, khusus tampilan) + selector `Font Arab: Amiri · Scheherazade New` di sheet Tampilan bacaan (tersimpan & ikut cadangan), sementara salawat utuh/prosa tetap satu kolom (detail [`docs/product/sholawat-bait-layout.md`](docs/product/sholawat-bait-layout.md)); header bacaan ringkas (hanya judul Arab; overline jenis, badge draf, judul besar, dan penulis dihapus, judul & subjudul top bar bisa berjalan/marquee dengan fade kanan saja), label bagian bergaya light, tombol pill kecil **Sumber & atribusi** berikon info yang membuka sheet berisi semua info (penyusun, sumber, atribusi, lisensi, `Judul asli` saat alias aktif, status `Kustom, belum diverifikasi` untuk konten kustom, catatan draf, versi paket); kembali ke daftar asal; mode kumpulan memakai teks lebih besar. Font: Amiri Regular + Bold, Scheherazade New Regular + Bold, Plus Jakarta Sans variable (OFL). **Auto-scroll sudah dihapus.**
  - **Sholawat Lengkap (Teks Hadroh)**: tombol kaca **`+`** di top bar untuk menambah sholawat kustom di tab Semua (FAB bawah dihapus) atau membuka popover `Buat Catatan`/`Buat Kumpulan` di tab Kumpulan Kustom; tab **Semua Sholawat | Kumpulan Kustom** berupa pill Liquid Glass berikon di bagian bawah layar; cari judul/isi + tombol **Tag** (filter kombinasi + kelola tag); chip jenis kecil **Semua · Suluk · Arab · Lokal**; daftar bernomor ringkas (jarak 8 dp, judul 1 baris) dengan label jenis & `Kustom` berupa teks kecil light abu-abu tanpa pill, bintang favorit, dan pensil aksi (ubah judul tampilan/alias, beri tag, tambah ke kumpulan, edit/hapus konten kustom); konten kustom berlabel `Kustom, belum diverifikasi`.
  - **Kumpulan Kustom & Catatan**: tab kedua berisi header `N Kumpulan & Catatan` + toggle **Kartu/Daftar**, kartu kumpulan (jumlah bacaan, penanda catatan) dengan menu **Ubah/Salin daftar/Hapus**, daftar catatan pribadi (cuplikan, kumpulan terkait, waktu diubah); tombol sticky bawah dihapus — aksi **Buat Catatan** & **Buat Kumpulan** muncul lewat tombol **`+`** di top bar sebagai **popover menu spring** yang mekar dari tombol (komponen popover kaca `DiqotPopoverHost` di `core:designsystem`). Layar **Detail kumpulan**: bacaan bernomor dengan tekan-tahan-geser & tombol hapus, tambah bacaan lewat sheet cari, catatan kumpulan, ubah nama, salin daftar ke clipboard, hapus dengan konfirmasi, tombol **Mulai** (reader mode kumpulan, kembali ke detail). **Editor kumpulan**: nama, catatan (maks 500), pilih & urutkan bacaan katalog + kustom dengan pencarian. **Editor catatan**: judul (maks 60), isi (maks 2000), pilihan `Kaitkan ke kumpulan` (termasuk `Tidak dikaitkan`), hapus dengan konfirmasi. Label statistik `Majelis` di halaman Saya diganti `Kumpulan`.
  - Data pengguna di DataStore: favorit, bookmark, riwayat, preferensi baca (font Arab/Latin & bold), kumpulan (dengan catatan), tag pribadi, catatan pribadi, konten kustom, dan alias judul — semuanya ikut cadangan lokal JSON.
  - Paket konten skema v3: **APK tidak membundel konten sama sekali** — seluruh kategori (termasuk **Sholawat Lengkap**) kosong saat pemasangan baru dan baru menarik paket dari manifest GitHub saat pengguna menekan **Unduh paket**. Paket online `sholawat-lengkap` `v0.5.0-draft` berisi **274 bacaan draf**: **256 sholawat tunggal** (`jenis=arab`) + **18 suluk** (`jenis=suluk`) dari repositori GitHub **`afaf-tech/sholawat-json`** (MIT) yang diunduh langsung dari GitHub (tanpa CDN/API) — 2.928 bait, teks Arab berharakat, transliterasi, dan terjemahan Indonesia sesuai data sumber (sebagian kecil belum ada terjemahan/latin). ID berawalan `tunggal-` / `suluk-`; 8 contoh lama, 50 qosidah tanpa harakat, dan 22 id uji sudah dihapus lewat `removedIds` (total 80 id). Halaman **Sholawat Lengkap** punya ikon info paket di top bar di samping tombol `+` (dot penanda bila ada pembaruan; sheet versi, Cek pembaruan, Perbarui, Hapus paket); halaman kategori lain memakai gate ringkas dan ikon info paket yang sama di top bar.
- **Paket Konten Majmuk per kategori** (`core:sholawat`, `feature:sholawat`, `feature:settings`; detail [`docs/product/majmuk-content-packs.md`](docs/product/majmuk-content-packs.md)): 5 paket terpisah (`Sholawat Lengkap`, `Kitab Maulid`, `Mahallul Qiyam`, `Rotib`, `Yasin & Tahlil` diunduh dari manifest pusat `majmuk-manifest.json` + SHA-256 + validasi Rust) menggantikan satu file bundel tunggal. Tiap halaman kategori punya gate unduh + progress + coba lagi; setelah terpasang tampil kartu info paket (versi, jumlah bacaan, cek pembaruan, perbarui, hapus/kembalikan ke bawaan). **Pembaruan Model B**: digabung per-ID di Rust — bacaan baru ditambah, bacaan ber-ID sama diperbarui, bacaan lama dipertahankan kecuali dihapus resmi lewat `removedIds` manifest; data pengguna (favorit, riwayat, kumpulan, catatan) aman. Pengaturan → Data → **Paket Konten Majmuk** mengelola kelima paket + switch **Perbarui otomatis** (cek manifest saat tab Majmuk dibuka, TTL 10 menit, hanya memperbarui paket yang sudah terpasang). Script publisher `scripts/build-majmuk-manifest.ps1` menghasilkan manifest (sha256, ukuran, removedIds) dari `content/majmuk/*.json`. Hosting manifest di raw GitHub `fardzridz/diqotapp` (`content/majmuk/manifest.json`, `MajmukDefaults.MANIFEST_URL`; repo perlu publik agar bisa diunduh HP).
- **Tasbih Digital** (`core:tasbih`, `feature:tasbih`; detail [`docs/product/tasbih-status.md`](docs/product/tasbih-status.md)): dibuka dari pintasan **Tasbih** di Beranda. Lingkaran hitung 300 dp dengan cincin progres per putaran, angka besar, getar halus tiap ketukan + getar tegas saat target tercapai; target **33 · 99 · 100 · kustom 1–999**; pilihan dzikir (5 preset berteks Arab + dzikir kustom maks 40 karakter); tombol **Undo**, **Reset** (konfirmasi), **Selesai & Simpan**; sheet **Riwayat tasbih** (maks 50 sesi, hapus per entri / semua); **layar penuh** dengan tombol keluar. State (dzikir, hitungan berjalan, target, riwayat) tersimpan atomik di DataStore `diqot_tasbih` dan ikut cadangan lokal JSON.
- **Modul Alhan (Musik)** (`core:music`, `feature:music`, `platform:media`; detail [`docs/product/music-module-plan.md`](docs/product/music-module-plan.md)) — selesai Tahap 0–6, terverifikasi di HP fisik: bottom bar morph Normal ↔ Alhan (kapsul LiquidTabs Kyant0, tab **Sholawat** diganti nama **Majmuk**, tombol Cari diganti tombol **Alhan**), gate paket modul data JSON + SHA-256 (manifest + paket di-host online di raw GitHub `fardzridz/diqotapp`: `content/alhan/music-module-manifest.json` + `content/alhan/music-module.json`, dihasilkan `scripts/build-alhan-manifest.ps1`), tab **Alhan** (judul `Alhan`; cari via YouTube Music Innertube langsung — klien `WEB_REMIX` untuk pencarian + fallback `IOS_PRODUCER` untuk stream — dengan filter **Lagu / Video / Semua** memakai token `params` ala Auvalys + fallback otomatis, chip kategori, riwayat, favorit, "Lanjut putar", dan **Playlist** pribadi yang ikut cadangan), mini player + Now Playing (seek, acak, ulang, favorit, unduh, **timer tidur** 15/30/45/60 mnt atau sampai lagu selesai, sheet **Antrean** ala Auvalys: filter Semua/Belum diputar/Sudah diputar, mode Ubah dengan Pilih semua/Pilih yang sudah diputar lalu Putar berikutnya/Nanti/Keluarkan, tambah ke playlist), Media3 ExoPlayer foreground service + notifikasi, tab Download (progres/batal/coba lagi, unduhan **Range** per 4 MiB + resume cepat, salinan publik **Music/Diqot** via MediaStore, **Bagikan** via FileProvider, putar offline dari file lokal, hapus), **notifikasi** (playback Media3, progres unduhan foreground service + Batal + Unduhan selesai, timer tidur + Matikan timer), tab Pengaturan memakai komponen baris kanonik `DiqotSettings*` (header seksi, kartu grup, nav/switch/destructive row): kualitas audio via bottom sheet, switch Wi-Fi only & riwayat pencarian, aksi data (hapus riwayat, cache cover, semua unduhan), info modul via sheet kaca, cek pembaruan modul, dan hapus modul; gradien jade atas juga dipakai semua tab Alhan., serta cadangan pengaturan/favorit/riwayat Alhan. Nama internal kode (`Music*`, `music-engine`, `diqot_music`) tidak berubah.
- **Desain & navigasi paritas Auvalys** (`core:designsystem`, `feature:home`, `feature:sholawat`, `feature:tasbih`, `feature:profile`, `feature:settings`):
  - Token exact dari sampling screenshot + ekstrak `rea-avalys/`: kanvas `#F2F3F8`/`#0B0D0C`, kartu putih radius 12 padding 16 (margin layar 16), muted `#E7E8EC`, track `#DADBDB`, tile ikon `#6F757C` + ikon putih, switch `#34C759`/`#E4E4E4`, teks `#15181B`/`#464C52`/`#666C74`; **tanpa border di seluruh UI**.
  - **Bentuk sudut kontinu (Kyant0/Shapes 1.2.1, Apache-2.0, di-vendor di `com.kyant.shapes`):** seluruh kartu, tombol, pil, chip, sheet, dialog, field, popover, dan ornamen Canvas memakai `RoundedRectangle` / `UnevenRoundedRectangle` / `Capsule` (`RoundedCornerStyle.Continuous`) lewat token `DiqotShapes`; lapisan Backdrop (`Lens.kt`, `HighlightStyle.kt`) menerima `RoundedRectangularShape` agar refraksi & highlight kaca mengikuti bentuk yang sama.
  - **Bottom sheet kaca Liquid Glass** (`DiqotBottomSheetHost` + `DiqotBottomSheet`): seluruh bottom sheet dirender di jendela yang sama dengan halaman memakai Backdrop Kyant0 (blur 16 dp, lensa tepi 20/24 dp, vibrancy, highlight, bayangan), tint permukaan ±76–80%, scrim 34%, slide-up spring, tarik handle untuk menutup, back/tap scrim, serta inset keyboard & navigation bar; otomatis fallback solid saat efek Performa dimatikan.
  - **Plus Jakarta Sans variable** dibundel (SIL OFL 1.1) + skala tipografi HIG Auvalys (judul halaman 34/41 W800, judul kartu/sheet 20/25 W700, item 17/22 W600, body 17/22, small 15/20, label tab 11/13); Amiri Regular + Bold dan Scheherazade New Regular + Bold (SIL OFL 1.1) untuk bacaan Arab.
  - **Ikon beranimasi Moving Icons + Lucide** (`DiqotAnimatedIcon`, `DiqotIconSpecs`): satu set ikon 24×24 tanpa alias ganda; ikon tombol/tab/Cari/check beranimasi saat ditekan atau dipilih; ikon tasbih dari IconOven (MIT via Iconify). Lisensi di `licenses/MovingIcons-LICENSE.txt`, `Lucide-LICENSE.txt`, `IconOven-NOTICE.txt`.
  - **Chip & icon tile konsisten**: `DiqotFilterChip` (area sentuh 48 dp) menggantikan pill buatan fitur; skala `DiqotIconTileSize` (Small 32, Medium 40, Large 48, Hero 60 dp) dipakai semua tile ikon; `DiqotScaffold`/`DiqotLazyScaffold` + `DiqotSubpageTopBar` menyatukan kerangka layar.
  - Bottom bar persis `zc0.a`: pill kaca 64 dp + tombol **Cari** bulat 64 dp terpisah, tab aktif berpil sendiri, ikon outline↔filled dari path `pb0.z0` (Home, Library, Person, Search); tombol Cari membuka tab Majmuk (dahulu Sholawat) dan memfokuskan pencarian. 3 tab: **Beranda, Majmuk, Saya**.
  - Tab **Saya** punya tombol kaca Info & Pengaturan di kanan atas, kartu koleksi sholawat (statistik nyata), hub pengaturan dengan tile 30 dp dan ringkasan nilai aktif, serta kartu Tentang.
  - **Micro-UX:** getar halus di semua tombol/tab/radio/segmen/switch, tekan mengecil spring + ripple, switch bisa digeser (drag), segmented 32 dp dengan pemisah tipis, dan **reorder kumpulan tekan-tahan-geser** (kartu terangkat + getar + pindah posisi).
  - **Pengaturan** punya kolom "Cari pengaturan" yang menyaring bagian; Reader memakai top bar kaca, kontrol bawah kaca blur, sheet tampilan dengan segmented pill & switch, sheet bookmark.
  - Refactor file: semua file UI < 500 baris (terbesar `ReadingActionSheet.kt` 488, `ReaderScreen.kt` 486, `KumpulanDetailScreen.kt` 481); `DiqotApp` dipecah ke `AppNavigation.kt` + `AppOverlayHost.kt`, `HomeHero` ke `HomeHeroCenter.kt`, `SettingsPopover` ke `SettingsPopoverState.kt` + `SettingsPopoverItems.kt`; detail di [`docs/design/auvalys-ui-redesign.md`](docs/design/auvalys-ui-redesign.md), [`docs/product/ui-redesign-status.md`](docs/product/ui-redesign-status.md), [`docs/product/code-audit-phase-1.md`](docs/product/code-audit-phase-1.md), dan [`docs/product/code-audit-phase-2.md`](docs/product/code-audit-phase-2.md).
- **Pengaturan fungsional penuh (iterasi 24)** — tidak ada lagi kontrol placeholder:
  - **DataStore** (`core:preferences`) menyimpan seluruh pengaturan: lokasi, hisab, notifikasi, tampilan, umum, performa, dan data.
  - **Tampilan:** tema Ikuti sistem/Terang/Gelap (berlaku langsung + ikon status bar), gaya Hero Ringkas/Penuh, gauge setengah lingkaran/lingkaran penuh, latar hero gradien/polos, geser jadwal Beranda untuk ganti hari (kemarin/besok), layar tetap menyala, getaran, sorot waktu berikutnya, nama tab (Semua/Tab aktif/Tanpa nama), lanjutkan tab terakhir, tampilkan Imsak & Dhuha, ukuran kartu jadwal (Kecil/Sedang/Besar), animasi Liquid Glass, animasi marquee lokasi.
  - **Umum:** tanggal ikut zona ponsel, pengingat sebelum adzan 5–20 menit (alarm tambahan nyata di `PrayerAlarmScheduler` + notifikasi "Sebentar lagi …"), letak bacaan baru di kumpulan (atas/akhir), halaman Panduan & FAQ.
  - **Performa:** mode Otomatis/Hemat/Seimbang/Maksimal/Kustom benar-benar mengatur efek kaca (blur, lensa, kromatik, kilau), animasi tab, marquee, getaran, preload paket, dan kualitas render; **Tes ponsel** mengukur fps nyata ±2 detik lalu merekomendasikan mode.
  - **Data:** angka penyimpanan nyata (APK, paket konten, data lokal, cache), kelola **Paket Konten Majmuk** (5 paket kategori: status, versi, jumlah bacaan, unduh/perbarui/hapus, perbarui otomatis, cek pembaruan semua), bersihkan cache, **cadangan lokal JSON** (simpan/pulihkan/impor pengaturan via SAF) untuk pengaturan + favorit/bookmark/riwayat/kumpulan/catatan/tag/konten kustom + Alhan, hapus riwayat bacaan dengan konfirmasi, toggle simpan riwayat.
  - **Info Diqot:** halaman Lisensi sumber terbuka (teks OFL Plus Jakarta Sans/Amiri, MIT/ISC ikon Moving Icons/Lucide/IconOven, Apache/Notice Backdrop & Shapes dibundel sebagai aset), Kebijakan privasi, dan Sumber data.
  - Kontrol tanpa backend dihapus (bahasa lain, widget, gerak layar, lipat saat menggulir, gaya ikon, kalender Hijriah lain, kabar pembaruan paket, unduh audio adzan, cache jadwal/gambar palsu, simpan pencarian). Detail: [`docs/product/settings-functional-status.md`](docs/product/settings-functional-status.md).
- **Kalender Hijriah & Pasaran Jawa (Fase 1D)** (`feature:calendar`, `core:nativebridge`):
  - Layar **Kalender** dibuka dari ubin "Kalender" di Beranda atau dengan mengetuk tanggal Hijriah di bar atas hero.
  - Mode **Hijriah** (default) dan **Masehi**; navigasi bulan sebelumnya/berikutnya + tombol "Hari ini"; subjudul menampilkan rentang kalender pasangannya (mis. "Rajab 1448 H" → "10 Des 2026 – 8 Jan 2027").
  - Tiap sel menampilkan tanggal utama, tanggal kalender lain, dan **pasaran Jawa**; hari ini disorot gelap, tanggal terpilih lime, hari besar diberi titik.
  - Ketuk tanggal → kartu detail: tanggal Hijriah & Masehi lengkap, hari, **weton** (hari + pasaran), serta hari besar dengan deskripsi dan sumber.
  - Daftar "Hari besar & peringatan" bulan tampilan (Tahun Baru Hijriah, Asyura, Maulid Nabi, Isra Mikraj, Awal Ramadhan, Nuzulul Qur'an, Idul Fitri, Puasa Arafah, Idul Adha) — dapat diketuk untuk memilih tanggalnya.
  - Hari ini mengikuti pengaturan "Tanggal ikut zona ponsel"; tanggal Hijriah di Beranda kini memakai Rust core yang sama dengan layar Kalender. Detail & batasan: [`docs/product/phase-1d-status.md`](docs/product/phase-1d-status.md).
- **Arah Kiblat (Fase 1F)** (`feature:qibla`, `platform:sensor`, `core:nativebridge`):
  - Layar **Arah Kiblat** dibuka dari ubin "Kiblat" di Beranda (menggantikan ubin lama; Kumpulan & Catatan ada di tab Majmuk → Sholawat Lengkap → tab Kumpulan Kustom).
  - Dial kompas berputar mengikuti arah hadap ponsel (dari Utara sejati), penunjuk tetap di puncak = arah pandang ponsel, panah + lencana Ka'bah menempel pada bearing kiblat; saat sejajar muncul halo & cincin lime.
  - Angka arah kiblat + 8 arah mata angin (mis. "295,2° · Barat Laut"), jarak ke Ka'bah (mis. "7.920 km"), nama & koordinat lokasi, plus status "Putar ponsel ke kanan/kiri N°" → "Hampir menghadap kiblat" → "Sudah menghadap kiblat".
  - **Haptic**: getar halus saat masuk zona ±12° dari kiblat dan getar lebih tegas saat mulai menghadap (±4°), hanya saat berpindah zona.
  - **Sensor**: `CompassProvider` memakai `TYPE_ROTATION_VECTOR` (fallback akselerometer + magnetometer), koreksi deklinasi magnetik → Utara sejati via `GeomagneticField`, dan low-pass filter agar jarum halus.
  - **Kalibrasi & peringatan**: kartu peringatan "Akurasi kompas rendah" + panduan gerakan angka 8 saat akurasi Low/Unreliable; kartu "Sensor kompas tidak tersedia" + fallback memakai angka arah kiblat bila perangkat tak punya kompas.
  - Offline penuh; detail & bukti uji: [`docs/product/phase-1f-status.md`](docs/product/phase-1f-status.md).
- **Widget Jadwal Sholat** (`platform:widget`, RemoteViews — tanpa Glance):
  - Widget layar utama 4×2 sel (dapat diubah ukuran, min 250×110 dp) bergaya kartu jade rounded: nama lokasi + tanggal Hijriah, waktu sholat berikutnya + jam (lime), **hitung mundur Chronometer live** ("2.19.07 lagi"), progress bar lime menuju waktu berikutnya, dan lima kolom waktu hari ini (kolom berikutnya disorot lime).
  - Data offline dari pengaturan + Rust core (`prayer-engine`, `calendar-engine`), termasuk mengikuti standar waktu tampilan (Waktu Setempat/Istiwak/Ghurubiyah) dan format 12/24 jam pengguna.
  - Diperbarui saat widget ditambah/di-update, saat pengaturan aplikasi berubah, saat boot/perubahan waktu/zona, dan otomatis tepat setelah waktu sholat berikutnya lewat alarm internal (tanpa izin exact alarm); klik widget membuka aplikasi.
  - Detail & bukti uji: [`docs/product/widget-prayer-status.md`](docs/product/widget-prayer-status.md).
- **DataStore** (`core:preferences` untuk pengaturan, `core:sholawat` untuk data Buku Sholawat); **LocationManager** (`platform:location`) untuk GPS; **CompassProvider** (`platform:sensor`) untuk kompas; **PrayerWidgetProvider/Updater** (`platform:widget`) untuk widget.
- Beranda membaca pengaturan, menghitung ulang via Rust, menampilkan countdown + progress bar menuju sholat berikutnya, jadwal hari ini, serta ubin shortcut "Buku Sholawat", "Kalender", "Kiblat", dan "Pengaturan".
- Berjalan di emulator x86_64 API 36 (tema terang & gelap) dan HP fisik Xiaomi 2602DPT53G (Android 17); screenshot terbaru ada di [`docs/design/preview/`](docs/design/preview/) (`parity-*.png`).
- **Belum ada** rekaman adzan/tarhim berlisensi, kalender Hijriah selain Umm al-Qura, daftar libur nasional Indonesia, teks lengkap sholawat yang terverifikasi, audio sholawat, atau widget jam/kalender terpisah.

![Beranda paritas Auvalys (tema terang)](docs/design/preview/parity-home-light.png)

![Katalog Sholawat paritas Auvalys (tema terang)](docs/design/preview/parity-sholawat-light.png)

![Tab Saya paritas Auvalys (tema terang)](docs/design/preview/parity-saya-light.png)

![Pengaturan dengan pencarian gaya Auvalys](docs/design/preview/parity-settings-light.png)

![Reader dengan font Amiri (tema terang)](docs/design/preview/parity-reader-light.png)

![Sheet Tampilan bacaan](docs/design/preview/parity-reader-display-sheet.png)

![Beranda paritas Auvalys (tema gelap)](docs/design/preview/parity-home-dark.png)

> **Penting:** semua preset & parameter sholat masih **pembanding**, belum divalidasi ahli falak. Lihat [`docs/product/prayer-validation-plan.md`](docs/product/prayer-validation-plan.md). Konvensi Ghurubiyah (sunset dasar = 12:00) juga perlu konfirmasi ahli. Suara notifikasi saat ini memakai alarm sistem, bukan rekaman adzan resmi. **Konten Buku Sholawat edisi awal seluruhnya berstatus draf**, transliterasi dan terjemahan belum direview ahli; teks lengkap Burdah, Diba, Barzanji, Simtudduror, Qasidah Mudhariyah, dan bacaan majelis lain belum dibundel. Lihat [`docs/product/sholawat-content-pipeline.md`](docs/product/sholawat-content-pipeline.md).

## Prinsip inti

1. **Akurasi dulu, baru fitur.** Perhitungan waktu sholat harus dapat diuji, dijelaskan metodenya, dan divalidasi oleh ahli.
2. **Offline-first.** Fitur inti berjalan tanpa server dan tanpa akun.
3. **Tenang, bukan ramai.** UI bersih, ruang lega, animasi halus, tanpa iklan dan tanpa gamifikasi berlebihan.
4. **Konten yang bertanggung jawab.** Teks keagamaan, terjemahan, dan audio harus jelas sumbernya, terverifikasi, dan dihormati hak lisensinya.
5. **Satu identitas.** Core engine Rust, platform Android Kotlin, UI Jetpack Compose — bukan campuran framework yang tidak perlu.

## Dokumen

| Dokumen | Isi |
|---|---|
| [`docs/product/mini-prd.md`](docs/product/mini-prd.md) | Mini-PRD: masalah, pengguna, 14 modul, scope MVP, kebutuhan fungsional/nonfungsional, metrik, risiko. |
| [`docs/product/mvp-roadmap.md`](docs/product/mvp-roadmap.md) | Roadmap fase 0–4, vertical slice, urutan pekerjaan, exit criteria. |
| [`docs/product/phase-0-status.md`](docs/product/phase-0-status.md) | Status Fase 0: fondasi Rust + Compose + UniFFI. |
| [`docs/product/phase-1a-status.md`](docs/product/phase-1a-status.md) | Status Fase 1A: lokasi, pengaturan, standar waktu, bukti runtime, batasan. |
| [`docs/product/phase-1c-status.md`](docs/product/phase-1c-status.md) | Status Fase 1C: notifikasi, alarm exact, reschedule, diagnostik, bukti runtime, batasan. |
| [`docs/product/phase-1d-status.md`](docs/product/phase-1d-status.md) | Status Fase 1D: kalender Hijriah Umm al-Qura + Masehi, pasaran Jawa, hari besar, bukti uji, batasan. |
| [`docs/product/phase-1f-status.md`](docs/product/phase-1f-status.md) | Status Fase 1F: Arah Kiblat — qibla-engine, kompas real-time, haptic, kalibrasi sensor, bukti uji, batasan. |
| [`docs/product/widget-prayer-status.md`](docs/product/widget-prayer-status.md) | Status Widget Jadwal Sholat: RemoteViews, data & penjadwalan pembaruan, bukti uji di HP, batasan. |
| [`docs/product/phase-1e-status.md`](docs/product/phase-1e-status.md) | Status Fase 1E: Buku Sholawat reader v1, bukti runtime, persistensi, batasan konten draf. |
| [`docs/product/sholawat-content-pipeline.md`](docs/product/sholawat-content-pipeline.md) | Skema paket konten sholawat v1, validasi, pencarian, alur impor & review konten. |
| [`docs/product/ui-redesign-status.md`](docs/product/ui-redesign-status.md) | Status redesign UI Auvalys-style, navigasi glass, refactor file, bukti uji emulator, batasan. |
| [`docs/product/settings-functional-status.md`](docs/product/settings-functional-status.md) | Status pengaturan fungsional (iterasi 24): model DataStore baru, efek yang terhubung, cadangan lokal, halaman info, bukti uji, batasan. |
| [`docs/design/auvalys-ui-redesign.md`](docs/design/auvalys-ui-redesign.md) | Pemetaan komponen Auvalys ke Diqot, struktur navigasi baru, peta refactor, aturan tanpa border. |
| [`docs/design/illustration-credits.md`](docs/design/illustration-credits.md) | Kredit, sumber, dan lisensi ilustrasi onboarding (Storyset, atribusi wajib). |
| [`docs/product/prayer-validation-plan.md`](docs/product/prayer-validation-plan.md) | Rencana & status validasi perhitungan; golden solar reference; data yang masih perlu disepakati ahli. |
| [`docs/architecture/architecture.md`](docs/architecture/architecture.md) | Pembagian Rust/Kotlin/Compose, struktur modul, kontrak UniFFI, storage, testing, build. |
| [`docs/design/design-brief.md`](docs/design/design-brief.md) | Arah visual “Monochrome Dawn”, warna, tipografi, komponen, motion, screen direction. |
| [`docs/design/design-tokens.md`](docs/design/design-tokens.md) | Penjelasan token dan aturan pemakaian. |
| [`design-system/tokens/diqot.tokens.json`](design-system/tokens/diqot.tokens.json) | Token machine-readable (referensi). Implementasi Compose aktif ada di [`Tokens.kt`](android/core/designsystem/src/main/kotlin/id/far/diqot/core/designsystem/Tokens.kt). |
| [`docs/product/code-audit-phase-1.md`](docs/product/code-audit-phase-1.md) | Status audit kode Tahap 1: pembersihan crate/dependency/simbol mati, lisensi satu sumber, perbaikan kecil, pemecahan file. |
| [`docs/product/code-audit-phase-2.md`](docs/product/code-audit-phase-2.md) | Status audit kode Tahap 2: `:core:common`, codec terpadu, tracker DataStore + backup/hapus, receiver non-blocking, perbaikan kompas & tanggal. |
| [`docs/product/code-audit-phase-3.md`](docs/product/code-audit-phase-3.md) | Status audit kode Tahap 3: 49 unit test JVM, CI + `scripts/verify.ps1`, state navigasi `rememberSaveable`, hardening backup, lifecycle katalog, token bayangan. |
| [`docs/product/profile-page-status.md`](docs/product/profile-page-status.md) | Status halaman Saya: ringkasan catatan sholat 7 hari, koleksi 4 statistik, satu pintu Pengaturan, footer versi. |
| [`docs/product/sholawat-revamp-plan.md`](docs/product/sholawat-revamp-plan.md) | Rencana revamp Sholawat: hub jenis bacaan, Sholawat Lengkap gaya Teks Hadroh (Semua/Suluk/Arab/Lokal, Kumpulan Kustom), tag, catatan, reader baru, skema konten v2, tahapan. |
| [`docs/product/tasbih-status.md`](docs/product/tasbih-status.md) | Status Tasbih Digital: fitur, penyimpanan DataStore + cadangan, daftar file, tes, batasan. |
| [`docs/product/majmuk-content-packs.md`](docs/product/majmuk-content-packs.md) | Paket Konten Majmuk per kategori: 5 paket (Sholawat Lengkap baseline + Kitab Maulid/Mahallul Qiyam/Rotib/Yasin & Tahlil), manifest pusat, gate unduh, pembaruan Model B (gabung per-ID + `removedIds`), auto-update, script manifest, peta file & batasan. |
| [`docs/product/music-module-plan.md`](docs/product/music-module-plan.md) | Rencana & status Modul Alhan (Musik) (Tahap 0–6 selesai: dokumen, Rust `music-engine`, `:core:music`, mode root Alhan + bottom bar morph + gate "Unduh modul Alhan", pemutar Media3 + tab Alhan + Now Playing, Download/offline, Pengaturan + cadangan; terverifikasi di HP fisik, hosting manifest menunggu URL nyata; nama tab: `Sholawat` → `Majmuk`, `Musik` → `Alhan`): bottom bar morph Alhan · Download · Pengaturan, gate berbasis paket data JSON + SHA-256, sumber lagu YouTube Music Innertube langsung (bukan server Auvalys; pencarian `WEB_REMIX` + fallback stream `IOS_PRODUCER`), cakupan fitur v1, arsitektur `music-engine` + `:core:music` + `:platform:media` + `:feature:music`, data/backup, risiko, tahapan. |
| [`docs/product/sholawat-bait-layout.md`](docs/product/sholawat-bait-layout.md) | Layout bait sholawat Arab: parser hemistich `۞`/`*`/`|`, ornamen pemisah, layout bertingkat/dua kolom adaptif, kashida otomatis opsional, font kedua Scheherazade New; layout Latin ditunda. |
| [`docs/product/rust-usage-audit.md`](docs/product/rust-usage-audit.md) | Audit penggunaan Rust: batas Rust vs Kotlin, pemindahan validasi/pencarian konten kustom + picker ke Rust, perbaikan notifikasi/widget/tracker, sinkronisasi binding & native library. |

## Stack ringkas

```text
Jetpack Compose (UI)
        ↕
Kotlin + Compose state + DataStore StateFlow + Android platform APIs
        ↕
UniFFI (Rust ↔ Kotlin)
        ↕
Pure Rust core
  prayer-engine · calendar-engine · qibla-engine
  sholawat-engine · domain · bindings
```

- **UI:** Jetpack Compose + Material 3 sebagai fondasi, design system custom. State aplikasi saat ini dipegang `DiqotApp` + repository (ViewModel direncanakan).
- **Android:** Kotlin, DataStore, AlarmManager, NotificationManager, LocationManager, SensorManager, widget RemoteViews. Room, Navigation Compose, WorkManager, Media3, dan Glance belum dipakai dan ditambahkan saat fiturnya dikerjakan.
- **Core:** Rust pure, diuji terpisah, dikompilasi dengan Android NDK + Cargo NDK.
- **Bridge:** UniFFI (utama), JNI bila ada kebutuhan khusus.
- **Target awal:** Android native, offline-first, Bahasa Indonesia. Belum ada backend, akun, atau cloud sync di MVP.

## Struktur project (scaffold Fase 0)

```text
diqot-app/
├── rust-core/
│   └── crates/
│       ├── prayer-engine/          # sudah: mesin waktu sholat
│       ├── domain/                 # sudah: tipe domain
│       ├── bindings/               # sudah: UniFFI facade
│       ├── calendar-engine/        # sudah: Hijriah Umm al-Qura, Masehi, pasaran Jawa, hari besar
│       ├── qibla-engine/           # sudah: bearing & jarak ke Ka'bah
│       └── sholawat-engine/        # sudah: parser paket konten, normalisasi, pencarian
├── content/majmuk/                 # sumber paket konten Majmuk untuk GitHub raw (tidak dibundel ke APK)
├── licenses/                       # sumber tunggal teks lisensi pihak ketiga (dibundel ke assets via Gradle)
├── android/
│   ├── app/                        # sudah: MainActivity + wiring settings/kalender/kiblat/sholawat/navigasi
│   ├── core/
│   │   ├── designsystem/           # sudah: token, theme, font Plus Jakarta Sans & Amiri (OFL), komponen Auvalys-style + Liquid Glass (Backdrop in-tree)
│   │   ├── common/                 # sudah: mapper pengaturan → native, formatter Hijriah/jam/label, ringkasan tracker mingguan
│   │   ├── nativebridge/           # sudah: wrapper UniFFI sholat, kalender, kiblat & sholawat + JNA
│   │   ├── preferences/            # sudah: DataStore settings + tracker sholat + helper tanggal/zona
│   │   ├── sholawat/               # sudah: repository katalog, DataStore + codec JSON data pengguna sholawat
│   │   └── tasbih/                 # sudah: model, logika, codec JSON, repository DataStore Tasbih Digital
│   ├── platform/
│   │   ├── location/               # sudah: GPS LocationManager
│   │   ├── notification/           # sudah: channel, AdzanNotifier, stop action
│   │   ├── alarm/                  # sudah: exact alarm scheduler + receiver boot/timezone
│   │   ├── sensor/                 # sudah: CompassProvider (rotation vector / accel + magnetometer, deklinasi)
│   │   └── widget/                 # sudah: widget RemoteViews Jadwal Sholat + updater + refresh alarm
│   ├── feature/
│   │   ├── home/                   # sudah: Beranda redesign + kartu countdown/progress + shortcut
│   │   ├── calendar/               # sudah: Kalender Hijriah/Masehi + pasaran + hari besar
│   │   ├── qibla/                  # sudah: Arah Kiblat (kompas, haptic, kalibrasi)
│   │   ├── sholawat/               # sudah: hub, Sholawat Lengkap, Favorit, kumpulan & catatan, kustom, reader (4 file)
│   │   ├── tasbih/                 # sudah: Tasbih Digital (layar, counter, sheet, aksi, efek layar penuh)
│   │   ├── profile/                # sudah: tab Saya (ringkasan sholat 7 hari, koleksi sholawat, pintu Pengaturan, versi)
│   │   └── settings/               # sudah: pengaturan dipecah per bagian (lokasi, metode, notifikasi, diagnostik)
│   └── core/database, navigation   # menyusul
├── design-system/tokens/           # token referensi JSON (implementasi di core:designsystem)
├── docs/                           # produk, arsitektur, desain
└── scripts/                        # build Rust, generate binding, build APK
```

Scaffold saat ini sudah mencakup Fase 0 + 1A + 1C + 1D + 1E + 1F + redesign UI + pengaturan fungsional + widget jadwal sholat. `AppNavigationState` (di `AppNavigation.kt`, disimpan lewat `rememberSaveable`) memegang state navigasi (3 tab root + overlay Settings/Kalender/Qibla/Tasbih/SholawatLengkap/KindList/Favorit/SholawatCustomForm/KumpulanDetail/KumpulanEditor/NoteEditor/Reader); Room, Navigation Compose, dan modul fitur lain ditambahkan saat fiturnya dikerjakan.

## Menjalankan build POC

Prasyarat: Rust stable, Android SDK + NDK, JDK 21 (Android Studio JBR), `cargo-ndk`.

```powershell
# 1. Test core Rust
cd rust-core
cargo test --workspace

# 2. Generate binding Kotlin (host dll)
cd ..
powershell -ExecutionPolicy Bypass -File scripts/generate-uniffi-bindings.ps1

# 3. Build native library Android (arm64-v8a, armeabi-v7a, x86_64)
powershell -ExecutionPolicy Bypass -File scripts/build-rust-android.ps1

# 4. Build APK
powershell -ExecutionPolicy Bypass -File scripts/build-android.ps1

# 5. Install ke emulator/perangkat
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n id.far.diqot.app/.MainActivity
```

APK debug: `android/app/build/outputs/apk/debug/app-debug.apk`.

## Verifikasi otomatis

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify.ps1
```

Script menjalankan `cargo fmt --check`, `cargo clippy --workspace --all-targets -- -D warnings`, `cargo test --workspace`, meregenerasi binding UniFFI + membangun ulang native library Android (`generate-uniffi-bindings.ps1`, `build-rust-android.ps1`), lalu `gradlew testDebugUnitTest :app:assembleDebug --no-daemon`. CI GitHub Actions di `.github/workflows/ci.yml` menjalankan pemeriksaan Rust, mengecek binding UniFFI Kotlin tidak drift, lalu Android unit test + assembleDebug.

## Keputusan yang masih perlu dikunci

> Sudah dikunci: nama **Diqot** (Digital Miqot), `applicationId` **`id.far.diqot.app`**, namespace `id.far.diqot.*`.

- Metode hisab default dan otoritas validasinya.
- Sumber, lisensi, dan proses verifikasi konten Buku Sholawat.
- Aset audio adzan/tarhim yang boleh dipakai.
- Default tema: mengikuti sistem, atau dark-first.
- Target perangkat minimum dan matriks perangkat uji.

## Langkah berikutnya

1. Pasang APK build terbaru di HP fisik dan uji alur: **widget Jadwal Sholat** (tahan layar utama → Widget → "Jadwal Sholat"; cek tampilan 4×2, resize, ketuk membuka app, pembaruan saat waktu sholat tiba), Arah Kiblat (putar ponsel nyata, haptic, akurasi sensor, kalibrasi angka 8), Kalender (Hijriah/Masehi, weton, hari besar, zona ponsel), tema Terang/Gelap/Sistem, Hero/Gauge, Geser jadwal, mode Performa + Tes ponsel, pengingat sebelum adzan, simpan/pulihkan cadangan, hapus riwayat, serta halaman Info/Lisensi.
2. Kurasi dan review konten sholawat: mulai dari bacaan harian, lalu teks lengkap karya besar; perbarui `verification` hanya setelah review nyata.
3. Lanjut fitur pendukung: agenda/alarm, Ramadan Center, lalu widget jam/kalender dan kustomisasi widget. (Tasbih Digital sudah selesai.)
4. Kunci keputusan terbuka (metode hisab, sumber konten, audio) dan validasi kalender Umm al-Qura/hari besar dengan ahli.
5. Siapkan aset audio adzan/tarhim berlisensi + playback audio/stop yang andal (bila tersedia).
6. Validasi parameter dengan data referensi/ahli (lihat `prayer-validation-plan.md`) dan uji alarm nyata di perangkat fisik/OEM.
