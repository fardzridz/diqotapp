package id.farfajr.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrSearchField
import id.farfajr.core.nativebridge.SholawatJenis
import id.farfajr.core.nativebridge.SholawatKind
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState

internal sealed interface CatalogFilter {
    data object All : CatalogFilter
    data object Favorites : CatalogFilter
    data class Jenis(val jenis: SholawatJenis) : CatalogFilter
}

/** Urutan chip jenis mengikuti menu Sholawat Lengkap: Suluk, Arab, Lokal. */
internal val catalogJenisOrder = listOf(SholawatJenis.Suluk, SholawatJenis.Arab, SholawatJenis.Lokal)

internal fun CatalogFilter.key(): String = when (this) {
    CatalogFilter.All -> "all"
    CatalogFilter.Favorites -> "favorites"
    is CatalogFilter.Jenis -> "jenis:${jenis.name}"
}

@Composable
fun SholawatCatalogScreen(
    catalog: SholawatCatalog?,
    loading: Boolean,
    errorMessage: String?,
    userState: SholawatUserState,
    onRetry: () -> Unit,
    onOpenReading: (String, List<String>) -> Unit,
    onOpenMajelis: () -> Unit = {},
    searchFocusToken: Int = 0,
    showHeader: Boolean = true,
    applyTopInset: Boolean = true,
    bottomPadding: Dp = FarFajrSpacing.BottomNavSpace,
) {
    val colors = FarFajrTheme.colors
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<CatalogFilter>(CatalogFilter.All) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    LaunchedEffect(searchFocusToken, catalog != null) {
        if (searchFocusToken > 0 && catalog != null) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val allReadings = remember(catalog) {
        catalog?.readings(kind = SholawatKind.Sholawat).orEmpty()
    }
    val summariesById = remember(allReadings) { allReadings.associateBy { it.id } }
    val lastReadPair = remember(userState.history, summariesById) {
        userState.lastRead()?.let { entry ->
            summariesById[entry.readingId]?.let { summary -> entry to summary }
        }
    }
    val filters = remember {
        buildList {
            add(CatalogFilter.All to "Semua")
            catalogJenisOrder.forEach { jenis ->
                add(CatalogFilter.Jenis(jenis) to jenis.label)
            }
            add(CatalogFilter.Favorites to "Favorit")
        }
    }
    val results = remember(catalog, query, filter, userState.favorites, allReadings) {
        if (catalog == null) {
            emptyList()
        } else {
            val trimmed = query.trim()
            val base = if (trimmed.isEmpty()) {
                when (val current = filter) {
                    is CatalogFilter.Jenis -> catalog.readings(jenis = current.jenis)
                    else -> allReadings
                }
            } else {
                val hits = catalog.search(trimmed).filter { it.kind == SholawatKind.Sholawat }
                when (val current = filter) {
                    is CatalogFilter.Jenis -> hits.filter { it.jenis == current.jenis }
                    else -> hits
                }
            }
            if (filter == CatalogFilter.Favorites) {
                base.filter { it.id in userState.favorites }
            } else {
                base
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .then(if (applyTopInset) Modifier.statusBarsPadding() else Modifier),
        contentPadding = PaddingValues(
            start = FarFajrSpacing.ScreenMargin,
            end = FarFajrSpacing.ScreenMargin,
            top = FarFajrSpacing.Lg,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
    ) {
        if (showHeader) {
            item(key = "header") {
                CatalogHeader(onOpenMajelis = onOpenMajelis)
            }
        }

        if (catalog == null) {
            item(key = "state") {
                if (loading) {
                    CatalogLoadingState()
                } else {
                    FarFajrEmptyState(
                        icon = FarFajrIcons.Info,
                        title = "Buku Sholawat belum bisa dimuat",
                        description = errorMessage ?: "Katalog sholawat gagal dimuat.",
                        actionLabel = "Coba lagi",
                        onAction = onRetry,
                    )
                }
            }
        } else {
            item(key = "search") {
                FarFajrSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Cari judul atau penggalan bacaan",
                    focusRequester = searchFocusRequester,
                )
            }

            item(key = "tabs") {
                CategoryTextTabs(
                    filters = filters,
                    selected = filter,
                    onSelect = {
                        filter = it
                        focusManager.clearFocus()
                    },
                )
            }

            if (query.isBlank() && filter == CatalogFilter.All && lastReadPair != null) {
                item(key = "resume") {
                    ResumeReadingCard(
                        entry = lastReadPair.first,
                        summary = lastReadPair.second,
                        onOpen = { onOpenReading(lastReadPair.second.id, allReadings.map { it.id }) },
                        onOpenHistory = { showHistorySheet = true },
                    )
                }
            }

            if (results.isNotEmpty()) {
                item(key = "section-head") {
                    CatalogResultsHeader(query = query, filter = filter, count = results.size)
                }
                items(items = results, key = { it.id }) { summary ->
                    ReadingCard(
                        summary = summary,
                        isFavorite = summary.id in userState.favorites,
                        onClick = { onOpenReading(summary.id, results.map { it.id }) },
                    )
                }
            } else {
                item(key = "empty") {
                    CatalogEmptyState(
                        query = query.trim(),
                        filter = filter,
                        onClearSearch = {
                            query = ""
                            focusManager.clearFocus()
                        },
                        onShowAll = { filter = CatalogFilter.All },
                    )
                }
            }

            item(key = "curation") {
                CurationCard(
                    info = catalog.info,
                    onOpenSource = { showSourceSheet = true },
                )
            }
        }
    }

    val loaded = catalog
    if (showSourceSheet && loaded != null) {
        SourceInfoSheet(info = loaded.info, onDismiss = { showSourceSheet = false })
    }
    if (showHistorySheet && loaded != null) {
        HistorySheet(
            history = userState.history,
            catalog = loaded,
            onDismiss = { showHistorySheet = false },
            onOpenReading = { readingId ->
                showHistorySheet = false
                onOpenReading(readingId, allReadings.map { it.id })
            },
        )
    }
}

@Composable
private fun CatalogLoadingState() {
    val colors = FarFajrTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = FarFajrSpacing.Giant),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
    ) {
        CircularProgressIndicator(
            color = colors.primary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = "Memuat katalog sholawat...",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CatalogEmptyState(
    query: String,
    filter: CatalogFilter,
    onClearSearch: () -> Unit,
    onShowAll: () -> Unit,
) {
    when {
        query.isNotEmpty() -> FarFajrEmptyState(
            icon = FarFajrIcons.Search,
            title = "Belum ada yang cocok",
            description = if (filter == CatalogFilter.Favorites) {
                "Tidak ada bacaan favorit yang cocok dengan \"$query\"."
            } else {
                "Tidak ada bacaan yang cocok dengan \"$query\". Coba kata lain, misalnya \"tibbil\", \"burdah\", atau \"salam\"."
            },
            actionLabel = "Hapus pencarian",
            onAction = onClearSearch,
        )
        filter == CatalogFilter.Favorites -> FarFajrEmptyState(
            icon = FarFajrIcons.StarOutline,
            title = "Belum ada bacaan favorit",
            description = "Tekan ikon bintang saat membaca untuk menyimpan bacaan di sini.",
            actionLabel = "Lihat semua bacaan",
            onAction = onShowAll,
        )
        filter is CatalogFilter.Jenis -> FarFajrEmptyState(
            icon = FarFajrIcons.Book,
            title = "Belum ada teks ${filter.jenis.label}",
            description = "Edisi konten ini belum memuat bacaan untuk jenis tersebut. Lihat semua bacaan yang tersedia.",
            actionLabel = "Lihat semua bacaan",
            onAction = onShowAll,
        )
        else -> FarFajrEmptyState(
            icon = FarFajrIcons.Book,
            title = "Buku Sholawat belum berisi bacaan",
            description = "Paket konten tidak memuat bacaan yang bisa ditampilkan.",
        )
    }
}
