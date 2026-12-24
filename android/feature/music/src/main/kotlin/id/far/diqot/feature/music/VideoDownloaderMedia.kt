package id.far.diqot.feature.music

import android.content.ContentValues
import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    fun remux(inputs: List<File>, output: File, webm: Boolean, videoOnly: Boolean = false) {
        if (inputs.isEmpty() || (!videoOnly && inputs.size < 2)) throw IOException("Butuh dua berkas untuk digabung.")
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
                    val wanted = (isVideo && !hasVideo) || (!videoOnly && isAudio && !hasAudio)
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

    /**
     * Konversi trek audio non-AAC (mis. Opus/Vorbis WebM atau MP3) menjadi AAC `.m4a` 192 kbps,
     * setara `encodeSound` AbsentMotion. Pipeline: MediaExtractor → decoder → PCM sementara →
     * encoder AAC → MediaMuxer (tanpa FFmpeg).
     */
    fun encodeToAac(source: File, output: File, bitrateKbps: Int = 192, active: () -> Unit = {}) {
        if (!source.isFile || source.length() <= 0L) throw IOException("Berkas sumber tidak ditemukan.")
        output.parentFile?.mkdirs()
        if (output.exists()) output.delete()
        val pcm = File.createTempFile("pcm-", ".raw", output.parentFile ?: source.parentFile)
        try {
            val (sampleRate, channels) = decodeToPcm(source, pcm, active)
            encodePcmToAac(pcm, sampleRate, channels, bitrateKbps, output, active)
        } catch (e: IOException) {
            output.delete()
            throw e
        } catch (t: Throwable) {
            output.delete()
            throw IOException("Gagal mengonversi audio ke AAC: ${t.message ?: t.javaClass.simpleName}", t)
        } finally {
            pcm.delete()
        }
        if (!output.isFile || output.length() <= 0L) {
            output.delete()
            throw IOException("Hasil audio AAC kosong.")
        }
    }

    /** Decode trek audio pertama [source] menjadi PCM 16-bit little-endian di [pcm]; kembalikan (sampleRate, channels). */
    private fun decodeToPcm(source: File, pcm: File, active: () -> Unit): Pair<Int, Int> {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        try {
            extractor.setDataSource(source.absolutePath)
            var trackIndex = -1
            var inputFormat: MediaFormat? = null
            for (index in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(index)
                if (format.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                    trackIndex = index
                    inputFormat = format
                    break
                }
            }
            val format = inputFormat ?: throw IOException("Tidak ada trek audio pada berkas ini.")
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            extractor.selectTrack(trackIndex)
            runCatching { format.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT) }
            val codec = MediaCodec.createDecoderByType(mime)
            decoder = codec
            codec.configure(format, null, null, 0)
            codec.start()
            var outputFormat: MediaFormat? = null
            var outputEncoding = AudioFormat.ENCODING_PCM_16BIT
            var inputDone = false
            var outputDone = false
            val info = MediaCodec.BufferInfo()
            FileOutputStream(pcm).buffered(IO_BUFFER_BYTES).use { out ->
                while (!outputDone) {
                    active()
                    if (!inputDone) {
                        val inIndex = codec.dequeueInputBuffer(10_000L)
                        if (inIndex >= 0) {
                            val inBuf = codec.getInputBuffer(inIndex)
                            if (inBuf == null) {
                                codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                if (sampleSize < 0) {
                                    codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    val time = extractor.sampleTime.let { if (it < 0L) 0L else it }
                                    codec.queueInputBuffer(inIndex, 0, sampleSize, time, 0)
                                    if (!extractor.advance()) {
                                        // Sampel terakhir; EOS dikirim pada putaran berikutnya.
                                    }
                                }
                            }
                        }
                    }
                    when (val outIndex = codec.dequeueOutputBuffer(info, 10_000L)) {
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            outputFormat = codec.outputFormat
                            if (outputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                                outputEncoding = runCatching { outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING) }
                                    .getOrDefault(AudioFormat.ENCODING_PCM_16BIT)
                            }
                        }
                        in 0..Int.MAX_VALUE -> {
                            val outBuf = codec.getOutputBuffer(outIndex)
                            if (outBuf != null && info.size > 0) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val chunk = ByteArray(info.size)
                                outBuf.get(chunk)
                                if (outputEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                                    out.write(floatPcmTo16Bit(chunk))
                                } else {
                                    out.write(chunk)
                                }
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                        }
                    }
                }
            }
            val resolved = outputFormat ?: format
            val sampleRate = resolved.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = resolved.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            if (sampleRate <= 0 || channels !in 1..2) {
                throw IOException("Format audio tidak didukung untuk konversi AAC.")
            }
            return sampleRate to channels
        } catch (e: IOException) {
            throw e
        } catch (t: Throwable) {
            throw IOException("Gagal membaca audio sumber: ${t.message ?: t.javaClass.simpleName}", t)
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun floatPcmTo16Bit(bytes: ByteArray): ByteArray {
        val samples = bytes.size / 4
        val out = ByteArray(samples * 2)
        val buffer = ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        var o = 0
        repeat(samples) {
            val value = buffer.float.coerceIn(-1f, 1f)
            val pcm = (value * 32767f).toInt().coerceIn(-32768, 32767)
            out[o++] = (pcm and 0xFF).toByte()
            out[o++] = ((pcm shr 8) and 0xFF).toByte()
        }
        return out
    }

    /** Encode PCM 16-bit [pcm] menjadi AAC-LC [bitrateKbps] ke [output] (`.m4a`). */
    private fun encodePcmToAac(pcm: File, sampleRate: Int, channels: Int, bitrateKbps: Int, output: File, active: () -> Unit) {
        val frameBytes = channels * 2
        val mime = MediaFormat.MIMETYPE_AUDIO_AAC
        val format = MediaFormat.createAudioFormat(mime, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrateKbps * 1000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
        }
        val encoder = MediaCodec.createEncoderByType(mime)
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        var trackIndex = -1
        var framesQueued = 0L
        var inputDone = false
        var outputDone = false
        val info = MediaCodec.BufferInfo()
        val chunkBytes = frameBytes * 4096
        val chunk = ByteArray(chunkBytes)
        val input = FileInputStream(pcm)
        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            while (!outputDone) {
                active()
                if (!inputDone) {
                    val inIndex = encoder.dequeueInputBuffer(10_000L)
                    if (inIndex >= 0) {
                        val inBuf = encoder.getInputBuffer(inIndex)
                        var filled = 0
                        var eof = false
                        while (filled < chunkBytes) {
                            val read = input.read(chunk, filled, chunkBytes - filled)
                            if (read < 0) {
                                eof = true
                                break
                            }
                            if (read == 0) break
                            filled += read
                        }
                        val usable = filled - (filled % frameBytes)
                        val timeUs = framesQueued * 1_000_000L / sampleRate
                        if (inBuf == null || (eof && usable <= 0)) {
                            encoder.queueInputBuffer(inIndex, 0, 0, timeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else if (usable > 0) {
                            inBuf.clear()
                            inBuf.put(chunk, 0, usable)
                            encoder.queueInputBuffer(inIndex, 0, usable, timeUs, 0)
                            framesQueued += (usable / frameBytes).toLong()
                        } else {
                            encoder.queueInputBuffer(inIndex, 0, 0, timeUs, 0)
                        }
                    }
                }
                when (val outIndex = encoder.dequeueOutputBuffer(info, 10_000L)) {
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    in 0..Int.MAX_VALUE -> {
                        val outBuf = encoder.getOutputBuffer(outIndex)
                        var size = info.size
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) size = 0
                        if (outBuf != null && size > 0 && muxerStarted) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + size)
                            info.size = size
                            muxer.writeSampleData(trackIndex, outBuf, info)
                        }
                        encoder.releaseOutputBuffer(outIndex, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    }
                }
            }
            runCatching { encoder.stop() }
            if (muxerStarted) runCatching { muxer.stop() }
        } finally {
            runCatching { input.close() }
            runCatching { muxer.release() }
            runCatching { encoder.release() }
        }
    }

    private val DateTags = listOf(ExifInterface.TAG_DATETIME, ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_DATETIME_DIGITIZED)
    private val ZoneTags = listOf(
        ExifInterface.TAG_OFFSET_TIME, ExifInterface.TAG_OFFSET_TIME_ORIGINAL, ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME, ExifInterface.TAG_SUBSEC_TIME_ORIGINAL, ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
        ExifInterface.TAG_GPS_DATESTAMP, ExifInterface.TAG_GPS_TIMESTAMP,
    )

    /** Setara `freshDates` AbsentMotion: samakan tanggal EXIF foto agar tampil sebagai unduhan baru di galeri. */
    fun freshDates(file: File, now: Date = Date()) {
        try {
            val exif = ExifInterface(file)
            if (DateTags.none { exif.getAttribute(it) != null } && ZoneTags.none { exif.getAttribute(it) != null }) return
            val stamp = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(now)
            for (tag in DateTags) exif.setAttribute(tag, stamp)
            for (tag in ZoneTags) exif.setAttribute(tag, null)
            exif.saveAttributes()
        } catch (_: Throwable) {
            // Bukan gambar dengan EXIF yang bisa diubah (mis. WebP/AVIF): biarkan.
        }
    }

    /** Tipe gambar dari beberapa byte awal (setara `pictureType` AbsentMotion). */
    fun pictureType(head: ByteArray): Pair<String, String> {
        fun at(offset: Int, text: String): Boolean =
            head.size >= offset + text.length && text.indices.all { head[offset + it] == text[it].code.toByte() }
        return when {
            head.size >= 3 && head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte() -> "image/jpeg" to "jpg"
            at(1, "PNG") -> "image/png" to "png"
            at(0, "RIFF") && at(8, "WEBP") -> "image/webp" to "webp"
            at(0, "GIF8") -> "image/gif" to "gif"
            at(4, "ftypavif") -> "image/avif" to "avif"
            at(4, "ftyphei") || at(4, "ftypmif1") -> "image/heif" to "heic"
            else -> "image/jpeg" to "jpg"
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
                    uri = uri.toString(),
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
        val baseDir = when {
            audioOnly || mimeType.startsWith("audio/") -> Environment.DIRECTORY_MUSIC
            mimeType.startsWith("image/") -> Environment.DIRECTORY_PICTURES
            else -> Environment.DIRECTORY_MOVIES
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
            uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.musicfiles", target).toString(),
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
