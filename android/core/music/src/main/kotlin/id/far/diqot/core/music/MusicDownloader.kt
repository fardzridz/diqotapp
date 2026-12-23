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
        if (part.exists()) part.delete()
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

private fun httpFetchToFile(url: String, target: File, onProgress: (Long, Long) -> Unit) {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15_000
        readTimeout = 30_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
    }
    try {
        val code = connection.responseCode
        if (code !in 200..299) throw IOException("Server audio membalas HTTP $code.")
        val total = connection.contentLengthLong.takeIf { it > 0L } ?: 0L
        connection.inputStream.use { input ->
            target.outputStream().buffered().use { output ->
                val buffer = ByteArray(16 * 1024)
                var readTotal = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    readTotal += read
                    if (readTotal > MusicDefaults.MAX_DOWNLOAD_SIZE_BYTES) {
                        throw IOException("Berkas audio terlalu besar.")
                    }
                    output.write(buffer, 0, read)
                    onProgress(readTotal, total)
                }
            }
        }
    } finally {
        connection.disconnect()
    }
}
