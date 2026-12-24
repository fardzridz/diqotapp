package id.far.diqot.core.nativebridge

import uniffi.diqot_core.DiqotException
import uniffi.diqot_core.MusicAudioFormat as UniAudioFormat
import uniffi.diqot_core.MusicAudioTier as UniAudioTier
import uniffi.diqot_core.MusicBrowseCard as UniBrowseCard
import uniffi.diqot_core.MusicCollectionDetail as UniCollectionDetail
import uniffi.diqot_core.MusicModuleManifest as UniModuleManifest
import uniffi.diqot_core.MusicModulePack as UniModulePack
import uniffi.diqot_core.MusicPlayerResult as UniPlayerResult
import uniffi.diqot_core.MusicQueueFilter as UniQueueFilter
import uniffi.diqot_core.MusicQueueMove as UniQueueMove
import uniffi.diqot_core.MusicRepeatMode as UniRepeatMode
import uniffi.diqot_core.MusicSearchFilter as UniSearchFilter
import uniffi.diqot_core.MusicSong as UniSong
import uniffi.diqot_core.musicAutoplayAllowed
import uniffi.diqot_core.musicRecommendations
import uniffi.diqot_core.musicFilterIslamicSongs
import uniffi.diqot_core.musicIsIslamicText
import uniffi.diqot_core.musicParseBrowseCards
import uniffi.diqot_core.musicParseCollection
import uniffi.diqot_core.musicParseModuleManifest
import uniffi.diqot_core.musicParseNextResponse
import uniffi.diqot_core.musicParsePlayerResponse
import uniffi.diqot_core.musicParseSearchResponse
import uniffi.diqot_core.musicParseSearchSuggestions
import uniffi.diqot_core.musicQueueFilterIndices
import uniffi.diqot_core.musicQueueInsertIndex
import uniffi.diqot_core.musicQueueStart
import uniffi.diqot_core.musicQueueNextIndex
import uniffi.diqot_core.musicQueuePrevIndex
import uniffi.diqot_core.musicQueueRemove
import uniffi.diqot_core.musicQueueReorder
import uniffi.diqot_core.musicRankSearchResults
import uniffi.diqot_core.musicSearchFilterParams
import uniffi.diqot_core.musicSelectAudioFormat
import uniffi.diqot_core.musicShuffleOrder
import uniffi.diqot_core.musicValidatePack
import uniffi.diqot_core.uniffiEnsureInitialized

/** Satu lagu hasil pencarian YouTube Music (Innertube). */
data class MusicSong(
    val videoId: String,
    val title: String,
    val artists: List<String>,
    val durationSeconds: Int,
    val thumbnailUrl: String,
)

/** Tier kualitas audio yang dipilih pengguna. */
enum class MusicAudioTier(val label: String) {
    Hemat("Hemat"),
    Sedang("Sedang"),
    Tinggi("Tinggi"),
}

/** Mode pengulangan pemutar. */
enum class MusicRepeatMode(val label: String) {
    Off("Mati"),
    All("Semua"),
    One("Satu"),
}

/** Jenis hasil pencarian (token params Innertube). */
enum class MusicSearchFilter {
    Songs,
    Videos,
    All,
}

/** Filter tampilan antrean. */
enum class MusicQueueFilter {
    All,
    Upcoming,
    Played,
}

/** Tujuan pemindahan lagu terpilih di antrean. */
enum class MusicQueueMove {
    Next,
    End,
}

/** Satu format audio dari `streamingData.adaptiveFormats`. */
data class MusicAudioFormat(
    val url: String,
    val itag: Int,
    val mimeType: String,
    val bitrate: Int,
    val sampleRate: Int,
    val channels: Int,
    val audioQuality: String,
    val contentLength: Long,
    val expiresAtEpochSeconds: Long,
)

/** Hasil parse respons `player` yang siap dipakai pemutar. */
data class MusicPlayerResult(
    val videoId: String,
    val title: String,
    val author: String,
    val durationSeconds: Int,
    val audioFormats: List<MusicAudioFormat>,
)

/** Manifest paket modul Musik (file kecil di URL statis). */
data class MusicModuleManifest(
    val format: Int,
    val version: String,
    val packUrl: String,
    val sha256: String,
    val sizeBytes: Long,
)

/** Klien Innertube alternatif untuk endpoint `player` (mis. IOS_PRODUCER). */
data class MusicPlayerClientConfig(
    val clientName: Int,
    val clientLabel: String,
    val clientVersion: String,
    val userAgent: String,
    val host: String,
    val visitorData: String?,
    val deviceMake: String?,
    val deviceModel: String?,
    val osName: String?,
    val osVersion: String?,
)

/** Konfigurasi klien YouTube Music (Innertube) dari paket modul. */
data class MusicYoutubeConfig(
    val clientName: Int,
    val clientVersion: String,
    val userAgent: String,
    val visitorData: String?,
    val clientLabel: String = "WEB_REMIX",
    val clientHost: String = "music.youtube.com",
    val player: MusicPlayerClientConfig? = null,
)

data class MusicAudioConfig(
    val preferredItags: List<Int>,
)

data class MusicHomeConfig(
    val queries: List<String>,
)

/** Kartu dari halaman browse (tangga lagu atau album rilisan baru). */
data class MusicBrowseCard(
    val browseId: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
)

/** Detail kumpulan lagu (playlist, tangga lagu, atau album). */
data class MusicCollectionDetail(
    val title: String,
    val subtitle: String,
    val artist: String,
    val thumbnailUrl: String,
    val songs: List<MusicSong>,
)

/** Paket data modul Musik yang sudah tervalidasi dan dinormalisasi Rust. */
data class MusicModulePack(
    val format: Int,
    val moduleId: String,
    val version: String,
    val releasedAt: String,
    val minAppVersion: String,
    val youtubeMusic: MusicYoutubeConfig,
    val audio: MusicAudioConfig,
    val home: MusicHomeConfig,
    val flags: Map<String, Boolean>,
)

class MusicContentException(message: String) : NativeBridgeException(message)

/**
 * Wrapper tipis di atas generated UniFFI bindings untuk mesin Musik:
 * parsing Innertube `search`/`player`, pemilihan format audio, validasi paket modul,
 * dan logika antrean. Fitur/UI tidak boleh mengimpor package `uniffi.*`.
 */
object MusicNativeBridge {
    fun tier(wifi: Boolean, offline: Boolean, wireless: MusicAudioTier, mobile: MusicAudioTier, download: MusicAudioTier): MusicAudioTier =
        when (uniffi.diqot_core.musicTier(wifi, offline, wireless.toUniFfi(), mobile.toUniFfi(), download.toUniFfi())) {
            UniAudioTier.HEMAT -> MusicAudioTier.Hemat
            UniAudioTier.SEDANG -> MusicAudioTier.Sedang
            UniAudioTier.TINGGI -> MusicAudioTier.Tinggi
        }

    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInitialized() {
        if (!initialized) {
            uniffiEnsureInitialized()
            initialized = true
        }
    }

    private inline fun <T> call(block: () -> T): Result<T> {
        return try {
            ensureInitialized()
            Result.success(block())
        } catch (e: DiqotException) {
            val readable = when (e) {
                is DiqotException.InvalidInput -> e.reason
                is DiqotException.Unsupported -> e.reason
                is DiqotException.InvalidContent -> e.reason
            }.ifBlank { "Data musik tidak valid." }
            Result.failure(MusicContentException(readable))
        } catch (t: Throwable) {
            Result.failure(
                NativeBridgeException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal memuat atau memanggil Diqot native core untuk musik."
                )
            )
        }
    }

    fun parseSearchResponse(json: String): Result<List<MusicSong>> = call {
        musicParseSearchResponse(json).map { it.toBridge() }
    }

    /** Urutkan hasil pencarian: lagu individual didahulukan dari kompilasi yang setara. */
    fun rankSearchResults(query: String, songs: List<MusicSong>): Result<List<MusicSong>> = call {
        musicRankSearchResults(query, songs.map { it.toUniFfi() }).map { it.toBridge() }
    }

    /** Kartu tangga lagu / rilisan baru dari respons `browse`. */
    fun parseBrowseCards(json: String): Result<List<MusicBrowseCard>> = call {
        musicParseBrowseCards(json).map { it.toBridge() }
    }

    /** Detail playlist/tangga lagu/album dari respons `browse`. */
    fun parseCollection(json: String): Result<MusicCollectionDetail> = call {
        musicParseCollection(json).toBridge()
    }

    /** Keputusan Rust sebelum permintaan radio dan sebelum hasilnya diputar. */
    fun autoplayAllowed(
        enabled: Boolean,
        ended: Boolean,
        playWhenReady: Boolean,
        stoppedByTimer: Boolean,
        repeat: MusicRepeatMode,
        requestedRevision: Long,
        activeRevision: Long,
    ): Result<Boolean> = call {
        musicAutoplayAllowed(
            enabled, ended, playWhenReady, stoppedByTimer, repeat.toUniFfi(),
            requestedRevision, activeRevision,
        )
    }

    /** Kandidat radio setelah penyaringan lagu awal, antrean, dan riwayat sesi. */
    fun recommendations(
        json: String,
        seed: String,
        queued: List<String>,
        played: List<String>,
    ): Result<List<MusicSong>> = call {
        musicRecommendations(json, seed, queued, played).map { it.toBridge() }
    }

    fun parseNextResponse(json: String): Result<List<MusicSong>> = call {
        musicParseNextResponse(json).map { it.toBridge() }
    }

    /** Saring lagu yang judul/artisnya bertema Islami (untuk beranda Alhan). */
    fun filterIslamicSongs(songs: List<MusicSong>): Result<List<MusicSong>> = call {
        musicFilterIslamicSongs(songs.map { it.toUniFfi() }).map { it.toBridge() }
    }

    /** True bila teks dianggap bertema Islami oleh penyaring Rust. */
    fun isIslamicText(text: String): Result<Boolean> = call {
        musicIsIslamicText(text)
    }

    /** Saran teks dari `music/get_search_suggestions` (tanpa kartu musik). */
    fun parseSearchSuggestions(json: String): Result<List<String>> = call {
        musicParseSearchSuggestions(json).map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun parsePlayerResponse(json: String): Result<MusicPlayerResult> = call {
        musicParsePlayerResponse(json).toBridge()
    }

    fun selectAudioFormat(
        formats: List<MusicAudioFormat>,
        tier: MusicAudioTier,
    ): Result<MusicAudioFormat?> = call {
        musicSelectAudioFormat(formats.map { it.toUniFfi() }, tier.toUniFfi())?.toBridge()
    }

    fun parseModuleManifest(json: String): Result<MusicModuleManifest> = call {
        musicParseModuleManifest(json).toBridge()
    }

    fun validatePack(json: String): Result<MusicModulePack> = call {
        musicValidatePack(json).toBridge()
    }

    fun shuffleOrder(len: Int, seed: Long): Result<List<Int>> = call {
        musicShuffleOrder(len.coerceAtLeast(0).toUInt(), seed.toULong()).map { it.toInt() }
    }

    fun queueNextIndex(
        currentIndex: Int,
        len: Int,
        repeat: MusicRepeatMode,
        autoAdvance: Boolean,
    ): Result<Int?> = call {
        musicQueueNextIndex(
            currentIndex = currentIndex.toLong(),
            len = len.coerceAtLeast(0).toUInt(),
            repeat = repeat.toUniFfi(),
            autoAdvance = autoAdvance,
        )?.toInt()
    }

    fun queuePrevIndex(
        currentIndex: Int,
        len: Int,
        repeat: MusicRepeatMode,
    ): Result<Int?> = call {
        musicQueuePrevIndex(
            currentIndex = currentIndex.toLong(),
            len = len.coerceAtLeast(0).toUInt(),
            repeat = repeat.toUniFfi(),
        )?.toInt()
    }

    /** Token `params` Innertube untuk filter pencarian; null berarti tanpa `params` (semua). */
    fun searchFilterParams(filter: MusicSearchFilter): Result<String?> = call {
        musicSearchFilterParams(filter.toUniFfi())
    }

    /** Indeks asli antrean yang lolos filter (semua / belum diputar / sudah diputar). */
    fun queueFilterIndices(
        played: List<Boolean>,
        currentIndex: Int,
        filter: MusicQueueFilter,
    ): Result<List<Int>> = call {
        musicQueueFilterIndices(
            played = played,
            currentIndex = currentIndex.toLong(),
            filter = filter.toUniFfi(),
        ).map { it.toInt() }
    }

    data class PlaybackPlan(val ids: List<String>, val startIndex: Int)

    fun queueStart(ids: List<String>, requested: Int): Result<PlaybackPlan> = call {
        val plan = requireNotNull(musicQueueStart(ids, requested.toUInt()))
        PlaybackPlan(plan.ids, plan.startIndex.toInt())
    }

    fun queueInsertIndex(
        ids: List<String>,
        currentId: String?,
        songId: String,
        mode: MusicQueueMove,
    ): Result<Int?> = call {
        musicQueueInsertIndex(ids, currentId, songId, mode.toUniFfi())?.toInt()
    }

    /** Urutan baru ID antrean setelah lagu terpilih dipindahkan ke setelah lagu aktif / ke akhir. */
    fun queueReorder(
        ids: List<String>,
        currentId: String?,
        selectedIds: List<String>,
        mode: MusicQueueMove,
    ): Result<List<String>> = call {
        musicQueueReorder(
            ids = ids,
            currentId = currentId,
            selectedIds = selectedIds,
            mode = mode.toUniFfi(),
        )
    }

    /** Urutan baru ID antrean setelah lagu terpilih dikeluarkan. */
    fun queueRemove(ids: List<String>, selectedIds: List<String>): Result<List<String>> = call {
        musicQueueRemove(ids = ids, selectedIds = selectedIds)
    }
}

private fun MusicSearchFilter.toUniFfi(): UniSearchFilter = when (this) {
    MusicSearchFilter.Songs -> UniSearchFilter.SONGS
    MusicSearchFilter.Videos -> UniSearchFilter.VIDEOS
    MusicSearchFilter.All -> UniSearchFilter.ALL
}

private fun MusicQueueFilter.toUniFfi(): UniQueueFilter = when (this) {
    MusicQueueFilter.All -> UniQueueFilter.ALL
    MusicQueueFilter.Upcoming -> UniQueueFilter.UPCOMING
    MusicQueueFilter.Played -> UniQueueFilter.PLAYED
}

private fun MusicQueueMove.toUniFfi(): UniQueueMove = when (this) {
    MusicQueueMove.Next -> UniQueueMove.NEXT
    MusicQueueMove.End -> UniQueueMove.END
}

private fun MusicAudioTier.toUniFfi(): UniAudioTier = when (this) {
    MusicAudioTier.Hemat -> UniAudioTier.HEMAT
    MusicAudioTier.Sedang -> UniAudioTier.SEDANG
    MusicAudioTier.Tinggi -> UniAudioTier.TINGGI
}

private fun MusicRepeatMode.toUniFfi(): UniRepeatMode = when (this) {
    MusicRepeatMode.Off -> UniRepeatMode.OFF
    MusicRepeatMode.All -> UniRepeatMode.ALL
    MusicRepeatMode.One -> UniRepeatMode.ONE
}

fun UniSong.toBridge() = MusicSong(
    videoId = videoId,
    title = title,
    artists = artists,
    durationSeconds = durationSeconds.toInt(),
    thumbnailUrl = thumbnailUrl,
)

fun MusicSong.toUniFfi() = UniSong(
    videoId = videoId,
    title = title,
    artists = artists,
    durationSeconds = durationSeconds.toUInt(),
    thumbnailUrl = thumbnailUrl,
)

private fun UniBrowseCard.toBridge() = MusicBrowseCard(
    browseId = browseId,
    title = title,
    subtitle = subtitle,
    thumbnailUrl = thumbnailUrl,
)

private fun UniCollectionDetail.toBridge() = MusicCollectionDetail(
    title = title,
    subtitle = subtitle,
    artist = artist,
    thumbnailUrl = thumbnailUrl,
    songs = songs.map { it.toBridge() },
)

private fun UniAudioFormat.toBridge() = MusicAudioFormat(
    url = url,
    itag = itag.toInt(),
    mimeType = mimeType,
    bitrate = bitrate.toInt(),
    sampleRate = sampleRate.toInt(),
    channels = channels.toInt(),
    audioQuality = audioQuality,
    contentLength = contentLength.toLong(),
    expiresAtEpochSeconds = expiresAtEpochSeconds.toLong(),
)

private fun MusicAudioFormat.toUniFfi() = UniAudioFormat(
    url = url,
    itag = itag.toUInt(),
    mimeType = mimeType,
    bitrate = bitrate.toUInt(),
    sampleRate = sampleRate.toUInt(),
    channels = channels.toUInt(),
    audioQuality = audioQuality,
    contentLength = contentLength.toULong(),
    expiresAtEpochSeconds = expiresAtEpochSeconds.toULong(),
)

private fun UniPlayerResult.toBridge() = MusicPlayerResult(
    videoId = videoId,
    title = title,
    author = author,
    durationSeconds = durationSeconds.toInt(),
    audioFormats = audioFormats.map { it.toBridge() },
)

private fun UniModuleManifest.toBridge() = MusicModuleManifest(
    format = format.toInt(),
    version = version,
    packUrl = packUrl,
    sha256 = sha256,
    sizeBytes = sizeBytes.toLong(),
)

private fun UniModulePack.toBridge() = MusicModulePack(
    format = format.toInt(),
    moduleId = moduleId,
    version = version,
    releasedAt = releasedAt,
    minAppVersion = minAppVersion,
    youtubeMusic = MusicYoutubeConfig(
        clientName = youtubeMusic.clientName.toInt(),
        clientVersion = youtubeMusic.clientVersion,
        userAgent = youtubeMusic.userAgent,
        visitorData = youtubeMusic.visitorData,
        clientLabel = youtubeMusic.clientLabel,
        clientHost = youtubeMusic.clientHost,
        player = youtubeMusic.player?.let { player ->
            MusicPlayerClientConfig(
                clientName = player.clientName.toInt(),
                clientLabel = player.clientLabel,
                clientVersion = player.clientVersion,
                userAgent = player.userAgent,
                host = player.host,
                visitorData = player.visitorData,
                deviceMake = player.deviceMake,
                deviceModel = player.deviceModel,
                osName = player.osName,
                osVersion = player.osVersion,
            )
        },
    ),
    audio = MusicAudioConfig(preferredItags = audio.preferredItags.map { it.toInt() }),
    home = MusicHomeConfig(queries = home.queries),
    flags = flags,
)
