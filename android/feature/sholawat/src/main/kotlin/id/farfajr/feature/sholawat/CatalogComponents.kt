package id.farfajr.feature.sholawat

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrCircleArrow
import id.farfajr.core.designsystem.components.FarFajrGlassPillButton
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrTag
import id.farfajr.core.designsystem.components.FarFajrTextButton
import id.farfajr.core.nativebridge.SholawatPackageInfo
import id.farfajr.core.nativebridge.SholawatReadingSummary
import id.farfajr.core.nativebridge.SholawatVerification
import id.farfajr.core.sholawat.SholawatHistoryEntry

@Composable
internal fun CatalogHeader(onOpenMajelis: () -> Unit) {
    val colors = FarFajrTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FarFajrOverline(
                text = "Buku Sholawat Nusantara",
                modifier = Modifier.weight(1f),
            )
            FarFajrGlassPillButton(
                text = "Majelis",
                icon = FarFajrIcons.List,
                onClick = onOpenMajelis,
            )
        }
        Text(
            text = "Sholawat",
            style = MaterialTheme.typography.displayLarge,
            color = colors.textPrimary,
        )
        Text(
            text = "Arab, latin, dan terjemahan. Tersimpan offline.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
    }
}

/** Tab kategori teks polos ala Auvalys Home, dengan titik aksen yang muncul untuk tab aktif. */
@Composable
internal fun CategoryTextTabs(
    filters: List<Pair<CatalogFilter, String>>,
    selected: CatalogFilter,
    onSelect: (CatalogFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xl),
    ) {
        items(filters, key = { it.first.key() }) { (candidate, label) ->
            val isSelected = candidate == selected
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                label = "categoryTabColor",
            )
            val dotScale by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 520f),
                label = "categoryTabDot",
            )
            Column(
                modifier = Modifier
                    .heightIn(min = FarFajrSpacing.TouchTargetMin)
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        onClick = { onSelect(candidate) },
                    )
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.W700 else FontWeight.W500,
                    color = textColor,
                    maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                            alpha = dotScale
                        }
                        .clip(CircleShape)
                        .background(colors.accent),
                )
            }
        }
    }
}

@Composable
internal fun ResumeReadingCard(
    entry: SholawatHistoryEntry,
    summary: SholawatReadingSummary,
    onOpen: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FarFajrOverline(
                text = "Lanjut membaca",
                modifier = Modifier.weight(1f),
            )
            FarFajrTextButton(
                text = "Riwayat",
                onClick = onOpenHistory,
                color = colors.textSecondary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(FarFajrRadius.Md))
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(vertical = FarFajrSpacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FarFajrIconTile(icon = FarFajrIcons.Book)
            Spacer(Modifier.width(FarFajrSpacing.Md))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${summary.category.label} · dibuka ${formatRelativeTime(entry.lastOpenedAtEpochMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.width(FarFajrSpacing.Sm))
            FarFajrCircleArrow(
                icon = FarFajrIcons.ChevronRight,
                contentDescription = "Lanjut membaca ${summary.title}",
                onClick = onOpen,
            )
        }
    }
}

@Composable
internal fun CatalogResultsHeader(query: String, filter: CatalogFilter, count: Int) {
    val colors = FarFajrTheme.colors
    val title = when {
        query.isNotBlank() -> "Hasil pencarian"
        filter == CatalogFilter.All -> "Semua bacaan"
        filter == CatalogFilter.Favorites -> "Favorit"
        filter is CatalogFilter.Category -> filter.category.label
        else -> "Bacaan"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$count bacaan",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
internal fun ReadingCard(
    summary: SholawatReadingSummary,
    isFavorite: Boolean,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val fonts = FarFajrTheme.fonts
    FarFajrCard(
        onClick = onClick,
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FarFajrOverline(text = summary.category.label)
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = summary.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(FarFajrSpacing.Md))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isFavorite) {
                    Icon(
                        imageVector = FarFajrIcons.StarFilled,
                        contentDescription = "Favorit",
                        tint = colors.accentText,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = summary.arabicTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = fonts.arabicUi,
                        fontSize = 20.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Normal,
                        textDirection = TextDirection.Rtl,
                        textAlign = TextAlign.Right,
                    ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 112.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${summary.passageCount} potongan",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
            when (summary.verification) {
                SholawatVerification.Draft -> FarFajrTag(
                    text = "Draf, belum direview",
                    containerColor = colors.surfaceMuted,
                    contentColor = colors.textSecondary,
                )
                SholawatVerification.Reviewed -> FarFajrTag(
                    text = "Sudah ditinjau",
                    containerColor = colors.accentSoft,
                    contentColor = colors.accentText,
                )
                SholawatVerification.Verified -> FarFajrTag(
                    text = "Terverifikasi",
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                )
            }
        }
    }
}

@Composable
internal fun CurationCard(info: SholawatPackageInfo, onOpenSource: () -> Unit) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        color = colors.surfaceMuted,
        elevated = false,
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
    ) {
        FarFajrOverline(text = "Edisi awal · Draf")
        Text(
            text = "Konten masih dalam kurasi",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Text(
            text = info.notes,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Text(
            text = "${info.packageVersion} · ${info.readingCount} bacaan · ${info.passageCount} potongan",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
        FarFajrTextButton(
            text = "Sumber & atribusi",
            onClick = onOpenSource,
            color = colors.textPrimary,
            modifier = Modifier.align(Alignment.End),
        )
    }
}
