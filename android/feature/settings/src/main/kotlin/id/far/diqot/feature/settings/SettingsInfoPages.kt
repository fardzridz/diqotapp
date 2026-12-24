package id.far.diqot.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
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
                "Diambil saat aplikasi dibuka / kembali ke depan. Perbarui manual di Pengaturan → Lokasi.",
            ),
            InfoSection(
                "Jadwal sholat",
                "Pilih Indonesia, Falak atau metode lain di Pengaturan → Waktu Sholat. Jam ringkas dibulatkan ke menit terdekat. Alarm mengikuti detik jadwal lengkap. Jadwal lengkap dibuka dari pil \"Menuju …\" di Beranda.",
            ),
            InfoSection(
                "Notifikasi tidak muncul",
                "Izinkan Notifikasi & Alarm tepat waktu di Pengaturan → Diagnostik, lalu atur baterai ke Tidak dibatasi. Uji lewat tombol Tes notifikasi adzan.",
            ),
            InfoSection(
                "Kalender & arah kiblat",
                "Ketuk tanggal Hijriah di Beranda untuk Kalender. Kiblat dibuka dari ikon Kiblat; gerakkan ponsel membentuk angka 8 bila akurasi rendah.",
            ),
            InfoSection(
                "Buku Sholawat & kumpulan",
                "Unduh paket konten di Pengaturan → Data → Paket Konten Majmuk. Favorit, riwayat, kumpulan, dan catatan tersimpan lokal dan ikut cadangan.",
            ),
            InfoSection(
                "Cadangan",
                "Pengaturan → Data → Simpan cadangan. Pulihkan semua data atau pengaturan saja dari file JSON.",
            ),
            InfoSection(
                "Widget jadwal sholat",
                "Tahan layar utama → Widget → cari \"Jadwal Sholat\" dari Diqot.",
            ),
            InfoSection(
                "Menghemat performa",
                "Pengaturan → Performa → pilih Hemat atau jalankan Tes ponsel.",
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
                "Jadwal sholat",
                "Dihitung offline oleh Rust core dari lokasi, ketinggian, zona waktu, dan metode terpilih. Semua parameter adalah pembanding, bukan acuan resmi.",
            ),
            InfoSection(
                "Kalender",
                "Hijriah Umm al-Qura (1300–1600 H), pasaran Jawa (jangkar 17 Agustus 1945 = Jumat Legi), dan hari besar Islam.",
            ),
            InfoSection(
                "Arah kiblat",
                "Bearing lingkaran besar dari Utara sejati ke Ka'bah (21,4225° LU · 39,8262° BT) dengan koreksi deklinasi magnetik.",
            ),
            InfoSection(
                "Paket konten Majmuk",
                "5 kategori terpisah (Sholawat Lengkap, Kitab Maulid, Mahallul Qiyam, Rotib, Yasin & Tahlil) diunduh dari manifest GitHub, diverifikasi SHA-256, lalu divalidasi Rust. Pembaruan menggabungkan bacaan baru tanpa menghapus bacaan lama.",
            ),
            InfoSection(
                "Nama tempat",
                "Desa/kelurahan dari OpenStreetMap (© OpenStreetMap contributors, ODbL 1.0); kecamatan & kabupaten/kota dari Geocoder perangkat.",
            ),
            InfoSection(
                "Lisensi pihak ketiga",
                "Font Plus Jakarta Sans, Amiri, Scheherazade New (OFL 1.1); ikon Moving Icons, Lucide, IconOven; Backdrop & Shapes (Apache 2.0); ilustrasi Storyset (atribusi). Detail di Info Diqot → Lisensi sumber terbuka.",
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
                "Tanpa akun & iklan",
                "Diqot tidak memiliki akun, iklan, atau analitik. Jadwal, kalender, kiblat, tasbih, dan bacaan diproses di perangkat.",
            ),
            InfoSection(
                "Nama tempat",
                "Saat lokasi diperbarui, koordinat dikirim ke Geocoder perangkat & OpenStreetMap (Nominatim) hanya untuk mengambil nama tempat. Offline: memakai Geocoder perangkat atau \"Lokasi saat ini\".",
            ),
            InfoSection(
                "Data di perangkat",
                "Pengaturan, favorit, bookmark, riwayat, kumpulan, catatan, dan tasbih tersimpan lokal; terhapus bila data aplikasi dihapus.",
            ),
            InfoSection(
                "Izin",
                "Lokasi: jadwal sholat & kiblat. Notifikasi: pengingat adzan. Alarm tepat waktu: agar pengingat tidak tertunda.",
            ),
            InfoSection(
                "Pembaruan aplikasi",
                "Diqot memeriksa rilis di GitHub secara berkala dan memberi tahu jika ada versi baru. APK diunduh setelah kamu setujui. Android meminta konfirmasi sebelum memasang pembaruan.",
            ),
            InfoSection(
                "Cadangan & hapus data",
                "Cadangan JSON kamu simpan sendiri di perangkat. Hapus riwayat/catatan di Pengaturan → Data, atau hapus data aplikasi lewat setelan Android.",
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
            text = "Teks lisensi tersimpan di dalam aplikasi — ketuk salah satu baris untuk membuka.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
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
                    .background(colors.surfaceMuted, DiqotShapes.Md)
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
