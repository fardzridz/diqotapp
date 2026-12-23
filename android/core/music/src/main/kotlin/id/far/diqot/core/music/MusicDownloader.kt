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
private const val DOWNLOAD_CHUNK_BYTES = 4L * 1024 * 1024
private const val PROGRESS_MIN_BYTES = 256 * 1024
private const val PROGRESS_MIN_INTERVAL_MS = 150L

private fun httpFetchToFile(url: String, target: File, onProgress: (Long, Long) -> Unit) {
    // googlevideo membatasi request penuh / Range terbuka (bytes=0-) ke ±32 KB/s. Meminta
    // potongan Range tetap (4 MiB) membuat server mengirim dengan kecepatan penuh
    // (±4–5 MB/s) sekaligus mendukung resume dari `.part`.
    var existing = if (target.exists()) target.length().coerceAtLeast(0L) else 0L
    var total = 0L
    var lastReportedBytes = existing
    var lastReportedAt = System.currentTimeMillis()

    fun report(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (force ||
            existing - lastReportedBytes >= PROGRESS_MIN_BYTES ||
            now - lastReportedAt >= PROGRESS_MIN_INTERVAL_MS
        ) {
            lastReportedBytes = existing
            lastReportedAt = now
            onProgress(existing, total)
        }
    }

    while (true) {
        val start = existing
        val end = start + DOWNLOAD_CHUNK_BYTES - 1
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            setRequestProperty("Accept-Encoding", "identity")
            setRequestProperty("Range", "bytes=$start-$end")
        }
        try {
            val code = connection.responseCode
            if (code == 416) {
                val rangeTotal = parseContentRangeTotal(connection.getHeaderField("Content-Range"))
                if (rangeTotal != null && start >= rangeTotal) {
                    total = rangeTotal
                    break
                }
                throw IOException("Server audio membalas HTTP $code.")
            }
            if (code == HttpURLConnection.HTTP_NOT_FOUND || code == HttpURLConnection.HTTP_GONE) {
                throw IOException("Server audio membalas HTTP $code.")
            }
            if (code !in 200..299) throw IOException("Server audio membalas HTTP $code.")

            val headerTotal = parseContentRangeTotal(connection.getHeaderField("Content-Range"))
            if (headerTotal != null && headerTotal > 0L) total = headerTotal
            if (code == HttpURLConnection.HTTP_OK && start > 0L) {
                // Server mengabaikan Range: mulai ulang dari awal.
                existing = 0L
                lastReportedBytes = 0L
            }
            if (code == HttpURLConnection.HTTP_OK && total <= 0L) {
                total = connection.contentLengthLong.takeIf { it > 0L } ?: 0L
            }
            val append = code == HttpURLConnection.HTTP_PARTIAL && existing > 0L
            connection.inputStream.use { input ->
                java.io.FileOutputStream(target, append).buffered(DOWNLOAD_BUFFER_BYTES).use { output ->
                    val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        existing += read
                        if (existing > MusicDefaults.MAX_DOWNLOAD_SIZE_BYTES) {
                            throw IOException("Berkas audio terlalu besar.")
                        }
                        output.write(buffer, 0, read)
                        report()
                    }
                }
            }
            report(force = true)
            if (code == HttpURLConnection.HTTP_OK) {
                if (total <= 0L) total = existing
                break
            }
            val chunkBytes = existing - start
            if (total > 0L) {
                if (existing >= total) break
            } else if (chunkBytes < DOWNLOAD_CHUNK_BYTES) {
                total = existing
                break
            }
            if (chunkBytes <= 0L) {
                if (total > 0L && existing >= total) break
                throw IOException("Server audio tidak mengirim data.")
            }
        } finally {
            connection.disconnect()
        }
    }
    onProgress(existing, total)
}

private fun parseContentRangeTotal(header: String?): Long? {
    val value = header?.trim().orEmpty()
    if (value.isEmpty()) return null
    val slash = value.lastIndexOf('/')
    if (slash < 0 || slash == value.lastIndex) return null
    return value.substring(slash + 1).trim().toLongOrNull()
}
