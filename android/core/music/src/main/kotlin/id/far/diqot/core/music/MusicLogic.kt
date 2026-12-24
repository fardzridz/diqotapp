package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicNativeBridge
import id.far.diqot.core.nativebridge.MusicQueueFilter
import id.far.diqot.core.nativebridge.MusicQueueMove
import id.far.diqot.core.nativebridge.MusicRepeatMode
import id.far.diqot.core.nativebridge.MusicSong
import java.util.Locale

private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,64}$")
private val BROWSE_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,160}$")
private val SAFE_FILE_NAME_REGEX = Regex("^[A-Za-z0-9._-]+$")
private val UNSAFE_FILE_CHARS = Regex("[^A-Za-z0-9._-]")
private val WHITESPACE = Regex("\\s+")

/** Rapikan teks bebas: trim, spasi beruntun jadi satu, potong ke [maxChars] karakter. */
fun normalizeMusicText(raw: String, maxChars: Int): String {
    val collapsed = raw.trim().replace(WHITESPACE, " ")
    return if (collapsed.length <= maxChars) collapsed else collapsed.take(maxChars).trimEnd()
}

fun normalizeSearchQuery(raw: String): String = normalizeMusicText(raw, MusicDefaults.MAX_SEARCH_QUERY_CHARS)

/** ID video YouTube Music yang aman dipakai di URL & nama file. */
fun isValidMusicVideoId(videoId: String): Boolean = VIDEO_ID_REGEX.matches(videoId.trim())

/** ID browse Innertube (mis. `FEmusic_charts`, `VL...`, `MPREb_...`) yang aman dikirim. */
fun isValidMusicBrowseId(browseId: String): Boolean = BROWSE_ID_REGEX.matches(browseId.trim())

fun parseMusicQuality(raw: String?): MusicAudioTier =
    MusicAudioTier.entries.firstOrNull { it.name == raw } ?: MusicDefaults.DEFAULT_QUALITY

fun parseMusicRepeatMode(raw: String?): MusicRepeatMode =
    MusicRepeatMode.entries.firstOrNull { it.name == raw } ?: MusicRepeatMode.Off

fun audioFileExtension(mimeType: String): String {
    val normalized = mimeType.trim().lowercase(Locale.US)
    return when {
        normalized.startsWith("audio/webm") -> "webm"
        normalized.startsWith("audio/mp4") -> "m4a"
        normalized.startsWith("audio/mpeg") -> "mp3"
        normalized.startsWith("audio/ogg") -> "ogg"
        normalized.startsWith("audio/flac") -> "flac"
        normalized.startsWith("audio/wav") || normalized.startsWith("audio/x-wav") -> "wav"
        else -> "m4a"
    }
}

/** Nama dasar file yang aman: pakai videoId bila valid, selain itu bersihkan karakter berbahaya. */
fun safeMusicFileStem(videoId: String): String {
    val trimmed = videoId.trim()
    if (isValidMusicVideoId(trimmed)) return trimmed
    val cleaned = trimmed.replace(UNSAFE_FILE_CHARS, "_").trim('_', '.').take(64).trim('_', '.')
    return cleaned.ifEmpty { "track" }
}

fun musicDownloadFileName(videoId: String, mimeType: String): String =
    "${safeMusicFileStem(videoId)}.${audioFileExtension(mimeType)}"

/** MIME audio dasar tanpa parameter codec (mis. `audio/mp4`). */
fun baseAudioMimeType(mimeType: String): String =
    mimeType.substringBefore(';').trim().lowercase(Locale.US).ifEmpty { "audio/mp4" }

/** Nama file ramah untuk publik (`Judul - Artis.ext`) di MediaStore `Music/Diqot`. */
fun musicPublicDisplayName(title: String, artists: List<String>, videoId: String, mimeType: String): String {
    val base = listOf(title, artists.firstOrNull().orEmpty())
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" - ")
    val cleaned = buildString {
        for (ch in base) {
            append(if (ch in "\\/:*?\"<>|" || ch.code < 32) ' ' else ch)
        }
    }.replace(WHITESPACE, " ").trim().trim('.', ' ').take(80).trim().trim('.', ' ')
    val stem = cleaned.ifEmpty { safeMusicFileStem(videoId) }
    return "$stem.${audioFileExtension(mimeType)}"
}

/** Normalisasi nama playlist (trim, rapatkan spasi, potong batas). */
fun normalizePlaylistName(raw: String): String =
    normalizeMusicText(raw, MusicDefaults.MAX_PLAYLIST_NAME_CHARS)

/** Indeks antrean yang lolos filter (dihitung di Rust music-engine). */
fun musicQueueFilteredIndices(
    queueIds: List<String>,
    playedIds: Collection<String>,
    currentVideoId: String?,
    filter: MusicQueueFilter,
): List<Int> {
    val played = queueIds.map { it in playedIds }
    val currentIndex = queueIds.indexOf(currentVideoId)
    return MusicNativeBridge.queueFilterIndices(played, currentIndex, filter).getOrDefault(queueIds.indices.toList())
}

/** Urutan antrean baru setelah memindahkan lagu terpilih (dihitung di Rust music-engine). */
fun musicQueueReorder(
    queueIds: List<String>,
    currentVideoId: String?,
    selectedIds: Collection<String>,
    mode: MusicQueueMove,
): List<String> =
    MusicNativeBridge.queueReorder(queueIds, currentVideoId, selectedIds.toList(), mode)
        .getOrDefault(queueIds)

/** Urutan antrean baru setelah mengeluarkan lagu terpilih (dihitung di Rust music-engine). */
fun musicQueueRemove(queueIds: List<String>, selectedIds: Collection<String>): List<String> =
    MusicNativeBridge.queueRemove(queueIds, selectedIds.toList()).getOrDefault(queueIds)

/** Terima nama file hanya bila berupa nama dasar yang aman; selain itu buat ulang dari videoId + MIME. */
fun sanitizeMusicFileName(fileName: String, videoId: String, mimeType: String): String {
    val trimmed = fileName.trim()
    val valid = trimmed.isNotEmpty() &&
        trimmed.length <= 96 &&
        !trimmed.contains("..") &&
        SAFE_FILE_NAME_REGEX.matches(trimmed)
    return if (valid) trimmed else musicDownloadFileName(videoId, mimeType)
}

/** Durasi `m:ss` atau `h:mm:ss`; `—` bila durasi tidak diketahui. */
fun formatMusicDuration(seconds: Int): String {
    if (seconds <= 0) return "—"
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, secs)
    }
}

fun formatMusicFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    return String.format(Locale.US, "%.1f MB", kb / 1024.0)
}

fun formatMusicBitrate(bitrateBps: Int): String {
    if (bitrateBps <= 0) return "—"
    return "${bitrateBps / 1000} kbps"
}

/** Aturan unduh: butuh koneksi; bila `wifiOnly`, hanya boleh saat tersambung Wi-Fi. */
fun canStartMusicDownload(wifiOnly: Boolean, connected: Boolean, onWifi: Boolean): Boolean =
    uniffi.diqot_core.musicDownloadAllowed(wifiOnly, connected, onWifi)

/** Bandingkan versi semver sederhana (`1.0.1` > `1.0.0`); versi kosong/terpasang null dianggap lebih lama. */
fun isNewerMusicVersion(candidate: String, installed: String?): Boolean {
    if (candidate.isBlank()) return false
    if (installed.isNullOrBlank()) return true
    val left = parseVersionParts(candidate)
    val right = parseVersionParts(installed)
    val size = maxOf(left.size, right.size)
    for (index in 0 until size) {
        val newer = left.getOrElse(index) { 0 }
        val current = right.getOrElse(index) { 0 }
        if (newer != current) return newer > current
    }
    return false
}

private fun parseVersionParts(version: String): List<Int> =
    version.trim().split('.').map { part ->
        part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
    }

/** Bersihkan state pengguna sebelum disimpan/dimuat (batas, duplikat, urutan, nama file aman). */
fun sanitizeMusicState(state: MusicUserState): MusicUserState {
    val favorites = state.favorites
        .asSequence()
        .mapNotNull { favorite ->
            val videoId = favorite.videoId.trim()
            val title = normalizeMusicText(favorite.title, 200)
            if (videoId.isEmpty() || title.isEmpty()) return@mapNotNull null
            favorite.copy(
                videoId = videoId,
                title = title,
                artists = sanitizeArtists(favorite.artists),
                durationSeconds = favorite.durationSeconds.coerceIn(0, MusicDefaults.MAX_DURATION_SECONDS),
                thumbnailUrl = favorite.thumbnailUrl.trim().take(500),
                addedAtEpochMs = favorite.addedAtEpochMs.coerceAtLeast(0L),
            )
        }
        .sortedByDescending { it.addedAtEpochMs }
        .distinctBy { it.videoId }
        .take(MusicDefaults.MAX_FAVORITES)
        .toList()

    val searchHistory = state.searchHistory
        .asSequence()
        .mapNotNull { entry ->
            val query = normalizeSearchQuery(entry.query)
            if (query.isEmpty()) null else MusicSearchHistoryEntry(query, entry.searchedAtEpochMs.coerceAtLeast(0L))
        }
        .sortedByDescending { it.searchedAtEpochMs }
        .distinctBy { it.query.lowercase(Locale.US) }
        .take(MusicDefaults.MAX_SEARCH_HISTORY)
        .toList()

    val downloads = state.downloads
        .asSequence()
        .mapNotNull { download ->
            val videoId = download.videoId.trim()
            val title = normalizeMusicText(download.title, 200)
            if (videoId.isEmpty() || title.isEmpty() || download.sizeBytes <= 0L) return@mapNotNull null
            val mimeType = download.mimeType.trim().ifEmpty { "audio/mp4" }
            download.copy(
                videoId = videoId,
                title = title,
                artists = sanitizeArtists(download.artists),
                durationSeconds = download.durationSeconds.coerceIn(0, MusicDefaults.MAX_DURATION_SECONDS),
                thumbnailUrl = download.thumbnailUrl.trim().take(500),
                fileName = sanitizeMusicFileName(download.fileName, videoId, mimeType),
                mimeType = mimeType,
                bitrate = download.bitrate.coerceAtLeast(0),
                sizeBytes = download.sizeBytes.coerceAtMost(MusicDefaults.MAX_DOWNLOAD_SIZE_BYTES),
                downloadedAtEpochMs = download.downloadedAtEpochMs.coerceAtLeast(0L),
                publicUri = download.publicUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
            )
        }
        .sortedByDescending { it.downloadedAtEpochMs }
        .distinctBy { it.videoId }
        .take(MusicDefaults.MAX_DOWNLOADS)
        .toList()

    val playlists = state.playlists
        .asSequence()
        .mapNotNull { playlist ->
            val id = playlist.id.trim().take(80)
            val name = normalizePlaylistName(playlist.name)
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
            val songs = playlist.songs
                .asSequence()
                .mapNotNull(::sanitizeMusicSong)
                .distinctBy { it.videoId }
                .take(MusicDefaults.MAX_PLAYLIST_SONGS)
                .toList()
            playlist.copy(
                id = id,
                name = name,
                songs = songs,
                createdAtEpochMs = playlist.createdAtEpochMs.coerceAtLeast(0L),
                updatedAtEpochMs = playlist.updatedAtEpochMs.coerceAtLeast(0L),
            )
        }
        .distinctBy { it.id }
        .take(MusicDefaults.MAX_PLAYLISTS)
        .toList()

    val lastPlayed = state.lastPlayed?.let { snapshot ->
        val videoId = snapshot.videoId.trim()
        val title = normalizeMusicText(snapshot.title, 200)
        if (videoId.isEmpty() || title.isEmpty()) {
            null
        } else {
            val duration = snapshot.durationSeconds.coerceIn(0, MusicDefaults.MAX_DURATION_SECONDS)
            val maxPosition = if (duration > 0) duration.toLong() * 1000L else MusicDefaults.MAX_POSITION_MS
            val artists = sanitizeArtists(snapshot.artists)
            val thumbnailUrl = snapshot.thumbnailUrl.trim().take(500)
            val queue = snapshot.queue
                .asSequence()
                .mapNotNull(::sanitizeMusicSong)
                .distinctBy { it.videoId }
                .take(MusicDefaults.MAX_QUEUE_IDS)
                .toMutableList()
            if (queue.isNotEmpty() && queue.none { it.videoId == videoId }) {
                queue.add(0, MusicSong(videoId, title, artists, duration, thumbnailUrl))
                while (queue.size > MusicDefaults.MAX_QUEUE_IDS) queue.removeAt(queue.lastIndex)
            }
            val legacyQueueIds = snapshot.queueIds
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MusicDefaults.MAX_QUEUE_IDS)
                .ifEmpty { listOf(videoId) }
            snapshot.copy(
                videoId = videoId,
                title = title,
                artists = artists,
                durationSeconds = duration,
                thumbnailUrl = thumbnailUrl,
                queueIds = if (queue.isNotEmpty()) queue.map { it.videoId } else legacyQueueIds,
                queue = queue.toList(),
                positionMs = snapshot.positionMs.coerceIn(0L, maxPosition),
                updatedAtEpochMs = snapshot.updatedAtEpochMs.coerceAtLeast(0L),
            )
        }
    }

    return state.copy(
        favorites = favorites,
        searchHistory = searchHistory,
        downloads = downloads,
        lastPlayed = lastPlayed,
        playlists = playlists,
    )
}

internal fun sanitizeMusicSong(song: MusicSong): MusicSong? {
    val videoId = song.videoId.trim()
    val title = normalizeMusicText(song.title, 200)
    if (videoId.isEmpty() || title.isEmpty()) return null
    return song.copy(
        videoId = videoId,
        title = title,
        artists = sanitizeArtists(song.artists),
        durationSeconds = song.durationSeconds.coerceIn(0, MusicDefaults.MAX_DURATION_SECONDS),
        thumbnailUrl = song.thumbnailUrl.trim().take(500),
    )
}

private fun sanitizeArtists(artists: List<String>): List<String> =
    artists.asSequence()
        .map { normalizeMusicText(it, 120) }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(MusicDefaults.MAX_ARTISTS)
        .toList()
