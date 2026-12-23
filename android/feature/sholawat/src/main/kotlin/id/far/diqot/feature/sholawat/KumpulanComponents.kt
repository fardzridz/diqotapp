package id.far.diqot.feature.sholawat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotDialog
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.sholawat.formatKumpulanShareText

/**
 * Baris bacaan terpilih di detail/editor kumpulan. Long-press & geser ditangani pemanggil
 * (Modifier pointerInput + graphicsLayer), baris ini hanya menggambar keadaan terangkat.
 */
@Composable
internal fun KumpulanSelectedRow(
    index: Int,
    item: SholawatItemUi,
    isDragging: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = DiqotTheme.colors
    val actions = buildList {
        if (canMoveUp) add(CustomAccessibilityAction("Naikkan ${item.title}") { onMoveUp(); true })
        if (canMoveDown) add(CustomAccessibilityAction("Turunkan ${item.title}") { onMoveDown(); true })
    }
    val meta = if (item.isCustom) {
        "${item.typeLabel} · Konten pribadi"
    } else {
        "${item.typeLabel} · ${item.passageCount} potongan"
    }
    DiqotCard(
        modifier = modifier.semantics { customActions = actions },
        onClick = onClick,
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
                    .clip(DiqotShapes.Xs)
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
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            DiqotPlainIconButton(
                icon = DiqotIcons.Close,
                contentDescription = "Hapus ${item.title} dari kumpulan",
                onClick = onRemove,
                tint = colors.textTertiary,
                iconSize = 18.dp,
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(DiqotShapes.Xs)
                    .then(
                        if (isDragging) Modifier.background(colors.surfaceMuted) else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = DiqotIcons.DragHandle,
                    contentDescription = "Tahan dan geser untuk mengubah urutan ${item.title}",
                    tint = if (isDragging) colors.textPrimary else colors.textTertiary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
internal fun KumpulanAddRow(
    item: SholawatItemUi,
    onClick: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val meta = if (item.isCustom) {
        "${item.typeLabel} · Konten pribadi"
    } else {
        "${item.typeLabel} · ${item.passageCount} potongan"
    }
    DiqotCard(
        onClick = onClick,
        contentPadding = PaddingValues(
            start = DiqotSpacing.CardPadding,
            end = DiqotSpacing.Md,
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
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.width(DiqotSpacing.Sm))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(DiqotShapes.Pill)
                    .background(colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = DiqotIcons.Plus,
                    contentDescription = "Tambah ${item.title}",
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

@Composable
internal fun KumpulanActionSheet(
    listName: String,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    editLabel: String = "Ubah nama",
    editSubtitle: String? = null,
) {
    val colors = DiqotTheme.colors
    DiqotBottomSheet(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Aksi kumpulan",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = listName,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        KumpulanActionRow(
            icon = DiqotIcons.Edit,
            title = editLabel,
            subtitle = editSubtitle,
            onClick = onRename,
        )
        KumpulanActionRow(
            icon = DiqotIcons.List,
            title = "Salin daftar",
            subtitle = "Salin urutan bacaan dan catatan kumpulan.",
            onClick = onCopy,
        )
        KumpulanActionRow(
            icon = DiqotIcons.Trash,
            title = "Hapus kumpulan",
            subtitle = "Bacaan dan catatan tidak ikut terhapus.",
            contentColor = colors.error,
            onClick = onDelete,
        )
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}

@Composable
private fun KumpulanActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    contentColor: Color = DiqotTheme.colors.textPrimary,
    onClick: () -> Unit,
) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(DiqotShapes.Md)
            .background(colors.surfaceMuted)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }
        }
    }
}

@Composable
internal fun KumpulanRenameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = DiqotTheme.colors
    var name by remember { mutableStateOf(initialName) }
    var error by remember { mutableStateOf<String?>(null) }
    DiqotDialog(
        onDismissRequest = onDismiss,
        title = "Ubah nama kumpulan",
        icon = DiqotIcons.Edit,
        content = {
            DiqotField(
                value = name,
                onValueChange = { updated ->
                    name = updated.take(40)
                    error = null
                },
                label = "Nama kumpulan",
                placeholder = "Contoh: Rutinan malam Jumat",
            )
            if (error != null) {
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
        },
        buttons = {
            DiqotPrimaryButton(
                text = "Simpan",
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "Nama kumpulan wajib diisi."
                    } else {
                        onSave(trimmed.take(40))
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            DiqotTonalButton(
                text = "Batal",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 48.dp,
            )
        },
    )
}

@Composable
internal fun KumpulanNoteDialog(
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = DiqotTheme.colors
    var note by remember { mutableStateOf(initialNote) }
    DiqotDialog(
        onDismissRequest = onDismiss,
        title = "Catatan kumpulan",
        icon = DiqotIcons.Edit,
        content = {
            DiqotField(
                value = note,
                onValueChange = { updated -> note = updated.take(500) },
                label = "Catatan kumpulan (opsional)",
                placeholder = "Contoh: Dibaca setelah Isya",
                singleLine = false,
            )
            Text(
                text = "${note.length}/500 karakter",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        },
        buttons = {
            DiqotPrimaryButton(
                text = "Simpan",
                onClick = {
                    onSave(note.trim().take(500))
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            DiqotTonalButton(
                text = "Batal",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 48.dp,
            )
        },
    )
}

internal fun copyKumpulanText(
    context: Context,
    name: String,
    readingTitles: List<String>,
    note: String,
) {
    val text = formatKumpulanShareText(name = name, readingTitles = readingTitles, note = note)
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    if (clipboard != null) {
        clipboard.setPrimaryClip(ClipData.newPlainText("Kumpulan $name", text))
        Toast.makeText(context, "Daftar kumpulan disalin.", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "Gagal menyalin daftar kumpulan.", Toast.LENGTH_SHORT).show()
    }
}
