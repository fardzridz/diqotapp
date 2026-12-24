package id.far.diqot.platform.media

import android.content.Context
import android.net.Uri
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
import java.util.concurrent.ConcurrentHashMap

/** Info format audio yang benar-benar dipakai untuk satu lagu (diisi saat stream di-resolve). */
data class MusicAudioInfo(
    val mimeType: String,
    val bitrate: Int,
    val sampleRate: Int,
    val channels: Int,
    val contentLength: Long,
)

internal object MusicAudioInfoStore {
    private val formats = ConcurrentHashMap<String, MusicAudioInfo>()

    fun put(videoId: String, info: MusicAudioInfo) {
        formats[videoId] = info
    }

    fun get(videoId: String): MusicAudioInfo? = formats[videoId]
}

/** URI stabil pada timeline. URL audio sementara hanya diminta ketika Media3 membuka item. */
internal fun musicItemUri(id: String, localOnly: Boolean): Uri = Uri.Builder()
    .scheme("diqot")
    .authority(if (localOnly) "offline" else "music")
    .appendPath(id)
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
        val source = try {
            runBlocking {
                val user = repository.userState.first()
                val file = user.downloads.firstOrNull { it.videoId == id }?.let { downloads.audioFile(it.fileName) }
                if (file != null && file.isFile && file.length() > 0) return@runBlocking Uri.fromFile(file)
                if (uri.host == "offline") throw FileNotFoundException("Unduhan tidak ditemukan.")
                val module = repository.moduleState.first() as? MusicModuleState.Installed
                    ?: throw IOException("Modul Alhan belum terpasang.")
                val stream = MusicApiClient(module.pack.youtubeMusic)
                    .resolveStream(id, user.settings.quality).getOrThrow()
                MusicAudioInfoStore.put(
                    id,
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
            throw IOException("Audio tidak tersedia.", e)
        }
        spec.withUri(source)
    }
}
