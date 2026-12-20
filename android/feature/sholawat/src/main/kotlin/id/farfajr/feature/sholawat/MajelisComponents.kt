package id.farfajr.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.nativebridge.SholawatReadingSummary
import id.farfajr.core.sholawat.MajelisList

@Composable
internal fun MajelisListCard(
    list: MajelisList,
    readings: List<SholawatReadingSummary>,
    onStart: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = list.name,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "${readings.size} bacaan · diperbarui ${formatRelativeTime(list.updatedAtEpochMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
        if (readings.isEmpty()) {
            Text(
                text = "Belum ada bacaan yang tersedia untuk daftar ini. Ubah daftar untuk menambahkan bacaan.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        } else {
            Text(
                text = readings.joinToString(" · ") { it.title },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
        ) {
            if (readings.isNotEmpty()) {
                FarFajrPrimaryButton(
                    text = "Mulai",
                    icon = FarFajrIcons.Play,
                    onClick = onStart,
                    modifier = Modifier.weight(1f),
                )
            }
            FarFajrTonalButton(
                text = "Ubah",
                onClick = onEdit,
                minHeight = 52.dp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Baris bacaan terpilih di editor majelis. Long-press & geser ditangani dari Editor
 * (Modifier pointerInput + graphicsLayer), baris ini hanya menggambar keadaan terangkat.
 */
@Composable
internal fun MajelisSelectedRow(
    index: Int,
    summary: SholawatReadingSummary,
    isDragging: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val actions = buildList {
        if (canMoveUp) add(CustomAccessibilityAction("Naikkan ${summary.title}") { onMoveUp(); true })
        if (canMoveDown) add(CustomAccessibilityAction("Turunkan ${summary.title}") { onMoveDown(); true })
    }
    FarFajrCard(
        modifier = modifier.semantics { customActions = actions },
        color = if (isDragging) colors.surfaceElevated else colors.surface,
        elevated = !isDragging,
        contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Xs))
                    .background(if (isDragging) colors.primary else colors.iconTileContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.W700,
                    color = if (isDragging) colors.onPrimary else colors.iconTileTint,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${summary.category.label} · ${summary.passageCount} potongan",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            FarFajrPlainIconButton(
                icon = FarFajrIcons.Close,
                contentDescription = "Hapus ${summary.title} dari daftar",
                onClick = onRemove,
                tint = colors.textTertiary,
                iconSize = 18.dp,
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Sm))
                    .background(if (isDragging) colors.surfaceMuted else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FarFajrIcons.DragHandle,
                    contentDescription = "Tahan dan geser untuk mengubah urutan ${summary.title}",
                    tint = if (isDragging) colors.textPrimary else colors.textTertiary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
internal fun MajelisAddRow(
    summary: SholawatReadingSummary,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        onClick = onClick,
        contentPadding = PaddingValues(
            start = FarFajrSpacing.CardPadding,
            end = FarFajrSpacing.Md,
            top = 12.dp,
            bottom = 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${summary.category.label} · ${summary.passageCount} potongan",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.width(FarFajrSpacing.Sm))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .background(colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FarFajrIcons.Plus,
                    contentDescription = "Tambah ${summary.title}",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

internal fun <T> moveItem(list: List<T>, from: Int, to: Int): List<T> {
    if (from !in list.indices || to !in list.indices || from == to) return list
    val mutable = list.toMutableList()
    val moved = mutable.removeAt(from)
    mutable.add(to, moved)
    return mutable
}
