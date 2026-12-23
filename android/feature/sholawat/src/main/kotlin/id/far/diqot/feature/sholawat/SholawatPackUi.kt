package id.far.diqot.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotIconCircle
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

/** Halaman gate paket kategori (Kitab Maulid, Mahallul Qiyam, Rotib, Yasin & Tahlil). */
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DiqotSpacing.Xl, vertical = DiqotSpacing.Xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        DiqotIconCircle(
            icon = kindIcon(kind),
            size = 84.dp,
            containerColor = colors.primaryContainer,
            tint = colors.onPrimaryContainer,
            iconSize = 36.dp,
        )
        Spacer(Modifier.height(DiqotSpacing.Xs))
        Text(
            text = "Paket ${info.title} belum terpasang",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Unduh paket konten ${info.title} sekali saja untuk membuka daftar bacaan di " +
                "kategori ini. Paket hanya berisi data bacaan, bukan aplikasi baru — setelah " +
                "terpasang bisa dibaca offline dan diperbarui otomatis saat ada data baru.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        when (task) {
            is MajmukPackTask.Running -> PackTaskProgressCard(task)
            is MajmukPackTask.Failed -> DiqotCard(
                contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
            ) {
                Text(
                    text = "Paket belum terpasang",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = task.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
            null -> Unit
        }
        Spacer(Modifier.height(DiqotSpacing.Xs))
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
            text = "Butuh koneksi internet untuk mengunduh paket konten.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
        )
    }
}

/** Kartu info paket terpasang di halaman kategori: versi, jumlah bacaan, cek pembaruan, hapus. */
@Composable
internal fun SholawatPackInfoCard(
    pack: MajmukPackUi,
    onInstall: () -> Unit,
    onCheckUpdates: (onResult: (Result<String>) -> Unit) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val descriptor = pack.descriptor
    val busy = pack.busy
    val failed = pack.failed
    var notice by remember { mutableStateOf<String?>(null) }
    var confirmVisible by remember { mutableStateOf(false) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(3_500L)
            notice = null
        }
    }
    val statusLine = buildString {
        if (pack.bundledBaseline) append("Bawaan aplikasi · ")
        append("v${pack.installedVersion.orEmpty()} · ${pack.readingCount} bacaan")
        val date = pack.updatedAt.ifBlank { pack.releasedAt }
        if (date.isNotBlank()) append(" · $date")
    }
    val canResetBaseline = descriptor.baselineBundled && !pack.bundledBaseline
    val canDelete = pack.installed && (!descriptor.baselineBundled || canResetBaseline)

    DiqotCard(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DiqotOverline(text = "Paket konten")
            Text(
                text = descriptor.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = statusLine,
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
            is MajmukPackTask.Running -> PackTaskProgressInline(task)
            is MajmukPackTask.Failed -> Text(
                text = task.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
            null -> Unit
        }
        if (pack.updateAvailable || failed != null) {
            DiqotTonalButton(
                text = when {
                    failed != null -> "Coba lagi"
                    pack.latestVersion != null -> "Perbarui ke v${pack.latestVersion}"
                    else -> "Perbarui paket"
                },
                icon = DiqotIcons.Download,
                enabled = !busy,
                onClick = onInstall,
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
        if (canDelete) {
            DiqotTonalButton(
                text = if (descriptor.baselineBundled) "Kembalikan ke bawaan" else "Hapus paket",
                icon = DiqotIcons.Trash,
                enabled = !busy,
                containerColor = colors.surfaceMuted,
                contentColor = colors.error,
                onClick = { confirmVisible = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (notice != null) {
            Text(
                text = notice.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }

    if (confirmVisible) {
        if (descriptor.baselineBundled) {
            DiqotConfirmDialog(
                title = "Kembalikan ke bawaan?",
                message = "Paket ${descriptor.title} akan kembali memakai versi bawaan aplikasi. " +
                    "Favorit, riwayat, kumpulan, dan catatan pribadimu tetap tersimpan.",
                confirmLabel = "Kembalikan",
                destructive = true,
                onConfirm = {
                    confirmVisible = false
                    onDelete()
                },
                onDismiss = { confirmVisible = false },
            )
        } else {
            DiqotConfirmDialog(
                title = "Hapus paket ${descriptor.title}?",
                message = "Bacaan dari paket ini tidak tampil lagi di Majmuk. Favorit, riwayat, " +
                    "kumpulan, dan catatan pribadimu tetap tersimpan dan muncul kembali bila " +
                    "paket dipasang lagi.",
                confirmLabel = "Hapus paket",
                destructive = true,
                onConfirm = {
                    confirmVisible = false
                    onDelete()
                },
                onDismiss = { confirmVisible = false },
            )
        }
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
