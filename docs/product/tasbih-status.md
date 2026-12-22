# Status Tasbih Digital

**Status:** implementasi selesai (22 Des 2026)  
**Modul:** `:core:tasbih` (model, logika murni, codec JSON, repository DataStore) + `:feature:tasbih` (UI Compose) + wiring di `:app` dan pintasan di Beranda.

## Fitur

- **Hitungan besar** dalam lingkaran (300 dp) dengan cincin progres per putaran dan angka `tnum`; ketuk lingkaran untuk menambah, getar halus tiap ketukan dan getar lebih tegas saat target tercapai.
- **Target** `33` / `99` / `100` atau **kustom 1–999** (dialog angka). Cincin penuh tepat saat menyentuh target; setelahnya cincin memulai putaran berikutnya sementara hitungan total sesi terus naik.
- **Pilihan dzikir**: 5 preset (`Subhanallah`, `Alhamdulillah`, `Allahu Akbar`, `La ilaha illallah`, `Astaghfirullah`, lengkap dengan teks Arab) atau dzikir kustom (maks 40 karakter, spasi dirapikan).
- **Undo** (kurangi 1 hitungan, nonaktif di 0), **Reset** (konfirmasi; mengembalikan ke 0 tanpa menyimpan riwayat), dan **Selesai & Simpan** (menyimpan sesi ke riwayat lalu mulai dari 0; nonaktif bila hitungan 0).
- **Riwayat** (ikon riwayat di top bar dengan badge jumlah sesi): daftar sesi (dzikir, jumlah ketukan, target, waktu `d MMM yyyy, HH:mm`), hapus per entri, atau hapus semua dengan konfirmasi; maksimum 50 sesi terbaru.
- **Layar penuh**: tombol `Expand` di top bar menyembunyikan system bar dan mengganti top bar/aksi bawah dengan label dzikir + tombol `Collapse` di kanan atas; tombol kembali Android keluar dari layar penuh lebih dulu.
- **Mode malam** mengikuti tema global (`FarFajrTheme`), tanpa border, memakai token warna/spacing/radius yang ada.

## Penyimpanan & keamanan data

- DataStore terpisah `far_fajr_tasbih`, satu key JSON `tasbih_state_json` berisi `dzikir`, `count`, `target`, `history[]` (lewat `TasbihCodec`).
- Setiap perubahan (ketuk, undo, reset, pilih dzikir, target, selesai, hapus riwayat) ditulis atomik via `DataStore.edit`, jadi hitungan bertahan saat aplikasi ditutup/force-stop.
- Sanitasi saat encode/decode: dzikir maks 40 karakter + fallback `Subhanallah`; hitungan 0..99.999; target 1..999; riwayat hanya entri dengan id & count > 0, deduplikasi id (timestamp terbaru menang), urut terbaru, maks 50.
- Ikut **cadangan lokal JSON** (`BackupCodec` → field `tasbih`); backup lama tanpa field `tasbih` tetap terbaca dan memakai state default. Restore penuh memulihkan state Tasbih, restore pengaturan saja tidak menyentuhnya.

## Navigasi

- Overlay `AppOverlay.Tasbih` (disimpan di state navigasi dengan key `tasbih`).
- Pintasan Beranda: grid 2 kolom kini `Buku Sholawat · Kalender` / `Kiblat · Tasbih` / `Pengaturan` (baris penuh).

## File utama

- `android/core/tasbih/src/main/kotlin/id/farfajr/core/tasbih/` — `TasbihModels.kt`, `TasbihLogic.kt`, `TasbihCodec.kt`, `TasbihRepository.kt`.
- `android/feature/tasbih/src/main/kotlin/id/farfajr/feature/tasbih/` — `TasbihScreen.kt`, `TasbihCounter.kt`, `TasbihSheets.kt`, `TasbihActions.kt`, `TasbihWindow.kt`.
- Wiring: `AppNavigation.kt`, `AppOverlayHost.kt`, `FarFajrApp.kt`, `BackupCodec.kt`, `HomeScreen.kt`, `HomeComponents.kt`, ikon `Tasbih` & `Undo` di `FarFajrIcons.kt`.

## Tes

- `TasbihLogicTest` (6 tes): normalisasi dzikir, batas increment/decrement, target tercapai & progres putaran, caption hitungan, sanitasi state + riwayat (dedup/urut/batas), format waktu Indonesia.
- `TasbihCodecTest` (5 tes): roundtrip JSON, fallback JSON kosong/rusak, sanitasi nilai di luar batas & riwayat, encode tersanitasi, format id sesi.
- `AppNavigationStateTest`: overlay `Tasbih` ikut roundtrip; `BackupCodecTest`: state tasbih ikut roundtrip cadangan dan default untuk backup lama.
- Total suite JVM: **83 tes lulus di 14 kelas**; Rust tetap 41 tes.

## Batasan

- Tanpa audio/getar khusus per target di luar haptic sistem; tanpa widget.
- Riwayat disimpan lokal (tidak disinkronkan); belum ada statistik mingguan/bulanan.

## Verifikasi di HP fisik (22 Des 2026)

Diuji pada Xiaomi 2602DPT53G (Android 17) dengan APK debug terpasang `install -r`:
- Pintasan Tasbih baru di Beranda tampil rapi (grid 2 kolom + Pengaturan baris penuh).
- Layar Tasbih: kartu dzikir + teks Arab, lingkaran hitung + cincin progres, target 33/99/100/Lainnya, tombol Undo/Reset/Selesai & Simpan (nonaktif di 0).
- Ketuk lingkaran: 5 ketukan menambah 5 (4 → 9), cincin terisi sesuai porsi; **Undo** 9 → 8; **Reset** membuka konfirmasi lalu 0.
- Ganti dzikir ke `Alhamdulillah` (teks Arab ikut berubah); target kustom `50` lalu `2` lewat dialog angka; 2 ketukan memunculkan cincin penuh lime + caption `Target tercapai`.
- **Selesai & Simpan** mereset hitungan ke 0 dan menambah badge riwayat `1`; sheet Riwayat menampilkan sesi (`Alhamdulillah`, `2 ketukan · target 2`, `22 Des 2026, 10:21`); `Hapus semua riwayat` + konfirmasi mengosongkan riwayat dan badge.
- **Layar penuh** menyembunyikan top bar + system bar, menampilkan label dzikir + tombol keluar; keluar mengembalikan UI normal.
- Persistensi: `force-stop` lalu buka lagi → hitungan berjalan tetap tersimpan.
- Semua data uji dibersihkan kembali (dzikir `Subhanallah`, target 33, hitungan 0, riwayat kosong). Tidak ada `FATAL EXCEPTION` di logcat.
