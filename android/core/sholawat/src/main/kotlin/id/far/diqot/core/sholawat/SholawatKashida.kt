package id.far.diqot.core.sholawat

/** Huruf Arab yang hanya menyambung ke kanan (tidak bisa menarik garis ke huruf berikutnya). */
private const val RIGHT_JOINING_ONLY = "اأإآٱدذرزوؤةى"

/** Huruf Arab yang tidak menyambung sama sekali. */
private const val NON_JOINING = "ء"

private const val TATWEEL = '\u0640'

private fun isArabicLetter(c: Char): Boolean =
    c in '\u0621'..'\u063A' ||
        c in '\u0641'..'\u064A' ||
        c in '\u066E'..'\u06D3' ||
        c in '\u06FA'..'\u06FF'

private fun isArabicBaseLetter(c: Char): Boolean = isArabicLetter(c) && c != TATWEEL

private fun isArabicMark(c: Char): Boolean {
    val type = Character.getType(c)
    return type == Character.NON_SPACING_MARK.toInt() ||
        type == Character.COMBINING_SPACING_MARK.toInt() ||
        type == Character.ENCLOSING_MARK.toInt()
}

/** Huruf bisa ditarik ke kiri (menyambung ke huruf sesudahnya): dual-joining. */
private fun canJoinLeft(c: Char): Boolean =
    isArabicLetter(c) && c != TATWEEL && c !in NON_JOINING && c !in RIGHT_JOINING_ONLY

/** Huruf menerima sambungan dari kanan: semua huruf Arab kecuali hamza berdiri. */
private fun canJoinRight(c: Char): Boolean =
    isArabicLetter(c) && c != TATWEEL && c !in NON_JOINING

private fun isLamAlifPair(first: Char, second: Char): Boolean =
    first == 'ل' && second in "اأإآٱ"

/**
 * Posisi (offset karakter pada [text], setelah klaster huruf + harakatnya) yang aman disisipi
 * tatweel kashida `ـ` (U+0640):
 * - hanya di antara huruf yang benar-benar menyambung (bukan setelah huruf right-joining);
 * - tidak memecah ligatur lam-alif (`لا`);
 * - tidak menyisipi kata yang memuat lafaz `الله` (termasuk `بالله`, `اللهم`, dll.).
 *
 * Mengembalikan daftar offset terurut; string asli tidak diubah.
 */
fun kashidaSlotOffsets(text: String): List<Int> {
    if (text.isEmpty()) return emptyList()
    val slots = ArrayList<Int>()
    var index = 0
    while (index < text.length) {
        if (!isArabicBaseLetter(text[index])) {
            index++
            continue
        }
        val bases = StringBuilder()
        val clusterEnds = ArrayList<Int>()
        var cursor = index
        while (cursor < text.length && isArabicBaseLetter(text[cursor])) {
            bases.append(text[cursor])
            cursor++
            while (cursor < text.length && isArabicMark(text[cursor])) cursor++
            clusterEnds += cursor
        }
        if (!bases.contains("الله")) {
            for (clusterIndex in 0 until clusterEnds.lastIndex) {
                val firstStart = if (clusterIndex == 0) index else clusterEnds[clusterIndex - 1]
                val secondStart = clusterEnds[clusterIndex]
                val first = text[firstStart]
                val second = text[secondStart]
                if (canJoinLeft(first) && canJoinRight(second) && !isLamAlifPair(first, second)) {
                    slots += clusterEnds[clusterIndex]
                }
            }
        }
        index = cursor
    }
    return slots
}

/**
 * Susun teks tampilan dengan menyisipkan sejumlah tatweel di setiap slot.
 * [counts] sejajar dengan [slotOffsets]; nilai 0 berarti tidak disisipi.
 */
fun applyKashida(text: String, slotOffsets: List<Int>, counts: IntArray): String {
    if (slotOffsets.isEmpty() || counts.isEmpty()) return text
    val slotByOffset = HashMap<Int, Int>(slotOffsets.size)
    slotOffsets.forEachIndexed { slotIndex, offset -> slotByOffset[offset] = slotIndex }
    val extra = counts.sumOf { it.coerceAtLeast(0) }
    if (extra == 0) return text
    val builder = StringBuilder(text.length + extra)
    for (index in text.indices) {
        builder.append(text[index])
        val slotIndex = slotByOffset[index + 1]
        if (slotIndex != null) {
            val count = if (slotIndex < counts.size) counts[slotIndex].coerceAtLeast(0) else 0
            repeat(count) { builder.append(TATWEEL) }
        }
    }
    return builder.toString()
}
