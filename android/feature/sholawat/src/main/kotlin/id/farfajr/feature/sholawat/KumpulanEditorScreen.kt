package id.farfajr.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrConfirmDialog
import id.farfajr.core.designsystem.components.FarFajrField
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrSearchField
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar
import id.farfajr.core.designsystem.components.FarFajrTextButton
import id.farfajr.core.designsystem.components.rememberHapticLongPress
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.sholawat.MajelisList
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState
import id.farfajr.core.sholawat.newSholawatEntityId
import java.util.Locale

@Composable
fun KumpulanEditorScreen(
    existingList: MajelisList?,
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    onBack: () -> Unit,
    onSave: (MajelisList) -> Unit,
    onDelete: (String) -> Unit,
    insertAtTop: Boolean = false,
) {
    val colors = FarFajrTheme.colors
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    // Tinggi baris terpilih 72 dp + jarak antar baris 8 dp (terukur di runtime).
    val stepPx = with(density) { 80.dp.toPx() }
    val hapticTick = rememberHapticTick()
    val hapticLong = rememberHapticLongPress()
    BackHandler(onBack = onBack)

    val allReadings = remember(catalog, userState.customReadings, userState.editedTitles) {
        allSholawatItems(catalog, userState)
    }
    val byId = remember(allReadings) { allReadings.associateBy { it.id } }
    var name by remember(existingList?.id) { mutableStateOf(existingList?.name.orEmpty()) }
    var note by remember(existingList?.id) { mutableStateOf(existingList?.note.orEmpty()) }
    var selectedIds by remember(existingList?.id) {
        mutableStateOf(existingList?.readingIds?.filter { it in byId } ?: emptyList())
    }
    var query by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var dragIndex by remember(existingList?.id) { mutableStateOf(-1) }
    var dragOffset by remember(existingList?.id) { mutableFloatStateOf(0f) }

    fun save() {
        val trimmed = name.trim()
        when {
            trimmed.isEmpty() -> errorMessage = "Beri nama kumpulan terlebih dahulu."
            selectedIds.isEmpty() -> errorMessage = "Pilih minimal satu bacaan untuk kumpulan ini."
            else -> {
                focusManager.clearFocus()
                onSave(
                    MajelisList(
                        id = existingList?.id ?: newSholawatEntityId("kumpulan"),
                        name = trimmed.take(40),
                        readingIds = selectedIds,
                        note = note.trim().take(500),
                        updatedAtEpochMs = System.currentTimeMillis(),
                    ),
                )
                onBack()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding(),
    ) {
        FarFajrSubpageTopBar(
            title = if (existingList == null) "Buat Kumpulan" else "Ubah Kumpulan",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = FarFajrSpacing.ScreenMargin,
                end = FarFajrSpacing.ScreenMargin,
                top = FarFajrSpacing.Xs,
                bottom = FarFajrSpacing.Xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
        ) {
            item(key = "name") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FarFajrField(
                        value = name,
                        onValueChange = { updated ->
                            if (updated.length <= 40) {
                                name = updated
                                errorMessage = null
                            }
                        },
                        label = "Nama kumpulan",
                        placeholder = "Contoh: Rutinan malam Jumat",
                    )
                    Text(
                        text = "${name.length}/40 karakter",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "note") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FarFajrField(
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
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "selected-head") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = FarFajrSpacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Urutan bacaan",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = FarFajrIcons.DragHandle,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Tahan lalu geser untuk mengubah urutan",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = "${selectedIds.size} dipilih",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            if (selectedIds.isEmpty()) {
                item(key = "selected-empty") {
                    Text(
                        text = "Belum ada bacaan dipilih. Tambahkan dari daftar di bawah.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            } else {
                item(key = "selected-list") {
                    val idsState = rememberUpdatedState(selectedIds)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
                    ) {
                        selectedIds.forEachIndexed { index, id ->
                            val item = byId[id]
                            if (item != null) {
                                key(id) {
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
                                            .pointerInput(id) {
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
                                                            val ids = idsState.value
                                                            var target = from
                                                            if (dragOffset > stepPx / 2f) {
                                                                target = (from + 1).coerceAtMost(ids.lastIndex)
                                                            } else if (dragOffset < -stepPx / 2f) {
                                                                target = (from - 1).coerceAtLeast(0)
                                                            }
                                                            if (target != from && target in ids.indices) {
                                                                selectedIds = moveItem(ids, from, target)
                                                                dragIndex = target
                                                                dragOffset -= (target - from) * stepPx
                                                                errorMessage = null
                                                                hapticTick()
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        dragIndex = -1
                                                        dragOffset = 0f
                                                    },
                                                    onDragCancel = {
                                                        dragIndex = -1
                                                        dragOffset = 0f
                                                    },
                                                )
                                            }
                                            .semantics {
                                                contentDescription = "Bacaan nomor ${index + 1}: ${item.title}"
                                            },
                                    ) {
                                        KumpulanSelectedRow(
                                            index = index,
                                            item = item,
                                            isDragging = dragging,
                                            canMoveUp = index > 0,
                                            canMoveDown = index < selectedIds.lastIndex,
                                            onMoveUp = {
                                                selectedIds = moveItem(selectedIds, index, index - 1)
                                            },
                                            onMoveDown = {
                                                selectedIds = moveItem(selectedIds, index, index + 1)
                                            },
                                            onRemove = {
                                                selectedIds = selectedIds.filterNot { it == id }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "add-head") {
                Column(
                    modifier = Modifier.padding(top = FarFajrSpacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Tambah bacaan",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Ketuk bacaan untuk menambahkannya ke urutan kumpulan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            item(key = "add-search") {
                FarFajrSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Cari judul bacaan...",
                )
            }

            val normalizedQuery = query.trim().lowercase(Locale.ROOT)
            val remaining = allReadings
                .filterNot { it.id in selectedIds }
                .filter { item ->
                    normalizedQuery.isEmpty() ||
                        item.title.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                        item.summary.lowercase(Locale.ROOT).contains(normalizedQuery)
                }
            if (remaining.isEmpty()) {
                item(key = "add-empty") {
                    Text(
                        text = if (normalizedQuery.isNotEmpty() && query.isNotBlank()) {
                            "Tidak ada bacaan yang cocok."
                        } else {
                            "Semua bacaan yang tersedia sudah masuk kumpulan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            } else {
                items(remaining, key = { "add-${it.id}" }) { item ->
                    KumpulanAddRow(
                        item = item,
                        onClick = {
                            selectedIds = if (insertAtTop) {
                                listOf(item.id) + selectedIds
                            } else {
                                selectedIds + item.id
                            }
                            errorMessage = null
                        },
                    )
                }
            }

            if (existingList != null) {
                item(key = "delete") {
                    FarFajrTextButton(
                        text = "Hapus kumpulan ini",
                        icon = FarFajrIcons.Trash,
                        color = colors.error,
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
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
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
        ) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
            FarFajrPrimaryButton(
                text = if (existingList == null) "Simpan Kumpulan" else "Simpan Perubahan",
                icon = FarFajrIcons.Check,
                onClick = ::save,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDeleteDialog && existingList != null) {
        FarFajrConfirmDialog(
            title = "Hapus kumpulan?",
            message = "\"${existingList.name}\" akan dihapus dari perangkat. Bacaan dan catatan yang dikaitkan tidak ikut terhapus.",
            confirmLabel = "Hapus",
            destructive = true,
            onConfirm = {
                showDeleteDialog = false
                onDelete(existingList.id)
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}
