package id.far.diqot.core.music

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore.Audio.Media
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.core.nativebridge.toBridge
import id.far.diqot.core.nativebridge.toUniFfi
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import uniffi.diqot_core.MusicDeviceKey
import uniffi.diqot_core.MusicDeviceRow
import uniffi.diqot_core.musicDeviceLibrary
import uniffi.diqot_core.musicMatchingIndices

val deviceMusicPermission: String
    get() = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

fun Context.canReadDeviceMusic() =
    checkSelfPermission(deviceMusicPermission) == PackageManager.PERMISSION_GRANTED

class DeviceMusic private constructor(private val tracks: List<MusicSong>) {
    private val index by lazy { tracks.map { it.toUniFfi() } }

    suspend fun search(query: String): List<MusicSong> = withContext(Dispatchers.Default) {
        if (query.isBlank()) tracks else musicMatchingIndices(query, index).map { tracks[it.toInt()] }
    }

    companion object {
        suspend fun read(context: Context) = withContext(Dispatchers.IO) {
            val rows = ArrayList<MusicDeviceRow>()
            val projection = arrayOf(Media._ID, Media.DATE_ADDED, Media.TITLE, Media.ARTIST,
                Media.DISPLAY_NAME, Media.DURATION)
            // Include unclassified FLAC, but leave ringtones, alarms and notifications out.
            val selection = "(${Media.IS_MUSIC} != 0 OR ${Media.MIME_TYPE} IN ('audio/flac','audio/x-flac'))" +
                " AND ${Media.IS_RINGTONE}=0 AND ${Media.IS_ALARM}=0 AND ${Media.IS_NOTIFICATION}=0"
            val cursor = context.contentResolver.query(
                Media.EXTERNAL_CONTENT_URI, projection, selection, null, null,
            ) ?: throw FileNotFoundException()
            cursor.use {
                while (it.moveToNext()) {
                    ensureActive()
                    rows += MusicDeviceRow(it.getLong(0), it.getLong(1), it.getString(2).orEmpty(),
                        it.getString(3).orEmpty(), it.getString(4).orEmpty(), it.getLong(5))
                }
            }
            DeviceMusic(musicDeviceLibrary(rows).map { it.toBridge() })
        }
    }
}

data class DeviceStream(val uri: Uri, val mime: String, val size: Long, val bitrate: Int, val rate: Int)

/** Recheck the row on playback. A removed file must never fall back to a network lookup. */
fun Context.deviceStream(key: MusicDeviceKey): DeviceStream {
    if (!canReadDeviceMusic()) throw FileNotFoundException("Izinkan akses musik di perangkat.")
    val uri = ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, key.row)
    val projection = mutableListOf(Media.DATE_ADDED, Media.MIME_TYPE, Media.SIZE)
    if (Build.VERSION.SDK_INT >= 30) projection.add(Media.BITRATE)
    if (Build.VERSION.SDK_INT >= 36) projection.add(Media.SAMPLERATE)
    return contentResolver.query(uri, projection.toTypedArray(), null, null, null)?.use {
        if (!it.moveToFirst() || it.getLong(0) != key.added) return@use null
        DeviceStream(uri, it.getString(1).orEmpty(), it.getLong(2),
            if (it.columnCount > 3) it.getInt(3) else 0,
            if (it.columnCount > 4) it.getInt(4) else 0)
    } ?: throw FileNotFoundException("Lagu tidak ditemukan di perangkat.")
}
