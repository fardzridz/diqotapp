package id.farfajr.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrBottomSheet
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrConfirmDialog
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrSearchField
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.designsystem.components.rememberHapticLongPress
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.sholawat.MajelisList
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState
import java.util.Locale

@Composable
fun KumpulanDetailScreen(
    list: MajelisList,
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    actions: SholawatLibraryActions,
    onBack: () -> Unit,
    onOpenReading: (String, ReaderSession) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val stepPx = with(density) { 80.dp.toPx() }
    val hapticLong = rememberHapticLongPress()
    val hapticTick = rememberHapticTick()
    BackHandler(onBack = onBack)

    val byId = remember(catalog, userState.customReadings, userState.editedTitles) {
        allSholawatItems(catalog, userState).associateBy { it.id }
    }
    var order by remember(list.id) {
        mutableStateOf(list.readingIds.filter { it in byId })
    }
    var dragIndex by remember { mutableStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(list.readingIds, byId) {
        if (dragIndex == -1) {
            val clean = list.readingIds.filter { it in byId }
            if (clean != order) order = clean
        }
    }

    fun persist(nextOrder: List<String>) {
        order = nextOrder
        actions.saveKumpulan(
            list.copy(readingIds = nextOrder, updatedAtEpochMs = System.currentTimeMillis()),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FarFajrSpacing.Sm, vertical = FarFajrSpacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FarFajrGlassCircleButton(
                icon = FarFajrIcons.ArrowLeft,
                contentDescription = "Kembali",
                onClick = onBack,
            )
            Spacer(Modifier.width(FarFajrSpacing.Sm))
            Text(
                text = list.name,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(FarFajrSpacing.Xs))
            FarFajrGlassCircleButton(
                icon = FarFajrIcons.Plus,
                contentDescription = "Tambah bacaan",
                onClick = { showAddSheet = true },
            )
            Spacer(Modifier.width(FarFajrSpacing.Xs))
            FarFajrGlassCircleButton(
                icon = FarFajrIcons.More,
                contentDescription = "Aksi kumpulan",
                onClick = { showMenuSheet = true },
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = FarFajrSpacing.ScreenMargin,
                end = FarFajrSpacing.ScreenMargin,
                top = FarFajrSpacing.Xs,
                bottom = FarFajrSpacing.Lg,
            ),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
        ) {
            item(key = "note") {
                FarFajrCard(
                    onClick = { showNoteDialog = true },
                    color = colors.surfaceMuted,
                    elevated = false,
                    contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            FarFajrOverline(text = "Catatan kumpulan")
                            Text(
                                text = if (list.note.isBlank()) {
                                    "Belum ada catatan. Ketuk untuk menambah."
                                } else {
                                    list.note
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (list.note.isBlank()) colors.textSecondary else colors.textPrimary,
                            )
                        }
                        Spacer(Modifier.width(FarFajrSpacing.Sm))
                        Icon(
                            imageVector = FarFajrIcons.Edit,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (order.isEmpty()) {
                item(key = "empty") {
                    FarFajrEmptyState(
                        icon = FarFajrIcons.Folder,
                        title = "Kumpulan masih kosong",
                        description = "Tambahkan bacaan ke kumpulan ini untuk mulai membaca bersama.",
                        actionLabel = "Tambah bacaan",
                        onAction = { showAddSheet = true },
                    )
                }
            } else {
                itemsIndexed(items = order, key = { _, id -> id }) { index, id ->
                    val item = byId[id]
                    if (item != null) {
                        key(id) {
                            val orderState = rememberUpdatedState(order)
                            val indexState = rememberUpdatedState(index)
                            val dragging = dragIndex == index
                            Box(
                                modifier = Modifier
                                    .zIndex(if (dragging) 1f else 0f)
                                    .graphicsLayer {
                                        translationY = if (dragging) dragOffset else 0f
                                        val scale = if (dragging) 1.02f else 1f
                                        scaleX = scale
                                        scaleY = scale
                                        shadowElevation = if (dragging) 14.dp.toPx() else 0f
                                        shape = RoundedCornerShape(FarFajrRadius.Card)
                                        clip = false
                                    }
                                    .pointerInput(id, list.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                dragIndex = indexState.value
                                                dragOffset = 0f
                                                hapticLong()
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val from = dragIndex
                                                if (from != -1) {
                                                    dragOffset += dragAmount.y
                                                    val ids = orderState.value
                                                    var target = from
                                                    if (dragOffset > stepPx / 2f) {
                                                        target = (from + 1).coerceAtMost(ids.lastIndex)
                                                    } else if (dragOffset < -stepPx / 2f) {
                                                        target = (from - 1).coerceAtLeast(0)
                                                    }
                                                    if (target != from && target in ids.indices) {
                                                        order = moveItem(ids, from, target)
                                                        dragIndex = target
                                                        dragOffset -= (target - from) * stepPx
                                                        hapticTick()
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                dragIndex = -1
                                                dragOffset = 0f
                                                actions.saveKumpulan(
                                                    list.copy(
                                                        readingIds = orderState.value,
                                                        updatedAtEpochMs = System.currentTimeMillis(),
                                                    ),
                                                )
                                            },
                                            onDragCancel = {
                                                dragIndex = -1
                                                dragOffset = 0f
                                                actions.saveKumpulan(
                                                    list.copy(
                                                        readingIds = orderState.value,
                                                        updatedAtEpochMs = System.currentTimeMillis(),
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                    .semantics {
                                        contentDescription = "Bacaan nomor ${index + 1}: ${item.title}"
                                    },
                            ) {
                                val session = ReaderSession(
                                    readingIds = order,
                                    listId = list.id,
                                    listName = list.name,
                                )
                                KumpulanSelectedRow(
                                    index = index,
                                    item = item,
                                    isDragging = dragging,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < order.lastIndex,
                                    onMoveUp = { persist(moveItem(order, index, index - 1)) },
                                    onMoveDown = { persist(moveItem(order, index, index + 1)) },
                                    onRemove = { persist(order.filterNot { it == id }) },
                                    onClick = { onOpenReading(id, session) },
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = FarFajrSpacing.ScreenMargin,
                    end = FarFajrSpacing.ScreenMargin,
                    top = FarFajrSpacing.Sm,
                    bottom = FarFajrSpacing.Md,
                ),
        ) {
            FarFajrPrimaryButton(
                text = "Mulai",
                icon = FarFajrIcons.Play,
                enabled = order.isNotEmpty(),
                onClick = {
                    val firstId = order.firstOrNull()
                    if (firstId != null) {
                        onOpenReading(
                            firstId,
                            ReaderSession(
                                readingIds = order,
                                listId = list.id,
                                listName = list.name,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showAddSheet) {
        KumpulanAddReadingSheet(
            catalog = catalog,
            userState = userState,
            existingIds = order.toSet(),
            onAdd = { readingId -> persist(order + readingId) },
            onDismiss = { showAddSheet = false },
        )
    }
    if (showMenuSheet) {
        KumpulanActionSheet(
            listName = list.name,
            onRename = {
                showMenuSheet = false
                showRenameDialog = true
            },
            onCopy = {
                copyKumpulanText(
                    context = context,
                    name = list.name,
                    readingTitles = order.mapNotNull { byId[it]?.title },
                    note = list.note,
                )
                showMenuSheet = false
            },
            onDelete = {
                showMenuSheet = false
                showDeleteDialog = true
            },
            onDismiss = { showMenuSheet = false },
        )
    }
    if (showRenameDialog) {
        KumpulanRenameDialog(
            initialName = list.name,
            onDismiss = { showRenameDialog = false },
            onSave = { newName ->
                actions.saveKumpulan(
                    list.copy(name = newName, updatedAtEpochMs = System.currentTimeMillis()),
                )
            },
        )
    }
    if (showNoteDialog) {
        KumpulanNoteDialog(
            initialNote = list.note,
            onDismiss = { showNoteDialog = false },
            onSave = { newNote ->
                actions.saveKumpulan(
                    list.copy(note = newNote, updatedAtEpochMs = System.currentTimeMillis()),
                )
            },
        )
    }
    if (showDeleteDialog) {
        FarFajrConfirmDialog(
            title = "Hapus kumpulan?",
            message = "\"${list.name}\" akan dihapus dari perangkat. Bacaan dan catatan yang dikaitkan tidak ikut terhapus.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                actions.deleteKumpulan(list.id)
                onBack()
            },
        )
    }
}

@Composable
private fun KumpulanAddReadingSheet(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    existingIds: Set<String>,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    var query by remember { mutableStateOf("") }
    val remaining = remember(catalog, userState.customReadings, userState.editedTitles, existingIds) {
        allSholawatItems(catalog, userState).filterNot { it.id in existingIds }
    }
    val visible = remember(remaining, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            remaining
        } else {
            remaining.filter { item ->
                item.title.lowercase(Locale.ROOT).contains(q) ||
                    item.summary.lowercase(Locale.ROOT).contains(q)
            }
        }
    }
    FarFajrBottomSheet(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Tambah bacaan",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "Ketuk bacaan untuk menambahkannya ke kumpulan.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        FarFajrSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Cari judul bacaan...",
        )
        if (visible.isEmpty()) {
            Text(
                text = if (remaining.isEmpty()) {
                    "Semua bacaan yang tersedia sudah masuk kumpulan."
                } else {
                    "Tidak ada bacaan yang cocok."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = FarFajrSpacing.Lg),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
            ) {
                items(items = visible, key = { it.id }) { item ->
                    KumpulanAddRow(
                        item = item,
                        onClick = { onAdd(item.id) },
                    )
                }
            }
        }
        FarFajrTonalButton(
            text = "Selesai",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}
