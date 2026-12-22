package id.farfajr.core.sholawat

import id.farfajr.core.nativebridge.SholawatJenis
import id.farfajr.core.nativebridge.SholawatKind
import id.farfajr.core.nativebridge.SholawatPassage
import id.farfajr.core.nativebridge.SholawatReadingDetail
import id.farfajr.core.nativebridge.SholawatSection
import id.farfajr.core.nativebridge.SholawatVerification

const val CUSTOM_READING_ID_PREFIX = "custom-"

fun isCustomReadingId(id: String): Boolean = id.startsWith(CUSTOM_READING_ID_PREFIX)

/** Bacaan detail sintetis untuk reader dari konten kustom (bukan bagian paket Rust). */
fun SholawatCustomReading.toReaderDetail(): SholawatReadingDetail {
    val isArabic = jenis == SholawatJenis.Arab
    val passage = SholawatPassage(
        arabic = if (isArabic) primaryText else "",
        latin = if (isArabic) latin else primaryText,
        translation = translation,
    )
    return SholawatReadingDetail(
        id = id,
        title = title,
        arabicTitle = "",
        kind = SholawatKind.Sholawat,
        jenis = jenis,
        summary = "",
        author = "Konten pribadi",
        source = "Konten kustom pengguna, bukan teks terverifikasi",
        attribution = "Dibuat pengguna di perangkat ini",
        license = "Konten pribadi pengguna",
        verification = SholawatVerification.Draft,
        tags = emptyList(),
        sectionCount = 1,
        passageCount = 1,
        sections = listOf(
            SholawatSection(
                title = if (isArabic) "Teks" else "Teks / Lirik",
                passages = listOf(passage),
            ),
        ),
    )
}

val SholawatReadingDetail.isCustomReading: Boolean get() = isCustomReadingId(id)
