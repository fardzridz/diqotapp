package id.far.diqot.feature.music

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import id.far.diqot.core.designsystem.*
import id.far.diqot.core.designsystem.components.*
import id.far.diqot.core.music.DeviceMusic
import id.far.diqot.core.music.canReadDeviceMusic
import id.far.diqot.core.music.deviceMusicPermission
import id.far.diqot.core.music.normalizeSearchQuery
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.platform.media.MusicPlayerState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
internal fun DeviceMusicScreen(
    initialQuery: String,
    player: MusicPlayerState,
    actions: MusicActions,
    onMore: (MusicSong) -> Unit,
    back: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = back)
    val context = LocalContext.current
    val list = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var allowed by remember { mutableStateOf(context.canReadDeviceMusic()) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var catalog by remember { mutableStateOf<DeviceMusic?>(null) }
    var tracks by remember { mutableStateOf<List<MusicSong>?>(null) }
    var failed by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = it
        denied = !it
    }
    LifecycleResumeEffect(Unit) {
        allowed = context.canReadDeviceMusic()
        if (allowed) refresh++
        onPauseOrDispose { }
    }
    LaunchedEffect(allowed, refresh) {
        failed = false
        if (!allowed) {
            catalog = null
            tracks = null
            return@LaunchedEffect
        }
        try {
            catalog = DeviceMusic.read(context)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            allowed = context.canReadDeviceMusic()
            failed = true
        }
    }
    LaunchedEffect(catalog, query) {
        val library = catalog ?: return@LaunchedEffect
        if (query.isNotEmpty()) delay(160)
        tracks = library.search(normalizeSearchQuery(query))
    }
    LaunchedEffect(query) { list.scrollToItem(0) }
    val songs = tracks.orEmpty()
    DiqotLazyScaffold(
        modifier = modifier, state = list, jadeTopGradient = true,
        bottomInset = musicTabBottomInset(player.current != null),
        applyNavigationBarInset = false,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        item {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                DiqotPlainIconButton(DiqotIcons.ArrowLeft, "Kembali", back)
                Text("Musik perangkat", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    color = DiqotTheme.colors.textPrimary)
                if (allowed) DiqotPlainIconButton(DiqotIcons.Refresh, "Pindai ulang", { refresh++ })
            }
        }
        when {
            !allowed -> item {
                Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
                    DiqotEmptyState(icon = DiqotIcons.Music, title = "Musik dari HP",
                        description = "Izinkan akses audio untuk mencari dan memutar lagu di perangkat ini.")
                    DiqotTonalButton(text = if (denied) "Buka pengaturan izin" else "Izinkan akses",
                        icon = DiqotIcons.Folder, modifier = Modifier.fillMaxWidth(), onClick = {
                            if (denied) context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)))
                            else permission.launch(deviceMusicPermission)
                        })
                }
            }
            failed -> item { HomeSectionError("Musik perangkat belum bisa dibaca.", { refresh++ }) }
            else -> {
                item { DiqotSearchField(query, { query = it }, "Cari di perangkat") }
                when {
                    tracks == null -> item { HomeLoadingRow("Membaca musik…") }
                    songs.isEmpty() -> item {
                        DiqotEmptyState(icon = DiqotIcons.Music, title = "Lagu tidak ditemukan",
                            description = if (query.isBlank()) "Simpan lagu di folder Musik lalu pindai ulang."
                                else "Coba judul atau nama artis lain.")
                    }
                    else -> itemsIndexed(songs, key = { _, song -> song.videoId }) { i, song ->
                        MusicSongRow(song, { actions.playSongs(songs, i) },
                            isCurrent = player.current?.videoId == song.videoId, onMore = onMore)
                    }
                }
            }
        }
    }
}
