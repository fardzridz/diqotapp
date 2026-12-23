package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicModuleManifest
import id.far.diqot.core.nativebridge.MusicModulePack
import id.far.diqot.core.nativebridge.MusicNativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Kegagalan pemasangan/pembaruan modul Musik dengan pesan yang siap ditampilkan. */
class MusicModuleException(message: String) : Exception(message)

/** Tahapan progres pemasangan modul untuk UI gate. */
sealed interface MusicModuleInstallProgress {
    data object FetchingManifest : MusicModuleInstallProgress

    data class Downloading(
        val bytesRead: Long,
        val totalBytes: Long,
    ) : MusicModuleInstallProgress {
        val fraction: Float?
            get() = if (totalBytes > 0L) {
                (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
    }

    data object Verifying : MusicModuleInstallProgress
}

/** Hasil unduhan + verifikasi paket yang siap disimpan lewat [MusicRepository.installModule]. */
data class PreparedMusicModule(
    val rawPackJson: String,
    val info: MusicModuleInfo,
)

/** Sumber byte mentah untuk manifest/paket; diabstraksi agar installer bisa diuji tanpa jaringan. */
fun interface MusicModuleFetcher {
    fun fetch(url: String, maxBytes: Int, onProgress: (bytesRead: Long, totalBytes: Long) -> Unit): ByteArray
}

/** Pengunduh HTTPS sederhana (HttpURLConnection) dengan batas ukuran dan progres byte. */
class HttpMusicModuleFetcher : MusicModuleFetcher {
    override fun fetch(url: String, maxBytes: Int, onProgress: (Long, Long) -> Unit): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Server membalas HTTP $code.")
            val total = connection.contentLengthLong
            if (total > maxBytes) throw IOException("Berkas terlalu besar.")
            connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var readTotal = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    readTotal += read
                    if (readTotal > maxBytes) throw IOException("Berkas terlalu besar.")
                    output.write(buffer, 0, read)
                    onProgress(readTotal, total)
                }
                return output.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }
}

fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { byte -> "%02x".format(byte) }
}

/** Periksa ukuran dan SHA-256 paket terhadap manifest; `null` berarti lolos. */
fun verifyModulePackBytes(bytes: ByteArray, manifest: MusicModuleManifest): String? {
    if (bytes.isEmpty()) return "Paket modul kosong."
    if (bytes.size.toLong() > MusicDefaults.MAX_PACK_BYTES) return "Paket modul terlalu besar."
    if (bytes.size.toLong() != manifest.sizeBytes) return "Ukuran paket modul tidak sesuai manifest."
    if (!sha256Hex(bytes).equals(manifest.sha256, ignoreCase = true)) return "Hash paket modul tidak cocok."
    return null
}

/**
 * Mengunduh manifest + paket modul, memverifikasi ukuran/SHA-256 dan validasi skema Rust,
 * lalu mengembalikan paket siap disimpan. Tidak menulis DataStore sendiri agar mudah diuji.
 */
class MusicModuleInstaller(
    private val fetcher: MusicModuleFetcher = HttpMusicModuleFetcher(),
    private val manifestUrl: String = MusicDefaults.MANIFEST_URL,
    private val parseManifest: (String) -> Result<MusicModuleManifest> = MusicNativeBridge::parseModuleManifest,
    private val validatePack: (String) -> Result<MusicModulePack> = MusicNativeBridge::validatePack,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    /** Ambil manifest; kembalikan manifest hanya bila versinya lebih baru dari [installedVersion]. */
    suspend fun checkUpdate(installedVersion: String?): Result<MusicModuleManifest?> = withContext(Dispatchers.IO) {
        runCatching { fetchManifest() }.map { manifest ->
            if (isNewerMusicVersion(manifest.version, installedVersion)) manifest else null
        }
    }

    /** Unduh + verifikasi paket modul (dipakai untuk pemasangan pertama maupun pembaruan). */
    suspend fun prepareInstall(
        onProgress: (MusicModuleInstallProgress) -> Unit = {},
    ): Result<PreparedMusicModule> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(MusicModuleInstallProgress.FetchingManifest)
            val manifest = fetchManifest()

            val maxPackBytes = manifest.sizeBytes
                .coerceAtMost(MusicDefaults.MAX_PACK_BYTES.toLong())
                .toInt()
            val packBytes = fetchSafely(manifest.packUrl, maxPackBytes) { read, total ->
                onProgress(MusicModuleInstallProgress.Downloading(read, total))
            }

            onProgress(MusicModuleInstallProgress.Verifying)
            verifyModulePackBytes(packBytes, manifest)?.let { throw MusicModuleException(it) }

            val rawPackJson = String(packBytes, Charsets.UTF_8)
            val pack = validatePack(rawPackJson).getOrElse { error ->
                throw MusicModuleException(
                    error.message?.takeIf { it.isNotBlank() } ?: "Paket modul tidak valid.",
                )
            }
            if (pack.version != manifest.version) {
                throw MusicModuleException("Versi paket modul tidak cocok dengan manifest.")
            }

            PreparedMusicModule(
                rawPackJson = rawPackJson,
                info = MusicModuleInfo(
                    version = pack.version,
                    sha256 = manifest.sha256,
                    sizeBytes = manifest.sizeBytes,
                    installedAtEpochMs = nowMs(),
                    releasedAt = pack.releasedAt,
                    minAppVersion = pack.minAppVersion,
                ),
            )
        }
    }

    private fun fetchManifest(): MusicModuleManifest {
        val manifestText = String(
            fetchSafely(manifestUrl, MusicDefaults.MAX_MANIFEST_BYTES) { _, _ -> },
            Charsets.UTF_8,
        )
        return parseManifest(manifestText).getOrElse { error ->
            throw MusicModuleException(
                error.message?.takeIf { it.isNotBlank() } ?: "Manifest modul tidak valid.",
            )
        }
    }

    private fun fetchSafely(
        url: String,
        maxBytes: Int,
        onProgress: (Long, Long) -> Unit,
    ): ByteArray {
        return try {
            fetcher.fetch(url, maxBytes, onProgress)
        } catch (e: MusicModuleException) {
            throw e
        } catch (e: Exception) {
            val detail = e.message?.takeIf { it.isNotBlank() }
            throw MusicModuleException(
                if (detail != null) "Gagal mengunduh modul: $detail"
                else "Gagal mengunduh modul. Periksa koneksi internet.",
            )
        }
    }
}
