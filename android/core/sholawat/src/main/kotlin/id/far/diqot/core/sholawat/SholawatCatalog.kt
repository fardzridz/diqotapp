package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatCatalogHandle
import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.nativebridge.SholawatPackageInfo
import id.far.diqot.core.nativebridge.SholawatReadingDetail
import id.far.diqot.core.nativebridge.SholawatReadingSummary

/**
 * Katalog Buku Sholawat yang sudah di-parse oleh Rust core.
 * Semua operasi katalog dan pencarian didelegasikan ke native core.
 */
class SholawatCatalog internal constructor(
    private val handle: SholawatCatalogHandle,
) : AutoCloseable {
    val info: SholawatPackageInfo = handle.packageInfo()

    fun readings(
        kind: SholawatKind? = null,
        jenis: SholawatJenis? = null,
    ): List<SholawatReadingSummary> = handle.readings(kind, jenis)

    fun search(query: String): List<SholawatReadingSummary> = handle.search(query)

    fun readingsByIds(ids: List<String>): List<SholawatReadingSummary> =
        handle.readingsByIds(ids)

    fun reading(id: String): SholawatReadingDetail? = handle.reading(id)

    override fun close() {
        handle.close()
    }
}
