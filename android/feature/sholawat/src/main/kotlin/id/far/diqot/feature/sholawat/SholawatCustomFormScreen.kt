package id.far.diqot.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotSubpageTopBar
import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.sholawat.SholawatCustomReading
import id.far.diqot.core.sholawat.newSholawatEntityId
import kotlinx.coroutines.launch

@Composable
fun SholawatCustomFormScreen(
    existing: SholawatCustomReading?,
    actions: SholawatLibraryActions,
    onBack: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onBack)

    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var jenis by remember(existing?.id) { mutableStateOf(existing?.jenis ?: SholawatJenis.Arab) }
    var primaryText by remember(existing?.id) { mutableStateOf(existing?.primaryText.orEmpty()) }
    var latin by remember(existing?.id) {
        mutableStateOf(
            if (existing != null && existing.jenis == SholawatJenis.Arab) existing.latin else "",
        )
    }
    var translation by remember(existing?.id) { mutableStateOf(existing?.translation.orEmpty()) }
    var error by remember(existing?.id) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun submit() {
        if (busy) return
        val now = System.currentTimeMillis()
        // Trim, batas panjang, wajib judul/teks, dan Latin non-Arab divalidasi di Rust
        // (`sholawat-engine` lewat `SholawatRepository.saveCustomReading`).
        val reading = SholawatCustomReading(
            id = existing?.id ?: newSholawatEntityId("custom"),
            title = title,
            jenis = jenis,
            primaryText = primaryText,
            latin = latin,
            translation = translation,
            createdAtEpochMs = existing?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now,
        )
        busy = true
        error = null
        scope.launch {
            actions.saveCustomReading(reading).fold(
                onSuccess = {
                    busy = false
                    onBack()
                },
                onFailure = { failure ->
                    error = failure.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal menyimpan konten kustom."
                    busy = false
                },
            )
        }
    }

    DiqotLazyScaffold(
        topBar = {
            DiqotSubpageTopBar(
                title = if (existing == null) "Tambah Sholawat" else "Edit Sholawat",
                onBack = onBack,
            )
        },
        topPadding = DiqotSpacing.Xs,
        bottomInset = DiqotSpacing.Huge,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
    ) {
        item(key = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DiqotField(
                    value = title,
                    onValueChange = { updated ->
                        title = updated.take(80)
                        error = null
                    },
                    label = "Judul Sholawat",
                    placeholder = "Contoh: Addinu Lana / Busyrolana",
                )
                Text(
                    text = "${title.length}/80 karakter",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "jenis") {
            Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                DiqotOverline(text = "Kategori / Jenis")
                JenisChoiceChips(
                    selected = jenis,
                    onSelect = { selected ->
                        jenis = selected
                        error = null
                    },
                )
            }
        }
        item(key = "primary") {
            DiqotField(
                value = primaryText,
                onValueChange = { updated ->
                    primaryText = updated.take(4000)
                    error = null
                },
                label = if (jenis == SholawatJenis.Arab) "Teks Arab" else "Teks / Lirik",
                placeholder = if (jenis == SholawatJenis.Arab) {
                    "Tulis teks Arab sholawat di sini..."
                } else {
                    "Tulis lirik sholawat di sini..."
                },
                singleLine = false,
            )
        }
        if (jenis == SholawatJenis.Arab) {
            item(key = "latin") {
                DiqotField(
                    value = latin,
                    onValueChange = { updated -> latin = updated.take(4000) },
                    label = "Latin (opsional)",
                    placeholder = "Tulis transliterasi Latin di sini...",
                    singleLine = false,
                )
            }
        }
        item(key = "translation") {
            DiqotField(
                value = translation,
                onValueChange = { updated -> translation = updated.take(4000) },
                label = "Arti (opsional)",
                placeholder = "Tulis terjemahan Indonesia di sini...",
                singleLine = false,
            )
        }
        item(key = "info") {
            DiqotCard(
                color = colors.surfaceMuted,
                elevated = false,
                shape = DiqotShapes.Card,
                contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
            ) {
                Text(
                    text = "Konten kustom",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Disimpan di perangkat ini, diberi label \"Kustom, belum diverifikasi\", dan tidak mengubah katalog terverifikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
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
            DiqotPrimaryButton(
                text = if (existing == null) "Tambah ke Sholawat Lengkap" else "Simpan perubahan",
                icon = DiqotIcons.Check,
                onClick = ::submit,
                enabled = !busy,
                loading = busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = DiqotSpacing.Xs),
            )
        }
    }
}
