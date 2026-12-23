package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatBait

/** Satu baris bait qasidah: [shadr] (hemistich pertama/kanan) dan [ajuz] (hemistich kedua/kiri). */
data class SholawatBaitLine(
    val shadr: String,
    val ajuz: String = "",
) {
    val isPaired: Boolean get() = ajuz.isNotBlank()
}

/**
 * Ubah bait dari paket (skema v3) menjadi baris shadr/ajuz bila kedua hemistich tersedia.
 * Bait tanpa `ajuz` (prosa/salawat utuh atau satu baris) mengembalikan daftar kosong agar
 * dirender sebagai satu kolom biasa.
 */
fun SholawatBait.toBaitLines(): List<SholawatBaitLine> {
    val left = shadr.trim()
    val right = ajuz.trim()
    return if (left.isNotEmpty() && right.isNotEmpty()) {
        listOf(SholawatBaitLine(shadr = left, ajuz = right))
    } else {
        emptyList()
    }
}
