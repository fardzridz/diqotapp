package id.far.diqot.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotTag
import id.far.diqot.core.sholawat.SholawatSuggestion
import androidx.compose.foundation.background

@Composable
internal fun ReaderNextForYouSection(
    suggestions: List<SholawatSuggestion>,
    onOpen: (SholawatSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = DiqotSpacing.Lg, bottom = DiqotSpacing.Xxl),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
    ) {
        DiqotOverline(text = "BERIKUTNYA UNTUKMU")
        suggestions.forEachIndexed { index, suggestion ->
            DiqotCard(
                onClick = { onOpen(suggestion) },
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = DiqotSpacing.Md,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(DiqotShapes.Xs)
                            .background(colors.iconTileContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            fontWeight = FontWeight.W700,
                            color = colors.iconTileTint,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = suggestion.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(DiqotSpacing.Sm))
                    DiqotTag(
                        text = if (suggestion.isCustom) {
                            "${suggestion.typeLabel} · Kustom"
                        } else {
                            suggestion.typeLabel
                        },
                    )
                }
            }
        }
    }
}
