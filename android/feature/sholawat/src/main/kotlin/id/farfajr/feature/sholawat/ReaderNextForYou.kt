package id.farfajr.feature.sholawat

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrTag
import id.farfajr.core.sholawat.SholawatSuggestion
import androidx.compose.foundation.background

@Composable
internal fun ReaderNextForYouSection(
    suggestions: List<SholawatSuggestion>,
    onOpen: (SholawatSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = FarFajrSpacing.Lg, bottom = FarFajrSpacing.Xxl),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
    ) {
        FarFajrOverline(text = "BERIKUTNYA UNTUKMU")
        suggestions.forEachIndexed { index, suggestion ->
            FarFajrCard(
                onClick = { onOpen(suggestion) },
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = FarFajrSpacing.Md,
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
                            .clip(RoundedCornerShape(FarFajrRadius.Xs))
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
                    Spacer(Modifier.width(FarFajrSpacing.Sm))
                    FarFajrTag(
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
