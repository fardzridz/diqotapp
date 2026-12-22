package id.farfajr.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import id.farfajr.core.sholawat.BaitLayout
import id.farfajr.core.sholawat.SholawatBaitLine

private val BaitColumnGap = 16.dp
private val BaitAutoMinWidth = 560.dp
private val BaitLineSpacing = 12.dp
private val BaitHemistichSpacing = 2.dp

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
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val columnWidthPx = with(density) { ((maxWidth - BaitColumnGap).toPx() / 2f).toInt() }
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BaitLineSpacing),
            ) {
                lines.forEach { line ->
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BaitLineSpacing),
            ) {
                lines.forEach { line ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(BaitHemistichSpacing),
                    ) {
                        Text(
                            text = line.shadr,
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
