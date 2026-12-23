package id.far.diqot.core.sholawat

/** Satu baris bait qasidah: [shadr] (hemistich pertama/kanan) dan [ajuz] (hemistich kedua/kiri). */
data class SholawatBaitLine(
    val shadr: String,
    val ajuz: String = "",
) {
    val isPaired: Boolean get() = ajuz.isNotBlank()
}

private val HEMISTICH_SEPARATOR = Regex("[\\u06DE*|]")

/**
 * Pecah teks Arab menjadi baris bait (shadr/ajuz) bila mengandung pemisah hemistich:
 * `۞` (U+06DE, dipakai draf Burdah/Simtudduror/Ya Nabi), `*`, atau `|`.
 *
 * - Dipisah per baris baru lebih dulu; tiap baris dipecah pada pemisah.
 * - Baris tanpa pemisah di dalam passage yang punya bait tetap dipertahankan sebagai baris tunggal
 *   (`ajuz` kosong).
 * - Teks prosa tanpa pemisah mengembalikan daftar kosong agar tetap dirender sebagai paragraf biasa.
 */
fun splitArabicHemistichs(raw: String): List<SholawatBaitLine> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return emptyList()
    if (!trimmed.contains('\u06DE') && !trimmed.contains('*') && !trimmed.contains('|')) {
        return emptyList()
    }
    val lines = trimmed.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split(HEMISTICH_SEPARATOR)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            when {
                parts.isEmpty() -> null
                parts.size == 1 -> SholawatBaitLine(shadr = parts[0], ajuz = "")
                else -> SholawatBaitLine(
                    shadr = parts.first(),
                    ajuz = parts.drop(1).joinToString(" "),
                )
            }
        }
    return if (lines.any { it.isPaired }) lines else emptyList()
}
