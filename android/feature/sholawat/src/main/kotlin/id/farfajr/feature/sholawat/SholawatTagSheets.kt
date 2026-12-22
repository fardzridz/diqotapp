package id.farfajr.feature.sholawat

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.components.FarFajrAnimatedIcon
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrBottomSheet
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrConfirmDialog
import id.farfajr.core.designsystem.components.FarFajrDialog
import id.farfajr.core.designsystem.components.FarFajrField
import id.farfajr.core.designsystem.components.FarFajrGlassPillButton
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrTextButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.sholawat.UserTag
import id.farfajr.core.sholawat.tagDisplayName
import kotlinx.coroutines.launch

@Composable
internal fun TagFilterSheet(
    tags: List<UserTag>,
    counts: Map<String, Int>,
    selectedTagIds: Set<String>,
    onToggle: (String) -> Unit,
    onReset: () -> Unit,
    onOpenManage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    FarFajrBottomSheet(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Filter tag",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "Bacaan harus memiliki semua tag yang dipilih.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        if (tags.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = FarFajrSpacing.Lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
            ) {
                Text(
                    text = "Belum ada tag",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Buat tag pribadi untuk mengelompokkan bacaan favoritmu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                tags.forEach { tag ->
                    val label = tagDisplayName(tag.name)
                    val selected = tag.id in selectedTagIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(FarFajrShapes.Md)
                            .clickable(role = Role.Checkbox) {
                                haptic()
                                onToggle(tag.id)
                            }
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${counts[tag.id] ?: 0} bacaan",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                        Spacer(Modifier.width(FarFajrSpacing.Md))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(FarFajrShapes.Circle)
                                .background(if (selected) colors.primary else colors.surfaceMuted),
                            contentAlignment = Alignment.Center,
                        ) {
                            FarFajrAnimatedIcon(
                                imageVector = FarFajrIcons.Check,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier
                                    .size(14.dp)
                                    .alpha(if (selected) 1f else 0f),
                                trigger = if (selected) 1 else 0,
                            )
                        }
                    }
                }
            }
            if (selectedTagIds.isNotEmpty()) {
                FarFajrTextButton(
                    text = "Reset filter tag",
                    onClick = onReset,
                    color = colors.textSecondary,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
        ) {
            FarFajrTonalButton(
                text = "Kelola tag",
                onClick = onOpenManage,
                modifier = Modifier.weight(1f),
                minHeight = 48.dp,
            )
            FarFajrPrimaryButton(
                text = "Selesai",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun TagManageSheet(
    tags: List<UserTag>,
    counts: Map<String, Int>,
    actions: SholawatLibraryActions,
    onBack: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<UserTag?>(null) }
    var deleteTarget by remember { mutableStateOf<UserTag?>(null) }

    FarFajrBottomSheet(onDismissRequest = onBack) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Kelola tag",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Tag membantu mengelompokkan bacaan sejenis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            FarFajrGlassPillButton(
                text = "Tambah",
                icon = FarFajrIcons.Plus,
                onClick = { showAddDialog = true },
            )
        }
        if (tags.isEmpty()) {
            Text(
                text = "Belum ada tag. Ketuk Tambah untuk membuat tag pertama.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = FarFajrSpacing.Lg),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
            ) {
                tags.forEach { tag ->
                    val label = tagDisplayName(tag.name)
                    FarFajrCard(
                        color = colors.surfaceMuted,
                        elevated = false,
                        shape = FarFajrShapes.Card,
                        contentPadding = PaddingValues(
                            start = FarFajrSpacing.Md,
                            end = 2.dp,
                            top = 2.dp,
                            bottom = 2.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = FarFajrSpacing.Sm),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "${counts[tag.id] ?: 0} bacaan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            FarFajrPlainIconButton(
                                icon = FarFajrIcons.Edit,
                                contentDescription = "Ubah tag $label",
                                onClick = { renameTarget = tag },
                                tint = colors.textSecondary,
                                iconSize = 18.dp,
                            )
                            FarFajrPlainIconButton(
                                icon = FarFajrIcons.Trash,
                                contentDescription = "Hapus tag $label",
                                onClick = { deleteTarget = tag },
                                tint = colors.error,
                                iconSize = 18.dp,
                            )
                        }
                    }
                }
            }
        }
        FarFajrTonalButton(
            text = "Kembali ke filter",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }

    if (showAddDialog) {
        TagNameDialog(
            title = "Tambah tag",
            initialValue = "",
            confirmLabel = "Simpan",
            onDismiss = { showAddDialog = false },
            onSubmit = { name -> actions.addUserTag(name).map { Unit } },
        )
    }
    renameTarget?.let { target ->
        TagNameDialog(
            title = "Ubah nama tag",
            initialValue = target.name,
            confirmLabel = "Simpan",
            onDismiss = { renameTarget = null },
            onSubmit = { name -> actions.renameUserTag(target.id, name) },
        )
    }
    deleteTarget?.let { target ->
        FarFajrConfirmDialog(
            title = "Hapus tag?",
            message = "Tag ${tagDisplayName(target.name)} akan dilepas dari semua bacaan.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                scope.launch { actions.deleteUserTag(target.id) }
            },
        )
    }
}

@Composable
internal fun TagNameDialog(
    title: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSubmit: suspend (String) -> Result<Unit>,
) {
    val colors = FarFajrTheme.colors
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initialValue) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    FarFajrDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = title,
        icon = FarFajrIcons.Tag,
        content = {
            FarFajrField(
                value = name,
                onValueChange = { updated ->
                    name = updated.take(32)
                    error = null
                },
                label = "Nama tag",
                placeholder = "Contoh: sering-dibaca",
            )
            Text(
                text = "Tanpa tanda #. Huruf kecil, angka, dan tanda hubung.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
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
            FarFajrPrimaryButton(
                text = confirmLabel,
                onClick = {
                    if (!busy) {
                        busy = true
                        error = null
                        scope.launch {
                            onSubmit(name).fold(
                                onSuccess = {
                                    busy = false
                                    onDismiss()
                                },
                                onFailure = { failure ->
                                    error = failure.message?.takeIf { it.isNotBlank() }
                                        ?: "Gagal menyimpan tag."
                                    busy = false
                                },
                            )
                        }
                    }
                },
                enabled = name.isNotBlank() && !busy,
                loading = busy,
                modifier = Modifier.fillMaxWidth(),
            )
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
