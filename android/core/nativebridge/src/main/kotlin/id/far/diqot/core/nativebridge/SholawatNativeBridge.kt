package id.far.diqot.core.nativebridge

import uniffi.diqot_core.DiqotException
import uniffi.diqot_core.SholawatCustomReadingInput as UniCustomReadingInput
import uniffi.diqot_core.SholawatJenis as UniSholawatJenis
import uniffi.diqot_core.SholawatKind as UniSholawatKind
import uniffi.diqot_core.SholawatLibrary
import uniffi.diqot_core.SholawatPackageInfo as UniPackageInfo
import uniffi.diqot_core.SholawatBait as UniBait
import uniffi.diqot_core.SholawatReadingDetail as UniReadingDetail
import uniffi.diqot_core.SholawatReadingSummary as UniReadingSummary
import uniffi.diqot_core.SholawatSection as UniSection
import uniffi.diqot_core.SholawatVerificationStatus as UniVerificationStatus
import uniffi.diqot_core.MajmukManifest as UniMajmukManifest
import uniffi.diqot_core.MajmukPackManifest as UniMajmukPackManifest
import uniffi.diqot_core.parseMajmukManifest as uniParseMajmukManifest
import uniffi.diqot_core.sholawatCustomReadingMatches
import uniffi.diqot_core.sholawatMergePack as uniSholawatMergePack
import uniffi.diqot_core.sholawatNormalizeCustomReading
import uniffi.diqot_core.uniffiEnsureInitialized

/** Koleksi bacaan pada fitur Sholawat (menu di hub). */
enum class SholawatKind(val label: String) {
    Sholawat("Sholawat"),
    KitabMaulid("Kitab Maulid"),
    MahallulQiyam("Mahallul Qiyam"),
    Rotib("Rotib"),
    YasinTahlil("Yasin & Tahlil"),
}

/** Jenis teks untuk bacaan ber-kind Sholawat. */
enum class SholawatJenis(val label: String) {
    Suluk("Suluk"),
    Arab("Arab"),
    Lokal("Lokal"),
}

enum class SholawatVerification(val label: String) {
    Draft("Draf"),
    Reviewed("Sudah ditinjau"),
    Verified("Terverifikasi"),
}

data class SholawatPackageInfo(
    val schemaVersion: Int,
    val packageId: String,
    val packageVersion: String,
    val title: String,
    val locale: String,
    val updatedAt: String,
    val notes: String,
    val readingCount: Int,
    val passageCount: Int,
)

data class SholawatReadingSummary(
    val id: String,
    val title: String,
    val arabicTitle: String,
    val kind: SholawatKind,
    val jenis: SholawatJenis?,
    val summary: String,
    val author: String,
    val verification: SholawatVerification,
    val tags: List<String>,
    val sectionCount: Int,
    val passageCount: Int,
)

data class SholawatBait(
    val number: Int,
    val shadr: String,
    val ajuz: String = "",
    val latin: String = "",
    val translation: String = "",
) {
    val isPaired: Boolean get() = ajuz.isNotBlank()
}

data class SholawatSection(
    val title: String,
    val bait: List<SholawatBait>,
)

data class SholawatReadingDetail(
    val id: String,
    val title: String,
    val arabicTitle: String,
    val kind: SholawatKind,
    val jenis: SholawatJenis?,
    val summary: String,
    val author: String,
    val source: String,
    val attribution: String,
    val license: String,
    val verification: SholawatVerification,
    val tags: List<String>,
    val sectionCount: Int,
    val passageCount: Int,
    val sections: List<SholawatSection>,
)

open class SholawatContentException(message: String) : NativeBridgeException(message)

/** Satu paket konten Majmuk di manifest pusat (hasil parse + validasi Rust). */
data class MajmukPackManifestInfo(
    val id: String,
    val title: String,
    val kind: SholawatKind,
    val version: String,
    val releasedAt: String,
    val minAppVersion: String,
    val packUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val removedIds: List<String>,
)

/** Manifest pusat paket konten Majmuk (format 1). */
data class MajmukManifestInfo(
    val format: Int,
    val updatedAt: String,
    val packs: List<MajmukPackManifestInfo>,
)

/** Isian bacaan kustom pengguna untuk divalidasi/dinormalisasi/dicari oleh Rust. */
data class SholawatCustomReadingInput(
    val title: String,
    val jenis: SholawatJenis,
    val primaryText: String,
    val latin: String,
    val translation: String,
)

/**
 * Handle katalog sholawat yang sudah di-parse di Rust.
 * Panggil [close] saat handle tidak lagi dipakai.
 */
class SholawatCatalogHandle internal constructor(
    private val library: SholawatLibrary,
) : AutoCloseable {
    fun packageInfo(): SholawatPackageInfo = library.packageInfo().toBridge()

    fun readings(
        kind: SholawatKind? = null,
        jenis: SholawatJenis? = null,
    ): List<SholawatReadingSummary> {
        return library.readings(kind?.toUniFfi(), jenis?.toUniFfi()).map { it.toBridge() }
    }

    fun search(query: String): List<SholawatReadingSummary> {
        return library.search(query).map { it.toBridge() }
    }

    fun readingsByIds(ids: List<String>): List<SholawatReadingSummary> {
        return library.readingsByIds(ids).map { it.toBridge() }
    }

    fun reading(id: String): SholawatReadingDetail? = library.reading(id)?.toBridge()

    override fun close() {
        library.close()
    }
}

/**
 * Wrapper tipis di atas generated UniFFI bindings untuk Buku Sholawat.
 * Fitur/UI tidak boleh mengimpor package `uniffi.*` secara langsung.
 */
object SholawatNativeBridge {
    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInitialized() {
        if (!initialized) {
            uniffiEnsureInitialized()
            initialized = true
        }
    }

    fun open(packageJson: String): Result<SholawatCatalogHandle> {
        return try {
            ensureInitialized()
            Result.success(SholawatCatalogHandle(SholawatLibrary(packageJson)))
        } catch (e: DiqotException) {
            val readable = when (e) {
                is DiqotException.InvalidInput -> e.reason
                is DiqotException.Unsupported -> e.reason
                is DiqotException.InvalidContent -> e.reason
            }.ifBlank { "Konten sholawat tidak valid." }
            Result.failure(SholawatContentException(readable))
        } catch (t: Throwable) {
            Result.failure(
                SholawatContentException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal memuat Diqot native core untuk sholawat."
                )
            )
        }
    }

    /**
     * Validasi + normalisasi bacaan kustom di Rust (`sholawat-engine`): trim, batas panjang
     * karakter, wajib judul & teks utama, dan mengosongkan Latin untuk bacaan non-Arab.
     */
    fun normalizeCustomReading(input: SholawatCustomReadingInput): Result<SholawatCustomReadingInput> {
        return try {
            ensureInitialized()
            Result.success(sholawatNormalizeCustomReading(input.toUniFfi()).toBridge())
        } catch (e: DiqotException) {
            val readable = when (e) {
                is DiqotException.InvalidInput -> e.reason
                is DiqotException.Unsupported -> e.reason
                is DiqotException.InvalidContent -> e.reason
            }.ifBlank { "Konten kustom tidak valid." }
            Result.failure(SholawatContentException(readable))
        } catch (t: Throwable) {
            Result.failure(
                SholawatContentException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal memvalidasi konten kustom di Diqot native core."
                )
            )
        }
    }

    /** Cocokkan query dengan bacaan kustom memakai normalisasi & sinonim katalog Rust. */
    fun customReadingMatches(query: String, input: SholawatCustomReadingInput): Boolean {
        return try {
            ensureInitialized()
            sholawatCustomReadingMatches(query, input.toUniFfi())
        } catch (_: Throwable) {
            false
        }
    }

    /** Parse + validasi manifest pusat paket konten Majmuk di Rust. */
    fun parseMajmukManifest(manifestJson: String): Result<MajmukManifestInfo> {
        return try {
            ensureInitialized()
            Result.success(uniParseMajmukManifest(manifestJson).toBridge())
        } catch (e: DiqotException) {
            val readable = when (e) {
                is DiqotException.InvalidInput -> e.reason
                is DiqotException.Unsupported -> e.reason
                is DiqotException.InvalidContent -> e.reason
            }.ifBlank { "Manifest Majmuk tidak valid." }
            Result.failure(SholawatContentException(readable))
        } catch (t: Throwable) {
            Result.failure(
                SholawatContentException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal membaca manifest Majmuk di Diqot native core.",
                ),
            )
        }
    }

    /**
     * Gabungkan paket konten lama dengan paket baru (Model B) di Rust:
     * id baru ditambahkan, id sama diperbarui, id lama dipertahankan kecuali ada di [removedIds].
     */
    fun mergeMajmukPack(
        oldPackageJson: String?,
        newPackageJson: String,
        kind: SholawatKind,
        removedIds: List<String>,
    ): Result<String> {
        return try {
            ensureInitialized()
            Result.success(
                uniSholawatMergePack(
                    oldPackageJson = oldPackageJson,
                    newPackageJson = newPackageJson,
                    kind = kind.toUniFfi(),
                    removedIds = removedIds,
                ),
            )
        } catch (e: DiqotException) {
            val readable = when (e) {
                is DiqotException.InvalidInput -> e.reason
                is DiqotException.Unsupported -> e.reason
                is DiqotException.InvalidContent -> e.reason
            }.ifBlank { "Paket Majmuk tidak valid." }
            Result.failure(SholawatContentException(readable))
        } catch (t: Throwable) {
            Result.failure(
                SholawatContentException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal menggabungkan paket Majmuk di Diqot native core.",
                ),
            )
        }
    }
}

private fun SholawatKind.toUniFfi(): UniSholawatKind = when (this) {
    SholawatKind.Sholawat -> UniSholawatKind.SHOLAWAT
    SholawatKind.KitabMaulid -> UniSholawatKind.KITAB_MAULID
    SholawatKind.MahallulQiyam -> UniSholawatKind.MAHALLUL_QIYAM
    SholawatKind.Rotib -> UniSholawatKind.ROTIB
    SholawatKind.YasinTahlil -> UniSholawatKind.YASIN_TAHLIL
}

private fun UniSholawatKind.toBridge(): SholawatKind = when (this) {
    UniSholawatKind.SHOLAWAT -> SholawatKind.Sholawat
    UniSholawatKind.KITAB_MAULID -> SholawatKind.KitabMaulid
    UniSholawatKind.MAHALLUL_QIYAM -> SholawatKind.MahallulQiyam
    UniSholawatKind.ROTIB -> SholawatKind.Rotib
    UniSholawatKind.YASIN_TAHLIL -> SholawatKind.YasinTahlil
}

private fun SholawatJenis.toUniFfi(): UniSholawatJenis = when (this) {
    SholawatJenis.Suluk -> UniSholawatJenis.SULUK
    SholawatJenis.Arab -> UniSholawatJenis.ARAB
    SholawatJenis.Lokal -> UniSholawatJenis.LOKAL
}

private fun SholawatCustomReadingInput.toUniFfi(): UniCustomReadingInput = UniCustomReadingInput(
    title = title,
    jenis = jenis.toUniFfi(),
    primaryText = primaryText,
    latin = latin,
    translation = translation,
)

private fun UniCustomReadingInput.toBridge(): SholawatCustomReadingInput = SholawatCustomReadingInput(
    title = title,
    jenis = jenis.toBridge(),
    primaryText = primaryText,
    latin = latin,
    translation = translation,
)

private fun UniSholawatJenis.toBridge(): SholawatJenis = when (this) {
    UniSholawatJenis.SULUK -> SholawatJenis.Suluk
    UniSholawatJenis.ARAB -> SholawatJenis.Arab
    UniSholawatJenis.LOKAL -> SholawatJenis.Lokal
}

private fun UniVerificationStatus.toBridge(): SholawatVerification = when (this) {
    UniVerificationStatus.DRAFT -> SholawatVerification.Draft
    UniVerificationStatus.REVIEWED -> SholawatVerification.Reviewed
    UniVerificationStatus.VERIFIED -> SholawatVerification.Verified
}

private fun UniMajmukPackManifest.toBridge(): MajmukPackManifestInfo = MajmukPackManifestInfo(
    id = id,
    title = title,
    kind = kind.toBridge(),
    version = version,
    releasedAt = releasedAt,
    minAppVersion = minAppVersion,
    packUrl = packUrl,
    sha256 = sha256,
    sizeBytes = sizeBytes.toLong(),
    removedIds = removedIds,
)

private fun UniMajmukManifest.toBridge(): MajmukManifestInfo = MajmukManifestInfo(
    format = format.toInt(),
    updatedAt = updatedAt,
    packs = packs.map { it.toBridge() },
)

private fun UniPackageInfo.toBridge(): SholawatPackageInfo = SholawatPackageInfo(
    schemaVersion = schemaVersion.toInt(),
    packageId = packageId,
    packageVersion = packageVersion,
    title = title,
    locale = locale,
    updatedAt = updatedAt,
    notes = notes,
    readingCount = readingCount.toInt(),
    passageCount = passageCount.toInt(),
)

private fun UniReadingSummary.toBridge(): SholawatReadingSummary = SholawatReadingSummary(
    id = id,
    title = title,
    arabicTitle = arabicTitle,
    kind = kind.toBridge(),
    jenis = jenis?.toBridge(),
    summary = summary,
    author = author,
    verification = verification.toBridge(),
    tags = tags,
    sectionCount = sectionCount.toInt(),
    passageCount = passageCount.toInt(),
)

private fun UniBait.toBridge(): SholawatBait = SholawatBait(
    number = number.toInt(),
    shadr = shadr,
    ajuz = ajuz,
    latin = latin,
    translation = translation,
)

private fun UniSection.toBridge(): SholawatSection = SholawatSection(
    title = title,
    bait = bait.map { it.toBridge() },
)

private fun UniReadingDetail.toBridge(): SholawatReadingDetail = SholawatReadingDetail(
    id = id,
    title = title,
    arabicTitle = arabicTitle,
    kind = kind.toBridge(),
    jenis = jenis?.toBridge(),
    summary = summary,
    author = author,
    source = source,
    attribution = attribution,
    license = license,
    verification = verification.toBridge(),
    tags = tags,
    sectionCount = sectionCount.toInt(),
    passageCount = passageCount.toInt(),
    sections = sections.map { it.toBridge() },
)
