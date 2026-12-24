package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicAudioFormat
import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicBrowseCard
import id.far.diqot.core.nativebridge.MusicCollectionDetail
import id.far.diqot.core.nativebridge.MusicNativeBridge
import id.far.diqot.core.nativebridge.MusicPlayerClientConfig
import id.far.diqot.core.nativebridge.MusicPlayerResult
import id.far.diqot.core.nativebridge.MusicSearchFilter
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.core.nativebridge.MusicYoutubeConfig
import id.far.diqot.core.nativebridge.toBridge
import id.far.diqot.core.nativebridge.toUniFfi
import uniffi.diqot_core.MusicClip
import uniffi.diqot_core.musicClipLookup
import uniffi.diqot_core.musicClipMatch
import kotlinx.coroutines.Dispatchers
import uniffi.diqot_core.musicVideoStream
import uniffi.diqot_core.musicYoutubeResults
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

private const val MAX_RESPONSE_CHARS = 8_000_000
private const val CONNECT_TIMEOUT_MS = 10_000
private const val READ_TIMEOUT_MS = 15_000
private const val BROWSE_CHARTS = "FEmusic_charts"
private const val BROWSE_NEW_RELEASES = "FEmusic_new_releases_albums"

/** Kegagalan pencarian/pengambilan stream musik dengan pesan yang siap ditampilkan. */
class MusicApiException(message: String) : Exception(message)

/** Hasil resolve stream: metadata pemutar + satu format audio terpilih. */
data class MusicResolvedStream(
    val player: MusicPlayerResult,
    val format: MusicAudioFormat,
)

/** Transport POST JSON; diabstraksi agar [MusicApiClient] bisa diuji tanpa jaringan. */
fun interface MusicHttpTransport {
    fun postJson(url: String, headers: Map<String, String>, body: String): String
}

/** Transport HTTPS (HttpURLConnection) untuk endpoint Innertube. */
class HttpsInnertubeTransport : MusicHttpTransport {
    override fun postJson(url: String, headers: Map<String, String>, body: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            instanceFollowRedirects = true
            headers.forEach { (name, value) -> setRequestProperty(name, value) }
        }
        return try {
            connection.outputStream.use { stream -> stream.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val builder = StringBuilder()
                val buffer = CharArray(8 * 1024)
                while (true) {
                    val read = reader.read(buffer)
                    if (read < 0) break
                    if (builder.length + read > MAX_RESPONSE_CHARS) {
                        throw IOException("Respons server terlalu besar.")
                    }
                    builder.append(buffer, 0, read)
                }
                builder.toString()
            }.orEmpty()
            if (code !in 200..299) {
                val detail = if (code == 403 || code == 429) {
                    "Permintaan ditolak server (HTTP $code)."
                } else {
                    "Server membalas HTTP $code."
                }
                throw IOException(detail)
            }
            if (text.isBlank()) throw IOException("Respons server kosong.")
            text
        } finally {
            connection.disconnect()
        }
    }
}

/**
 * Identitas satu klien Innertube. Pencarian memakai klien utama paket modul (umumnya WEB_REMIX);
 * endpoint `player` mencoba klien pemutar dari paket (mis. IOS_PRODUCER) lalu klien utama.
 */
internal data class InnertubeClient(
    val label: String,
    val numericName: Int,
    val version: String,
    val userAgent: String,
    val host: String,
    val visitorData: String? = null,
    val deviceMake: String? = null,
    val deviceModel: String? = null,
    val osName: String? = null,
    val osVersion: String? = null,
)

internal fun MusicYoutubeConfig.toSearchClient(): InnertubeClient = InnertubeClient(
    label = clientLabel.ifBlank { "WEB_REMIX" },
    numericName = clientName,
    version = clientVersion,
    userAgent = userAgent,
    host = clientHost.ifBlank { "music.youtube.com" },
    visitorData = visitorData,
)

internal fun MusicPlayerClientConfig.toInnertubeClient(): InnertubeClient = InnertubeClient(
    label = clientLabel,
    numericName = clientName,
    version = clientVersion,
    userAgent = userAgent,
    host = host,
    visitorData = visitorData,
    deviceMake = deviceMake,
    deviceModel = deviceModel,
    osName = osName,
    osVersion = osVersion,
)

internal fun buildInnertubeContext(
    client: InnertubeClient,
    language: String = "id",
    region: String = "ID",
): JSONObject = JSONObject().apply {
    put(
        "client",
        JSONObject().apply {
            put("clientName", client.label)
            put("clientVersion", client.version)
            put("hl", language)
            put("gl", region)
            client.visitorData?.takeIf { it.isNotBlank() }?.let { put("visitorData", it) }
            client.deviceMake?.takeIf { it.isNotBlank() }?.let { put("deviceMake", it) }
            client.deviceModel?.takeIf { it.isNotBlank() }?.let { put("deviceModel", it) }
            client.osName?.takeIf { it.isNotBlank() }?.let { put("osName", it) }
            client.osVersion?.takeIf { it.isNotBlank() }?.let { put("osVersion", it) }
        },
    )
    put("user", JSONObject().apply { put("lockedSafetyMode", false) })
}

internal fun buildSearchRequestBody(
    query: String,
    config: MusicYoutubeConfig,
    language: String = "id",
    region: String = "ID",
    params: String? = null,
): String = buildSearchRequestBody(query, config.toSearchClient(), language, region, params)

internal fun buildSearchRequestBody(
    query: String,
    client: InnertubeClient,
    language: String = "id",
    region: String = "ID",
    params: String? = null,
): String = JSONObject().apply {
    put("context", buildInnertubeContext(client, language, region))
    put("query", normalizeSearchQuery(query))
    params?.takeIf { it.isNotBlank() }?.let { put("params", it) }
}.toString()

internal fun buildSearchSuggestionsRequestBody(
    input: String,
    config: MusicYoutubeConfig,
    language: String = "id",
    region: String = "ID",
): String = buildSearchSuggestionsRequestBody(input, config.toSearchClient(), language, region)

internal fun buildSearchSuggestionsRequestBody(
    input: String,
    client: InnertubeClient,
    language: String = "id",
    region: String = "ID",
): String = JSONObject().apply {
    put("context", buildInnertubeContext(client, language, region))
    put("input", normalizeSearchQuery(input))
}.toString()

internal fun buildBrowseRequestBody(
    browseId: String,
    config: MusicYoutubeConfig,
    language: String = "id",
    region: String = "ID",
): String = buildBrowseRequestBody(browseId, config.toSearchClient(), language, region)

internal fun buildBrowseRequestBody(
    browseId: String,
    client: InnertubeClient,
    language: String = "id",
    region: String = "ID",
): String = JSONObject().apply {
    put("context", buildInnertubeContext(client, language, region))
    put("browseId", browseId.trim())
}.toString()

internal fun buildNextRequestBody(
    videoId: String,
    config: MusicYoutubeConfig,
    language: String = "id",
    region: String = "ID",
): String = buildNextRequestBody(videoId, config.toSearchClient(), language, region)

internal fun buildNextRequestBody(
    videoId: String,
    client: InnertubeClient,
    language: String = "id",
    region: String = "ID",
): String = JSONObject().apply {
    put("context", buildInnertubeContext(client, language, region))
    val id = videoId.trim()
    put("videoId", id)
    // Radio/mix YouTube Music untuk lagu ini (antrean "lagu serupa").
    put("playlistId", "RDAMVM$id")
}.toString()

internal fun buildPlayerRequestBody(
    videoId: String,
    config: MusicYoutubeConfig,
    language: String = "id",
    region: String = "ID",
): String = buildPlayerRequestBody(videoId, config.toSearchClient(), language, region)

internal fun buildPlayerRequestBody(
    videoId: String,
    client: InnertubeClient,
    language: String = "id",
    region: String = "ID",
): String = JSONObject().apply {
    put("context", buildInnertubeContext(client, language, region))
    put("videoId", videoId)
    put("contentCheckOk", true)
    put("racyCheckOk", true)
    put(
        "playbackContext",
        JSONObject().apply {
            put(
                "contentPlaybackContext",
                JSONObject().apply { put("html5Preference", "HTML5_PREF_WANTS") },
            )
        },
    )
}.toString()

internal fun innertubeHeaders(config: MusicYoutubeConfig): Map<String, String> =
    innertubeHeaders(config.toSearchClient())

internal fun innertubeHeaders(client: InnertubeClient): Map<String, String> = buildMap {
    val origin = "https://${client.host}"
    put("Content-Type", "application/json; charset=UTF-8")
    put("Accept", "application/json")
    put("Accept-Language", "id-ID,id;q=0.9,en;q=0.8")
    put("User-Agent", client.userAgent)
    put("X-YouTube-Client-Name", client.numericName.toString())
    put("X-YouTube-Client-Version", client.version)
    put("Origin", origin)
    put("Referer", "$origin/")
    client.visitorData?.takeIf { it.isNotBlank() }?.let { put("X-Goog-Visitor-Id", it) }
}

/**
 * Klien Innertube:
 * - [search] memanggil `/youtubei/v1/search` dengan klien utama paket modul (WEB_REMIX);
 * - [resolveStream] memanggil `/youtubei/v1/player` mencoba klien pemutar paket (mis. IOS_PRODUCER)
 *   lalu klien utama, parsing lewat Rust, dan memilih format audio sesuai tier.
 */
class MusicApiClient(
    private val config: MusicYoutubeConfig,
    private val transport: MusicHttpTransport = HttpsInnertubeTransport(),
    private val parseSearch: (String) -> Result<List<MusicSong>> = MusicNativeBridge::parseSearchResponse,
    private val parseSuggestions: (String) -> Result<List<String>> = MusicNativeBridge::parseSearchSuggestions,
    private val parseBrowseCards: (String) -> Result<List<MusicBrowseCard>> = MusicNativeBridge::parseBrowseCards,
    private val parseCollection: (String) -> Result<MusicCollectionDetail> = MusicNativeBridge::parseCollection,
    private val recommendations: (String, String, List<String>, List<String>) -> Result<List<MusicSong>> =
        MusicNativeBridge::recommendations,
    private val rankSongs: (String, List<MusicSong>) -> List<MusicSong> = { query, songs ->
        MusicNativeBridge.rankSearchResults(query, songs).getOrDefault(songs)
    },
    private val filterIslamic: (List<MusicSong>) -> List<MusicSong> = { songs ->
        MusicNativeBridge.filterIslamicSongs(songs).getOrDefault(emptyList())
    },
    private val parsePlayer: (String) -> Result<MusicPlayerResult> = MusicNativeBridge::parsePlayerResponse,
    private val selectFormat: (List<MusicAudioFormat>, MusicAudioTier) -> Result<MusicAudioFormat?> =
        MusicNativeBridge::selectAudioFormat,
    private val filterParams: (MusicSearchFilter) -> String? = { filter ->
        MusicNativeBridge.searchFilterParams(filter).getOrNull()
    },
) {
    private val searchClient = config.toSearchClient()
    private val playerClients: List<InnertubeClient> = buildList {
        config.player?.let { add(it.toInnertubeClient()) }
        add(searchClient)
    }

    suspend fun search(query: String): Result<List<MusicSong>> = search(query, MusicSearchFilter.Songs)

    /**
     * Cari lagu dengan filter jenis hasil seperti Auvalys. Default [MusicSearchFilter.Songs]
     * mengirim token `params` khusus lagu agar hasil yang kembali banyak (20–30) dan semuanya
     * playable; bila kosong, otomatis fallback sekali ke pencarian tanpa filter.
     */
    suspend fun search(query: String, filter: MusicSearchFilter): Result<List<MusicSong>> = withContext(Dispatchers.IO) {
        val cleanQuery = normalizeSearchQuery(query)
        if (cleanQuery.isEmpty()) {
            return@withContext Result.failure(MusicApiException("Kata pencarian tidak boleh kosong."))
        }
        runCall {
            val params = filterParams(filter)
            val url = "https://${searchClient.host}/youtubei/v1/search"
            val songs = requestSearch(url, cleanQuery, params)
            val raw = if (songs.isNotEmpty() || params == null || filter == MusicSearchFilter.Videos) {
                songs
            } else {
                requestSearch(url, cleanQuery, null)
            }
            rankSongs(cleanQuery, raw)
        }
    }

    /** Pencarian untuk beranda Alhan: hasil tetap disaring Rust agar hanya konten Islami. */
    suspend fun searchIslamic(query: String): Result<List<MusicSong>> =
        search(query, MusicSearchFilter.Songs).map { songs -> filterIslamic(songs) }

    /** Kartu tangga lagu dari `FEmusic_charts` (mis. Trending 20 Indonesia). */
    suspend fun browseCharts(): Result<List<MusicBrowseCard>> = browseCards(BROWSE_CHARTS)

    /** Kartu album rilis terbaru dari `FEmusic_new_releases_albums`. */
    suspend fun browseNewReleases(): Result<List<MusicBrowseCard>> = browseCards(BROWSE_NEW_RELEASES)

    private suspend fun browseCards(browseId: String): Result<List<MusicBrowseCard>> = withContext(Dispatchers.IO) {
        runCall {
            val url = "https://${searchClient.host}/youtubei/v1/browse"
            val body = buildBrowseRequestBody(browseId, searchClient)
            val response = transport.postJson(url, innertubeHeaders(searchClient), body)
            parseBrowseCards(response).getOrElse { error ->
                throw MusicApiException(
                    error.message?.takeIf { it.isNotBlank() } ?: "Gagal membaca katalog musik.",
                )
            }
        }
    }

    /** Detail playlist, tangga lagu, atau album (metadata + daftar lagu). */
    suspend fun browseCollection(browseId: String): Result<MusicCollectionDetail> = withContext(Dispatchers.IO) {
        val cleanId = browseId.trim()
        if (!isValidMusicBrowseId(cleanId)) {
            return@withContext Result.failure(MusicApiException("ID katalog tidak valid."))
        }
        runCall {
            val url = "https://${searchClient.host}/youtubei/v1/browse"
            val body = buildBrowseRequestBody(cleanId, searchClient)
            val response = transport.postJson(url, innertubeHeaders(searchClient), body)
            parseCollection(response).getOrElse { error ->
                throw MusicApiException(
                    error.message?.takeIf { it.isNotBlank() } ?: "Gagal membaca daftar lagu.",
                )
            }
        }
    }

    /** Kandidat lagu serupa/lanjutan dari radio `next` (tanpa lagu seed itu sendiri). */
    suspend fun similarSongs(
        videoId: String,
        queued: List<String> = emptyList(),
        played: List<String> = emptyList(),
    ): Result<List<MusicSong>> = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (!isValidMusicVideoId(cleanId) || !uniffi.diqot_core.musicOnlineTrack(cleanId)) {
            return@withContext Result.failure(MusicApiException("ID lagu tidak valid."))
        }
        runCall {
            val url = "https://${searchClient.host}/youtubei/v1/next"
            val body = buildNextRequestBody(cleanId, searchClient)
            val response = transport.postJson(url, innertubeHeaders(searchClient), body)
            recommendations(response, cleanId, queued, played).getOrElse { error ->
                throw MusicApiException(
                    error.message?.takeIf { it.isNotBlank() } ?: "Gagal membaca lagu serupa.",
                )
            }
        }
    }

    /** Saran pencarian teks (riwayat lokal ditampilkan terpisah oleh UI). */
    suspend fun suggest(query: String): Result<List<String>> = withContext(Dispatchers.IO) {
        val cleanQuery = normalizeSearchQuery(query)
        if (cleanQuery.isEmpty()) return@withContext Result.success(emptyList())
        runCall {
            val url = "https://${searchClient.host}/youtubei/v1/music/get_search_suggestions"
            val body = buildSearchSuggestionsRequestBody(cleanQuery, searchClient)
            val response = transport.postJson(url, innertubeHeaders(searchClient), body)
            parseSuggestions(response).getOrElse { error ->
                throw MusicApiException(
                    error.message?.takeIf { it.isNotBlank() } ?: "Gagal membaca saran pencarian.",
                )
            }
        }
    }

    suspend fun searchYoutube(query: String): Result<List<MusicSong>> = withContext(Dispatchers.IO) {
        val clean = normalizeSearchQuery(query)
        if (clean.isEmpty()) return@withContext Result.failure(MusicApiException("Kata pencarian tidak boleh kosong."))
        runCall { musicYoutubeResults(requestYoutube(clean)).map { it.toBridge() } }
    }

    private fun requestYoutube(query: String): String {
        val client = InnertubeClient("WEB", 1, "2.20260707.00.00", searchClient.userAgent, "www.youtube.com")
        return transport.postJson(
            "https://${client.host}/youtubei/v1/search", innertubeHeaders(client),
            buildSearchRequestBody(query, client, params = "EgIQAQ%3D%3D"),
        )
    }

    /** Only run while the current track's detail panel is open. */
    suspend fun findClip(song: MusicSong, direct: Boolean): MusicClip? = withContext(Dispatchers.IO) {
        val id = song.videoId
        if (!uniffi.diqot_core.musicOnlineTrack(id)) return@withContext null
        val next = try {
            transport.postJson("https://${searchClient.host}/youtubei/v1/next",
                innertubeHeaders(searchClient), buildNextRequestBody(id, searchClient))
        } catch (_: IOException) { "" }
        val track = song.toUniFfi()
        musicClipLookup(next, track, direct)?.let { return@withContext it }
        val artist = song.artists.firstOrNull() ?: return@withContext null
        musicClipMatch(track, requestYoutube("$artist ${song.title} official music video"))
    }

    suspend fun resolveVideo(id: String): Result<String> = withContext(Dispatchers.IO) {
        runCall {
            if (!isValidMusicVideoId(id) || !uniffi.diqot_core.musicOnlineTrack(id)) {
                throw MusicApiException("ID video tidak valid.")
            }
            for (client in playerClients) {
                musicVideoStream(requestPlayer(id, client), id)?.let { return@runCall it }
            }
            throw MusicApiException("Video tidak tersedia untuk lagu ini.")
        }
    }

    private fun requestPlayer(id: String, client: InnertubeClient): String =
        transport.postJson("https://${client.host}/youtubei/v1/player", innertubeHeaders(client),
            buildPlayerRequestBody(id, client))

    private fun requestSearch(url: String, query: String, params: String?): List<MusicSong> {
        val body = buildSearchRequestBody(query, searchClient, params = params)
        val response = transport.postJson(url, innertubeHeaders(searchClient), body)
        return parseSearch(response).getOrElse { error ->
            throw MusicApiException(
                error.message?.takeIf { it.isNotBlank() } ?: "Gagal membaca hasil pencarian.",
            )
        }
    }

    suspend fun resolveStream(videoId: String, tier: MusicAudioTier): Result<MusicResolvedStream> = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (!isValidMusicVideoId(cleanId) || !uniffi.diqot_core.musicOnlineTrack(cleanId)) {
            return@withContext Result.failure(MusicApiException("ID lagu tidak valid."))
        }
        runCall {
            var lastError: MusicApiException? = null
            for (client in playerClients) {
                val response = requestPlayer(cleanId, client)
                val player = parsePlayer(response).getOrElse { error ->
                    lastError = MusicApiException(
                        error.message?.takeIf { it.isNotBlank() } ?: "Stream lagu tidak tersedia.",
                    )
                    continue
                }
                val format = selectFormat(player.audioFormats, tier).getOrElse { error ->
                    lastError = MusicApiException(
                        error.message?.takeIf { it.isNotBlank() } ?: "Gagal memilih format audio.",
                    )
                    continue
                } ?: continue
                return@runCall MusicResolvedStream(player = player, format = format)
            }
            throw lastError ?: MusicApiException("Format audio tidak tersedia untuk lagu ini.")
        }
    }

    private inline fun <T> runCall(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: Exception) {
            Result.failure(mapApiException(e))
        }
    }

    private fun mapApiException(error: Exception): MusicApiException = when (error) {
        is MusicApiException -> error
        is UnknownHostException -> MusicApiException("Tidak ada koneksi internet atau server tidak dapat dijangkau.")
        is SocketTimeoutException -> MusicApiException("Koneksi ke server habis waktu. Coba lagi.")
        else -> MusicApiException(
            error.message?.takeIf { it.isNotBlank() } ?: "Tidak dapat menghubungi YouTube Music.",
        )
    }
}
