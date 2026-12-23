package id.far.diqot.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.sholawat.BaitLayout
import id.far.diqot.core.sholawat.SholawatBaitLine
import id.far.diqot.core.sholawat.applyKashida
import id.far.diqot.core.sholawat.kashidaSlotOffsets

private const val HEMISTICH_ORNAMENT = "\u06DE"
private val BaitColumnGap = 8.dp
private val BaitOrnamentWidth = 24.dp
private val BaitAutoMinWidth = 560.dp
private val BaitLineSpacing = 12.dp
private val BaitHemistichSpacing = 2.dp
private const val KASHIDA_MAX_PER_SLOT = 3
private const val KASHIDA_MAX_TOTAL = 18

/**
 * Render bait qasidah (shadr/ajuz) secara adaptif:
 * - [BaitLayout.Stacked]: shadr rata kanan, ajuz di bawahnya rata kiri.
 * - [BaitLayout.TwoColumn]: shadr di kolom kanan dan ajuz di kolom kiri (Row RTL).
 * - [BaitLayout.Auto]: dua kolom hanya bila lebar layar cukup dan kedua hemistich muat satu baris;
 *   selain itu bertingkat agar teks tidak terpotong/pecah di layar sempit atau font besar.
 */
@Composable
internal fun ReaderBaitBlock(
    lines: List<SholawatBaitLine>,
    style: TextStyle,
    layout: BaitLayout,
    kashida: Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val columnWidthPx = with(density) {
            ((maxWidth - BaitColumnGap * 2f - BaitOrnamentWidth).toPx() / 2f).toInt().coerceAtLeast(1)
        }
        val useTwoColumns = when (layout) {
            BaitLayout.TwoColumn -> true
            BaitLayout.Stacked -> false
            BaitLayout.Auto -> remember(lines, style, maxWidth, columnWidthPx, density) {
                if (maxWidth < BaitAutoMinWidth) {
                    false
                } else {
                    val paired = lines.filter { it.isPaired }
                    paired.isNotEmpty() && paired.all { line ->
                        fitsOnOneLine(measurer, line.shadr, style, columnWidthPx) &&
                            fitsOnOneLine(measurer, line.ajuz, style, columnWidthPx)
                    }
                }
            }
        }
        if (useTwoColumns) {
            val renderedLines = remember(lines, style, columnWidthPx, kashida, density) {
                if (!kashida) {
                    lines
                } else {
                    lines.map { line ->
                        line.copy(
                            shadr = fitWithKashida(measurer, line.shadr, style, columnWidthPx),
                            ajuz = if (line.isPaired) {
                                fitWithKashida(measurer, line.ajuz, style, columnWidthPx)
                            } else {
                                ""
                            },
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BaitLineSpacing),
            ) {
                renderedLines.forEach { line ->
                    if (line.isPaired) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(BaitColumnGap),
                            ) {
                                Text(
                                    text = line.shadr,
                                    style = style.copy(textAlign = TextAlign.Right),
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier.width(BaitOrnamentWidth),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BaitOrnament(style)
                                }
                                Text(
                                    text = line.ajuz,
                                    style = style.copy(textAlign = TextAlign.Left),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        Text(
                            text = line.shadr,
                            style = style.copy(textAlign = TextAlign.Right),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else {
            val colors = DiqotTheme.colors
            val fonts = DiqotTheme.fonts
            val ornamentStyle = remember(style, colors, fonts) {
                SpanStyle(
                    fontFamily = fonts.arabicReading,
                    fontSize = style.fontSize * 0.68f,
                    fontWeight = FontWeight.Normal,
                    color = colors.textTertiary,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BaitLineSpacing),
            ) {
                lines.forEach { line ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(BaitHemistichSpacing),
                    ) {
                        val shadrText = remember(line.shadr, line.isPaired, ornamentStyle) {
                            buildAnnotatedString {
                                append(line.shadr)
                                if (line.isPaired) {
                                    append(" ")
                                    withStyle(ornamentStyle) { append(HEMISTICH_ORNAMENT) }
                                }
                            }
                        }
                        Text(
                            text = shadrText,
                            style = style.copy(textAlign = TextAlign.Right),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (line.isPaired) {
                            Text(
                                text = line.ajuz,
                                style = style.copy(textAlign = TextAlign.Left),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Ornamen pemisah hemistich `۞` (U+06DE) di antara dua kolom shadr dan ajuz. */
@Composable
private fun BaitOrnament(baseStyle: TextStyle) {
    val colors = DiqotTheme.colors
    val fonts = DiqotTheme.fonts
    val ornamentStyle = remember(baseStyle, colors, fonts) {
        baseStyle.copy(
            fontFamily = fonts.arabicReading,
            fontSize = baseStyle.fontSize * 0.68f,
            lineHeight = baseStyle.fontSize * 1.35f,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            color = colors.textTertiary,
        )
    }
    Text(
        text = HEMISTICH_ORNAMENT,
        style = ornamentStyle,
        maxLines = 1,
    )
}

private fun fitsOnOneLine(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    maxWidthPx: Int,
): Boolean {
    if (text.isBlank()) return true
    val measured = measurer.measure(
        text = text,
        style = style,
        softWrap = false,
    )
    return measured.size.width <= maxWidthPx
}

/**
 * Tarik baris hemistich dengan tatweel kashida secukupnya agar lebarnya mendekati lebar kolom,
 * tanpa melebihi lebar kolom (supaya tidak turun baris). Hanya dipakai untuk string tampilan;
 * teks asli di model/backup tidak berubah.
 */
private fun fitWithKashida(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    maxWidthPx: Int,
): String {
    if (text.isBlank() || maxWidthPx <= 0) return text
    val baseWidth = measurer.measure(text = text, style = style, softWrap = false).size.width
    if (baseWidth >= maxWidthPx) return text
    val slots = kashidaSlotOffsets(text)
    if (slots.isEmpty()) return text
    val counts = IntArray(slots.size)
    val blocked = BooleanArray(slots.size)
    var best = text
    var added = 0
    var cursor = 0
    while (added < KASHIDA_MAX_TOTAL) {
        var progressed = false
        var attempts = 0
        while (attempts < slots.size && added < KASHIDA_MAX_TOTAL) {
            val index = cursor % slots.size
            cursor++
            attempts++
            if (blocked[index] || counts[index] >= KASHIDA_MAX_PER_SLOT) continue
            counts[index]++
            val candidate = applyKashida(text, slots, counts)
            val width = measurer.measure(text = candidate, style = style, softWrap = false).size.width
            if (width <= maxWidthPx) {
                best = candidate
                added++
                progressed = true
                if (width >= maxWidthPx - 1) return best
                break
            } else {
                counts[index]--
                blocked[index] = true
            }
        }
        if (!progressed) break
    }
    return best
}
