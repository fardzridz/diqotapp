package id.far.diqot.platform.media

import android.content.Context
import id.far.diqot.core.music.audioTier
import id.far.diqot.core.music.deviceStream
import uniffi.diqot_core.musicDeviceKey
import uniffi.diqot_core.musicOnlineTrack
import android.net.Uri
import android.util.LruCache
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import id.far.diqot.core.music.MusicApiClient
import id.far.diqot.core.music.MusicDefaults
import id.far.diqot.core.music.MusicDownloader
import id.far.diqot.core.music.MusicModuleState
import id.far.diqot.core.music.MusicRepository
import id.far.diqot.core.music.isValidMusicVideoId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.atomic.AtomicLong

/** Format sumber yang dibuka oleh loader Media3, termasuk berkas lokal. */
data class MusicAudioInfo(
    val mimeType: String,
    val bitrate: Int,
    val sampleRate: Int,
    val channels: Int,
    val contentLength: Long,
    val local: Boolean = false,
)

// Satu kunci per entri Media3. Loader lama atau prefetch tidak dapat menimpa entri baru.
internal val musicAudioInfo = LruCache<String, MusicAudioInfo>(16)
private val nextItemId = AtomicLong()

/** URI stabil pada timeline. URL audio sementara hanya diminta ketika Media3 membuka item. */
internal fun musicItemUri(id: String, localOnly: Boolean): Uri = Uri.Builder()
    .scheme("diqot")
    .authority(if (localOnly) "offline" else "music")
    .appendPath(id)
    .appendQueryParameter("item", nextItemId.incrementAndGet().toString())
    .build()

@UnstableApi
internal fun musicDataSourceFactory(context: Context): DataSource.Factory {
    val repository = MusicRepository(context)
    val downloads = MusicDownloader(File(context.filesDir, MusicDefaults.AUDIO_DIR))
    val upstream = DefaultDataSource.Factory(context)
    return ResolvingDataSource.Factory(upstream) { spec ->
        val uri = spec.uri
        val id = uri.lastPathSegment.orEmpty()
        if (uri.scheme != "diqot" || uri.host !in setOf("music", "offline") || !isValidMusicVideoId(id)) {
            throw IOException("Sumber lagu tidak valid.")
        }
        // DataSource.open berjalan pada thread loader Media3, juga saat UI sudah ditutup.
        val key = uri.toString()
        musicAudioInfo.remove(key)
        val device = musicDeviceKey(id)
        if (device != null) {
            val file = try {
                context.deviceStream(device)
            } catch (e: SecurityException) {
                throw IOException("Periksa izin musik perangkat.", e)
            }
            musicAudioInfo.put(key, MusicAudioInfo(file.mime, file.bitrate, file.rate, 0, file.size, local = true))
            return@Factory spec.withUri(file.uri)
        }
        if (!musicOnlineTrack(id)) throw IOException("Sumber lagu tidak dikenal.")
        val source = try {
            runBlocking {
                val user = repository.userState.first()
                val download = user.downloads.firstOrNull { it.videoId == id }
                if (download != null) {
                    val file = downloads.audioFile(download.fileName)
                    if (file.isFile && file.length() > 0) {
                        musicAudioInfo.put(
                            key,
                            MusicAudioInfo(
                                mimeType = download.mimeType,
                                bitrate = download.bitrate,
                                sampleRate = 0,
                                channels = 0,
                                contentLength = file.length(),
                                local = true,
                            ),
                        )
                        return@runBlocking Uri.fromFile(file)
                    }
                }
                if (uri.host == "offline") throw FileNotFoundException("Unduhan tidak ditemukan.")
                val module = repository.moduleState.first() as? MusicModuleState.Installed
                    ?: throw IOException("Modul Alhan belum terpasang.")
                val stream = MusicApiClient(module.pack.youtubeMusic)
                    .resolveStream(id, user.settings.audioTier(context)).getOrThrow()
                musicAudioInfo.put(
                    key,
                    MusicAudioInfo(
                        mimeType = stream.format.mimeType,
                        bitrate = stream.format.bitrate,
                        sampleRate = stream.format.sampleRate,
                        channels = stream.format.channels,
                        contentLength = stream.format.contentLength,
                    ),
                )
                Uri.parse(stream.format.url)
            }
        } catch (e: InterruptedException) {
            throw InterruptedIOException("Pemuatan lagu dibatalkan.").apply { initCause(e) }
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException("Media tidak tersedia.", e)
        }
        spec.withUri(source)
    }
}
