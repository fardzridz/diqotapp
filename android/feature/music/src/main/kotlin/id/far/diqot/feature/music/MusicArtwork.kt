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

/**
 * URL thumbnail YouTube Music aslinya hanya 120 px; untuk sampul full-bleed / kartu besar
 * parameter ukuran di ujung URL (`=w120-h120-l90-rj`) ditulis ulang ke resolusi lebih tinggi
 * sambil mempertahankan modifier lain (`-s-l90-rj`, dll). Fallback ke URL asli bila gagal.
 */
internal fun highResThumbnailUrl(url: String, requestPx: Int): String {
    val trimmed = url.trim()
    if (trimmed.isEmpty() || requestPx <= 0) return trimmed
    if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return trimmed

    // Thumbnail video klasik: i.ytimg.com/vi/<id>/hqdefault.jpg → maxresdefault.jpg.
    val ytImgMatch = YT_IMG_PATH.find(trimmed.substringBefore('?'))
    if (ytImgMatch != null) {
        return "https://i.ytimg.com/vi/${ytImgMatch.groupValues[1]}/maxresdefault.${ytImgMatch.groupValues[2]}"
    }

    // Thumbnail avatar/lagu googleusercontent: ...=<size>-<modifiers> di ujung path.
    val eq = trimmed.lastIndexOf('=')
    if (eq <= 0 || eq >= trimmed.length - 1 || trimmed.substring(0, eq).contains('?')) return trimmed
    val suffix = trimmed.substring(eq + 1)
    val sizeMatch = GOOGLE_SIZE_SUFFIX.matchEntire(suffix) ?: return trimmed
    return trimmed.substring(0, eq + 1) + "w$requestPx-h$requestPx" + sizeMatch.groupValues[3]
}

private val YT_IMG_PATH = Regex(
    pattern = "/vi/([^/]+)/(?:hqdefault|mqdefault|sddefault|default|hq720)\\.(jpg|jpeg|png|webp)$",
    option = RegexOption.IGNORE_CASE,
)
private val GOOGLE_SIZE_SUFFIX = Regex(
    pattern = "^w(\\d+)(?:-h(\\d+))?((?:-[a-z0-9]+)*)$",
    option = RegexOption.IGNORE_CASE,
)

/** Cache cover lagu: memori LRU berbatas byte + berkas di `cacheDir/music/covers` (bisa dihapus dari Pengaturan). */
internal object MusicCoverCache {
    /** Ukuran default untuk kartu, daftar, mini player (cukup tajam di layar padat). */
    const val DEFAULT_REQUEST_PX = 480

    fun clearMemory() {
        memory.evictAll()
        blurredMemory.evictAll()
        ambientMemory.evictAll()
    }

    /** Ukuran sampul full-bleed halaman Sedang Diputar. */
    const val LARGE_REQUEST_PX = 1440

    // Batas 48 MB agar beberapa sampul 1440 px tidak memenuhi heap; entri kecil memakai porsi jauh lebih kecil.
    private val memory = object : LruCache<String, ImageBitmap>(48 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val bytes = runCatching { value.asAndroidBitmap().allocationByteCount }.getOrDefault(0)
            return (bytes / 1024).coerceAtLeast(1)
        }
    }
    private val blurredMemory = LruCache<String, ImageBitmap>(16)
    private val ambientMemory = LruCache<String, Color>(16)

    private fun keyFor(url: String, requestPx: Int): String = "$requestPx:${url.trim()}"

    fun cached(url: String, requestPx: Int = DEFAULT_REQUEST_PX): ImageBitmap? =
        if (url.isBlank()) null else memory.get(keyFor(url, requestPx))

    /** Placeholder cepat dari resolusi lain yang sudah di memori (mis. 480 px sebelum 1440 px selesai). */
    fun cachedAny(url: String): ImageBitmap? {
        if (url.isBlank()) return null
        return memory.get(keyFor(url, DEFAULT_REQUEST_PX)) ?: memory.get(keyFor(url, LARGE_REQUEST_PX))
    }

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

    suspend fun load(
        context: Context,
        url: String,
        requestPx: Int = DEFAULT_REQUEST_PX,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val originalUrl = url.trim()
        if (originalUrl.isBlank()) return@withContext null
        val cacheKey = keyFor(originalUrl, requestPx)
        memory.get(cacheKey)?.let { return@withContext it }
        if (originalUrl.startsWith("content://")) {
            if (android.os.Build.VERSION.SDK_INT < 29 ||
                !Regex("content://media/external/audio/media/[0-9]+").matches(originalUrl)
            ) return@withContext null
            return@withContext runCatching {
                context.contentResolver.loadThumbnail(android.net.Uri.parse(originalUrl),
                    android.util.Size(requestPx, requestPx), null).asImageBitmap()
            }.getOrNull()?.also { memory.put(cacheKey, it) }
        }
        val dir = File(context.cacheDir, MusicDefaults.COVER_CACHE_DIR).apply { mkdirs() }
        val file = File(dir, digest(cacheKey))
        val fromDisk = if (file.exists()) {
            runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
        } else {
            null
        }
        val bitmap = fromDisk ?: runCatching {
            val candidates = listOf(highResThumbnailUrl(originalUrl, requestPx), originalUrl).distinct()
            var decoded: ImageBitmap? = null
            for (candidate in candidates) {
                val fetched = fetchBitmap(candidate) ?: continue
                runCatching { file.writeBytes(fetched.second) }
                decoded = fetched.first
                break
            }
            decoded
        }.getOrNull() ?: cachedAny(originalUrl)
        if (bitmap != null) memory.put(cacheKey, bitmap)
        bitmap
    }

    /** Unduh + decode; null bila respons gagal atau bukan gambar valid (memicu fallback ke URL asli). */
    private fun fetchBitmap(url: String): Pair<ImageBitmap, ByteArray>? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            instanceFollowRedirects = true
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            val bytes = connection.inputStream.use { it.readBytes() }
            if (bytes.isEmpty() || bytes.size > 3 * 1024 * 1024) return null
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() ?: return null
            bitmap to bytes
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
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
    requestPx: Int = MusicCoverCache.DEFAULT_REQUEST_PX,
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(
        initialValue = MusicCoverCache.cached(url, requestPx) ?: MusicCoverCache.cachedAny(url),
        key1 = url,
        key2 = requestPx,
    ) {
        value = MusicCoverCache.load(context, url, requestPx)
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
