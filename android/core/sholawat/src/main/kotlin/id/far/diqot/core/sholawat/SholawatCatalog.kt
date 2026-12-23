package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatCatalogHandle
import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.nativebridge.SholawatPackageInfo
import id.far.diqot.core.nativebridge.SholawatReadingDetail
import id.far.diqot.core.nativebridge.SholawatReadingSummary
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Katalog Majmuk hasil gabungan paket konten yang sudah diunduh pengguna: satu handle Rust
 * per paket terpasang. Tidak ada konten bawaan di APK; katalog boleh kosong sampai pengguna
 * menekan Unduh paket.
 */
class SholawatCatalog internal constructor(
    private val entries: List<PackEntry>,
) : AutoCloseable {
    internal data class PackEntry(
        val packId: String,
        val kind: SholawatKind?,
        val handle: SholawatCatalogHandle,
    )

    private val closed = AtomicBoolean(false)

    /** Info paket pertama yang terpasang (biasanya Sholawat Lengkap), atau `null` bila kosong. */
    val info: SholawatPackageInfo? = entries.firstOrNull()?.handle?.packageInfo()

    val isEmpty: Boolean get() = entries.isEmpty()

    /** Info semua paket yang sedang dimuat (semua paket terpasang). */
    val packInfos: List<SholawatPackageInfo> get() = entries.map { it.handle.packageInfo() }

    /** Info paket untuk satu kategori, atau `null` bila paket kategori itu belum terpasang. */
    fun infoForKind(kind: SholawatKind): SholawatPackageInfo? =
        entries.firstOrNull { it.kind == kind }?.handle?.packageInfo()

    /** Info paket asal bacaan [readingId], atau `null` bila tidak ditemukan. */
    fun infoFor(readingId: String): SholawatPackageInfo? =
        entries.firstOrNull { it.handle.reading(readingId) != null }?.handle?.packageInfo()

    fun readings(
        kind: SholawatKind? = null,
        jenis: SholawatJenis? = null,
    ): List<SholawatReadingSummary> {
        val merged = ArrayList<SholawatReadingSummary>()
        val seen = HashSet<String>()
        entries.forEach { entry ->
            if (kind != null && entry.kind != null && entry.kind != kind) return@forEach
            entry.handle.readings(kind, jenis).forEach { reading ->
                if (seen.add(reading.id)) merged.add(reading)
            }
        }
        return merged
    }

    fun search(query: String): List<SholawatReadingSummary> {
        val merged = ArrayList<SholawatReadingSummary>()
        val seen = HashSet<String>()
        entries.forEach { entry ->
            entry.handle.search(query).forEach { reading ->
                if (seen.add(reading.id)) merged.add(reading)
            }
        }
        return merged
    }

    fun readingsByIds(ids: List<String>): List<SholawatReadingSummary> {
        if (ids.isEmpty()) return emptyList()
        val found = HashMap<String, SholawatReadingSummary>()
        entries.forEach { entry ->
            entry.handle.readingsByIds(ids).forEach { reading -> found.putIfAbsent(reading.id, reading) }
        }
        return ids.mapNotNull { found[it] }
    }

    fun reading(id: String): SholawatReadingDetail? =
        entries.firstNotNullOfOrNull { entry -> entry.handle.reading(id) }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            entries.forEach { entry -> runCatching { entry.handle.close() } }
        }
    }
}
