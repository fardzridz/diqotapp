package id.far.diqot.feature.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotEmptyState
import id.far.diqot.core.designsystem.components.DiqotFilterChip
import id.far.diqot.core.designsystem.components.DiqotIconCircle
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotSearchField
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicUserState
import id.far.diqot.core.music.normalizeSearchQuery
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.platform.media.MusicPlayerState
import kotlinx.coroutines.delay

/**
 * Tab utama Modul Alhan: pencarian lagu (Innertube lewat Rust), kategori kurasi dari paket
 * modul, riwayat pencarian, favorit, dan kartu "Lanjut putar".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MusicTabScreen(
    userState: MusicUserState,
    homeQueries: List<String>,
    playerState: MusicPlayerState,
    actions: MusicActions,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<MusicSong>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }
    val favorites = userState.favorites
    val favoriteIds = remember(favorites) { favorites.map { it.videoId }.toSet() }
    val hasMiniPlayer = playerState.current != null

    LaunchedEffect(query, retryToken) {
        val clean = normalizeSearchQuery(query)
        if (clean.isEmpty()) {
            results = emptyList()
            searching = false
            searchError = null
            return@LaunchedEffect
        }
        delay(450L)
        searching = true
        searchError = null
        val result = actions.search(clean)
        searching = false
        result.fold(
            onSuccess = { songs ->
                results = songs
                actions.recordSearch(clean)
            },
            onFailure = { error ->
                results = emptyList()
                searchError = error.message?.takeIf { it.isNotBlank() } ?: "Pencarian gagal. Coba lagi."
            },
        )
    }

    DiqotLazyScaffold(
        modifier = modifier,
        bottomInset = musicTabBottomInset(hasMiniPlayer),
        applyNavigationBarInset = false,
        jadeTopGradient = true,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        item(key = "header") {
            Text(
                text = "Alhan",
                style = MaterialTheme.typography.displayLarge,
                color = colors.textPrimary,
            )
        }
        item(key = "search") {
            DiqotSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Cari lagu atau artis",
                onClear = { query = "" },
            )
        }

        if (normalizeSearchQuery(query).isEmpty()) {
            val lastPlayed = userState.lastPlayed
            if (lastPlayed != null) {
                item(key = "resume") {
                    DiqotCard(
                        onClick = actions.resumeLastPlayed,
                        contentPadding = PaddingValues(DiqotSpacing.Md),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MusicArtwork(
                                url = lastPlayed.thumbnailUrl,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                iconSize = 20.dp,
                            )
                            Spacer(Modifier.width(DiqotSpacing.Md))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                DiqotOverline(text = "Lanjut putar")
                                Text(
                                    text = lastPlayed.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = lastPlayed.artists.joinToString(", ").ifBlank { "Tanpa artis" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            DiqotIconCircle(
                                icon = DiqotIcons.Play,
                                size = 40.dp,
                                containerColor = colors.primary,
                                tint = colors.onPrimary,
                                iconSize = 18.dp,
                            )
                        }
                    }
                }
            }

            if (homeQueries.isNotEmpty()) {
                item(key = "kategori") {
                    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                        Text(
                            text = "Pilih suasana",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                            homeQueries.forEach { curated ->
                                DiqotFilterChip(
                                    text = curated,
                                    onClick = { query = curated },
                                )
                            }
                        }
                    }
                }
            }

            if (userState.searchHistory.isNotEmpty()) {
                item(key = "history") {
                    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Pencarian terakhir",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            DiqotTextButton(text = "Hapus", onClick = actions.clearSearchHistory)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                            userState.searchHistory.forEach { entry ->
                                DiqotFilterChip(
                                    text = entry.query,
                                    leadingIcon = DiqotIcons.Search,
                                    onClick = { query = entry.query },
                                )
                            }
                        }
                    }
                }
            }

            if (favorites.isNotEmpty()) {
                item(key = "favorites-title") {
                    Text(
                        text = "Favorit",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                }
                val favoriteSongs = favorites.map { it.toSong() }
                itemsIndexed(favoriteSongs, key = { _, song -> "fav-${song.videoId}" }) { index, song ->
                    MusicSongRow(
                        song = song,
                        onClick = { actions.playSongs(favoriteSongs, index) },
                        isFavorite = true,
                        isCurrent = playerState.current?.videoId == song.videoId,
                        onToggleFavorite = { actions.toggleFavorite(song) },
                    )
                }
            }

            if (lastPlayed == null && homeQueries.isEmpty() && userState.searchHistory.isEmpty() && favorites.isEmpty()) {
                item(key = "empty") {
                    DiqotEmptyState(
                        icon = DiqotIcons.Music,
                        title = "Cari lagu untuk mulai mendengarkan",
                        description = "Ketik judul lagu atau nama artis di kolom pencarian di atas.",
                    )
                }
            }
        } else {
            when {
                searching -> item(key = "loading") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = DiqotSpacing.Lg),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = colors.primary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(DiqotSpacing.Md))
                        Text(
                            text = "Mencari lagu…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                searchError != null -> item(key = "error") {
                    DiqotCard(
                        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
                    ) {
                        Text(
                            text = "Pencarian gagal",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = searchError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                        )
                        DiqotTonalButton(
                            text = "Coba lagi",
                            icon = DiqotIcons.Refresh,
                            onClick = { retryToken++ },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                results.isEmpty() -> item(key = "no-result") {
                    DiqotEmptyState(
                        icon = DiqotIcons.Search,
                        title = "Tidak ada hasil",
                        description = "Coba kata lain atau periksa ejaan pencarian.",
                    )
                }

                else -> {
                    item(key = "results-title") {
                        Text(
                            text = "Hasil pencarian · ${results.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary,
                        )
                    }
                    itemsIndexed(results, key = { _, song -> song.videoId }) { index, song ->
                        MusicSongRow(
                            song = song,
                            onClick = { actions.playSongs(results, index) },
                            isFavorite = song.videoId in favoriteIds,
                            isCurrent = playerState.current?.videoId == song.videoId,
                            onToggleFavorite = { actions.toggleFavorite(song) },
                        )
                    }
                }
            }
        }
    }
}
