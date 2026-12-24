package id.far.diqot.feature.music

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import id.far.diqot.core.nativebridge.DownloaderNativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

internal data class InstalledDownloaderAddon(
    val file: File,
    val version: String,
    val abi: String,
)

/**
 * Pengelola add-on Rust Pengunduh Video: ambil manifest, unduh `.so` sesuai ABI perangkat,
 * verifikasi ukuran + SHA-256, simpan di `filesDir/downloader/`, dan hapus bila diminta.
 * Pola ini sama dengan add-on AbsentMotion, tetapi artefaknya library Rust murni.
 */
internal class VideoDownloaderAddonManager(private val context: Context) {
    private val prefs = context.getSharedPreferences(VideoDownloaderDefaults.PREFS_NAME, Context.MODE_PRIVATE)
    private val addonDir = File(context.filesDir, VideoDownloaderDefaults.ADDON_DIR)

    private val debuggable: Boolean
        get() = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    fun deviceAbis(): List<String> = Build.SUPPORTED_ABIS.orEmpty().toList()

    fun selectArtifact(manifest: DownloaderAddonManifest): DownloaderAddonArtifact? {
        val abis = deviceAbis()
        return abis.firstNotNullOfOrNull { manifest.artifacts[it] }
    }

    fun addonFile(artifact: DownloaderAddonArtifact): File =
        File(addonDir, "addon-${artifact.abi}.so")

    private fun activeFile(abi: String): File = File(addonDir, "addon-$abi.so")

    private fun checkLoadable(file: File): Boolean {
        if (!file.isFile || file.length() <= 0L) return false
        val check = runCatching { JSONObject(DownloaderNativeBridge.checkAddon(file.absolutePath)) }.getOrNull()
        return check?.optBoolean("ok", false) == true
    }

    /**
     * Swap add-on `.next` yang sudah diunduh update harian (setara `start()` AbsentMotion):
     * cadangkan versi lama ke `.prev`, pasang versi baru, dan rollback otomatis bila gagal dimuat.
     */
    private fun swapPendingAddon() {
        val pendingVersion = prefs.getString(KEY_PENDING_VERSION, null) ?: return
        val abi = prefs.getString(VideoDownloaderDefaults.KEY_ABI, null)
        if (abi.isNullOrBlank()) {
            prefs.edit().remove(KEY_PENDING_VERSION).apply()
            return
        }
        val active = activeFile(abi)
        val next = File(addonDir, "addon-$abi.so.next")
        val prev = File(addonDir, "addon-$abi.so.prev")
        if (!next.isFile) {
            prefs.edit().remove(KEY_PENDING_VERSION).apply()
            return
        }
        val oldVersion = prefs.getString(VideoDownloaderDefaults.KEY_VERSION, null) ?: "1.0.0"
        prev.delete()
        if (active.isFile && !active.renameTo(prev)) {
            next.delete()
            prefs.edit().remove(KEY_PENDING_VERSION).apply()
            return
        }
        val moved = next.renameTo(active)
        if (!moved) {
            if (prev.isFile && !active.exists()) prev.renameTo(active)
            next.delete()
            prefs.edit().remove(KEY_PENDING_VERSION).apply()
            return
        }
        prefs.edit()
            .putString(VideoDownloaderDefaults.KEY_VERSION, pendingVersion)
            .putString(KEY_PREVIOUS_VERSION, oldVersion)
            .remove(KEY_PENDING_VERSION)
            .apply()
        if (checkLoadable(active)) {
            prev.delete()
            prefs.edit().remove(KEY_PREVIOUS_VERSION).apply()
        } else {
            active.delete()
            if (prev.isFile) prev.renameTo(active)
            prefs.edit()
                .putString(VideoDownloaderDefaults.KEY_VERSION, oldVersion)
                .putString(KEY_BAD_VERSION, pendingVersion)
                .remove(KEY_PENDING_VERSION)
                .remove(KEY_PREVIOUS_VERSION)
                .apply()
        }
    }

    /** Cari add-on terpasang untuk ABI perangkat saat ini dan pastikan host Rust bisa memuatnya. */
    fun installedAddon(): InstalledDownloaderAddon? {
        swapPendingAddon()
        val abis = deviceAbis()
        val preferred = prefs.getString(VideoDownloaderDefaults.KEY_ABI, null)
        val candidates = buildList {
            if (!preferred.isNullOrBlank()) add(preferred)
            addAll(abis)
        }.distinct()
        for (abi in candidates) {
            val file = activeFile(abi)
            if (!checkLoadable(file)) continue
            val version = prefs.getString(VideoDownloaderDefaults.KEY_VERSION, null)
                ?.takeIf { prefs.getString(VideoDownloaderDefaults.KEY_ABI, null) == abi }
                ?: "1.0.0"
            return InstalledDownloaderAddon(file = file, version = version, abi = abi)
        }
        return null
    }

    /**
     * Cek update add-on maksimal 1×/24 jam (setara `updateIfDue` AbsentMotion): bila manifest
     * lebih baru, unduh ke `.next` + simpan versi pending; swap dilakukan saat start berikutnya.
     */
    suspend fun updateIfDue(installed: InstalledDownloaderAddon): Boolean = withContext(Dispatchers.IO) {
        if (!installed.file.isFile) return@withContext false
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(KEY_CHECKED_AT, 0L) in 0 until DAY_MS) return@withContext false
        val manifest = runCatching { fetchManifest() }.getOrNull() ?: return@withContext false
        prefs.edit().putLong(KEY_CHECKED_AT, now).apply()
        val selected = selectArtifact(manifest) ?: return@withContext false
        if (selected.abi != installed.abi) return@withContext false
        val currentVersion = prefs.getString(VideoDownloaderDefaults.KEY_VERSION, installed.version) ?: installed.version
        if (!isNewerAddonVersion(manifest.version, currentVersion)) return@withContext false
        if (manifest.version == prefs.getString(KEY_PENDING_VERSION, null)) return@withContext false
        if (manifest.version == prefs.getString(KEY_BAD_VERSION, null)) return@withContext false
        val next = File(addonDir, "addon-${selected.abi}.so.next")
        val part = File(addonDir, "${next.name}.part")
        try {
            downloadVerified(selected, part) { _, _ -> }
            next.delete()
            if (!part.renameTo(next)) {
                next.writeBytes(part.readBytes())
                part.delete()
            }
            prefs.edit().putString(KEY_PENDING_VERSION, manifest.version).apply()
            true
        } catch (e: Throwable) {
            part.delete()
            false
        }
    }

    /** Ambil manifest; bila build debug & manifest utama gagal, coba server add-on lokal emulator. */
    suspend fun fetchManifest(): DownloaderAddonManifest = withContext(Dispatchers.IO) {
        val primary = runCatching { fetchManifestUrl(VideoDownloaderDefaults.MANIFEST_URL, 10_000, 15_000) }
        primary.getOrNull()?.let { return@withContext it }
        val firstError = primary.exceptionOrNull()
        if (debuggable) {
            for (devUrl in VideoDownloaderDefaults.DEV_MANIFEST_URLS) {
                runCatching { fetchManifestUrl(devUrl, 2_000, 4_000) }
                    .onSuccess { return@withContext it }
            }
        }
        val detail = firstError?.message?.takeIf { it.isNotBlank() }
        throw IOException(detail ?: "Manifest add-on tidak bisa diunduh. Periksa koneksi internet.")
    }

    private fun fetchManifestUrl(url: String, connectTimeout: Int, readTimeout: Int): DownloaderAddonManifest {
        val bytes = fetchBytes(url, VideoDownloaderDefaults.MAX_MANIFEST_BYTES, connectTimeout, readTimeout) { _, _ -> }
        val text = String(bytes, Charsets.UTF_8)
        return parseDownloaderManifest(text, url)
    }

    /**
     * Unduh + verifikasi + pasang artefak add-on untuk perangkat ini.
     * Mengembalikan add-on terpasang yang sudah lolos `checkAddon`.
     */
    suspend fun install(
        manifest: DownloaderAddonManifest,
        artifact: DownloaderAddonArtifact,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
    ): InstalledDownloaderAddon = withContext(Dispatchers.IO) {
        if (!addonDir.isDirectory && !addonDir.mkdirs()) {
            throw IOException("Folder add-on tidak bisa dibuat.")
        }
        val target = addonFile(artifact)
        val part = File(addonDir, "${target.name}.part")
        val backup = File(addonDir, "${target.name}.prev")
        part.delete()
        try {
            downloadVerified(artifact, part, onProgress)
            // Hapus artefak ABI lain yang mungkin tersisa agar tidak membingungkan loader.
            addonDir.listFiles { file ->
                file.name.startsWith("addon-") &&
                    file.name.endsWith(".so") &&
                    file.name != target.name
            }?.forEach { it.delete() }
            backup.delete()
            val hadPrevious = target.isFile && target.renameTo(backup)
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                target.writeBytes(part.readBytes())
                part.delete()
            }
            if (!checkLoadable(target)) {
                target.delete()
                if (hadPrevious && backup.isFile) backup.renameTo(target)
                throw IOException("Add-on tidak bisa dimuat di perangkat ini.")
            }
            backup.delete()
            prefs.edit()
                .putString(VideoDownloaderDefaults.KEY_VERSION, manifest.version)
                .putString(VideoDownloaderDefaults.KEY_ABI, artifact.abi)
                .putLong(KEY_CHECKED_AT, System.currentTimeMillis())
                .remove(KEY_PENDING_VERSION)
                .remove(KEY_PREVIOUS_VERSION)
                .remove(KEY_BAD_VERSION)
                .apply()
            InstalledDownloaderAddon(file = target, version = manifest.version, abi = artifact.abi)
        } catch (e: Throwable) {
            part.delete()
            throw e
        }
    }

    /** Unduh artefak ke [target] dengan retry 2×, cek ukuran + SHA-256. */
    private fun downloadVerified(
        artifact: DownloaderAddonArtifact,
        target: File,
        onProgress: (Long, Long) -> Unit,
    ) {
        var bytes: ByteArray? = null
        var lastError: Throwable? = null
        for (attempt in 1..2) {
            if (attempt > 1) Thread.sleep(600)
            try {
                bytes = fetchBytes(artifact.url, VideoDownloaderDefaults.MAX_ADDON_BYTES.toInt(), 15_000, 60_000) { read, total ->
                    onProgress(read, total.takeIf { it > 0L } ?: artifact.sizeBytes)
                }
                break
            } catch (e: IOException) {
                lastError = e
            }
        }
        if (bytes == null) throw lastError ?: IOException("Unduhan add-on terputus. Coba lagi.")
        if (bytes.size.toLong() != artifact.sizeBytes) {
            throw IOException("Ukuran add-on tidak sesuai manifest.")
        }
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        if (!sha.equals(artifact.sha256, ignoreCase = true)) {
            throw IOException("Checksum add-on tidak cocok.")
        }
        target.writeBytes(bytes)
    }

    fun remove() {
        runCatching { addonDir.deleteRecursively() }
        prefs.edit().clear().apply()
    }

    fun storedBytes(): Long =
        addonDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    private companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000
        const val KEY_CHECKED_AT = "checkedAt"
        const val KEY_PENDING_VERSION = "pendingVersion"
        const val KEY_PREVIOUS_VERSION = "previousVersion"
        const val KEY_BAD_VERSION = "badVersion"

        fun isNewerAddonVersion(candidate: String, current: String): Boolean {
            fun parts(value: String): List<Int> = value.trim()
                .removePrefix("v")
                .split('.', '-', '+')
                .map { part -> part.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
            val a = parts(candidate)
            val b = parts(current)
            for (index in 0 until maxOf(a.size, b.size)) {
                val left = a.getOrElse(index) { 0 }
                val right = b.getOrElse(index) { 0 }
                if (left != right) return left > right
            }
            return false
        }
    }

    private fun fetchBytes(
        url: String,
        maxBytes: Int,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        onProgress: (Long, Long) -> Unit,
    ): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("Accept", "*/*")
            setRequestProperty("User-Agent", "Diqot")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Server membalas HTTP $code.")
            val total = connection.contentLengthLong
            if (total > maxBytes) throw IOException("Berkas terlalu besar.")
            connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(32 * 1024)
                var readTotal = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    readTotal += read
                    if (readTotal > maxBytes) throw IOException("Berkas terlalu besar.")
                    output.write(buffer, 0, read)
                    onProgress(readTotal, total)
                }
                return output.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }
}
