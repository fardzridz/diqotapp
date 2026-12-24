package id.far.diqot.feature.music

import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import id.far.diqot.core.music.MusicDownload
import uniffi.diqot_core.LibraryFile
import uniffi.diqot_core.musicLibrary
import java.io.File

internal enum class MediaCategory(val title: String) {
    Songs("Lagu"), Videos("Video"), Photos("Foto"), Audio("Audio")
}

internal enum class LibraryOrder(val label: String, val code: String) {
    Latest("Terbaru", "new"), Name("Nama", "name"), Size("Terbesar", "size")
}

internal data class DownloadItem(
    val key: String,
    val name: String,
    val mime: String,
    val size: Long,
    val added: Long,
    val folder: String,
    val duration: Long = 0,
    val song: MusicDownload? = null,
) {
    val title get() = song?.title ?: name.substringBeforeLast('.').ifBlank { name }
    val uri: Uri get() = Uri.parse(key)
}

internal data class MediaGroup(val items: List<DownloadItem> = emptyList(), val bytes: Long = 0)

internal fun groupDownloads(
    songs: List<MusicDownload>,
    media: List<DownloadItem>,
    order: LibraryOrder,
): List<MediaGroup> {
    val entries = songs.map {
        DownloadItem("song:${it.videoId}", it.fileName, it.mimeType, it.sizeBytes,
            it.downloadedAtEpochMs, "Alhan", it.durationSeconds * 1000L, it)
    } + media
    val byKey = entries.associateBy { it.key }
    val sources = entries.map { LibraryFile(it.key, it.mime, it.title, it.size, it.added, it.song != null) }
    return musicLibrary(sources, songs.mapNotNull { it.publicUri }, order.code).map { group ->
        MediaGroup(group.keys.mapNotNull(byKey::get), group.bytes)
    }
}

// MediaStore menyimpan URI permanen, termasuk unduhan sebelum fitur pustaka tersedia.
internal fun Context.readPublicDownloads(): List<DownloadItem> {
    val folders = listOf(Environment.DIRECTORY_MOVIES, Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_MUSIC)
    if (Build.VERSION.SDK_INT < 29) {
        return (folders.mapNotNull { getExternalFilesDir(it) } + File(filesDir, "media")).flatMap { root ->
            val dir = File(root, "Diqot")
            dir.listFiles().orEmpty().filter { it.isFile && it.length() > 0 && it.canonicalFile.parentFile == dir.canonicalFile }
                .map { file ->
                    val uri = FileProvider.getUriForFile(this, "$packageName.musicfiles", file)
                    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase())
                        ?: if (file.extension.equals("m4a", true)) "audio/mp4" else ""
                    DownloadItem(uri.toString(), file.name, mime, file.length(), file.lastModified(), dir.path)
                }
        }
    }
    val volume = MediaStore.VOLUME_EXTERNAL_PRIMARY
    val collections = listOf(MediaStore.Video.Media.getContentUri(volume),
        MediaStore.Images.Media.getContentUri(volume), MediaStore.Audio.Media.getContentUri(volume))
    return buildList {
        collections.forEachIndexed { index, collection ->
            val folder = "${folders[index]}/Diqot/"
            val columns = mutableListOf(MediaColumns._ID, MediaColumns.DISPLAY_NAME, MediaColumns.MIME_TYPE,
                MediaColumns.SIZE, MediaColumns.DATE_ADDED)
            if (index != 1) columns.add(MediaStore.Video.VideoColumns.DURATION)
            val where = "${MediaColumns.RELATIVE_PATH} = ? AND ${MediaColumns.IS_PENDING} = 0 AND ${MediaColumns.OWNER_PACKAGE_NAME} = ?"
            contentResolver.query(collection, columns.toTypedArray(), where, arrayOf(folder, packageName), null)?.use { rows ->
                while (rows.moveToNext()) {
                    val uri = ContentUris.withAppendedId(collection, rows.getLong(0))
                    val size = rows.getLong(3)
                    if (size <= 0) continue
                    add(DownloadItem(uri.toString(), rows.getString(1).orEmpty(), rows.getString(2).orEmpty(),
                        size, rows.getLong(4) * 1000L, folder, if (index == 1) 0L else rows.getLong(5)))
                }
            }
        }
    }
}

internal fun Context.launchMedia(item: DownloadItem, share: Boolean, ask: Boolean) {
    require(item.song == null)
    runCatching {
        val intent = if (share) {
            Intent(Intent.ACTION_SEND).apply {
                type = item.mime
                putExtra(Intent.EXTRA_STREAM, item.uri)
                clipData = ClipData.newRawUri(item.name, item.uri)
            }
        } else Intent(Intent.ACTION_VIEW).setDataAndType(item.uri, item.mime)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val target = if (ask || share) Intent.createChooser(intent, if (share) "Bagikan" else "Buka dengan") else intent
        startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        Toast.makeText(this, "File tidak tersedia atau belum ada aplikasi yang cocok.", Toast.LENGTH_SHORT).show()
    }
}

internal fun Context.removePublicDownloads(items: List<DownloadItem>): Int =
    items.count { file ->
        file.song == null && runCatching {
            contentResolver.delete(file.uri, null, null) == 1
        }.getOrDefault(false)
    }
