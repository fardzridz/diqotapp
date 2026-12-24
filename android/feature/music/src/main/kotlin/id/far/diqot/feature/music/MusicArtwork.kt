package id.far.diqot.feature.music

import android.content.Context
import android.graphics.Bitmap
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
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
    private val blurredMemory = LruCache<String, ImageBitmap>(16)
    private val ambientMemory = LruCache<String, Color>(16)

    fun cached(url: String): ImageBitmap? = if (url.isBlank()) null else memory.get(url)

    fun cachedBlurred(url: String): ImageBitmap? = if (url.isBlank()) null else blurredMemory.get(url)

    fun cachedAmbient(url: String): Color? = if (url.isBlank()) null else ambientMemory.get(url)

    /** Warna rata-rata cover (dari bitmap blur 32x32) untuk latar ambient halaman detail lagu. */
    suspend fun loadAmbientColor(context: Context, url: String): Color? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        ambientMemory.get(url)?.let { return@withContext it }
        val blurred = loadBlurred(context, url) ?: return@withContext null
        val color = runCatching {
            val bitmap = blurred.asAndroidBitmap()
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            var red = 0L
            var green = 0L
            var blue = 0L
            var count = 0
            for (pixel in pixels) {
                red += (pixel shr 16) and 0xFF
                green += (pixel shr 8) and 0xFF
                blue += pixel and 0xFF
                count++
            }
            if (count == 0) return@runCatching null
            Color(
                red = (red / count).toInt() / 255f,
                green = (green / count).toInt() / 255f,
                blue = (blue / count).toInt() / 255f,
                alpha = 1f,
            )
        }.getOrNull()
        if (color != null) ambientMemory.put(url, color)
        color
    }

    /**
     * Versi blur universal API 26+: cover diperkecil ke 32x32 px lalu di-box-blur di CPU dan
     * di-cache. Saat dirender sebagai latar kapsul, hasilnya halus tanpa beban GPU.
     */
    suspend fun loadBlurred(context: Context, url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        blurredMemory.get(url)?.let { return@withContext it }
        val original = load(context, url) ?: return@withContext null
        val blurred = runCatching {
            val source = original.asAndroidBitmap()
            val scaled = Bitmap.createScaledBitmap(source, BLUR_SIZE, BLUR_SIZE, true)
            val pixels = IntArray(BLUR_SIZE * BLUR_SIZE)
            scaled.getPixels(pixels, 0, BLUR_SIZE, 0, 0, BLUR_SIZE, BLUR_SIZE)
            val horizontal = IntArray(pixels.size)
            blurPass(pixels, horizontal, BLUR_SIZE, BLUR_SIZE, BLUR_RADIUS, horizontal = true)
            val vertical = IntArray(pixels.size)
            blurPass(horizontal, vertical, BLUR_SIZE, BLUR_SIZE, BLUR_RADIUS, horizontal = false)
            val output = Bitmap.createBitmap(BLUR_SIZE, BLUR_SIZE, Bitmap.Config.ARGB_8888)
            output.setPixels(vertical, 0, BLUR_SIZE, 0, 0, BLUR_SIZE, BLUR_SIZE)
            output.asImageBitmap()
        }.getOrNull()
        if (blurred != null) blurredMemory.put(url, blurred)
        blurred
    }

    private const val BLUR_SIZE = 32
    private const val BLUR_RADIUS = 5

    private fun blurPass(
        source: IntArray,
        target: IntArray,
        width: Int,
        height: Int,
        radius: Int,
        horizontal: Boolean,
    ) {
        val outer = if (horizontal) height else width
        val inner = if (horizontal) width else height
        for (line in 0 until outer) {
            for (index in 0 until inner) {
                var red = 0
                var green = 0
                var blue = 0
                var count = 0
                for (delta in -radius..radius) {
                    val sample = (index + delta).coerceIn(0, inner - 1)
                    val x = if (horizontal) sample else line
                    val y = if (horizontal) line else sample
                    val color = source[y * width + x]
                    red += (color shr 16) and 0xFF
                    green += (color shr 8) and 0xFF
                    blue += color and 0xFF
                    count++
                }
                val x = if (horizontal) index else line
                val y = if (horizontal) line else index
                target[y * width + x] = (0xFF shl 24) or
                    ((red / count) shl 16) or
                    ((green / count) shl 8) or
                    (blue / count)
            }
        }
    }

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
