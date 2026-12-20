# Status Redesign UI: Paritas Auvalys (Iterasi 2 + Kaca Lensa Iterasi 3 + Backdrop Resmi Iterasi 4 + Animasi Tab & Tombol Liquid Iterasi 5 + LiquidToggle & LiquidSlider Iterasi 6 + Redesign Beranda Iterasi 7 + Poles Beranda Iterasi 8 + Top Bar/Marquee/Countdown Centerpiece Iterasi 9 + Penyetelan Hero Iterasi 10 + Pengaturan Berjenjang Iterasi 11 + Kalibrasi Kepadatan Pengaturan Iterasi 12 + Popover Spring ChevronsUpDown Iterasi 13 + Popover Liquid Glass In-Tree Iterasi 14 + Motion Popover Elastis Iterasi 15 + Morph Pill→Kartu Iterasi 16 + HyperOS Unveil/Blur GPU-Clip Iterasi 17 + Kapsul Konsisten 68×36 + Bounce Swell Iterasi 18 + Offset Spring Organik Iterasi 19 + Offset Spline Roller-Coaster Iterasi 20 + Referensi Frame HyperOS Iterasi 21 + Kalibrasi Keyframe Slow-Mo Iterasi 23)

**Tanggal:** 19 Desember 2026

---

## 0f. Iterasi 9 — Top Utility Bar presisi, Countdown Centerpiece (jam realtime tabular), marquee lokasi panjang

**Permintaan pemilik produk (spesifikasi rinci):**
- **Top Utility Bar:** flex row space-between, padding horizontal kontainer 16 dp, gap 16 dp; kiri = pin lokasi 14–16 dp tetap + teks lokasi 14 sp W500; kanan = tanggal Hijriah 14 sp W400 `flex-shrink:0`, `nowrap`, tidak boleh wrap/terpotong saat lokasi panjang.
- **Teks lokasi panjang:** grup kiri `flex:1 / min-width:0`; ikon pin tidak ikut bergerak; wrapper teks `overflow:hidden`, `nowrap`; marquee hanya aktif bila lebar teks > kontainer (`scrollWidth > clientWidth`); jeda awal 1,5–2 dtk; easing linear kecepatan ~30–40 px/dtk; edge fade mask kiri/kanan (transparan → pekat 8% → pekat 92% → transparan).
- **Countdown Centerpiece:** kontainer relatif ±240–260 × ±140 dp di tengah; 3 layer: (1) busur setengah lingkaran 180°–190°, stroke 8–10 dp, ujung membulat, track aktif kiri lime `#C4D945`, track sisa kanan hijau gelap `#264A32`; (2) pill badge liquidglass di puncak busur (`top:0; translate(-50%, -35%)`, radius pill, padding 6×16 dp, surface `#E5E7EB`, teks 12–13 sp W500 `#6B7280`); (3) jam utama realtime `HH:MM:SS` 48–56 sp W700, line-height ketat, letter-spacing -0.02em, tabular figures, + subtext hitung mundur 8 dp di bawahnya 12–13 sp putih 85% tabular figures.

**Implementasi:**
- **`HomeMarquee.kt` (123 baris):** `FadingMarqueeText` mengukur lebar intrinsik teks via `TextMeasurer`; jika ≤ lebar kontainer → teks diam tanpa mask. Jika overflow → `Animatable` loop: jeda 1,8 dtk → `tween(durasi = overflow / 34 dp per dtk, LinearEasing)` → jeda 1,2 dtk → ulang. Mask gradien `Brush.horizontalGradient` (0 → 0.08 → 0.92 → 1) dengan `BlendMode.DstIn` + `CompositingStrategy.Offscreen` pada lapisan selebar kontainer; `clipToBounds` mencegah teks keluar area. Dipakai di `HomeHero` untuk teks lokasi (ikon pin 15 dp tetap di kiri, teks `Modifier.weight(1f)`).
- **Top Utility Bar (`HomeHero.kt`):** iterasi 11 — teks lokasi **14 sp W400 (reguler, tidak bold)** putih solid menyatu dengan ikon pin 15 dp; **tanpa fade/transparan** (mask gradien dihapus dari `HomeMarquee.kt`, teks digambar solid & ter-clip rapi di batas kontainer); area kiri dibatasi **55% lebar baris** (`BoxWithConstraints`), tanggal Hijriah `softWrap=false` 14 sp W400 `tnum` di kanan → posisi kiri-kanan konsisten dengan **jarak tengah ±49 dp** (sebelumnya area kiri melebar sampai 16 dp sebelum tanggal). Marquee tetap aktif saat teks lokasi melebihi area 55% (177 dp teks vs ±261 dp).
- **Countdown Centerpiece (di `HomeHero.kt`):** Box 260×150 dp; Canvas busur 180° stroke 9 dp round cap: track `#264A32` + progres lime `#C4D945` (`180° × progress`); pill badge memakai `drawBackdrop` di atas backdrop hero+sheet (`vibrancy() + blur(12 dp)`, surface `heroBadgeSurface` 90%, Highlight.Default, Shadow 10 dp) dengan offset −10 dp (± −35% tinggi pill 28 dp) menimpa puncak busur; teks `Menuju Dzuhur · WIB` 13 sp W500 `#6B7280`. Jam utama realtime dari `Instant.ofEpochSecond(now + displayOffset).atZone(zone)` diformat `HH:MM:SS` 24 jam **48 sp W700** line-height 50 sp letter-spacing −0,96 sp `fontFeatureSettings="tnum"` (detik diperbarui tiap detik, lebar angka stabil; `padding-top 48 dp` + lebar kontainer 260 dp agar jam 8 digit tidak menyentuh stroke busur — awalnya 50 sp/252 dp terlihat menabrak arc lalu disetel); subtext hitung mundur Indonesia `bodySmall` + `tnum`, warna `onHero` 85%, jarak 8 dp, sejajar ujung bawah busur.
- **Siluet masjid** dipindah ke `HomeSkyline.kt` (101 baris) agar `HomeHero.kt` tetap < 500 baris.
- **Token diperbarui:** `HeroAccent = #C4D945`, `HeroGaugeTrack = #264A32`, `HeroBadgeSurface = #E5E7EB`, `HeroBadgeText = #6B7280` (`heroRingTrack` terang & gelap = `#264A32`).
- **Build & uji (HP fisik, 20 Des 06:52):** `:app:assembleDebug` sukses; APK terpasang (PID 7220, tanpa `FATAL EXCEPTION`). Screenshot verifikasi: Top Utility Bar kiri lokasi + kanan `11 Rajab 1448 H` utuh; marquee lokasi tampak bergeser antar-frame (fade kiri/kanan bekerja, teks kembali ke awal setelah jeda); pill kaca `Menuju Dzuhur · WIB` menimpa puncak busur; gauge setengah lingkaran track hijau gelap + aktif lime; jam `06:52:15` (48 sp tnum) muat di dalam busur tanpa menyentuh stroke + countdown `4 jam 34 menit 46 detik lagi`. Grep border = NONE; `Color(0x` di feature/app = NONE; semua file UI < 500 baris (`HomeHero` 412, `HomeScreen` 414, `HomeComponents` 354, `HomeTrackerCard` 155, `HomeMarquee` 123, `HomeSkyline` 101).

---

## 0t. Iterasi 23 — Kalibrasi keyframe dari video slow-mo 0,5× (kurva redaman kritis + satu bukit gelombang + swell 85%)

**Masukan pemilik produk:** keyframe masih terasa kaku dibanding video slow-mo referensi (`Proyek baru 2 (1).mp4`, 120 fps, 3441 frame).

**Hasil ukur video (lebar & tepi atas kotak per frame):**
- Lebar/scale: 409→419→430→441→462→471→481→499→505→518→523→528→536→538→541→545→547→548→551→puncak 552 (~85% durasi)→settle 551. Bentuk kurva cocok dengan **respons spring redaman kritis** (p = 1−(1+τ)e^−τ, τ≈7,1·t) — ease-out panjang tanpa pantulan di ujung.
- Gelombang tepi atas: 0 → puncak +39,6 px pada **±26% durasi** → melandai mulus 37→35→31→27→25→16→13→11→7→5→2→1→0 px (satu bukit, tanpa lembah negatif).
- Overshoot ukuran hanya ±0,7–1,7% di ±85% durasi.

**Implementasi (`SettingsPopover.kt` 498 baris):**
- `widthProgress` buka `spring(dampingRatio = 1f, stiffness = 250f)` / tutup `spring(1f, 380f)`; `heightProgress` buka `spring(1f, 230f)` / tutup `spring(1f, 340f)` — redaman kritis, panjang & halus seperti video.
- `offsetState` (gelombang, `wave = 4·o·(1−o)`): buka `keyframesWithSpline 520 ms` `0,5 @135 → 0,75 @215 → 0,88 @300 → 0,95 @390 → 0,985 @460 → 0,9999 @520` → satu bukit puncak di 26% lalu melandai ke 0; tutup `keyframesWithSpline 380 ms` `0,5 @140 → 0,76 @230 → 0,90 @310 → 1,0 @380`; amplitudo `0,20 × tinggi baris` (X nudge `−0,42×`).
- `bounceScale` swell `0,99 → 1,012 @440 ms (85%) → 1,0 @520 ms`; tutup `tween(180)`.
- Timing buka total 520 ms; tutup 380 ms + blur konten 200 ms, alpha isi `160+30 ms`, alpha kaca `140+130 ms`, scrim 220 ms.
- **Build:** `:app:assembleDebug` sukses — APK 22.946.136 byte (20 Des 21:52), terpasang PID 29186 tanpa `FATAL EXCEPTION`. Grep border = NONE; `Color(0x` di feature/app = NONE; semua file settings < 500 baris. **Catatan uji visual:** HP terkunci/dozing tepat setelah instalasi sehingga rekaman frame-by-frame build ini belum diambil; siap diverifikasi begitu HP dibuka.

---

## 0r. Iterasi 21 — Meniru penuh frame referensi HyperOS (11 screenshot 1080×1920 diukur kotak per kotak)

**Analisis frame referensi (file `Proyek baru 2 (8..18).png`, popover "Jumlah ikon notifikasi"):**
- Baris pemicu: x 64..1018, y 292..489 (ikon unfold kanan ≈ x 966..1003).
- Kotak popover per frame (x kiri..kanan, y atas..bawah):
  - F8 awal: 578..987 × 387..507 (409×120); F9: 552..982 × 401..558; F10: 538..979 × 406..582; F11: 516..978 × 410..626; F12: 478..983 × 398..702; F13: 461..996 × 369..743; F14 puncak: 452..1004 × 348..762 (552×414); F15/F16 settle: 454..1003 × 352..759 (549×407); F17 tutup-blur: 485..992 × 382..689; F18 kapsul-blur: 561..977 × 406..541.
- Temuan kunci: (a) kotak awal = **74,5% lebar akhir × 29,5% tinggi akhir** (±44 dp = 1 baris), bukan kapsul kurus 68 dp; (b) tepi kanan akhir sejajar tepi kanan ikon unfold; tepi atas akhir **menimpa ~70% baris pemicu** (bukan di bawahnya); (c) teks/isi ternyata **di-scale seragam** mengikuti lebar — "Tidak ada" 142 px di F8 → 191 px di F15 (0,743×); (d) tepi atas membentuk gelombang: 387→401→410 (menyelam turun) →348 (naik melewati posisi akhir) →352 settle; tepi kiri 578→452 (peak) →454; overshoot kecil (±0,5–1,7%); (e) saat menutup (F17/F18) teks di-blur makin pekat menjadi kabut di kapsul yang menyusut ke area tombol.

**Implementasi (`SettingsPopover.kt` 497 baris, `SettingsPopoverMorph.kt` 315 baris):**
- **Geometri `pillRect` baru:** lebar = `0,752` lebar akhir → penuh (terlihat 0,745 setelah bounce 0,99); tinggi = `PopoverSeedHeight = 44.dp` → tinggi kartu penuh; skala konten `s = lebar/fullWidth` (0,745 → 1,0) di sekitar pivot `pivotX = tepi kanan akhir − 23 dp` dan `pivotY = 0,70 × tinggi baris` dari tepi atas (buka bawah) / cerminannya `1 − 0,70×tinggi baris/tinggi kartu` (flip atas).
- **Penempatan (`SettingsPopoverHost`):** tepi kanan popover = `anchor.right − 12 dp` (sejajar tepi kanan ikon unfold); buka bawah: `top = anchor.top + 0,30 × anchor.height` (menimpa 70% baris); flip atas: `bottom = anchor.bottom − 0,30 × anchor.height`.
- **Motion:** lebar/konten `spring(0,78; 340)` (buka) / `spring(0,86; 420)` (tutup); tinggi `spring(0,76; 310)` (buka) / `spring(0,82; 380)` (tutup); gelombang offset `offsetState` `keyframesWithSpline { 440 ms; 1,0 @0; 0,5 @190; −0,0225 @380; 0,0 @440 }` dengan `wave = 4·o·(1−o)` → translasi Y `±0,18 × tinggi baris` (turun maks 1,0 di ±190 ms, naik melewati posisi akhir −0,09 di ±380 ms, mendarat 0) + translasi X `−0,42 ×` amplitudo (nudge kiri); tutup `spring(0,84; 420)` (o 0→1, gelombang turun lalu kembali); swell `bounceScale` `0,99 → 1,012 @360 ms → 1,0 @440 ms` (tutup tween 180). Lapisan: bayangan, kaca statis terklip rect morph, hairline, isi (klip + blur 12 dp saat tutup + inner layer skala `s` di pivot) — semua baca state di fase layer/draw.
- **Blur/alpha:** tetap seperti Iterasi 18 (blur buka 12→0 dp 110 ms; tutup 0→12 dp 200 ms; alpha isi `tween(160, delay 30)`; alpha kaca `delay 130 + 140`; scrim `160/220`).
- **Build & uji (HP fisik, 20 Des 20:23–20:28):** `:app:assembleDebug` sukses — APK 22.945.821 byte (20:23), terpasang PID 8712 tanpa `FATAL EXCEPTION`. Rekaman `screenrecord` 634×1378 `Mode performa`: kotak awal berupa bar lebar ±75% × 44 dp yang lahir menimpa baris pemicu di area ikon unfold, isi mulai kecil lalu membesar seragam sambil baris-baris ter-unveil; posisi akhir menimpa 70% baris pemicu dengan tepi kanan sejajar ikon; tutup: teks nge-blur jadi kabut dalam kapsul yang menyusut lalu pudar. Grep border = NONE; `Color(0x` di feature/app = NONE; semua file settings < 500 baris. (Uji terpisah flip-atas & pill Hero belum direkam ulang; rumus cermin & pivot sama.)
- **Verifikasi video slow-mo 0,5× (20 Des 21:20, `Proyek baru 2 (1).mp4`, 3441 frame 120 fps):** lintasan kotak diukur ulang: buka dari seed 578..987 × 387..507 → lebar 409→551 px mulus *ease-out* dengan puncak 552 px di ±85% lalu settle 551 px; tepi atas menyelam 387→411 px di ±18–20% durasi lalu naik mulus ke 352–353 px; isi ikut membesar seragam; tutup = kebalikannya (menyusut mulus + blur teks jadi kabut lalu pudar). Ini mengonfirmasi kurva **single-wave** Iterasi 21 (bukan multi-ayunan). Percobaan Iterasi 22 (4 osilasi `swingState`) terasa "goyang" lalu di-revert di commit `556e41a`, sehingga build di HP kembali ke Iterasi 21 ini.

---

## 0q. Iterasi 20 — Lintasan offset gelombang penuh dengan `keyframesWithSpline` (roller-coaster)

**Perubahan (`SettingsPopover.kt`, 485 baris):** `offsetState` saat buka diganti dari spring menjadi `keyframesWithSpline` (Compose Animation, `@OptIn(ExperimentalAnimationSpecApi::class)`):

```kotlin
keyframesWithSpline {
    durationMillis = 440
    1.0f at 0      // lahir di dalam tombol (kapsul)
    -0.25f at 185  // menyelam melewati posisi pas (~11 dp ke bawah)
    0.12f at 325   // terangkat ke atas (~5 dp di atas posisi pas)
    0.0f at 440    // mendarat mulus di posisi pas
}
```

Tutup tetap `spring(0,84; 420)`. Karena `translationY = ±offset × shift` di `SettingsPopoverMorph.kt` (minus untuk buka bawah, plus untuk flip atas), flip-atas otomatis jadi cerminannya (naik dulu → turun dikit → pas). Kurva spline kontinu di titik belok sehingga tidak ada jeda/patah; sinkron dengan `bounceScale` (420 ms).

**Build & uji (HP fisik, 20 Des 19:59–20:03):** `:app:assembleDebug` sukses — APK 22.944.009 byte (19:59), terpasang PID 20997 tanpa `FATAL EXCEPTION`. Rekaman `screenrecord` 634×1378 `Mode performa` + pengukuran tepi atas kartu per frame: mulai dari dalam tombol `676→749 px`, **melewati posisi akhir** (final `763 px`) turun sampai **`783 px` di ±182 ms** (+20 px video ≈ +12,3 dp, target -0,25 → +11,25 dp), lalu **naik melewati posisi akhir ke `755 px` di ±316–332 ms** (−8 px ≈ −4,9 dp, target +0,12 → −5,4 dp), lalu mendarat tepat **`763 px` di ±416 ms** dan diam — gelombang penuh turun–naik–pas terkonfirmasi. Grep border = NONE; `Color(0x` di feature/app = NONE; semua file settings < 500 baris. (Uji `gfxinfo` build ini tidak dijalankan karena HP terkunci setelah rekaman; perubahan hanya pada spesifikasi offset tanpa menambah layer.)

---

## 0p. Iterasi 19 — Offset buka pakai spring murni lebih kenyal (damping 0,56; stiffness 320)

**Perubahan:** `offsetState` saat buka di `SettingsPopover.kt` diubah dari `spring(dampingRatio = 0.74f, stiffness = 360f)` menjadi `spring(dampingRatio = 0.56f, stiffness = 320f)` (tutup tetap `spring(0,84; 420)`). Dengan damping 0,56, offset dari 1 → 0 melewati target sekitar 12% (fase ±50%), membal balik sekitar 1,5–2% (fase ±80%), lalu diam di 0 — dua ayunan organik yang tetap murni fisika sehingga interrupt di tengah animasi mulus. Baseline sebelum perubahan di-commit di git `585d405` (tag `checkpoint-iterasi-18`). Build sukses — APK 22.943.507 byte (20 Des 19:49), terpasang di HP. **Uji frame-by-frame (20 Des 19:55):** rekaman `screenrecord` 634×1378 `Mode performa`, tepi atas kartu diukur per frame — mulai bergerak turun dari dalam baris (`732→763 px`) lalu **melewati posisi akhir ke `773 px` di ±190–207 ms** (overshoot ±10 px video ≈ 6,1 dp ≈ 13,7% dari shift 45 dp), membal balik dan **settle tepat di `763 px`** pada ±365 ms; ayunan kedua ±1% (≈0,6 dp) di bawah resolusi piksel rekaman tapi terkonfirmasi pola redaman spring. Tutup (blur → kapsul → pudar) dan interrupt tetap mulus; tanpa `FATAL EXCEPTION`. Performa: `gfxinfo` reset + siklus buka-tutup: 302 frame, **0 janky**, 0 missed vsync, 50th 12 ms, 95th 14 ms, 99th 29 ms.

---

## 0o. Iterasi 18 — Kapsul awal 68 × 36 dp konsisten di titik klik + ritme lead–lag + pantulan swell 1,035 → 1,0

**Diskusi & masukan pemilik produk:** keyframe masih terasa lurus (tidak ada pantulan "besar lalu kembali ke posisi pas") dan pill pertama terlalu lebar/berubah-ubah antar pemicu; pill pertama sebaiknya kapsul kurus yang konsisten di titik klik.

**Akar masalah yang ditemukan:** overshoot lebar/tinggi sebelumnya terpotong clamp `MorphingPillShape` (`coerceIn(1f, size)`), spring tutup damping 0,92 hampir kritis, dan semua properti bergerak serentak tanpa fase lead–lag.

**Implementasi (`SettingsPopover.kt` 471 baris + `SettingsPopoverMorph.kt` 266 baris):**
- **Kapsul seed konsisten:** `PopoverSeedWidth = 68.dp`, `PopoverSeedHeight = 36.dp` (kapsul penuh; sudut kartu 20 dp tetap, otomatis ter-clamp 18 dp saat kapsul). Geometri `pillRect` memusatkan kapsul pada ikon unfold (`closedLeft = clamp(iconX − seedW/2, 0, W − seedW)`, lalu bergeser ke kiri 0 saat progress → 1); `shiftState = gap + anchor.height/2 + seedHeight/2` membuat pusat kapsul awal tepat di pusat vertikal tombol pemicu (buka bawah turun dari dalam tombol, flip atas cerminannya). Sama untuk baris penuh maupun pill kecil (`Mode performa`, `Ukuran kartu`, `Hero`, `Gauge`).
- **Ritme lead–lag:** lebar memimpin `spring(dampingRatio 0,72; stiffness 420)` (0 → 1), tinggi menyusul lebih lambat & kenyal `spring(0,60; 285)` (0 → 1) → unfold per baris terlihat. Tutup: lebar `spring(0,86; 460)`, tinggi `spring(0,80; 380)`, offset `spring(0,74; 360)` buka / `spring(0,84; 420)` tutup.
- **Pantulan swell (besar lalu kembali pas):** `bounceScale` keyframes di layer terluar (kaca + bayangan + rim + isi) dengan pivot anchor: saat buka `0,96 → 1,035` di 190 ms (FastOutSlowIn) `→ 1,0` di 420 ms; saat tutup `tween(180)` ke 0,96. Karena awal ≠ target, keyframe pasti berjalan (tidak dioptimasi/hilang).
- **Isi & blur:** skala bentuk isi tetap 1,0× (murni unveiling); blur buka `12 dp → 0 dp tween(110)` (alpha isi telat 55 ms → blur efektif ±6 dp → 0), alpha isi `tween(140, delay 55)`; tutup: blur `0 → 12 dp tween(200, FastOutSlowIn)`, alpha isi `tween(160, delay 30, FastOutLinearIn)`, alpha kaca `tween(140, delay 130)`, scrim `tween(220)`.
- **Build & uji (HP fisik, 20 Des 19:29–19:40):** `:app:assembleDebug` sukses — APK 22.943.503 byte (19:29), terpasang PID 31271 tanpa `FATAL EXCEPTION`. Rekaman frame-by-frame: (1) `Mode performa` — kapsul 68×36 dp muncul di area ikon unfold, lebar memimpin lalu tinggi menyusul (unveiling teks normal); pengukuran lebar kartu per frame pada baris uji: 317 px (99 ms) → 346 → 361 → 372 → **puncak 376 px (166–182 ms)** → 374 → 371 → 367 → **kembali stabil 365 px** — overshoot +3,0% lalu settle tepat ke ukuran final; tutup: teks nge-blur jadi kabut di dalam kapsul yang menyusut. (2) `Ukuran kartu` dekat bawah — kapsul lahir menimpa `Kecil ◇`, melar naik jadi kartu; tutup menyusut balik ke kapsul di tombol dengan blur. (3) Pill `Hero` — kapsul 68×36 dp yang sama lahir menimpa pill `Ringkas ◇` lalu melar; tutup balik ke pill dengan kabut blur. (4) Interrupt buka-tutup cepat berbalik mulus. Performa: `gfxinfo` reset + siklus buka-tutup: 88 frame, 1 janky (1,14%), 50th 11 ms, 95th 13 ms, 99th 22 ms, 0 missed vsync. Grep border = NONE; `Color(0x` di feature/app = NONE; semua file settings < 500 baris.

---

## 0n. Iterasi 17 — HyperOS unveil pill horizontal + content blur saat menutup + morph GPU-clip anti-lag

**Masukan pemilik produk:** animasi masih terasa lag dan belum seperti HyperOS: pill awal harus lebar hampir penuh (78–82%) dengan tinggi 1 baris, isi murni *unveiling* (teks 100% konstan, tanpa scale), pill lahir menimpa area tombol pemicu, ritme lebar vs tinggi beda dengan pantulan, dan saat menutup teks di dalamnya di-blur makin pekat menjadi kabut di dalam kapsul sebelum lenyap.

**Perubahan motion (`SettingsPopover.kt` 459 baris + `SettingsPopoverMorph.kt` 199 baris):**
- **Rasio pill:** `widthFraction` `0,55 → 0,78` (pill horizontal lebar), `heightFraction` tetap `0,28`; sudut `40 dp → 20 dp` agar benar-benar kapsul saat tertutup. `contentScale` dihapus total — isi selalu skala `1.0×` (murni klip/unveiling).
- **Spring:** buka lebar `spring(dampingRatio = 0,78; stiffness = 360)`, buka tinggi `spring(0,72; 300)` (lebih lambat + pantulan kenyal); tutup lebar/tinggi/sudut/offset memakai `spring(0,92; 420)` (bukan tween kaku).
- **Content blur (HyperOS):** `contentBlur` `10 dp → 0 dp` saat buka (`tween(90)`; `contentAlpha` baru mulai setelah delay 45 ms sehingga blur efektif terlihat ±4 dp → 0) dan `0 → 10 dp` saat tutup (`tween(180, FastOutSlowInEasing)`) lewat `renderEffect = BlurEffect(...)` di layer isi (API 31+, null saat blur ≈ 0 atau alpha ≈ 0). Alpha isi tutup diperlambat `tween(160, FastOutLinearInEasing)`; alpha wadah kaca `70 ms` masuk / `150 ms + delay 110` keluar; scrim `160/200 ms`.
- **Overlap tombol:** jarak anchor `gapPx` 8 dp → `2 dp` dan offset arah (bawah `-24 dp → 0`, flip atas `+24 dp → 0`, spring 0,82/450 buka & 0,92/420 tutup) sehingga pill tertutup muncul menimpa area tombol (overlap ±22 dp) lalu melar turun/naik ke posisi akhir.
- **Perbaikan lag (arsitektur GPU-clip):** `SettingsPopoverFrame` tidak lagi me-resize/remeasure node `drawBackdrop` tiap frame. Kaca Liquid Glass kini berukuran & berbentuk tetap (kartu penuh 20 dp: vibrancy + blur 12 dp + lens 18/28 dp chromatic + Highlight + InnerShadow + tint 54%/68% sama seperti sebelumnya), direkam sekali; morph pill → kartu dilakukan oleh `graphicsLayer { shape = MorphingPillShape(...); clip = true }` yang hanya memperbarui properti klip layer tiap frame (tanpa measure/layout/rekaman ulang kaca). Bayangan dipindah ke layer outline `graphicsLayer { shape; shadowElevation = 20 dp; ambient/spotShadowColor }`, hairline kaca digambar di layer overlay yang diklip bentuk morph (visual akhir sama), isi punya layer sendiri (klip + alpha + `BlurEffect`). Custom `Layout` hanya mengukur sekali (tanpa membaca state animasi di fase measure) → tidak ada remeasure per frame.
- **Build & uji (HP fisik, 20 Des 19:10–19:21):** `:app:assembleDebug` sukses — APK 22.939.740 byte (19:10), terpasang & diluncurkan PID 23957 tanpa `FATAL EXCEPTION`. Rekaman `screenrecord` 634×1378 + bedah frame: (1) `Mode performa` — pill horizontal lebar (0,78×0,28) muncul menimpa area tombol unfold lalu melar turun dengan teks 100% konstan terklip (unveiling); saat tutup teks terlihat nge-blur makin pekat (kabut buram) di dalam kapsul yang menyusut sebelum lenyap; pilih opsi berfungsi. (2) `Ukuran kartu` dekat bawah — flip ke atas: pill lahir menimpa baris `Kecil ◇`, melar naik jadi kartu, lalu menyusut balik ke bawah dengan blur konten. (3) Pill `Hero` di Tampilan — buka di bawah pill, teks normal, kaca blur/refraksi tetap; pilih `Penuh` berubah. (4) Interrupt buka-tutup cepat (±240 ms) berbalik mulus tanpa sisa overlay. **Performa:** `dumpsys gfxinfo id.farfajr.app` setelah reset + satu siklus buka-tutup: 324 frame, 1 janky (0,31%), 50th/90th/95th = 11 ms, 99th = 15 ms, 0 missed vsync — lag hilang. Grep border = NONE; `Color(0x` di feature/app = NONE; semua file settings < 500 baris (`SettingsRows` 486, `SettingsPopover` 459, `SettingsPopoverMorph` 199).

---

## 0m. Iterasi 16 — Morph pill → melar vertikal (custom Shape + layout wadah kaca, teks tidak ikut mengecil)

**Masukan pemilik produk:** animasi popover diganti dari "scale seluruh kartu" menjadi morph pill → kartu penuh: ukuran wadah kaca melar vertikal/horizontal, teks & isi tetap ukuran normal (hanya diklip & di-fade), sudut kapsul → kartu, alpha wadah cepat masuk / lambat keluar, alpha isi telat masuk / cepat keluar, plus geser halus 6 dp dan scale isi 0,94 → 1.

**Implementasi:**
- **File baru `SettingsPopoverMorph.kt` (148 baris):** `SettingsPopoverFrame` (custom `Layout`) mengukur isi pada ukuran penuh (lebar tetap × tinggi wrap) lalu mengukur ulang wadah kaca `drawBackdrop` pada ukuran animasi `(fullWidth × widthFraction, fullHeight × heightFraction)` dan menempatkannya di titik anchor: `left = (fullWidth − curW) × anchorX`, `top = 0` saat buka bawah atau `fullHeight − curH` saat flip atas. Isi berukuran penuh diklip dengan `MorphingPillShape` (RoundRect pill yang melar; radius dikunci ≤ ½ sisi terpendek) dan tidak pernah di-scale sebagai satu kartu, jadi teks tidak gepeng/mengecil seperti semut. `AnimatedCornerShape` dipakai untuk fallback tanpa backdrop. Semua state animasi dibaca di fase measure/layer/draw (tanpa recomposition per frame).
- **`SettingsPopover.kt` (497 baris):** `drawBackdrop` kini memakai `shape = { RoundedCornerShape(cornerState.value) }` (tetap `CornerBasedShape` agar `lens` refraksi bekerja) dengan efek Liquid Glass tidak berubah (vibrancy + blur 12 dp + lens 18/28 dp chromatic + Highlight + Shadow 28 dp + InnerShadow 12 dp + tint 54%/68%); hairline `onDrawFront` mengikuti radius animasi. Lifecycle `rememberTransition(remember(entry.key) { MutableTransitionState(false) })` + pelepasan saat `isIdle && !currentState && !targetState` dipertahankan.
- **Kurva motion (sesuai spesifikasi):**
  - Lebar: buka `spring(0,82; 520)` `0,55 → 1`; tutup `tween(150, FastOutLinearInEasing)`.
  - Tinggi: buka `spring(0,78; 420)` `0,28 → 1`; tutup `tween(160, FastOutLinearInEasing)`.
  - Sudut: buka `spring(0,85; 450)`, tutup `tween(150)`; `26 dp → 20 dp`.
  - Alpha wadah kaca: buka `tween(70, LinearEasing)`, tutup `tween(110, delay 50, FastOutLinearInEasing)`.
  - Alpha isi: buka `tween(120, delay 45, LinearOutSlowInEasing)`, tutup `tween(70, FastOutLinearInEasing)`.
  - Offset arah: buka `spring(0,82; 450)`, tutup `tween(150)`; `±6 dp` (bawah: `-6 dp → 0`, flip atas: `+6 dp → 0`) diterapkan ke wadah kaca & isi.
  - Scale isi: buka `spring(0,85; 450)`, tutup `tween(120)`; `0,94 → 1` dengan pivot `(anchorX, 0/1)`.
  - Scrim: masuk `tween(160)`, keluar `tween(200)`.
- **Build & uji (HP fisik, 20 Des 18:44–18:46):** `:app:assembleDebug` sukses — APK 22.938.378 byte (18:44), terpasang PID 25701 tanpa `FATAL EXCEPTION`. Rekaman `screenrecord` 634×1378 dianalisis per frame: `Mode performa` membuka sebagai pill kaca kecil di dekat ikon unfold lalu melar lebar & tinggi menjadi kartu penuh (teks tetap ukuran normal, muncul bertahap & terklip rapi mengikuti bentuk pill); saat ditutup teks memudar cepat lebih dulu, wadah kaca terlihat menyusut kembali menjadi pill ke arah tombol sebelum memudar; interrupt buka-tutup cepat berbalik mulus tanpa sisa overlay; tidak crash. **Catatan:** uji rekam ulang untuk kasus flip-atas (`Ukuran kartu`) & pill `Hero` belum dijalankan karena HP langsung dipakai aplikasi lain oleh pengguna setelah pengujian `Mode performa` (kode jalur `expandAbove` sama, hanya anchor atas/bawah). Grep border = NONE; `Color(0x` di feature/app = NONE; semua file settings < 500 baris (`SettingsPopover` 497, `SettingsPopoverMorph` 148, `SettingsRows` 486).

---

## 0l. Iterasi 15 — Motion popover elastis ala iOS/HyperOS 4 + lifecycle transisi `rememberTransition`

**Masukan pemilik produk:** animasi masuk/keluar popover masih terasa biasa dan animasi keluar tampak langsung hilang tanpa terlihat menyusut balik ke tombol.

**Perubahan (`SettingsPopover.kt`, 447 baris):**
- **Lifecycle:** `updateTransition` diganti `rememberTransition(transitionState, label = "settings_popover")` dengan `val transitionState = remember(current.key) { MutableTransitionState(false) }` lalu `transitionState.targetState = visible`; tiap entri popover selalu mulai dari state `false` sehingga animasi mekar pasti berjalan dari nilai awal. Pelepasan berbasis `snapshotFlow { alphaState.value }` dihapus; `host.clear(key)` hanya dipanggil dari `LaunchedEffect(current.key, transitionState.isIdle, transitionState.currentState, transitionState.targetState)` saat `isIdle && !currentState && !targetState` (seluruh transisi selesai). `host.release(key)` tetap hanya di `DisposableEffect` (pindah layar/keluar komposisi); penutupan normal (`dismiss`, tap luar, pilih opsi, Back) hanya mengubah `visible = false`.
- **Motion masuk:** `scale 0.45f → 1f` dengan `spring(dampingRatio = 0.72f, stiffness = 360f)` (micro-overshoot elastis); `translationY` memakai spring yang sama: `-14 dp → 0 dp` saat buka ke bawah, `+14 dp → 0 dp` saat flip ke atas (momentum dari arah tombol); `alpha` `tween(110 ms)` agar kartu cepat terlihat; `scrim` `tween(160 ms)`.
- **Motion keluar:** `scale 1f → 0.45f` dan `translationY` balik ke `∓14 dp` mengikuti `spring(dampingRatio = 1f, stiffness = 650f)` (cepat, kritis, tanpa pantulan); `alpha` `tween(durationMillis = 150, delayMillis = 50)` sehingga kartu terlihat menyusut & tertarik balik ke titik tombol 50 ms sebelum memudar; `scrim` `tween(200 ms)`.
- **Deferred reads:** `scale`, `translationY`, `alpha`, `transformOrigin` (dan flag arah `opensAboveState`) dibaca hanya di dalam lambda `graphicsLayer`; `scrimState` di `drawBehind` — tidak memicu recomposition per frame. `transformOrigin` tetap dihitung dari titik ikon unfold relatif kotak popover (kanan-atas saat buka bawah, kanan-bawah saat flip atas).
- Tampilan Liquid Glass (`drawBackdrop`: vibrancy + blur 12 dp + lens 18/28 dp chromatic + Highlight + Shadow + InnerShadow + tint 54%/68% + hairline) tidak diubah.
- **Build & uji (HP fisik, 20 Des 18:17–18:25):** `:app:assembleDebug` sukses — APK 22.927.345 byte (18:12), terpasang & diluncurkan PID 3952 tanpa `FATAL EXCEPTION`. Direkam `screenrecord` 634×1378 lalu dianalisis per frame (cv2): (1) `Mode performa` (tengah) — buka mekar dari titik kecil di kanan-atas dekat tombol (~20 frame aktif hingga penuh + micro-overshoot, alpha selesai ~110 ms), tutup terlihat jelas menyusut & tertarik balik ke tombol sebelum memudar (jeda 50 ms terkonfirmasi; ~20 frame aktif berakhir di baris pemicu); (2) pill `Hero` (atas) — buka di bawah pill mekar dari kanan-atas dekat pill, tutup menyusut balik ke arah pill; (3) `Ukuran kartu` dekat bawah — flip ke atas, mekar dari kanan-bawah dekat ikon unfold dengan translasi ke atas, tutup menyusut balik ke bawah dekat baris; pilih `Sedang` → nilai baris berubah; (4) interrupt — buka lalu tap luar 150–230 ms kemudian: animasi berbalik mulus dari tengah tanpa patah dan overlay terlepas bersih setelah idle (tanpa sisa scrim); (5) tombol Back menutup popover tanpa berpindah halaman. Grep border = NONE; `Color(0x` di feature/app = NONE; semua file settings < 500 baris (`SettingsRows` 486, `SettingsPopover` 447).

---

## 0k. Iterasi 14 — Popover Liquid Glass asli (in-tree `drawBackdrop`) + anchor & titik mekar presisi

**Masukan pemilik produk:** popover iterasi 13 belum terasa Liquid Glass (hanya kartu putih translusen tanpa blur/refraksi), posisinya tidak sesuai titik pemicu, dan saat pemicu di area bawah popover harus muncul ke atas dengan titik mekar dari bawah dekat tombol. Referensi yang dicek: `QWEA0/Liquid-Glass-Android` (View-only; FAQ cross-window: butuh `backdropSource` + koordinat layar), `Kyant0/AndroidLiquidGlass` (Backdrop resmi, sudah di-vendor), `styropyr0/PrismalAGSL` (`PrismalGlassMenu`: menu kaca morph dari droplet di tepi anchor, flip atas bila bawah tidak muat, diskala/di-clip dengan shape SDF, `Dialog` + backdrop layar penuh).

**Akar masalah:** `Popup` adalah jendela terpisah sehingga `LayerBackdrop` halaman tidak bisa diselaraskan koordinatnya (self-window) dan tidak ada `LocalFarFajrPageMirror` di dalamnya; popover hanya bisa memakai latar solid translusen. Titik `transformOrigin` juga di-hardcode ke kanan-atas sehingga kasus flip-atas tetap mekar dari atas.

**Implementasi (`SettingsPopover.kt`, ditulis ulang ±421 baris):**
- **Host overlay in-tree:** `SettingsPopoverHostState` (satu popover aktif: `entry`, `visible`, `show/hide/release/clear/dismiss`) + `LocalSettingsPopoverHost`, disediakan di root `Box` `SettingsScreen` (`SettingsPopoverHost` dirender sebagai sibling **di luar** `.farFajrMirrorSource(pageMirror)` dan dibungkus `CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror)` — tanpa self-inclusion, sama seperti tombol kembali kaca). `SettingsPopoverMenu(expanded, onDismissRequest, anchorBounds, width, content)` hanya mendaftarkan entri ke host lewat `SideEffect` + `DisposableEffect` (release saat keluar komposisi).
- **Anchor presisi:** bounds pemicu diukur dengan `Modifier.onGloballyPositioned { boundsInRoot() }` pada wadah tiap pemicu (`SettingsChoiceRow`, `SettingsPillDropdown`, dan baris `Mode performa` di `SettingsPerformancePage`), lalu dikonversi relatif terhadap host; ukuran popover diukur lebih dulu di `Modifier.layout` (lebar tetap 224/272 dp, tinggi wrap dibatasi inset aman) sebelum ditempatkan.
- **Aturan posisi:** rata kanan dengan tepi kanan pemicu, di-clamp margin 16 dp kiri/kanan; jarak 8 dp dari pemicu; **buka di bawah** bila muat (`below <= maxY`); **flip ke atas** (8 dp di atas pemicu) bila bawah tidak muat dan atas muat; bila keduanya tidak muat pilih sisi dengan ruang lebih lega; batas atas/bawah menghormati `WindowInsets.statusBars`/`navigationBars` + 8 dp (min 16 dp).
- **Liquid Glass asli:** `Modifier.drawBackdrop(backdrop = pageMirror, shape = RoundedCornerShape(22.dp), effects = { vibrancy(); blur(12.dp); lens(18.dp, 28.dp, chromaticAberration = true) }, highlight = Highlight.Default (α 0,90 terang / 0,55 gelap), shadow = Shadow(radius 28 dp, hitam 20%/46%), innerShadow = InnerShadow(12 dp, 20%/34%), onDrawSurface = colors.surface 54% terang / 68% gelap, onDrawFront = hairline 0,8 dp colors.onHero 50%/18% )`. Fallback tanpa mirror: shadow 20 dp + clip + `colors.surface` 92–94%. Scrim hitam 10% (fade 160/140 ms) menangkap tap luar; `BackHandler` menutup popover lebih dulu sebelum navigasi halaman.
- **Titik mekar dinamis:** `transformOrigin` dihitung dari titik pemicu di dekat ikon unfold (`anchor.right − 18 dp`, `anchor.center.y`) relatif terhadap kotak popover, di-clamp x 0,05–0,95 dan y 0,04–0,96 → saat buka ke bawah mekar dari kanan-atas dekat tombol; saat flip ke atas mekar dari **kanan-bawah dekat tombol**. Dihitung di blok `layout` dan dibaca di `graphicsLayer`.
- **Animasi GPU-only:** `updateTransition(visible)`; `scale 0,72 → 1` dengan `spring(0.82f, Spring.StiffnessMediumLow)` saat buka, `tween(160 ms)` saat tutup; `alpha` `tween(140/120 ms)`; scrim `tween(160/140 ms)`; nilai scale/alpha/transformOrigin dibaca di dalam lambda `graphicsLayer` (bukan di fase komposisi) sehingga tiap frame tidak memicu recomposition; popover dilepas setelah `alpha ≤ 0,01` lewat `snapshotFlow`.
- **Build & uji (HP fisik, 20 Des 17:55–18:05):** `:app:assembleDebug` sukses — APK build uji 22.925.853 byte terpasang PID 16557 tanpa `FATAL EXCEPTION`; build final setelah pembersihan import 22.925.873 byte (18:05) terpasang dan diluncurkan (PID 22509, layar HP terkunci tak lama setelah instalasi). Verifikasi screenshot & UI dump: (1) `Mode performa` (Performa) muncul 8 dp di bawah baris, rata kanan kartu, latar hero & switch hijau di belakang terlihat blur/berwarna menembus kaca + rim highlight & bayangan; pilih `Kustom` → subtitle berubah & Rincian aktif. (2) Pill `Hero` (`Ringkas`) & `Gauge` (`Setengah lingkaran`) di Tampilan muncul di bawah pill masing-masing, rata kanan pill, glass memburamkan kartu hero hijau & teks di belakang; pilih opsi berfungsi. (3) `Ukuran kartu` saat pemicu dekat bawah layar → popover flip ke atas menempel 8 dp di atas baris, rata kanan kartu; tangkapan mid-animasi menunjukkan tepi kiri atas masih lebih kecil/kanan-bawah (mekar dari kanan-bawah dekat ikon unfold); pilih `Sedang` → nilai baris berubah. (4) `Kualitas render` di dekat bawah → posisi tepat di bawah baris & glass blur terlihat; pilih `Hemat` → nilai berubah. Tutup via tap luar dan tombol Back (tetap di halaman Tampilan) keduanya berfungsi. Grep border = NONE; `Color(0x` di feature/app = NONE; semua file settings < 500 baris (`SettingsRows` 486, `SettingsPopover` 421, `SettingsPerformancePage` 301, `SettingsScreen` 190); import `DropdownMenu`/`DropdownMenuItem` Material tersisa dihapus juga dari `SettingsComponents.kt`.

---

## 0j. Iterasi 13 — Semua tombol ChevronsUpDown jadi popover menu spring (button-anchored)

**Permintaan pemilik produk:** semua tombol berikon chevron atas-bawah (unfold) di Pengaturan harus berupa dropdown/popover menu dengan animasi mekar dari titik tombol memakai fisika pegas + fade di `graphicsLayer` (ala HyperOS 4/iOS), bukan `DropdownMenu` Material biasa.

**Implementasi (`SettingsPopover.kt`, baru):**
- `SettingsPopoverMenu(expanded, onDismissRequest, width, content)` memakai `Popup` + `PopupPositionProvider` kustom (`AnchoredPopoverPositionProvider`): popover menempel 8 dp di bawah tombol pemicu, rata kanan dengan tepi kanan tombol, di-clamp 16 dp dari tepi jendela, dan otomatis pindah ke atas bila ruang bawah kurang.
- Animasi hanya di GPU lewat `graphicsLayer`: `scaleX/scaleY` dari `0.72f → 1f` dengan `spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)` saat membuka (interruptible), `tween(160 ms)` saat menutup; `alpha` `tween(140 ms / 120 ms)`; `transformOrigin = TransformOrigin(0.90f, 0.06f)` agar mekar dari area tombol kanan-atas; `Popup` tetap dirender selama `expanded || alpha > 0.01f` supaya animasi menyusut tidak terpotong.
- Permukaan kartu: radius 22 dp, bayangan 16 dp (ambient/spot hitam 12–14%), latar `colors.surface` translusen 94% (96% gelap) sebagai efek frosted lembut, padding vertikal 6 dp. (Blur backdrop real-time ala Haze tidak ditambahkan; efek kaca memakai translusensi + bayangan.)
- `SettingsPopoverItem(text, description?, selected, onClick)`: centang di kiri untuk opsi terpilih, judul 16 sp (17 sp untuk menu berdeskripsi), deskripsi 13 sp abu, padding 18 dp horizontal / 13 dp vertikal (10 dp untuk berdeskripsi), getar halus.
- **Diterapkan ke semua pemicu unfold:** `SettingsDropdownMenu` (dipakai `SettingsChoiceRow`: Gerak layar, Ukuran kartu, Kualitas render, Letak bacaan ditambahkan; dan `SettingsPillDropdown`: Hero, Gauge di kartu pratinjau Tampilan) serta menu `Mode performa` di halaman Performa (lebar 272 dp dengan 5 opsi berdeskripsi). Import `DropdownMenu`/`DropdownMenuItem` Material dihapus dari pemakaian.
- **Build:** `:app:assembleDebug` sukses — APK 22.902.216 byte (20 Des 16:11). Semua file settings < 500 baris (`SettingsRows` 475, `SettingsPerformancePage` 296, `SettingsPopover` baru ±176); warna hardcoded di feature = NONE. **Catatan:** HP kembali terputus dari adb sebelum instalasi, jadi popover belum terpasang/diverifikasi visual di HP — siap dipasang begitu perangkat tersambung.

---

## 0i. Iterasi 12 — Kalibrasi kepadatan & proporsi Pengaturan agar setara Auvalys

**Masukan pemilik produk (perbandingan terukur dengan Auvalys):** baris menu terlalu tinggi (60–64 dp vs 50–52 dp), jarak antar kartu terlalu rapat (14–16 vs 20–24 dp), divider muncul di kartu menu atas (Auvalys tidak ada; divider hanya di kartu layanan bawah), kotak ikon 36 dp/ikon kecil (target 32 dp radius 8 dp ikon lebih penuh), panah kanan tipis/pudar (target lebih tebal & gelap), tombol pill kartu bawah gemuk 40 dp (target 32–34 dp font lebih kecil), deskripsi panjang membuat baris membengkak.

**Penyesuaian (berlaku global lewat komponen bersama `SettingsRows.kt`):**
- **Baris menu:** `SettingsNavRow` tinggi min 50 dp + padding vertikal 8 dp (ikon 32 dp + padding = 50–52 dp); `SettingsSwitchRow` padding vertikal 2 dp memanfaatkan area sentuh 48 dp LiquidToggle → tinggi total ±52 dp; `SettingsChoiceRow` padding vertikal 6 dp tinggi min 50 dp. Judul 16 sp/20 W500, subtitle 13 sp/16 W400 jarak 1 dp. Baris dengan deskripsi disesuaikan agar tetap 1–2 baris rapat (label panjang dipendekkan, mis. "Layar tetap menyala", "Tandai waktu berikutnya", "Imsak & Dhuha di Beranda", "Kanan: besok. Kiri: kemarin.", "Sesuaikan dengan zona perangkat", "Saat paket sholawat diperbarui").
- **Ikon & panah:** `SettingsLeadingIcon` 32×32 dp radius 8 dp dengan ikon 19 dp (lebih penuh); panah kanan memakai ikon baru `ChevronRightBold` stroke 2,15 pada 20 dp warna `textSecondary` (lebih tebal & gelap); ikon unfold memakai `textSecondary`.
- **Divider:** dihapus dari seluruh kartu menu hub (Waktu Sholat–Lokasi, Tampilan–Notifikasi–Performa, Umum–Data–Diagnostik); divider kini hanya di kartu `Sumber & layanan` antara Buku Sholawat Nusantara & Hisab/Kalender (inset 62 dp, warna `surfaceInset` agar terlihat). Divider di dalam kartu subhalaman (Tampilan/Umum/Performa/Data) dipertahankan tipis dengan warna `surfaceInset`.
- **Gap antar kartu:** `SettingsHubPage` & `SettingsSubpage` memakai jarak 20 dp (sebelumnya 16 dp) sehingga pengelompokan tegas; sudut kartu tetap 16 dp (target 16–18 dp).
- **Tombol pill kartu layanan:** `SettingsPillButton` tinggi 32 dp, padding horizontal 14 dp, teks 13 sp W600 (sebelumnya ±38 dp/15 sp); ikon layanan diperkecil ke lingkaran 36 dp, padding baris 10 dp, subtitle layanan "8 bacaan draf · offline".
- **Ukuran lain:** pill dropdown pratinjau di Tampilan tinggi 32 dp teks 14 sp; tombol `Cadangkan data lokal` minHeight 44 dp.
- **Build & uji (HP fisik, 20 Des 08:53):** `:app:assembleDebug` sukses — APK 22.897.650 byte; terpasang setelah HP tersambung kembali (PID 13060, tanpa `FATAL EXCEPTION`). Verifikasi screenshot: hub `Pengaturan` baris menu 50–52 dp, tanpa divider di kartu menu (Waktu Sholat–Lokasi, Tampilan–Notifikasi–Performa, Umum–Data–Diagnostik), kotak ikon 32 dp lebih penuh, chevron kanan tebal & gelap, jarak antar kartu 20 dp; kartu `Sumber & layanan` memakai divider antar layanan, ikon lingkaran 36 dp, tombol pill `Kelola`/`Aktif` ramping 32 dp; halaman Umum baris pilihan & switch rapat (50–52 dp) dengan divider tipis di dalam kartu; dropdown pilihan tetap berfungsi. Grep border = NONE; `Color(0x` di feature = NONE; semua file settings < 500 baris (`SettingsRows` 499, `SettingsHubPage` 387, `SettingsAppearancePage` 380).

---

## 0h. Iterasi 11 — Pengaturan berjenjang ala Auvalys (hub + subhalaman, fitur relevan + placeholder)

**Permintaan pemilik produk:** halaman Pengaturan dikelompokkan per halaman/section mengikuti tangkapan layar Auvalys (hub, Tampilan, Umum, Performa, Data) dengan fitur relevan untuk far-fajr; fitur yang belum ada dibuat placeholder.

**Struktur baru (semua di `feature/settings`, semua file < 500 baris):**
- **`SettingsScreen.kt` (178):** container navigasi `SettingsPage` (Root, Location, Prayer, Notifications, Diagnostics, Appearance, General, Performance, Data, About) + tombol kembali kaca melayang global (status bar padding, mirror hanya untuk tombol), BackHandler berjenjang (subhalaman → hub → keluar), dan toast melayang placeholder (`notice`, auto-dismiss 2,4 dtk).
- **`SettingsHubPage.kt` (392):** judul besar `Pengaturan`, search `Cari di pengaturan` (mencari lintas halaman via judul/subtitle/keywords; hasil di grup `Bagian`; pesan `Tidak ada yang cocok dengan “…”`), kartu `Akun far-jafr` (ikon ink + copy lokal tanpa akun + tombol liquid `Cadangkan data lokal` placeholder), 3 kartu grup baris (Waktu Sholat, Lokasi / Tampilan, Notifikasi & Adzan, Performa / Umum, Data, Diagnostik), section `Sumber & layanan` (Buku Sholawat Nusantara + Hisab & Kalender dengan tombol pill gelap `Kelola`/`Aktif`), dan baris `Info far-fajr · Versi 0.2.0-poc`.
- **`SettingsRows.kt` (498) + `SettingsComponents.kt` (128):** komponen bersama — `SettingsSubpage` (judul tengah + scroll), `SettingsGroupCard`, divider inset, `SettingsNavRow` (ikon tile 30 dp, judul 16 sp W500, subtitle 13 sp, chevron/unfold), `SettingsSwitchRow` (LiquidToggle `FarFajrSwitch`), `SettingsChoiceRow`/`SettingsPillDropdown` dengan `DropdownMenu` melayang (radius 20 dp, shadow 14 dp), `SettingsDestructiveRow` merah, `SettingsPillButton`, `SettingsSliderRow` (LiquidSlider), `SettingsDropdownMenu`, `SettingsPillButton`.
- **`SettingsAppearancePage.kt` (380) + `SettingsAppearanceParts.kt` (284):** Tema (Otomatis · Netral), kartu besar "Saat aplikasi dibuka" dengan pratinjau hero mini (Canvas busur + gradien hero) + dropdown `Hero`/`Gauge` + switch geser jadwal + blok `Latar hero` (segmented Gradien jade/Warna polos), kartu switch (Widget layar utama [disabled], Layar tetap menyala di Beranda, Gerak layar [Statis/Halus/Penuh], Getaran saat menekan, Tandai waktu sholat berikutnya), `Kartu Beranda` (pratinjau dua pintasan), radio visual `Gaya kartu` (Kaca/Polos) & `Tema kartu` (Jade/Netral/Malam), `Saat menjelajah` (pratinjau bilah nav mini, segmented Nama tab Semua/Tab aktif/Tanpa nama, switch Lipat saat menggulir & Lanjutkan dari tab terakhir), `Jadwal & daftar` (geser jadwal, Imsak & Dhuha, ukuran kartu), `Ikon dan gerak` (Ikon Halus, Animasi Liquid Glass, Animasi marquee lokasi, Performa → subhalaman Performa).
- **`SettingsGeneralPage.kt` (143):** Umum — Bahasa menu (Indonesia placeholder), Tanggal ikut zona ponsel, Tampilkan Imsak & Dhuha, **Format jam & Standar waktu fungsional** (choice sheet → `onUpdatePrayer`), Penanggalan Hijriah (Umm al-Qura placeholder), Pengingat sebelum adzan, Kabar pembaruan paket, Letak bacaan ditambahkan (Di akhir/Di atas), Buka panduan & FAQ (placeholder).
- **`SettingsPerformancePage.kt` (335):** kartu hero gradien pastel (`perfHeroStart/End`) dengan eyebrow OTOMATIS, judul Maksimal, caption, `9/9 efek`, grafik 9 batang gradien oranye→pink (Canvas, batang nonaktif abu), 9 ikon efek, `9 dari 9 efek aktif`; section Mode — `Mode performa` dengan DropdownMenu 5 opsi + deskripsi (Otomatis/Hemat/Seimbang/Maksimal/Kustom, ikon centang) + `Tes ponsel` (placeholder); Rincian 9 efek (Kaca buram, Lensa kaca, Distorsi kromatik, Kilau interaktif, Animasi tab aktif, Marquee lokasi, Getaran halus, Kualitas render Normal/Hemat, Muat Beranda lebih awal) memakai LiquidToggle yang aktif hanya saat mode Kustom; footer `Ubah lewat Kustom.`/`Berlaku langsung.`.
- **`SettingsDataPage.kt` (277):** kartu `Penyimpanan` (`12,6 MB dipakai far-fajr`, bar tersegmen 3 warna, legenda Paket konten 8,4 MB / Cache aplikasi 2,1 MB / Data lokal 2,1 MB, ruang kosong nyata dari `StatFs`), section Konten (Paket Buku Sholawat 8 bacaan · v1, Unduh audio adzan), Cache (Lihat cache jadwal, Simpan cache jadwal, slider Batas cache jadwal & Batas gambar via LiquidSlider), Kosongkan (3 baris merah), Cadangan (simpan/pulihkan/impor + caption), Riwayat (Simpan riwayat bacaan, Simpan pencarian, Hapus riwayat bacaan… + caption).
- **`SettingsAboutPage.kt` (103):** Info far-jafr — kartu versi 0.2.0-poc, deskripsi offline, baris Lisensi/Privasi/Sumber data (placeholder notice informatif), catatan draf konten.
- **`SettingsGeneral/Data` memanfaatkan `PlaceholderSettingsState` (73 baris)** agar toggle/slider/nilai placeholder bertahan saat berpindah subhalaman selama Pengaturan terbuka. Ikon baru: `Speed`, `Globe`, `Database`, `Download`, `Shield`; token baru `perfHeroStart/End`, `perfBarStart/End`.
- **Halaman lama tetap berfungsi** di dalam subhalaman berjudul tengah: Lokasi, Waktu Sholat, Notifikasi & Adzan, Diagnostik (header duplikat di Lokasi/Notifikasi dihapus, diganti caption).
- **Build & uji (HP fisik, 20 Des 08:14):** `:app:assembleDebug` sukses — APK 22.896.718 byte; terpasang (PID 21558, tanpa `FATAL EXCEPTION`). Verifikasi visual: hub `Pengaturan` (judul, search, kartu Akun far-jafr, grup Waktu Sholat/Lokasi, Tampilan/Notifikasi/Performa, Umum/Data/Diagnostik, Sumber & layanan, Info far-jafr) sesuai referensi; `Tampilan` (Tema, kartu pratinjau hero dengan dropdown pill Hero/Gauge + segmented Latar hero, switch disabled Widget, dsb.); `Performa` (kartu hero pastel 9/9 efek + grafik batang, dropdown Mode 5 opsi terbuka, pilih Kustom → hero berubah & switch Rincian aktif hijau); `Data` (kartu Penyimpanan 12,6 MB + bar tersegmen + ruang kosong nyata 46,4 GB, Konten, Cache dengan slider LiquidSlider); `Umum` (Bahasa, Yang tampil, Waktu & tanggal Format jam/Standar waktu, Pengingat). Grep border = NONE; `Color(0x` di feature = NONE; semua file settings < 500 baris.

---

## 0g. Iterasi 10 — Penyetelan visual hero: busur pas ke pill "Menuju Dzuhur", zona di atas jam, jarak baris 5 waktu konsisten

**Permintaan pemilik produk:** (1) Semi-Circular Gauge 180° kurang ke atas — busur harus pas bertemu pill "Menuju Dzuhur"; (2) hapus "WIB" dari pill dan letakkan di atas jam realtime dengan font reguler; (3) baris 5 waktu sholat naik dan jarak atas-bawahnya sama & konsisten.

**Implementasi (HomeHero.kt, HomeScreen.kt):**
- **Busur ↔ pill (disetel ulang, iterasi 10b–10c):** setelah uji visual, **hanya busur** yang dinaikkan — offset kanvas centerpiece `2 dp` & pill `offset y = −2 dp` (pill menempati y 0..28 dp di wrapper; puncak busur outer top di y=2 dp, busur bertemu sisi pill ±8 dp di atas tepi bawah pill sehingga busur tampak naik mengapit pill, bukan berada di bawahnya). **Teks WIB, jam realtime, dan hitung mundur tidak ikut naik:** kolom teks dikembalikan ke posisi semula relatif pill (`padding-top 49 dp` di kanvas = 51 dp dari tepi atas pill; WIB 51..67 dp, jam 69..119 dp, hitung mundur 127..143 dp dari tepi atas pill). Wrapper centerpiece 145 dp menampung busur (2 + 134,5 dp) & teks (hingga 143 dp). Badge tetap liquid glass `drawBackdrop`.
- **Zona waktu di atas jam:** `zoneBadge` (`WIB`/`WITA`/`WIT`/`WIS`/`Ghurubiyah`) dipindah dari pill ke atas jam realtime di dalam busur — 12 sp **W400 (reguler)**, line-height 16 sp, putih 85%, letter-spacing 0,2 sp; jarak 2 dp ke jam, lalu jam 48 sp tnum, jarak 8 dp ke hitung mundur.
- **Jarak konsisten (8px grid ~21 dp):** konten hero memakai Column dengan **4 spacer berbobot sama** (`weight(1f)`): bawah status bar → Top Utility Bar, Top Utility Bar → puncak pill, ujung bawah busur → baris 5 waktu, baris 5 waktu → tepi atas kartu tracker. Wrapper centerpiece 145 dp agar spacer dihitung dari tepi visual (puncak pill & ujung bawah busur/teks), bukan kotak kanvas; Column diberi padding bawah 38 dp (= setengah tinggi kartu tracker) sehingga jarak baris 5 waktu ke kartu sama dengan spacer lainnya. Keempat jarak ±21 dp; spasi internal label–ikon–jam tetap seragam 3 dp.
- **Build & uji (HP fisik, 20 Des 07:30):** `:app:assembleDebug` sukses — APK 22.766.779 byte (07:07), terpasang setelah HP online kembali (PID 26129, tanpa `FATAL EXCEPTION`). Screenshot verifikasi: busur 180° naik mengapit pill `Menuju Dzuhur`; `WIB` reguler, jam `07:30:50`, dan hitung mundur `3 jam 56 menit 11 detik lagi` tetap di posisi semula (tidak ikut naik bersama busur, gap pill→WIB ±23 dp, countdown sejajar ujung bawah busur); baris 5 waktu dan kartu tracker dengan jarak atas-bawah merata.

---

## 0e. Iterasi 8 — Poles Beranda: hero 45% center-aligned, gauge setengah lingkaran, glass tracker melayang, Hijriah & lokasi presisi

**Permintaan pemilik produk:** Hero Section ~45% viewport hijau gelap + siluet masjid dengan info real-time center-aligned (lokasi, tanggal Hijriah, hitung mundur, jadwal 5 waktu); Semi-Circular Progress Gauge hanya 50% lingkaran (sebelumnya busur 280° ≈ 78%); Overlapping Floating Prayer Tracker Card bergaya glassmorphism (blur, translusen, hairline putih 1 px, shadow lembut, radius pil ~28 px, teks utama + subtext di kiri, tombol centang melingkar di kanan yang bisa di-tap); waktu besar mengikuti zona/standar di Pengaturan (WIB/WITA/WIT/WIS/Ghurubiyah); nama lokasi harus lokasi asli (kecamatan & kabupaten/kota).

**Perubahan:**
- **Hero 45% + center-aligned (`HomeHero.kt`, 461 baris):** tinggi `max(screenHeight × 45%, 384 dp)` (terukur garis batas ≈45% layar di HP), background gradien jade + siluet masjid, semua grup informasi ditumpuk center: (1) pin + nama lokasi & tanggal Hijriah; (2) pil `Menuju Dzuhur · WIB` + gauge; (3) baris 5 waktu sholat. Tinggi ekstra 54 dp di bawah batas menampung setengah bawah kartu pelacak.
- **Gauge setengah lingkaran:** `drawArc(startAngle = 180°, sweepAngle = 180°)` — hanya 50% lingkaran (busur atas), track `heroRingTrack` + progres `heroAccent → heroAccentEnd` (`180° × progress`), ujung membulat; waktu besar + hitung mundur di tengah lengkung.
- **Floating Prayer Tracker Card (`HomeTrackerCard.kt`, 155 baris):** tepat di garis batas hero ↔ sheet (`offset y = heroHeight − 38 dp`, tinggi 76 dp, radius 28 dp). Glassmorphism memakai mesin Backdrop resmi: `layerBackdrop` pada latar hero+sheet (satu layer, bukan self-inclusion) lalu `drawBackdrop` dengan `vibrancy() + blur(16 dp)`, permukaan `colors.surface` 60% (62% gelap), `Highlight.Default`, `Shadow(20 dp)`, hairline putih 1 dp (`drawRoundRect` Stroke via `onDrawFront`, alpha 0.55 terang / 0.22 gelap). Isi: judul `Sudah sholat <waktu>?` + subtext `N/5 waktu sholat tercatat hari ini` di kiri; tombol centang bulat 40 dp di kanan (lime + ikon gelap saat tercatat). **Fungsional:** mengetuk kartu menandai/membatalkan waktu sholat aktif (waktu terakhir yang sudah masuk, fallback Subuh), getar halus + press scale, disimpan lokal per tanggal di SharedPreferences `far_fajr_home_tracker` (`tracker_yyyy-MM-dd`).
- **Tanggal Hijriah:** `java.time.chrono.HijrahDate` (Umm al-Qura, offline, Android API 26+) dengan nama bulan Indonesia → `11 Rajab 1448 H`; fallback ke tanggal Masehi bila gagal. Catatan: belum hasil rukyat lokal.
- **Waktu asli sesuai Pengaturan:** waktu besar memakai `displayHhmm` dari Rust engine untuk lokasi+zona waktu tersimpan dan menghormati format 12/24 jam; pil menampilkan zona/standar (`WIB`/`WITA`/`WIT`/`WIS`/`Ghurubiyah`). Kartu "Sekarang pukul ..." lama dihapus karena fungsinya sudah tergantikan hero + tracker.
- **Lokasi presisi (`PlaceNameResolver.kt`, 68 baris, `:platform:location`):** reverse geocoding Android `Geocoder` (locale id-ID) dengan pemetaan Indonesia: `locality` yang berisi "Kecamatan …" diprioritaskan sebagai kecamatan + `subAdminArea` (Kabupaten/Kota) sebagai kota; fallback `subLocality/locality/adminArea`. `HomeScreen` me-resolve otomatis nama generik ("Lokasi saat ini") lalu menyimpannya lewat callback `onResolvedLocationName` ke `SettingsRepository`; tombol "Gunakan lokasi GPS" di Pengaturan juga menyimpan nama hasil resolve. Terverifikasi di HP: `Kecamatan Tongas, Kabupaten Probolinggo` (sebelumnya "Lokasi saat ini").
- **Build & uji (HP fisik, 20 Des 06:12):** `:app:assembleDebug` sukses; APK 22.757.095 byte terpasang (PID 5348/2878, tanpa `FATAL EXCEPTION`). Verifikasi screenshot: hero center-aligned + Hijriah + gauge setengah lingkaran; tracker glass melayang (tap → `1/5` + tombol centang lime, tap lagi → `0/5`); GPS refresh di Pengaturan → nama `Kecamatan Tongas, Kabupaten Probolinggo` + pesan sukses; kembali ke Beranda nama lokasi tampil benar. File UI < 500 baris (`HomeHero` 461, `HomeScreen` 412, `HomeComponents` 354, `HomeTrackerCard` 155); border grep = NONE (hairline tracker via Canvas), `Color(0x` di feature/app = NONE.

---

## 0d. Iterasi 7 — Redesign Beranda (hero hijau + ring waktu sholat, hanya Beranda)

**Dasar:** permintaan pemilik produk agar Beranda tampil seperti gambar referensi (hero hijau bergradasi + siluet masjid, header lokasi & tanggal, pil "upcoming", ring progres melingkar dengan waktu sholat berikutnya & hitung mundur, baris lima waktu dengan ikon, lalu lembar putih bersudut atas membulat berisi kartu ringkas, grid aksi cepat, kartu fitur, dan daftar jadwal), dengan proporsi/token far-fajr yang sudah ada. Halaman lain tidak diubah.

**Struktur baru Beranda:**
- **Hero (`HomeHero.kt`, 401 baris):** gradien jade 3 stop + siluet masjid digambar Canvas (kubah & menara), latar menembus status bar; header kiri lokasi (ketuk → Pengaturan) + kanan tanggal (`Minggu, 20 Des`, locale ID); pil `Menuju Dzuhur` / `Besok · Subuh`; ring arc 280° terbuka di bawah dengan progres `prayerProgress` beranimasi + gradien lime-kuning + ujung membulat; di tengah waktu sholat berikutnya (42 sp tnum) dan hitung mundur Indonesia (`5 jam 42 menit 37 detik lagi`); baris 5 waktu (Subuh, Dzuhur, Ashar, Maghrib, Isya) dengan ikon cuaca/waktu & highlight lime pada waktu berikutnya; lembar konten menimpa bawah hero dengan sudut atas 28 dp.
- **Ikon baru (`FarFajrIcons.kt`):** `Sun`, `Cloud`, `CloudSun`, `Sunset`, `Moon` (line icon 1.6, 24 viewport) dipakai di hero & daftar jadwal.
- **Lembar konten (`HomeComponents.kt`, 410 baris):** kartu `Sekarang pukul 05:44 WIB` + ringkasan berikutnya dengan lingkaran ikon jam (analog kartu pelacak referensi); grid pintasan 2×2 (Buku Sholawat, Cari Sholawat → fokus pencarian, Majelis → daftar majelis, Pengaturan — semua berfungsi, `majelisEnabled` mengikuti katalog); kartu fitur `Buku Sholawat Nusantara` dengan tile ilustrasi hijau; `Jadwal hari ini` berupa kartu per waktu (ikon tile, label, pill `Berikutnya` hijau limau, jam tnum; yang sudah lewat diredupkan 42%); footnote metode & Rust.
- **Token baru (`Tokens.kt`):** `heroTop/heroMid/heroBottom`, `onHero`, `heroMuted`, `heroAccent`, `heroAccentEnd`, `heroRingTrack`, `heroPill`, `heroSilhouette` (varian terang & gelap).
- **Wiring (`FarFajrApp.kt`):** `HomeScreen` menerima `onSearchSholawat` (set `searchFocusToken`, `searchActive`, tab Sholawat) dan `onOpenMajelis` + `majelisEnabled`.
- **Catatan:** tanggal Hijriyah belum tersedia di Android (calendar-engine belum dibridge), jadi header memakai tanggal Masehi Indonesia — bukan angka Hijriyah karangan. Status bar tetap ikon gelap (kontras ±4,6:1 di atas `heroTop`).
- **Kontrol & aturan:** tidak ada border baru; `Color(0x` di feature/app = NONE; file < 500 baris (`HomeScreen.kt` 345, `HomeHero.kt` 401, `HomeComponents.kt` 410, `Tokens.kt` 224, `FarFajrIcons.kt` 238, `FarFajrApp.kt` 315).

**Bukti build & uji (HP fisik Xiaomi 2602DPT53G, 20 Des 05:44):**
- `:app:compileDebugKotlin` & `:app:assembleDebug` sukses; APK 22,74 MB terpasang (PID 16909, tanpa `FATAL EXCEPTION`).
- Screenshot hero + body atas (`home-redesign-3.png` sebelum dibersihkan), body bawah (jadwal 8 kartu, Dzuhur tile lime + pill `Berikutnya`), shortcut `Cari Sholawat` → tab Sholawat + kolom cari fokus + keyboard muncul (`mInputShown=true`), shortcut `Majelis` → overlay Daftar majelis, kembali ke Beranda.

---

## 0c. Iterasi 6 — LiquidToggle & LiquidSlider resmi dari AndroidLiquidGlass

**Dasar:** permintaan pemilik produk agar seluruh komponen kontrol dari https://github.com/Kyant0/AndroidLiquidGlass dipakai: `LiquidButton`, `LiquidToggle`, `LiquidSlider`, `LiquidBottomTabs`. Sebelumnya LiquidButton & LiquidBottomTabs sudah diport; sekarang LiquidToggle & LiquidSlider menggantikan switch/slider lama.

**Yang diimplementasikan (source diadaptasi dari repo, Apache-2.0):**
- **`LiquidToggle.kt` → `FarFajrSwitch`** (port `catalog/components/LiquidToggle.kt`): track kapsul 64×28 dp dengan warna track `#787878` 20% (terang) / `#787880` 36% (gelap) yang di-lerp ke hijau `#34C759` saat aktif; knob kaca 40×24 dp yang bisa diketuk & digeser, membesar 1,5× saat ditekan dan berubah menjadi lensa kromatik (`lens(5/10 dp, chromaticAberration = true)`) di atas refraksi track (`layerBackdrop` + `rememberBackdrop` + `rememberCombinedBackdrop`), `DampedDragAnimation`, `Highlight.Ambient`, `Shadow(4 dp, 5%)`, `InnerShadow(4 dp)`. Area sentuh diperluas ke 68×48 dp; seluruh track bisa disentuh/digeser; haptic tick & semantics Switch (`toggleableState`, `onClick`).
- **`LiquidSlider.kt` → `FarFajrSlider`** (port `catalog/components/LiquidSlider.kt`): track kapsul 6 dp (`liquidTrack`) dengan isi aksen lime (`colors.accent`) yang mengikuti nilai; knob kaca 40×24 dp (area sentuh 40×44 dp) yang digeser dengan `DampedDragAnimation`, membesar 1,5× saat ditekan, lensa kromatik `lens(10/14 dp, chromaticAberration = true)`, `Highlight.Ambient`, `Shadow`, `InnerShadow`, velocity stretch; ketuk track untuk lompat ke posisi. Kompatibel dengan API lama (`value`, `onValueChange`, `valueRange`, `steps`, `onValueChangeFinished`), plus semantics `progressBarRangeInfo`/`setProgress` dan haptic.
- **Backdrop kontrol (`rememberControlBackdrop`)**: memakai `LocalFarFajrPageMirror` bila ada (mis. speed bar Reader di atas konten) → refraksi halaman nyata; bila tidak ada (Pengaturan, bottom sheet) memakai `rememberCanvasBackdrop` berwarna `colors.surface` sehingga efek lensa tetap bekerja. `FarFajrBottomSheet` kini menyediakan `LocalFarFajrPageMirror = null` untuk konten sheet (window terpisah, koordinat mirror halaman tidak valid).
- **Token baru:** `FarFajrColors.liquidTrack` (`LiquidTrackLight = #787878` 20%, `LiquidTrackDark = #787880` 36%).
- **Kontrol lama dihapus:** `FarFajrSwitch` lama (Controls.kt) dan `FarFajrSlider` Material3 (Fields.kt) diganti; `Controls.kt` 262 baris, `Fields.kt` 199 baris, `LiquidToggle.kt` 279 baris, `LiquidSlider.kt` 295 baris (semua < 500).
- **LiquidButton & LiquidBottomTabs** sudah aktif dari iterasi 4–5 (lihat 0a/0b): semua tombol memakai mesin `drawBackdrop` LiquidButton + `InteractiveHighlight`; bottom bar = port `LiquidBottomTabs` (pill kaca, kapsul bisa ditekan & digeser antar tab, lensa kromatik, lapisan tab tersembunyi) + stuktur Auvalys (3 tab + tombol Cari bulat).

**Bukti build:** `:app:assembleDebug` sukses — APK 22.714.986 byte (20 Des 2026 05:18). Grep border = NONE; `Color(0x` di feature/app = NONE; semua file UI < 500 baris. HP fisik tidak terdeteksi di adb saat build selesai (perlu dicolokkan/izin USB debugging untuk install & uji visual).

---

## 0b. Iterasi 5 — Animasi tab aktif yang mengalir + semua tombol memakai LiquidButton

**Keluhan pemilik produk:** (1) saat tap tab biasa (Beranda → Sholawat), animasi pindah ikon aktif masih kaku/tidak smooth; (2) semua tombol harus memakai gaya tombol dari Kyant0/AndroidLiquidGlass.

**Perbaikan animasi tab (`BottomNav.kt`, `BottomNavParts.kt`, `DampedDragAnimation.kt`):**
- `NavTabVisual(item, activation, scale)` tidak lagi mengganti ikon outline↔filled dan bobot label secara instan. Aktivasi tiap tab dihitung dari posisi kapsul aktif: `activation = (1 - |dampedDragAnimation.value - index|).coerceIn(0,1)` — jadi saat kapsul meluncur (tap maupun geser), ikon outline memudar/mengecil (1 → 0,92) sementara ikon filled muncul membesar dengan bump halus (0,90 → 1,04 lewat `sin(a·π)·0,10`); label dua lapis W500 ↔ W700 saling crossfade.
- Semua nilai dibaca di **fase draw** (`graphicsLayer { ... }`), bukan state recomposition, sehingga tidak ada recomposition per frame saat animasi.
- `valueAnimationSpec` DampedDragAnimation diubah dari `spring(1f, 1000f)` (kritikal, terasa kaku) menjadi `spring(0.82f, 480f)` agar gerak kapsul + ikon lebih lembut dan mendarat halus. `StaticTabs` (fallback non-backdrop) memakai `animateFloatAsState(spring(0.78f, 420f))`.

**Semua tombol = LiquidButton (Kyant0/AndroidLiquidGlass):**
- `Buttons.kt`: `FarFajrPrimaryButton`, `FarFajrTonalButton`, dan `FarFajrTextButton` kini memakai `FarFajrGlassSurface` (resep LiquidButton: `vibrancy() + blur(2 dp) + lens(12/24 dp)` + Highlight/Shadow) + `InteractiveHighlight` (kilau radial mengikuti jari + deformasi tekan/geser tanh) + klik tanpa ripple.
- `Glass.kt`: `FarFajrGlassCircleButton` & `FarFajrGlassPillButton` (kembali, info, gear, Lokasi, Majelis, Buku Sholawat) memakai mesin LiquidButton yang sama; tombol Cari bundar di bottom nav juga.
- `ReaderChrome.kt`: tombol play auto-scroll dan "Aa" kini lingkaran kaca LiquidButton (40 dp, `surfaceColor`/glass + InteractiveHighlight); `FullscreenExitPill` memakai `FarFajrGlassPillButton`.
- Fallback tanpa backdrop (tombol di dalam konten tab dan layar tanpa mirror): `FarFajrGlassSurface` memakai `onDrawSurface`/gradien + **kilau sheen atas** ala Highlight.Default + bayangan, dan tetap menjalankan `InteractiveHighlight` + deformasi (`graphicsLayer(liquidDeformBlock)`).
- **Pencegahan self-inclusion backdrop:** konten tab di `FarFajrApp` tidak lagi diberi `LocalFarFajrPageMirror` (karena berada di dalam mirror source yang sama); provider hanya membungkus bottom nav. Di `SettingsScreen`, provider dibatasi pada tombol kembali kaca melayang (di luar LazyColumn mirror source). Tombol di dalam LazyColumn memakai fallback LiquidButton.

**Bukti build & uji (HP fisik Xiaomi 2602DPT53G, Android 17):**
- `:app:compileDebugKotlin` dan `:app:assembleDebug` sukses; APK 22.473.232 byte (19 Des 2026 22:34).
- Terpasang via `adb install -r`; launch PID 12707 tanpa `FATAL EXCEPTION`. Alur diuji: Beranda → tap tab Sholawat (kapsul + ikon filled Sholawat mendarat di tengah, konten ter-refraksi di kapsul) → tap Saya → gear ke Pengaturan (tombol kembali kaca + tombol GPS/Save bergaya LiquidButton) → kembali → buka Reader (tombol play & Aa kaca, kontrol bawah kaca) → kembali → Beranda. Screenshot verifikasi: `it5-home.png`, `it5-sholawat.png`, `it5-saya.png`, `it5-settings.png`, `it5-reader2.png`.
- Semua file UI < 500 baris (`BottomNav.kt` 406, `ReaderScreen.kt` 461, `Buttons.kt` 363, `BottomNavParts.kt` 231, `LensGlass.kt` 202); grep border = **NONE**; `Color(0x` di `feature/` & `app/src` = **NONE**.

---

## 0a. Iterasi 4 — Mengganti kaca buatan sendiri dengan library Liquid Glass resmi "Backdrop"

**Dasar:** referensi pemilik produk https://github.com/Kyant0/AndroidLiquidGlass (Backdrop 2.0.2, Apache-2.0; 5,2 rb bintang). Library di Maven (`io.github.kyant0:backdrop-android:2.0.2`) dikompilasi dengan Kotlin 2.4.21/Compose 1.13 sehingga tidak kompatibel langsung dengan proyek (Kotlin 2.2.21/Compose 1.10). Solusi: **source library di-vendor** ke `:core:designsystem` paket `com.kyant.backdrop` (30 file, Apache-2.0, lisensi & NOTICE di `far-fajr-app/licenses/`) dengan adaptasi minimal: expect/actual digabung untuk Android, shape `com.kyant.shapes` dihapus dari `Lens.kt` (memakai `CornerBasedShape` Compose), `recordLayer` tanpa context receiver, `DampedDragAnimation` memakai `SystemClock.uptimeMillis()`.

**Yang dipakai dari library (bukan lagi shader buatan sendiri):**
- `Modifier.layerBackdrop(rememberLayerBackdrop())` sebagai mirror halaman (`FarFajrPageMirror` = `LayerBackdrop`).
- `Modifier.drawBackdrop(backdrop, shape, effects)` dengan efek resmi: `vibrancy()` (color matrix 1,5x), `blur(8 dp)`, `lens(24/24 dp)` untuk pill bar; `vibrancy() + blur(2 dp) + lens(12/24 dp)` untuk tombol; `lens(10/14 dp, chromaticAberration = true)` untuk kapsul aktif saat diangkat; `Highlight.Default`, `Shadow`, `InnerShadow`.
- `InteractiveHighlight` (kilau radial mengikuti jari + deformasi tekan/geser tanh) untuk tombol kaca bulat/pill dan tombol Cari.
- `DampedDragAnimation` + `InteractiveHighlight` untuk bottom bar ala `LiquidBottomTabs`: kapsul tab aktif bisa ditekan lalu digeser antar tab dengan pegas teredam, membesar 78/56 saat diangkat, dan berubah menjadi lensa chromatic saat ditekan; lapisan tab tersembunyi ber-tint menjadi sumber refraksi kapsul.
- Struktur Auvalys tetap: pill 64 dp berisi 3 tab + tombol Cari bulat 64 dp terpisah (ring 2 dp saat aktif).

**File:** `LensGlass.kt` (jembatan/`FarFajrGlassSurface`, ~230 baris), `BottomNav.kt` (LiquidTabs, 403 baris) + `BottomNavParts.kt` (182 baris), `Glass.kt` (tombol kaca interaktif). Haze dihapus dari dependensi & kode (tidak lagi dipakai). Build `:app:assembleDebug` sukses (APK 22,47 MB), semua file UI < 500 baris. HP fisik terputus dari adb saat build selesai; APK menunggu dipasang saat perangkat tersambung kembali.

---

## 0. Iterasi 3 — Mesin Kaca Lensa Auvalys (`LensGlass.kt`)

**Temuan ekstraksi:** kaca premium Auvalys adalah **Pane lensa AGSL** (`jk3.b`, `j37`, `r37`, shader `ks0.d()` n-glass5, uniform `b65.u()`, rim `o37.a` + bobot `n37`, sheen `r37.A1`), bukan sekadar blur:
- sampel latar dibelokkan di pita tepi (`band = 6 dp`, `reach = 5 dp`) mengikuti normal outline (refraksi lensa);
- saturasi dinaikkan (`rich = 1.75`, `cap = 0.632`), dicampur tone permukaan (`tint ≈ 0.68/0.60`, `clear = 0.5`), floor terang `ymin = 0.2` / ceiling gelap `ymax = 0.21`;
- sheen vertikal: highlight putih 25% di atas → transparan → floor gelap ~9,6% di bawah;
- rim terarah cahaya kiri-atas dengan falloff pangkat 6 + ambient ring (25 sampel sweep gradient), tiga lapis (bloom, ambient, crisp);
- kaca "hidup": refraksi berubah real-time saat konten bergulir di belakangnya.

**Implementasi di far-fajr (`core/designsystem/.../components/LensGlass.kt`):**
- `FarFajrPageMirror` + `LocalFarFajrPageMirror` + `Modifier.farFajrMirrorSource`: merekam halaman (tab root, Reader, Pengaturan) ke `GraphicsLayer`; kaca menggambar ulang snapshot itu di dalam layer ber-`RenderEffect.createRuntimeShaderEffect(shader, "page")` (API 33+).
- `FarFajrGlassSurface`: menerapkan shader `n-glass5` (adapted), lalu menimpa sheen vertikal + rim terarah 3 lapis + **pita kilau diagonal beranimasi 5,2 dtk** + penguatan kilau/rim saat ditekan. Fallback API < 33 / tanpa mirror: Haze + sheen + rim yang sama.
- Diterapkan pada: pill & tombol Cari bottom nav, semua tombol kaca bulat/pill (kembali, info, pengaturan, Lokasi, Majelis, Buku Sholawat), pill aksi top bar Reader, kontrol bawah Reader (play/Aa, kecepatan, keluar layar penuh), tombol kembali melayang Pengaturan.
- Build `:app:assembleDebug` sukses (APK 22,47 MB); tidak ada pelanggaran border (`NONE`), semua file UI < 500 baris (`ReaderScreen` 467, `LensGlass` 457). APK lensa sudah di-install ke HP fisik (launch sukses PID 6031, tidak ada peringatan `FarFajrGlass`/crash di logcat); verifikasi visual di emulator tertunda karena host kehabisan RAM (ANR input-dispatch saat cold start software rendering, bukan exception aplikasi) dan HP terputus dari adb setelahnya.
**Status:** selesai di kode; `cargo test --workspace` lulus (25 test); `:app:assembleDebug` sukses (APK ~22,5 MB); diuji di emulator x86_64 API 36 tema terang & gelap. Belum diuji ulang di HP fisik untuk build ini (HP tidak terdeteksi di adb saat pengerjaan).

---

## 1. Ringkasan perubahan iterasi 2

- **Token exact dari Auvalys:** `#F2F3F8` kanvas, `#FFFFFF` kartu, `#E7E8EC` muted/search/field, `#DADBDB` track segmented/divider, `#E4E4E4`/`#34C759` switch, `#6F757C` tile ikon, `#15181B`/`#464C52`/`#666C74` teks. Margin layar & padding kartu 16 dp; radius kartu 12 dp (sebelumnya 28 dp).
- **Font Inter variable dibundel** (dari aset Inter di APK Auvalys, SIL OFL 1.1) dengan sumbu weight 400–800; skala tipografi HIG Auvalys (`y0b.java`): judul halaman 34/41 W800, judul kartu/sheet 20/25 W700, item 17/22 W600, body 17/22 W400, small 15/20 W500, label bottom bar 11/13 W600.
- **Bottom bar ditulis ulang persis `zc0.a`:** pill kaca 64 dp (padding 4 dp, jarak 4 dp) + tombol **Cari** bulat 64 dp terpisah di kanan; tab aktif memakai pil sendiri (indikator geser & sheen dihapus); ikon outline↔filled dari path `pb0.z0` (Home, Library/not musik, Person, Search); label 11 sp; cincin 2 dp pada Cari aktif; blur Haze 30 dp + rim kaca via `drawOutline`.
- **Tombol Cari berfungsi:** membuka tab Sholawat lalu memfokuskan kolom pencarian (keyboard muncul) — terverifikasi di emulator.
- **Kontrol:** switch 64×28 dp `#34C759`/`#E4E4E4` yang **bisa digeser**; segmented 32 dp track `#DADBDB` dengan pemisah tipis antar segmen tak terpilih; radio 22 dp; field 52 dp; search pill 44 dp.
- **Micro-UX:** getar halus di semua tombol/tab/radio/segmen/switch; getar long-press saat mengangkat item; press scale spring di tombol/kartu/tab/pill/glass circle; ripple default.
- **Reorder majelis tekan-tahan-geser:** baris terpilih di editor dapat ditahan ±0,5 dtk lalu digeser; kartu terangkat (scale 1.02, shadow 14 dp), pindah posisi tiap melewati setengah langkah 80 dp, getar tick tiap perpindahan; aksi aksesibilitas Naikkan/Turunkan tersedia. **Terverifikasi di emulator**: "Sholawat Fatih" (posisi 2) digeser ke atas menjadi nomor 1.
- **Pengaturan:** judul 34 sp, tombol back kaca melayang, kolom **"Cari pengaturan"** yang menyaring kartu bagian (Lokasi, Metode & parameter, Notifikasi, Diagnostik) + pesan bila tidak ada yang cocok.
- **Semua layar diselaraskan:** Beranda, Katalog Sholawat, Reader, sheet tampilan/bookmark, Majelis list/editor, Pengaturan, Saya. Tile ikon pengaturan memakai tile abu gelap 30 dp (baris) / 48 dp (kartu utama) + ikon putih; kartu "Lanjut membaca" putih dengan tile gelap; kartu Tentang putih.
- **Refactor & kebersihan:** tidak ada file UI ≥ 500 baris (terbesar `ReaderScreen.kt` 459 baris; `Controls.kt` dipecah menjadi `Controls.kt` + `Fields.kt` + `Interactions.kt`). Grep `BorderStroke|.border(|OutlinedButton|OutlinedTextField|RadioButton(` = **NONE**; `Color(0x` di `feature/` & `app/src` = **NONE**.

---

## 2. Bukti build & uji

- `cargo test --workspace`: 25 test lulus (5 bindings, 11 prayer, 9 sholawat).
- `:app:assembleDebug` sukses; APK `android/app/build/outputs/apk/debug/app-debug.apk` 22.473.173 byte.
- Kontras: 16 pasangan warna token diuji dengan `contrast-check.py`; semua PASS (terendah `#FFFFFF` di `#6F757C` 4.65:1; `#666C74` di `#F2F3F8` 4.78:1).
- Emulator x86_64 API 36, data bersih, tema terang:
  - Beranda: judul "Beranda" Inter 34 W800, pill Lokasi kaca, hero hitam dengan progress lime, kartu jadwal radius 12 flat dengan divider dan baris "Isya BERIKUTNYA" `#E7E8EC`, bottom bar + tombol Cari tampil sesuai struktur Auvalys.
  - Katalog Sholawat: judul 34, pill Majelis kaca, search pill 44 dp, tab kategori + titik lime, kartu bacaan radius 12, tag draf.
  - Saya: tombol info & gear kaca, kartu koleksi (0/0/0 lalu 0/0/1 setelah membuka bacaan), hub pengaturan dengan tile 30 dp, kartu Tentang, dialog info.
  - Pengaturan: judul 34, search "Cari pengaturan", kartu lokasi & form manual, kartu metode/parameter dengan switch `#34C759`, segmented 24/12 jam, radio standar waktu, tombol simpan pill hitam.
  - Reader: top bar kaca + pill aksi, judul 34, teks Amiri, kontrol bawah kaca; sheet "Tampilan bacaan" dengan segmented 32 dp (pemisah antar opsi tak terpilih terlihat), slider, switch off `#E4E4E4`, tombol Selesai tonal.
  - Tombol Cari di bottom bar → pindah ke Sholawat, field pencarian fokus, keyboard muncul (`mInputShown=true`).
  - Majelis: buat daftar "Tes Drag", tambah 2 bacaan, long-press drag baris ke-2 ke atas berhasil mengubah urutan menjadi Fatih → Ibrahimiyah.
- Tema gelap: Beranda, Katalog, Saya tampil dengan kanvas `#0B0D0C`, kartu `#15181A`, hero `#1B1F22`, tile gelap, bottom bar kaca gelap; tidak ada crash (`FATAL EXCEPTION` tidak ditemukan sepanjang alur).
- Catatan lingkungan: emulator di host 7,7 GB sangat lambat; satu kali Activity kena ANR `Input dispatching timed out` saat cold start setelah reinstall (bukan exception aplikasi; log menunjukkan proses sibuk di kernel/software rendering). Tidak ditemukan di alur normal.

---

## 3. Batasan & catatan

- Screenshot `parity-saya-light.png` menampilkan subjudul lama yang terbungkus dua baris; build final memendekkannya menjadi "Tersimpan lokal di perangkat ini." (belum diambil ulang karena emulator dihentikan).
- Haze memerlukan Android 12+ untuk RenderEffect; perangkat lebih lama memakai fallback tint solid.
- Haptic memakai `HapticFeedbackType.TextHandleMove` (getar halus) dan `LongPress`; kekuatan aktual mengikuti pengaturan sistem/OEM.
- Drag reorder memakai langkah baris 80 dp (tinggi baris 72 dp + jarak 8 dp) dan belum memiliki auto-scroll; daftar bacaan saat ini maksimal 8 item sehingga seluruh daftar muat di layar.
- Konten sholawat masih 8 bacaan draf; audio adzan masih placeholder alarm sistem; HP fisik belum terhubung untuk verifikasi build ini.

---

## 4. Berikutnya

1. Pasang APK build final ke HP fisik (`I7OFT8INKFPFS4US` saat terdeteksi) dan uji ulang alur utama + rasa haptic/drag.
2. Review visual akhir bersama pemilik produk.
3. Lanjut fitur MVP: kalender Hijriyah + pasaran, lalu arah kiblat; review konten sholawat oleh ahli.
