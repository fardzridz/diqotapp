# Design Tokens: far-fajr

**Versi:** 0.3 (paritas Auvalys 5.0.5, iterasi 2)
**Konsep:** Monochrome Dawn dengan komponen Auvalys
**Sumber:** [`../../design-system/tokens/far-fajr.tokens.json`](../../design-system/tokens/far-fajr.tokens.json) dan implementasi Compose di `:core:designsystem`.

Sejak revisi 0.3, nilai token diambil dari **sampling piksel screenshot Auvalys 1080x2400 (@2.625x)** dan **ekstraksi kode** di `rea-avalys/decompile-jadx/defpackage/` (`zc0.java`, `b37.java`, `rra.java`, `y0b.java`, `pb0.java`, `pe5.java`, `qe5.java`, `kd4.java`), ditambah font variable `res/SR.ttf` (Inter) dari `rea-avalys/ekstrak-apk/`.

---

## 1. Prinsip

1. **Monokrom Auvalys + satu aksen lime.** Kanvas `#F2F3F8`, kartu putih, teks ink `#15181B`, tile ikon abu `#6F757C`, switch hijau `#34C759`. Lime far-fajr `#B9D849` hanya untuk hero Beranda, progress, dan titik tab aktif.
2. **Tanpa border.** Tidak ada `BorderStroke`, `Modifier.border`, `OutlinedButton`, `OutlinedTextField`, atau `RadioButton` Material. Rim kaca bottom bar/tombol bulat digambar sebagai **gradien stroke di dalam bentuk** (`drawOutline`), pemisah memakai divider/`surfaceMuted`.
3. **Semua lewat token.** Warna, tipografi, spacing, radius, durasi ada di `:core:designsystem`; tidak ada `Color(0x...)` di fitur.
4. **Kontras diuji.** Semua pasangan teks/latar lolos WCAG AA (lihat bagian 2.4).

---

## 2. Warna

### 2.1 Brand & aksen

| Token | Terang | Gelap | Pemakaian |
|---|---|---|---|
| `accent` | `#B9D849` | `#B9D849` | Hero Beranda, progress, titik tab aktif, badge terverifikasi |
| `accentPressed` | `#A6C43A` | `#A6C43A` | State ditekan |
| `accentSoft` | `#EAF4C7` | `#232B16` | Badge "Sudah ditinjau" (hemat) |
| `onAccent` | `#15181B` | `#15181B` | Ikon/teks di atas aksen |
| `accentText` | `#4F6400` | `#B9D849` | Bintang favorit, bookmark aktif |
| `primary` / `onPrimary` | `#15181B` / `#FFFFFF` | `#F4F6EE` / `#15181B` | Tombol utama pill, tombol panah bulat, radio terpilih |

### 2.2 Permukaan & teks (sampling Auvalys)

| Token | Terang | Gelap | Pemakaian |
|---|---|---|---|
| `canvas` | `#F2F3F8` | `#0B0D0C` | Latar semua layar |
| `surface` | `#FFFFFF` | `#15181A` | Kartu, dialog, sheet |
| `surfaceElevated` | `#FFFFFF` | `#1B1F22` | Hero gelap (gelap), thumb segmented (gelap) |
| `surfaceMuted` | `#E7E8EC` | `#23272D` | Search pill, field, tombol tonal, baris radio terpilih, pemisah halus |
| `surfaceInset` | `#DADBDB` | `#2E3238` | Track segmented, radio belum terpilih, handle sheet |
| `textPrimary` | `#15181B` | `#F4F6EE` | Judul & isi utama |
| `textSecondary` | `#464C52` | `#B4BAC4` | Subtitle, placeholder, judul baris pengaturan |
| `textTertiary` | `#666C74` | `#8E959F` | Metadata non-kritis, ikon chevron |
| `iconTileContainer` / `iconTileTint` | `#6F757C` / `#FFFFFF` | `#3A4047` / `#FFFFFF` | Tile ikon pengaturan & kartu (gaya Auvalys) |
| `switchTrackOff` / `switchOn` / `switchThumb` | `#E4E4E4` / `#34C759` / `#FFFFFF` | `#3A3F45` / `#34C759` / `#FFFFFF` | Switch Auvalys (fallback) |
| `liquidTrack` | `#787878` @ 20% | `#787880` @ 36% | Track LiquidToggle & LiquidSlider (AndroidLiquidGlass) |
| `glassPane` / `glassControl` | `#FAFAFA` @ 42% / @ 40% | `#121212` @ 42% / @ 40% | Permukaan kaca pane & kontrol bottom nav/Cari |
| `glassControlSelected` / `glassHighlight` | ink @ 8% / putih | putih @ 12% / putih | Sorotan tab aktif & sheen/rim kaca |
| `heroTop` / `heroMid` / `heroBottom` | `#2F846D` / `#378C75` / `#246B57` | `#1B382E` / `#214438` / `#163027` | Gradien hero Beranda (hijau jade, 3 stop) |
| `onHero` / `heroMuted` | `#FFFFFF` / `#FFFFFF` @ 80% | `#F3F8F5` / `#F3F8F5` @ 80% | Teks di atas hero Beranda |
| `heroAccent` / `heroAccentEnd` | `#C4D945` / `#D9EB63` | sama | Aksen lime: busur progres gauge, waktu sholat berikutnya, tile jadwal aktif, tombol centang tracker |
| `heroRingTrack` | `#264A32` | `#264A32` | Track sisa busur gauge (hijau gelap) |
| `heroBadgeSurface` / `heroBadgeText` | `#E5E7EB` / `#6B7280` | sama | Pill badge kaca "Menuju ..." di puncak busur |
| `heroPill` | `#FFFFFF` @ 18% | @ 14% | (warisan) latar pil transparan |
| `heroSilhouette` | `#1B4A39` @ 30% | `#000000` @ 40% | Siluet masjid dekoratif di dasar hero |
| `perfHeroStart` / `perfHeroEnd` | `#FDF3E3` / `#F7DCE5` | `#33271F` / `#3C2330` | Gradien kartu hero halaman Performa |
| `perfBarStart` / `perfBarEnd` | `#F5A623` / `#F26A8D` | sama | Gradien batang grafik efek Performa |
| `error` / `onError` | `#B83A32` / `#FFFFFF` | `#FF8A80` / `#15181B` | Hapus, error |
| `warning` / `success` | `#8A5600` / `#4F6400` | `#FFC46B` / `#B9D849` | Peringatan / status berhasil |

### 2.3 Kaca (glass) — Backdrop Kyant0/AndroidLiquidGlass 2.0.2

Semua kaca Liquid Glass memakai library resmi **Kyant0/AndroidLiquidGlass ("Backdrop") 2.0.2** (Apache-2.0) yang di-vendor di `core/designsystem/.../com/kyant/backdrop/` + **Kyant0/Shapes 1.2.1** (`com.kyant.shapes/`). Komponen `FarFajrGlassSurface` (`LensGlass.kt`) selalu memanggil `Modifier.drawBackdrop` dengan resep Kyant0 (`FarFajrGlassRecipe`):

| Resep | Efek Kyant0 | Dipakai oleh |
|---|---|---|
| `Bar` | vibrancy + blur 8 dp + lensa 24/24 dp | pill bottom nav + tombol Cari, tab kaca melayang Sholawat Lengkap, bar kontrol Reader |
| `Control` | vibrancy + blur 2 dp + lensa 12/24 dp | tombol bulat/pil kaca, tombol utama/tonal/teks, badge hero |
| `Panel` | vibrancy + blur 12 dp + lensa 18/28 dp | popover kaca, kartu Prayer Tracker |

- **Chromatic aberration** (`chromaticAberration = fx.chromatic`) diterapkan seragam di semua lensa (termasuk kapsul aktif bottom nav, popover, toggle/slider) sehingga saklar "Distorsi kromatik" berlaku global.
- **Semua flag Performa** (`LocalFarFajrEffects`: `blur`, `lens`, `chromatic`, `highlight`, `rich`) difilter di `FarFajrGlassSurface`, `BottomNav`, popover, toggle, dan slider: `rich = false` (Kualitas render Hemat) melewati `vibrancy()` serta seluruh bayangan kaca (`Shadow`/`InnerShadow`); `highlight = false` mematikan `Highlight` + `InteractiveHighlight` + deformasi tekan.
- **Sumber latar:** `LocalFarFajrPageMirror` (`rememberLayerBackdrop` + `Modifier.farFajrMirrorSource`) untuk elemen kaca yang melayang di atas konten (bottom nav, tab kaca Sholawat Lengkap, kontrol bawah Reader, popover, tombol back melayang Pengaturan, badge/tracker hero memakai mirror lokal `cardBackdrop`). Bila tidak ada mirror (kaca di dalam subtree mirror source, top bar di atas kanvas, bottom sheet, dialog), `rememberGlassBackdrop` memakai **CanvasBackdrop Kyant0** berwarna `LocalFarFajrGlassFallback` / `colors.canvas` / `colors.surface` sehingga `drawBackdrop` tetap berjalan dengan blur, lensa, kromatik, highlight, dan shadow tanpa self-inclusion.
- **Bayangan kaca:** `Shadow.Default` Kyant0 hanya untuk resep `Bar` (pill tab bawah, bar kontrol mengambang, tombol Cari) dan `Panel` (popover, kartu tracker), serta badge hero; resep `Control` (tombol bulat/kembali/pil/utama/sekunder) **tanpa drop shadow** agar tepi tombol tidak terlihat kotor — tetap memakai `Highlight`, lensa, blur, dan kilau interaktif.
- **Tanpa `Modifier.border`**; rim kaca digambar oleh `Highlight`/`drawOutline` di dalam bentuk `FarFajrShapes` (sudut kontinu Kyant0/Shapes).
- **Fallback API < 33:** `lens`/`Highlight` shader Kyant0 otomatis no-op di bawah Android 13; `blur` berjalan mulai Android 12 (RenderEffect).

### 2.4 Kontras terverifikasi

`#15181B` di `#F2F3F8` 16.08:1 · `#464C52` di `#FFFFFF` 8.69:1 · `#464C52` di `#F2F3F8` 7.84:1 · `#464C52` di `#E7E8EC` 7.10:1 · `#666C74` di `#FFFFFF` 5.30:1 · `#666C74` di `#F2F3F8` 4.78:1 · `#FFFFFF` di `#15181B` 17.82:1 · `#FFFFFF` di `#6F757C` 4.65:1 · `#15181B` di `#B9D849` 11.02:1 · `#15181B` di `#34C759` 8.03:1 · `#F4F6EE` di `#15181A` 16.36:1 · `#B4BAC4` di `#15181A` 9.14:1 · `#8E959F` di `#15181A` 5.90:1 · `#B9D849` di `#15181A` 11.02:1. Semua PASS.

---

## 3. Tipografi

**Plus Jakarta Sans variable** dibundel di `core/designsystem/src/main/res/font/plus_jakarta_sans_variable.ttf` (Google Fonts / tokotype, lisensi SIL OFL 1.1) dan dipakai lewat `FontVariation.weight(400/500/600/700/800)` untuk seluruh UI Latin. **Amiri** (OFL 1.1) untuk bacaan Arab dan **Scheherazade New** sebagai pilihan kedua. Skala mengikuti HIG Auvalys (`y0b.java` + `rra.h()`) dengan caption diselaraskan menjadi 13/18 agar sama dengan subtitle baris:

| Style Material | Ukuran/line | Weight | Tracking | Peran Auvalys |
|---|---|---|---|---|
| `displayLarge` | 34/41 | 800 | -0.34 sp | Hero (judul halaman: Beranda, Sholawat, Saya, Pengaturan, judul bacaan) |
| `displayMedium` | 34/41 | 700 | -0.34 sp | Display |
| `displaySmall` / `headlineLarge` | 28/34 | 400 | -0.28 sp | Headline |
| `headlineMedium` | 22/28 | 400 | -0.26 sp | Title 2 |
| `headlineSmall` / `titleLarge` | 20/25 | 700 | -0.45 sp | Top bar ("Majelis", "Buat daftar majelis"), judul kartu/sheet, judul seksi |
| `titleMedium` | 17/22 | 600 | -0.43 sp | Item (judul kartu bacaan, judul baris) |
| `titleSmall` | 15/20 | 600 | -0.23 sp | Item kecil, tab kategori |
| `bodyLarge` | 17/22 | 400 | -0.43 sp | Judul baris pengaturan, isi field, teks tombol hero |
| `bodyMedium` | 15/20 | 500 | -0.23 sp | Subtitle baris, deskripsi kartu, pesan dialog |
| `bodySmall` | 13/18 | 500 | -0.12 sp | Metadata, catatan, subtitle baris |
| `labelLarge` | 15/20 | 600 | -0.23 sp | Tombol, header seksi |
| `labelMedium` | 13/18 | 600 | -0.08 sp | Eyebrow/overline, label segmented, tab bar bawah kecil |
| `labelSmall` | 11/13 | 600 | +0.06 sp | Label bottom bar (sama dengan `zc0.c`), badge |

Amiri: bacaan 22–48 sp (line-height 1.72x), judul Arab kartu 20/30 sp, judul Arab reader 26/42 sp.

---

## 4. Spacing, radius, elevasi

- **Margin layar 16 dp** dan **padding kartu 16 dp** (terukur 42 px @2.625x di screenshot Auvalys). Skala: 4, 8, 12, 16, 20, 24, 32, 48 dp. Ruang bawah konten tab 116 dp. Target sentuh minimum 48 dp.
- **Radius:** `xs` 8, `sm` 10, `md` 12, `lg` 16, `xl` 20, `card` 12 (kartu kecil/nested), `sheet` 28, `dialog` 28, `pill` 999. **Default `FarFajrCard` = `Lg` (16 dp)** untuk kartu halaman; `Card` (12 dp) hanya untuk kartu kecil/nested.
- **Bentuk sudut (Kyant0/Shapes 1.2.1, Apache-2.0):** semua bentuk dibuat lewat token `FarFajrShapes` di `:core:designsystem` — `RoundedRectangle(radius)`, `UnevenRoundedRectangle` untuk sheet, dan `Capsule()` untuk pil/lingkaran, semuanya `RoundedCornerStyle.Continuous` (kurva G2, bukan busur lingkaran biasa). Sumber `com.kyant.shapes` di-vendor in-tree (pola yang sama dengan Backdrop) agar kompatibel dengan Kotlin 2.2 / Compose BOM proyek. `Lens.kt` dan `HighlightStyle.kt` menerima `RoundedRectangularShape` supaya refraksi & highlight kaca mengikuti radius yang sama; popover morphing, grafik batang Performa, lencana Ka'bah, dan siluet masjid memakai outline kontinu yang sama. Jangan menambah `RoundedCornerShape`/`CircleShape` baru di komponen UI.
- **Elevasi:** kartu nyaris datar (2 dp, alpha 0.05), kaca 10 dp, dialog 20 dp.

---

## 5. Komponen (`:core:designsystem/components`)

| Komponen | Wujud | Detail Auvalys yang diikuti |
|---|---|---|
| `FarFajrCard` | Putih/flat radius 16 (`Lg`), padding 16, gap 12; `shape = FarFajrShapes.Card` (12) untuk nested | Tanpa border; tekan = scale 0.985 + ripple + getar |
| `FarFajrGroupCard` | Kartu grup tanpa padding dalam untuk daftar baris (Pengaturan dll) | Divider inset 60 dp, baris 56 dp |
| `FarFajrScaffold` / `FarFajrLazyScaffold` | Kerangka halaman: kanvas, inset status bar, top bar opsional, margin 16, gap 16, inset bawah, `bottomBar` opsional | Varian `Column` scroll & `LazyColumn`; `bottomBar` memindahkan inset navigation bar ke bar bawah (Kumpulan Editor/Detail); layar tab pakai `BottomNavSpace` |
| `FarFajrIconTile` | Skala resmi `FarFajrIconTileSize`: Small 32 (ikon 18), Medium 40 (20), Large 48 (24), Hero 60 (28); radius 8/8/12/16; `brush` opsional untuk gradien | Abu `#6F757C` + ikon putih; `FarFajrIconCircle` memakai ikon yang sama |
| `FarFajrFilterChip` | Pill visual 36 dp di area sentuh 48 dp, label 13 sp, state terpilih (primary/onPrimary), ikon opsional beranimasi | Ripple + press scale + getar; menggantikan pill jenis bacaan, target tasbih, tag aktif, reset |
| `FarFajrPrimaryButton` | Pill tinggi 52 dp, ink/putih | Press scale 0.97 + getar |
| `FarFajrTonalButton` | Pill tinggi ≥48 dp, `#E7E8EC` | Press scale + getar |
| `FarFajrGlassCircleButton` | Target 48 dp, lingkaran visual 42 dp, rim kaca | Press scale 0.92, getar |
| `FarFajrGlassPillButton` | Target 48 dp, pill visual 42 dp, rim kaca | Ikon 18 dp + label 15 sp |
| `FarFajrGlassBottomNav` | Row 64 dp, jarak 4 dp: pill kaca `weight(1f)` padding 4 dp + tab pill aktif + tombol Cari bulat 64 dp | Struktur `zc0.a`: ikon tab `house`/`library`/`user` (Lucide/Moving Icons) outline↔filled, pil aktif per-tab (bukan indikator geser), latar pil animasi 220 ms, ikon 24 dp, label 11 sp, gap 2 dp, cincin 2 dp pada Cari aktif; Kyant0 Backdrop resep `Bar`; tanpa animasi tab tetap kaca `Bar` statis |
| `FarFajrSwitch` (LiquidToggle) | Track 64×28 dp (`liquidTrack` → `switchOn`), knob kaca 40×24 dp, area sentuh 68×48 dp | Knob refraksi track + `DampedDragAnimation`; membesar 1,5× & lensa kromatik saat ditekan; bisa diketuk/digeser dari seluruh track |
| `FarFajrSegmentedPill` | Track 32 dp (area sentuh 44 dp), padding 2 dp, thumb putih 28 dp | Track `#DADBDB`, label 13 sp W600, pemisah tipis antar segmen tak terpilih, spring 420/0.82 |
| `FarFajrRadioDot` / `FarFajrRadioRow` | Lingkaran 22 dp + titik 8 dp; baris 56 dp latar terpilih `#E7E8EC` | Titik membesar dengan spring; tekan ripple + getar |
| `FarFajrField` | Tinggi ≥52 dp radius 12, `#E7E8EC`, label 13 sp | Tanpa border; kursor & label fokus jadi ink |
| `FarFajrSearchField` | Tinggi 44 dp, pill, `#E7E8EC`, ikon 22 dp, teks 17 sp | Placeholder `#464C52`; mendukung `FocusRequester` untuk tombol Cari bottom bar |
| `FarFajrSlider` | Track aktif ink, track pasif `#DADBDB` | Monokrom |
| `FarFajrDialog` / `Confirm` / `Info` | Radius 28, padding 24, ikon bulat 48, tombol pill penuh | Gaya "Auvalys gratis" |
| `FarFajrBottomSheet` | Radius atas 28, handle 36×4 `#DADBDB`, padding 16 | Native drag-to-dismiss Material3 |
| `FarFajrSingleChoiceSheet` | Judul 20 bold, radio row, tombol Tutup tonal | Sheet metode hisab, mode notifikasi |
| `FarFajrSubpageTopBar` | Tinggi min 56, back kaca 42 kiri, judul 20 bold tengah, slot trailing kanan | Kanonik untuk semua subhalaman (Kalender, Kiblat, Pengaturan, Kumpulan, form, dsb.) |
| `FarFajrEmptyState` | Ikon bulat 64, judul 17 W600, deskripsi 15, tombol utama | — |
| `rememberHapticTick` / `rememberHapticLongPress` | Getar halus/tegas | Dipakai semua kontrol interaktif |
| `Modifier.farFajrPressScale` | Scale spring 0.7/700 | Dipakai tombol, kartu, tab, pill, glass circle |

Dilarang: `BorderStroke`, `Modifier.border`, `OutlinedButton`, `OutlinedTextField`, `RadioButton` Material. Semua komponen memakai bentuk dari `FarFajrShapes` (Kyant0/Shapes continuous curvature), bukan `RoundedCornerShape`/`CircleShape`.

### Ikonografi

- **Satu set ikon**: `FarFajrIcons` dibangun dari [FarFajrIconSpecs.kt](../../android/core/designsystem/src/main/kotlin/id/farfajr/core/designsystem/FarFajrIconSpecs.kt) (viewport 24×24, stroke 1.8, ujung round). Tidak ada lagi path ganda/alias (`Home`, `Person`, `ChevronRightBold` dihapus).
- **Sumber**: [Moving Icons](https://www.movingicons.dev) (jis3r/icons, MIT; path Lucide + animasi) untuk ikon utama; fallback [Lucide](https://lucide.dev) (ISC) untuk ikon yang belum ada di Moving Icons (folder, list, info, cloud, cloud-sun, sunset, moon, globe, database, map-pin, ellipsis, library); tasbih memakai [IconOven](https://iconoven.com) `prayer-beads-tasbih` (MIT via Iconify).
- **Animasi**: `FarFajrAnimatedIcon(imageVector, trigger)` memutar animasi saat `trigger` berubah ke nilai non-nol (tombol menaikkan penghitung klik; tab memakai `selected`); pose diam = progress 1. Dipakai di semua tombol design system, ikon tab bottom nav, tombol Cari, check tracker, dan check tag/pilihan. Ikon dekoratif tetap dirender lewat `ImageVector` biasa.
- **Lisensi**: `licenses/MovingIcons-LICENSE.txt`, `licenses/Lucide-LICENSE.txt`, `licenses/IconOven-NOTICE.txt`, tercantum di Pengaturan → Info far-fajr → Lisensi sumber terbuka.

---

## 6. Motion & gestur

- **Tekan:** scale spring (tombol 0.97, kartu 0.985, tab nav 0.94, glass circle 0.92) + ripple default + getar `TextHandleMove`.
- **Bottom nav:** pil aktif tiap tab beranimasi warna 220 ms (bukan indikator geser), ikon outline↔filled, skala ikon spring 520/0.6, tint 180 ms; tombol Cari membuka tab Sholawat dan memfokuskan kolom pencarian.
- **Segmented:** thumb meluncur spring 420/0.82, warna teks beranimasi.
- **Switch (LiquidToggle):** DampedDragAnimation (`spring(0.82, 480)`), travel 20 dp; tekan/drag → press progress 1 (skala 1,5×, lensa kromatik); lepas → spring ke target + haptic tick.
- **Radio:** titik spring 650/0.7.
- **Tab kategori:** titik lime 5 dp membesar spring 520/0.7.
- **Drag reorder majelis:** tahan (long-press) ±500 ms → getar `LongPress`, kartu terangkat (scale 1.02, shadow 14 dp, zIndex 1), geser melewati setengah langkah baris (80 dp) memindahkan item + getar tick; tersedia aksi aksesibilitas "Naikkan/Turunkan".
- **Sheet:** drag handle / geser ke bawah untuk menutup (ModalBottomSheet).
- **Reader:** auto-scroll per frame 30 dp/dtk × kecepatan 0,5–3,0x; berhenti saat disentuh.
- **Transisi halaman (`AppTransitions.kt`):** pindah tab bawah = cross-slide horizontal ±7% + fade (masuk 260 ms, keluar 190 ms, `FastOutSlowInEasing`); bottom nav tetap diam. Overlay detail = push slide kanan ±24% + fade; overlay alat (Kalender, Kiblat, Tasbih, Reader) = fade-through scale `0.96 → 1` / `1 → 1.02` (260–300 ms). Saat overlay aktif, lapisan tab + bottom nav diblokir dari sentuhan dan dibersihkan dari aksesibilitas. Semua no-op bila efek tab dimatikan (mode Hemat).
- **Transisi internal:** subhalaman Pengaturan push/pop ringan (`SettingsTransitions.kt`), tab internal Sholawat Lengkap cross-slide + fade (`SholawatTransitions.kt`), ganti bulan/mode Kalender slide + fade mengikuti arah (`CalendarTransitions.kt`).

---

## 7. Navigasi

- 3 tab root: **Beranda, Sholawat, Saya** dalam pill kaca + tombol **Cari** bulat terpisah di kanan (mengikuti struktur `zc0.a` Auvalys).
- Subhalaman (Reader, Majelis, Editor, Pengaturan, Theme) tampil penuh dengan tombol back kaca di kiri atas; **Pengaturan** punya kolom "Cari pengaturan" yang menyaring kartu bagian secara langsung (gaya "Find a setting" Auvalys).

Detail dan bukti verifikasi: [`auvalys-ui-redesign.md`](auvalys-ui-redesign.md), [`../product/ui-redesign-status.md`](../product/ui-redesign-status.md).
