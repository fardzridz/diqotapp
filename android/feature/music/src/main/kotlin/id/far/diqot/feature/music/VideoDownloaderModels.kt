package id.far.diqot.feature.music

import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import id.far.diqot.core.music.formatMusicFileSize
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/** Konstanta Pengunduh Video + add-on Rust. */
internal object VideoDownloaderDefaults {
    const val MANIFEST_URL =
        "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/downloader/addon-manifest.json"

    /**
     * Server lokal saat pengujian (hanya dicoba bila build debuggable & manifest utama gagal):
     * `10.0.2.2` untuk emulator, `localhost` untuk HP asli lewat `adb reverse tcp:8765 tcp:8765`.
     */
    val DEV_MANIFEST_URLS = listOf(
        "http://10.0.2.2:8765/addon-manifest.json",
        "http://localhost:8765/addon-manifest.json",
    )

    const val ADDON_DIR = "downloader"
    const val WORK_DIR = "downloader/work"
    const val MAX_MANIFEST_BYTES = 64 * 1024
    const val MAX_ADDON_BYTES = 64L * 1024 * 1024

    /** Perkiraan awal bila manifest belum sempat diambil (byte). */
    const val FALLBACK_ADDON_BYTES = 16L * 1024 * 1024

    const val SUPPORTED_SITES = "YouTube · TikTok · Instagram · X · Reddit · Vimeo · Twitch · Pinterest · Bluesky · Snapchat"
    const val LEGAL_NOTE = "Unduh hanya konten yang kamu berhak gunakan."

    const val PREFS_NAME = "video_downloader_addon"
    const val KEY_VERSION = "version"
    const val KEY_ABI = "abi"
}

/** Kemampuan perangkat, setara `av1Hardware` di AbsentMotion (memfilter pilihan AV1). */
internal object VideoDownloaderCapabilities {
    val av1Hardware: Boolean by lazy {
        if (Build.VERSION.SDK_INT < 31) return@lazy false
        runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                !info.isEncoder && info.isHardwareAccelerated &&
                    info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AV1, ignoreCase = true) }
            }
        }.getOrDefault(false)
    }
}

internal enum class VideoDownloadMode(val label: String, val apiValue: String) {
    Both("Video + audio", "both"),
    VideoOnly("Video saja", "video"),
    AudioOnly("Audio saja", "audio"),
}

internal data class DownloaderFormat(
    val id: String,
    val kind: String,
    val container: String,
    val mimeType: String?,
    val vcodec: String?,
    val acodec: String?,
    val width: Int?,
    val height: Int?,
    val fps: Double?,
    val kbps: Double?,
    val abr: Double?,
    val sizeBytes: Long?,
    val channels: Int?,
    val itag: Int?,
) {
    val side: Int
        get() {
            val w = width ?: 0
            val h = height ?: 0
            return if (w > 0 && h > 0) minOf(w, h) else h
        }
}

internal data class DownloaderItem(
    val title: String,
    val durationSeconds: Double,
    val thumbnails: List<String>,
    val formats: List<DownloaderFormat>,
    val pictures: List<List<String>> = emptyList(),
) {
    /** Setara `picturesOnly` AbsentMotion: postingan hanya berisi foto, tanpa format video/audio. */
    val picturesOnly: Boolean get() = formats.isEmpty() && pictures.isNotEmpty()
}

internal data class DownloaderLinkInfo(
    val url: String,
    val title: String,
    val site: String,
    val kind: String,
    val durationSeconds: Double,
    val thumbnails: List<String>,
    val items: List<DownloaderItem>,
) {
    val first: DownloaderItem get() = items.first()
    val thumbnail: String get() = thumbnails.firstOrNull() ?: first.thumbnails.firstOrNull().orEmpty()
    val picturesOnly: Boolean get() = items.isNotEmpty() && items.all { it.picturesOnly }
}

internal data class DownloaderQuality(
    val key: String,
    val label: String,
    val detail: String,
    val sizeBytes: Long?,
    val formatIds: List<String>,
    val container: String,
    val side: Int,
) {
    fun sizeLabel(): String {
        val bytes = sizeBytes ?: 0L
        return if (bytes > 0L) "± ${formatMusicFileSize(bytes)}" else "ukuran mengikuti sumber"
    }
}

internal data class DownloaderAddonArtifact(
    val abi: String,
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
)

internal data class DownloaderAddonManifest(
    val version: String,
    val releasedAt: String,
    val artifacts: Map<String, DownloaderAddonArtifact>,
)

internal data class DownloaderPartResult(
    val path: String,
    val kind: String,
    val container: String,
    val mimeType: String,
    val sizeBytes: Long,
)

internal data class DownloaderResult(
    val title: String,
    val suggestedName: String,
    val mode: String,
    val parts: List<DownloaderPartResult>,
    val container: String,
    val needsMerge: Boolean,
)

internal data class SavedDownloadFile(
    val uri: String,
    val displayName: String,
    val location: String,
    val mimeType: String,
    val sizeBytes: Long,
)

private fun JSONObject.textOrNull(name: String): String? =
    if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() }

private fun JSONObject.doubleOrNull(name: String): Double? {
    if (isNull(name)) return null
    val value = optDouble(name, Double.NaN)
    return value.takeIf { !it.isNaN() }
}

private fun JSONArray?.stringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
        optString(index).takeIf { it.isNotBlank() }
    }
}

internal fun parseDownloaderProbeResponse(jsonText: String): Result<DownloaderLinkInfo> = runCatching {
    val root = JSONObject(jsonText)
    if (!root.optBoolean("ok", false)) {
        throw IllegalStateException(root.optString("error").ifBlank { "Gagal membaca link." })
    }
    val data = root.getJSONObject("data")
    val itemsJson = data.optJSONArray("items") ?: JSONArray()
    val items = (0 until itemsJson.length()).map { index ->
        val item = itemsJson.getJSONObject(index)
        val formatsJson = item.optJSONArray("formats") ?: JSONArray()
        val formats = (0 until formatsJson.length()).mapNotNull { formatIndex ->
            val format = formatsJson.optJSONObject(formatIndex) ?: return@mapNotNull null
            val id = format.textOrNull("id") ?: return@mapNotNull null
            val kind = format.textOrNull("kind") ?: return@mapNotNull null
            DownloaderFormat(
                id = id,
                kind = kind,
                container = format.textOrNull("container").orEmpty(),
                mimeType = format.textOrNull("mimeType"),
                vcodec = format.textOrNull("vcodec"),
                acodec = format.textOrNull("acodec"),
                width = format.doubleOrNull("width")?.toInt(),
                height = format.doubleOrNull("height")?.toInt(),
                fps = format.doubleOrNull("fps"),
                kbps = format.doubleOrNull("kbps"),
                abr = format.doubleOrNull("abr"),
                sizeBytes = format.doubleOrNull("sizeBytes")?.toLong()?.takeIf { it > 0 },
                channels = format.doubleOrNull("channels")?.toInt(),
                itag = format.doubleOrNull("itag")?.toInt(),
            )
        }
        val picturesJson = item.optJSONArray("pictures")
        val pictures = if (picturesJson == null) emptyList() else (0 until picturesJson.length()).mapNotNull { pictureIndex ->
            picturesJson.optJSONArray(pictureIndex)?.stringList()?.takeIf { it.isNotEmpty() }
        }
        DownloaderItem(
            title = item.textOrNull("title").orEmpty(),
            durationSeconds = item.doubleOrNull("durationSeconds") ?: 0.0,
            thumbnails = item.optJSONArray("thumbnails").stringList(),
            formats = formats,
            pictures = pictures,
        )
    }
    if (items.isEmpty()) throw IllegalStateException("Tidak ada media yang bisa diunduh dari link ini.")
    val first = items.first()
    DownloaderLinkInfo(
        url = data.textOrNull("url").orEmpty(),
        title = data.textOrNull("title")?.takeIf { it.isNotBlank() } ?: first.title.ifBlank { "Video" },
        site = data.textOrNull("site")?.takeIf { it.isNotBlank() } ?: "Video",
        kind = data.textOrNull("kind").orEmpty(),
        durationSeconds = data.doubleOrNull("durationSeconds") ?: first.durationSeconds,
        thumbnails = data.optJSONArray("thumbnails").stringList().ifEmpty { first.thumbnails },
        items = items,
    )
}

internal fun parseDownloaderResult(json: JSONObject?): Result<DownloaderResult> = runCatching {
    if (json == null) throw IllegalStateException("Hasil unduhan kosong.")
    val data = json.optJSONObject("data") ?: throw IllegalStateException("Hasil unduhan tidak lengkap.")
    val partsJson = data.optJSONArray("parts") ?: JSONArray()
    val parts = (0 until partsJson.length()).map { index ->
        val part = partsJson.getJSONObject(index)
        DownloaderPartResult(
            path = part.textOrNull("path") ?: throw IllegalStateException("Berkas hasil tidak ditemukan."),
            kind = part.textOrNull("kind").orEmpty(),
            container = part.textOrNull("container").orEmpty(),
            mimeType = part.textOrNull("mimeType").orEmpty(),
            sizeBytes = part.doubleOrNull("sizeBytes")?.toLong() ?: 0L,
        )
    }
    if (parts.isEmpty()) throw IllegalStateException("Tidak ada berkas yang berhasil diunduh.")
    DownloaderResult(
        title = data.textOrNull("title").orEmpty().ifBlank { "Video" },
        suggestedName = data.textOrNull("suggestedName").orEmpty().ifBlank { "Video" },
        mode = data.textOrNull("mode").orEmpty(),
        parts = parts,
        container = data.textOrNull("container").orEmpty().ifBlank { "mp4" },
        needsMerge = data.optBoolean("needsMerge", false),
    )
}

internal fun parseDownloaderManifest(jsonText: String, baseUrl: String): DownloaderAddonManifest {
    val root = JSONObject(jsonText)
    if (root.optInt("format", 0) != 1) throw IllegalStateException("Format manifest add-on tidak didukung.")
    val version = root.textOrNull("version") ?: throw IllegalStateException("Versi add-on kosong.")
    val artifactsJson = root.optJSONObject("artifacts") ?: throw IllegalStateException("Daftar add-on kosong.")
    val artifacts = buildMap {
        for (abi in artifactsJson.keys()) {
            val item = artifactsJson.optJSONObject(abi) ?: continue
            val rawUrl = item.textOrNull("url") ?: continue
            val url = resolveDownloaderUrl(baseUrl, rawUrl)
            val sha = item.textOrNull("sha256")?.lowercase() ?: continue
            val size = item.doubleOrNull("sizeBytes")?.toLong() ?: continue
            if (!sha.matches(Regex("[0-9a-f]{64}"))) continue
            if (size <= 0L || size > VideoDownloaderDefaults.MAX_ADDON_BYTES) continue
            if (!isAllowedDownloaderUrl(url)) continue
            put(abi, DownloaderAddonArtifact(abi = abi, url = url, sha256 = sha, sizeBytes = size))
        }
    }
    if (artifacts.isEmpty()) throw IllegalStateException("Tidak ada berkas add-on yang valid di manifest.")
    return DownloaderAddonManifest(
        version = version,
        releasedAt = root.textOrNull("releasedAt").orEmpty(),
        artifacts = artifacts,
    )
}

private fun resolveDownloaderUrl(baseUrl: String, rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) return trimmed
    return runCatching { java.net.URL(java.net.URL(baseUrl), trimmed).toString() }.getOrDefault(trimmed)
}

private fun isAllowedDownloaderUrl(url: String): Boolean =
    url.startsWith("https://") ||
        url.startsWith("http://10.0.2.2:") ||
        url.startsWith("http://localhost:") ||
        url.startsWith("http://127.0.0.1:")

/** Cari URL yang didukung add-on dari tempelan teks (termasuk URL tanpa `https://`). */
internal fun findSupportedDownloaderLink(text: String): String? {
    val supported = listOf(
        "youtube.com", "youtu.be", "youtube-nocookie.com",
        "tiktok.com",
        "instagram.com", "instagr.am",
        "x.com", "twitter.com",
        "reddit.com", "redd.it",
        "vimeo.com",
        "twitch.tv",
        "pinterest.com", "pin.it",
        "bsky.app",
        "snapchat.com",
        "facebook.com", "fb.watch", "fb.com",
        "threads.net", "threads.com",
    )
    return text.trim().split(Regex("\\s+")).firstNotNullOfOrNull { token ->
        val cleaned = token.trim('<', '>', '(', ')', '[', ']', '{', '}', '"', '\'', ',', ';', '!')
        if (cleaned.isEmpty() || '.' !in cleaned) return@firstNotNullOfOrNull null
        val withScheme = if ("://" in cleaned) cleaned else "https://$cleaned"
        val host = runCatching { java.net.URI(withScheme).host }.getOrNull()
            ?.lowercase()
            ?.removePrefix("www.")
            ?: return@firstNotNullOfOrNull null
        withScheme.takeIf { url -> supported.any { base -> host == base || host.endsWith(".$base") } }
    }
}

// --- Pemilihan kualitas (port logika DownloadFormats.kt AbsentMotion, disederhanakan) ---

internal fun downloaderQualities(
    info: DownloaderLinkInfo,
    mode: VideoDownloadMode,
    av1Decoder: Boolean = true,
): List<DownloaderQuality> {
    val sources = info.first.formats.map { f ->
        uniffi.diqot_core.SourceFormat(
            f.id, f.kind, f.container, f.vcodec.orEmpty(), f.acodec.orEmpty(),
            f.side, f.fps ?: 0.0, f.kbps, f.abr, f.sizeBytes ?: 0L, f.channels ?: 0,
        )
    }
    return uniffi.diqot_core.musicQualities(sources, mode.apiValue, av1Decoder, info.durationSeconds).map { q ->
        DownloaderQuality(
            key = "${mode.apiValue}:${q.ids.joinToString(",")}",
            label = q.label,
            detail = q.detail,
            sizeBytes = q.bytes.takeIf { it > 0L },
            formatIds = q.ids,
            container = q.container,
            side = q.side,
        )
    }
}

internal fun defaultDownloaderQualityIndex(
    options: List<DownloaderQuality>,
    mode: VideoDownloadMode,
    resolution: Int = 0,
): Int = uniffi.diqot_core.musicPreferredQuality(
    options.map { it.side }, if (mode == VideoDownloadMode.AudioOnly) 0 else resolution,
)

internal fun formatDownloaderDuration(seconds: Double): String {
    val total = seconds.roundToInt().coerceAtLeast(0)
    if (total <= 0) return ""
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val secs = total % 60
    return if (hours > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    else String.format(java.util.Locale.US, "%d:%02d", minutes, secs)
}
