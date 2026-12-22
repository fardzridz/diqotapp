package id.farfajr.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrConfirmDialog
import id.farfajr.core.designsystem.components.FarFajrField
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar
import id.farfajr.core.sholawat.MajelisList
import id.farfajr.core.sholawat.SholawatNote
import id.farfajr.core.sholawat.newSholawatEntityId
import kotlinx.coroutines.launch

@Composable
fun NoteEditorScreen(
    existing: SholawatNote?,
    lists: List<MajelisList>,
    actions: SholawatLibraryActions,
    onBack: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onBack)

    val listIds = remember(lists) { lists.map { it.id }.toSet() }
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var body by remember(existing?.id) { mutableStateOf(existing?.body.orEmpty()) }
    var linkedListId by remember(existing?.id) {
        mutableStateOf(existing?.majelisId?.takeIf { it in listIds })
    }
    var error by remember(existing?.id) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun submit() {
        if (busy) return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            error = "Judul catatan wajib diisi."
            return
        }
        busy = true
        error = null
        scope.launch {
            val now = System.currentTimeMillis()
            val note = SholawatNote(
                id = existing?.id ?: newSholawatEntityId("note"),
                title = cleanTitle.take(60),
                body = body.trim().take(2000),
                majelisId = linkedListId,
                updatedAtEpochMs = now,
            )
            actions.saveNote(note).fold(
                onSuccess = {
                    busy = false
                    onBack()
                },
                onFailure = { failure ->
                    error = failure.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal menyimpan catatan."
                    busy = false
                },
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding(),
    ) {
        FarFajrSubpageTopBar(
            title = if (existing == null) "Buat Catatan" else "Catatan",
            onBack = onBack,
            trailing = {
                if (existing != null) {
                    FarFajrGlassCircleButton(
                        icon = FarFajrIcons.Trash,
                        contentDescription = "Hapus catatan",
                        onClick = { showDeleteDialog = true },
                        size = 38.dp,
                        iconSize = 18.dp,
                        tint = colors.error,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = FarFajrSpacing.ScreenMargin,
                end = FarFajrSpacing.ScreenMargin,
                top = FarFajrSpacing.Xs,
                bottom = FarFajrSpacing.Huge,
            ),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
        ) {
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FarFajrField(
                        value = title,
                        onValueChange = { updated ->
                            title = updated.take(60)
                            error = null
                        },
                        label = "Judul catatan",
                        placeholder = "Contoh: Adab sebelum membaca",
                    )
                    Text(
                        text = "${title.length}/60 karakter",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "body") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FarFajrField(
                        value = body,
                        onValueChange = { updated -> body = updated.take(2000) },
                        label = "Isi catatan",
                        placeholder = "Tulis catatan pribadi di sini...",
                        singleLine = false,
                    )
                    Text(
                        text = "${body.length}/2000 karakter",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "link") {
                Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
                    FarFajrOverline(text = "Kaitkan ke kumpulan")
                    if (lists.isEmpty()) {
                        Text(
                            text = "Belum ada kumpulan. Buat kumpulan dulu dari tab Kumpulan Kustom.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    } else {
                        NoteKumpulanChoice(
                            label = "Tidak dikaitkan",
                            selected = linkedListId == null,
                            onClick = { linkedListId = null },
                        )
                        lists.forEach { list ->
                            NoteKumpulanChoice(
                                label = list.name,
                                selected = linkedListId == list.id,
                                onClick = { linkedListId = list.id },
                            )
                        }
                    }
                }
            }

            if (error != null) {
                item(key = "error") {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.error,
                    )
                }
            }

            item(key = "submit") {
                FarFajrPrimaryButton(
                    text = if (existing == null) "Simpan Catatan" else "Simpan Perubahan",
                    icon = FarFajrIcons.Check,
                    onClick = ::submit,
                    enabled = !busy,
                    loading = busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showDeleteDialog && existing != null) {
        FarFajrConfirmDialog(
            title = "Hapus catatan?",
            message = "\"${existing.title}\" akan dihapus dari perangkat. Kumpulan yang dikaitkan tidak ikut terhapus.",
            confirmLabel = "Hapus",
            destructive = true,
            onConfirm = {
                showDeleteDialog = false
                scope.launch {
                    actions.deleteNote(existing.id)
                    onBack()
                }
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun NoteKumpulanChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(FarFajrRadius.Md))
            .background(if (selected) colors.primary.copy(alpha = 0.12f) else colors.surfaceMuted)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) colors.primary else colors.surfaceInset),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = FarFajrIcons.Check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
