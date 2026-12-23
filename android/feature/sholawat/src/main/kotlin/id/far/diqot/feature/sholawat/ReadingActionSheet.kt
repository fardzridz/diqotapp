package id.far.diqot.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.components.DiqotAnimatedIcon
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotDialog
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.sholawat.MajelisList
import id.far.diqot.core.sholawat.SholawatUserState
import id.far.diqot.core.sholawat.newSholawatEntityId
import id.far.diqot.core.sholawat.tagDisplayName
import kotlinx.coroutines.launch

internal data class ReadingActionTarget(
    val id: String,
    val originalTitle: String,
    val displayTitle: String,
    val currentAlias: String,
    val isKustom: Boolean,
)

@Composable
internal fun ReadingActionSheet(
    target: ReadingActionTarget,
    userState: SholawatUserState,
    actions: SholawatLibraryActions,
    onEditCustom: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val scope = rememberCoroutineScope()
    var showAliasDialog by remember { mutableStateOf(false) }
    var showNewTagDialog by remember { mutableStateOf(false) }
    var showNewKumpulanDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var tagError by remember { mutableStateOf<String?>(null) }

    val installedTagIds = userState.readingTags[target.id].orEmpty()

    DiqotBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Aksi bacaan",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = target.displayTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            ActionRow(
                icon = DiqotIcons.Edit,
                title = "Ubah judul tampilan",
                subtitle = if (target.currentAlias.isBlank()) {
                    "Judul asli: ${target.originalTitle}"
                } else {
                    "Alias aktif · judul asli: ${target.originalTitle}"
                },
                onClick = { showAliasDialog = true },
            )

            DiqotOverline(text = "Tag pribadi")
            if (userState.userTags.isEmpty()) {
                Text(
                    text = "Belum ada tag. Buat tag baru untuk menandai bacaan ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 168.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    userState.userTags.forEach { tag ->
                        val checked = tag.id in installedTagIds
                        ToggleRow(
                            label = tagDisplayName(tag.name),
                            checked = checked,
                            onClick = {
                                tagError = null
                                scope.launch {
                                    actions.setReadingTag(target.id, tag.id, !checked).onFailure { failure ->
                                        tagError = failure.message?.takeIf { it.isNotBlank() }
                                            ?: "Gagal menyimpan tag."
                                    }
                                }
                            },
                        )
                    }
                }
            }
            if (tagError != null) {
                Text(
                    text = tagError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
            DiqotTextButton(
                text = "+ Tag baru",
                onClick = { showNewTagDialog = true },
            )

            DiqotOverline(text = "Tambah ke kumpulan")
            if (userState.majelisLists.isEmpty()) {
                Text(
                    text = "Belum ada kumpulan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 168.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    userState.majelisLists.forEach { list ->
                        val checked = target.id in list.readingIds
                        ToggleRow(
                            label = list.name,
                            checked = checked,
                            onClick = {
                                val updatedIds = if (checked) {
                                    list.readingIds.filterNot { it == target.id }
                                } else {
                                    list.readingIds + target.id
                                }
                                actions.saveKumpulan(
                                    list.copy(
                                        readingIds = updatedIds,
                                        updatedAtEpochMs = System.currentTimeMillis(),
                                    ),
                                )
                            },
                        )
                    }
                }
            }
            DiqotTextButton(
                text = "+ Buat kumpulan baru",
                onClick = { showNewKumpulanDialog = true },
            )

            if (target.isKustom) {
                ActionRow(
                    icon = DiqotIcons.Edit,
                    title = "Edit konten",
                    subtitle = "Ubah judul, jenis, atau teks konten kustom.",
                    onClick = onEditCustom,
                )
                ActionRow(
                    icon = DiqotIcons.Trash,
                    title = "Hapus konten",
                    subtitle = "Konten kustom dan semua rujukannya ikut dihapus.",
                    contentColor = colors.error,
                    onClick = { showDeleteConfirm = true },
                )
            }

            DiqotTonalButton(
                text = "Tutup",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
        }
    }

    if (showAliasDialog) {
        AliasDialog(target = target, actions = actions, onDismiss = { showAliasDialog = false })
    }
    if (showNewTagDialog) {
        TagNameDialog(
            title = "Tambah tag baru",
            initialValue = "",
            confirmLabel = "Simpan & pasang",
            onDismiss = { showNewTagDialog = false },
            onSubmit = { name ->
                val result = actions.addUserTag(name)
                val tag = result.getOrNull()
                if (tag != null) {
                    actions.setReadingTag(target.id, tag.id, true)
                } else {
                    result.map { Unit }
                }
            },
        )
    }
    if (showNewKumpulanDialog) {
        NewKumpulanDialog(
            readingId = target.id,
            actions = actions,
            onDismiss = { showNewKumpulanDialog = false },
        )
    }
    if (showDeleteConfirm) {
        DiqotConfirmDialog(
            title = "Hapus konten?",
            message = "Konten kustom \"${target.displayTitle}\" akan dihapus dari daftar, favorit, tag, dan kumpulan.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    actions.deleteCustomReading(target.id)
                    onDismiss()
                }
            },
        )
    }
}

@Composable
private fun AliasDialog(
    target: ReadingActionTarget,
    actions: SholawatLibraryActions,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf(target.currentAlias) }
    var busy by remember { mutableStateOf(false) }

    DiqotDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = "Ubah judul tampilan",
        icon = DiqotIcons.Edit,
        message = "Judul asli: ${target.originalTitle}",
        content = {
            DiqotField(
                value = input,
                onValueChange = { input = it.take(60) },
                label = "Judul tampilan",
                placeholder = target.originalTitle,
            )
            Text(
                text = "Hanya mengubah tampilan di perangkatmu; teks asli tetap.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        },
        buttons = {
            DiqotPrimaryButton(
                text = "Simpan",
                onClick = {
                    if (!busy) {
                        busy = true
                        val alias = input.trim().take(60).ifBlank { null }
                        scope.launch {
                            actions.setEditedTitle(target.id, alias)
                            busy = false
                            onDismiss()
                        }
                    }
                },
                enabled = !busy,
                loading = busy,
                modifier = Modifier.fillMaxWidth(),
            )
            if (target.currentAlias.isNotBlank()) {
                DiqotTonalButton(
                    text = "Kembalikan ke judul asli",
                    onClick = {
                        if (!busy) {
                            busy = true
                            scope.launch {
                                actions.setEditedTitle(target.id, null)
                                busy = false
                                onDismiss()
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 48.dp,
                )
            }
            DiqotTonalButton(
                text = "Batal",
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 48.dp,
            )
        },
    )
}

@Composable
private fun NewKumpulanDialog(
    readingId: String,
    actions: SholawatLibraryActions,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    var name by remember { mutableStateOf("") }
    DiqotDialog(
        onDismissRequest = onDismiss,
        title = "Buat kumpulan baru",
        icon = DiqotIcons.List,
        content = {
            DiqotField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = "Nama kumpulan",
                placeholder = "Contoh: Rutinan malam Jumat",
            )
            Text(
                text = "Bacaan ini langsung dimasukkan ke kumpulan baru.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        },
        buttons = {
            DiqotPrimaryButton(
                text = "Buat",
                onClick = {
                    actions.saveKumpulan(
                        MajelisList(
                            id = newSholawatEntityId("kumpulan"),
                            name = name.trim().take(40),
                            readingIds = listOf(readingId),
                            updatedAtEpochMs = System.currentTimeMillis(),
                        ),
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank(),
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
private fun ActionRow(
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(DiqotShapes.Md)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(DiqotSpacing.Md))
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(DiqotShapes.Circle)
                .background(if (checked) colors.primary else colors.surfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            DiqotAnimatedIcon(
                imageVector = DiqotIcons.Check,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier
                    .size(14.dp)
                    .alpha(if (checked) 1f else 0f),
                trigger = if (checked) 1 else 0,
            )
        }
    }
}
