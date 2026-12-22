package id.farfajr.feature.sholawat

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
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.components.FarFajrAnimatedIcon
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrBottomSheet
import id.farfajr.core.designsystem.components.FarFajrConfirmDialog
import id.farfajr.core.designsystem.components.FarFajrDialog
import id.farfajr.core.designsystem.components.FarFajrField
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrTextButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.sholawat.MajelisList
import id.farfajr.core.sholawat.SholawatUserState
import id.farfajr.core.sholawat.newSholawatEntityId
import id.farfajr.core.sholawat.tagDisplayName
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
    val colors = FarFajrTheme.colors
    val scope = rememberCoroutineScope()
    var showAliasDialog by remember { mutableStateOf(false) }
    var showNewTagDialog by remember { mutableStateOf(false) }
    var showNewKumpulanDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var tagError by remember { mutableStateOf<String?>(null) }

    val installedTagIds = userState.readingTags[target.id].orEmpty()

    FarFajrBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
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
                icon = FarFajrIcons.Edit,
                title = "Ubah judul tampilan",
                subtitle = if (target.currentAlias.isBlank()) {
                    "Judul asli: ${target.originalTitle}"
                } else {
                    "Alias aktif · judul asli: ${target.originalTitle}"
                },
                onClick = { showAliasDialog = true },
            )

            FarFajrOverline(text = "Tag pribadi")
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
            FarFajrTextButton(
                text = "+ Tag baru",
                onClick = { showNewTagDialog = true },
                color = colors.textPrimary,
            )

            FarFajrOverline(text = "Tambah ke kumpulan")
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
            FarFajrTextButton(
                text = "+ Buat kumpulan baru",
                onClick = { showNewKumpulanDialog = true },
                color = colors.textPrimary,
            )

            if (target.isKustom) {
                ActionRow(
                    icon = FarFajrIcons.Edit,
                    title = "Edit konten",
                    subtitle = "Ubah judul, jenis, atau teks konten kustom.",
                    onClick = onEditCustom,
                )
                ActionRow(
                    icon = FarFajrIcons.Trash,
                    title = "Hapus konten",
                    subtitle = "Konten kustom dan semua rujukannya ikut dihapus.",
                    contentColor = colors.error,
                    onClick = { showDeleteConfirm = true },
                )
            }

            FarFajrTonalButton(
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
        FarFajrConfirmDialog(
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
    val colors = FarFajrTheme.colors
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf(target.currentAlias) }
    var busy by remember { mutableStateOf(false) }

    FarFajrDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = "Ubah judul tampilan",
        icon = FarFajrIcons.Edit,
        message = "Judul asli: ${target.originalTitle}",
        content = {
            FarFajrField(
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
            FarFajrPrimaryButton(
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
                FarFajrTonalButton(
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
            FarFajrTonalButton(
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
    val colors = FarFajrTheme.colors
    var name by remember { mutableStateOf("") }
    FarFajrDialog(
        onDismissRequest = onDismiss,
        title = "Buat kumpulan baru",
        icon = FarFajrIcons.List,
        content = {
            FarFajrField(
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
            FarFajrPrimaryButton(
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
            FarFajrTonalButton(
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
    contentColor: Color = FarFajrTheme.colors.textPrimary,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(FarFajrShapes.Md)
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
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(FarFajrShapes.Md)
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
        Spacer(Modifier.width(FarFajrSpacing.Md))
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(FarFajrShapes.Circle)
                .background(if (checked) colors.primary else colors.surfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            FarFajrAnimatedIcon(
                imageVector = FarFajrIcons.Check,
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
