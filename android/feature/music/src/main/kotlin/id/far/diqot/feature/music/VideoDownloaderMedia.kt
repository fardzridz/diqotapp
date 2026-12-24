package id.far.diqot.feature.music

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min

/**
 * Utilitas penyimpanan hasil Pengunduh Video:
 * - menggabungkan video-only + audio-only dengan `MediaExtractor`/`MediaMuxer` (tanpa FFmpeg,
 *   pendekatan yang sama dengan AbsentMotion), lalu
 * - mempublikasikan berkas ke galeri lewat MediaStore (`Movies/Diqot`, `Music/Diqot`).
 */
internal object VideoDownloaderMedia {
    private const val IO_BUFFER_BYTES = 256 * 1024
    private const val MAX_SAMPLE_BUFFER_BYTES = 64 * 1024 * 1024

    fun fileExtension(container: String, audioOnly: Boolean): Pair<String, String> {
        return when (container.lowercase()) {
            "webm", "weba" -> "webm" to if (audioOnly) "audio/webm" else "video/webm"
            "m4a" -> "m4a" to "audio/mp4"
            "mp3" -> "mp3" to "audio/mpeg"
            else -> if (audioOnly) "m4a" to "audio/mp4" else "mp4" to "video/mp4"
        }
    }

    fun displayName(suggestedName: String, extension: String): String {
        val clean = suggestedName.trim().ifBlank { "Video" }
        return if (clean.endsWith(".$extension", ignoreCase = true)) clean else "$clean.$extension"
    }

    /** Gabungkan berkas video dan audio menjadi satu berkas [output] (stream copy, tanpa re-encode). */
    fun remux(inputs: List<File>, output: File, webm: Boolean) {
        if (inputs.size < 2) throw IOException("Butuh dua berkas untuk digabung.")
        output.parentFile?.mkdirs()
        if (output.exists()) output.delete()
        val extractors = ArrayList<MediaExtractor>()
        var muxer: MediaMuxer? = null
        try {
            val muxerFormat = if (webm) MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            muxer = MediaMuxer(output.absolutePath, muxerFormat)
            val tracks = ArrayList<RemuxTrack>()
            var hasVideo = false
            var hasAudio = false
            var rotation = 0
            for (file in inputs) {
                if (!file.isFile || file.length() <= 0L) throw IOException("Berkas bagian unduhan tidak ditemukan.")
                val extractor = MediaExtractor().also { extractors += it }
                extractor.setDataSource(file.absolutePath)
                for (index in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(index)
                    val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                    val isVideo = mime.startsWith("video/")
                    val isAudio = mime.startsWith("audio/")
                    val wanted = (isVideo && !hasVideo) || (isAudio && !hasAudio)
                    if (!wanted) continue
                    if (isVideo) {
                        hasVideo = true
                        if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                            rotation = runCatching { format.getInteger(MediaFormat.KEY_ROTATION) }.getOrDefault(0)
                        }
                    } else {
                        hasAudio = true
                    }
                    extractor.selectTrack(index)
                    val maxInput = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        runCatching { format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) }.getOrDefault(0)
                    } else {
                        0
                    }
                    val capacity = max(
                        maxInput,
                        if (isVideo) 4 * 1024 * 1024 else 1024 * 1024,
                    ).coerceAtMost(MAX_SAMPLE_BUFFER_BYTES)
                    val target = muxer.addTrack(format)
                    tracks += RemuxTrack(
                        extractor = extractor,
                        index = index,
                        targetTrack = target,
                        buffer = ByteBuffer.allocateDirect(capacity),
                        audio = isAudio,
                    )
                }
            }
            if (!hasVideo && !hasAudio) throw IOException("Tidak ada trek media yang bisa digabung.")
            if (rotation != 0) {
                runCatching { muxer.setOrientationHint(rotation) }
            }
            muxer.start()
            val sources = extractors.filter { extractor -> tracks.any { it.extractor === extractor } }
            var shift = 0L
            for (source in sources) {
                val firstTime = runCatching { source.sampleTime }.getOrDefault(-1L)
                if (firstTime in Long.MIN_VALUE..0L) {
                    shift = max(shift, -firstTime)
                }
            }
            val info = MediaCodec.BufferInfo()
            while (true) {
                var next: MediaExtractor? = null
                var nextTime = Long.MAX_VALUE
                for (source in sources) {
                    if (source.sampleTrackIndex < 0) continue
                    val time = runCatching { source.sampleTime }.getOrDefault(-1L)
                    if (time < 0L) continue
                    if (time < nextTime) {
                        nextTime = time
                        next = source
                    }
                }
                val current = next ?: break
                val track = tracks.firstOrNull { it.extractor === current && it.index == current.sampleTrackIndex }
                val size = if (track == null) -1 else readSample(current, track)
                val time = (runCatching { current.sampleTime }.getOrDefault(0L) + shift).coerceAtLeast(0L)
                if (track != null && size >= 0 && !(track.audio && time <= track.lastTime)) {
                    val flags = runCatching { current.sampleFlags }.getOrDefault(0)
                    val bufferFlags = if (flags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    info.set(0, size, time, bufferFlags)
                    muxer.writeSampleData(track.targetTrack, track.buffer, info)
                    track.lastTime = time
                }
                runCatching { current.advance() }
            }
            runCatching { muxer.stop() }
        } catch (e: IOException) {
            throw e
        } catch (t: Throwable) {
            throw IOException("Gagal menggabungkan video dan audio: ${t.message ?: t.javaClass.simpleName}", t)
        } finally {
            runCatching { muxer?.release() }
            extractors.forEach { runCatching { it.release() } }
        }
        if (!output.isFile || output.length() <= 0L) {
            output.delete()
            throw IOException("Hasil penggabungan video kosong.")
        }
    }

    /** MIME trek audio pertama pada [source] (mis. `audio/mp4a-latm` atau `audio/opus`), null bila tidak ada. */
    fun audioMime(source: File): String? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(source.absolutePath)
            (0 until extractor.trackCount)
                .map { extractor.getTrackFormat(it) }
                .firstOrNull { it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
                ?.getString(MediaFormat.KEY_MIME)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    /** Ambil hanya trek audio dari [source] (mis. video progresif) ke [output] tanpa re-encode. */
    fun extractAudio(source: File, output: File, webm: Boolean) {
        if (!source.isFile || source.length() <= 0L) throw IOException("Berkas sumber tidak ditemukan.")
        output.parentFile?.mkdirs()
        if (output.exists()) output.delete()
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(source.absolutePath)
            var audioIndex = -1
            var audioFormat: MediaFormat? = null
            for (index in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(index)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioIndex = index
                    audioFormat = format
                    break
                }
            }
            val format = audioFormat ?: throw IOException("Tidak ada trek audio pada video ini.")
            extractor.selectTrack(audioIndex)
            muxer = MediaMuxer(
                output.absolutePath,
                if (webm) MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4,
            )
            val target = muxer.addTrack(format)
            muxer.start()
            val maxInput = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                runCatching { format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) }.getOrDefault(0)
            } else {
                0
            }
            val buffer = ByteBuffer.allocateDirect(max(maxInput, 1024 * 1024).coerceAtMost(MAX_SAMPLE_BUFFER_BYTES))
            val info = MediaCodec.BufferInfo()
            val firstTime = runCatching { extractor.sampleTime }.getOrDefault(0L)
            val shift = if (firstTime in Long.MIN_VALUE..0L) -firstTime else 0L
            while (true) {
                val time = runCatching { extractor.sampleTime }.getOrDefault(-1L)
                if (time < 0L) break
                var size = -1
                while (true) {
                    try {
                        size = extractor.readSampleData(buffer, 0)
                        break
                    } catch (e: IllegalArgumentException) {
                        if (buffer.capacity() >= MAX_SAMPLE_BUFFER_BYTES) throw e
                        // Buffer tidak bisa diganti referensi di sini; alokasikan ulang pada variabel lokal.
                        throw IOException("Sampel audio terlalu besar untuk diambil.", e)
                    }
                }
                if (size >= 0) {
                    val flags = runCatching { extractor.sampleFlags }.getOrDefault(0)
                    info.set(0, size, (time + shift).coerceAtLeast(0L), if (flags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                    muxer.writeSampleData(target, buffer, info)
                }
                if (!runCatching { extractor.advance() }.getOrDefault(false)) break
            }
            runCatching { muxer.stop() }
        } catch (e: IOException) {
            throw e
        } catch (t: Throwable) {
            throw IOException("Gagal mengambil audio dari video: ${t.message ?: t.javaClass.simpleName}", t)
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
        if (!output.isFile || output.length() <= 0L) {
            output.delete()
            throw IOException("Hasil audio kosong.")
        }
    }

    private fun readSample(extractor: MediaExtractor, track: RemuxTrack): Int {
        while (true) {
            try {
                return extractor.readSampleData(track.buffer, 0)
            } catch (e: IllegalArgumentException) {
                val capacity = track.buffer.capacity()
                if (capacity >= MAX_SAMPLE_BUFFER_BYTES) throw e
                track.buffer = ByteBuffer.allocateDirect(min(capacity * 2, MAX_SAMPLE_BUFFER_BYTES))
            }
        }
    }

    /** Salin berkas hasil ke galeri; fallback ke folder aplikasi pada Android 8–9. */
    fun publish(
        context: Context,
        source: File,
        displayName: String,
        mimeType: String,
        audioOnly: Boolean,
    ): SavedDownloadFile {
        if (!source.isFile || source.length() <= 0L) throw IOException("Berkas hasil tidak ditemukan.")
        val size = source.length()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relativePath = when {
                audioOnly || mimeType.startsWith("audio/") -> "${Environment.DIRECTORY_MUSIC}/Diqot"
                mimeType.startsWith("image/") -> "${Environment.DIRECTORY_PICTURES}/Diqot"
                else -> "${Environment.DIRECTORY_MOVIES}/Diqot"
            }
            val collection = when {
                audioOnly || mimeType.startsWith("audio/") -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                mimeType.startsWith("image/") -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                else -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri: Uri = runCatching { resolver.insert(collection, values) }.getOrNull()
                ?: throw IOException("Tidak bisa membuat berkas di galeri.")
            try {
                resolver.openOutputStream(uri)?.use { output ->
                    source.inputStream().buffered(IO_BUFFER_BYTES).use { input -> input.copyTo(output, IO_BUFFER_BYTES) }
                } ?: throw IOException("Output galeri tidak tersedia.")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return SavedDownloadFile(
                    displayName = displayName,
                    location = relativePath,
                    mimeType = mimeType,
                    sizeBytes = size,
                )
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                if (t is IOException) throw t
                throw IOException("Gagal menyimpan ke galeri: ${t.message ?: t.javaClass.simpleName}", t)
            }
        }
        val baseDir = if (audioOnly || mimeType.startsWith("audio/")) {
            Environment.DIRECTORY_MUSIC
        } else {
            Environment.DIRECTORY_MOVIES
        }
        val dir = File(context.getExternalFilesDir(baseDir) ?: File(context.filesDir, "media"), "Diqot").apply { mkdirs() }
        var target = File(dir, displayName)
        if (target.exists()) {
            val dot = displayName.lastIndexOf('.')
            val stem = if (dot > 0) displayName.substring(0, dot) else displayName
            val ext = if (dot > 0) displayName.substring(dot) else ""
            var index = 2
            while (target.exists()) {
                target = File(dir, "$stem ($index)$ext")
                index++
            }
        }
        source.inputStream().buffered(IO_BUFFER_BYTES).use { input ->
            target.outputStream().buffered(IO_BUFFER_BYTES).use { output -> input.copyTo(output, IO_BUFFER_BYTES) }
        }
        return SavedDownloadFile(
            displayName = target.name,
            location = target.parentFile?.absolutePath ?: dir.absolutePath,
            mimeType = mimeType,
            sizeBytes = target.length(),
        )
    }
}

private class RemuxTrack(
    val extractor: MediaExtractor,
    val index: Int,
    val targetTrack: Int,
    var buffer: ByteBuffer,
    val audio: Boolean,
) {
    var lastTime: Long = Long.MIN_VALUE
}
