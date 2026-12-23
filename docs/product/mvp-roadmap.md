# Roadmap MVP — Diqot

**Status:** draft  
**Strategi:** vertical slice, offline-first, kualitas dulu  
**Estimasi:** indikatif untuk satu developer dengan bantuan AI; bukan deadline yang mengikat.

---

## 1. Prinsip eksekusi

1. **Satu alur selesai lebih berharga daripada banyak layar setengah jadi.**
2. **Core Rust diuji sebelum UI bergantung padanya.**
3. **Design token dipakai sejak layar pertama**, bukan ditambal di akhir.
4. **Setiap fase punya exit criteria yang bisa diuji**, bukan hanya “sudah dibuat”.
5. **Konten keagamaan tidak dirilis tanpa verifikasi.**
6. **Tidak ada backend di MVP**; semua fitur inti harus tetap berjalan offline.

---

## 2. Ringkasan fase

| Fase | Fokus | Estimasi indikatif | Hasil utama |
|---|---|---|---|
| 0 | Fondasi & proof of concept | 1–3 minggu | Repo, build, Rust↔Kotlin↔Compose terbukti, design token siap |
| 1 | MVP inti | 6–10 minggu | Beranda, waktu sholat, notifikasi, kalender, Buku Sholawat reader, kiblat, pengaturan/diagnostik |
| 2 | Fitur pendukung | 4–7 minggu | Agenda/alarm, Tasbih, Ramadan Center, audio sholawat/majelis, backup lokal |
| 3 | Widget & pendalaman | 3–5 minggu | Widget, jurnal ibadah, personalisasi lanjutan, aksesibilitas |
| 4 | Beta & rilis | 2–4 minggu | Uji perangkat, perbaikan, kebijakan privasi, rilis beta |

> Total indikatif MVP v0.1: **sekitar 9–14 minggu** jika dikerjakan serius, bisa lebih lama jika konten/audio harus dikurasi dan diverifikasi. Sesuaikan dengan waktu nyata.

---

## 3. Fase 0 — Fondasi & proof of concept

### Tujuan

Membuktikan bahwa arsitektur **Rust core + Kotlin Android + Jetpack Compose + UniFFI** dapat berjalan end-to-end sebelum menulis banyak fitur.

### Deliverables

- [ ] Kunci `applicationId`, nama tampilan, minSdk, dan target perangkat awal.
- [ ] Setujui mini-PRD, roadmap, design brief, dan design token.
- [x] Buat repo Git dan struktur project sesuai arsitektur.
- [x] Siapkan Gradle wrapper, Android Studio project, `rust-core` workspace.
- [x] Install `cargo-ndk`, tambah target Rust Android:
  - `aarch64-linux-android`
  - `armv7-linux-androideabi`
  - `x86_64-linux-android`
- [x] Buat crate `domain` + `prayer-engine` dengan tipe data dasar.
- [x] Buat `bindings` UniFFI dan tampilkan hasil perhitungan di Compose.
- [x] Implementasi satu fungsi waktu sholat sederhana untuk satu lokasi.
- [x] Buat unit test awal (validasi, urutan waktu, ihtiyati, ketinggian, Ashar, high-latitude). Golden test dengan data referensi ahli masih pending.
- [x] Implementasi Compose theme dari token (warna, typography, spacing, radius, motion).
- [x] Buat satu layar Beranda dengan data dari Rust.
- [x] Siapkan pipeline build debug dan unit test.

### Vertical slice Fase 0

```text
Lokasi (hardcoded/input manual)
  → Kotlin mengirim lat/lon/elevation/timezone
  → Rust prayer-engine menghitung jadwal
  → UniFFI mengembalikan PrayerSchedule
  → Compose menampilkan daftar waktu + countdown
  → Unit test Rust memverifikasi hasil
```

### Exit criteria

- [x] Build Android debug berhasil di perangkat/emulator ARM.
- [x] Aplikasi menampilkan jadwal sholat dari Rust, bukan data hardcoded di UI.
- [x] `cargo test` lulus untuk unit test engine (golden test resmi menyusul).
- [x] Design token dipakai di layar pertama; tidak ada hardcoded warna utama.
- [x] Tidak ada kredensial/secret di repo.
- [x] Arsitektur dan kontrak FFI didokumentasikan.

---

## 4. Fase 1 — MVP inti

### Tujuan

Menghadirkan pengalaman harian yang utuh: buka aplikasi → lihat waktu sholat → dapat adzan → baca sholawat → cek kiblat.

### 1A. Waktu sholat & lokasi

- [ ] Onboarding lokasi GPS/manual + izin pertama kali. (Lokasi GPS/manual & izin sudah tersedia di Pengaturan.)
- [x] Engine Rust: Imsak, Subuh, Terbit, Dhuha, Dzuhur/Jumat, Ashar, Maghrib, Isya.
- [x] Tiga standar waktu: waktu setempat, Istiwak, Ghurubiyah.
- [x] Metode hisab, parameter sudut, ihtiyati, koreksi ketinggian.
- [x] Format 12/24 jam.
- [x] Perhitungan ulang saat lokasi/metode/zona berubah.
- [ ] Halaman detail jadwal harian terpisah; ringkasan parameter sudah ada di Pengaturan & Beranda.
- [ ] Golden test multi-kota/tanggal fikih (golden solar reference awal sudah lulus; validasi ahli pending).

### 1B. Beranda

- [x] Jam real-time dan tanggal Masehi/Hijriyah/pasaran. (Jam real-time & Masehi/Hijriah di Beranda; rincian pasaran/weton tampil di layar Kalender.)
- [x] Kartu countdown ke sholat berikutnya.
- [x] Timeline jadwal sholat dengan penanda aktif.
- [x] Shortcut Buku Sholawat, Kalender, Kiblat, Pengaturan. (Keempatnya ada di grid shortcut Beranda; Majelis dipindah ke tab Sholawat (kini tab Majmuk).)
- [x] Empty/error state saat lokasi/izin belum siap atau perhitungan gagal.
- [ ] Animasi masuk yang halus; countdown tidak mengganggu performa.

### 1C. Notifikasi & adzan dasar

- [x] Channel notifikasi suara/getar/senyap untuk adzan & imsak (channel tarhim menyusul bersama audio).
- [x] Jadwal exact alarm dari engine (fallback `setAndAllowWhileIdle` bila izin exact belum ada).
- [x] Mode suara/getar/diam/nonaktif per waktu (default Imsak Mati, 5 waktu lain Suara).
- [ ] Suara adzan dan Subuh terpisah. (Masih placeholder alarm sistem; menunggu aset berlisensi.)
- [ ] Volume, tes suara, stop adzan. (Tes notifikasi & aksi Hentikan sudah ada; volume & stop playback audio menyusul.)
- [x] Reschedule setelah boot/time set/timezone change. (Receiver terdaftar & masuk antrean setelah reboot; verifikasi penuh di emulator tertunda karena SystemUI ANR.)
- [x] Diagnostik izin notifikasi dan exact alarm (+ status optimasi baterai).
- [ ] Uji minimal 3 perangkat/OEM.

### 1D. Kalender Islam dasar

- [x] Kalender bulanan Hijriyah/Masehi. (Mode Hijriah Umm al-Qura 1300–1600 H dan Masehi di layar Kalender; detail `phase-1d-status.md`.)
- [x] Pasaran Jawa. (Siklus 5 hari di Rust `calendar-engine`, jangkar 17 Agustus 1945 = Jumat Legi; tampil di tiap sel & detail weton.)
- [x] Hari besar/libur awal dengan sumber. (9 hari besar/peringatan Islam dengan sumber; daftar libur nasional Indonesia resmi belum ada dan mengikuti keputusan pemerintah.)
- [x] Navigasi bulan dan tombol hari ini.
- [x] Detail tanggal dan info dasar. (Tanggal Hijriah + Masehi + hari + weton + hari besar/deskripsi/sumber.)

### 1E. Buku Sholawat reader v1

- [x] Skema konten & pipeline impor. (Skema v1 + validasi Rust + dokumen `sholawat-content-pipeline.md`; paket edisi awal 8 bacaan draf.)
- [x] Katalog + pencarian. (Pencarian Latin/Arab di Rust core, chip kategori & favorit, empty state.)
- [x] Reader Arab/Latin/terjemahan. (Mode Lengkap, Arab + Latin, Arab saja; font Amiri dibundel.)
- [x] Font size, line-height, mode tampilan. (Slider 22–48 sp Arab dan 14–24 sp Latin, layar tetap menyala, preferensi tersimpan.)
- [x] Bookmark, favorit, riwayat. (DataStore lokal; teruji bertahan setelah force-stop + reinstall.)
- [x] Auto-scroll + layar penuh. (Kecepatan 0.5x–3.0x, jeda saat disentuh, layar penuh imersif dengan tombol keluar.)
- [x] Mode majelis (daftar, urutan, navigasi). (Buat/ubah/urutkan/hapus daftar, mulai, navigasi sebelumnya/berikutnya, teks lebih besar.)
- [x] Offline. (Paket konten di assets, data pengguna di DataStore, tanpa jaringan.)
- [x] Halaman sumber/atribusi. (Kartu di akhir reader + sheet sumber & atribusi di katalog.)
- [ ] Review konten sebelum rilis. (Semua bacaan edisi awal masih draf; teks lengkap Burdah, Diba, Barzanji, Simtudduror, Qasidah Mudhariyah, dan majelis lain belum dibundel sampai lolos kurasi.)

### 1F. Arah kiblat

- [x] Perhitungan bearing & jarak dari Rust. (`qibla-engine`: initial great-circle bearing 0–360° dari Utara sejati + jarak haversine ke Ka'bah 21,422487° LU, 39,826206° BT; 4 unit test + test FFI.)
- [x] Kompas real-time, derajat, indikator. (`platform:sensor` CompassProvider + `feature:qibla`: dial berputar, panah & lencana Ka'bah, angka bearing/8 arah, jarak, status putar kiri/kanan, halo saat sejajar; koreksi deklinasi magnetik via GeomagneticField.)
- [x] Haptic saat mendekati arah. (Getar halus saat masuk zona ±12° dan getar tegas saat mulai menghadap ±4°, hanya saat berpindah zona.)
- [x] Kalibrasi dan peringatan sensor. (Kartu "Akurasi kompas rendah" + panduan gerakan angka 8; pesan "Sensor kompas tidak tersedia" + fallback angka arah kiblat; catatan jauhkan dari logam/magnet.)
- [x] Offline. (Rust core + sensor perangkat; tanpa jaringan.)

### 1G. Pengaturan, izin, diagnostik, tentang

- [ ] Tema, format waktu, standar, metode, lokasi.
- [ ] Pengaturan notifikasi, imsak, tarhim.
- [ ] Pusat izin & battery optimization.
- [ ] Status GPS/sensor/notifikasi.
- [ ] Riwayat error lokal, salin/hapus.
- [ ] Tentang, versi, privasi, lisensi, metode.
- [ ] Backup lokal sederhana (opsional, bisa digeser).

### Exit criteria MVP v0.1

- [ ] Semua item “Masuk MVP” di mini-PRD berfungsi di perangkat fisik.
- [ ] Jadwal sholat lolos golden test dan review ahli.
- [ ] Notifikasi adzan teruji di minimal 3 merek perangkat.
- [ ] Buku Sholawat dapat dibaca offline, bookmark bertahan setelah restart.
- [ ] Kompas kiblat berfungsi dan punya fallback saat sensor buruk.
- [ ] Tidak ada crash kritis pada alur utama.
- [ ] Design token konsisten; tidak ada layar yang memakai warna/font hardcoded berbeda.
- [ ] Konten sholawat yang dirilis sudah diverifikasi dan ber-atribusi.
- [ ] Privasi & lisensi tersedia.

---

## 5. Fase 2 — Fitur pendukung

### Tujuan

Menambah kedalaman produk setelah alur inti stabil.

- [ ] **Agenda & Alarm:** tambah/edit/hapus, tanggal Masehi/Hijriyah, pengingat, pengulangan, snooze, label, volume/getar.
- [x] **Tasbih Digital:** counter, target 33/99/100/custom, haptic, riwayat, reset/undo, layar penuh. (Selesai 22 Des 2026: `core:tasbih` + `feature:tasbih`, pintasan Beranda, pilihan dzikir preset/kustom, DataStore `diqot_tasbih`, ikut cadangan lokal; detail `tasbih-status.md`.)
- [ ] **Ramadan Center:** imsakiyah, hitung mundur sahur/berbuka, pengingat, catatan puasa, target Ramadan, beranda Ramadan otomatis.
- [ ] **Audio sholawat/majelis:** pemutar audio, daftar bacaan + audio, kontrol background, Media3; hanya setelah lisensi jelas.
- [ ] **Backup/restore lokal:** ekspor/impor JSON, validasi versi, hapus data.
- [ ] **Peningkatan notifikasi:** jadwal per waktu, interval pengingat, opsi suara lebih lengkap, status bar.

### Exit criteria

- [ ] Agenda/alarm tidak mengganggu alarm adzan.
- [x] Tasbih menyimpan hitungan dengan aman. (DataStore `diqot_tasbih` + sanitasi codec; terverifikasi di HP fisik: hitungan bertahan setelah `force-stop` lalu buka lagi; ikut cadangan lokal.)
- [ ] Ramadan Center hanya muncul relevan dan bisa dimatikan.
- [ ] Audio berjalan stabil di background (jika tersedia).
- [ ] Backup/restore tidak merusak data pengguna.

---

## 6. Fase 3 — Widget & pendalaman

- [x] Widget jadwal sholat. (RemoteViews 4×2: waktu berikutnya, chronometer hitung mundur, progres, 5 waktu hari ini, tanggal Hijriah, lokasi; refresh alarm di waktu sholat berikutnya; detail `widget-prayer-status.md`.)
- [ ] Widget jam dan kalender.
- [ ] Preview/kustomisasi widget dasar.
- [ ] Jurnal/aktivitas ibadah pribadi (opsional, privat).
- [ ] Personalisasi lanjutan: font, tema, ikon peluncur, tampilan beranda.
- [ ] Mode lansia/aksesibilitas: teks besar, kontras tinggi, target sentuh.
- [ ] Mode hemat daya untuk layar kunci/always-on (jika relevan).
- [ ] Peningkatan diagnostik per OEM.
- [ ] Audit performa & ukuran aplikasi.

### Exit criteria

- [ ] Widget memperbarui waktu berikutnya dengan benar.
- [ ] Tidak ada kebocoran memori pada widget/service.
- [ ] Semua fitur opsional dapat dimatikan.
- [ ] Audit aksesibilitas dasar lulus.

---

## 7. Fase 4 — Beta & rilis

- [ ] Matriks uji perangkat: Samsung, Xiaomi/Redmi, Oppo/Realme, vivo, Pixel/Android stock.
- [ ] Uji alarm saat layar mati, battery saver, Doze, reboot, perubahan zona waktu.
- [ ] Uji lokasi GPS mati, izin ditolak, lokasi manual.
- [ ] Uji teks Arab ukuran besar dan screen reader.
- [ ] Uji konten sholawat lengkap, pencarian, bookmark, mode majelis.
- [ ] Audit keamanan dasar: tidak ada secret, backup aman, file export.
- [ ] Kebijakan privasi, ketentuan, atribusi lisensi.
- [ ] Halaman “Tentang” dan metode hisab.
- [ ] Beta internal → beta terbatas → perbaikan → rilis.
- [ ] Siapkan aset store: ikon, screenshot, deskripsi, kategori.
- [ ] Tentukan mekanisme update (Play Store dahulu; self-update tidak untuk MVP).

### Exit criteria

- [ ] Tidak ada bug blocker/critical.
- [ ] Crash-free beta memenuhi target.
- [ ] Umpan balik pengguna awal dikategorikan dan diprioritaskan.
- [ ] Rilis dapat diulang dari repo bersih.

---

## 8. Urutan vertical slice yang disarankan

Jangan mengerjakan semua modul paralel. Urutan yang paling mengurangi risiko:

1. **Prayer engine + golden test** (Rust) — fondasi akurasi.
2. **FFI + Beranda mock** — buktikan integrasi.
3. **Lokasi + pengaturan waktu sholat** — data nyata.
4. **Notifikasi/alarm** — fitur yang paling rawan di Android.
5. **Buku Sholawat reader** — diferensiasi produk.
6. **Kalender + kiblat** — melengkapi ibadah harian.
7. **Diagnostik + pengaturan + tentang** — kesiapan rilis.
8. **Agenda/Tasbih/Ramadan/Widget** — setelah inti stabil.

Setiap slice harus menghasilkan build yang bisa dicoba, bukan hanya kode di branch.

---

## 9. Workstream paralel yang aman

| Workstream | Bisa paralel dengan | Catatan |
|---|---|---|
| Konten Buku Sholawat | Coding reader | Riset sumber, lisensi, verifikasi; jangan menunggu coding selesai. |
| Design system | Coding core | Token dan komponen dasar bisa disiapkan sambil engine diuji. |
| Golden test data | Coding UI | Kumpulkan data referensi multi-kota/tanggal lebih awal. |
| Uji perangkat | Coding fitur notifikasi | Siapkan perangkat/OEM sejak Fase 1. |
| Privacy/lisensi | Coding | Jangan menunda dokumen hukum sampai akhir. |

---

## 10. Checklist milestone

### M0 — Fondasi terbukti

- [ ] Repo + build + FFI + Compose + Rust prayer engine + token.

### M1 — Jadwal sholat dapat dipercaya

- [ ] Engine lolos golden test; halaman jadwal + countdown; pengaturan parameter.

### M2 — Adzan andal

- [ ] Exact alarm, notifikasi, reschedule, diagnostik, uji OEM.

### M3 — Konten sholawat siap

- [ ] Katalog, reader, mode majelis, bookmark, verifikasi konten. (Reader & mode majelis selesai untuk edisi awal draf; verifikasi konten dan teks lengkap karya besar masih tertunda.)

### M4 — Ibadah harian lengkap

- [ ] Kalender, kiblat, pengaturan, izin, tentang, backup lokal.

### M5 — MVP release candidate

- [ ] Semua acceptance criteria, audit aksesibilitas, privasi, performa, beta.

---

## 11. Definisi “selesai” untuk setiap fitur

Sebuah fitur dianggap selesai hanya jika:

1. Perilaku normal, error, empty, dan loading state ada.
2. Ada test/logika yang bisa diverifikasi (unit/golden/UI).
3. Tidak ada hardcoded warna/font/teks yang seharusnya dari token/resource.
4. Aksesibilitas dasar: label screen reader, target sentuh, kontras.
5. Tidak menambah izin yang tidak perlu.
6. Dokumentasi singkat/perubahan dicatat.
7. Berjalan offline (jika fitur inti).
8. Diuji di minimal satu perangkat fisik dan satu emulator.

---

## 12. Setelah MVP

Kandidat pengembangan berikutnya, tanpa masuk komitmen MVP:

- Sinkronisasi cloud/backup akun (opsional).
- Google Calendar untuk agenda.
- Widget lebih kaya dan tema peluncur.
- Mode lansia penuh dan konten audio majelis.
- Tools falak lanjutan untuk pengguna yang membutuhkan, dengan mode ahli terpisah.
- Al-Qur'an/tafsir **hanya setelah** ada pembimbing dan proses verifikasi yang memadai.
- iOS/desktop jika ada kebutuhan nyata; Compose Multiplatform dapat dipertimbangkan saat itu.

---

## 13. Risiko jadwal

- **Konten & lisensi** bisa lebih lama dari coding; mulai riset sekarang.
- **Notifikasi OEM** bisa memakan waktu uji; jangan menganggap exact alarm selalu berhasil.
- **Validasi ahli** membutuhkan waktu; jangan merilis klaim akurasi sebelum selesai.
- **Rust–Kotlin FFI** menambah kompleksitas build; selesaikan di Fase 0, jangan di tengah fitur.
- **Scope creep** adalah risiko terbesar; MVP v0.1 harus dijaga.
