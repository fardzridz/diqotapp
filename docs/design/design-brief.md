# Design Brief — far-fajr

**Konsep:** **Monochrome Dawn** — kanvas hitam-putih yang tenang, dengan `#B9D849` sebagai cahaya fajar.  
**Versi:** 0.1  
**Referensi kualitas:** Auvalys (kehalusan motion, kebersihan layout, konsistensi komponen) — **bukan untuk ditiru layout atau asetnya**.  
**Status:** draft untuk direview.

---

## 1. Ringkasan visual

far-fajr harus terasa seperti aplikasi ibadah yang **tenang, presisi, hangat, dan modern** — bukan template aplikasi Islami yang penuh ornamen. Kanvas utama monokrom (near-black dan off-white), tipografi tegas, ruang lega, garis tipis, dan satu aksen lime `#B9D849` yang muncul sebagai tanda “waktu ibadah” atau “fajar”.

Kata kunci:

> **clean · calm · precise · editorial · softly alive**

---

## 2. Karakter merek

### Atribut

- **Tenang:** tidak ada warna neon berlebihan, tidak ada informasi bertumpuk.
- **Terpercaya:** angka jadwal besar dan jelas, metode/sumber mudah ditemukan.
- **Presisi:** grid konsisten, angka tabular, ikon sejajar, transisi tidak goyang.
- **Hangat & inklusif:** bahasa sederhana, kontras baik, ramah lansia.
- **Hidup:** animasi kecil yang halus membuat aplikasi terasa responsif, bukan kaku.

### Anti-goal

- Bukan clone Auvalys; jangan menyalin komponen, ikon, atau layout khasnya.
- Bukan nuansa “ramadan template” dengan pola geometris ramai di semua layar.
- Bukan glassmorphism di semua tempat; efek kaca hanya untuk lapisan overlay tertentu.
- Bukan animasi berlebihan yang membuat lambat atau mual.
- Bukan gamifikasi, iklan, badge yang memaksa, atau notifikasi yang menakut-nakuti.

---

## 3. Warna

### 3.1 Palet inti

| Token | Light | Dark | Pemakaian |
|---|---|---|---|
| `bg.canvas` | `#F7F8F4` | `#0B0D0A` | Latar utama aplikasi |
| `bg.surface` | `#FFFFFF` | `#12140F` | Kartu, panel, bottom sheet |
| `bg.surfaceElevated` | `#FFFFFF` | `#191C15` | Sheet/dialog di atas surface |
| `bg.inset` | `#EEF0E8` | `#0F120D` | Area input, track, inset |
| `text.primary` | `#111310` | `#F4F6EE` | Judul, angka utama |
| `text.secondary` | `#5E6258` | `#A7ADA0` | Deskripsi, label sekunder |
| `text.tertiary` | `#6B7163` | `#8B9284` | Metadata non-kritis |
| `border.subtle` | `#E3E6DB` | `#282C24` | Garis kartu, divider |
| `border.strong` | `#CFD4C4` | `#3A4034` | Fokus/outline |
| `brand.accent` | `#B9D849` | `#B9D849` | Tombol utama, indikator aktif, ikon aksen |
| `brand.accentPressed` | `#A6C43A` | `#A6C43A` | State pressed accent |
| `brand.accentSoft` | `#EDF6C9` | `#202817` | Latar chip/tint lembut |
| `brand.onAccent` | `#111111` | `#111111` | Teks/ikon di atas accent |
| `brand.accentTextLight` | `#4F6400` | — | Teks aksen di latar terang |
| `semantic.error` | `#B83A32` | `#FF8A80` | Error, hapus |
| `semantic.warning` | `#8A5600` | `#FFC46B` | Peringatan |
| `semantic.success` | `#4F6400` | `#B9D849` | Sukses (di light gunakan versi gelap) |

### 3.2 Aturan kontras (wajib)

- `#B9D849` di atas `#111111`: **±11,7:1** → aman untuk teks/ikon hitam di tombol lime.
- `#B9D849` di atas `#FFFFFF`: **±1,6:1** → **tidak boleh** untuk teks kecil atau ikon tipis di latar putih.
- Di light theme, teks berwarna aksen memakai `#4F6400` (≈6,7:1 di atas putih).
- Di dark theme, accent boleh menjadi teks/ikon di atas near-black.
- Jangan menggunakan warna sebagai satu-satunya penanda status; selalu ada ikon/bentuk/teks.

### 3.3 Pemakaian accent

Accent adalah **tanda fokus**, bukan latar umum:

- tombol utama (1 per layar);
- pill waktu sholat aktif;
- progress bar/ring;
- indikator tab bawah;
- ikon kecil pada kartu tertentu;
- aksen tipis di garis atau badge.

Sekitar **5–10% area layar**; sisanya monokrom.

---

## 4. Tipografi

### 4.1 Font

| Peran | Font | Alasan |
|---|---|---|
| Latin UI & heading | **Plus Jakarta Sans** | Modern, bersih, ramah, buatan Indonesia; weight 400–800 |
| Latin angka countdown | Plus Jakarta Sans dengan `fontFeatureSettings = "tnum"` | Angka tabular agar tidak bergeser |
| Arab bacaan sholawat | **Amiri** | Elegan, nyaman untuk teks religius; line-height besar |
| Arab UI/fallback | **Noto Naskh Arabic** | Terbaca jelas di ukuran kecil; fallback yang aman |

Semua font memakai lisensi terbuka (OFL) dan di-bundle sebagai resource aplikasi; jangan mengandalkan font sistem untuk tampilan utama. Nama font final dicek lisensinya sebelum rilis.

### 4.2 Skala tipe (permukaan 360dp+)

| Token | Ukuran / line-height | Weight | Pemakaian |
|---|---|---|---|
| `display.xl` | 44 / 48 sp | 700 | Angka utama / hero |
| `display.lg` | 36 / 42 sp | 700 | Countdown utama |
| `heading.xl` | 28 / 34 sp | 700 | Judul layar |
| `heading.lg` | 22 / 28 sp | 700 | Judul seksi |
| `heading.md` | 18 / 24 sp | 600 | Judul kartu |
| `body.lg` | 16 / 24 sp | 400 | Isi utama |
| `body.md` | 14 / 20 sp | 400 | Isi sekunder |
| `label.lg` | 14 / 18 sp | 600 | Tombol, tab |
| `label.md` | 12 / 16 sp | 600 | Chip, caption tebal |
| `caption` | 12 / 16 sp | 500 | Metadata |
| `arabic.reading` | 28 / 48 sp (dapat diatur 22–48) | 400 | Buku Sholawat |
| `arabic.ui` | 18 / 32 sp | 400 | Label Arab pendek |

Aturan:

- Heading memakai letter-spacing sedikit negatif (-0.01 s.d. -0.02 em); body normal.
- Jangan memakai huruf kapital semua untuk kalimat panjang.
- Teks Arab selalu RTL; jangan memotong kata Arab dengan ellipsis di tengah paragraf; izinkan wrap.
- Ukuran teks mengikuti font scale Android; layout harus tetap aman hingga 200%.

---

## 5. Ikonografi

- **Dasar:** Material Symbols Rounded (weight 400/500) untuk ikon umum.
- **Ikon khas far-fajr:** set ikon garis custom 24×24, stroke 1,75–2 dp, ujung rounded:
  - masjid, bulan sabit + bintang, kitab, tasbih, kiblat/Ka'bah, sajadah, lampu fajar, jam sholat.
- Semua ikon berada di grid 24 dp; ukuran UI 20/24/28 dp.
- Ikon dalam tombol accent berwarna `onAccent`; ikon biasa memakai `text.primary`/`secondary`.
- Jangan mencampur gaya filled dan outline dalam satu kelompok.

---

## 6. Layout, spacing, radius, elevasi

### 6.1 Grid & spacing

- Grid dasar 4 dp; spacing utama memakai kelipatan 4/8:
  - `2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64`.
- Margin layar: **20 dp** (ponsel standar), 24 dp untuk layar lebar.
- Jarak antar kartu: **12–16 dp**.
- Padding dalam kartu: **20 dp** (18–20 dp).
- Jangan menaruh lebih dari 2 aksi utama dalam satu layar.

### 6.2 Radius

| Token | Nilai | Pemakaian |
|---|---|---|
| `radius.xs` | 8 dp | Badge kecil, inner item |
| `radius.sm` | 12 dp | Input, tombol kecil |
| `radius.md` | 16 dp | Tombol utama, item list |
| `radius.lg` | 20 dp | Kartu |
| `radius.xl` | 28 dp | Bottom sheet, kartu hero |
| `radius.pill` | 999 dp | Chip, nav indicator, tombol bulat |

### 6.3 Elevasi & garis

- Hindari drop shadow berat. Prioritaskan **surface + border 1 dp**.
- Level elevasi:
  - `0`: canvas
  - `1`: surface + border subtle
  - `2`: sheet/dialog dengan scrim
  - `3`: overlay khusus (mis. kompas/kaca) — boleh blur halus
- Glass/blur hanya pada bottom sheet/floating control tertentu; jangan dipakai di seluruh kartu.

---

## 7. Komponen dasar

### 7.1 Tombol

| Jenis | Tampilan | Catatan |
|---|---|---|
| Primary | Fill `brand.accent`, teks/ikon `onAccent`, tinggi 52 dp, radius 16 | Maksimal satu per area utama |
| Secondary | Transparan, border `border.strong`, teks `text.primary` | Aksi pendamping |
| Ghost / Text | Tanpa fill, teks accent/primary | Aksi tersier, toolbar |
| Destructive | Teks/ikon `semantic.error` | Hapus data |
| Icon button | 44–48 dp target sentuh | Toolbar, kontrol pemutar |

State: default, pressed (scale 0.97 + warna pressed), disabled (opacity 0.38), loading (spinner menggantikan ikon).

### 7.2 Kartu

- Radius 20 dp, padding 20 dp, border 1 dp, surface.
- Kartu hero Beranda boleh memakai latar near-black di light theme (kontras tinggi) dengan aksen lime pada countdown.
- Jangan menumpuk kartu dengan bayangan; gunakan jarak dan border.

### 7.3 Chip & pill

- Tinggi 32–36 dp, radius pill, padding horizontal 12–14 dp.
- Terpilih: fill accent, teks hitam.
- Tidak terpilih: transparan + border subtle.

### 7.4 Navigasi bawah

- 4 item maksimal: **Beranda, Sholat, Sholawat, Lainnya** (atau **Kalender** bila lebih berguna; diuji lewat usability).
- Latar surface + border atas tipis.
- Indikator aktif: pill accent di belakang ikon atau garis kecil; label tetap terbaca.
- Animasi indikator memakai spring; ikon berganti state dengan fade/scale halus.

### 7.5 Input & pencarian

- Tinggi 56 dp, radius 16 dp, latar `bg.inset`, border fokus accent.
- Label mengambang atau label di atas; pesan error jelas di bawah field.
- Pencarian sholawat: ikon kaca pembesar, tombol hapus, hasil kosong yang ramah.

### 7.6 Countdown & timeline sholat

- Countdown: angka besar `display.lg`/`display.xl`, label kecil “menuju Maghrib”.
- Timeline vertikal: nama waktu di kiri, jam di kanan, status aktif memakai pill/garis accent.
- Waktu yang sudah lewat lebih redup; waktu berikutnya paling kontras.
- Format 12/24 jam konsisten di seluruh layar.

### 7.7 Reader Buku Sholawat

- Mode baca terasa seperti kertas: latar off-white di light, near-black di dark.
- Toolbar minimal: kembali, judul, bookmark, ukuran font, menu lainnya.
- Teks Arab di kanan/tengah sesuai preferensi; Latin dan terjemahan di bawah dengan pemisah halus.
- Auto-scroll menggunakan kecepatan yang dapat diatur dan dapat dijeda dengan sentuhan.
- Mode majelis: teks lebih besar, kontrol sebelumnya/berikutnya besar dan jelas, daftar bacaan dapat diakses cepat.

### 7.8 Dialog & bottom sheet

- Radius atas 28 dp; drag handle tipis.
- Scrim gelap 40–50%.
- Aksi utama di kanan/bawah; hindari lebih dari 2 tombol utama.

### 7.9 State khusus

- **Empty:** ikon garis sederhana, judul singkat, satu kalimat penjelasan, satu aksi bila perlu.
- **Error:** bahasa manusiawi, tombol “Coba lagi”, detail teknis tersembunyi.
- **Loading:** skeleton halus atau spinner tipis; tidak menutup seluruh layar tanpa alasan.
- **Offline:** banner tipis “Mode offline” yang tidak mengganggu.

---

## 8. Motion & interaksi

### 8.1 Token motion

| Token | Durasi | Penggunaan |
|---|---|---|
| `motion.instant` | 80 ms | Ripple/feedback sangat cepat |
| `motion.fast` | 160 ms | Tekan tombol, fade ikon |
| `motion.base` | 220 ms | Chip, tab, expand ringan |
| `motion.medium` | 300 ms | Kartu muncul, ganti konten |
| `motion.slow` | 420 ms | Transisi halaman, sheet |
| `motion.hero` | 520 ms | Shared element/artwork |

Easing standar: `cubic-bezier(0.2, 0.0, 0.0, 1.0)` (emphasized decelerate).  
Spring: `dampingRatio = 0.85`, `stiffness = 500` untuk interaksi; `dampingRatio = 0.9`, `stiffness = 380` untuk elemen besar.

### 8.2 Pola animasi

- **Press:** scale 0.97, durasi 120–160 ms, kembali dengan spring.
- **Bottom nav:** indikator meluncur dengan spring; ikon fade/scale.
- **List entrance:** stagger 30–50 ms, fade + translateY 8–12 dp; maksimal 6 item pertama, sisanya langsung.
- **Countdown:** digit berubah dengan fade/slide kecil; hindari animasi flip yang berat.
- **Shared element:** kartu sholat → detail; cover sholawat → reader.
- **Sheet:** slide + fade; scrim fade.
- **Success:** centang/ring scale-in halus + haptic light.
- **Haptic:** pilihan tab/chip (light), konfirmasi (light), target tasbih tercapai (medium), error (jangan getar berlebihan).

### 8.3 Batasan

- Hormati pengaturan **Reduce Motion** Android.
- Animasi hanya `alpha`, `translation`, `scale`, `rotation` bila memungkinkan; hindari layout reflow tiap frame.
- Tidak ada animasi infinite di layar utama kecuali progress/kompas.
- Durasi total transisi halaman tidak lebih dari 500 ms.
- Uji pada perangkat mid-range; jika drop frame, sederhanakan.

---

## 9. Arah layar utama

### 9.1 Splash

- Latar near-black; logo far-fajr minimal (crescent/dawn mark).
- Gradien lime sangat tipis di horizon bawah, bergerak pelan saat masuk.
- Tanpa loading spinner lama; transisi ke Beranda setelah data siap.

### 9.2 Beranda

1. Top bar: lokasi + tombol ganti lokasi; tanggal Masehi/Hijriyah/pasaran.
2. Hero card near-black (light theme) atau surface (dark): countdown besar ke sholat berikutnya, nama waktu, aksen lime.
3. Timeline sholat hari ini: 5–8 baris, waktu aktif di-highlight.
4. Shortcut horizontal: Buku Sholawat, Kalender, Kiblat, Tasbih (jika sudah ada).
5. Kartu “Lanjut membaca” untuk sholawat terakhir.
6. Ruang lega di bawah; hindari terlalu banyak kartu.

### 9.3 Buku Sholawat — katalog

- Header editorial: “Buku Sholawat” + pencarian.
- Chip kategori: Semua, Maulid, Qasidah, Majelis, Harian, Favorit.
- Kartu/list item: judul, kategori, ringkasan, penanda favorit.
- Aksen lime untuk progress baca atau item terakhir dibaca.

### 9.4 Buku Sholawat — reader

- Fokus utama teks; toolbar minimal.
- Kontrol mengambang untuk bookmark/font/mode.
- Slider atau tombol kecepatan auto-scroll.
- Mode majelis: header daftar bacaan, teks besar, tombol prev/next.

### 9.5 Arah Kiblat

- Latar near-black; lingkaran kompas tipis; jarum/arc lime.
- Derajat dan jarak besar dan jelas.
- Saat mendekati kiblat: arc penuh + haptic + label “Sudah menghadap kiblat”.
- Tombol kalibrasi/panduan di bawah.

### 9.6 Kalender

- Header bulan Hijriyah + Masehi; navigasi bulan.
- Grid tanggal bersih; hari besar ditandai titik/aksen, hari ini outline lime.
- Detail tanggal muncul di bottom sheet.

### 9.7 Pengaturan

- Daftar seksi dengan ikon garis; tidak terlalu padat.
- Item berbahaya (reset/hapus) dipisah di bawah dengan warna error.

---

## 10. Suara & copywriting

- Nada: tenang, sopan, langsung, tidak menakut-nakuti.
- Gunakan “kamu” atau sapaan netral; konsisten di seluruh aplikasi.
- Contoh:
  - “Lokasi belum aktif. Aktifkan GPS atau pilih lokasi manual.”
  - “Izin notifikasi diperlukan agar adzan bisa berbunyi.”
  - “Belum ada bacaan favorit. Tekan ikon bintang saat membaca.”
- Hindari kata teknis di UI utama (“fail”, “exception”, “null”); taruh detail di diagnostik.
- Selalu tampilkan satuan dan konteks: “WIB”, “Waktu Istiwak”, “Koreksi +2 menit”.

---

## 11. Aksesibilitas

- Kontras teks memenuhi WCAG AA (≥4,5:1 untuk teks normal; ≥3:1 untuk teks besar/ikon penting).
- Target sentuh ≥48 dp; jarak antar target ≥8 dp.
- Semua ikon penting memiliki `contentDescription`.
- Font scale hingga 200% tidak memotong teks penting.
- State aktif tidak hanya warna: ada label/ikon/bentuk.
- Dukungan screen reader untuk countdown: jangan mengumumkan setiap detik; sediakan mode ringkas.
- Reduce motion dan haptic opsional.
- Teks Arab: ukuran & line-height cukup, tidak dipotong, dukungan RTL.

---

## 12. Referensi vs orisinalitas

**Yang diambil dari Auvalys (prinsip, bukan aset):**

- kebersihan layout dan konsistensi token;
- motion halus di komponen kecil dan besar;
- keberanian ruang kosong dan tipografi besar;
- perhatian pada state, transisi, dan micro-interaction.

**Yang harus khas far-fajr:**

- palet monokrom + lime `#B9D849` sebagai “cahaya fajar”;
- nuansa editorial-religius yang tenang;
- fokus pada waktu sholat & Buku Sholawat;
- ikon dan komponen buatan sendiri;
- tanpa menyalin layout, gambar, font, atau aset Auvalys/Digital Falak.

---

## 13. Checklist desain sebelum fitur dianggap selesai

- [ ] Warna/font/spacing memakai token, bukan hardcoded.
- [ ] Ada state loading, empty, error, offline (jika relevan).
- [ ] Kontras & target sentuh lulus.
- [ ] Animasi sesuai token dan tidak mengganggu reduce motion.
- [ ] Teks Indonesia dan Arab rapi di font scale besar.
- [ ] Tidak lebih dari satu tombol primary yang bersaing.
- [ ] Tampilan light & dark sama-sama enak dibaca.
- [ ] Tidak ada elemen yang terasa “template” atau menyalin aplikasi lain.
