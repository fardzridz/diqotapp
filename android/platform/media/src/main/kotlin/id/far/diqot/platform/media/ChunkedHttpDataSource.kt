package id.far.diqot.platform.media

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import java.io.IOException

/**
 * Sumber HTTP yang selalu meminta potongan `Range` berujung tetap (mis. 4 MiB).
 *
 * googlevideo membatasi request tanpa `Range` atau `Range: bytes=0-` (terbuka) ke ±32 KB/s,
 * jadi video 720p tidak akan pernah cukup cepat. Potongan berujung tetap dikirim dengan
 * kecepatan penuh; kelas ini menyambung potongan-potongan itu menjadi satu aliran mulus
 * untuk ExoPlayer.
 */
@UnstableApi
internal class ChunkedHttpDataSource(
    private val upstreamFactory: HttpDataSource.Factory,
    private val chunkBytes: Long = DEFAULT_CHUNK_BYTES,
    private val firstChunkBytes: Long = FIRST_CHUNK_BYTES,
) : BaseDataSource(true) {
    private var upstream: HttpDataSource? = null
    private var request: DataSpec? = null
    private var nextPosition = 0L
    private var remaining = C.LENGTH_UNSET.toLong()
    private var totalLength = C.LENGTH_UNSET.toLong()
    private var chunkRemaining = 0L
    private var chunksOpened = 0
    private var opened = false
    private var uri: Uri? = null
    private var headers: Map<String, List<String>> = emptyMap()
    private var responseCode = 0

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        closeUpstream()
        request = dataSpec
        nextPosition = dataSpec.position
        remaining = dataSpec.length
        totalLength = C.LENGTH_UNSET.toLong()
        chunkRemaining = 0L
        chunksOpened = 0
        uri = dataSpec.uri
        headers = emptyMap()
        responseCode = 0
        transferInitializing(dataSpec)
        opened = true
        try {
            if (!openNextChunk()) throw IOException("Sumber video kosong.")
        } catch (error: IOException) {
            opened = false
            request = null
            closeUpstreamQuietly()
            throw error
        }
        transferStarted(dataSpec)
        return when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            totalLength != C.LENGTH_UNSET.toLong() -> (totalLength - dataSpec.position).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    @Throws(IOException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (offset < 0 || length < 0 || offset + length > buffer.size) {
            throw IndexOutOfBoundsException()
        }
        if (length == 0) return 0
        if (!opened) return C.RESULT_END_OF_INPUT
        while (true) {
            if (chunkRemaining <= 0L && !openNextChunk()) return C.RESULT_END_OF_INPUT
            val source = upstream ?: return C.RESULT_END_OF_INPUT
            val read = source.read(buffer, offset, length)
            if (read < 0) {
                // Server berhenti sebelum potongan yang diminta penuh: lanjut bila masih ada sisa.
                if (totalLength != C.LENGTH_UNSET.toLong() && nextPosition < totalLength) {
                    closeUpstream()
                    chunkRemaining = 0L
                    continue
                }
                closeUpstream()
                chunkRemaining = 0L
                if (totalLength == C.LENGTH_UNSET.toLong()) totalLength = nextPosition
                remaining = 0L
                return C.RESULT_END_OF_INPUT
            }
            nextPosition += read
            chunkRemaining -= read
            if (remaining >= 0L) remaining = (remaining - read).coerceAtLeast(0L)
            bytesTransferred(read)
            return read
        }
    }

    override fun getUri(): Uri? = uri

    override fun getResponseHeaders(): Map<String, List<String>> = headers

    fun getResponseCode(): Int = responseCode

    @Throws(IOException::class)
    override fun close() {
        var failure: IOException? = null
        try {
            upstream?.close()
        } catch (error: IOException) {
            failure = error
        } finally {
            upstream = null
            chunkRemaining = 0L
            if (opened) {
                opened = false
                transferEnded()
            }
            request = null
        }
        if (failure != null) throw failure
    }

    @Throws(IOException::class)
    private fun openNextChunk(): Boolean {
        val base = request ?: return false
        if (remaining == 0L) return false
        if (totalLength != C.LENGTH_UNSET.toLong() && nextPosition >= totalLength) return false
        val cap = if (remaining >= 0L) remaining else Long.MAX_VALUE
        val wanted = minOf(if (chunksOpened == 0) firstChunkBytes else chunkBytes, cap)
        if (wanted <= 0L) return false

        closeUpstreamQuietly()
        val part = base.buildUpon().setPosition(nextPosition).setLength(wanted).build()
        val source = upstreamFactory.createDataSource()
        val length = try {
            source.open(part)
        } catch (error: IOException) {
            runCatching { source.close() }
            throw error
        }
        upstream = source
        uri = source.uri
        headers = source.responseHeaders
        responseCode = source.responseCode
        chunksOpened++
        val total = parseTotalLength(headers, responseCode)
        if (total != C.LENGTH_UNSET.toLong()) totalLength = total
        chunkRemaining = if (length != C.LENGTH_UNSET.toLong() && length > 0L) {
            minOf(length, wanted)
        } else {
            wanted
        }
        return true
    }

    private fun closeUpstream() {
        upstream?.close()
        upstream = null
    }

    private fun closeUpstreamQuietly() {
        val source = upstream ?: return
        upstream = null
        runCatching { source.close() }
    }

    private fun parseTotalLength(responseHeaders: Map<String, List<String>>, code: Int): Long {
        val range = responseHeaders.entries
            .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
            ?.value?.firstOrNull()
        val fromRange = range?.substringAfterLast('/', "")?.trim()?.toLongOrNull()
        if (fromRange != null && fromRange > 0L) return fromRange
        if (code == HTTP_OK) {
            val contentLength = responseHeaders.entries
                .firstOrNull { it.key.equals("Content-Length", ignoreCase = true) }
                ?.value?.firstOrNull()?.trim()?.toLongOrNull()
            if (contentLength != null && contentLength > 0L) return contentLength
        }
        return C.LENGTH_UNSET.toLong()
    }

    internal class Factory(
        private val upstreamFactory: HttpDataSource.Factory,
        private val chunkBytes: Long = DEFAULT_CHUNK_BYTES,
        private val firstChunkBytes: Long = FIRST_CHUNK_BYTES,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            ChunkedHttpDataSource(upstreamFactory, chunkBytes, firstChunkBytes)
    }

    private companion object {
        const val HTTP_OK = 200
        const val DEFAULT_CHUNK_BYTES = 4L * 1024 * 1024
        const val FIRST_CHUNK_BYTES = 512L * 1024
    }
}
