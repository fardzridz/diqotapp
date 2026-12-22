package id.farfajr.feature.sholawat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrSearchField
import id.farfajr.core.nativebridge.SholawatKind
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState
import id.farfajr.core.sholawat.customReadingMatchesQuery
import java.util.Locale

@Composable
fun SholawatHubScreen(
    catalog: SholawatCatalog?,
    loading: Boolean,
    errorMessage: String?,
    userState: SholawatUserState,
    onRetry: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSholawatLengkap: () -> Unit,
    onOpenKind: (SholawatKind) -> Unit,
    onOpenReading: (String, ReaderSession?) -> Unit,
    searchFocusToken: Int = 0,
) {
    val colors = FarFajrTheme.colors
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    var query by rememberSaveable { mutableStateOf("") }
    var resumeCollapsed by rememberSaveable { mutableStateOf(false) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    LaunchedEffect(searchFocusToken, catalog != null) {
        if (searchFocusToken > 0 && catalog != null) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val allCatalog = remember(catalog) { catalog?.readings().orEmpty() }
    val catalogById = remember(allCatalog) { allCatalog.associateBy { it.id } }
    val customById = remember(userState.customReadings) { userState.customReadings.associateBy { it.id } }
    val editedTitles = userState.editedTitles

    val trimmedQuery = query.trim()
    val lastReadPair = remember(userState.history, catalogById, customById, editedTitles) {
        userState.lastRead()?.let { entry ->
            val item = when {
                catalogById[entry.readingId] != null -> catalogById.getValue(entry.readingId).toItemUi(editedTitles)
                customById[entry.readingId] != null -> customById.getValue(entry.readingId).toItemUi(editedTitles)
                else -> null
            }
            item?.let { it to entry }
        }
    }
    val kindCounts = remember(allCatalog, userState.customReadings) {
        val counts = SholawatKind.entries.associateWith { kind ->
            allCatalog.count { it.kind == kind }
        }.toMutableMap()
        counts[SholawatKind.Sholawat] = (counts[SholawatKind.Sholawat] ?: 0) + userState.customReadings.size
        counts.toMap()
    }
    val sholawatCount = kindCounts[SholawatKind.Sholawat] ?: 0
    val searchItems = remember(catalog, trimmedQuery, userState.customReadings, editedTitles) {
        if (catalog == null || trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            val catalogHits = catalog.search(trimmedQuery).map { it.toItemUi(editedTitles) }
            val customHits = userState.customReadings
                .filter { customReadingMatchesQuery(it, trimmedQuery) }
                .map { it.toItemUi(editedTitles) }
            (catalogHits + customHits).sortedWith(
                compareBy({ it.title.lowercase(Locale.ROOT) }, { it.id }),
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = FarFajrSpacing.ScreenMargin,
            end = FarFajrSpacing.ScreenMargin,
            top = FarFajrSpacing.Md,
            bottom = FarFajrSpacing.BottomNavSpace,
        ),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
    ) {
        item(key = "header") {
            HubHeader(
                favoriteCount = userState.favorites.size,
                onOpenFavorites = if (catalog != null) onOpenFavorites else null,
                resumeTitle = lastReadPair?.first?.title,
                showResumeShortcut = resumeCollapsed && lastReadPair != null,
                onRestoreResume = { resumeCollapsed = false },
            )
        }

        if (catalog == null) {
            item(key = "state") {
                if (loading) {
                    HubLoadingState()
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
                    placeholder = "Cari di semua bacaan...",
                    focusRequester = searchFocusRequester,
                )
            }

            if (trimmedQuery.isNotEmpty()) {
                if (searchItems.isNotEmpty()) {
                    item(key = "search-head") {
                        HubResultsHeader(count = searchItems.size)
                    }
                    items(items = searchItems, key = { "search-${it.id}" }) { item ->
                        val queueIds = searchItems.map { it.id }
                        SholawatReadingItemCard(
                            item = item,
                            meta = itemMeta(item),
                            onClick = { onOpenReading(item.id, ReaderSession(readingIds = queueIds)) },
                        )
                    }
                } else {
                    item(key = "search-empty") {
                        FarFajrEmptyState(
                            icon = FarFajrIcons.Search,
                            title = "Belum ada yang cocok",
                            description = "Tidak ada bacaan yang cocok dengan \"$trimmedQuery\". Coba kata kunci lain.",
                            actionLabel = "Hapus pencarian",
                            onAction = {
                                query = ""
                                focusManager.clearFocus()
                            },
                        )
                    }
                }
            } else {
                if (lastReadPair != null) {
                    item(key = "resume") {
                        val (item, entry) = lastReadPair
                        AnimatedVisibility(
                            visible = !resumeCollapsed,
                            enter = fadeIn(tween(200)) + expandVertically(
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Top,
                            ),
                            exit = fadeOut(tween(130)) + shrinkVertically(
                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top,
                            ),
                        ) {
                            HubResumeCard(
                                item = item,
                                subtitle = "dibuka ${formatRelativeTime(entry.lastOpenedAtEpochMs)}",
                                onOpen = {
                                    onOpenReading(
                                        item.id,
                                        sessionForReading(catalog, userState, item.id, item.kind),
                                    )
                                },
                                onOpenHistory = { showHistorySheet = true },
                                onDismiss = { resumeCollapsed = true },
                            )
                        }
                    }
                }
                item(key = "featured") {
                    HubFeaturedCard(count = sholawatCount, onClick = onOpenSholawatLengkap)
                }
                item(key = "kind-grid") {
                    HubKindGrid(
                        counts = kindCounts,
                        onOpenKind = onOpenKind,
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
            customReadings = userState.customReadings,
            editedTitles = editedTitles,
            onDismiss = { showHistorySheet = false },
            onOpenReading = { readingId ->
                showHistorySheet = false
                onOpenReading(readingId, sessionForReading(loaded, userState, readingId))
            },
        )
    }
}

@Composable
private fun HubKindGrid(
    counts: Map<SholawatKind, Int>,
    onOpenKind: (SholawatKind) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        hubKindOrder.chunked(2).forEach { rowKinds ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowKinds.forEach { kind ->
                    HubKindTile(
                        kind = kind,
                        count = counts[kind] ?: 0,
                        onClick = { onOpenKind(kind) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HubResultsHeader(count: Int) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "Hasil pencarian",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$count bacaan",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun HubLoadingState() {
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
