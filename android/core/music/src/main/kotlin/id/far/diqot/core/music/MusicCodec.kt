package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicSong
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Codec JSON untuk state pengguna musik, bagian cadangan musik, dan metadata modul.
 * Dipakai oleh DataStore `diqot_music` serta `BackupCodec` di `:app`.
 */
object MusicCodec {
    fun encodeUserState(state: MusicUserState): String {
        val clean = sanitizeMusicState(state)
        return JSONObject().apply {
            put("settings", encodeSettings(clean.settings))
            put("favorites", JSONArray().apply { clean.favorites.forEach { put(encodeFavorite(it)) } })
            put("searchHistory", JSONArray().apply { clean.searchHistory.forEach { put(encodeHistoryEntry(it)) } })
            put("downloads", JSONArray().apply { clean.downloads.forEach { put(encodeDownload(it)) } })
            put("playlists", JSONArray().apply { clean.playlists.forEach { put(encodePlaylist(it)) } })
            clean.lastPlayed?.let { put("lastPlayed", encodeLastPlayed(it)) }
        }.toString()
    }

    fun decodeUserState(raw: String?): MusicUserState {
        if (raw.isNullOrBlank()) return MusicUserState()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return MusicUserState()
        val state = MusicUserState(
            settings = decodeSettings(json.optJSONObject("settings")),
            favorites = decodeFavorites(json.optJSONArray("favorites")),
            searchHistory = decodeHistoryEntries(json.optJSONArray("searchHistory")),
            downloads = decodeDownloads(json.optJSONArray("downloads")),
            lastPlayed = json.optJSONObject("lastPlayed")?.let(::decodeLastPlayed),
            playlists = decodePlaylists(json.optJSONArray("playlists")),
        )
        return sanitizeMusicState(state)
    }

    fun toBackup(state: MusicUserState): MusicBackup = MusicBackup(
        settings = state.settings,
        favorites = state.favorites,
        searchHistory = state.searchHistory,
        playlists = state.playlists,
    )

    fun encodeBackup(backup: MusicBackup): String {
        val clean = sanitizeMusicState(
            MusicUserState(
                settings = backup.settings,
                favorites = backup.favorites,
                searchHistory = backup.searchHistory,
                playlists = backup.playlists,
            ),
        )
        return JSONObject().apply {
            put("settings", encodeSettings(clean.settings))
            put("favorites", JSONArray().apply { clean.favorites.forEach { put(encodeFavorite(it)) } })
            put("searchHistory", JSONArray().apply { clean.searchHistory.forEach { put(encodeHistoryEntry(it)) } })
            put("playlists", JSONArray().apply { clean.playlists.forEach { put(encodePlaylist(it)) } })
        }.toString()
    }

    fun decodeBackup(raw: String?): MusicBackup {
        if (raw.isNullOrBlank()) return MusicBackup()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return MusicBackup()
        val clean = sanitizeMusicState(
            MusicUserState(
                settings = decodeSettings(json.optJSONObject("settings")),
                favorites = decodeFavorites(json.optJSONArray("favorites")),
                searchHistory = decodeHistoryEntries(json.optJSONArray("searchHistory")),
                playlists = decodePlaylists(json.optJSONArray("playlists")),
            ),
        )
        return MusicBackup(
            settings = clean.settings,
            favorites = clean.favorites,
            searchHistory = clean.searchHistory,
            playlists = clean.playlists,
        )
    }

    fun encodeModuleInfo(info: MusicModuleInfo): String = JSONObject().apply {
        put("version", info.version)
        put("sha256", info.sha256)
        put("sizeBytes", info.sizeBytes)
        put("installedAtEpochMs", info.installedAtEpochMs)
        put("releasedAt", info.releasedAt)
        put("minAppVersion", info.minAppVersion)
    }.toString()

    fun decodeModuleInfo(raw: String?): MusicModuleInfo? {
        if (raw.isNullOrBlank()) return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val version = json.optString("version", "").trim()
        val sha256 = json.optString("sha256", "").trim().lowercase(Locale.US)
        val sizeBytes = json.optLong("sizeBytes", 0L)
        if (version.isEmpty() || sizeBytes <= 0L || !isSha256Hex(sha256)) return null
        return MusicModuleInfo(
            version = version,
            sha256 = sha256,
            sizeBytes = sizeBytes,
            installedAtEpochMs = json.optLong("installedAtEpochMs", 0L).coerceAtLeast(0L),
            releasedAt = json.optString("releasedAt", "").trim(),
            minAppVersion = json.optString("minAppVersion", "").trim(),
        )
    }

    private fun isSha256Hex(value: String): Boolean =
        value.length == 64 && value.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }

    private fun encodeSettings(settings: MusicSettings): JSONObject = JSONObject().apply {
        put("quality", settings.quality.name)
        put("mobileQuality", settings.mobileQuality.name)
        put("downloadQuality", settings.downloadQuality.name)
        put("videoResolution", settings.videoResolution)
        put("askBeforeOpening", settings.askBeforeOpening)
        put("showResume", settings.showResume)
        put("pauseAtPrayer", settings.pauseAtPrayer)
        put("normalizeVolume", settings.normalizeVolume)
        put("wifiOnlyDownload", settings.wifiOnlyDownload)
        put("saveSearchHistory", settings.saveSearchHistory)
        put("autoplaySimilar", settings.autoplaySimilar)
    }

    private fun decodeSettings(json: JSONObject?): MusicSettings {
        val defaults = MusicSettings()
        if (json == null) return defaults
        val legacy = json.optString("quality", "")
        return MusicSettings(
            quality = parseMusicQuality(legacy),
            mobileQuality = parseMusicQuality(json.optString("mobileQuality", legacy)),
            downloadQuality = parseMusicQuality(json.optString("downloadQuality", legacy)),
            videoResolution = json.optInt("videoResolution").takeIf { it in listOf(480, 720, 1080) } ?: 0,
            askBeforeOpening = json.optBoolean("askBeforeOpening", defaults.askBeforeOpening),
            showResume = json.optBoolean("showResume", defaults.showResume),
            pauseAtPrayer = json.optBoolean("pauseAtPrayer", defaults.pauseAtPrayer),
            normalizeVolume = json.optBoolean("normalizeVolume", defaults.normalizeVolume),
            wifiOnlyDownload = json.optBoolean("wifiOnlyDownload", defaults.wifiOnlyDownload),
            saveSearchHistory = json.optBoolean("saveSearchHistory", defaults.saveSearchHistory),
            autoplaySimilar = json.optBoolean("autoplaySimilar", defaults.autoplaySimilar),
        )
    }

    private fun encodeFavorite(favorite: MusicFavorite): JSONObject = JSONObject().apply {
        put("videoId", favorite.videoId)
        put("title", favorite.title)
        put("artists", JSONArray().apply { favorite.artists.forEach { put(it) } })
        put("durationSeconds", favorite.durationSeconds)
        put("thumbnailUrl", favorite.thumbnailUrl)
        put("addedAtEpochMs", favorite.addedAtEpochMs)
    }

    private fun decodeFavorites(array: JSONArray?): List<MusicFavorite> {
        if (array == null) return emptyList()
        val result = ArrayList<MusicFavorite>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            result += MusicFavorite(
                videoId = item.optString("videoId", ""),
                title = item.optString("title", ""),
                artists = item.stringList("artists"),
                durationSeconds = item.optInt("durationSeconds", 0),
                thumbnailUrl = item.optString("thumbnailUrl", ""),
                addedAtEpochMs = item.optLong("addedAtEpochMs", 0L),
            )
        }
        return result
    }

    private fun encodeHistoryEntry(entry: MusicSearchHistoryEntry): JSONObject = JSONObject().apply {
        put("query", entry.query)
        put("searchedAtEpochMs", entry.searchedAtEpochMs)
    }

    private fun decodeHistoryEntries(array: JSONArray?): List<MusicSearchHistoryEntry> {
        if (array == null) return emptyList()
        val result = ArrayList<MusicSearchHistoryEntry>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            result += MusicSearchHistoryEntry(
                query = item.optString("query", ""),
                searchedAtEpochMs = item.optLong("searchedAtEpochMs", 0L),
            )
        }
        return result
    }

    private fun encodeDownload(download: MusicDownload): JSONObject = JSONObject().apply {
        put("videoId", download.videoId)
        put("title", download.title)
        put("artists", JSONArray().apply { download.artists.forEach { put(it) } })
        put("durationSeconds", download.durationSeconds)
        put("thumbnailUrl", download.thumbnailUrl)
        put("fileName", download.fileName)
        put("mimeType", download.mimeType)
        put("bitrate", download.bitrate)
        put("sizeBytes", download.sizeBytes)
        put("downloadedAtEpochMs", download.downloadedAtEpochMs)
        download.publicUri?.takeIf { it.isNotBlank() }?.let { put("publicUri", it) }
    }

    private fun decodeDownloads(array: JSONArray?): List<MusicDownload> {
        if (array == null) return emptyList()
        val result = ArrayList<MusicDownload>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            result += MusicDownload(
                videoId = item.optString("videoId", ""),
                title = item.optString("title", ""),
                artists = item.stringList("artists"),
                durationSeconds = item.optInt("durationSeconds", 0),
                thumbnailUrl = item.optString("thumbnailUrl", ""),
                fileName = item.optString("fileName", ""),
                mimeType = item.optString("mimeType", "audio/mp4"),
                bitrate = item.optInt("bitrate", 0),
                sizeBytes = item.optLong("sizeBytes", 0L),
                downloadedAtEpochMs = item.optLong("downloadedAtEpochMs", 0L),
                publicUri = item.optString("publicUri", "").takeIf { it.isNotBlank() },
            )
        }
        return result
    }

    private fun encodePlaylist(playlist: MusicPlaylist): JSONObject = JSONObject().apply {
        put("id", playlist.id)
        put("name", playlist.name)
        put("songs", JSONArray().apply { playlist.songs.forEach { put(encodeSong(it)) } })
        put("createdAtEpochMs", playlist.createdAtEpochMs)
        put("updatedAtEpochMs", playlist.updatedAtEpochMs)
    }

    private fun decodePlaylists(array: JSONArray?): List<MusicPlaylist> {
        if (array == null) return emptyList()
        val result = ArrayList<MusicPlaylist>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            result += MusicPlaylist(
                id = item.optString("id", ""),
                name = item.optString("name", ""),
                songs = decodeSongs(item.optJSONArray("songs")),
                createdAtEpochMs = item.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = item.optLong("updatedAtEpochMs", 0L),
            )
        }
        return result
    }

    private fun encodeSong(song: MusicSong): JSONObject = JSONObject().apply {
        put("videoId", song.videoId)
        put("title", song.title)
        put("artists", JSONArray().apply { song.artists.forEach { put(it) } })
        put("durationSeconds", song.durationSeconds)
        put("thumbnailUrl", song.thumbnailUrl)
    }

    private fun decodeSongs(array: JSONArray?): List<MusicSong> {
        if (array == null) return emptyList()
        val result = ArrayList<MusicSong>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            result += MusicSong(
                videoId = item.optString("videoId", ""),
                title = item.optString("title", ""),
                artists = item.stringList("artists"),
                durationSeconds = item.optInt("durationSeconds", 0),
                thumbnailUrl = item.optString("thumbnailUrl", ""),
            )
        }
        return result
    }

    private fun encodeLastPlayed(snapshot: MusicLastPlayed): JSONObject = JSONObject().apply {
        put("videoId", snapshot.videoId)
        put("title", snapshot.title)
        put("artists", JSONArray().apply { snapshot.artists.forEach { put(it) } })
        put("durationSeconds", snapshot.durationSeconds)
        put("thumbnailUrl", snapshot.thumbnailUrl)
        put("queueIds", JSONArray().apply { snapshot.queueIds.forEach { put(it) } })
        put("queue", JSONArray().apply { snapshot.queue.forEach { put(encodeSong(it)) } })
        put("positionMs", snapshot.positionMs)
        put("shuffleEnabled", snapshot.shuffleEnabled)
        put("repeatMode", snapshot.repeatMode.name)
        put("updatedAtEpochMs", snapshot.updatedAtEpochMs)
    }

    private fun decodeLastPlayed(json: JSONObject): MusicLastPlayed = MusicLastPlayed(
        videoId = json.optString("videoId", ""),
        title = json.optString("title", ""),
        artists = json.stringList("artists"),
        durationSeconds = json.optInt("durationSeconds", 0),
        thumbnailUrl = json.optString("thumbnailUrl", ""),
        queueIds = json.stringList("queueIds"),
        queue = decodeSongs(json.optJSONArray("queue")),
        positionMs = json.optLong("positionMs", 0L),
        shuffleEnabled = json.optBoolean("shuffleEnabled", false),
        repeatMode = parseMusicRepeatMode(json.optString("repeatMode", "")),
        updatedAtEpochMs = json.optLong("updatedAtEpochMs", 0L),
    )

    private fun JSONObject.stringList(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        val result = ArrayList<String>()
        for (index in 0 until array.length()) {
            val value = array.optString(index, "")
            if (value.isNotBlank()) result += value
        }
        return result
    }
}
