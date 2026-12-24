# Sumber dan volume Alhan

## Sumber

Alhan mempertahankan ID lama untuk koleksi YouTube Music. Video YouTube dan lagu dari katalog musik dengan ID yang sama memakai satu entri antrean. Rust membedakan keduanya dari berkas perangkat. Hanya lagu online yang boleh meminta radio atau unduhan lagu. Lagu perangkat dapat masuk antrean, favorit, dan playlist yang sama.

Buka **Alhan → Koleksi → Musik perangkat**. Akses media diminta ketika pengguna memilih **Izinkan akses**. Pencarian di halaman ini hanya memeriksa judul dan artis di perangkat. Android membaca indeks MediaStore dan Rust merapikan, mengurutkan, serta memfilter hasil. Jika berkas baru belum muncul, periksa folder Musik dan tekan ikon pindai ulang. Referensi lokal memakai ID dan waktu penambahan MediaStore. Memindahkan berkas ke HP lain atau mengindeks ulang penyimpanan bisa membuat referensi lama tidak berlaku. Cadangan metadata tidak memuat berkas audio.

## Pencarian dan pemutaran video YouTube

Ketik kata kunci lalu pilih **YouTube** untuk mencari video umum. Ketuk hasil untuk menonton di **Lagu sekarang**. Menu tiga titik menyediakan **Putar sebagai lagu** dan **Tambah ke antrean**. Saat antrean kosong, menambahkan lagu pertama tidak langsung memutarnya. Jika ada lagu lain, tersedia juga **Putar setelah ini**. Memilih kembali video yang ada di antrean memakai entri yang sama.

Ketika detail lagu dibuka, Alhan memeriksa pasangan klip pada respons YouTube Music dan peta waktu jika tersedia. Jika tidak ada pasangan, pencarian tambahan hanya mempertimbangkan kanal terverifikasi dan memeriksa identitas artis, judul, penanda video resmi, versi, dan selisih durasi. Klip hasil pencarian tanpa peta waktu mengikuti posisi audio secara langsung sehingga intro dan potongan tambahan bisa berbeda. Video yang dipilih langsung dari pencarian umum menggunakan ID sendiri kecuali teridentifikasi sebagai rekaman audio atau sampul.

Pilihan **Audio** dan **Video** muncul setelah bingkai pertama siap. Pemutar gambar tanpa suara mengikuti posisi layanan audio. Mengubah mode tidak mengubah antrean, posisi atau sumber audio. Saat detail terbuka, penyiapan sejumlah kecil data video memakai jaringan meskipun mode audio dipilih. Saat detail ditutup atau aplikasi masuk latar, pemutar gambar dilepas. Tombol di sudut video membuka layar penuh dengan rasio gambar asli.

Pencarian umum memakai klien WEB di endpoint internal YouTube dan filter lagu tetap memakai YouTube Music. Tidak diperlukan kunci Data API. Rust membaca hasil pencarian dan memilih trek gambar langsung hingga 720p. Alhan tidak membuat URL dari tanda tangan terenkripsi. Layanan ini tidak resmi dan format respons dapat berubah. Hasil yang memerlukan login, memiliki pembatasan wilayah, atau tidak menyediakan trek yang kompatibel bisa gagal diputar. Gunakan sesuai izin pemilik konten dan ketentuan layanan.

## Volume

**Pengaturan → Kualitas audio → Samakan volume** mati secara bawaan. Saat aktif, pemroses Rust memakai ebur128 untuk mengukur sinyal PCM 16-bit mono atau stereo dari Media3 dan menurunkan gain secara bertahap menuju −16 LUFS jika rekaman lebih keras. Pengukuran berlangsung selama pemutaran dan mulai lagi saat Media3 membilas buffer, termasuk setelah seek. Bagian awal belum memiliki data yang cukup untuk penyesuaian. Rekaman pelan tidak diperkuat. Berkas sumber, volume sistem dan pemutaran di aplikasi eksternal tetap sama.

## Pemeriksaan

- Dari `rust-core`, jalankan `cargo test --locked -p diqot-music-engine -p diqot-bindings`.
- Dari `android`, jalankan `./gradlew.bat :core:music:testDebugUnitTest :feature:music:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug`.
- Uji penolakan dan pemberian izin, pencarian FLAC, antrean campuran, favorit, playlist, dan pemutaran tanpa jaringan. Uji pencarian YouTube umum, alih mode saat diputar dan dijeda, lalu cek antrean dan posisi lagu.
