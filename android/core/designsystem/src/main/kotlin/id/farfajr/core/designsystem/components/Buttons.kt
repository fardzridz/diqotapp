package id.farfajr.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme

/**
 * Tombol utama pill cair (LiquidButton dari Kyant0/AndroidLiquidGlass):
 * drawBackdrop efek vibrancy + blur + lens, InteractiveHighlight, deformasi tekan/geser,
 * highlight & shadow bawaan library. Permukaan diberi sedikit transparansi agar lensa terlihat.
 */
@Composable
fun FarFajrPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    containerColor: Color = FarFajrTheme.colors.primary,
    contentColor: Color = FarFajrTheme.colors.onPrimary,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val shape = RoundedCornerShape(FarFajrRadius.Pill)
    val background = if (enabled) containerColor else colors.surfaceMuted
    val foreground = if (enabled) contentColor else colors.textTertiary
    val interactive = enabled && !loading
    val surface: DrawScope.() -> Unit = remember(background, enabled) {
        { drawRect(background.copy(alpha = if (enabled) 0.86f else 0.92f)) }
    }

    FarFajrGlassSurface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = interactive,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            ),
        shape = shape,
        contentAlignment = Alignment.Center,
        interactiveHighlight = if (interactive) highlight else null,
        onDrawSurface = surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FarFajrSpacing.Xxl, vertical = FarFajrSpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = foreground,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(FarFajrSpacing.Sm))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(FarFajrSpacing.Sm))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = foreground,
                maxLines = 1,
            )
        }
    }
}

/** Tombol pill tonal cair (LiquidButton surfaceColor): aksi pendamping dengan lensa & deformasi. */
@Composable
fun FarFajrTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = FarFajrTheme.colors.surfaceMuted,
    contentColor: Color = FarFajrTheme.colors.textPrimary,
    minHeight: Dp = 48.dp,
    horizontalPadding: Dp = FarFajrSpacing.Xl,
) {
    val haptic = rememberHapticTick()
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val shape = RoundedCornerShape(FarFajrRadius.Pill)
    val foreground = if (enabled) contentColor else contentColor.copy(alpha = 0.38f)
    val surface: DrawScope.() -> Unit = remember(containerColor) {
        { drawRect(containerColor.copy(alpha = 0.72f)) }
    }

    FarFajrGlassSurface(
        modifier = modifier
            .heightIn(min = minHeight)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            ),
        shape = shape,
        contentAlignment = Alignment.Center,
        interactiveHighlight = if (enabled) highlight else null,
        onDrawSurface = surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = FarFajrSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(FarFajrSpacing.Sm))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = foreground,
                maxLines = 1,
            )
        }
    }
}

/**
 * Tombol teks LiquidButton (Kyant0/AndroidLiquidGlass) dengan permukaan kaca tipis:
 * efek vibrancy + blur 2 dp + lens 12/24 dp, InteractiveHighlight, dan deformasi tekan/geser.
 */
@Composable
fun FarFajrTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = FarFajrTheme.colors.textPrimary,
    icon: ImageVector? = null,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val shape = RoundedCornerShape(FarFajrRadius.Pill)
    val foreground = if (enabled) color else color.copy(alpha = 0.38f)
    val surface: DrawScope.() -> Unit = remember(colors.surface) {
        { drawRect(colors.surface.copy(alpha = 0.58f)) }
    }
    FarFajrGlassSurface(
        modifier = modifier
            .heightIn(min = FarFajrSpacing.TouchTargetMin)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            ),
        shape = shape,
        interactiveHighlight = if (enabled) highlight else null,
        onDrawSurface = surface,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FarFajrSpacing.Md, vertical = FarFajrSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = foreground,
                maxLines = 1,
            )
        }
    }
}

/** Label pill tonal non-interaktif (status, kategori, badge). */
@Composable
fun FarFajrTag(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = FarFajrTheme.colors.surfaceMuted,
    contentColor: Color = FarFajrTheme.colors.textSecondary,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(FarFajrRadius.Pill))
            .background(containerColor)
            .padding(horizontal = FarFajrSpacing.Md, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
        )
    }
}

/** Tombol ikon bulat tonal (target sentuh 48 dp, lingkaran visual 36 dp). */
@Composable
fun FarFajrCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = FarFajrTheme.colors.surfaceMuted,
    contentColor: Color = FarFajrTheme.colors.textPrimary,
    iconSize: Dp = 18.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptic = rememberHapticTick()
    Box(
        modifier = modifier
            .size(FarFajrSpacing.TouchTargetMin)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .farFajrPressScale(interaction, enabled = enabled, pressedScale = 0.9f)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier
                    .size(iconSize)
                    .alpha(if (enabled) 1f else 0.35f),
            )
        }
    }
}

/** Tombol ikon polos tanpa latar (target sentuh 48 dp). */
@Composable
fun FarFajrPlainIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = FarFajrTheme.colors.textPrimary,
    iconSize: Dp = 22.dp,
) {
    val haptic = rememberHapticTick()
    Box(
        modifier = modifier
            .size(FarFajrSpacing.TouchTargetMin)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .alpha(if (enabled) 1f else 0.32f),
        )
    }
}

/** Padding standar isi kartu. */
val CardContentPadding = PaddingValues(FarFajrSpacing.CardPadding)
