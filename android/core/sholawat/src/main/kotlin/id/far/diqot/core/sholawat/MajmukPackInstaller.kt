package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.MajmukManifestInfo
import id.far.diqot.core.nativebridge.MajmukPackManifestInfo
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.nativebridge.SholawatNativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Kegagalan unduh/verifikasi/perbarui paket konten Majmuk dengan pesan siap tampil. */
class MajmukPackException(message: String) : Exception(message)

/** Sumber byte mentah untuk manifest/paket Majmuk; diabstraksi agar installer dapat diuji tanpa jaringan. */
fun interface MajmukPackFetcher {
    fun fetch(url: String, maxBytes: Int, onProgress: (bytesRead: Long, totalBytes: Long) -> Unit): ByteArray
}

/** Pengunduh HTTPS sederhana (HttpURLConnection) dengan batas ukuran dan progres byte. */
class HttpMajmukPackFetcher : MajmukPackFetcher {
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

internal fun sha256MajmukHex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { byte -> "%02x".format(byte) }
}

/** Periksa ukuran dan SHA-256 paket terhadap manifest; `null` berarti lolos. */
fun verifyMajmukPackBytes(bytes: ByteArray, manifest: MajmukPackManifestInfo): String? {
    if (bytes.isEmpty()) return "Paket konten kosong."
    if (bytes.size.toLong() > MajmukDefaults.MAX_PACK_BYTES) return "Paket konten terlalu besar."
    if (bytes.size.toLong() != manifest.sizeBytes) return "Ukuran paket konten tidak sesuai manifest."
    if (!sha256MajmukHex(bytes).equals(manifest.sha256, ignoreCase = true)) {
        return "Hash paket konten tidak cocok."
    }
    return null
}

private data class ParsedMajmukVersion(val core: List<Int>, val preRelease: String?)

private fun parseMajmukVersion(raw: String): ParsedMajmukVersion {
    val trimmed = raw.trim()
    val main = trimmed.substringBefore('-')
    val pre = trimmed.substringAfter('-', "").takeIf { it.isNotBlank() }?.lowercase()
    val core = main.split('.')
        .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        .ifEmpty { listOf(0) }
    return ParsedMajmukVersion(core, pre)
}

/**
 * true bila [candidate] lebih baru dari [installed].
 * Versi dibandingkan per angka (1.10 > 1.9); suffix pra-rilis ("0.2.0-draft") lebih tua dari rilis.
 */
fun isNewerMajmukVersion(candidate: String, installed: String?): Boolean {
    if (installed.isNullOrBlank()) return true
    val a = parseMajmukVersion(candidate)
    val b = parseMajmukVersion(installed)
    val size = maxOf(a.core.size, b.core.size)
    for (index in 0 until size) {
        val left = a.core.getOrElse(index) { 0 }
        val right = b.core.getOrElse(index) { 0 }
        if (left != right) return left > right
    }
    if (a.preRelease == b.preRelease) return false
    if (a.preRelease == null) return true
    if (b.preRelease == null) return false
    return a.preRelease > b.preRelease
}

/**
 * Mengunduh manifest pusat + paket Majmuk, memverifikasi ukuran/SHA-256, lalu menggabungkan
 * paket di Rust (Model B: tambah/update per id, `removedIds` eksplisit). Tidak menulis
 * penyimpanan sendiri agar mudah diuji.
 */
class MajmukPackInstaller(
    private val fetcher: MajmukPackFetcher = HttpMajmukPackFetcher(),
    private val manifestUrl: String = MajmukDefaults.MANIFEST_URL,
    private val parseManifest: (String) -> Result<MajmukManifestInfo> = SholawatNativeBridge::parseMajmukManifest,
    private val mergePack: (oldJson: String?, newJson: String, kind: SholawatKind, removedIds: List<String>) -> Result<String> =
        { oldJson, newJson, kind, removedIds ->
            SholawatNativeBridge.mergeMajmukPack(oldJson, newJson, kind, removedIds)
        },
) {
    /** Ambil + validasi manifest pusat paket Majmuk. */
    suspend fun fetchManifest(): Result<MajmukManifestInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = try {
                fetcher.fetch(manifestUrl, MajmukDefaults.MAX_MANIFEST_BYTES) { _, _ -> }
            } catch (error: MajmukPackException) {
                throw error
            } catch (error: Throwable) {
                throw MajmukPackException(readableNetworkMessage(error, "manifest Majmuk"))
            }
            if (bytes.isEmpty()) throw MajmukPackException("Manifest Majmuk kosong.")
            val parsed = parseManifest(String(bytes, Charsets.UTF_8)).getOrElse { error ->
                throw MajmukPackException(
                    error.message?.takeIf { it.isNotBlank() } ?: "Manifest Majmuk tidak valid.",
                )
            }
            parsed
        }
    }

    /** Cari entri manifest untuk [kind]; `null` bila manifest tidak memuat paket kategori itu. */
    fun findPack(manifest: MajmukManifestInfo, kind: SholawatKind): MajmukPackManifestInfo? =
        manifest.packs.firstOrNull { it.kind == kind }

    /**
     * Unduh paket [pack], verifikasi, lalu gabungkan dengan pack lama [oldPackageJson] (bila ada)
     * memakai aturan Model B. Mengembalikan JSON paket hasil gabungan yang siap disimpan.
     */
    suspend fun downloadAndMerge(
        pack: MajmukPackManifestInfo,
        oldPackageJson: String?,
        onProgress: (MajmukPackTask) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val maxBytes = pack.sizeBytes
                .coerceAtMost(MajmukDefaults.MAX_PACK_BYTES.toLong())
                .toInt()
            onProgress(
                MajmukPackTask.Running(
                    packId = pack.id,
                    stage = MajmukPackStage.Downloading,
                    bytesRead = 0L,
                    totalBytes = pack.sizeBytes,
                ),
            )
            val bytes = try {
                fetcher.fetch(pack.packUrl, maxBytes) { read, total ->
                    onProgress(
                        MajmukPackTask.Running(
                            packId = pack.id,
                            stage = MajmukPackStage.Downloading,
                            bytesRead = read,
                            totalBytes = if (total > 0L) total else pack.sizeBytes,
                        ),
                    )
                }
            } catch (error: MajmukPackException) {
                throw error
            } catch (error: Throwable) {
                throw MajmukPackException(readableNetworkMessage(error, "paket ${pack.title}"))
            }
            onProgress(MajmukPackTask.Running(packId = pack.id, stage = MajmukPackStage.Verifying))
            verifyMajmukPackBytes(bytes, pack)?.let { throw MajmukPackException(it) }
            onProgress(MajmukPackTask.Running(packId = pack.id, stage = MajmukPackStage.Merging))
            val newJson = String(bytes, Charsets.UTF_8)
            mergePack(oldPackageJson, newJson, pack.kind, pack.removedIds).getOrElse { error ->
                throw MajmukPackException(
                    error.message?.takeIf { it.isNotBlank() } ?: "Paket konten tidak valid.",
                )
            }
        }
    }

    private fun readableNetworkMessage(error: Throwable, label: String): String {
        val raw = error.message?.takeIf { it.isNotBlank() }
        return if (raw != null) "Gagal mengunduh $label: $raw" else "Tidak dapat menghubungi server paket konten."
    }
}
