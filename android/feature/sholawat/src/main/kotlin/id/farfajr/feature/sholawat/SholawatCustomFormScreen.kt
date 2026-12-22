package id.farfajr.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrField
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar
import id.farfajr.core.nativebridge.SholawatJenis
import id.farfajr.core.sholawat.SholawatCustomReading
import id.farfajr.core.sholawat.newSholawatEntityId
import kotlinx.coroutines.launch

@Composable
fun SholawatCustomFormScreen(
    existing: SholawatCustomReading?,
    actions: SholawatLibraryActions,
    onBack: () -> Unit,
) {
    val colors = FarFajrTheme.colors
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
        val cleanTitle = title.trim()
        val cleanPrimary = primaryText.trim()
        when {
            cleanTitle.isEmpty() -> {
                error = "Judul sholawat wajib diisi."
                return
            }
            cleanPrimary.isEmpty() -> {
                error = if (jenis == SholawatJenis.Arab) {
                    "Teks Arab wajib diisi."
                } else {
                    "Teks / Lirik wajib diisi."
                }
                return
            }
        }
        val now = System.currentTimeMillis()
        val reading = SholawatCustomReading(
            id = existing?.id ?: newSholawatEntityId("custom"),
            title = cleanTitle.take(80),
            jenis = jenis,
            primaryText = cleanPrimary.take(4000),
            latin = if (jenis == SholawatJenis.Arab) latin.trim().take(4000) else "",
            translation = translation.trim().take(4000),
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding(),
    ) {
        FarFajrSubpageTopBar(
            title = if (existing == null) "Tambah Sholawat" else "Edit Sholawat",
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
                bottom = FarFajrSpacing.Huge,
            ),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
        ) {
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FarFajrField(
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
                Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
                    FarFajrOverline(text = "Kategori / Jenis")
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
                FarFajrField(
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
                    FarFajrField(
                        value = latin,
                        onValueChange = { updated -> latin = updated.take(4000) },
                        label = "Latin (opsional)",
                        placeholder = "Tulis transliterasi Latin di sini...",
                        singleLine = false,
                    )
                }
            }
            item(key = "translation") {
                FarFajrField(
                    value = translation,
                    onValueChange = { updated -> translation = updated.take(4000) },
                    label = "Arti (opsional)",
                    placeholder = "Tulis terjemahan Indonesia di sini...",
                    singleLine = false,
                )
            }
            item(key = "info") {
                FarFajrCard(
                    color = colors.surfaceMuted,
                    elevated = false,
                    shape = RoundedCornerShape(FarFajrRadius.Card),
                    contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs),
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
                FarFajrPrimaryButton(
                    text = if (existing == null) "Tambah ke Sholawat Lengkap" else "Simpan perubahan",
                    icon = FarFajrIcons.Check,
                    onClick = ::submit,
                    enabled = !busy,
                    loading = busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = FarFajrSpacing.Xs),
                )
            }
        }
    }
}
