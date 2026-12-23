package id.far.diqot.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotTonalButton

private data class InfoSection(val title: String, val body: String)

@Composable
private fun InfoSectionsPage(title: String, sections: List<InfoSection>) {
    val colors = DiqotTheme.colors
    SettingsSubpage(title = title) {
        sections.forEach { section ->
            DiqotCard(
                contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W700),
                    color = colors.textPrimary,
                )
                Text(
                    text = section.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
internal fun SettingsHelpPage() {
    InfoSectionsPage(
        title = "Panduan & FAQ",
        sections = listOf(
            InfoSection(
                "Lokasi otomatis",
                "Diqot mengambil lokasi perangkat secara otomatis saat aplikasi dibuka dan setiap kembali ke depan, sehingga jadwal sholat dan arah kiblat selalu mengikuti tempatmu. Untuk memperbarui saat itu juga, buka Pengaturan → Lokasi lalu ketuk \"Perbarui lokasi sekarang\". Nama desa/kelurahan diambil dari OpenStreetMap (Nominatim), sedangkan kecamatan & kabupaten/kota dilengkapi dari Geocoder perangkat.",
            ),
            InfoSection(
                "Waktu sholat & standar waktu",
                "Jadwal dihitung offline oleh Rust core memakai metode dan parameter di Pengaturan → Waktu Sholat. Standar waktu (Waktu Setempat, Istiwak, Ghurubiyah) hanya mengubah tampilan jam; perhitungan dan alarm tetap mengikuti waktu setempat. Parameter masih pembanding dan perlu validasi ahli falak.",
            ),
            InfoSection(
                "Kalender & pasaran",
                "Buka lewat ubin Kalender di Beranda atau ketuk tanggal Hijriah di bagian atas Beranda. Pilih tampilan Hijriah atau Masehi, gunakan tombol panah untuk pindah bulan, dan ketuk tanggal untuk melihat rincian weton (hari + pasaran) serta hari besar. Tombol \"Hari ini\" mengembalikan tampilan ke hari ini.",
            ),
            InfoSection(
                "Arah kiblat",
                "Buka lewat ubin Kiblat di Beranda. Pegang ponsel mendatar dan putar hingga panah kiblat sejajar dengan penunjuk di puncak kompas; ponsel bergetar saat arah sudah dekat dan saat menghadap kiblat. Bila muncul peringatan akurasi rendah, kalibrasi dengan menggerakkan ponsel membentuk angka 8 dan jauhkan dari logam/magnet. Tanpa sensor kompas, gunakan angka arah kiblat dari Utara dengan kompas manual.",
            ),
            InfoSection(
                "Widget jadwal sholat",
                "Tahan area kosong di layar utama ponsel, pilih Widget/Widgets, cari \"Jadwal Sholat\" dari Diqot, lalu letakkan di layar utama. Widget menampilkan waktu sholat berikutnya, hitung mundur, progres menuju waktu berikutnya, lima waktu hari ini, dan tanggal Hijriah. Ketuk widget untuk membuka aplikasi; widget diperbarui otomatis saat waktu sholat tiba dan saat pengaturan lokasi atau format jam berubah.",
            ),
            InfoSection(
                "Notifikasi tidak muncul",
                "1) Buka Pengaturan → Diagnostik dan izinkan Notifikasi serta Alarm exact. 2) Atur Optimasi baterai ke Tidak dibatasi. 3) Di merek seperti Xiaomi/Oppo/vivo, aktifkan Autostart dan kunci aplikasi di daftar terbaru. 4) Uji dengan tombol Tes notifikasi adzan. Suara saat ini memakai bunyi alarm sistem.",
            ),
            InfoSection(
                "Pengingat sebelum adzan",
                "Aktifkan di Pengaturan → Umum → Pengingat sebelum adzan, lalu pilih jaraknya (5–20 menit). Pengingat mengikuti mode notifikasi waktu sholat yang bersangkutan dan tidak dibuat untuk Imsak.",
            ),
            InfoSection(
                "Buku Sholawat & majelis",
                "Buku Sholawat bekerja offline dari paket konten di dalam aplikasi. Favorit, bookmark, riwayat, pengaturan tampilan bacaan, dan daftar majelis tersimpan lokal. Di daftar majelis, tahan lalu geser baris untuk mengubah urutan; letak bacaan baru mengikuti Pengaturan → Umum → Letak bacaan yang ditambahkan.",
            ),
            InfoSection(
                "Cadangan & memindahkan data",
                "Buka Pengaturan → Data → Simpan cadangan ke file. File JSON berisi pengaturan, data Buku Sholawat, dan catatan sholat harian dapat dipulihkan lewat Pulihkan dari file di perangkat lain. Tidak ada data yang dikirim ke server.",
            ),
            InfoSection(
                "Menghemat performa",
                "Jika animasi terasa berat, buka Pengaturan → Performa lalu pilih Hemat atau jalankan Tes ponsel. Mode Kustom memungkinkan mematikan kaca buram, lensa, atau animasi satu per satu.",
            ),
        ),
    )
}

@Composable
internal fun SettingsSourcesPage() {
    InfoSectionsPage(
        title = "Sumber data",
        sections = listOf(
            InfoSection(
                "Jadwal waktu sholat",
                "Dihitung di perangkat oleh Rust core (prayer-engine) dari lintang, bujur, ketinggian, zona waktu, dan parameter metode yang dipilih. Imsak, Subuh, Terbit, Dhuha, Dzuhur/Jumat, Ashar, Maghrib, dan Isya dihitung harian; tidak ada server yang dipakai. Contoh golden test memakai referensi matahari Jakarta dan bukan jadwal resmi.",
            ),
            InfoSection(
                "Metode & parameter",
                "Preset Indonesia 20°/18°, MWL 18°/17°, ISNA 15°/15°, Mesir 19,5°/17,5°, Karachi 18°/18°, serta Kustom. Semua nilai adalah pembanding yang perlu disepakati ahli falak sebelum dijadikan acuan resmi. Ihtiyati dapat diatur per waktu.",
            ),
            InfoSection(
                "Kalender Hijriah & pasaran Jawa",
                "Tanggal Hijriah di Beranda dan layar Kalender dihitung oleh Rust core (calendar-engine) memakai data Umm al-Qura tahun 1300–1600 H (12 November 1882 – 25 November 2174). Pasaran Jawa memakai siklus 5 hari (Legi, Pahing, Pon, Wage, Kliwon) yang berjangkar pada 17 Agustus 1945 = Jumat Legi. Hari besar Islam dihitung dari tanggal Hijriah; penetapan resmi awal Ramadhan, Idul Fitri, dan Idul Adha mengikuti keputusan pemerintah. Opsi \"Tanggal ikut zona ponsel\" mengatur zona tanggal hari ini untuk Beranda dan Kalender.",
            ),
            InfoSection(
                "Arah kiblat & kompas",
                "Arah kiblat (bearing lingkaran besar dari Utara sejati) dan jarak ke Ka'bah dihitung offline oleh Rust core (qibla-engine) dari koordinat lokasi dan koordinat Ka'bah 21,422487° LU, 39,826206° BT. Kompas memakai sensor rotation vector (atau akselerometer + magnetometer) dan mengoreksi deklinasi magnetik ke Utara sejati memakai GeomagneticField Android. Akurasi bergantung pada sensor dan kondisi sekitar (logam/magnet).",
            ),
            InfoSection(
                "Paket konten Majmuk",
                "Konten Majmuk terdiri dari 5 paket kategori terpisah (Sholawat Lengkap, Kitab Maulid, Mahallul Qiyam, Rotib, Yasin & Tahlil). Sholawat Lengkap dibundel sebagai paket bawaan; kategori lain diunduh dari manifest pusat lalu divalidasi oleh Rust core (sholawat-engine). Pembaruan memakai mode gabung per-ID: bacaan baru ditambahkan, bacaan ber-ID sama diperbarui, bacaan lama dipertahankan kecuali dihapus resmi lewat manifest. Kelola paket di Pengaturan → Data → Paket Konten Majmuk.",
            ),
            InfoSection(
                "Lisensi pihak ketiga",
                "Font Plus Jakarta Sans, Amiri, dan Scheherazade New (SIL Open Font License 1.1), ikon Moving Icons (MIT) dan Lucide (ISC) beserta ikon tasbih IconOven (MIT), komponen kaca Liquid Glass yang diadaptasi dari AndroidLiquidGlass/Backdrop 2.0.2 (Apache License 2.0), bentuk sudut halus dari Shapes 1.2.1 (Apache License 2.0), serta ilustrasi onboarding dari Storyset (gratis dengan atribusi, storyset.com). Teks lisensi lengkap ada di Pengaturan → Info Diqot → Lisensi sumber terbuka.",
            ),
        ),
    )
}

@Composable
internal fun SettingsPrivacyPage() {
    InfoSectionsPage(
        title = "Kebijakan privasi",
        sections = listOf(
            InfoSection(
                "Tanpa akun & tanpa server",
                "Diqot tidak memiliki akun, iklan, analitik, atau server. Jadwal sholat, kalender, arah kiblat, tasbih, dan bacaan diproses di perangkat. Satu-satunya permintaan keluar untuk fitur inti adalah nama tempat: koordinat lokasi dikirim ke layanan alamat perangkat (Geocoder) dan OpenStreetMap (Nominatim) saat lokasi diperbarui; saat offline dipakai Geocoder perangkat atau \"Lokasi saat ini\".",
            ),
            InfoSection(
                "Data yang tersimpan di perangkat",
                "Pengaturan, favorit, bookmark, riwayat bacaan, daftar majelis, dan catatan sholat harian disimpan lokal di perangkat dalam DataStore dan terhapus bila aplikasi dihapus atau data aplikasi dibersihkan.",
            ),
            InfoSection(
                "Izin yang dipakai",
                "Lokasi: diambil otomatis saat aplikasi dibuka dan kembali ke depan untuk menghitung jadwal sholat serta arah kiblat di perangkat; koordinat hanya dikirim untuk mengambil nama tempat dari Geocoder perangkat & OpenStreetMap (Nominatim). Notifikasi: untuk pengingat adzan dan waktu sholat. Alarm exact: agar pengingat berbunyi tepat waktu. Terima boot & waktu: untuk menjadwalkan ulang alarm setelah ponsel dinyalakan atau zona waktu berubah.",
            ),
            InfoSection(
                "Cadangan lokal",
                "Cadangan dibuat sebagai file JSON di lokasi yang kamu pilih sendiri melalui penyimpanan dokumen Android. File itu sepenuhnya milikmu dan tidak diunggah ke mana pun.",
            ),
            InfoSection(
                "Menghapus data",
                "Gunakan Pengaturan → Data untuk menghapus riwayat bacaan, catatan sholat harian, atau membersihkan cache, atau hapus data aplikasi melalui Pengaturan Android untuk menghapus semuanya.",
            ),
        ),
    )
}

private data class LicenseDoc(val title: String, val subtitle: String, val assetPath: String)

private val LicenseDocs = listOf(
    LicenseDoc("Font Plus Jakarta Sans", "SIL Open Font License 1.1", "plus-jakarta-sans-OFL.txt"),
    LicenseDoc("Font Amiri", "SIL Open Font License 1.1", "amiri-OFL.txt"),
    LicenseDoc("Font Scheherazade New", "SIL Open Font License 1.1", "scheherazade-new-OFL.txt"),
    LicenseDoc("Ikon Moving Icons", "MIT License", "MovingIcons-LICENSE.txt"),
    LicenseDoc("Ikon Lucide", "ISC License", "Lucide-LICENSE.txt"),
    LicenseDoc("Ikon tasbih IconOven", "MIT License · via Iconify", "IconOven-NOTICE.txt"),
    LicenseDoc("Backdrop / AndroidLiquidGlass", "Apache License 2.0 · 2.0.2", "AndroidLiquidGlass-Backdrop-APACHE-2.0.txt"),
    LicenseDoc("Catatan adaptasi Backdrop", "NOTICE", "AndroidLiquidGlass-Backdrop-NOTICE.txt"),
    LicenseDoc("Shapes / Kyant0", "Apache License 2.0 · 1.2.1", "Kyant0-Shapes-APACHE-2.0.txt"),
    LicenseDoc("Catatan adaptasi Shapes", "NOTICE", "Kyant0-Shapes-NOTICE.txt"),
    LicenseDoc("Ilustrasi Storyset", "Gratis dengan atribusi · storyset.com", "illustrations/storyset/ATTRIBUTION.txt"),
    LicenseDoc("Lisensi Storyset", "Syarat penggunaan · storyset.com/terms", "illustrations/storyset/LICENSE-storyset.txt"),
    LicenseDoc("Data peta OpenStreetMap", "© OpenStreetMap contributors · ODbL 1.0", "OpenStreetMap-ATTRIBUTION.txt"),
)

@Composable
internal fun SettingsLicensesPage() {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    var selectedTitle by remember { mutableStateOf<String?>(null) }
    var selectedBody by remember { mutableStateOf("") }

    SettingsSubpage(title = "Lisensi sumber terbuka") {
        SettingsGroupCard {
            LicenseDocs.forEachIndexed { index, doc ->
                SettingsNavRow(
                    icon = DiqotIcons.Info,
                    title = doc.title,
                    subtitle = doc.subtitle,
                    onClick = {
                        selectedTitle = doc.title
                        selectedBody = runCatching {
                            context.assets.open(doc.assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
                        }.getOrDefault("Berkas lisensi tidak ditemukan.")
                    },
                )
                if (index < LicenseDocs.lastIndex) SettingsGroupDivider()
            }
        }
        Text(
            text = "Teks lisensi lengkap tersimpan di dalam aplikasi dan dapat dibuka dengan mengetuk salah satu baris di atas.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    val title = selectedTitle
    if (title != null) {
        DiqotBottomSheet(onDismissRequest = { selectedTitle = null }) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .background(colors.canvas, DiqotShapes.Md)
                    .padding(12.dp),
            ) {
                Text(
                    text = selectedBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            DiqotTonalButton(
                text = "Tutup",
                onClick = { selectedTitle = null },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
        }
    }
}
