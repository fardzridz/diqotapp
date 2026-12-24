# Rencana Validasi Perhitungan Waktu Sholat — Diqot

**Status:** living document — validasi fikih/falak resmi **belum selesai**.  
**Tanggal:** 24 Desember 2026

Dokumen ini memisahkan:
1. **Validasi astronomi/solar** — memastikan posisi matahari, solar noon, sunrise, sunset benar.
2. **Validasi fikih/falak** — memastikan sudut Fajr/Isya, ihtiyati, kriteria, dan metode yang dipakai sesuai acuan yang disepakati ahli.

Keduanya diperlukan. Lolos validasi solar **bukan** berarti jadwal sholat resmi sudah benar.

---

## 1. Yang sudah diuji

### Unit/regression test Rust

Jalankan `cargo test --workspace` dari `rust-core`. Ada 17 tes unit mesin salat, satu tes integrasi jadwal Digital Falak dan tes lintas UniFFI.

- Keenam profil diuji pada setiap tanggal 2026 di Jakarta, Bandung, Pasuruan, Makassar dan Jayapura. Seluruh 10.950 jadwal harus berurutan. Jarak Imsak ke Subuh harus 600 detik pada profil NOAA/Meeus. Profil tabel mempertahankan pemotongan pecahan detik per waktu.
- Mesin menolak hasil jika suatu waktu jatuh sesudah waktu berikutnya. Android memeriksa hari ini dan besok melalui Rust sebelum menyimpan profil atau memulihkan cadangan. Hari lain diperiksa ketika dihitung.
- Pengujian mencakup Imsak kustom lama, Dhuha bersudut dan interval, pembulatan tengah malam serta ketepatan detik alarm.

- Julian day known epoch.
- Urutan 8 waktu & rentang wajar Jakarta.
- Ihtiyati menggeser waktu sesuai menit.
- Koreksi ketinggian menggeser Terbit lebih awal & Maghrib lebih akhir.
- Ashar Hanafi (faktor 2) lebih akhir dari Syafi'i (faktor 1).
- High-latitude summer menghasilkan error terstruktur (bukan panic).
- Input tidak valid (koordinat, tanggal, timezone) ditolak.
- Konversi tampilan Istiwak dan Ghurubiyah untuk masing-masing mesin.
- Standar tampilan tidak mengubah `epoch_seconds`.
- **Golden solar reference Jakarta Desember 2026** (lihat di bawah).

### Profil dan perpindahan dari versi lama

Pilih **Saya → Pengaturan → Waktu Sholat → Metode hisab**. Daftar profil berasal dari [Rust](../../rust-core/crates/prayer-engine/src/presets.rs). Profil Indonesia dan empat profil internasional memakai NOAA/Meeus. **Falak · Digital Falak 2.4.7** memakai [mesin tabel Rust](../../rust-core/crates/prayer-engine/src/falak/mod.rs). Profil Falak versi sebelumnya otomatis beralih ke tabel. Untuk mempertahankan sudut Falak dengan mesin NOAA/Meeus, matikan **Gunakan tabel Digital Falak 2.4.7** di Parameter lanjutan dan simpan sebagai Kustom.

| Parameter | Indonesia (bawaan) | Falak (acuan Digital Falak) |
|---|---|---|
| Subuh dan Isya | −20° dan −18° | −19,8° dan −17,8° |
| Terbit dan Maghrib | −0,833° | −0,808° |
| Koreksi tinggi untuk ufuk | Aktif, 0,0347° × √h | Nonaktif, jika diaktifkan 1,76′ × √h |
| Imsak | 10 menit sebelum Subuh terjadwal | Dikurangi 10 menit sebelum pemotongan pecahan detik |
| Dhuha | +4,5° | +4,5° lalu tambah 3 menit |
| Ihtiyati Terbit | 0 | −2 menit |
| Ihtiyati Dzuhur | +2 menit | +3 menit 30 detik |
| Ihtiyati Subuh, Ashar, Maghrib dan Isya | +2 menit | +3 menit |

Tinggi h dalam meter. Bila tinggi GPS tidak tersedia, aplikasi menandainya dan tidak menambahkan koreksi. Jam ringkas dibulatkan ke menit terdekat. Jadwal lengkap, target alarm dan hitung mundur memakai detik hasil mesin. Pengiriman notifikasi juga bergantung pada izin dan penjadwalan Android.

Profil Indonesia beralih dari interval Dhuha 15 menit ke sudut +4,5°. Profil MWL, ISNA, Mesir dan Karachi tetap memakai interval. Pengaturan kustom lama tetap memakai interval dan Imsak dari Subuh dasar agar koreksi manual tidak terhitung dua kali. Untuk berpindah, aktifkan **Imsak dari Subuh setelah ihtiyati** dan periksa kembali ihtiyati Imsak.

### Kecocokan jadwal harian dengan Digital Falak 2.4.7

Pada emulator Android API 36 x86_64, 140.544 dari 140.544 nilai jam, menit dan detik cocok. Angka tersebut berasal dari 5.856 kasus × 8 waktu × 3 standar tampilan. Kasus mencakup 365 tanggal sepanjang 2026 dan 29 Februari 2028 di Jakarta, Bandung, Pasuruan, Makassar, Jayapura, Banda Aceh, Pontianak dan Merauke. Setiap kasus diuji dengan koreksi tinggi aktif dan mati.

- Pembanding menjalankan fungsi jadwal dari DEX APK asli, dengan preferensi awal di memori melalui `g10.U`, zona perangkat sesuai titik uji, tanggal melalui `ag0` dan hasil `ce0.b`. Hasil diambil dari 24 nilai Calendar sebelum format menit.
- Diqot menjalankan `PrayerNativeBridge.computeDay` dan pustaka x86_64 dari APK debug. Seluruh waktu dibandingkan dalam format 24 jam. Pergantian standar tidak mengubah detik epoch.
- [Tes regresi](../../rust-core/crates/prayer-engine/tests/falak.rs) memakai [16 contoh yang mencakup seluruh bulan](../../rust-core/crates/prayer-engine/tests/falak_247.csv). Jalankan `cargo test -p diqot-prayer-engine --test falak` dari `rust-core`.
- Perata waktu harian disimpan dalam detik, lalu dipecah kembali menjadi komponen menit dan detik sebelum operasi float. Waktu WIS dan pergeseran jam dipotong terpisah. Pada 24 kasus, selisih Imsak dan Subuh adalah 599 detik. Contohnya Pasuruan pada 12 Mei 2026.
- Hasil ini berlaku untuk input uji dan versi yang disebutkan. Pengujian belum mencakup ARM, lintang tinggi yang memerlukan metode pengganti, perubahan DST, atau bunyi alarm pada perangkat. Diqot mempertahankan galat terstruktur saat sudut Matahari tidak tercapai. Kecocokan keluaran tidak menetapkan kebenaran kriteria ibadah.

### Golden solar reference (provisional)

Sumber: **timeanddate.com** — *Sunrise and sunset times in Jakarta, December 2026*  
URL: `https://www.timeanddate.com/sun/indonesia/jakarta?month=12&year=2026`  
Diakses: **19 Desember 2026**. Toleransi test: **90 detik** (referensi dibulatkan ke menit).

| Tanggal | Sunrise (ref) | Solar noon (ref) | Sunset (ref) |
|---|---|---|---|
| 2026-12-01 | 05:28 | 11:41 | 17:55 |
| 2026-12-18 | 05:34 | 11:49 | 18:03 |
| 2026-12-21 | 05:36 | 11:50 | 18:05 |
| 2026-12-31 | 05:41 | 11:55 | 18:09 |

Test dijalankan dengan elevasi 0, ihtiyati 0, dan tanpa koreksi ketinggian agar sebanding dengan data solar murni.

**Catatan:** ini referensi pihak ketiga untuk validasi astronomi, belum ditandatangani ahli falak dan belum mencakup Fajr/Isya.

---

## 2. Yang belum divalidasi

- Sudut **Fajr** dan **Isya** untuk setiap presets (`indonesia-20-18`, `mwl-18-17`, `isna-15-15`, `egypt-19.5-17.5`, `karachi-18-18`).
- Preset **Maghrib angle**, **Ashar**, **ihtiyati**, **imsak interval**, **dhuha interval**.
- Konvensi **Istiwak** dan **Ghurubiyah** (lihat §5).
- Pembandingan lapangan lintas kota, lintang tinggi, DST dan perubahan offset zona waktu.
- Pembandingan layar pada ponsel fisik dan jadwal resmi setempat.
- Validasi ahli falak / Kemenag / lembaga yang disepakati.

---

## 3. Usulan data referensi yang perlu disepakati

Minimal usulan:

- **Kota:** Jakarta, Bandung, Surabaya, Medan, Makassar, Jayapura, dan satu kota lintang tinggi (opsional).
- **Tanggal:** sekitar ekuinoks (20/21 Mar, 22/23 Sep), solstis (21 Jun, 21 Des), satu tanggal Ramadan, satu tanggal biasa.
- **Metode:** minimal metode default yang dipilih + 1 metode pembanding.
- **Field per sampel:** kota, lintang, bujur, elevasi, timezone, tanggal, nama metode, parameter (Fajr/Isya/Maghrib/Ashar/ihtiyati), 8 waktu, sumber, tanggal akses, verifikator.

Template:

```json
{
  "city": "Jakarta",
  "latitude": -6.2088,
  "longitude": 106.8456,
  "elevation_m": 8.0,
  "timezone": "Asia/Jakarta",
  "date_local": "2026-12-19",
  "method": "nama-metode-resmi",
  "params": {
    "fajr_angle": 20.0,
    "isha_angle": 18.0,
    "maghrib_angle": 0.833,
    "sunrise_angle": 0.833,
    "dhuha_angle": 4.5,
    "dhuhr_extra_seconds": 0,
    "falak_dip": false,
    "imsak_from_base": false,
    "imsak_minutes_before_fajr": 10,
    "dhuha_minutes_after_sunrise": 15,
    "altitude_correction": true,
    "asr_shadow_factor": 1.0,
    "ihtiyati": {"imsak": 0, "fajr": 2, "sunrise": 0, "dhuha": 0, "dhuhr": 2, "asr": 2, "maghrib": 2, "isha": 2}
  },
  "times": {
    "imsak": "00:00", "fajr": "00:00", "sunrise": "00:00", "dhuha": "00:00",
    "dhuhr": "00:00", "asr": "00:00", "maghrib": "00:00", "isha": "00:00"
  },
  "source": "nama sumber resmi",
  "accessed": "YYYY-MM-DD",
  "verified_by": "nama ahli / lembaga"
}
```

---

## 4. Prosedur validasi

1. Pilih **acuan metode** yang disepakati (lembaga/ahli falak).
2. Kumpulkan sampel minimal sesuai §3.
3. Masukkan sampel sebagai fixture test Rust; tentukan toleransi (mis. ≤1 menit).
4. Jalankan `cargo test --workspace`; catat deviasi.
5. Review hasil bersama ahli; jika ada perbedaan, dokumentasikan penyebab (parameter, elevasi, pembulatan, kriteria).
6. Perbarui preset default di `android/core/preferences/.../SettingsModels.kt` dan parameter Rust bila disepakati.
7. Catat keputusan di dokumen ini (siapa, tanggal, metode, hasil).

---

## 5. Konvensi tampilan yang perlu dikonfirmasi

| Standar | Implementasi saat ini | Status |
|---|---|---|
| Waktu Setempat | Jam sipil zona waktu (WIB/WITA/WIT) | Jelas |
| Istiwak (WIS) | Zawal pukul 12.00 pada NOAA/Meeus dan 00.00 pada tabel Falak, lalu ditambah ihtiyati | Perlu konfirmasi ahli |
| Ghurubiyah | Terbenam pukul 12.00 pada NOAA/Meeus dan 00.00 pada tabel Falak, lalu ditambah ihtiyati | **Asumsi sementara**, perlu konfirmasi ahli |

Jika ahli menentukan definisi berbeda (mis. Ghurubiyah dimulai dari 00:00 saat Maghrib), cukup ubah `display_offset_seconds` di `prayer-engine`; `epoch_seconds` tidak berubah.

---

## 6. Checklist kesiapan rilis

- [ ] Metode default disepakati & ditandatangani ahli.
- [ ] Golden test fikih multi-kota/tanggal lulus.
- [ ] Konvensi Istiwak/Ghurubiyah dikonfirmasi.
- [ ] Uji DST dan lintang tinggi.
- [ ] Uji perangkat fisik/OEM untuk eksekusi notifikasi (fase berikutnya).
- [ ] Halaman Tentang menampilkan metode, parameter, dan sumber dengan jelas.
