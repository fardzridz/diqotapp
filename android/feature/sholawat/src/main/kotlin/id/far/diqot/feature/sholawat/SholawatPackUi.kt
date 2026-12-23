package id.far.diqot.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotGlassCircleButton
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.sholawat.MajmukPackStage
import id.far.diqot.core.sholawat.MajmukPackTask
import id.far.diqot.core.sholawat.MajmukPackUi
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Format ukuran byte untuk paket konten (KB/MB). */
internal fun formatMajmukPackSize(bytes: Long): String = when {
    bytes <= 0L -> "0 KB"
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576f)
    bytes >= 1_024L -> "%.0f KB".format(bytes / 1_024f)
    else -> "$bytes B"
}

internal fun packTaskStageLabel(stage: MajmukPackStage): String = when (stage) {
    MajmukPackStage.FetchingManifest -> "Mengambil informasi paket…"
    MajmukPackStage.Downloading -> "Mengunduh paket konten…"
    MajmukPackStage.Verifying -> "Memeriksa paket konten…"
    MajmukPackStage.Merging -> "Menggabungkan paket konten…"
}

/**
 * Kartu gate ringkas untuk kategori yang paketnya belum terunduh: ikon + judul + satu baris
 * penjelasan + tombol unduh. Dipakai semua kategori (termasuk Sholawat Lengkap).
 */
@Composable
internal fun SholawatPackGate(
    kind: SholawatKind,
    info: SholawatKindInfo,
    pack: MajmukPackUi,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val busy = pack.busy
    val task = pack.task
    val failed = pack.failed
    DiqotCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiqotIconTile(
                icon = kindIcon(kind),
                size = DiqotIconTileSize.Medium,
            )
            Spacer(Modifier.width(DiqotSpacing.Sm))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Paket ${info.title} belum terunduh",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Unduh sekali untuk membuka daftar bacaan kategori ini. Setelah terpasang bisa dibaca offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        when (task) {
            is MajmukPackTask.Running -> {
                Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs)) {
                    Text(
                        text = packTaskStageLabel(task.stage),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    PackTaskProgressInline(task)
                }
            }
            is MajmukPackTask.Failed -> Text(
                text = task.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
            null -> Unit
        }
        DiqotPrimaryButton(
            text = when {
                busy -> "Mengunduh paket…"
                failed != null -> "Coba lagi"
                else -> "Unduh paket ${info.title}"
            },
            icon = if (busy) null else DiqotIcons.Download,
            loading = busy,
            enabled = !busy,
            onClick = onInstall,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Butuh koneksi internet. Data diunduh dari GitHub.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
    }
}

/**
 * Tombol ikon paket di kanan top bar (di samping tombol +): membuka sheet info versi paket,
 * cek pembaruan, dan hapus paket. Titik kecil di pojok menandai bila ada pembaruan tersedia.
 */
@Composable
internal fun SholawatPackTopBarButton(
    pack: MajmukPackUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        DiqotGlassCircleButton(
            icon = DiqotIcons.Refresh,
            contentDescription = "Info paket ${pack.descriptor.title} dan pembaruan",
            tint = if (pack.updateAvailable) colors.primary else colors.textPrimary,
            onClick = onClick,
        )
        if (pack.updateAvailable) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(10.dp)
                    .clip(DiqotShapes.Circle)
                    .background(colors.primary),
            )
        }
    }
}

/** Sheet info paket: versi terpasang, status pembaruan, cek pembaruan, perbarui, hapus. */
@Composable
internal fun SholawatPackInfoSheet(
    pack: MajmukPackUi,
    onDismiss: () -> Unit,
    onInstall: () -> Unit,
    onCheckUpdates: (onResult: (Result<String>) -> Unit) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val descriptor = pack.descriptor
    val busy = pack.busy
    val failed = pack.failed
    var notice by remember { mutableStateOf<String?>(null) }
    var confirmVisible by remember { mutableStateOf(false) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_500L)
            notice = null
        }
    }
    val installedVersion = pack.installedVersion
    val date = pack.updatedAt.ifBlank { pack.releasedAt }
    val latestLine = when {
        pack.latestVersion == null -> "Versi terbaru belum dicek."
        pack.updateAvailable -> "Pembaruan tersedia: v${pack.latestVersion}"
        else -> "Sudah versi terbaru (v${pack.latestVersion})."
    }

    DiqotBottomSheet(
        onDismissRequest = onDismiss,
        scrollable = true,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiqotIconTile(
                icon = kindIcon(pack.kind),
                size = DiqotIconTileSize.Small,
            )
            Spacer(Modifier.width(DiqotSpacing.Sm))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = descriptor.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (pack.installed) "Paket konten terpasang" else "Belum terunduh",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        DiqotCard(
            color = colors.surfaceMuted,
            elevated = false,
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
        ) {
            DiqotOverline(text = "Versi paket")
            Text(
                text = if (installedVersion != null) {
                    "Terpasang: v$installedVersion · ${pack.readingCount} bacaan · ${pack.passageCount} potongan"
                } else {
                    "Belum ada versi terpasang."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
            )
            if (date.isNotBlank()) {
                Text(
                    text = "Diperbarui: $date",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Text(
                text = latestLine,
                style = MaterialTheme.typography.bodySmall,
                color = if (pack.updateAvailable) colors.primary else colors.textSecondary,
            )
            if (pack.notes.isNotBlank()) {
                Text(
                    text = pack.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }
        }

        when (val task = pack.task) {
            is MajmukPackTask.Running -> Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs)) {
                Text(
                    text = packTaskStageLabel(task.stage),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                PackTaskProgressInline(task)
            }
            is MajmukPackTask.Failed -> Text(
                text = task.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
            null -> Unit
        }

        if (pack.updateAvailable || failed != null) {
            DiqotPrimaryButton(
                text = when {
                    busy -> "Mengunduh paket…"
                    failed != null -> "Coba lagi"
                    pack.latestVersion != null -> "Perbarui ke v${pack.latestVersion}"
                    else -> "Perbarui paket"
                },
                icon = if (busy) null else DiqotIcons.Download,
                loading = busy,
                enabled = !busy,
                onClick = {
                    notice = null
                    onInstall()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        DiqotTonalButton(
            text = "Cek pembaruan",
            icon = DiqotIcons.Refresh,
            enabled = !busy,
            onClick = {
                notice = null
                onCheckUpdates { result ->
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

        if (pack.installed) {
            DiqotTonalButton(
                text = "Hapus paket",
                icon = DiqotIcons.Trash,
                enabled = !busy,
                containerColor = colors.surfaceMuted,
                contentColor = colors.error,
                onClick = { confirmVisible = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        DiqotTonalButton(
            text = "Tutup",
            enabled = !busy,
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (confirmVisible) {
        DiqotConfirmDialog(
            title = "Hapus paket ${descriptor.title}?",
            message = "Bacaan dari paket ini tidak tampil lagi di Majmuk. Favorit, riwayat, " +
                "kumpulan, dan catatan pribadimu tetap tersimpan dan muncul kembali bila " +
                "paket diunduh lagi.",
            confirmLabel = "Hapus paket",
            destructive = true,
            onConfirm = {
                confirmVisible = false
                onDismiss()
                onDelete()
            },
            onDismiss = { confirmVisible = false },
        )
    }
}

@Composable
internal fun PackTaskProgressCard(
    task: MajmukPackTask.Running,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    DiqotCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        Text(
            text = packTaskStageLabel(task.stage),
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
        )
        PackTaskProgressInline(task)
    }
}

@Composable
internal fun PackTaskProgressInline(task: MajmukPackTask.Running) {
    val colors = DiqotTheme.colors
    val barModifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(DiqotShapes.Pill)
    val fraction = task.fraction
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
        val sizeLabel = if (task.totalBytes > 0L) {
            "${formatMajmukPackSize(task.bytesRead)} / ${formatMajmukPackSize(task.totalBytes)}"
        } else {
            formatMajmukPackSize(task.bytesRead)
        }
        Text(
            text = "$percent% · $sizeLabel",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Start,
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
