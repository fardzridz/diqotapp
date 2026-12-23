package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatKind

/** Deskripsi statis satu paket konten Majmuk (satu paket per [SholawatKind]). */
data class MajmukPackDescriptor(
    val packId: String,
    val kind: SholawatKind,
    val title: String,
    val baselineBundled: Boolean = false,
)

/** Daftar paket konten Majmuk: 5 kategori terpisah. */
object MajmukPacks {
    val all: List<MajmukPackDescriptor> = listOf(
        MajmukPackDescriptor(
            packId = "sholawat-lengkap",
            kind = SholawatKind.Sholawat,
            title = "Sholawat Lengkap",
            baselineBundled = true,
        ),
        MajmukPackDescriptor(
            packId = "kitab-maulid",
            kind = SholawatKind.KitabMaulid,
            title = "Kitab Maulid",
        ),
        MajmukPackDescriptor(
            packId = "mahallul-qiyam",
            kind = SholawatKind.MahallulQiyam,
            title = "Mahallul Qiyam",
        ),
        MajmukPackDescriptor(
            packId = "rotib",
            kind = SholawatKind.Rotib,
            title = "Rotib",
        ),
        MajmukPackDescriptor(
            packId = "yasin-tahlil",
            kind = SholawatKind.YasinTahlil,
            title = "Yasin & Tahlil",
        ),
    )

    private val byKind: Map<SholawatKind, MajmukPackDescriptor> = all.associateBy { it.kind }

    fun forKind(kind: SholawatKind): MajmukPackDescriptor =
        byKind[kind] ?: MajmukPackDescriptor(kind.name.lowercase(), kind, kind.label)
}

object MajmukDefaults {
    /** URL hosting manifest pusat paket Majmuk (GitHub repo `fardzridz/diqotapp`, branch `main`). */
    const val MANIFEST_URL = "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/majmuk/manifest.json"

    /** Aset paket bawaan Sholawat Lengkap yang dibundel di APK. */
    const val BASELINE_ASSET_PATH = "majmuk/sholawat-lengkap.json"

    /** Folder penyimpanan paket yang diunduh/diperbarui: `filesDir/majmuk/packs`. */
    const val PACKS_DIR = "majmuk/packs"

    const val MAX_PACK_BYTES = 8 * 1024 * 1024
    const val MAX_MANIFEST_BYTES = 64 * 1024

    /** Jeda minimal antar pengecekan manifest otomatis (ms). */
    const val MANIFEST_TTL_MS = 10 * 60 * 1000L
}

/** Metadata paket Majmuk yang tersimpan di perangkat (DataStore `diqot_sholawat`). */
data class MajmukInstalledPack(
    val packId: String,
    val version: String,
    val sha256: String,
    val sizeBytes: Long,
    val releasedAt: String,
    val installedAtEpochMs: Long,
    val readingCount: Int,
    val passageCount: Int,
    val title: String,
    val notes: String,
    val updatedAt: String,
)

enum class MajmukPackStage { FetchingManifest, Downloading, Verifying, Merging }

/** Tugas unduh/perbarui paket konten yang sedang berjalan atau gagal. */
sealed interface MajmukPackTask {
    val packId: String

    data class Running(
        override val packId: String,
        val stage: MajmukPackStage,
        val bytesRead: Long = 0L,
        val totalBytes: Long = 0L,
    ) : MajmukPackTask {
        val fraction: Float?
            get() = if (totalBytes > 0L) {
                (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
    }

    data class Failed(
        override val packId: String,
        val message: String,
    ) : MajmukPackTask
}

/** Status tampilan satu paket konten Majmuk. */
data class MajmukPackUi(
    val descriptor: MajmukPackDescriptor,
    val installedVersion: String? = null,
    val installedAtEpochMs: Long? = null,
    val readingCount: Int = 0,
    val passageCount: Int = 0,
    val releasedAt: String = "",
    val updatedAt: String = "",
    val notes: String = "",
    /** true bila masih memakai aset bawaan aplikasi (belum pernah diperbarui dari manifest). */
    val bundledBaseline: Boolean = false,
    val latestVersion: String? = null,
    val updateAvailable: Boolean = false,
    val task: MajmukPackTask? = null,
    val latestManifest: id.far.diqot.core.nativebridge.MajmukPackManifestInfo? = null,
) {
    val packId: String get() = descriptor.packId
    val kind: SholawatKind get() = descriptor.kind
    val installed: Boolean get() = installedVersion != null
    val busy: Boolean get() = task is MajmukPackTask.Running
    val failed: MajmukPackTask.Failed? get() = task as? MajmukPackTask.Failed
}

/** Status seluruh paket konten Majmuk untuk UI hub, halaman kategori, dan Pengaturan. */
data class MajmukPacksUiState(
    val packs: Map<SholawatKind, MajmukPackUi> = emptyMap(),
    val autoUpdate: Boolean = true,
    val checking: Boolean = false,
) {
    fun forKind(kind: SholawatKind): MajmukPackUi =
        packs[kind] ?: MajmukPackUi(descriptor = MajmukPacks.forKind(kind))

    val updatesAvailableCount: Int get() = packs.values.count { it.updateAvailable }
}

/** Aksi paket konten Majmuk yang disediakan lapisan app. */
class MajmukPackActions(
    val install: (SholawatKind) -> Unit,
    val checkUpdates: (onResult: (Result<String>) -> Unit) -> Unit,
    val setAutoUpdate: (Boolean) -> Unit,
    val deletePack: (SholawatKind) -> Unit,
)
