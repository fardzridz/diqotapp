package id.far.diqot.feature.music

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import id.far.diqot.core.designsystem.components.DiqotSettingsDivider
import id.far.diqot.core.designsystem.components.DiqotSettingsGroupCard
import id.far.diqot.core.designsystem.components.DiqotSettingsNavRow
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicUserState
import id.far.diqot.core.music.normalizeSearchQuery
import id.far.diqot.core.nativebridge.MusicBrowseCard
import id.far.diqot.core.nativebridge.MusicCollectionDetail
import id.far.diqot.core.nativebridge.MusicSearchFilter
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.platform.media.MusicPlayerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tab utama Modul Alhan: pencarian lagu (Innertube lewat Rust), kategori kurasi dari paket
 * modul, riwayat pencarian, favorit, dan kartu "Lanjut putar".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MusicTabScreen(
    userState: MusicUserState,
    homeQueries: List<String>,
    homeState: MusicHomeState,
    playerState: MusicPlayerState,
    actions: MusicActions,
    onMore: (MusicSong) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var searchFilterKey by rememberSaveable { mutableStateOf(MusicSearchFilter.Songs.name) }
    val searchFilter = MusicSearchFilter.entries.firstOrNull { it.name == searchFilterKey }
        ?: MusicSearchFilter.Songs
    var results by remember { mutableStateOf<List<MusicSong>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var retryToken by remember { mutableIntStateOf(0) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var collectionSheet by remember { mutableStateOf<MusicCollectionDetail?>(null) }
    var releasesSheet by remember { mutableStateOf(false) }
    var loadingCollectionTitle by remember { mutableStateOf<String?>(null) }
    val openCollection: (MusicBrowseCard) -> Unit = { card ->
        if (loadingCollectionTitle == null) {
            loadingCollectionTitle = card.title
            scope.launch {
                actions.loadCollection(card.browseId).fold(
                    onSuccess = { collectionSheet = it },
                    onFailure = { error ->
                        Toast.makeText(
                            context,
                            error.message?.takeIf { it.isNotBlank() } ?: "Gagal memuat album.",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
                loadingCollectionTitle = null
            }
        }
    }
    val favorites = userState.favorites
    val playlists = userState.playlists
    val hasMiniPlayer = playerState.current != null
    val cleanQuery = normalizeSearchQuery(query)
    val historyMatches = remember(userState.searchHistory, cleanQuery) {
        if (cleanQuery.isEmpty()) {
            emptyList()
        } else {
            userState.searchHistory
                .map { it.query }
                .filter { it.contains(cleanQuery, ignoreCase = true) && !it.equals(cleanQuery, ignoreCase = true) }
                .take(5)
        }
    }
    val onlineSuggestions = remember(suggestions, historyMatches, cleanQuery) {
        val seen = historyMatches.map { it.lowercase() }.toSet() + cleanQuery.lowercase()
        suggestions
            .filter { it.lowercase() !in seen }
            .distinctBy { it.lowercase() }
            .take(6)
    }

    LaunchedEffect(query, searchFilter, retryToken) {
        val clean = normalizeSearchQuery(query)
        if (clean.isEmpty()) {
            results = emptyList()
            searching = false
            searchError = null
            return@LaunchedEffect
        }
        delay(400L)
        searching = true
        searchError = null
        val result = actions.search(clean, searchFilter)
        searching = false
        result.fold(
            onSuccess = { songs -> results = songs },
            onFailure = { error ->
                results = emptyList()
                searchError = error.message?.takeIf { it.isNotBlank() } ?: "Pencarian gagal. Coba lagi."
            },
        )
    }

    // Saran daring menyusul setelah pengguna berhenti mengetik; respons lama otomatis batal.
    LaunchedEffect(query) {
        val clean = normalizeSearchQuery(query)
        if (clean.isEmpty()) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(150L)
        suggestions = actions.suggestSearch(clean).getOrDefault(emptyList()).take(10)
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
                onValueChange = {
                    query = it
                    suggestions = emptyList()
                },
                placeholder = "Cari lagu atau artis",
                onClear = {
                    query = ""
                    suggestions = emptyList()
                },
                onSearch = { cleanQuery.takeIf { it.isNotEmpty() }?.let(actions.recordSearch) },
            )
        }
        if (cleanQuery.isNotEmpty()) {
            item(key = "search-filter") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
                ) {
                    listOf(
                        MusicSearchFilter.Songs to "Lagu",
                        MusicSearchFilter.Videos to "Video",
                        MusicSearchFilter.All to "Semua",
                    ).forEach { (filter, label) ->
                        DiqotFilterChip(
                            text = label,
                            selected = searchFilter == filter,
                            onClick = { searchFilterKey = filter.name },
                            modifier = Modifier.weight(1f),
                            fillWidth = true,
                        )
                    }
                }
            }
            if (historyMatches.isNotEmpty() || onlineSuggestions.isNotEmpty()) {
                item(key = "search-suggestions") {
                    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                        Text(
                            text = "Saran",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                            historyMatches.forEach { suggestion ->
                                DiqotFilterChip(
                                    text = suggestion,
                                    leadingIcon = DiqotIcons.History,
                                    onClick = {
                                        actions.recordSearch(suggestion)
                                        query = suggestion
                                    },
                                )
                            }
                            onlineSuggestions.forEach { suggestion ->
                                DiqotFilterChip(
                                    text = suggestion,
                                    leadingIcon = DiqotIcons.Search,
                                    onClick = {
                                        actions.recordSearch(suggestion)
                                        query = suggestion
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (cleanQuery.isEmpty()) {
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

            // Tangga lagu dari YouTube Music (judul mengikuti wilayah yang dilaporkan sumber).
            if (homeState.chartLoading || homeState.chartSongs.isNotEmpty() || homeState.chartError != null) {
                val chartTitle = homeState.chartTitle.ifBlank { "Tangga lagu" }
                item(key = "chart-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = chartTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (homeState.chartSongs.size > 5) {
                            DiqotTextButton(
                                text = "Lihat semua",
                                onClick = {
                                    collectionSheet = MusicCollectionDetail(
                                        title = chartTitle,
                                        subtitle = "",
                                        artist = "",
                                        thumbnailUrl = homeState.chartSongs.firstOrNull()?.thumbnailUrl.orEmpty(),
                                        songs = homeState.chartSongs,
                                    )
                                },
                            )
                        }
                    }
                }
                item(key = "chart") {
                    when {
                        homeState.chartSongs.isNotEmpty() -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
                        ) {
                            homeState.chartSongs.forEachIndexed { index, song ->
                                MusicCoverCard(
                                    title = song.title,
                                    subtitle = song.artists.joinToString(", ").ifBlank { "Tanpa artis" },
                                    artworkUrl = song.thumbnailUrl,
                                    onClick = { actions.playSongs(homeState.chartSongs, index) },
                                )
                            }
                        }

                        homeState.chartLoading -> HomeLoadingRow("Memuat tangga lagu…")
                        else -> HomeSectionError(
                            message = homeState.chartError ?: "Gagal memuat tangga lagu.",
                            onRetry = { actions.refreshHome(true) },
                        )
                    }
                }
                if (homeState.chartSongs.isNotEmpty() && homeState.chartError != null) {
                    item(key = "chart-stale") {
                        HomeSectionError(
                            message = homeState.chartError.orEmpty(),
                            onRetry = { actions.refreshHome(true) },
                        )
                    }
                }
            }

            // Rilisan terbaru (album); memilih album membuka daftar lagunya.
            if (homeState.albumsLoading || homeState.albums.isNotEmpty() || homeState.albumsError != null) {
                item(key = "releases-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Rilis terbaru",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (homeState.albums.size > 6) {
                            DiqotTextButton(
                                text = "Lihat semua",
                                onClick = { releasesSheet = true },
                            )
                        }
                    }
                }
                item(key = "releases") {
                    when {
                        homeState.albums.isNotEmpty() -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
                        ) {
                            homeState.albums.take(10).forEach { album ->
                                MusicCoverCard(
                                    title = album.title,
                                    subtitle = album.subtitle,
                                    artworkUrl = album.thumbnailUrl,
                                    onClick = { openCollection(album) },
                                )
                            }
                        }

                        homeState.albumsLoading -> HomeLoadingRow("Memuat rilisan terbaru…")
                        else -> HomeSectionError(
                            message = homeState.albumsError ?: "Gagal memuat rilisan terbaru.",
                            onRetry = { actions.refreshHome(true) },
                        )
                    }
                }
                loadingCollectionTitle?.let { title ->
                    item(key = "album-loading") {
                        HomeLoadingRow("Memuat album $title…")
                    }
                }
                if (homeState.albums.isNotEmpty() && homeState.albumsError != null) {
                    item(key = "releases-stale") {
                        HomeSectionError(
                            message = homeState.albumsError.orEmpty(),
                            onRetry = { actions.refreshHome(true) },
                        )
                    }
                }
            }

            item(key = "playlist-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Koleksi kamu",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    DiqotTextButton(
                        text = "Buat",
                        onClick = { showCreatePlaylist = true },
                    )
                }
            }
            item(key = "playlists") {
                if (playlists.isEmpty()) {
                    DiqotCard(
                        onClick = { showCreatePlaylist = true },
                        contentPadding = PaddingValues(DiqotSpacing.Md),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Buat playlist",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Simpan lagu pilihanmu di sini",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                } else {
                    DiqotSettingsGroupCard {
                        playlists.forEachIndexed { index, playlist ->
                            DiqotSettingsNavRow(
                                icon = DiqotIcons.Folder,
                                title = playlist.name,
                                subtitle = "${playlist.songs.size} lagu",
                                onClick = { selectedPlaylistId = playlist.id },
                            )
                            if (index < playlists.lastIndex) {
                                DiqotSettingsDivider()
                            }
                        }
                    }
                }
            }

            if (homeQueries.isNotEmpty()) {
                item(key = "kategori") {
                    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                        Text(
                            text = "Pilihan",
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
                        isCurrent = playerState.current?.videoId == song.videoId,
                        onMore = onMore,
                    )
                }
            }

            if (
                lastPlayed == null &&
                homeQueries.isEmpty() &&
                userState.searchHistory.isEmpty() &&
                favorites.isEmpty() &&
                homeState.chartSongs.isEmpty() &&
                homeState.albums.isEmpty()
            ) {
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
                        description = "Coba kata lain atau ganti filter pencarian.",
                    )
                }

                else -> {
                    val best = results.first()
                    item(key = "best-result-title") {
                        Text(
                            text = "Hasil terbaik",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary,
                        )
                    }
                    item(key = "result-${best.videoId}") {
                        MusicSongRow(
                            song = best,
                            onClick = {
                                actions.recordSearch(cleanQuery)
                                actions.playSongs(results, 0)
                            },
                            isCurrent = playerState.current?.videoId == best.videoId,
                            onMore = onMore,
                        )
                    }
                    if (results.size > 1) {
                        item(key = "results-title") {
                            Text(
                                text = "Lagu lainnya · ${results.size - 1}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textSecondary,
                            )
                        }
                        itemsIndexed(
                            results.drop(1),
                            key = { _, song -> "result-${song.videoId}" },
                        ) { index, song ->
                            MusicSongRow(
                                song = song,
                                onClick = {
                                    actions.recordSearch(cleanQuery)
                                    actions.playSongs(results, index + 1)
                                },
                                isCurrent = playerState.current?.videoId == song.videoId,
                                onMore = onMore,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        CreatePlaylistSheet(
            onCreate = { name -> actions.createPlaylist(name, null) },
            onDismiss = { showCreatePlaylist = false },
        )
    }
    selectedPlaylistId?.let { playlistId ->
        val playlist = playlists.firstOrNull { it.id == playlistId }
        if (playlist != null) {
            PlaylistDetailSheet(
                playlist = playlist,
                onMore = onMore,
                onPlay = { songs, index -> actions.playSongs(songs, index) },
                onRemoveSong = { id, videoId -> actions.removeSongFromPlaylist(id, videoId) },
                onDeletePlaylist = { id -> actions.deletePlaylist(id) },
                onDismiss = { selectedPlaylistId = null },
            )
        }
    }
    collectionSheet?.let { detail ->
        MusicCollectionSheet(
            detail = detail,
            playerState = playerState,
            actions = actions,
            onMore = onMore,
            onDismiss = { collectionSheet = null },
        )
    }
    if (releasesSheet) {
        MusicReleasesSheet(
            albums = homeState.albums,
            onAlbum = { album ->
                releasesSheet = false
                openCollection(album)
            },
            onDismiss = { releasesSheet = false },
        )
    }
}

@Composable
private fun HomeLoadingRow(text: String) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = DiqotSpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = colors.primary,
            strokeWidth = 2.dp,
        )
        Spacer(Modifier.width(DiqotSpacing.Sm))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun HomeSectionError(message: String, onRetry: () -> Unit) {
    val colors = DiqotTheme.colors
    DiqotCard(
        contentPadding = PaddingValues(DiqotSpacing.Md),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.error,
        )
        DiqotTextButton(text = "Coba lagi", onClick = onRetry)
    }
}
