package id.far.diqot.feature.music

import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.MusicSettings
import id.far.diqot.core.nativebridge.MusicCollectionDetail
import id.far.diqot.core.nativebridge.MusicQueueMove
import id.far.diqot.core.nativebridge.MusicSearchFilter
import id.far.diqot.core.nativebridge.MusicSong

/** Tab di dalam mode Modul Alhan (pill kanan bottom bar). */
enum class MusicTab(val label: String) {
    Alhan("Alhan"),
    Download("Download"),
    Pengaturan("Pengaturan"),
}

/** Tugas unduhan yang sedang berjalan atau gagal (belum tersimpan sebagai unduhan selesai). */
data class MusicDownloadTask(
    val song: MusicSong,
    val bytesRead: Long = 0L,
    val totalBytes: Long = 0L,
    val error: String? = null,
) {
    val videoId: String get() = song.videoId
    val active: Boolean get() = error == null

    val fraction: Float?
        get() = if (totalBytes > 0L) {
            (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

/** Pilihan topik Islami untuk beranda; pencarian biasa tetap bebas. */
object MusicHomeDefaults {
    val CuratedQueries = listOf("Sholawat", "Murottal", "Lagu Islami", "Nasheed", "Doa & Dzikir")
    val PopularQueries = listOf("lagu islami", "sholawat")
    val ReleaseQueries = listOf("lagu islami terbaru", "lagu religi terbaru")
}

/** Konten beranda Alhan (khusus Islami); data terakhir dipertahankan saat pemuatan ulang gagal. */
data class MusicHomeState(
    val popularSongs: List<MusicSong> = emptyList(),
    val releaseSongs: List<MusicSong> = emptyList(),
    val popularLoading: Boolean = false,
    val releaseLoading: Boolean = false,
    val popularError: String? = null,
    val releaseError: String? = null,
    val loadedOnce: Boolean = false,
)

/** Aksi tulis Modul Alhan yang disediakan lapisan app (repository, installer, pemutar). */
class MusicActions(
    val installModule: () -> Unit,
    val search: suspend (String, MusicSearchFilter) -> Result<List<MusicSong>>,
    val suggestSearch: suspend (String) -> Result<List<String>>,
    val refreshHome: (Boolean) -> Unit,
    val loadCollection: suspend (String) -> Result<MusicCollectionDetail>,
    val recordSearch: (String) -> Unit,
    val clearSearchHistory: () -> Unit,
    val toggleFavorite: (MusicSong) -> Unit,
    val playSongs: (List<MusicSong>, Int) -> Unit,
    val playSimilar: (MusicSong) -> Unit,
    val enqueue: (MusicSong, MusicQueueMove, Boolean) -> Unit,
    val playDownloads: (List<MusicDownload>, Int) -> Unit,
    val resumeLastPlayed: () -> Unit,
    val playYoutube: (MusicSong, Boolean) -> Unit,
    val setVideoMode: (String, Boolean) -> Unit,
    val bindVideo: (android.view.TextureView?) -> Unit,
    val showClip: (String, Boolean) -> Unit,
    val togglePlayPause: () -> Unit,
    val next: () -> Unit,
    val previous: () -> Unit,
    val setVolume: (Float) -> Unit,
    val stopPlayback: () -> Unit,
    val seekTo: (Long) -> Unit,
    val toggleShuffle: () -> Unit,
    val cycleRepeat: () -> Unit,
    val retryPlayback: () -> Unit,
    val seekToQueueIndex: (Int) -> Unit,
    val reorderQueue: (Collection<String>, MusicQueueMove) -> Unit,
    val removeFromQueue: (Collection<String>) -> Unit,
    val setSleepTimer: (Int) -> Unit,
    val setSleepAfterCurrent: () -> Unit,
    val cancelSleepTimer: () -> Unit,
    val downloadSong: (MusicSong) -> Unit,
    val cancelDownload: (String) -> Unit,
    val deleteSongs: (List<MusicDownload>) -> Unit,
    val shareDownload: (MusicDownload) -> Unit,
    val createPlaylist: (String, MusicSong?) -> Unit,
    val addSongToPlaylist: (String, MusicSong) -> Unit,
    val removeSongFromPlaylist: (String, String) -> Unit,
    val deletePlaylist: (String) -> Unit,
    val changeSettings: ((MusicSettings) -> MusicSettings) -> Unit,
    val setWifiOnlyDownload: (Boolean) -> Unit,
    val setSaveSearchHistory: (Boolean) -> Unit,
    val setAutoplaySimilar: (Boolean) -> Unit,
    val clearCoverCache: () -> String,
    val checkModuleUpdate: suspend () -> Result<String>,
    val removeModule: () -> Unit,
)
