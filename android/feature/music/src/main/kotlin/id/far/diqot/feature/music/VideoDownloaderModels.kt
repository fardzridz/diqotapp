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
    val isAudio: Boolean get() = kind == "audio"
    val isVideo: Boolean get() = kind == "video" || kind == "progressive"
    val isProgressive: Boolean get() = kind == "progressive"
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

private fun videoCodecRank(codec: String?): Int {
    val text = codec?.lowercase().orEmpty()
    return when {
        text.startsWith("avc") || text.startsWith("h264") -> 5
        text.startsWith("hev") || text.startsWith("hvc") || text.startsWith("h265") || text.startsWith("hevc") -> 4
        text.startsWith("av01") || text == "av1" -> 3
        text.startsWith("vp09") || text.startsWith("vp9") -> 2
        text.startsWith("vp8") -> 1
        else -> 0
    }
}

private fun isAacAudio(format: DownloaderFormat): Boolean = format.isAudio && isAacAudioCodec(format)

private fun isAacAudioCodec(format: DownloaderFormat): Boolean {
    val codec = format.acodec?.lowercase().orEmpty()
    return format.container == "m4a" || codec.startsWith("mp4a") || codec.startsWith("aac")
}

private fun DownloaderFormat.hasAudioCodec(): Boolean {
    val codec = acodec?.lowercase().orEmpty()
    return codec.isNotBlank() && codec != "none"
}

private fun isAacCodec(source: DownloaderFormat): Boolean = isAacAudioCodec(source)

private fun isOpusAudio(format: DownloaderFormat): Boolean {
    if (!format.isAudio) return false
    val codec = format.acodec?.lowercase().orEmpty()
    return codec.startsWith("opus") || codec.startsWith("vorbis") || format.container == "weba"
}

private fun isMp4Video(format: DownloaderFormat): Boolean {
    if (!format.isVideo) return false
    val codec = format.vcodec?.lowercase().orEmpty()
    return format.container == "mp4" || codec.startsWith("avc") || codec.startsWith("hev") || codec.startsWith("hvc")
}

private fun isWebmVideo(format: DownloaderFormat): Boolean {
    if (!format.isVideo) return false
    val codec = format.vcodec?.lowercase().orEmpty()
    return format.container == "webm" || codec.startsWith("vp9") || codec.startsWith("vp09") || codec.startsWith("vp8")
}

private fun isAv1Video(format: DownloaderFormat): Boolean {
    val codec = format.vcodec?.lowercase().orEmpty()
    return codec.startsWith("av01") || codec == "av1"
}

private val ResolutionLadder = intArrayOf(4320, 2160, 1440, 1080, 720, 540, 480, 360, 240, 144)

private fun resolutionRung(side: Int): Int {
    if (side <= 0) return 0
    return ResolutionLadder.firstOrNull { side >= it * 0.92 } ?: 144
}

private fun fpsClass(fps: Double?): Int {
    val value = fps ?: return 0
    return if (value >= 48.0) value.roundToInt().coerceIn(48, 240) else 0
}

private fun estimateFormatBytes(format: DownloaderFormat, durationSeconds: Double): Long {
    format.sizeBytes?.takeIf { it > 0L }?.let { return it }
    val kbps = format.kbps ?: format.abr ?: return 0L
    if (kbps <= 0.0 || durationSeconds <= 0.0) return 0L
    return (kbps * 1000.0 / 8.0 * durationSeconds).toLong()
}

private fun videoCodecLabel(codec: String?): String? {
    val text = codec?.lowercase().orEmpty()
    return when {
        text.startsWith("avc") || text.startsWith("h264") -> "H.264"
        text.startsWith("hev") || text.startsWith("hvc") || text.startsWith("h265") || text.startsWith("hevc") -> "H.265"
        text.startsWith("av01") || text == "av1" -> "AV1"
        text.startsWith("vp09") || text.startsWith("vp9") -> "VP9"
        text.startsWith("vp8") -> "VP8"
        else -> null
    }
}

private fun downloaderAudioCodecLabel(codec: String?): String? {
    val text = codec?.lowercase().orEmpty()
    return when {
        text.startsWith("mp4a") || text.startsWith("aac") -> "AAC"
        text.startsWith("opus") -> "Opus"
        text.startsWith("vorbis") -> "Vorbis"
        text.startsWith("mp3") -> "MP3"
        else -> null
    }
}

private data class QualityCandidate(
    val formats: List<DownloaderFormat>,
    val container: String,
    val side: Int,
    val fps: Int,
    val codecRank: Int,
    val kbps: Double,
    val sizeBytes: Long,
    val detail: String,
    val order: Int,
)

private fun qualityLabel(side: Int, fps: Int, audioOnly: Boolean, abr: Double, sideRatio: Int = 0): String {
    if (audioOnly) return "${abr.roundToInt()} kbps"
    val base = if (side > 0) "${side}p" else "Video"
    return if (fps > 0) "$base · ${fps}fps" else base
}

// Side yang ditampilkan untuk kualitas dikelompokkan per rung agar label rapi (mis. 854x480 -> 480p).
private fun candidateKey(candidate: QualityCandidate): Pair<Int, Int> = resolutionRung(candidate.side) to candidate.fps

internal fun downloaderQualities(
    info: DownloaderLinkInfo,
    mode: VideoDownloadMode,
    av1Decoder: Boolean = true,
): List<DownloaderQuality> {
    val allFormats = info.first.formats
    // Seperti AbsentMotion: format AV1 hanya ditawarkan bila perangkat punya dekoder AV1 hardware.
    val formats = if (av1Decoder) allFormats else allFormats.filterNot(::isAv1Video)
    val duration = info.durationSeconds
    if (formats.isEmpty()) return emptyList()
    if (mode == VideoDownloadMode.AudioOnly) {
        val separate = formats.filter { it.isAudio && (it.channels ?: 0) <= 2 }
        val aac = separate.filter(::isAacAudio)
        val kept = aac.ifEmpty { separate }
        if (kept.isEmpty()) {
            // Fallback AbsentMotion: tidak ada stream audio terpisah → ambil audio dari format progresif.
            val source = formats
                .filter { it.isProgressive && it.container in setOf("mp4", "webm") }
                .maxWithOrNull(
                    compareBy<DownloaderFormat>(
                        { if (isAacCodec(source = it)) 1 else 0 },
                        { it.kbps ?: 0.0 },
                        { it.sizeBytes ?: 0L },
                    ),
                )
                ?: return emptyList()
            val detail = listOfNotNull(
                if (source.container == "webm") "WebM" else "MP4",
                downloaderAudioCodecLabel(source.acodec),
                "dari video",
            ).joinToString(" · ")
            return listOf(
                DownloaderQuality(
                    key = "audio:progress:${source.id}",
                    label = "Kualitas asli",
                    detail = detail,
                    sizeBytes = estimateFormatBytes(source, duration).takeIf { it > 0L },
                    formatIds = listOf(source.id),
                    container = source.container,
                    side = 0,
                ),
            )
        }
        return kept
            .groupBy { ((it.abr ?: it.kbps ?: 0.0) / 8.0).toInt() }
            .map { (_, group) ->
                group.maxWith(
                    compareBy<DownloaderFormat>(
                        { it.sizeBytes ?: 0L },
                        { it.abr ?: it.kbps ?: 0.0 },
                    ),
                )
            }
            .sortedByDescending { it.abr ?: it.kbps ?: 0.0 }
            .map { format ->
                val abr = format.abr ?: format.kbps ?: 0.0
                val container = if (isAacAudio(format)) "m4a" else "webm"
                val detail = buildList {
                    add(if (container == "m4a") "M4A" else "WebM")
                    downloaderAudioCodecLabel(format.acodec)?.let(::add)
                }.joinToString(" · ")
                DownloaderQuality(
                    key = "audio:${format.id}",
                    label = qualityLabel(0, 0, audioOnly = true, abr = abr),
                    detail = detail,
                    sizeBytes = estimateFormatBytes(format, duration).takeIf { it > 0L },
                    formatIds = listOf(format.id),
                    container = container,
                    side = 0,
                )
            }
    }

    val candidates = ArrayList<QualityCandidate>()
    val bestAac = formats.filter(::isAacAudio).maxWithOrNull(
        compareBy<DownloaderFormat>(
            { if ((it.channels ?: 0) in 1..2) 1 else 0 },
            { it.abr ?: it.kbps ?: 0.0 },
            { it.sizeBytes ?: 0L },
        ),
    )
    val bestOpus = formats.filter(::isOpusAudio).maxWithOrNull(
        compareBy<DownloaderFormat>(
            { if ((it.channels ?: 0) in 1..2) 1 else 0 },
            { it.abr ?: it.kbps ?: 0.0 },
            { it.sizeBytes ?: 0L },
        ),
    )

    formats.forEachIndexed { index, format ->
        if (!format.isVideo) return@forEachIndexed
        val mp4 = isMp4Video(format) && !isWebmVideo(format)
        val webm = isWebmVideo(format) && !mp4
        val container = if (webm) "webm" else "mp4"
        val vRank = videoCodecRank(format.vcodec)
        val vSize = estimateFormatBytes(format, duration)
        val vKbps = format.kbps ?: 0.0
        val videoLabel = videoCodecLabel(format.vcodec)
        if (mode == VideoDownloadMode.VideoOnly) {
            val detail = listOfNotNull(container.uppercase(), videoLabel).joinToString(" · ")
            candidates += QualityCandidate(
                formats = listOf(format),
                container = container,
                side = format.side,
                fps = fpsClass(format.fps),
                codecRank = vRank,
                kbps = vKbps,
                sizeBytes = vSize,
                detail = detail,
                order = index,
            )
            return@forEachIndexed
        }
        // Video + audio
        if (format.isProgressive) {
            val audioLabel = downloaderAudioCodecLabel(format.acodec)
            val detail = listOfNotNull(container.uppercase(), videoLabel, audioLabel).joinToString(" · ")
            candidates += QualityCandidate(
                formats = listOf(format),
                container = container,
                side = format.side,
                fps = fpsClass(format.fps),
                codecRank = vRank,
                kbps = vKbps,
                sizeBytes = vSize,
                detail = detail,
                order = index,
            )
            return@forEachIndexed
        }
        val audio = when {
            mp4 -> bestAac
            webm -> bestOpus
            else -> null
        } ?: return@forEachIndexed
        val aSize = estimateFormatBytes(audio, duration)
        val aKbps = audio.abr ?: audio.kbps ?: 0.0
        val detail = listOfNotNull(
            container.uppercase(),
            videoLabel,
            downloaderAudioCodecLabel(audio.acodec),
        ).joinToString(" · ") + " · 2 bagian"
        candidates += QualityCandidate(
            formats = listOf(format, audio),
            container = container,
            side = format.side,
            fps = fpsClass(format.fps),
            codecRank = vRank,
            kbps = vKbps + aKbps,
            sizeBytes = if (vSize > 0L && aSize > 0L) vSize + aSize else 0L,
            detail = detail,
            order = index,
        )
    }

    // Format tanpa dimensi (mis. hasil scrape halaman publik) tetap ditawarkan bila tidak ada yang ber-side.
    val sized = candidates.filter { it.side > 0 }
    val offered = if (mode == VideoDownloadMode.AudioOnly || sized.isEmpty()) candidates else sized
    return offered
        .groupBy(::candidateKey)
        .map { (_, group) ->
            group.maxWith(
                compareBy<QualityCandidate>(
                    { it.codecRank },
                    { if (it.formats.size == 1) 1 else 0 },
                    { it.kbps },
                    { it.sizeBytes },
                    { -it.order },
                ),
            )
        }
        .sortedWith(compareByDescending<QualityCandidate> { resolutionRung(it.side) }.thenByDescending { it.fps })
        .map { candidate ->
            val rung = resolutionRung(candidate.side)
            val firstFormat = candidate.formats.first()
            val idList = candidate.formats.joinToString(",") { it.id }
            DownloaderQuality(
                key = "${mode.apiValue}:$idList",
                label = qualityLabel(rung, candidate.fps, audioOnly = false, abr = 0.0),
                detail = candidate.detail,
                sizeBytes = candidate.sizeBytes.takeIf { it > 0L },
                formatIds = candidate.formats.map { it.id },
                container = candidate.container,
                side = rung,
            )
        }
}

internal fun defaultDownloaderQualityIndex(options: List<DownloaderQuality>, mode: VideoDownloadMode): Int {
    if (options.isEmpty()) return -1
    if (mode == VideoDownloadMode.AudioOnly) return 0
    val fitting = options.indexOfFirst { it.side in 1..1080 }
    return if (fitting >= 0) fitting else 0
}

internal fun formatDownloaderDuration(seconds: Double): String {
    val total = seconds.roundToInt().coerceAtLeast(0)
    if (total <= 0) return ""
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val secs = total % 60
    return if (hours > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    else String.format(java.util.Locale.US, "%d:%02d", minutes, secs)
}
