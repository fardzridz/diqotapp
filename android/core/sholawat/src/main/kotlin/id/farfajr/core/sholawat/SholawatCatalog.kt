package id.farfajr.core.sholawat

import id.farfajr.core.nativebridge.SholawatCatalogHandle
import id.farfajr.core.nativebridge.SholawatCategory
import id.farfajr.core.nativebridge.SholawatPackageInfo
import id.farfajr.core.nativebridge.SholawatReadingDetail
import id.farfajr.core.nativebridge.SholawatReadingSummary

/**
 * Katalog Buku Sholawat yang sudah di-parse oleh Rust core.
 * Semua operasi katalog dan pencarian didelegasikan ke native core.
 */
class SholawatCatalog internal constructor(
    private val handle: SholawatCatalogHandle,
) : AutoCloseable {
    val info: SholawatPackageInfo = handle.packageInfo()

    fun readings(category: SholawatCategory? = null): List<SholawatReadingSummary> =
        handle.readings(category)

    fun search(query: String): List<SholawatReadingSummary> = handle.search(query)

    fun readingsByIds(ids: List<String>): List<SholawatReadingSummary> =
        handle.readingsByIds(ids)

    fun reading(id: String): SholawatReadingDetail? = handle.reading(id)

    override fun close() {
        handle.close()
    }
}
