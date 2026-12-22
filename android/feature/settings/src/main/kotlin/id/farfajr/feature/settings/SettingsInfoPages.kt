package id.farfajr.feature.settings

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
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrBottomSheet
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.sholawat.SholawatCatalog

private data class InfoSection(val title: String, val body: String)

@Composable
private fun InfoSectionsPage(title: String, sections: List<InfoSection>) {
    val colors = FarFajrTheme.colors
    SettingsSubpage(title = title) {
        sections.forEach { section ->
            FarFajrCard(
                shape = FarFajrShapes.Lg,
                contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W700),
                    color = colors.textPrimary,
                )
                Text(
                    text = section.body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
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
                "Mengatur lokasi",
                "Buka Pengaturan → Lokasi. Ketuk \"Gunakan lokasi GPS\" untuk mengambil koordinat perangkat, atau isi nama, lintang, bujur, ketinggian, dan zona waktu secara manual lalu ketuk Simpan. Nama lokasi generik akan dilengkapi otomatis oleh layanan alamat perangkat.",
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
                "Tahan area kosong di layar utama ponsel, pilih Widget/Widgets, cari \"Jadwal Sholat\" dari far-fajr, lalu letakkan di layar utama. Widget menampilkan waktu sholat berikutnya, hitung mundur, progres menuju waktu berikutnya, lima waktu hari ini, dan tanggal Hijriah. Ketuk widget untuk membuka aplikasi; widget diperbarui otomatis saat waktu sholat tiba dan saat pengaturan lokasi atau format jam berubah.",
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
                "Buku Sholawat",
                "Paket konten lokal buku-sholawat-id-v1.json dibaca dan divalidasi oleh Rust core (sholawat-engine). Edisi awal berisi 8 bacaan berstatus draf; transliterasi dan terjemahan belum direview ahli. Detail paket dapat dilihat di Pengaturan → Data → Paket Buku Sholawat.",
            ),
            InfoSection(
                "Lisensi pihak ketiga",
                "Font Inter, Amiri, dan Scheherazade New (SIL Open Font License 1.1), komponen kaca Liquid Glass yang diadaptasi dari AndroidLiquidGlass/Backdrop 2.0.2 (Apache License 2.0), serta bentuk sudut halus dari Shapes 1.2.1 (Apache License 2.0). Teks lisensi lengkap ada di Pengaturan → Info far-fajr → Lisensi sumber terbuka.",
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
                "far-fajr tidak memiliki akun, iklan, analitik, atau server. Aplikasi tidak mengirim data pengguna ke mana pun. Semua fitur inti bekerja offline.",
            ),
            InfoSection(
                "Data yang tersimpan di perangkat",
                "Pengaturan, favorit, bookmark, riwayat bacaan, daftar majelis, dan catatan sholat harian disimpan lokal di perangkat dalam DataStore dan terhapus bila aplikasi dihapus atau data aplikasi dibersihkan.",
            ),
            InfoSection(
                "Izin yang dipakai",
                "Lokasi: hanya saat kamu menekan tombol GPS untuk mengambil koordinat. Notifikasi: untuk pengingat waktu sholat. Alarm exact: agar pengingat tepat waktu. Terima boot & waktu: untuk menjadwalkan ulang alarm setelah ponsel dinyalakan atau zona waktu berubah.",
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

@Composable
internal fun SettingsPackagePage(
    catalog: SholawatCatalog?,
    onOpenSources: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    SettingsSubpage(title = "Paket Buku Sholawat") {
        if (catalog == null) {
            FarFajrCard(
                shape = FarFajrShapes.Lg,
                contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Paket konten belum dimuat",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Buka tab Sholawat sekali agar paket konten dari aset aplikasi dimuat. Setelah itu detail paket tampil di sini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
            return@SettingsSubpage
        }
        val info = catalog.info
        val readings = remember(catalog) { catalog.readings() }
        FarFajrCard(
            shape = FarFajrShapes.Lg,
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = info.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W700),
                color = colors.textPrimary,
            )
            Text(
                text = "ID ${info.packageId} · versi ${info.packageVersion} · skema v${info.schemaVersion}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = colors.textSecondary,
            )
            PackageInfoRow("Diperbarui", info.updatedAt)
            PackageInfoRow("Bahasa", info.locale)
            PackageInfoRow("Jumlah", "${info.readingCount} bacaan · ${info.passageCount} potongan")
            if (info.notes.isNotBlank()) {
                Text(
                    text = info.notes,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = colors.textSecondary,
                )
            }
        }

        SettingsSectionHeader(
            title = "Daftar bacaan",
            subtitle = "Status verifikasi mengikuti paket konten lokal.",
        )
        SettingsGroupCard {
            readings.forEachIndexed { index, reading ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = reading.title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W500),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${reading.jenis?.label ?: reading.kind.label} · ${reading.passageCount} potongan · ${reading.verification.label}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = colors.textSecondary,
                    )
                }
                if (index < readings.lastIndex) SettingsGroupDivider()
            }
        }
        Text(
            text = "Bacaan berstatus Draf belum direview ahli. Teks lengkap karya besar dan audio menyusul setelah kurasi dan lisensi jelas.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Database,
                title = "Sumber & atribusi data",
                subtitle = "Cara paket konten dan jadwal dihasilkan",
                onClick = onOpenSources,
            )
        }
    }
}

@Composable
private fun PackageInfoRow(label: String, value: String) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W600),
            color = colors.textPrimary,
        )
    }
}

private data class LicenseDoc(val title: String, val subtitle: String, val assetPath: String)

private val LicenseDocs = listOf(
    LicenseDoc("Font Inter", "SIL Open Font License 1.1", "inter-OFL.txt"),
    LicenseDoc("Font Amiri", "SIL Open Font License 1.1", "amiri-OFL.txt"),
    LicenseDoc("Font Scheherazade New", "SIL Open Font License 1.1", "scheherazade-new-OFL.txt"),
    LicenseDoc("Backdrop / AndroidLiquidGlass", "Apache License 2.0 · 2.0.2", "AndroidLiquidGlass-Backdrop-APACHE-2.0.txt"),
    LicenseDoc("Catatan adaptasi Backdrop", "NOTICE", "AndroidLiquidGlass-Backdrop-NOTICE.txt"),
    LicenseDoc("Shapes / Kyant0", "Apache License 2.0 · 1.2.1", "Kyant0-Shapes-APACHE-2.0.txt"),
    LicenseDoc("Catatan adaptasi Shapes", "NOTICE", "Kyant0-Shapes-NOTICE.txt"),
)

@Composable
internal fun SettingsLicensesPage() {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    var selectedTitle by remember { mutableStateOf<String?>(null) }
    var selectedBody by remember { mutableStateOf("") }

    SettingsSubpage(title = "Lisensi sumber terbuka") {
        SettingsGroupCard {
            LicenseDocs.forEachIndexed { index, doc ->
                SettingsNavRow(
                    icon = FarFajrIcons.Info,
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
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    val title = selectedTitle
    if (title != null) {
        FarFajrBottomSheet(onDismissRequest = { selectedTitle = null }) {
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
                    .background(colors.canvas, FarFajrShapes.Md)
                    .padding(12.dp),
            ) {
                Text(
                    text = selectedBody,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                    color = colors.textSecondary,
                )
            }
            FarFajrTonalButton(
                text = "Tutup",
                onClick = { selectedTitle = null },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
        }
    }
}
