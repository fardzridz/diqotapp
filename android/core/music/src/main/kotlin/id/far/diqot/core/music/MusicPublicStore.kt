package id.far.diqot.core.music

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException

/**
 * Salinan publik unduhan di penyimpanan Musik HP (`Music/Diqot`) lewat MediaStore.
 * Berkas tetap tersedia di penyimpanan internal aplikasi untuk pemutaran offline, sedangkan
 * salinan publik ini terlihat di pengelola berkas, bisa diputar aplikasi musik lain, dan
 * bisa dibagikan. Hanya aktif di Android 10+ (API 29) tanpa izin penyimpanan tambahan.
 */
class MusicPublicStore(context: Context) {
    private val appContext = context.applicationContext

    /** Publikasikan [sourceFile] ke `Music/Diqot`; kembalikan URI MediaStore atau null bila gagal. */
    fun publish(download: MusicDownload, sourceFile: File): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return null
        val resolver = appContext.contentResolver
        val displayName = musicPublicDisplayName(
            title = download.title,
            artists = download.artists,
            videoId = download.videoId,
            mimeType = download.mimeType,
        )
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, baseAudioMimeType(download.mimeType))
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_MUSIC}/${MusicDefaults.PUBLIC_MUSIC_FOLDER}",
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = runCatching { resolver.insert(collection, values) }.getOrNull() ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { output ->
                sourceFile.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IOException("Output MediaStore tidak tersedia.")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri.toString()
        } catch (_: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    /** Hapus salinan publik bila URI MediaStore tercatat. */
    fun delete(publicUri: String?): Boolean {
        if (publicUri.isNullOrBlank() || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        val uri = Uri.parse(publicUri)
        if (uri.authority != MediaStore.AUTHORITY || uri.lastPathSegment?.toLongOrNull() == null) return false
        return runCatching {
            appContext.contentResolver.delete(uri, null, null)
            true // Nol baris berarti salinannya sudah tidak ada.
        }.getOrDefault(false)
    }
}
