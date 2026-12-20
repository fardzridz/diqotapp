# Rencana Validasi Perhitungan Waktu Sholat — far-fajr

**Status:** living document — validasi fikih/falak resmi **belum selesai**.  
**Tanggal:** 19 Desember 2026

Dokumen ini memisahkan:
1. **Validasi astronomi/solar** — memastikan posisi matahari, solar noon, sunrise, sunset benar.
2. **Validasi fikih/falak** — memastikan sudut Fajr/Isya, ihtiyati, kriteria, dan metode yang dipakai sesuai acuan yang disepakati ahli.

Keduanya diperlukan. Lolos validasi solar **bukan** berarti jadwal sholat resmi sudah benar.

---

## 1. Yang sudah diuji

### Unit/regression test Rust

`cargo test --workspace` saat ini mencakup 11 test engine + 3 test binding:

- Julian day known epoch.
- Urutan 8 waktu & rentang wajar Jakarta.
- Ihtiyati menggeser waktu sesuai menit.
- Koreksi ketinggian menggeser Terbit lebih awal & Maghrib lebih akhir.
- Ashar Hanafi (faktor 2) lebih akhir dari Syafi'i (faktor 1).
- High-latitude summer menghasilkan error terstruktur (bukan panic).
- Input tidak valid (koordinat, tanggal, timezone) ditolak.
- Konversi tampilan `Istiwak` (zawal = 12:00) dan `Ghurubiyah` (sunset dasar = 12:00).
- Standar tampilan tidak mengubah `epoch_seconds`.
- **Golden solar reference Jakarta Desember 2026** (lihat di bawah).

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
- Kota selain Jakarta; lintang tinggi; DST; zona waktu dengan perubahan offset.
- Kecocokan dengan **Digital Falak** atau acuan resmi lain — hanya sebagai pembanding, bukan target salinan.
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
| Istiwak (WIS) | Waktu matahari hakiki; zawal/solar noon = 12:00:00; ihtiyati tetap ditambahkan | Perlu konfirmasi ahli |
| Ghurubiyah | Berbasis Maghrib; sunset dasar = 12:00:00; ihtiyati tetap ditambahkan | **Asumsi sementara**, perlu konfirmasi ahli |

Jika ahli menentukan definisi berbeda (mis. Ghurubiyah dimulai dari 00:00 saat Maghrib), cukup ubah `display_offset_seconds` di `prayer-engine`; `epoch_seconds` tidak berubah.

---

## 6. Checklist kesiapan rilis

- [ ] Metode default disepakati & ditandatangani ahli.
- [ ] Golden test fikih multi-kota/tanggal lulus.
- [ ] Konvensi Istiwak/Ghurubiyah dikonfirmasi.
- [ ] Uji DST dan lintang tinggi.
- [ ] Uji perangkat fisik/OEM untuk eksekusi notifikasi (fase berikutnya).
- [ ] Halaman Tentang menampilkan metode, parameter, dan sumber dengan jelas.
