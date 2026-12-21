package id.farfajr.feature.settings

import android.content.Context
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrConfirmDialog
import id.farfajr.core.preferences.DataSettings
import id.farfajr.core.sholawat.SholawatCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private data class StorageUsage(
    val apkBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long,
) {
    /** Paket konten sudah termasuk di dalam APK, jadi tidak dijumlahkan terpisah. */
    val totalBytes: Long get() = apkBytes + dataBytes + cacheBytes
}

private data class StorageSnapshot(
    val usage: StorageUsage,
    val freeGb: Double,
)

private fun dirSizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

private fun readStorageSnapshot(context: Context): StorageSnapshot {
    val apkBytes = runCatching { File(context.applicationInfo.sourceDir).length() }.getOrDefault(0L)
    val dataBytes = dirSizeBytes(context.filesDir) + dirSizeBytes(File(context.dataDir, "shared_prefs"))
    val cacheBytes = dirSizeBytes(context.cacheDir)
    val freeGb = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    }.getOrDefault(0.0)
    return StorageSnapshot(StorageUsage(apkBytes, dataBytes, cacheBytes), freeGb)
}

private fun formatBytes(bytes: Long, locale: Locale): String = when {
    bytes >= 1_048_576L -> String.format(locale, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(locale, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

@Composable
internal fun SettingsDataPage(
    dataSettings: DataSettings,
    catalog: SholawatCatalog?,
    onUpdateData: (DataSettings) -> Unit,
    onOpenPackage: () -> Unit,
    onClearHistory: () -> Unit,
    onClearPrayerTracker: () -> Unit,
    onBackup: () -> Unit,
    onRestore: (settingsOnly: Boolean) -> Unit,
    onNotice: (UiMessage) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    val localeId = remember { Locale("id", "ID") }
    val scope = rememberCoroutineScope()
    var refreshToken by remember { mutableIntStateOf(0) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearTrackerDialog by remember { mutableStateOf(false) }
    var storageSnapshot by remember { mutableStateOf<StorageSnapshot?>(null) }
    LaunchedEffect(refreshToken) {
        storageSnapshot = withContext(Dispatchers.IO) { readStorageSnapshot(context) }
    }
    val usage = storageSnapshot?.usage
    val freeGb = storageSnapshot?.freeGb ?: 0.0
    val packageInfo = catalog?.info

    SettingsSubpage(title = "Data") {
        FarFajrCard(
            shape = RoundedCornerShape(FarFajrRadius.Lg),
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Penyimpanan",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W600),
                color = colors.textPrimary,
            )
            Text(
                text = usage?.let { "${formatBytes(it.totalBytes, localeId)} dipakai far-fajr" }
                    ?: "Menghitung penyimpanan…",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W800),
                color = colors.textPrimary,
            )
            val segments = usage?.let { current ->
                listOf(
                    Triple(current.apkBytes, colors.primary, "Aplikasi + paket konten"),
                    Triple(current.dataBytes, colors.heroAccent, "Data lokal"),
                    Triple(current.cacheBytes, colors.surfaceInset, "Cache aplikasi"),
                ).filter { it.first > 0L }
            }.orEmpty()
            if (segments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val total = segments.sumOf { it.first }.coerceAtLeast(1L).toFloat()
                    segments.forEach { segment ->
                        Box(
                            modifier = Modifier
                                .weight((segment.first / total).coerceAtLeast(0.02f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(FarFajrRadius.Pill))
                                .background(segment.second),
                        )
                    }
                }
                segments.forEach { segment ->
                    StorageLegendRow(
                        color = segment.second,
                        label = segment.third,
                        size = formatBytes(segment.first, localeId),
                    )
                }
            }
            Text(
                text = when {
                    storageSnapshot == null -> "Menghitung ruang kosong…"
                    freeGb > 0.0 -> String.format(localeId, "± %.1f GB kosong di ponsel", freeGb)
                    else -> "Ruang kosong tidak terbaca"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = colors.textSecondary,
            )
        }

        SettingsSectionHeader(title = "Konten")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Book,
                title = "Paket Buku Sholawat",
                subtitle = "Lihat isi, versi, dan status verifikasi",
                trailingText = if (packageInfo != null) {
                    "${packageInfo.readingCount} bacaan · v${packageInfo.packageVersion}"
                } else {
                    "Belum dimuat"
                },
                onClick = onOpenPackage,
            )
        }

        SettingsSectionHeader(title = "Cache")
        SettingsGroupCard {
            SettingsDestructiveRow(
                icon = FarFajrIcons.Trash,
                title = "Bersihkan cache aplikasi",
                subtitle = "Cache saat ini ${usage?.let { formatBytes(it.cacheBytes, localeId) } ?: "…"}",
                onClick = {
                    val before = usage?.cacheBytes ?: 0L
                    scope.launch {
                        val cleared = withContext(Dispatchers.IO) {
                            runCatching {
                                context.cacheDir.listFiles().orEmpty().all { it.deleteRecursively() }
                            }.getOrDefault(false)
                        }
                        refreshToken++
                        onNotice(
                            if (cleared) {
                                UiMessage("Cache dibersihkan (${formatBytes(before, localeId)}).", isError = false)
                            } else {
                                UiMessage("Cache tidak dapat dibersihkan.", isError = true)
                            }
                        )
                    }
                },
            )
        }

        SettingsSectionHeader(title = "Cadangan")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Cloud,
                title = "Simpan cadangan ke file",
                subtitle = "Pengaturan, Buku Sholawat, dan catatan sholat harian",
                onClick = onBackup,
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Refresh,
                title = "Pulihkan dari file",
                subtitle = "Ganti pengaturan, data Buku Sholawat & catatan sholat",
                onClick = { onRestore(false) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.List,
                title = "Impor pengaturan saja",
                subtitle = "Hanya pengaturan; data Buku Sholawat & catatan sholat tidak diubah",
                onClick = { onRestore(true) },
            )
        }
        Text(
            text = "Cadangan berupa file JSON yang kamu simpan sendiri di perangkat. Tidak ada data yang dikirim ke server.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        SettingsSectionHeader(title = "Riwayat")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.Book,
                title = "Simpan riwayat bacaan",
                subtitle = "Catat bacaan yang baru dibuka",
                checked = dataSettings.saveReadingHistory,
                onCheckedChange = { onUpdateData(dataSettings.copy(saveReadingHistory = it)) },
            )
            SettingsGroupDivider()
            SettingsDestructiveRow(
                icon = FarFajrIcons.Trash,
                title = "Hapus riwayat bacaan…",
                onClick = { showClearHistoryDialog = true },
            )
            SettingsGroupDivider()
            SettingsDestructiveRow(
                icon = FarFajrIcons.Trash,
                title = "Hapus catatan sholat harian…",
                onClick = { showClearTrackerDialog = true },
            )
        }
        Text(
            text = "Jika riwayat dibaca mati, bacaan yang dibuka tidak dicatat. Favorit, bookmark, dan daftar majelis tidak terpengaruh. Catatan sholat harian disimpan lokal dan ikut tersimpan di cadangan.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    if (showClearHistoryDialog) {
        FarFajrConfirmDialog(
            title = "Hapus riwayat bacaan?",
            message = "Semua riwayat bacaan yang tercatat di perangkat ini akan dihapus. Favorit dan bookmark tidak ikut terhapus.",
            confirmLabel = "Hapus riwayat",
            destructive = true,
            onConfirm = {
                showClearHistoryDialog = false
                onClearHistory()
            },
            onDismiss = { showClearHistoryDialog = false },
        )
    }

    if (showClearTrackerDialog) {
        FarFajrConfirmDialog(
            title = "Hapus catatan sholat harian?",
            message = "Semua catatan sholat harian yang tersimpan di perangkat ini akan dihapus.",
            confirmLabel = "Hapus catatan",
            destructive = true,
            onConfirm = {
                showClearTrackerDialog = false
                onClearPrayerTracker()
            },
            onDismiss = { showClearTrackerDialog = false },
        )
    }
}

@Composable
private fun StorageLegendRow(color: Color, label: String, size: String) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = size,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontFeatureSettings = "tnum",
            ),
            color = colors.textPrimary,
        )
    }
}
