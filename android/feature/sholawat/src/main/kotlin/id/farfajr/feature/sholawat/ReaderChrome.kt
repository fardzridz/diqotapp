package id.farfajr.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrGlassPillButton
import id.farfajr.core.designsystem.components.FarFajrGlassSurface
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.FarFajrSlider
import id.farfajr.core.designsystem.components.FarFajrTextButton
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.sholawat.ReaderPreferences
import id.farfajr.core.sholawat.SholawatBookmark
import java.util.Locale

@Composable
internal fun ReaderTopBar(
    title: String,
    subtitle: String,
    isFavorite: Boolean,
    hasBookmarks: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onEnterFullscreen: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FarFajrSpacing.Sm, vertical = FarFajrSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FarFajrGlassCircleButton(
            icon = FarFajrIcons.ArrowLeft,
            contentDescription = "Kembali ke katalog",
            onClick = onBack,
        )
        Spacer(Modifier.width(FarFajrSpacing.Sm))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(FarFajrSpacing.Xs))
        FarFajrGlassSurface(
            shape = RoundedCornerShape(FarFajrRadius.Pill),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FarFajrPlainIconButton(
                    icon = if (isFavorite) FarFajrIcons.StarFilled else FarFajrIcons.StarOutline,
                    contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                    onClick = onToggleFavorite,
                    tint = if (isFavorite) colors.accentText else colors.textPrimary,
                    iconSize = 19.dp,
                )
                FarFajrPlainIconButton(
                    icon = if (hasBookmarks) FarFajrIcons.BookmarkFilled else FarFajrIcons.BookmarkOutline,
                    contentDescription = "Bookmark bacaan",
                    onClick = onOpenBookmarks,
                    tint = if (hasBookmarks) colors.accentText else colors.textPrimary,
                    iconSize = 19.dp,
                )
                FarFajrPlainIconButton(
                    icon = FarFajrIcons.Expand,
                    contentDescription = "Masuk layar penuh",
                    onClick = onEnterFullscreen,
                    iconSize = 19.dp,
                )
            }
        }
    }
}

@Composable
internal fun BookmarkResumeBar(bookmark: SholawatBookmark, onJump: () -> Unit) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FarFajrSpacing.ScreenMargin, vertical = FarFajrSpacing.Xs)
            .clip(RoundedCornerShape(FarFajrRadius.Pill))
            .background(colors.surfaceMuted)
            .padding(start = FarFajrSpacing.Md, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = FarFajrIcons.BookmarkFilled,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(FarFajrSpacing.Sm))
        Text(
            text = "Bookmark · ${bookmark.sectionTitle} · potongan ${bookmark.passageIndex + 1}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        FarFajrTextButton(
            text = "Buka",
            onClick = onJump,
            color = colors.textPrimary,
        )
    }
}

@Composable
internal fun SpeedControlRow(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    var draft by remember(speed) { mutableFloatStateOf(speed) }
    FarFajrGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(FarFajrRadius.Pill),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FarFajrSpacing.Lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Kecepatan",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            FarFajrSlider(
                value = draft,
                onValueChange = { draft = it },
                onValueChangeFinished = { onSpeedChange(draft) },
                valueRange = ReaderPreferences.AUTO_SCROLL_SPEED_RANGE,
                steps = 4,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = FarFajrSpacing.Sm),
            )
            Text(
                text = String.format(Locale.US, "%.1fx", draft),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
internal fun ReaderControlBar(
    autoScrollPlaying: Boolean,
    onToggleAutoScroll: () -> Unit,
    onOpenDisplaySheet: () -> Unit,
    majelisPosition: String?,
    hasPrev: Boolean,
    hasNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    FarFajrGlassSurface(
        shape = RoundedCornerShape(FarFajrRadius.Pill),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FarFajrSpacing.Sm, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (majelisPosition != null) {
                FarFajrPlainIconButton(
                    icon = FarFajrIcons.ChevronLeft,
                    contentDescription = "Bacaan sebelumnya",
                    onClick = onPrev,
                    enabled = hasPrev,
                    iconSize = 22.dp,
                )
            }
            Box(
                modifier = Modifier
                    .size(FarFajrSpacing.TouchTargetMin)
                    .clip(CircleShape)
                    .clickable(interactionSource = null, indication = null, role = Role.Button) {
                        haptic()
                        onToggleAutoScroll()
                    },
                contentAlignment = Alignment.Center,
            ) {
                val scope = rememberCoroutineScope()
                val highlight = remember(scope) { InteractiveHighlight(scope) }
                FarFajrGlassSurface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    interactiveHighlight = highlight,
                    surfaceColor = colors.primary.copy(alpha = 0.86f),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (autoScrollPlaying) FarFajrIcons.Pause else FarFajrIcons.Play,
                        contentDescription = if (autoScrollPlaying) "Jeda auto-scroll" else "Mulai auto-scroll",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(FarFajrSpacing.TouchTargetMin)
                    .clip(CircleShape)
                    .clickable(interactionSource = null, indication = null, role = Role.Button) {
                        haptic()
                        onOpenDisplaySheet()
                    },
                contentAlignment = Alignment.Center,
            ) {
                val scope = rememberCoroutineScope()
                val highlight = remember(scope) { InteractiveHighlight(scope) }
                FarFajrGlassSurface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    interactiveHighlight = highlight,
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
            if (majelisPosition != null) {
                Text(
                    text = majelisPosition,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = FarFajrSpacing.Xs),
                )
                FarFajrPlainIconButton(
                    icon = FarFajrIcons.ChevronRight,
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
    FarFajrGlassPillButton(
        text = "Keluar layar penuh",
        icon = FarFajrIcons.Collapse,
        onClick = onExit,
        modifier = modifier,
    )
}
