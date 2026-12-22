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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrSearchField
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState
import id.farfajr.core.sholawat.customReadingMatchesQuery
import java.util.Locale

@Composable
fun FavoritesScreen(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    onBack: () -> Unit,
    onOpenReading: (String, ReaderSession?) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val focusManager = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    BackHandler(onBack = onBack)

    val allReadings = remember(catalog) { catalog.readings() }
    val allFavorites = remember(allReadings, userState.favorites, userState.customReadings, userState.editedTitles) {
        val catalogFavorites = allReadings
            .filter { it.id in userState.favorites }
            .map { it.toItemUi(userState.editedTitles) }
        val customFavorites = userState.customReadings
            .filter { it.id in userState.favorites }
            .map { it.toItemUi(userState.editedTitles) }
        (catalogFavorites + customFavorites).sortedWith(
            compareBy({ it.title.lowercase(Locale.ROOT) }, { it.id }),
        )
    }
    val results = remember(allFavorites, catalog, query, userState.favorites, userState.customReadings) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            allFavorites
        } else {
            val catalogHitIds = catalog.search(trimmed).map { it.id }.toSet()
            val customHitIds = userState.customReadings
                .filter { it.id in userState.favorites && customReadingMatchesQuery(it, trimmed) }
                .map { it.id }
                .toSet()
            allFavorites.filter { item ->
                if (item.isCustom) item.id in customHitIds else item.id in catalogHitIds
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding(),
    ) {
        FarFajrSubpageTopBar(title = "Favorit", onBack = onBack)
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
            if (allFavorites.isEmpty()) {
                item(key = "empty") {
                    FarFajrEmptyState(
                        icon = FarFajrIcons.StarOutline,
                        title = "Belum ada favorit",
                        description = "Tekan bintang saat membaca untuk menyimpan bacaan di sini.",
                        actionLabel = "Lihat semua bacaan",
                        onAction = onBack,
                    )
                }
            } else {
                item(key = "search") {
                    FarFajrSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "Cari di favorit...",
                    )
                }
                if (results.isEmpty()) {
                    item(key = "no-result") {
                        FarFajrEmptyState(
                            icon = FarFajrIcons.Search,
                            title = "Tidak ada favorit yang cocok",
                            description = "Tidak ada bacaan favorit yang cocok dengan \"${query.trim()}\".",
                            actionLabel = "Hapus pencarian",
                            onAction = {
                                query = ""
                                focusManager.clearFocus()
                            },
                        )
                    }
                } else {
                    item(key = "count") {
                        Text(
                            text = "${results.size} bacaan",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                    val queueIds = results.map { it.id }
                    items(items = results, key = { it.id }) { item ->
                        SholawatReadingItemCard(
                            item = item,
                            meta = itemMeta(item),
                            onClick = { onOpenReading(item.id, ReaderSession(readingIds = queueIds)) },
                        )
                    }
                }
            }
        }
    }
}
