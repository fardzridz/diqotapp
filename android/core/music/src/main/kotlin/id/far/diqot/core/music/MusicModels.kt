package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicModulePack
import id.far.diqot.core.nativebridge.MusicRepeatMode
import id.far.diqot.core.nativebridge.MusicSong

object MusicDefaults {
    /**
     * URL statis manifest Modul Alhan (paket data, bukan kode) — GitHub repo `fardzridz/diqotapp`.
     * Lihat docs/product/music-module-plan.md.
     */
    const val MANIFEST_URL =
        "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/alhan/music-module-manifest.json"

    const val MAX_SEARCH_HISTORY = 10
    const val MAX_SEARCH_QUERY_CHARS = 100
    const val MAX_FAVORITES = 200
    const val MAX_DOWNLOADS = 500
    const val MAX_QUEUE_IDS = 200
    const val MAX_PLAYLISTS = 50
    const val MAX_PLAYLIST_SONGS = 200
    const val MAX_PLAYLIST_NAME_CHARS = 60
    const val MAX_ARTISTS = 8
    const val MAX_DURATION_SECONDS = 86_400
    const val MAX_DOWNLOAD_SIZE_BYTES = 256L * 1024 * 1024
    const val MAX_POSITION_MS = 86_400_000L

    /** Batas berkas yang diunduh: manifest kecil, paket modul maksimal 2 MiB (sama dengan validasi Rust). */
    const val MAX_MANIFEST_BYTES = 8 * 1024
    const val MAX_PACK_BYTES = 2 * 1024 * 1024

    /** Direktori relatif terhadap `filesDir` / `cacheDir` aplikasi. */
    const val AUDIO_DIR = "music/audio"
    const val COVER_CACHE_DIR = "music/covers"

    /** Subfolder publik di penyimpanan Musik HP (MediaStore `Music/Diqot`). */
    const val PUBLIC_MUSIC_FOLDER = "Diqot"

    val DEFAULT_QUALITY: MusicAudioTier = MusicAudioTier.Sedang
}

/** Pengaturan musik yang tersimpan di perangkat. */
data class MusicSettings(
    val quality: MusicAudioTier = MusicDefaults.DEFAULT_QUALITY,
    val wifiOnlyDownload: Boolean = true,
    val saveSearchHistory: Boolean = true,
    /** Lanjutkan lagu serupa dari radio `next` saat antrean habis. */
    val autoplaySimilar: Boolean = true,
    val mobileQuality: MusicAudioTier = quality,
    val downloadQuality: MusicAudioTier = quality,
    val videoResolution: Int = 0,
    val askBeforeOpening: Boolean = false,
    val showResume: Boolean = true,
    val pauseAtPrayer: Boolean = true,
    val normalizeVolume: Boolean = false,
)

/** Lagu yang difavoritkan (metadata ringan; audio tidak disimpan). */
data class MusicFavorite(
    val videoId: String,
    val title: String,
    val artists: List<String> = emptyList(),
    val durationSeconds: Int = 0,
    val thumbnailUrl: String = "",
    val addedAtEpochMs: Long = 0L,
) {
    fun toSong(): MusicSong = MusicSong(
        videoId = videoId,
        title = title,
        artists = artists,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl,
    )
}

fun MusicSong.toFavorite(addedAtEpochMs: Long): MusicFavorite = MusicFavorite(
    videoId = videoId,
    title = title,
    artists = artists,
    durationSeconds = durationSeconds,
    thumbnailUrl = thumbnailUrl,
    addedAtEpochMs = addedAtEpochMs,
)

/** Metadata satu lagu yang sudah diunduh ke penyimpanan aplikasi. */
data class MusicDownload(
    val videoId: String,
    val title: String,
    val artists: List<String> = emptyList(),
    val durationSeconds: Int = 0,
    val thumbnailUrl: String = "",
    val fileName: String,
    val mimeType: String = "audio/mp4",
    val bitrate: Int = 0,
    val sizeBytes: Long,
    val downloadedAtEpochMs: Long = 0L,
    /** URI MediaStore salinan publik di `Music/Diqot` (null bila belum/gagal dipublikasikan). */
    val publicUri: String? = null,
) {
    fun toSong(): MusicSong = MusicSong(
        videoId = videoId,
        title = title,
        artists = artists,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl,
    )
}

/** Playlist lagu buatan pengguna (tersimpan lokal & ikut cadangan). */
data class MusicPlaylist(
    val id: String,
    val name: String,
    val songs: List<MusicSong> = emptyList(),
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

/** Satu entri riwayat pencarian. */
data class MusicSearchHistoryEntry(
    val query: String,
    val searchedAtEpochMs: Long,
)

/** Sesi terakhir untuk kartu "Lanjut putar" (tidak ikut cadangan). */
data class MusicLastPlayed(
    val videoId: String,
    val title: String,
    val artists: List<String> = emptyList(),
    val durationSeconds: Int = 0,
    val thumbnailUrl: String = "",
    val queueIds: List<String> = listOf(videoId),
    /** Metadata lengkap antrean agar "Lanjut putar" memulihkan urutan, bukan satu lagu. */
    val queue: List<MusicSong> = emptyList(),
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: MusicRepeatMode = MusicRepeatMode.Off,
    val updatedAtEpochMs: Long = 0L,
) {
    fun toSong(): MusicSong = MusicSong(
        videoId = videoId,
        title = title,
        artists = artists,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl,
    )
}

/** Seluruh state pengguna musik yang tersimpan di DataStore `diqot_music`. */
data class MusicUserState(
    val settings: MusicSettings = MusicSettings(),
    val favorites: List<MusicFavorite> = emptyList(),
    val searchHistory: List<MusicSearchHistoryEntry> = emptyList(),
    val downloads: List<MusicDownload> = emptyList(),
    val lastPlayed: MusicLastPlayed? = null,
    val playlists: List<MusicPlaylist> = emptyList(),
)

/** Bagian musik yang ikut cadangan lokal JSON (tanpa unduhan & sesi terakhir). */
data class MusicBackup(
    val settings: MusicSettings = MusicSettings(),
    val favorites: List<MusicFavorite> = emptyList(),
    val searchHistory: List<MusicSearchHistoryEntry> = emptyList(),
    val playlists: List<MusicPlaylist> = emptyList(),
)

/** Metadata pemasangan paket modul (paketnya sendiri disimpan terpisah). */
data class MusicModuleInfo(
    val version: String,
    val sha256: String,
    val sizeBytes: Long,
    val installedAtEpochMs: Long,
    val releasedAt: String,
    val minAppVersion: String,
)

/** Status modul Musik di perangkat. */
sealed interface MusicModuleState {
    data object NotInstalled : MusicModuleState

    data class Installed(
        val info: MusicModuleInfo,
        val pack: MusicModulePack,
    ) : MusicModuleState
}
