package id.far.diqot.feature.music

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.music.MusicDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Cache cover lagu: memori LRU + berkas di `cacheDir/music/covers` (bisa dihapus dari Pengaturan). */
internal object MusicCoverCache {
    private val memory = LruCache<String, ImageBitmap>(24)

    fun cached(url: String): ImageBitmap? = if (url.isBlank()) null else memory.get(url)

    suspend fun load(context: Context, url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        memory.get(url)?.let { return@withContext it }
        val dir = File(context.cacheDir, MusicDefaults.COVER_CACHE_DIR).apply { mkdirs() }
        val file = File(dir, digest(url))
        val fromDisk = if (file.exists()) {
            runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
        } else {
            null
        }
        val bitmap = fromDisk ?: runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
            }
            try {
                if (connection.responseCode !in 200..299) return@runCatching null
                val bytes = connection.inputStream.use { it.readBytes() }
                if (bytes.isEmpty() || bytes.size > 2 * 1024 * 1024) return@runCatching null
                runCatching { file.writeBytes(bytes) }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
        if (bitmap != null) memory.put(url, bitmap)
        bitmap
    }

    private fun digest(value: String): String =
        MessageDigest.getInstance("SHA-1")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
}

/** Cover lagu dengan placeholder ikon musik; memuat jaringan di latar & menyimpan cache. */
@Composable
internal fun MusicArtwork(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = DiqotShapes.Md,
    iconSize: Dp = 22.dp,
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = MusicCoverCache.cached(url), key1 = url) {
        value = MusicCoverCache.load(context, url)
    }
    val colors = DiqotTheme.colors
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = DiqotIcons.Music,
                contentDescription = contentDescription,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
