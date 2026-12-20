# Mini-PRD — far-fajr

**Versi dokumen:** 0.1  
**Status:** draft untuk direview  
**Nama produk:** far-fajr (nama kerja)  
**Platform awal:** Android native  
**Model pengembangan:** offline-first, tanpa akun pada MVP  
**Tanggal:** 18 Desember 2026

---

## 1. Ringkasan produk

far-fajr adalah aplikasi Islami Android yang membantu pengguna menjalankan ibadah harian dengan tenang dan tepat waktu. Fokus utamanya:

1. **Waktu sholat yang akurat dan transparan** — jadwal, hitung mundur, notifikasi adzan, serta penjelasan metode perhitungan.
2. **Buku Sholawat Nusantara** — bacaan Arab, Latin, terjemahan, mode majelis, dan pengalaman membaca yang nyaman.
3. **Arah kiblat dan utilitas ibadah** — kompas kiblat, kalender Hijriyah, agenda, alarm, dan fitur pendukung lain secara bertahap.
4. **Pengalaman yang mudah untuk semua kalangan** — termasuk lansia dan pengguna yang tidak terbiasa dengan aplikasi rumit.

Aplikasi **bukan** pengganti bimbingan agama. Konten keagamaan dan perhitungan harus melalui verifikasi ahli sebelum dirilis.

---

## 2. Latar belakang & masalah

Banyak aplikasi Islami terasa:

- terlalu ramai secara visual dan membingungkan pengguna baru;
- jadwal sholatnya tidak menjelaskan metode, parameter, atau koreksi yang dipakai;
- notifikasi adzan tidak konsisten di berbagai merek ponsel;
- konten sholawat tersebar, kualitas teks/terjemahan tidak seragam, dan sulit dipakai saat majelis;
- fitur falak berat ditampilkan ke pengguna awam tanpa panduan.

far-fajr mengambil inspirasi dari **ketepatan dan kelengkapan domain Digital Falak** serta **kualitas UI/UX dan motion Auvalys**, tetapi membangun identitas, konten, dan implementasinya sendiri.

---

## 3. Target pengguna

### Persona utama

1. **Pengguna harian** — Muslim di Indonesia yang ingin jadwal sholat, adzan, dan kalender yang jelas tanpa gangguan.
2. **Jamaah majelis** — pengguna yang membaca Burdah, Diba, Barzanji, Simtudduror, atau sholawat majelis, baik sendiri maupun saat acara.
3. **Pengguna baru / lansia** — butuh teks besar, alur sederhana, dan kontrol yang jelas.
4. **Pengguna yang peduli akurasi** — ingin tahu metode hisab, parameter, dan sumber konten.

### Jobs to be done

- “Saya ingin tahu waktu sholat berikutnya dan mendapat adzan tepat waktu.”
- “Saya ingin membaca sholawat dengan teks yang nyaman, tanpa kehilangan tempat.”
- “Saya ingin tahu arah kiblat dengan cepat.”
- “Saya ingin mengatur agenda ibadah tanpa aplikasi yang terasa penuh.”
- “Saya ingin memahami dari mana angka waktu sholat ini berasal.”

---

## 4. Prinsip produk

1. **Akurasi yang dapat diaudit** — metode, parameter, koreksi, dan sumber ditampilkan; hasil dapat diuji.
2. **Tenang** — satu fokus utama per layar, animasi halus, tanpa iklan dan tanpa notifikasi yang berlebihan.
3. **Offline-first** — fungsi inti tidak bergantung pada server.
4. **Ramah semua kalangan** — teks dapat diperbesar, kontras cukup, target sentuh besar, alur pendek.
5. **Konten bertanggung jawab** — sumber dan lisensi jelas, terjemahan tidak dikarang, verifikasi ahli sebelum rilis.
6. **Bertahap** — rilis kecil yang stabil lebih penting daripada 14 modul setengah jadi.

---

## 5. Ruang lingkup & prioritas modul

### 5.1 14 modul produk

| # | Modul | Fase | MVP v0.1 | Catatan |
|---|---|---|---|---|
| 1 | Splash, Onboarding & Beranda | 1 | Ya | Jam, tanggal, lokasi, jadwal, countdown, pintasan |
| 2 | Waktu Sholat & Lokasi | 1 | Ya | Engine Rust; 3 standar waktu, metode, koreksi, format |
| 3 | Notifikasi & Adzan | 1 | Ya (dasar) | Adzan per waktu, imsak/tarhim dasar, tes, stop; kustomisasi lanjutan fase 2 |
| 4 | Kalender Islam | 1 | Ya (dasar) | Hijriyah/Masehi, pasaran, hari besar; penyesuaian lanjutan fase 2 |
| 5 | Buku Sholawat | 1 | Ya (reader) | Teks Arab/Latin/terjemahan, bookmark, favorit, riwayat, mode majelis; audio menyusul setelah lisensi jelas |
| 6 | Arah Kiblat | 1 | Ya | Kompas, derajat, getaran, kalibrasi, offline |
| 7 | Ramadan Center | 2 | Tidak | Imsakiyah, sahur/berbuka, catatan puasa, target Ramadan |
| 8 | Agenda & Alarm | 2 | Tidak | Agenda berulang, alarm, snooze, sinkronisasi opsional nanti |
| 9 | Aktivitas Ibadah Pribadi | 3 | Tidak | Checklist sholat, puasa, tilawah, jurnal; privat, tanpa peringkat |
| 10 | Tasbih Digital | 2 | Tidak | Counter, target 33/99/100/custom, haptic, riwayat |
| 11 | Widget | 3 | Tidak | Widget jadwal, jam, kalender; Glance/RemoteViews |
| 12 | Personalisasi & Pengaturan | 1 | Ya (inti) | Tema, font, format waktu, metode, notifikasi, data |
| 13 | Perizinan & Diagnostik | 1 | Ya (inti) | Lokasi, notifikasi, exact alarm, battery, sensor, error log |
| 14 | Tentang Aplikasi | 1 | Ya | Versi, sumber, lisensi, privasi, metode hisab, kontak |

### 5.2 Scope MVP v0.1

**Masuk MVP:**

- Onboarding singkat: bahasa, lokasi, izin, metode awal.
- Beranda: jam real-time, tanggal Masehi/Hijriyah, pasaran Jawa, lokasi, jadwal sholat hari ini, countdown ke waktu berikutnya.
- Waktu sholat: 3 standar (waktu setempat, Istiwak, Ghurubiyah), format 12/24 jam, metode dan koreksi, lokasi GPS/manual, jadwal harian.
- Notifikasi: adzan per waktu (on/off, suara/getar/diam), volume, test, stop; imsak dan tarhim dasar.
- Kalender: tampilan bulanan Hijriyah/Masehi, pasaran, hari besar/libur dasar, tombol hari ini.
- Buku Sholawat: katalog, pencarian judul/penggalan, reader Arab/Latin/terjemahan, ukuran font, mode tampilan, bookmark, favorit, riwayat, mode majelis (teks/auto-scroll), akses offline.
- Arah kiblat: kompas real-time, derajat, indikator tercapai, haptic, kalibrasi, jarak ke Ka'bah.
- Pengaturan, izin, diagnostik, tentang, kebijakan privasi, atribusi konten.
- Backup/restore lokal sederhana (opsional untuk MVP, boleh digeser ke v0.2).

**Tidak masuk MVP:**

- Al-Qur'an dan tafsir — ditunda 3–5 tahun atau sampai ada pembimbing yang mumpuni.
- Tools Ilmu Falak berat (hisab ijtima, gerhana, kalkulator falak lanjutan) untuk pengguna awam.
- Umroh/Haji, LED watch, integrasi Google Drive/Calendar, akun dan cloud sync.
- Widget, Ramadan Center, Tasbih, jurnal ibadah, mode sosial/leaderboard.
- iOS, desktop, web.
- Pembelian, iklan, langganan.

---

## 6. Alur pengguna utama (MVP)

### 6.1 Onboarding & lokasi

1. Pengguna membuka aplikasi.
2. Memilih bahasa (default Indonesia) dan menyetujui ringkasan privasi.
3. Memilih lokasi otomatis (GPS) atau manual.
4. Memilih metode hisab dan standar waktu awal (bisa diubah nanti).
5. Memberi izin notifikasi dan exact alarm dengan penjelasan.
6. Masuk ke Beranda; jika lokasi belum ada, tampilkan empty state yang jelas.

### 6.2 Beranda & waktu sholat

1. Beranda menampilkan waktu sekarang, tanggal, lokasi, dan countdown ke sholat berikutnya.
2. Pengguna dapat membuka detail jadwal hari ini/bulanan.
3. Pengguna dapat mengganti lokasi, standar waktu, metode, dan koreksi.
4. Setiap perubahan memicu perhitungan ulang dan penjadwalan ulang alarm.

### 6.3 Adzan & notifikasi

1. Menit/waktu sholat tiba → notifikasi tampil dan suara diputar sesuai pengaturan.
2. Pengguna dapat menghentikan adzan dari notifikasi/dialog.
3. Jika izin atau battery optimization menghalangi, aplikasi menampilkan diagnostik dan panduan perbaikan.
4. Setelah boot/perubahan waktu/zona waktu, alarm dijadwalkan ulang.

### 6.4 Buku Sholawat

1. Pengguna membuka katalog, memilih kategori (Maulid, Qasidah, Majelis, Harian).
2. Memilih bacaan → reader menampilkan Arab, Latin, dan terjemahan.
3. Pengguna mengatur ukuran font, mode tampilan, bookmark, dan favorit.
4. Mode majelis: pengguna menyusun daftar bacaan, mengatur urutan, lalu membaca dengan teks besar dan auto-scroll.
5. Riwayat terakhir dibaca tersimpan offline.

### 6.5 Arah kiblat

1. Pengguna membuka kompas; aplikasi memeriksa sensor dan lokasi.
2. Aplikasi menampilkan arah kiblat, derajat, dan jarak.
3. Saat mendekati arah kiblat, beri haptic/indikator visual.
4. Jika akurasi rendah, tampilkan panduan kalibrasi.

---

## 7. Kebutuhan fungsional MVP

### FR-01 — Onboarding & Beranda

- Menampilkan splash singkat tanpa menahan pengguna terlalu lama.
- Onboarding maksimal 4 langkah; dapat dilewati untuk pengaturan yang bisa diubah nanti.
- Beranda menampilkan: jam, tanggal Masehi, tanggal Hijriyah, pasaran Jawa, lokasi, jadwal hari ini, countdown.
- Countdown memperbarui detik tanpa mengganggu performa.
- Shortcut ke Buku Sholawat, Kalender, Kiblat, dan Pengaturan.
- Empty/error state untuk lokasi tidak tersedia, izin ditolak, dan data belum siap.

### FR-02 — Waktu sholat & lokasi

- Menghitung Imsak, Subuh, Terbit, Dhuha, Dzuhur/Jumat, Ashar, Maghrib, Isya.
- Mendukung 3 standar waktu: waktu setempat (WIB/WITA/WIT/zona internasional), Istiwak, Ghurubiyah.
- Format 12/24 jam per standar.
- Lokasi GPS dan manual (lintang, bujur, ketinggian, zona waktu).
- Metode hisab dapat dipilih; parameter sudut Subuh/Isya, ihtiyati per waktu, dan koreksi ketinggian dapat diatur.
- Menampilkan ringkasan metode/parameter yang sedang dipakai.
- Perhitungan ulang saat lokasi, metode, zona waktu, atau tanggal berubah.
- Jadwal harian; bulanan/tahunan dapat menjadi fase berikutnya.

### FR-03 — Notifikasi & adzan (dasar)

- Notifikasi per waktu sholat dengan mode suara/getar/diam/nonaktif.
- Suara adzan dan adzan Subuh dapat dipilih terpisah.
- Volume adzan dapat diatur.
- Tombol tes dan tombol berhenti.
- Notifikasi imsak dan tarhim (on/off, waktu, suara).
- Penjadwalan exact alarm; izin dan batasan OEM ditangani dengan diagnostik.
- Penjadwalan ulang setelah boot, perubahan waktu, dan perubahan zona waktu.
- Tidak menggunakan notifikasi berlebihan di luar kebutuhan ibadah.

### FR-04 — Kalender Islam (dasar)

- Tampilan bulanan Hijriyah dan Masehi.
- Tanggal hari ini, navigasi bulan, tombol “Hari ini”.
- Pasaran Jawa.
- Penanda hari besar Islam dan hari libur nasional (data awal; dapat diperbarui lewat aplikasi).
- Detail tanggal saat dipilih.
- Metode kalender dapat dipilih; penyesuaian otoritas ditampilkan sebagai catatan.
- Menambah agenda dari kalender ditunda ke fase Agenda.

### FR-05 — Buku Sholawat (reader v1)

- Katalog dengan kategori: Maulid (Diba, Barzanji, Simtudduror, Ad-Dhiyaul Lami), Qasidah (Burdah, Mudhariyah, lainnya), Sholawat Majelis/Hadrah (Syubbanul Muslimin, Az-Zahir, Ahbabul Musthofa, majelis Nusantara), Sholawat Harian, Pilihan.
- Pencarian berdasarkan judul dan penggalan bacaan.
- Reader: teks Arab, Latin, terjemahan Indonesia; pilihan tampilan Arab/Latin/keduanya.
- Ukuran font Arab/Latin, line-height nyaman, mode terang/gelap, layar tetap menyala (opsional).
- Auto-scroll dengan kecepatan yang dapat diatur; mode layar penuh.
- Bookmark, favorit, riwayat terakhir dibaca.
- Mode majelis: daftar bacaan sendiri, urutkan, simpan beberapa daftar, navigasi sebelumnya/berikutnya, teks besar.
- Akses offline; sumber dan atribusi ditampilkan.
- Audio sholawat/adzan hanya dimasukkan setelah lisensi dan kualitas sumber jelas.

### FR-06 — Arah kiblat

- Menghitung arah kiblat dari lokasi.
- Kompas real-time dan derajat arah kiblat.
- Indikator ketika perangkat mendekati arah kiblat; haptic opsional.
- Jarak ke Ka'bah.
- Panduan kalibrasi dan peringatan sensor tidak akurat.
- Tetap berfungsi offline.

### FR-07 — Pengaturan inti

- Tema: terang/gelap/mengikuti sistem.
- Bahasa aplikasi: Indonesia (utama); struktur siap untuk locale lain.
- Format waktu, standar waktu, metode hisab, koreksi, lokasi.
- Pengaturan notifikasi, suara, volume, imsak, tarhim.
- Pengaturan Buku Sholawat: font, tampilan, auto-scroll.
- Backup/restore lokal dan reset pengaturan (bisa digeser ke v0.2).
- Tentang aplikasi, versi, sumber data, lisensi, privasi, metode perhitungan.

### FR-08 — Perizinan & diagnostik

- Pusat izin: lokasi, notifikasi, exact alarm, battery optimization, auto-start (panduan per OEM).
- Status GPS, sensor kompas, notifikasi, dan alarm.
- Riwayat error lokal yang dapat disalin/dihapus.
- Panduan troubleshooting untuk adzan tidak berbunyi, lokasi tidak akurat, dan sensor bermasalah.
- Tidak memaksa pengguna memberikan izin yang tidak diperlukan.

---

## 8. Kebutuhan non-fungsional

| Area | Target |
|---|---|
| Akurasi | Hasil engine harus lolos golden test terhadap sumber referensi yang disepakati; selisih maksimal ditentukan bersama ahli (target internal ≤1 menit untuk pembanding jadwal). |
| Ketepatan notifikasi | Diuji pada beberapa OEM; target tidak ada keterlambatan >10 detik pada perangkat yang izin/battery-nya sudah benar. |
| Offline | Beranda, waktu sholat, kalender, Buku Sholawat, kiblat, dan pengaturan berjalan tanpa internet. |
| Performa | Cold start target <2 detik pada perangkat mid-range; scroll 60 fps; countdown tidak membebani CPU. |
| Stabilitas | Crash-free session ≥99,5% pada beta; error yang tidak tertangani tercatat lokal. |
| Ukuran | Tetap wajar untuk konten sholawat offline; ukuran final ditentukan setelah konten dikurasi. |
| Aksesibilitas | Target sentuh ≥48 dp, kontras teks memenuhi WCAG AA, mendukung font scale, screen reader, dan reduce motion. |
| Privasi | Lokasi dan data ibadah tersimpan lokal; tanpa akun, iklan, atau analytics pihak ketiga di MVP. |
| Keamanan | Tidak ada secret di aplikasi; konten read-only; backup lokal eksplisit dan dapat dihapus. |
| Lokalisasi | Bahasa Indonesia utama; teks Arab dengan arah RTL yang benar. |
| Maintainability | Modul terpisah, engine Rust diuji independen, tidak ada logika perhitungan di UI. |

---

## 9. Data & konten

### 9.1 Buku Sholawat

- Konten disimpan offline sebagai paket data berversi.
- Setiap bacaan memiliki metadata: id, kategori, judul, sumber, lisensi/atribusi, versi teks, bahasa, dan status verifikasi.
- Teks Arab, Latin, dan terjemahan dipisahkan; jangan mencampur transliterasi dengan terjemahan.
- Diperlukan reviewer konten untuk memverifikasi teks dan terjemahan sebelum rilis.
- Audio (jika ada) memerlukan izin penggunaan; catat sumber, musisi/majelis, dan batas lisensi.
- Perubahan konten harus melalui versi paket, bukan menimpa data pengguna secara sembarangan.

### 9.2 Data kalender & hari besar

- Data hari besar/libur disimpan sebagai data terpisah dari engine konversi.
- Sumber dan tanggal berlaku dicantumkan.
- Perbedaan metode/keputusan otoritas ditampilkan sebagai catatan, bukan dipaksa menjadi satu kebenaran tanpa penjelasan.

### 9.3 Data pengguna

- Lokasi terakhir, pengaturan, bookmark, favorit, riwayat baca, dan (nanti) agenda.
- Tidak ada data lokasi yang dikirim ke server pada MVP.
- Backup lokal bersifat opt-in dan dapat dihapus.

---

## 10. Metrik keberhasilan MVP

### Metrik produk

- Pengguna dapat menyelesaikan onboarding dan melihat jadwal dalam <2 menit.
- ≥70% pengguna beta membuka Beranda minimal 3 hari dalam sepekan.
- ≥40% pengguna beta membuka Buku Sholawat minimal sekali.
- Waktu membaca rata-rata di Buku Sholawat ≥3 menit per sesi.

### Metrik kualitas

- 0 bug kritis terkait jadwal sholat pada rilis beta.
- Selisih jadwal vs referensi yang disepakati berada dalam toleransi.
- Tidak ada kehilangan bookmark/favorit setelah restart.
- Tidak ada crash saat mengganti lokasi/metode/zona waktu.
- Notifikasi adzan berhasil pada minimal 3 merek perangkat utama yang diuji.

### Definition of Done MVP

- Semua fitur “Masuk MVP” berfungsi end-to-end di perangkat fisik.
- Engine Rust memiliki unit/golden test dan lolos.
- UI menggunakan design token; tidak ada hardcoded warna/font utama.
- Alur izin, error, empty state, dan diagnostik tersedia.
- Konten sholawat yang dirilis sudah diverifikasi dan memiliki atribusi.
- Privacy policy dan halaman tentang tersedia.
- Build release dapat diinstal dan diuji; tidak ada secret/API key di repo.

---

## 11. Risiko & mitigasi

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Metode hisab tidak disepakati | Jadwal dianggap salah | Libatkan ahli falak; dokumentasikan parameter; sediakan perbandingan metode; jangan klaim “paling akurat” tanpa bukti. |
| Notifikasi tidak muncul di OEM tertentu | Pengguna melewatkan adzan | Exact alarm, panduan battery/auto-start, diagnostik, uji multi-OEM, fallback notifikasi. |
| Scope terlalu besar | MVP tidak selesai | Kunci MVP v0.1; fitur lain masuk fase berikutnya. |
| Konten sholawat bermasalah lisensi/verifikasi | Risiko hukum & reputasi | Sumber jelas, izin tertulis, reviewer konten, atribusi, mekanisme koreksi. |
| Kompleksitas Rust–Kotlin | Development lambat | Mulai dari vertical slice kecil; kontrak UniFFI sederhana; golden tests; jangan pindahkan UI ke Rust. |
| Animasi berlebihan | UI terasa lambat/ramai | Token motion terbatas; uji performa; hormati reduce motion. |
| Nama produk berubah | applicationId/identitas berubah | Kunci applicationId stabil; nama tampilan bisa diganti tanpa mengubah package. |
| Data kalender berbeda | Kebingungan pengguna | Tampilkan metode & sumber; jangan sembunyikan perbedaan. |
| Jam perangkat tidak akurat | Adzan bergeser | Deteksi waktu jaringan/perangkat, panduan sinkronisasi; jangan klaim akurasi di luar kendali aplikasi. |

---

## 12. Asumsi & keputusan terbuka

### Asumsi

- Aplikasi Android-only pada fase awal.
- Pengguna utama di Indonesia, dengan bahasa Indonesia.
- MVP tidak memerlukan backend.
- Tim/developer awal kecil; kualitas lebih penting daripada jumlah fitur.
- Nama “far-fajr” dipakai sampai ada keputusan branding baru.

### Keputusan yang harus dikunci sebelum coding fitur

1. `applicationId` final.
2. Metode hisab default, parameter, dan otoritas validasi.
3. Sumber dan lisensi konten Buku Sholawat + audio.
4. Aset suara adzan/tarhim yang boleh digunakan.
5. Default tema (mengikuti sistem vs dark-first).
6. Target minimum Android dan matriks perangkat uji.
7. Kebijakan backup/restore MVP: lokal saja atau ditunda.

---

## 13. Di luar scope (sampai keputusan baru)

- Al-Qur'an, tafsir, hadis, dan konten yang memerlukan otoritas keagamaan lebih dalam.
- Tools falak lanjutan untuk pengguna awam.
- Akun, cloud sync, Google Drive/Calendar, media sosial, leaderboard.
- Umroh/Haji, toko, pembayaran, iklan, langganan.
- iOS/desktop/web.
- Update APK mandiri di luar mekanisme store pada MVP.

---

## 14. Ringkasan satu paragraf

far-fajr adalah aplikasi ibadah harian yang menempatkan **akurasi, ketenangan, dan konten sholawat yang terverifikasi** sebagai identitas. MVP fokus pada jadwal sholat offline yang dapat diuji, notifikasi adzan yang andal, kalender Hijriyah, Buku Sholawat yang nyaman, kompas kiblat, serta pengaturan/diagnostik yang jujur. Semua fitur lain dibangun bertahap di atas fondasi Rust core + Kotlin platform + Jetpack Compose yang sama.
