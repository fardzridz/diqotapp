package id.far.diqot.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import id.far.diqot.core.designsystem.components.DiqotGlassCircleButton
import id.far.diqot.core.designsystem.components.DiqotGlassPillButton
import id.far.diqot.core.designsystem.components.DiqotGlassRecipe
import id.far.diqot.core.designsystem.components.DiqotGlassSurface
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.sholawat.SholawatBookmark

@Composable
internal fun ReaderTopBar(
    title: String,
    subtitle: String,
    isFavorite: Boolean,
    hasBookmarks: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenToc: () -> Unit,
) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DiqotSpacing.ScreenMargin, vertical = DiqotSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiqotGlassCircleButton(
            icon = DiqotIcons.ArrowLeft,
            contentDescription = "Kembali",
            onClick = onBack,
        )
        Spacer(Modifier.width(DiqotSpacing.Sm))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            RightFadeMarqueeText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.fillMaxWidth(),
            )
            RightFadeMarqueeText(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.width(DiqotSpacing.Xs))
        DiqotGlassSurface(
            shape = DiqotShapes.Pill,
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiqotPlainIconButton(
                    icon = if (isFavorite) DiqotIcons.StarFilled else DiqotIcons.StarOutline,
                    contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                    onClick = onToggleFavorite,
                    tint = if (isFavorite) colors.primary else colors.textPrimary,
                    iconSize = 19.dp,
                )
                DiqotPlainIconButton(
                    icon = if (hasBookmarks) DiqotIcons.BookmarkFilled else DiqotIcons.BookmarkOutline,
                    contentDescription = "Bookmark bacaan",
                    onClick = onOpenBookmarks,
                    tint = if (hasBookmarks) colors.primary else colors.textPrimary,
                    iconSize = 19.dp,
                )
                DiqotPlainIconButton(
                    icon = DiqotIcons.List,
                    contentDescription = "Daftar isi",
                    onClick = onOpenToc,
                    iconSize = 19.dp,
                )
            }
        }
    }
}

@Composable
internal fun BookmarkResumeBar(bookmark: SholawatBookmark, onJump: () -> Unit) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DiqotSpacing.ScreenMargin, vertical = DiqotSpacing.Xs)
            .clip(DiqotShapes.Pill)
            .background(colors.surfaceMuted)
            .padding(start = DiqotSpacing.Md, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = DiqotIcons.BookmarkFilled,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(DiqotSpacing.Sm))
        Text(
            text = "Bookmark · ${bookmark.sectionTitle} · potongan ${bookmark.passageIndex + 1}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        DiqotTextButton(
            text = "Buka",
            onClick = onJump,
        )
    }
}

@Composable
internal fun ReaderControlBar(
    onOpenDisplaySheet: () -> Unit,
    position: String?,
    hasPrev: Boolean,
    hasNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    DiqotGlassSurface(
        shape = DiqotShapes.Pill,
        recipe = DiqotGlassRecipe.Bar,
        surfaceColor = colors.glassNav,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DiqotSpacing.Sm, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (position != null) {
                DiqotPlainIconButton(
                    icon = DiqotIcons.ChevronLeft,
                    contentDescription = "Bacaan sebelumnya",
                    onClick = onPrev,
                    enabled = hasPrev,
                    iconSize = 22.dp,
                )
            }
            Box(
                modifier = Modifier
                    .size(DiqotSpacing.TouchTargetMin)
                    .clip(DiqotShapes.Circle)
                    .clickable(interactionSource = null, indication = null, role = Role.Button) {
                        haptic()
                        onOpenDisplaySheet()
                    },
                contentAlignment = Alignment.Center,
            ) {
                val scope = rememberCoroutineScope()
                val highlight = remember(scope) { InteractiveHighlight(scope) }
                DiqotGlassSurface(
                    modifier = Modifier.size(40.dp),
                    shape = DiqotShapes.Circle,
                    interactiveHighlight = highlight,
                    surfaceColor = colors.glassControlSelected,
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W600),
                        color = colors.textPrimary,
                        modifier = Modifier.semantics { contentDescription = "Tampilan bacaan" },
                    )
                }
            }
            if (position != null) {
                Text(
                    text = position,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = DiqotSpacing.Xs),
                )
                DiqotPlainIconButton(
                    icon = DiqotIcons.ChevronRight,
                    contentDescription = "Bacaan berikutnya",
                    onClick = onNext,
                    enabled = hasNext,
                    iconSize = 22.dp,
                )
            }
        }
    }
}

@Composable
internal fun FullscreenExitPill(onExit: () -> Unit, modifier: Modifier = Modifier) {
    DiqotGlassPillButton(
        text = "Keluar layar penuh",
        icon = DiqotIcons.Collapse,
        onClick = onExit,
        modifier = modifier,
    )
}
