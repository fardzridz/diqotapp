package id.far.diqot.feature.music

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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotSearchField
import id.far.diqot.core.designsystem.components.DiqotSettingsDivider
import id.far.diqot.core.designsystem.components.DiqotSettingsGroupCard
import id.far.diqot.core.designsystem.components.DiqotSettingsNavRow
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicUserState
import id.far.diqot.core.music.formatMusicDuration
import id.far.diqot.core.music.normalizeSearchQuery
import id.far.diqot.core.nativebridge.MusicCollectionDetail
import id.far.diqot.core.nativebridge.MusicNativeBridge
import id.far.diqot.core.nativebridge.MusicSearchFilter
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
    homeState: MusicHomeState,
    playerState: MusicPlayerState,
    actions: MusicActions,
    onMore: (MusicSong) -> Unit,
    isBarCollapsed: Boolean,
    onBarCollapsedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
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
    val favorites = userState.favorites
    val playlists = userState.playlists
    val hasMiniPlayer = playerState.current != null
    val listState = rememberLazyListState()
    val collapseScroll = rememberBarCollapseScrollConnection(
        listState = listState,
        isCollapsed = isBarCollapsed,
        enabled = hasMiniPlayer,
        onCollapsedChange = onBarCollapsedChange,
    )
    val cleanQuery = normalizeSearchQuery(query)
    // Topik "Pilihan" di beranda: hanya kueri Islami (paket lama disaring + bawaan aplikasi).
    val curatedQueries = remember(homeQueries) {
        val fromPack = homeQueries.filter { MusicNativeBridge.isIslamicText(it).getOrDefault(false) }
        (fromPack + MusicHomeDefaults.CuratedQueries).distinctBy { it.trim().lowercase() }
    }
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
        state = listState,
        nestedScrollConnection = collapseScroll,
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
                        // Satu baris dapat digeser ke kanan agar tidak memakan ruang vertikal.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
                        ) {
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
            val last = userState.lastPlayed
            if (last != null && playerState.connected && !hasMiniPlayer && !playerState.preparing) {
                item(key = "resume-session") {
                    DiqotSettingsGroupCard {
                        DiqotSettingsNavRow(
                            icon = DiqotIcons.Play,
                            title = "Lanjut putar",
                            subtitle = last.title,
                            trailingText = last.positionMs.takeIf { it >= 1_000L }
                                ?.let { formatMusicDuration((it / 1_000L).toInt()) },
                            onClick = actions.resumeLastPlayed,
                        )
                    }
                }
            }
            // Beranda Alhan hanya musik Islami; pencarian tetap bebas untuk semua musik.
            if (homeState.popularLoading || homeState.popularSongs.isNotEmpty() || homeState.popularError != null) {
                item(key = "popular-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Populer Islami",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (homeState.popularSongs.size > 5) {
                            DiqotTextButton(
                                text = "Lihat semua",
                                onClick = {
                                    collectionSheet = MusicCollectionDetail(
                                        title = "Populer Islami",
                                        subtitle = "Pilihan musik islami",
                                        artist = "",
                                        thumbnailUrl = homeState.popularSongs.firstOrNull()?.thumbnailUrl.orEmpty(),
                                        songs = homeState.popularSongs,
                                    )
                                },
                            )
                        }
                    }
                }
                item(key = "popular") {
                    when {
                        homeState.popularSongs.isNotEmpty() -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
                        ) {
                            homeState.popularSongs.forEachIndexed { index, song ->
                                MusicCoverCard(
                                    title = song.title,
                                    subtitle = song.artists.joinToString(", ").ifBlank { "Tanpa artis" },
                                    artworkUrl = song.thumbnailUrl,
                                    onClick = { actions.playSongs(homeState.popularSongs, index) },
                                )
                            }
                        }

                        homeState.popularLoading -> HomeLoadingRow("Memuat musik islami…")
                        else -> HomeSectionError(
                            message = homeState.popularError ?: "Gagal memuat musik islami.",
                            onRetry = { actions.refreshHome(true) },
                        )
                    }
                }
                if (homeState.popularSongs.isNotEmpty() && homeState.popularError != null) {
                    item(key = "popular-stale") {
                        HomeSectionError(
                            message = homeState.popularError.orEmpty(),
                            onRetry = { actions.refreshHome(true) },
                        )
                    }
                }
            }

            if (homeState.releaseLoading || homeState.releaseSongs.isNotEmpty() || homeState.releaseError != null) {
                item(key = "release-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Rilis terbaru Islami",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (homeState.releaseSongs.size > 5) {
                            DiqotTextButton(
                                text = "Lihat semua",
                                onClick = {
                                    collectionSheet = MusicCollectionDetail(
                                        title = "Rilis terbaru Islami",
                                        subtitle = "Rilisan terbaru bertema islami",
                                        artist = "",
                                        thumbnailUrl = homeState.releaseSongs.firstOrNull()?.thumbnailUrl.orEmpty(),
                                        songs = homeState.releaseSongs,
                                    )
                                },
                            )
                        }
                    }
                }
                item(key = "release") {
                    when {
                        homeState.releaseSongs.isNotEmpty() -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
                        ) {
                            homeState.releaseSongs.forEachIndexed { index, song ->
                                MusicCoverCard(
                                    title = song.title,
                                    subtitle = song.artists.joinToString(", ").ifBlank { "Tanpa artis" },
                                    artworkUrl = song.thumbnailUrl,
                                    onClick = { actions.playSongs(homeState.releaseSongs, index) },
                                )
                            }
                        }

                        homeState.releaseLoading -> HomeLoadingRow("Memuat rilisan terbaru…")
                        else -> HomeSectionError(
                            message = homeState.releaseError ?: "Gagal memuat rilisan terbaru islami.",
                            onRetry = { actions.refreshHome(true) },
                        )
                    }
                }
                if (homeState.releaseSongs.isNotEmpty() && homeState.releaseError != null) {
                    item(key = "release-stale") {
                        HomeSectionError(
                            message = homeState.releaseError.orEmpty(),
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

            if (curatedQueries.isNotEmpty()) {
                item(key = "kategori") {
                    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                        Text(
                            text = "Pilihan",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                            curatedQueries.forEach { curated ->
                                DiqotFilterChip(
                                    text = curated,
                                    onClick = { query = curated },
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
