package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotSwitch
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.sholawat.MajmukPackActions
import id.far.diqot.core.sholawat.MajmukPackStage
import id.far.diqot.core.sholawat.MajmukPackTask
import id.far.diqot.core.sholawat.MajmukPackUi
import id.far.diqot.core.sholawat.MajmukPacks
import id.far.diqot.core.sholawat.MajmukPacksUiState
import id.far.diqot.core.sholawat.SholawatCatalog
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Halaman Pengaturan → Data → Paket Konten Majmuk: kelola 5 paket kategori terpisah. */
@Composable
internal fun SettingsMajmukPackPage(
    catalog: SholawatCatalog?,
    packs: MajmukPacksUiState,
    actions: MajmukPackActions,
    onOpenSources: () -> Unit,
) {
    val colors = DiqotTheme.colors
    var notice by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<SholawatKind?>(null) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_500L)
            notice = null
        }
    }

    SettingsSubpage(title = "Paket Konten Majmuk") {
        DiqotCard(
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DiqotOverline(text = "Paket konten Majmuk")
                Text(
                    text = "Setiap kategori diunduh sebagai paket terpisah. Pembaruan menggabungkan " +
                        "bacaan baru dan memperbarui bacaan ber-ID sama tanpa menghapus bacaan lama, " +
                        "kecuali penghapusan resmi lewat manifest.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Perbarui otomatis",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Cek manifest saat tab Majmuk dibuka dan perbarui paket yang sudah terpasang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Spacer(Modifier.width(DiqotSpacing.Sm))
                DiqotSwitch(
                    checked = packs.autoUpdate,
                    onCheckedChange = actions.setAutoUpdate,
                )
            }
            DiqotTonalButton(
                text = if (packs.checking) "Memeriksa pembaruan…" else "Cek pembaruan semua paket",
                icon = DiqotIcons.Refresh,
                enabled = !packs.checking,
                onClick = {
                    notice = null
                    actions.checkUpdates { result ->
                        notice = result.fold(
                            onSuccess = { it },
                            onFailure = { it.message?.takeIf { msg -> msg.isNotBlank() } ?: "Gagal memeriksa pembaruan." },
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (notice != null) {
                Text(
                    text = notice.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        SettingsSectionHeader(
            title = "Daftar paket",
            subtitle = "Ketuk Unduh paket untuk membuka kategori; paket yang belum terpasang tidak memakai penyimpanan.",
        )
        MajmukPacks.all.forEach { descriptor ->
            val pack = packs.forKind(descriptor.kind)
            MajmukPackSettingsCard(
                pack = pack,
                onInstall = { actions.install(descriptor.kind) },
                onDelete = { pendingDelete = descriptor.kind },
            )
        }

        if (catalog != null) {
            Text(
                text = "Total bacaan terpasang saat ini: ${catalog.readings().size} bacaan.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Database,
                title = "Sumber & atribusi data",
                subtitle = "Cara paket konten dan jadwal dihasilkan",
                onClick = onOpenSources,
            )
        }
        Text(
            text = "Semua paket berupa data JSON (bukan kode), diverifikasi ukuran + SHA-256 lalu " +
                "divalidasi Rust sebelum dipakai. Paket konten tidak ikut cadangan lokal; pengaturan, " +
                "favorit, riwayat, kumpulan, dan catatan pribadimu tetap ikut cadangan.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    pendingDelete?.let { kind ->
        val descriptor = MajmukPacks.forKind(kind)
        val baseline = descriptor.baselineBundled
        DiqotConfirmDialog(
            title = if (baseline) "Kembalikan ke bawaan?" else "Hapus paket ${descriptor.title}?",
            message = if (baseline) {
                "Paket ${descriptor.title} akan kembali memakai versi bawaan aplikasi. " +
                    "Favorit, riwayat, kumpulan, dan catatan pribadimu tetap tersimpan."
            } else {
                "\"${descriptor.title}\" akan dihapus dari perangkat. Bacaan dari paket ini tidak " +
                    "tampil lagi di Majmuk; favorit, riwayat, kumpulan, dan catatan pribadimu tetap tersimpan."
            },
            confirmLabel = if (baseline) "Kembalikan" else "Hapus paket",
            destructive = true,
            onConfirm = {
                pendingDelete = null
                actions.deletePack(kind)
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun MajmukPackSettingsCard(
    pack: MajmukPackUi,
    onInstall: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val descriptor = pack.descriptor
    val busy = pack.busy
    val failed = pack.failed
    val status = if (pack.installed) {
        buildString {
            if (pack.bundledBaseline) append("Bawaan aplikasi · ")
            append("v${pack.installedVersion.orEmpty()} · ${pack.readingCount} bacaan")
            val date = pack.updatedAt.ifBlank { pack.releasedAt }
            if (date.isNotBlank()) append(" · $date")
        }
    } else {
        "Belum terunduh"
    }
    val showInstall = !pack.installed || pack.updateAvailable || failed != null
    val showDelete = pack.installed && (!descriptor.baselineBundled || !pack.bundledBaseline)

    DiqotCard(
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = descriptor.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        if (pack.updateAvailable && pack.latestVersion != null) {
            Text(
                text = "Pembaruan tersedia: v${pack.latestVersion}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.primary,
            )
        }
        when (val task = pack.task) {
            is MajmukPackTask.Running -> SettingsPackProgress(task)
            is MajmukPackTask.Failed -> Text(
                text = task.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
            null -> Unit
        }
        if (showInstall) {
            DiqotTonalButton(
                text = when {
                    busy -> "Mengunduh paket…"
                    failed != null -> "Coba lagi"
                    !pack.installed -> "Unduh paket"
                    pack.latestVersion != null -> "Perbarui ke v${pack.latestVersion}"
                    else -> "Perbarui"
                },
                icon = if (busy) null else DiqotIcons.Download,
                enabled = !busy,
                onClick = onInstall,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (showDelete) {
            DiqotTonalButton(
                text = if (descriptor.baselineBundled) "Kembalikan ke bawaan" else "Hapus paket",
                icon = DiqotIcons.Trash,
                enabled = !busy,
                containerColor = colors.surfaceMuted,
                contentColor = colors.error,
                onClick = onDelete,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingsPackProgress(task: MajmukPackTask.Running) {
    val colors = DiqotTheme.colors
    val label = when (task.stage) {
        MajmukPackStage.FetchingManifest -> "Mengambil informasi paket…"
        MajmukPackStage.Downloading -> "Mengunduh paket konten…"
        MajmukPackStage.Verifying -> "Memeriksa paket konten…"
        MajmukPackStage.Merging -> "Menggabungkan paket konten…"
    }
    val barModifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(DiqotShapes.Pill)
    val fraction = task.fraction
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
    )
    if (task.stage == MajmukPackStage.Downloading && fraction != null) {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = barModifier,
            color = colors.primary,
            trackColor = colors.surfaceInset,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
        )
        val percent = (fraction * 100f).roundToInt()
        Text(
            text = "$percent% · ${formatSettingsPackSize(task.bytesRead)} / ${formatSettingsPackSize(task.totalBytes)}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
    } else {
        LinearProgressIndicator(
            modifier = barModifier,
            color = colors.primary,
            trackColor = colors.surfaceInset,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
        )
    }
}

private fun formatSettingsPackSize(bytes: Long): String = when {
    bytes <= 0L -> "0 KB"
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576f)
    bytes >= 1_024L -> "%.0f KB".format(bytes / 1_024f)
    else -> "$bytes B"
}
