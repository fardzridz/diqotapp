package id.far.diqot.core.music

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pengunduh berkas audio ke penyimpanan aplikasi (`filesDir/music/audio`), tanpa izin
 * penyimpanan eksternal. Berkas ditulis ke `.part` lalu di-rename setelah lengkap.
 * Pembatalan coroutine dihentikan di sela potongan data berikutnya dan `.part` dihapus.
 */
class MusicDownloader(
    private val audioDir: File,
    private val fetchToFile: (url: String, target: File, onProgress: (Long, Long) -> Unit) -> Unit = ::httpFetchToFile,
) {
    fun audioFile(fileName: String): File = File(audioDir, safeName(fileName))

    fun exists(fileName: String): Boolean = audioFile(fileName).let { it.exists() && it.length() > 0L }

    fun delete(fileName: String): Boolean = runCatching { audioFile(fileName).delete() }.getOrDefault(false)

    suspend fun download(
        download: MusicDownload,
        url: String,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val job = coroutineContext[Job]
        try {
            Result.success(performDownload(download, url, job, onProgress))
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }

    private fun performDownload(
        download: MusicDownload,
        url: String,
        job: Job?,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
    ): File {
        if (url.isBlank()) throw IOException("Alamat audio tidak tersedia.")
        if (!audioDir.exists() && !audioDir.mkdirs()) throw IOException("Penyimpanan tidak dapat diakses.")
        val target = audioFile(download.fileName)
        val part = File(audioDir, "${target.name}.part")
        try {
            fetchToFile(url, part) { read, total ->
                job?.ensureActive()
                onProgress(read, total)
            }
            job?.ensureActive()
            val length = part.length()
            if (length <= 0L) throw IOException("Berkas audio kosong.")
            if (length > MusicDefaults.MAX_DOWNLOAD_SIZE_BYTES) {
                throw IOException("Berkas audio terlalu besar.")
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            return target
        } catch (error: Throwable) {
            part.delete()
            throw error
        }
    }

    private fun safeName(fileName: String): String =
        File(fileName).name.takeIf { it.isNotBlank() } ?: "track.m4a"
}

private const val DOWNLOAD_BUFFER_BYTES = 128 * 1024
private const val PROGRESS_MIN_BYTES = 256 * 1024
private const val PROGRESS_MIN_INTERVAL_MS = 150L

private fun httpFetchToFile(url: String, target: File, onProgress: (Long, Long) -> Unit) {
    // Sambung ulang dari `.part` bila ada; Range juga membuat googlevideo mengirim penuh
    // dengan kecepatan penuh (tanpa Range, server membatasi ±32 KB/s).
    val existing = if (target.exists()) target.length().coerceAtLeast(0L) else 0L
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15_000
        readTimeout = 60_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
        setRequestProperty("Accept-Encoding", "identity")
        setRequestProperty("Range", "bytes=$existing-")
    }
    try {
        val code = connection.responseCode
        if (code == HttpURLConnection.HTTP_NOT_FOUND || code == HttpURLConnection.HTTP_GONE) {
            throw IOException("Server audio membalas HTTP $code.")
        }
        if (code == 416 && existing > 0L) {
            val total = parseContentRangeTotal(connection.getHeaderField("Content-Range"))
            if (total != null && existing >= total) return
            throw IOException("Server audio membalas HTTP $code.")
        }
        if (code !in 200..299) throw IOException("Server audio membalas HTTP $code.")
        val append = code == HttpURLConnection.HTTP_PARTIAL && existing > 0L
        val headerTotal = parseContentRangeTotal(connection.getHeaderField("Content-Range"))
        val total = when {
            headerTotal != null && headerTotal > 0L -> headerTotal
            code == HttpURLConnection.HTTP_PARTIAL -> existing + connection.contentLengthLong.coerceAtLeast(0L)
            else -> connection.contentLengthLong.takeIf { it > 0L } ?: 0L
        }
        connection.inputStream.use { input ->
            java.io.FileOutputStream(target, append).buffered(DOWNLOAD_BUFFER_BYTES).use { output ->
                val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                var readTotal = if (append) existing else 0L
                var lastReportedBytes = readTotal
                var lastReportedAt = System.currentTimeMillis()
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    readTotal += read
                    if (readTotal > MusicDefaults.MAX_DOWNLOAD_SIZE_BYTES) {
                        throw IOException("Berkas audio terlalu besar.")
                    }
                    output.write(buffer, 0, read)
                    val now = System.currentTimeMillis()
                    if (readTotal - lastReportedBytes >= PROGRESS_MIN_BYTES ||
                        now - lastReportedAt >= PROGRESS_MIN_INTERVAL_MS
                    ) {
                        onProgress(readTotal, total)
                        lastReportedBytes = readTotal
                        lastReportedAt = now
                    }
                }
                onProgress(readTotal, total)
            }
        }
    } finally {
        connection.disconnect()
    }
}

private fun parseContentRangeTotal(header: String?): Long? {
    val value = header?.trim().orEmpty()
    if (value.isEmpty()) return null
    val slash = value.lastIndexOf('/')
    if (slash < 0 || slash == value.lastIndex) return null
    return value.substring(slash + 1).trim().toLongOrNull()
}
