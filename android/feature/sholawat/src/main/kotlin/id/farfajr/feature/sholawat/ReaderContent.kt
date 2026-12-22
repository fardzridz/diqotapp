package id.farfajr.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrTag
import id.farfajr.core.nativebridge.SholawatPackageInfo
import id.farfajr.core.nativebridge.SholawatPassage
import id.farfajr.core.nativebridge.SholawatReadingDetail
import id.farfajr.core.nativebridge.SholawatVerification
import id.farfajr.core.sholawat.ArabicReaderFont
import id.farfajr.core.sholawat.BaitLayout
import id.farfajr.core.sholawat.ReaderDisplayMode
import id.farfajr.core.sholawat.ReaderPreferences
import id.farfajr.core.sholawat.isCustomReading
import id.farfajr.core.sholawat.splitArabicHemistichs

internal sealed interface ReaderBlock {
    data object Header : ReaderBlock
    data class SectionHeader(val index: Int, val title: String) : ReaderBlock
    data class PassageItem(
        val flatIndex: Int,
        val passageNumberInSection: Int,
        val sectionTitle: String,
        val passage: SholawatPassage,
    ) : ReaderBlock

    data object SourceFooter : ReaderBlock
}

internal fun buildReaderBlocks(reading: SholawatReadingDetail): List<ReaderBlock> {
    val blocks = ArrayList<ReaderBlock>()
    blocks += ReaderBlock.Header
    var flatIndex = 0
    reading.sections.forEachIndexed { sectionIndex, section ->
        blocks += ReaderBlock.SectionHeader(index = sectionIndex, title = section.title)
        section.passages.forEachIndexed { passageIndex, passage ->
            blocks += ReaderBlock.PassageItem(
                flatIndex = flatIndex,
                passageNumberInSection = passageIndex + 1,
                sectionTitle = section.title,
                passage = passage,
            )
            flatIndex += 1
        }
    }
    blocks += ReaderBlock.SourceFooter
    return blocks
}

internal fun currentPassageForBlock(blockIndex: Int, blocks: List<ReaderBlock>): Int {
    val passageBlocks = blocks.filterIsInstance<ReaderBlock.PassageItem>()
    if (passageBlocks.isEmpty()) return 0
    val safeIndex = blockIndex.coerceIn(0, blocks.lastIndex)
    for (index in safeIndex until blocks.size) {
        val block = blocks[index]
        if (block is ReaderBlock.PassageItem) return block.flatIndex
    }
    return passageBlocks.last().flatIndex
}

internal data class ReaderTextStyles(
    val arabic: TextStyle,
    val latin: TextStyle,
    val translation: TextStyle,
)

@Composable
internal fun rememberReaderArabicFontFamily(prefs: ReaderPreferences): FontFamily {
    val fonts = FarFajrTheme.fonts
    return remember(prefs.arabicFont, fonts) {
        when (prefs.arabicFont) {
            ArabicReaderFont.Amiri -> fonts.arabicReading
            ArabicReaderFont.ScheherazadeNew -> fonts.arabicScheherazade
        }
    }
}

@Composable
internal fun rememberReaderTextStyles(prefs: ReaderPreferences): ReaderTextStyles {
    val colors = FarFajrTheme.colors
    val fonts = FarFajrTheme.fonts
    val arabicFamily = rememberReaderArabicFontFamily(prefs)
    return remember(prefs, colors, fonts, arabicFamily) {
        val arabicWeight = if (prefs.boldArabic) FontWeight.Bold else FontWeight.Normal
        val latinWeight = if (prefs.boldLatin) FontWeight.Bold else FontWeight.W400
        ReaderTextStyles(
            arabic = TextStyle(
                fontFamily = arabicFamily,
                fontWeight = arabicWeight,
                fontSize = prefs.arabicSizeSp.sp,
                lineHeight = (prefs.arabicSizeSp * 1.72f).sp,
                textDirection = TextDirection.Rtl,
                textAlign = TextAlign.Right,
                color = colors.textPrimary,
            ),
            latin = TextStyle(
                fontFamily = fonts.latin,
                fontWeight = latinWeight,
                fontSize = prefs.latinSizeSp.sp,
                lineHeight = (prefs.latinSizeSp * 1.62f).sp,
                color = colors.textSecondary,
            ),
            translation = TextStyle(
                fontFamily = fonts.latin,
                fontWeight = latinWeight,
                fontSize = prefs.latinSizeSp.sp,
                lineHeight = (prefs.latinSizeSp * 1.62f).sp,
                color = colors.textPrimary,
            ),
        )
    }
}

@Composable
internal fun ReaderHeader(
    reading: SholawatReadingDetail,
    arabicFontFamily: FontFamily = FarFajrTheme.fonts.arabicReading,
) {
    val colors = FarFajrTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = FarFajrSpacing.Sm, bottom = FarFajrSpacing.Xl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FarFajrOverline(text = reading.typeLabel())
            Spacer(Modifier.width(FarFajrSpacing.Sm))
            FarFajrTag(
                text = if (reading.isCustomReading) {
                    KUSTOM_VERIFICATION_LABEL
                } else {
                    when (reading.verification) {
                        SholawatVerification.Draft -> "Draf, belum direview"
                        SholawatVerification.Reviewed -> "Sudah ditinjau"
                        SholawatVerification.Verified -> "Terverifikasi"
                    }
                },
                containerColor = colors.surfaceMuted,
                contentColor = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(FarFajrSpacing.Md))
        Text(
            text = reading.title,
            style = MaterialTheme.typography.displayLarge,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = reading.author,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        if (reading.arabicTitle.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = reading.arabicTitle,
                style = TextStyle(
                    fontFamily = arabicFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 26.sp,
                    lineHeight = 42.sp,
                    textDirection = TextDirection.Rtl,
                    textAlign = TextAlign.Right,
                    color = colors.textPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun PassageBlock(
    passage: SholawatPassage,
    mode: ReaderDisplayMode,
    styles: ReaderTextStyles,
    baitLayout: BaitLayout,
    kashida: Boolean,
) {
    val hasArabic = passage.arabic.isNotBlank()
    val baitLines = remember(passage.arabic, hasArabic) {
        if (hasArabic) splitArabicHemistichs(passage.arabic) else emptyList()
    }
    // Teks non-Arab (mis. konten Lokal/Suluk) tetap tampil walau mode "Arab saja".
    val showLatin = passage.latin.isNotBlank() &&
        (mode != ReaderDisplayMode.ArabSaja || !hasArabic)
    val showTranslation = mode == ReaderDisplayMode.Lengkap && passage.translation.isNotBlank()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = FarFajrSpacing.Xxl),
    ) {
        if (hasArabic) {
            if (baitLines.isNotEmpty()) {
                ReaderBaitBlock(
                    lines = baitLines,
                    style = styles.arabic,
                    layout = baitLayout,
                    kashida = kashida,
                )
            } else {
                Text(
                    text = passage.arabic,
                    style = styles.arabic,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (showLatin) {
            if (hasArabic) Spacer(Modifier.height(FarFajrSpacing.Md))
            Text(
                text = passage.latin,
                style = styles.latin,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (showTranslation) {
            if (hasArabic || showLatin) Spacer(Modifier.height(10.dp))
            Text(
                text = passage.translation,
                style = styles.translation,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun SourceFooterCard(
    reading: SholawatReadingDetail,
    info: SholawatPackageInfo,
    originalTitle: String,
) {
    val colors = FarFajrTheme.colors
    val custom = reading.isCustomReading
    FarFajrCard(
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
    ) {
        Text(
            text = "Sumber & atribusi",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        MetaRow(
            label = "Penyusun / penisbatan",
            value = if (custom) "Konten pribadi pengguna" else reading.author,
        )
        MetaRow(label = "Sumber teks", value = if (custom) "-" else reading.source)
        MetaRow(label = "Atribusi", value = if (custom) "-" else reading.attribution)
        MetaRow(label = "Lisensi", value = if (custom) "-" else reading.license)
        if (originalTitle.isNotBlank() && originalTitle != reading.title) {
            MetaRow(label = "Judul asli", value = originalTitle)
        }
        MetaRow(
            label = "Status konten",
            value = if (custom) {
                KUSTOM_VERIFICATION_LABEL
            } else {
                when (reading.verification) {
                    SholawatVerification.Draft -> "Draf, belum direview ahli"
                    SholawatVerification.Reviewed -> "Sudah ditinjau"
                    SholawatVerification.Verified -> "Terverifikasi"
                }
            },
        )
        if (custom) {
            Text(
                text = "Konten ini dibuat pengguna di perangkat ini dan bukan bagian dari paket konten terverifikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceMuted, RoundedCornerShape(FarFajrRadius.Md))
                    .padding(FarFajrSpacing.Md),
            )
        } else if (reading.verification == SholawatVerification.Draft) {
            Text(
                text = "Teks, transliterasi, dan terjemahan ini belum direview ahli. Gunakan sebagai draf bacaan, bukan rujukan tunggal.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceMuted, RoundedCornerShape(FarFajrRadius.Md))
                    .padding(FarFajrSpacing.Md),
            )
        }
        Text(
            text = "${info.title} · ${info.packageVersion} · ${info.readingCount} bacaan, ${info.passageCount} potongan",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    val colors = FarFajrTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
        )
    }
}
