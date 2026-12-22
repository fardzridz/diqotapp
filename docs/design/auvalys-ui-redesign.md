# Redesign UI: Paritas Auvalys untuk far-fajr

**Tanggal:** 19 Desember 2026
**Dasar:** izin eksplisit pemilik produk untuk meniru komponen Auvalys, hasil ekstrak `rea-avalys/` (decompile JADX, `resources.dump.txt`, `ekstrak-apk/`), dan sampling screenshot referensi 1080×2400.

Dokumen ini mencakup redesign v1 (bahasa komponen Auvalys) dan **iterasi 2 (paritas detail: token exact, Inter, ikon tab asli, bottom bar `zc0`, haptic, drag, search circle)**.

---

## 1. Tujuan

1. Tidak ada border di seluruh UI; pemisahan lewat permukaan tonal, divider halus, dan bayangan tipis.
2. Token warna/ukuran/radius/tipografi diambil dari kode & screenshot Auvalys, bukan perkiraan.
3. Micro-UX terasa seperti Auvalys: tekan mengecil + ripple + getar, switch bisa digeser, item majelis bisa ditahan lalu digeser, segmented & radio beranimasi spring, kaca blur dengan rim.
4. 3 tab root **Beranda, Sholawat, Saya** + tombol **Cari** bulat (cermin struktur Home/Library/You/Search Auvalys).
5. File UI dipecah rapi (<500 baris per file).

---

## 2. Temuan ekstraksi Auvalys yang diterapkan

| Sumber di `rea-avalys/` | Isi | Penerapan |
|---|---|---|
| `zc0.java` (`zc0.a`, `zc0.c`) | Bottom bar: tinggi 64 dp (56 dp tanpa label), Row jarak 4 dp; pill `weight(1f)` + clip CircleShape + padding 4 dp + spacing 4 dp; tab aktif berlatar pil sendiri (bukan indikator geser); tombol Cari bulat terpisah 64 dp, cincin 2 dp saat aktif; ikon 24 dp; jarak ikon–label 2 dp; label `v0b.f` 11/13 W600; ikon `pb0.z0(i, selected)`; tint `b37.e`/`b37.f` | `FarFajrGlassBottomNav` di `:core:designsystem/components/BottomNav.kt` + `FarFajrApp` dengan `HomeOutline/HomeFilled`, `LibraryOutline/LibraryFilled`, `PersonOutline/PersonFilled`, `Search`; tombol Cari memfokuskan pencarian Sholawat |
| `pb0.java` `z0(int, boolean)` | Path ikon tab: Home `M3.75 10.5…`, Library (not musik), You (orang), Search (kaca pembesar) varian outline `S1.45/1.4/1.6 rr` dan filled `B…` | `FarFajrIcons.kt`: builder `mixedIcon` dengan path persis tersebut |
| `rra.java`, `b37.java`, `o14.java` | Palet monokrom (background/surface/surfaceHigh/text/muted/faint), radix switch ON `#34C759` (sampling), tile ikon `#6F757C` | `Tokens.kt`: `canvas #F2F3F8`, `surfaceMuted #E7E8EC`, `surfaceInset #DADBDB`, `textSecondary #464C52`, `iconTileContainer #6F757C`, `switchOn #34C759`, `switchTrackOff #E4E4E4` |
| `y0b.java`, `rra.h()`, `rra.g()` | Skala HIG: display 34/41 W800, title 17/22 W600, body 17/22 W400, small 15/20 W500, caption 12/16, chip 13/18 W600, label 11/13 W600, tracking per gaya | `FarFajrTheme.kt`: `FarFajrTypography` HIG penuh; heading halaman memakai `displayLarge` 34/41 W800 |
| `res/SR.ttf` (nama tabel `Inter`, sumbu `fvar/gvar/HVAR`) | Inter variable 876 KB | Dibundel `core/designsystem/src/main/res/font/inter_variable.ttf` (SIL OFL 1.1), `FontVariation.weight(400..800)` |
| `pe5.java`, `qe5.java`, `oe5.java`, `vc2.G` | Reorder daftar: ikon `drag` 22 dp, teks `R.string.look_reorder` ("Ubah urutan"), gestur tekan-tahan-geser | `MajelisEditorScreen`: long-press drag dengan `detectDragGesturesAfterLongPress`, lift scale 1.02 + shadow 14 dp + haptic, pindah item tiap setengah langkah 80 dp, aksi aksesibilitas Naikkan/Turunkan |
| `kd4.java`, `mx5.c`, `fq9.java` | Dialog aksi bergaya "Auvalys gratis" (ikon, judul, pesan, daftar tombol) | `FarFajrDialog` radius 28, ikon bulat 48, tombol pill penuh |
| Screenshot `auvalys-settings.png`, `auvalys-appearance.png`, `auvalys-theme-dialog.png`, `auvalys-you.png` | Margin 16 dp, kartu putih radius ~11 dp padding 16 dp, tile baris 30 dp, search pill 44 dp `#E7E8EC`, segmented 32 dp `#DADBDB`, switch 64×28 dp, back kaca bulat ~42 dp, header seksi 16 dp dari tepi kartu | Diterapkan di seluruh kartu, field, segmented, switch, top bar, tombol kaca, dan section header |

**Identitas far-fajr yang dipertahankan:** aksen lime `#B9D849` (hero Beranda, progress, titik tab kategori aktif, bintang favorit), kartu hero gelap Beranda, font Amiri untuk bacaan, dan copy yang tenang.

### 2.2 Liquid Glass resmi "Backdrop" (iterasi 4)

Setelah evaluasi, shader kaca buatan sendiri diganti dengan **library Liquid Glass rujukan pemilik produk: Kyant0/AndroidLiquidGlass ("Backdrop") 2.0.2, Apache-2.0**, di-vendor ke `core/designsystem/src/main/kotlin/com/kyant/backdrop/` (lisensi di `licenses/AndroidLiquidGlass-Backdrop-APACHE-2.0.txt` + NOTICE). API yang dipakai:

| Komponen library | Fungsi di far-fajr |
|---|---|
| `rememberLayerBackdrop`, `Modifier.layerBackdrop` | Mirror halaman untuk tab root, Reader (LazyColumn), Pengaturan (LazyColumn) |
| `Modifier.drawBackdrop` + `effects { vibrancy(); blur(); lens(...) }` | Pill bar (blur 8 dp, lens 24/24 dp), tombol kaca (blur 2 dp, lens 12/24 dp) |
| `Highlight.Default`, `Shadow`, `InnerShadow` | Rim spekular + bayangan + inner shadow kapsul aktif |
| `InteractiveHighlight` | Kilau radial mengikuti jari + deformasi tekan/geser tombol |
| `DampedDragAnimation` (dari `catalog/utils`) | Kapsul tab aktif bisa ditekan & digeser antar tab; membesar saat diangkat; chromatic aberration `lens(10/14 dp, chromaticAberration=true)` saat ditekan; lapisan tab tersembunyi ber-tint sebagai sumber lensa |
| `lens(..., depthEffect, chromaticAberration)` + shader refraksi/dispersi `internal/Shaders.kt` | Refraksi tepi kaca real-time, tanpa blur Haze lagi |

Struktur Auvalys (3 tab dalam pill 64 dp + tombol Cari bulat 64 dp terpisah) dipertahankan di atas mesin Liquid Glass ini. Adaptasi build: expect/actual digabung, `com.kyant.shapes` dihapus dari `Lens.kt`, `recordLayer` tanpa context receiver, `DampedDragAnimation` memakai `SystemClock.uptimeMillis()` + `awaitFrame()` lokal.

### 2.3 Animasi tab halus & semua tombol LiquidButton (iterasi 5)

- **Transisi tab aktif:** `NavTabVisual` membaca `activation = 1 - |posisi kapsul - indeks tab|` di fase draw (`graphicsLayer`). Ikon outline ↔ filled crossfade sambil berskala (filled 0,90 → 1,04 dengan bump `sin(a·π)·0,10`), label W500 ↔ W700 crossfade; tanpa recomposition per frame. Pegas kapsul `spring(0.82, 480)` (lebih lembut dari bawaan `spring(1, 1000)`); tab non-backdrop memakai `animateFloatAsState(spring(0.78, 420))`.
- **Semua tombol memakai resep LiquidButton:** `FarFajrPrimaryButton`, `FarFajrTonalButton`, `FarFajrTextButton`, `FarFajrGlassCircleButton`, `FarFajrGlassPillButton`, tombol Cari, tombol play & "Aa" Reader, dan `FullscreenExitPill` memakai `FarFajrGlassSurface` (vibrancy + blur 2 dp + lens 12/24 dp + Highlight/Shadow) dengan `InteractiveHighlight` (kilau radial jari + deformasi tekan/geser tanh).
- **Tanpa backdrop** (tombol di dalam konten tab / layar tanpa mirror): permukaan solid/gradien + sheen vertikal atas + bayangan, deformasi & kilau tetap aktif. Mirror tidak diberikan ke subtree yang menjadi mirror source itu sendiri (mencegah self-inclusion); hanya bottom nav, kontrol melayang Reader, dan tombol kembali melayang Pengaturan yang memakai `drawBackdrop`. Pengecualian defensif: kontrol kaca di dalam item `LazyColumn` yang sekaligus mirror source (mis. tombol `Sumber & atribusi` di Reader) membungkus dirinya dengan `CompositionLocalProvider(LocalFarFajrPageMirror provides null)` agar tidak memicu RenderNode cycle/SIGSEGV di RenderThread saat item didaur ulang atau digulir (diperbaiki 22 Des 2026).
- Diverifikasi di HP fisik (APK 22.473.232 byte, PID 12707, tanpa crash): perpindahan Beranda ↔ Sholawat ↔ Saya, Pengaturan, dan Reader tampil benar.

### 2.4 LiquidToggle & LiquidSlider (iterasi 6)

- **Toggle (`LiquidToggle.kt`)** — port `LiquidToggle` AndroidLiquidGlass: track 64×28 dp (`liquidTrack` → `switchOn`), knob kaca 40×24 dp yang membesar 1,5× saat ditekan, menampilkan refraksi track (`layerBackdrop` + `rememberBackdrop` + `rememberCombinedBackdrop`) dengan `lens(5/10 dp, chromaticAberration=true)`, `Highlight.Ambient`, `Shadow`, `InnerShadow`, `DampedDragAnimation`. Area sentuh 68×48 dp; bisa diketuk & digeser dari seluruh track. Dipakai di Pengaturan (Koreksi ketinggian) dan sheet Tampilan bacaan (Layar tetap menyala).
- **Slider (`LiquidSlider.kt`)** — port `LiquidSlider` AndroidLiquidGlass: track 6 dp dengan isi aksen lime, knob kaca 40×24 dp (area sentuh 40×44 dp) dengan `DampedDragAnimation`, lensa kromatik `lens(10/14 dp, chromaticAberration=true)`, `Highlight.Ambient`, `Shadow`, `InnerShadow`, velocity stretch; ketuk track untuk lompat. Dipakai untuk 3 slider di sheet Tampilan bacaan dan speed bar auto-scroll Reader.
- Backdrop kontrol: `LocalFarFajrPageMirror` bila ada, fallback `rememberCanvasBackdrop` warna `colors.surface`; bottom sheet (window terpisah) menyetel mirror null agar koordinat tidak salah.
- Token `liquidTrack`: `#787878` 20% (terang) / `#787880` 36% (gelap).

### 2.5 Redesign Beranda — hero hijau & ring waktu sholat (iterasi 7)

Hanya Beranda yang diubah mengikuti referensi pemilik produk; halaman lain tetap gaya Auvalys.

- **Hero (`HomeHero.kt`):** latar gradien jade 3 stop (`heroTop/heroMid/heroBottom`) + siluet masjid Canvas (kubah & menara, `heroSilhouette`), menembus status bar. Header: pin + nama lokasi (ketuk → Pengaturan) dan tanggal Masehi Indonesia (Hijriyah belum tersedia). Pil kaca `Menuju [waktu]` / `Besok · [waktu]`. Ring arc 280° terbuka di bawah: track `heroRingTrack`, progres `prayerProgress` beranimasi dengan gradien `heroAccent → heroAccentEnd`; di tengah waktu sholat berikutnya 42 sp tnum + hitung mundur Indonesia. Baris lima waktu (Subuh, Dzuhur, Ashar, Maghrib, Isya) memakai ikon `Cloud/Sun/CloudSun/Sunset/Moon` baru; yang berikutnya diaksen lime. Lembar konten `canvas` menimpa bawah hero dengan sudut atas 28 dp.
- **Lembar konten (`HomeComponents.kt`):** kartu `Sekarang pukul HH:mm WIB` + ringkasan berikutnya dengan lingkaran ikon jam; grid pintasan 2×2 (Buku Sholawat, Cari Sholawat, Majelis, Pengaturan — semua berfungsi); kartu fitur Buku Sholawat dengan tile ilustrasi gradien hero; daftar `Jadwal hari ini` berupa kartu per waktu (tile ikon, label, pill `Berikutnya`, jam tnum; yang lewat diredupkan) dan footnote metode.
- Token hero: lihat `design-tokens.md` (`heroTop…heroSilhouette`). Semua tombol/kartu tetap memakai komponen Liquid/tekan Auvalys; tanpa border & tanpa warna hardcoded di feature.

### 2.6 Poles Beranda (iterasi 8)

- **Hero ~45% viewport & center-aligned:** tinggi `max(45% screenHeight, 384 dp)`; grup lokasi + tanggal Hijriah, pil `Menuju [waktu] · [zona]`, gauge, dan baris 5 waktu semuanya rata tengah. Tanggal Hijriah memakai `HijrahDate` (Umm al-Qura) + nama bulan Indonesia (`11 Rajab 1448 H`).
- **Semi-circular gauge 50%:** busur atas 180° (`startAngle 180°, sweepAngle 180°`); progres `180° × prayerProgress`. Waktu besar mengikuti zona/standar Pengaturan (WIB/WITA/WIT/WIS/Ghurubiyah) dan format 12/24 jam.
- **Floating Prayer Tracker Card (glassmorphism):** kartu pil radius 28 dp tinggi 76 dp, berpusat di garis batas hero ↔ sheet (overlap 38 dp ke hero, 38 dp ke sheet). Memakai `layerBackdrop` latar hero+sheet + `drawBackdrop` (`vibrancy + blur 16 dp`), permukaan putih 60% (gelap 62%), Highlight.Default, Shadow 20 dp, hairline putih 1 dp (Stroke via `onDrawFront`). Isi: `Sudah sholat <waktu>?` + `N/5 waktu sholat tercatat hari ini` + tombol centang bulat 40 dp (lime saat aktif). Fungsional: tap kartu toggle waktu sholat aktif, tersimpan lokal per tanggal (`SharedPreferences far_fajr_home_tracker`).
- **Lokasi presisi:** `PlaceNameResolver` di `:platform:location` (Android Geocoder id-ID) → `Kecamatan Tongas, Kabupaten Probolinggo` untuk koordinat GPS pengguna; nama generik di-resolve otomatis oleh Beranda dan disimpan; tombol GPS di Pengaturan juga menyimpan nama hasil resolve.

### 2.7 Top Utility Bar, Marquee Lokasi & Countdown Centerpiece (iterasi 9)

- **Top Utility Bar:** padding horizontal kontainer 16 dp; kiri = pin 15 dp tetap + teks lokasi **14 sp W400 reguler** putih solid (area dibatasi **55%** lebar baris, min-width 0); kanan = tanggal Hijriah 14 sp W400 `tnum` nowrap non-weighted; `SpaceBetween` menyisakan jarak tengah konsisten ±49 dp.
- **Marquee (`HomeMarquee.kt`):** `FadingMarqueeText` mengukur teks via `TextMeasurer`; hanya berjalan bila teks > kontainer; jeda awal 1,8 dtk, linear 34 dp/dtk, jeda 1,2 dtk, ulang; **tanpa fade/transparansi** — teks solid ter-clip di batas kontainer; teks pendek diam.
- **Countdown Centerpiece 260×150 dp:** busur setengah lingkaran 180° stroke 9 dp round cap, track sisa `#264A32` + progres lime `#C4D945`; busur dinaikkan (offset kanvas 2 dp) dan pill badge liquid glass (`drawBackdrop`: vibrancy + blur 12 dp, surface `#E5E7EB` 90%, Shadow 10 dp) memakai `offset y = −2 dp` sehingga puncak busur di belakang pill dan sisi busur bertemu pill ±8 dp di atas tepi bawahnya (busur mengapit pill). **Teks tidak ikut naik:** label zona (`WIB`/`WITA`/`WIT`/`WIS`/`Ghurubiyah`) **12 sp W400 reguler** di atas jam tetap di y=51 dp dari tepi atas pill; jam utama realtime `HH:MM:SS` 48 sp W700 line-height 50 sp letter-spacing −0,96 sp `tnum` di y=69 dp; subtext hitung mundur 12 sp `tnum` putih 85% di y=127–143 dp sejajar ujung bawah busur. Wrapper centerpiece 145 dp.
- **Spacing hero konsisten:** 4 spacer berbobot sama di Column (status→topbar, topbar→pill, ujung bawah busur → baris 5 waktu, baris 5 waktu→kartu tracker) ≈21 dp di HP; padding bawah Column 38 dp = setengah tinggi kartu tracker.
- `HomeSkyline.kt` memisahkan gambar siluet masjid dari `HomeHero.kt`.

### 2.8 Pengaturan berjenjang + kalibrasi kepadatan (iterasi 11–12)

Mengikuti struktur Pengaturan Auvalys: hub dengan judul besar, search lintas bagian, kartu akun lokal, kartu grup baris (ikon tile 30 dp + chevron), section `Sumber & layanan` (kartu layanan dengan tombol pill ink), dan baris `Info far-jafr`. Subhalaman memakai judul rata tengah + tombol kembali kaca melayang: Tampilan (pratinjau hero, pilihan pill, segmented, radio visual, LiquidToggle), Umum (Format jam & Standar waktu fungsional; lainnya placeholder), Performa (kartu hero gradien pastel + grafik 9 batang efek gradient oranye→pink, DropdownMenu mode 5 opsi, Rincian efek hanya aktif di mode Kustom), Data (Penyimpanan dengan bar tersegmen + ruang kosong StatFs, slider cache LiquidSlider, aksi merah, cadangan, riwayat), dan About. Halaman lama (Lokasi, Waktu Sholat, Notifikasi & Adzan, Diagnostik) tetap berfungsi di dalam subhalaman. Fitur placeholder memberi umpan balik toast melayang.

**Kalibrasi iterasi 12 (kepadatan setara Auvalys):** baris menu nav/switch/choice 50–52 dp (padding vertikal 8/2/6 dp; judul 16/20, subtitle 13/16); ikon tile 32 dp radius 8 dp dengan ikon 19 dp; panah kanan `ChevronRightBold` (stroke 2,15, 20 dp, `textSecondary`); divider dihapus dari kartu menu hub dan hanya ada di kartu `Sumber & layanan` (serta tipis di kartu subhalaman); gap antar kartu 20 dp di hub & subhalaman; tombol pill layanan tinggi 32 dp teks 13 sp; lingkaran layanan 36 dp; label panjang dipendekkan agar baris berdeskripsi tetap padat.

**Popover spring ChevronsUpDown (iterasi 13):** semua pemicu unfold (Gerak layar, Ukuran kartu, Kualitas render, Letak bacaan, Hero, Gauge, Mode performa) membuka `SettingsPopoverMenu`: `Popup` ber-anchor `PopupPositionProvider` (rata kanan tombol, 8 dp di bawah / flip ke atas), animasi `graphicsLayer` scale 0,72→1 dengan `spring(0.82, StiffnessMediumLow)` saat buka + `tween(160/140/120 ms)` saat tutup, `transformOrigin (0.90, 0,06)`, tetap dirender selama `alpha > 0,01`, kartu radius 22 dp translusen 94% dengan bayangan 16 dp, item dengan centang & deskripsi opsional.

**Popover Liquid Glass in-tree (iterasi 14):** `Popup` diganti host overlay di akar `SettingsScreen` (sibling di luar `.farFajrMirrorSource(pageMirror)`, diberi `LocalFarFajrPageMirror`) sehingga popover bisa memakai `drawBackdrop` atas mirror halaman: vibrancy + blur 12 dp + lens 18/28 dp dengan chromatic aberration, Highlight.Default, Shadow 28 dp, InnerShadow 12 dp, permukaan `colors.surface` 54%/68%, hairline 0,8 dp, radius 22 dp (fallback shadow + surface saat tanpa mirror). Bounds pemicu diukur via `onGloballyPositioned { boundsInRoot() }` di wadah `SettingsChoiceRow`/`SettingsPillDropdown`/baris Mode performa; popover diukur dulu lalu ditempatkan rata kanan pemicu, 8 dp di bawah bila muat atau flip 8 dp di atas bila tidak (batas inset status/nav bar + margin 16 dp). `transformOrigin` dihitung dari titik ikon unfold relatif kotak popover (x §0,05–0,95, y 0,04–0,96) sehingga saat flip ke atas mekar dari kanan-bawah dekat tombol. Animasi `updateTransition` (scale spring 0,82/MediumLow, tutup tween 160 ms; alpha 140/120 ms; scrim 160/140 ms) dibaca di dalam `graphicsLayer`; scrim tap-luar & `BackHandler` menutup popover; dilepas setelah `alpha ≤ 0,01`.

**Motion elastis (iterasi 15):** lifecycle `rememberTransition(remember(entry.key) { MutableTransitionState(false) })` + `targetState = visible`; lepas entri saat `transitionState.isIdle && !currentState && !targetState`. Masuk: scale `0,45 → 1` `spring(0,72; 360)` + translationY `-14 dp → 0` (buka bawah) / `+14 dp → 0` (flip atas) dengan spring sama + alpha `tween(110)`. Keluar: scale & translationY balik memakai `spring(1; 650)` + alpha `tween(150, delay 50)` + scrim `tween(200)`. Semua nilai animasi dibaca di `graphicsLayer` / `drawBehind`.

**Morph pill → kartu (iterasi 16):** `SettingsPopoverFrame` (`SettingsPopoverMorph.kt`) mengganti scale kartu dengan wadah kaca `drawBackdrop` yang ukuran layout-nya dianimasikan (lebar `0,55→1` spring 0,82/520, tinggi `0,28→1` spring 0,78/420) dan medal dari titik anchor (`left = (fullWidth−curW)×anchorX`, `top = 0` / `fullHeight−curH` saat flip atas); isi tetap ukuran penuh diklip `MorphingPillShape` (teks tidak mengecil). Sudut `26→20 dp`, alpha wadah `70 ms` masuk / `110 ms + delay 50` keluar, alpha isi `120 ms + delay 45` masuk / `70 ms` keluar, offset `±6 dp`, scale isi `0,94→1`, scrim `160/200 ms`. Efek kaca (vibrancy, blur 12 dp, lens 18/28 dp chromatic, Highlight, Shadow, InnerShadow, tint 54%/68%) tetap; hairline mengikuti radius animasi.

**HyperOS unveil + content blur + GPU-clip (iterasi 17):** pill awal lebar `0,78` × tinggi `0,28` (kapsul sudut `40→20 dp`), isi selalu skala `1.0×` (tanpa contentScale) dan diklip `MorphingPillShape`; buka lebar `spring(0,78; 360)`, tinggi `spring(0,72; 300)`, tutup semua `spring(0,92; 420)`; isi di-blur `10→0 dp` (90 ms) saat buka dan `0→10 dp` (180 ms FastOutSlowIn) saat tutup dengan alpha `tween(160)`; wadah kaca `70 ms` masuk / `150 ms + delay 110` keluar; offset overlap `24 dp` dengan jarak anchor `2 dp`. Anti-lag: kaca `drawBackdrop` statis penuh (direkam sekali, bentuk kartu 20 dp) lalu diklip jendela morph lewat `graphicsLayer` (tanpa remeasure/rekaman ulang per frame); bayangan via outline `graphicsLayer { shadowElevation }`, hairline di layer overlay terklip, isi di layer sendiri dengan `BlurEffect` (API 31+).

**Kapsul konsisten + bounce swell (iterasi 18):** semua pemicu mulai dari kapsul 68×36 dp yang dipusatkan di ikon unfold (horizontal & vertikal via `shiftState`); lebar memimpin `spring(0,72; 420)`, tinggi menyusul `spring(0,60; 285)`, tutup lebar `spring(0,86; 460)` / tinggi `spring(0,80; 380)`; `bounceScale` keyframes `0,96 → 1,035 @190 ms → 1,0 @420 ms` (tutup `tween(180)`) memberi pantulan +3% lalu settle; blur buka `12→0 dp` 110 ms, tutup `0→12 dp` 200 ms dengan alpha isi `tween(160, delay 30)` dan alpha kaca `delay 130 + 140 ms`, scrim 220 ms.

### 2.1 Temuan kaca lensa (iterasi 3)

| Sumber di `rea-avalys/` | Isi | Penerapan |
|---|---|---|
| `jk3.java` (`jk3.b`), `j37.java`, `r37.java` | PaneElement/PaneNode: mirror halaman `x07` + `ok3` material + `p37` PaneLook (body/sheen/floor) + `grow`/`lensWhile`; RenderEffect pada layer mirror | `LensGlass.kt`: `FarFajrPageMirror`, `FarFajrGlassSurface` dengan `RenderEffect.createRuntimeShaderEffect(shader, "page")` |
| `ks0.d()` | AGSL "n-glass5": SDF rounded-rect, refraksi tepi `at = xy + n * reach * s²`, saturasi `rich`/`cap`, tint+`clear`, floor `rise`/`ymin` (terang) & ceiling `ymax` (gelap), film | String `LENS_SHADER` di `LensGlass.kt` |
| `b65.u()` | Nilai uniform: `band = 6dp`, `reach = 5dp`, `rich = 1.75`, `cap = 0.632`, `clear = 0.5`, `tint 0.6/0.75`, `ymin 0.2`, `ymax 0.21`, `film 0` | `LensShaderFactory.update` + `LensGlassDefaults` (band 9dp/reach 10dp, tint 0.68/0.60) |
| `r37.A1` | Gradien sheen vertikal: putih 25% atas → transparan 0.34–0.66 → floor hitam ~9.6% bawah (gelap ~19–22%) | Overlay `drawBehind` di `FarFajrGlassSurface` |
| `o37.a`, `n37.java` | Rim terarah: 25 warna sweep gradient, bobot `n37.g` (cahaya -45°, pangkat 6, ambient `n37.a`), 3 lapis bloom/ambient/crisp | `directionalColors(rimWeight/ambientWeight)` + 3 `drawRoundRect(Stroke)` |
| `s37.java` | Konstanta glass (band/reach/floor/tint), fallback bertingkat `ok3`/`sk3` (SOLID/BLURRED/LIGHT_LENS/FULL_LENS) | Fallback Haze + sheen + rim bila API < 33 / tanpa mirror |
| — (animasi kaca) | Refraksi live mengikuti konten yang bergulir + perubahan ukuran pane | Mirror live + pita kilau diagonal 5,2 dtk + boost kilau/rim saat ditekan |

Catatan kejujuran teknis: di dalam APK Auvalys juga ada shader lain (`bs3`/`ds3` shadow ambient, `d75` poster, `s4` fade), tetapi kaca utama UI adalah `ks0.d()` di atas.

---

## 3. Perubahan iterasi 2 per area

- **Tipografi:** Inter variable dibundel (menggantikan fallback sistem); semua skala diganti HIG Auvalys; judul halaman 34/41 W800; judul kartu/sheet 20/25 W700; judul baris 17/22; subtitle baris 15/20.
- **Warna & permukaan:** margin 16 dp; padding kartu 16 dp; radius kartu 12 dp (sebelumnya 28 dp); kartu nyaris tanpa bayangan; tile ikon abu gelap `#6F757C` + ikon putih (48 dp di kartu utama, 30 dp di baris); tombol utama hitam pill 52 dp; tombol tonal `#E7E8EC`.
- **Bottom nav:** ditulis ulang mengikuti `zc0`: pill 64 dp + tombol Cari 64 dp terpisah, tab aktif pill sendiri (hapus indikator geser & efek sheen), ikon outline↔filled asli Auvalys, label 11 sp, rim kaca via `drawOutline`; tombol Cari → tab Sholawat + fokus otomatis ke search field.
- **Kontrol:** switch 64×28 dp `#34C759`/`#E4E4E4` **dapat digeser**; segmented 32 dp `#DADBDB` dengan pemisah tipis antar opsi tak terpilih; radio 22 dp + dot 8 dp; field 52 dp `#E7E8EC`; search 44 dp pill.
- **Micro-UX:** `rememberHapticTick` (getar halus) di tombol, kartu, tab, radio, segmen, switch, ikon; `rememberHapticLongPress` saat mengangkat item drag; `Modifier.farFajrPressScale` spring di tombol/kartu/tab/pill/glass circle; ripple default di semua klik.
- **Layar:** Beranda (header judul+subtitle ala `gva.e`, kartu jadwal flat dengan divider, baris berikutnya `#E7E8EC` + titik lime), Katalog Sholawat (judul 34, search 44, kartu 12, kartu "Lanjut membaca" putih dengan tile gelap), Reader (top bar ringkas + pill aksi kaca, judul 34, section header 17 W600), **Pengaturan** (judul 34, tombol back kaca melayang, kolom **"Cari pengaturan"** yang menyaring bagian, kartu & baris Auvalys), **Saya** (tombol info & gear kaca, kartu koleksi, hub pengaturan dengan tile 30 dp, kartu Tentang putih), Majelis list/editor (baris reorder drag).

---

## 4. Struktur navigasi

```text
Root (bottom nav kaca hanya di sini)
├── Beranda  : judul 34 + tanggal, pill Lokasi, hero countdown + progress, jadwal hari ini, kartu Buku Sholawat
├── Sholawat : katalog (judul 34, pill Majelis, search 44, tab kategori + titik lime, kartu bacaan, kurasi)
├── Saya     : tombol Info & Pengaturan kaca di kanan atas, avatar, judul 34, pill Lokasi/Buku Sholawat,
│              kartu Koleksi (statistik nyata), hub pengaturan, kartu Tentang
└── [Cari]   : tombol bulat 64 dp → tab Sholawat + fokus ke kolom pencarian
Overlay penuh (bottom nav disembunyikan, back kaca / Back sistem)
├── Pengaturan : judul 34, Cari pengaturan, Lokasi, Metode & parameter, Notifikasi & adzan, Izin & diagnostik
├── Majelis    : daftar majelis
├── Editor     : nama, urutan bacaan (tahan-geser), tambah bacaan, hapus dengan dialog konfirmasi
└── Reader     : top bar kaca, konten baca Amiri, kontrol bawah kaca blur, sheet tampilan & bookmark, layar penuh
```

---

## 5. Peta file (semua < 500 baris)

| File | Baris | Isi |
|---|---:|---|
| `core/designsystem/.../Tokens.kt` | 158 | Palet, spacing, radius, elevasi, motion |
| `core/designsystem/.../FarFajrTheme.kt` | 190 | Inter variable (FontVariation), Amiri, skala HIG, ColorScheme |
| `core/designsystem/.../FarFajrIcons.kt` | 224 | Ikon tab Auvalys (mixed fill/stroke) + ikon garis 1.6 |
| `components/Interactions.kt` | 58 | Haptic tick/long-press, modifier press scale |
| `components/Glass.kt` | 210 | Haze + rim `drawOutline`, glass circle/pill |
| `components/Surfaces.kt` | 235 | Kartu radius 12, tile 48/30, divider, arrow circle, stat number |
| `components/Buttons.kt` | 322 | Primary/tonal/text/tag/icon buttons dengan haptic + press |
| `components/BottomNav.kt` | 250 | Bottom bar `zc0` + search circle + rim brush |
| `components/Controls.kt` | 364 | Switch draggable, radio, radio row, segmented 32 dp |
| `components/Fields.kt` | 215 | Field 52 dp, search 44 dp, slider |
| `components/Dialogs.kt` | 280 | Dialog radius 28, bottom sheet radius 28, single choice sheet |
| `components/TopBars.kt` | 55 | Top bar subhalaman 56 dp |
| `components/EmptyState.kt` | 62 | Empty state |
| `feature/home/HomeScreen.kt` + `HomeComponents.kt` | 313 + 315 | Beranda |
| `feature/sholawat/SholawatCatalogScreen.kt` + `CatalogComponents.kt` + `CatalogSheets.kt` | 293 + 367 + 169 | Katalog |
| `feature/sholawat/ReaderScreen.kt` + `ReaderChrome.kt` + `ReaderContent.kt` + `ReaderSheets.kt` | 459 + 315 + 266 + 297 | Reader |
| `feature/sholawat/MajelisListScreen.kt` + `MajelisEditorScreen.kt` + `MajelisComponents.kt` | 114 + 370 + 212 | Majelis + drag reorder |
| `feature/settings/SettingsScreen.kt` + 4 section + `SettingsComponents.kt` | 175 + 150–376 | Pengaturan + filter pencarian |
| `feature/profile/ProfileScreen.kt` | 320 | Tab Saya |
| `app/FarFajrApp.kt` | 300 | Root navigasi, state tab/overlay, search focus token |

---

## 6. Aturan tanpa border

`FarFajrColors` tidak memiliki token border. Pemeriksaan otomatis sebelum rilis:

```powershell
Get-ChildItem -Recurse -File android\app\src, android\core\designsystem\src, android\feature -Include *.kt |
  Where-Object { $_.FullName -notmatch '\\build\\' } |
  Select-String -Pattern 'BorderStroke|\.border\(|OutlinedButton|OutlinedTextField|RadioButton\('
```

Hasil terakhir: **NONE**. Pemeriksaan `Color(0x` di `feature/` dan `app/src`: **NONE** (semua warna dari token). Rim kaca memakai `drawOutline(brush, Stroke)` di dalam `clip(shape)`, bukan border layout.

---

## 7. Bukti visual (emulator x86_64 API 36)

Screenshot terbaru tersimpan di `docs/design/preview/`:

- `parity-home-light.png`, `parity-home-dark.png`
- `parity-sholawat-light.png`, `parity-sholawat-dark.png`
- `parity-saya-light.png`, `parity-saya-dark.png`
- `parity-settings-light.png`, `parity-settings-prayer.png`, `parity-settings-time.png`
- `parity-reader-light.png`, `parity-reader-display-sheet.png`
- `parity-majelis-editor.png`

Catatan: `parity-saya-light.png` diambil sebelum teks subjudul dipendekkan menjadi "Tersimpan lokal di perangkat ini." (build final sudah memuat teks baru).
