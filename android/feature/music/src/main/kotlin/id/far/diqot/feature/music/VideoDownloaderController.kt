package id.far.diqot.feature.music

import android.content.Context
import id.far.diqot.core.music.MusicSettings
import id.far.diqot.core.music.downloadAllowed
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import id.far.diqot.core.nativebridge.DownloaderNativeBridge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

internal sealed interface DownloaderAddonState {
    data object Checking : DownloaderAddonState
    data object Unsupported : DownloaderAddonState
    data object NotInstalled : DownloaderAddonState
    data class Downloading(val bytesRead: Long = 0L, val totalBytes: Long = 0L) : DownloaderAddonState {
        val fraction: Float?
            get() = if (totalBytes > 0L) (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }
    data class Ready(val version: String) : DownloaderAddonState
    data class Error(val message: String) : DownloaderAddonState
}

internal sealed interface DownloaderProbeState {
    data object Idle : DownloaderProbeState
    data object Checking : DownloaderProbeState
    data class Ready(val info: DownloaderLinkInfo) : DownloaderProbeState
    data class Failed(val message: String) : DownloaderProbeState
}

internal sealed interface DownloaderDownloadState {
    data object Idle : DownloaderDownloadState
    data class Running(
        val done: Long,
        val total: Long,
        val percent: Int?,
        val finalizing: Boolean = false,
    ) : DownloaderDownloadState
    data class Done(val files: List<SavedDownloadFile>) : DownloaderDownloadState
    data class Error(val message: String) : DownloaderDownloadState
    data class Cancelled(val message: String = "Unduhan dibatalkan.") : DownloaderDownloadState
}

/**
 * State + aksi Pengunduh Video yang hidup di level aplikasi (melewati perpindahan tab Alhan)
 * agar unduhan dan hasilnya tidak hilang saat pengguna berpindah tab.
 */
@Stable
class VideoDownloaderController(context: Context) {
    private companion object {
        /**
         * Scope proses-level agar unduhan tetap berjalan & tersimpan saat activity ditutup
         * (didukung foreground service), sama seperti DownloadRun di AbsentMotion.
         */
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }

    private val appContext = context.applicationContext
    private val scope = appScope
    private val addonManager = VideoDownloaderAddonManager(appContext)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var manifest: DownloaderAddonManifest? = null
    private var artifact: DownloaderAddonArtifact? = null
    private var addonPath: String? = null
    private var addonJob: Job? = null
    private var probeJob: Job? = null
    private var downloadJob: Job? = null
    private var started = false
    internal var preferences = MusicSettings()

    internal var addonState by mutableStateOf<DownloaderAddonState>(DownloaderAddonState.Checking)
        private set
    internal var addonSizeBytes by mutableStateOf<Long?>(null)
        private set
    internal var linkText by mutableStateOf("")
        private set
    internal var probeState by mutableStateOf<DownloaderProbeState>(DownloaderProbeState.Idle)
        private set
    internal var mode by mutableStateOf(VideoDownloadMode.Both)
        private set
    internal var qualities by mutableStateOf<List<DownloaderQuality>>(emptyList())
        private set
    internal var selectedQualityKey by mutableStateOf<String?>(null)
        private set
    internal var downloadState by mutableStateOf<DownloaderDownloadState>(DownloaderDownloadState.Idle)
        private set
    internal var cancelRequested by mutableStateOf(false)
        private set
    internal var notice by mutableStateOf<String?>(null)
        private set

    internal fun start() {
        if (started) return
        started = true
        refreshAddon()
    }

    internal fun refreshAddon() {
        addonJob?.cancel()
        addonJob = scope.launch {
            addonState = DownloaderAddonState.Checking
            val installed = withContext(Dispatchers.IO) { addonManager.installedAddon() }
            if (installed != null) {
                addonPath = installed.file.absolutePath
                addonSizeBytes = installed.file.length()
                addonState = DownloaderAddonState.Ready(installed.version)
                if (findSupportedDownloaderLink(linkText) != null) retryProbe()
                // Setara AbsentMotion: cek update add-on maksimal 1×/24 jam di latar; swap saat start berikutnya.
                launch(Dispatchers.IO) {
                    runCatching { addonManager.updateIfDue(installed) }
                }
                return@launch
            }
            addonPath = null
            val fetched = runCatching { addonManager.fetchManifest() }
            fetched.onSuccess { loaded ->
                manifest = loaded
                val selected = addonManager.selectArtifact(loaded)
                artifact = selected
                if (selected == null) {
                    addonState = DownloaderAddonState.Unsupported
                } else {
                    addonSizeBytes = selected.sizeBytes
                    addonState = DownloaderAddonState.NotInstalled
                }
            }.onFailure { error ->
                addonState = DownloaderAddonState.Error(friendlyMessage(error, "Gagal memuat manifest add-on."))
            }
        }
    }

    internal fun installAddon() {
        if (addonJob?.isActive == true) return
        addonJob = scope.launch {
            addonState = DownloaderAddonState.Downloading(0L, addonSizeBytes ?: VideoDownloaderDefaults.FALLBACK_ADDON_BYTES)
            try {
                val loadedManifest = manifest ?: withContext(Dispatchers.IO) { addonManager.fetchManifest() }.also { manifest = it }
                val selected = artifact ?: addonManager.selectArtifact(loadedManifest)?.also { artifact = it }
                    ?: run {
                        addonState = DownloaderAddonState.Unsupported
                        return@launch
                    }
                addonSizeBytes = selected.sizeBytes
                var lastProgressPost = 0L
                val installed = withContext(Dispatchers.IO) {
                    addonManager.install(loadedManifest, selected) { read, total ->
                        val now = System.currentTimeMillis()
                        if (now - lastProgressPost >= 80L || read >= total) {
                            lastProgressPost = now
                            mainHandler.post {
                                if (addonState is DownloaderAddonState.Downloading) {
                                    addonState = DownloaderAddonState.Downloading(read, total)
                                }
                            }
                        }
                    }
                }
                addonPath = installed.file.absolutePath
                manifest = loadedManifest
                artifact = selected
                addonState = DownloaderAddonState.Ready(installed.version)
                if (findSupportedDownloaderLink(linkText) != null) retryProbe()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                addonState = DownloaderAddonState.Error(friendlyMessage(e, "Gagal memasang add-on."))
            }
        }
    }

    internal fun retryAddonAction() {
        val state = addonState
        if (state is DownloaderAddonState.Error && manifest != null && artifact != null) {
            installAddon()
        } else if (state is DownloaderAddonState.Error) {
            refreshAddon()
        }
    }

    internal fun removeAddon() {
        addonJob?.cancel()
        if (downloadState is DownloaderDownloadState.Running) {
            DownloaderNativeBridge.cancel()
        }
        downloadJob?.cancel()
        probeJob?.cancel()
        addonPath = null
        addonManager.remove()
        probeState = DownloaderProbeState.Idle
        qualities = emptyList()
        selectedQualityKey = null
        downloadState = DownloaderDownloadState.Idle
        cancelRequested = false
        addonState = DownloaderAddonState.NotInstalled
        if (artifact == null) refreshAddon()
        notice = "Add-on dihapus."
    }

    internal fun dismissNotice() {
        notice = null
    }

    internal fun showNotice(message: String) {
        notice = message
    }

    internal fun onLinkTextChange(value: String) {
        val trimmedValue = value.take(2048)
        if (trimmedValue == linkText || downloadState is DownloaderDownloadState.Running) return
        linkText = trimmedValue
        mode = VideoDownloadMode.Both
        probeJob?.cancel()
        probeState = DownloaderProbeState.Idle
        qualities = emptyList()
        selectedQualityKey = null
        downloadState = DownloaderDownloadState.Idle
        cancelRequested = false
        notice = null
        val link = findSupportedDownloaderLink(trimmedValue)
        if (link == null) {
            if (trimmedValue.isNotBlank() && trimmedValue.contains("http", ignoreCase = true)) {
                probeState = DownloaderProbeState.Failed("Tautan belum didukung. Ketuk ikon info untuk melihat daftar situs.")
            }
            return
        }
        if (addonState !is DownloaderAddonState.Ready) return
        probeJob = scope.launch {
            delay(500)
            probeLink(link)
        }
    }

    internal fun clearLink() {
        onLinkTextChange("")
    }

    internal fun retryProbe() {
        val link = findSupportedDownloaderLink(linkText)
        if (link == null) {
            probeState = DownloaderProbeState.Failed("Tempel link video yang valid terlebih dahulu.")
            return
        }
        if (addonState !is DownloaderAddonState.Ready) return
        probeJob?.cancel()
        probeJob = scope.launch { probeLink(link) }
    }

    private suspend fun probeLink(url: String) {
        val path = addonPath ?: return
        probeState = DownloaderProbeState.Checking
        val response = withContext(Dispatchers.IO) {
            runCatching { DownloaderNativeBridge.probe(path, url) }.mapCatching {
                parseDownloaderProbeResponse(it).getOrThrow()
            }
        }
        if (findSupportedDownloaderLink(linkText) != url) return
        response
            .onSuccess { info ->
                probeState = DownloaderProbeState.Ready(info)
                recomputeQualities(info)
            }
            .onFailure { error ->
                probeState = DownloaderProbeState.Failed(error.message ?: "Gagal membaca link.")
            }
    }

    private fun recomputeQualities(info: DownloaderLinkInfo) {
        val options = downloaderQualities(info, mode, VideoDownloaderCapabilities.av1Hardware)
        qualities = options
        val defaultIndex = defaultDownloaderQualityIndex(options, mode, preferences.videoResolution)
        selectedQualityKey = options.getOrNull(defaultIndex)?.key
    }

    internal fun setMode(next: VideoDownloadMode) {
        if (next == mode) return
        mode = next
        val ready = probeState as? DownloaderProbeState.Ready
        if (ready != null) {
            recomputeQualities(ready.info)
        } else {
            qualities = emptyList()
            selectedQualityKey = null
        }
    }

    internal fun selectQuality(key: String) {
        if (qualities.any { it.key == key }) selectedQualityKey = key
    }

    internal fun startDownload() {
        if (downloadJob?.isActive == true) return
        if (!appContext.downloadAllowed(preferences.wifiOnlyDownload)) {
            notice = if (preferences.wifiOnlyDownload) "Hubungkan ke Wi-Fi untuk mengunduh." else "Periksa koneksi internet."
            return
        }
        val path = addonPath
        val info = (probeState as? DownloaderProbeState.Ready)?.info
        val quality = qualities.firstOrNull { it.key == selectedQualityKey }
        if (path == null) {
            notice = "Pasang add-on terlebih dahulu."
            return
        }
        if (info == null || (!info.picturesOnly && quality == null)) {
            notice = "Cek link dan pilih kualitas terlebih dahulu."
            return
        }
        val requestUrl = info.url.takeIf { it.isNotBlank() }
            ?: findSupportedDownloaderLink(linkText)
            ?: linkText.trim()
        val requestMode = mode
        val apiMode = if (info.picturesOnly) "picture" else requestMode.apiValue
        val formatIds = if (info.picturesOnly) emptyList() else quality?.formatIds.orEmpty()
        downloadJob = scope.launch {
            cancelRequested = false
            downloadState = DownloaderDownloadState.Running(0L, 0L, null)
            val workDir = File(appContext.filesDir, VideoDownloaderDefaults.WORK_DIR)
            val requestJson = JSONObject().apply {
                put("url", requestUrl)
                put("mode", apiMode)
                put("formatIds", JSONArray(formatIds))
            }.toString()
            val startRaw = withContext(Dispatchers.IO) {
                runCatching {
                    workDir.deleteRecursively()
                    workDir.mkdirs()
                    DownloaderNativeBridge.start(path, requestJson, workDir.absolutePath)
                }.getOrElse { error ->
                    JSONObject().put("ok", false).put("error", error.message ?: "Gagal memulai unduhan.").toString()
                }
            }
            val startJson = runCatching { JSONObject(startRaw) }.getOrNull()
            if (startJson == null || !startJson.optBoolean("ok", false)) {
                VideoDownloadRun.cancelHandler = null
                downloadState = DownloaderDownloadState.Error(
                    startJson?.optString("error").orEmpty().ifBlank { "Gagal memulai unduhan." },
                )
                return@launch
            }
            VideoDownloadRun.cancelHandler = { cancelDownload() }
            VideoDownloadRun.begin(appContext, info.title)
            while (true) {
                delay(140)
                val raw = withContext(Dispatchers.IO) {
                    runCatching { DownloaderNativeBridge.progress() }.getOrNull()
                } ?: continue
                val progress = runCatching { JSONObject(raw) }.getOrNull() ?: continue
                val done = progress.optLong("done", 0L)
                val total = progress.optLong("total", 0L)
                when (progress.optString("state")) {
                    "running" -> {
                        val fraction = if (total > 0L) {
                            (done.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
                        } else {
                            -1f
                        }
                        VideoDownloadRun.update(fraction)
                        val percent = if (total > 0L) {
                            ((done.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
                        } else {
                            null
                        }
                        downloadState = DownloaderDownloadState.Running(done, total, percent)
                    }

                    "done" -> {
                        VideoDownloadRun.update(1f)
                        downloadState = DownloaderDownloadState.Running(done, total, 100, finalizing = true)
                        val resultObject = progress.optJSONObject("result")
                        val saved = finalizeDownload(resultObject, requestMode)
                        val outcome = saved.fold(
                            onSuccess = { files -> DownloaderDownloadState.Done(files) },
                            onFailure = {
                                DownloaderDownloadState.Error("Unduhan tidak bisa disimpan. Coba kualitas lain.")
                            },
                        )
                        VideoDownloadRun.cancelHandler = null
                        VideoDownloadRun.end(
                            success = outcome is DownloaderDownloadState.Done,
                            error = (outcome as? DownloaderDownloadState.Error)?.message,
                        )
                        downloadState = outcome
                        withContext(Dispatchers.IO) { workDir.deleteRecursively() }
                        return@launch
                    }

                    "cancelled" -> {
                        VideoDownloadRun.cancelHandler = null
                        VideoDownloadRun.end(success = false, error = "Unduhan dibatalkan.")
                        downloadState = DownloaderDownloadState.Cancelled()
                        withContext(Dispatchers.IO) { workDir.deleteRecursively() }
                        return@launch
                    }

                    "error" -> {
                        val message = progress.optString("error").ifBlank { "Unduhan gagal." }
                        VideoDownloadRun.cancelHandler = null
                        VideoDownloadRun.end(success = false, error = message)
                        downloadState = DownloaderDownloadState.Error(message)
                        withContext(Dispatchers.IO) { workDir.deleteRecursively() }
                        return@launch
                    }
                }
            }
        }
    }

    private suspend fun finalizeDownload(resultObject: JSONObject?, modeUsed: VideoDownloadMode): Result<List<SavedDownloadFile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val result = parseDownloaderResult(resultObject).getOrElse { throw IOException(it.message ?: "Hasil unduhan tidak valid.") }
                val workDir = File(appContext.filesDir, VideoDownloaderDefaults.WORK_DIR)
                val saved = ArrayList<SavedDownloadFile>()
                // Postingan foto: simpan semua foto ke Pictures/Diqot dan segarkan tanggal EXIF (setara AbsentMotion).
                if (result.mode == "picture" || result.parts.all { it.kind == "picture" }) {
                    result.parts.forEachIndexed { index, part ->
                        val source = File(part.path)
                        if (!source.isFile || source.length() <= 0L) throw IOException("Berkas foto hasil unduhan tidak ditemukan.")
                        val head = ByteArray(16)
                        val read = source.inputStream().use { it.read(head) }
                        val (mime, extension) = VideoDownloaderMedia.pictureType(if (read > 0) head.copyOf(read) else ByteArray(0))
                        val base = result.suggestedName.ifBlank { "Foto" }
                        val name = VideoDownloaderMedia.displayName(if (result.parts.size > 1) "$base ${index + 1}" else base, extension)
                        VideoDownloaderMedia.freshDates(source)
                        saved += VideoDownloaderMedia.publish(appContext, source, name, mime, audioOnly = false)
                    }
                    return@runCatching saved.toList()
                }
                val audioMode = modeUsed == VideoDownloadMode.AudioOnly ||
                    result.mode == "audio" ||
                    (result.parts.size == 1 && result.parts.first().kind == "audio")
                if (result.needsMerge && result.parts.size >= 2) {
                    val videoPart = result.parts.firstOrNull { it.kind == "video" }
                        ?: throw IOException("Bagian video tidak ditemukan.")
                    val audioPart = result.parts.firstOrNull { it.kind == "audio" }
                        ?: throw IOException("Bagian audio tidak ditemukan.")
                    val (extension, mime) = VideoDownloaderMedia.fileExtension(result.container, audioOnly = false)
                    val merged = File(workDir, "merged.$extension")
                    VideoDownloaderMedia.remux(
                        inputs = listOf(File(videoPart.path), File(audioPart.path)),
                        output = merged,
                        webm = extension == "webm",
                    )
                    val name = VideoDownloaderMedia.displayName(result.suggestedName, extension)
                    saved += VideoDownloaderMedia.publish(appContext, merged, name, mime, audioOnly = false)
                } else {
                    for (part in result.parts) {
                        val source = File(part.path)
                        if (!source.isFile || source.length() <= 0L) throw IOException("Berkas hasil unduhan tidak ditemukan.")
                        val partAudio = part.kind == "audio" || audioMode
                        if (partAudio) {
                            // Setara saveAudio AbsentMotion: AAC disalin apa adanya, non-AAC (Opus/Vorbis/MP3)
                            // di-encode ulang ke AAC 192 kbps; fallback ambil audio dari video progresif.
                            val audioMime = VideoDownloaderMedia.audioMime(source)
                                ?: throw IOException("Tidak ada audio pada video ini.")
                            val isAac = audioMime.startsWith("audio/mp4a") || audioMime.startsWith("audio/aac")
                            val name = VideoDownloaderMedia.displayName(result.suggestedName, "m4a")
                            if (isAac && part.kind == "audio" && part.container.equals("m4a", ignoreCase = true)) {
                                saved += VideoDownloaderMedia.publish(appContext, source, name, "audio/mp4", audioOnly = true)
                                continue
                            }
                            val output = File(workDir, "audio-${source.nameWithoutExtension}.m4a")
                            if (isAac) {
                                VideoDownloaderMedia.extractAudio(source, output, webm = false)
                            } else {
                                VideoDownloaderMedia.encodeToAac(source, output, bitrateKbps = 192)
                            }
                            saved += VideoDownloaderMedia.publish(appContext, output, name, "audio/mp4", audioOnly = true)
                        } else {
                            val container = result.container.ifBlank { part.container }
                            val (extension, mime) = VideoDownloaderMedia.fileExtension(container, partAudio)
                            val name = VideoDownloaderMedia.displayName(result.suggestedName, extension)
                            // Sejumlah situs hanya menawarkan video progresif dengan audio bawaan.
                            val media = if (modeUsed == VideoDownloadMode.VideoOnly && VideoDownloaderMedia.audioMime(source) != null) {
                                File(workDir, "silent-${source.nameWithoutExtension}.$extension").also {
                                    VideoDownloaderMedia.remux(listOf(source), it, webm = extension == "webm", videoOnly = true)
                                }
                            } else source
                            saved += VideoDownloaderMedia.publish(
                                context = appContext,
                                source = media,
                                displayName = name,
                                mimeType = mime.ifBlank { part.mimeType },
                                audioOnly = partAudio,
                            )
                        }
                    }
                }
                saved.toList()
            }
        }

    internal fun cancelDownload() {
        if (downloadState !is DownloaderDownloadState.Running) return
        cancelRequested = true
        scope.launch(Dispatchers.IO) { DownloaderNativeBridge.cancel() }
    }

    internal fun clearDownloadState() {
        if (downloadState !is DownloaderDownloadState.Running) {
            downloadState = DownloaderDownloadState.Idle
            cancelRequested = false
        }
    }

    fun close() {
        // Scope sengaja proses-level agar unduhan latar lewat foreground service tidak ikut batal.
    }

    private fun friendlyMessage(error: Throwable, fallback: String): String {
        val raw = error.message?.trim().orEmpty()
        if (raw.isBlank()) return fallback
        val lower = raw.lowercase()
        return when {
            "tidak bisa dimuat" in lower || "tidak bisa dijalankan" in lower || "tidak didukung" in lower ->
                "Add-on tidak bisa dijalankan. Hapus lalu unduh lagi."
            "http" in lower || "manifest" in lower || "checksum" in lower || "ukuran" in lower ||
                "failed to connect" in lower || "timeout" in lower || "unable to resolve" in lower ||
                "network" in lower || "ssl" in lower || "connection" in lower ||
                "unexpected end" in lower || "eof" in lower || "terputus" in lower ->
                "Add-on tidak bisa diunduh. Periksa koneksi lalu coba lagi."
            else -> raw
        }
    }
}
