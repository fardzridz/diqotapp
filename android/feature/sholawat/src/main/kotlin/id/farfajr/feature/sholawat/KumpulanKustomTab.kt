package id.farfajr.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrConfirmDialog
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrGlassPillButton
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.sholawat.MajelisList
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatNote
import id.farfajr.core.sholawat.SholawatUserState

@Composable
internal fun KumpulanKustomTab(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    actions: SholawatLibraryActions,
    onOpenKumpulan: (String) -> Unit,
    onCreateKumpulan: () -> Unit,
    onEditKumpulan: (String) -> Unit,
    onOpenNote: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    var listView by rememberSaveable { mutableStateOf(false) }
    var actionListId by remember { mutableStateOf<String?>(null) }
    var deleteListId by remember { mutableStateOf<String?>(null) }

    val itemsById = remember(catalog, userState.customReadings, userState.editedTitles) {
        allSholawatItems(catalog, userState).associateBy { it.id }
    }
    val lists = userState.majelisLists
    val notes = remember(userState.notes) {
        userState.notes.sortedByDescending { it.updatedAtEpochMs }
    }
    val listNamesById = remember(lists) { lists.associate { it.id to it.name } }

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = FarFajrSpacing.ScreenMargin,
                end = FarFajrSpacing.ScreenMargin,
                top = FarFajrSpacing.Sm,
                bottom = 228.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${lists.size + notes.size} Kumpulan & Catatan",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    FarFajrGlassPillButton(
                        text = if (listView) "Kartu" else "Daftar",
                        icon = FarFajrIcons.List,
                        onClick = { listView = !listView },
                    )
                }
            }

            if (lists.isEmpty() && notes.isEmpty()) {
                item(key = "empty") {
                    FarFajrEmptyState(
                        icon = FarFajrIcons.Folder,
                        title = "Belum ada kumpulan atau catatan",
                        description = "Buat daftar bacaan untuk dibaca bersama, atau catat hal penting di catatan pribadi.",
                    )
                }
            } else {
                item(key = "kumpulan-head") {
                    FarFajrOverline(text = "Kumpulan")
                }
                if (lists.isEmpty()) {
                    item(key = "kumpulan-empty") {
                        Text(
                            text = "Belum ada kumpulan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                } else if (listView) {
                    items(items = lists, key = { "list-${it.id}" }) { list ->
                        val count = list.readingIds.count { it in itemsById }
                        KumpulanListRow(
                            list = list,
                            readingCount = count,
                            onClick = { onOpenKumpulan(list.id) },
                            onAction = { actionListId = list.id },
                        )
                    }
                } else {
                    lists.chunked(2).forEachIndexed { rowIndex, rowLists ->
                        item(key = "kumpulan-row-$rowIndex") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowLists.forEach { list ->
                                    val count = list.readingIds.count { it in itemsById }
                                    KumpulanGridCard(
                                        list = list,
                                        readingCount = count,
                                        onClick = { onOpenKumpulan(list.id) },
                                        onAction = { actionListId = list.id },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rowLists.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                item(key = "catatan-head") {
                    FarFajrOverline(text = "Catatan")
                }
                if (notes.isEmpty()) {
                    item(key = "catatan-empty") {
                        Text(
                            text = "Belum ada catatan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                } else {
                    items(items = notes, key = { "note-${it.id}" }) { note ->
                        NoteRow(
                            note = note,
                            linkedKumpulanName = note.majelisId?.let { listNamesById[it] },
                            onClick = { onOpenNote(note.id) },
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    start = FarFajrSpacing.ScreenMargin,
                    end = FarFajrSpacing.ScreenMargin,
                    bottom = 84.dp,
                ),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
        ) {
            FarFajrTonalButton(
                text = "Buat Catatan",
                icon = FarFajrIcons.Edit,
                onClick = { onOpenNote(null) },
                minHeight = 46.dp,
                horizontalPadding = FarFajrSpacing.Lg,
            )
            FarFajrPrimaryButton(
                text = "Buat Kumpulan",
                icon = FarFajrIcons.Plus,
                onClick = onCreateKumpulan,
            )
        }
    }

    val actionList = actionListId?.let { id -> lists.firstOrNull { it.id == id } }
    if (actionList != null) {
        KumpulanActionSheet(
            listName = actionList.name,
            editLabel = "Ubah",
            editSubtitle = "Ubah nama, catatan, dan urutan bacaan.",
            onRename = {
                actionListId = null
                onEditKumpulan(actionList.id)
            },
            onCopy = {
                copyKumpulanText(
                    context = context,
                    name = actionList.name,
                    readingTitles = actionList.readingIds.mapNotNull { itemsById[it]?.title },
                    note = actionList.note,
                )
                actionListId = null
            },
            onDelete = {
                actionListId = null
                deleteListId = actionList.id
            },
            onDismiss = { actionListId = null },
        )
    }
    val deleteList = deleteListId?.let { id -> lists.firstOrNull { it.id == id } }
    if (deleteList != null) {
        FarFajrConfirmDialog(
            title = "Hapus kumpulan?",
            message = "\"${deleteList.name}\" akan dihapus dari perangkat. Bacaan dan catatan yang dikaitkan tidak ikut terhapus.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { deleteListId = null },
            onConfirm = {
                deleteListId = null
                actions.deleteKumpulan(deleteList.id)
            },
        )
    }
}

@Composable
private fun KumpulanGridCard(
    list: MajelisList,
    readingCount: Int,
    onClick: () -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FarFajrIconTile(
                icon = FarFajrIcons.Folder,
                size = 38.dp,
                containerColor = colors.surfaceMuted,
                tint = colors.textPrimary,
                iconSize = 20.dp,
            )
            Spacer(Modifier.weight(1f))
            FarFajrPlainIconButton(
                icon = FarFajrIcons.More,
                contentDescription = "Aksi kumpulan ${list.name}",
                onClick = onAction,
                tint = colors.textTertiary,
                iconSize = 18.dp,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = list.name,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (list.note.isNotBlank()) "$readingCount bacaan · ada catatan" else "$readingCount bacaan",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun KumpulanListRow(
    list: MajelisList,
    readingCount: Int,
    onClick: () -> Unit,
    onAction: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        onClick = onClick,
        contentPadding = PaddingValues(
            start = FarFajrSpacing.Md,
            end = 4.dp,
            top = FarFajrSpacing.Md,
            bottom = FarFajrSpacing.Md,
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FarFajrIconTile(
                icon = FarFajrIcons.Folder,
                size = 44.dp,
                containerColor = colors.surfaceMuted,
                tint = colors.textPrimary,
            )
            Spacer(Modifier.width(FarFajrSpacing.Md))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = list.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (list.note.isNotBlank()) "$readingCount bacaan · ada catatan" else "$readingCount bacaan",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            FarFajrPlainIconButton(
                icon = FarFajrIcons.More,
                contentDescription = "Aksi kumpulan ${list.name}",
                onClick = onAction,
                tint = colors.textTertiary,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun NoteRow(
    note: SholawatNote,
    linkedKumpulanName: String?,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        onClick = onClick,
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(FarFajrSpacing.Sm))
            Text(
                text = formatRelativeTime(note.updatedAtEpochMs),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
        if (note.body.isNotBlank()) {
            Text(
                text = note.body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (linkedKumpulanName != null) {
            Text(
                text = "Kumpulan: $linkedKumpulanName",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
