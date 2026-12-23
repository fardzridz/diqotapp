package id.far.diqot.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme

/**
 * Tombol utama pill cair (LiquidButton dari Kyant0/AndroidLiquidGlass):
 * drawBackdrop efek vibrancy + blur + lens, InteractiveHighlight, deformasi tekan/geser,
 * highlight & shadow bawaan library. Permukaan diberi sedikit transparansi agar lensa terlihat.
 */
@Composable
fun DiqotPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    containerColor: Color = DiqotTheme.colors.primary,
    contentColor: Color = DiqotTheme.colors.onPrimary,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    var iconTrigger by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val shape = DiqotShapes.Pill
    val background = if (enabled) containerColor else colors.surfaceMuted
    val foreground = if (enabled) contentColor else colors.textTertiary
    val interactive = enabled && !loading
    val surface: DrawScope.() -> Unit = remember(background, enabled) {
        { drawRect(background.copy(alpha = if (enabled) 0.86f else 0.92f)) }
    }

    DiqotGlassSurface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = interactive,
                role = Role.Button,
                onClick = {
                    iconTrigger++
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
            modifier = Modifier.padding(horizontal = DiqotSpacing.Xxl, vertical = DiqotSpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = foreground,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(DiqotSpacing.Sm))
            } else if (icon != null) {
                DiqotAnimatedIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(19.dp),
                    trigger = iconTrigger,
                )
                Spacer(Modifier.width(DiqotSpacing.Sm))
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
fun DiqotTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = DiqotTheme.colors.primaryContainer,
    contentColor: Color = DiqotTheme.colors.onPrimaryContainer,
    minHeight: Dp = 48.dp,
    horizontalPadding: Dp = DiqotSpacing.Xl,
) {
    val haptic = rememberHapticTick()
    var iconTrigger by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val shape = DiqotShapes.Pill
    val foreground = if (enabled) contentColor else contentColor.copy(alpha = 0.38f)
    val surface: DrawScope.() -> Unit = remember(containerColor) {
        { drawRect(containerColor.copy(alpha = 0.72f)) }
    }

    DiqotGlassSurface(
        modifier = modifier
            .heightIn(min = minHeight)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    iconTrigger++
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
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = DiqotSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                DiqotAnimatedIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(18.dp),
                    trigger = iconTrigger,
                )
                Spacer(Modifier.width(DiqotSpacing.Sm))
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
fun DiqotTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = DiqotTheme.colors.primary,
    icon: ImageVector? = null,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    var iconTrigger by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val shape = DiqotShapes.Pill
    val foreground = if (enabled) color else color.copy(alpha = 0.38f)
    val surface: DrawScope.() -> Unit = remember(colors.surface) {
        { drawRect(colors.surface.copy(alpha = 0.58f)) }
    }
    DiqotGlassSurface(
        modifier = modifier
            .heightIn(min = DiqotSpacing.TouchTargetMin)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    iconTrigger++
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
            modifier = Modifier.padding(horizontal = DiqotSpacing.Md, vertical = DiqotSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                DiqotAnimatedIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(17.dp),
                    trigger = iconTrigger,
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
fun DiqotTag(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = DiqotTheme.colors.surfaceMuted,
    contentColor: Color = DiqotTheme.colors.textSecondary,
) {
    Row(
        modifier = modifier
            .clip(DiqotShapes.Pill)
            .background(containerColor)
            .padding(horizontal = DiqotSpacing.Md, vertical = 5.dp),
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

/**
 * Chip filter/pilihan/aksi standar diqot: visual pill 36 dp di dalam area sentuh 48 dp,
 * state terpilih, ikon opsional beranimasi, ripple + press scale + getar.
 * Menggantikan pill buatan fitur (jenis bacaan, target tasbih, tag aktif, reset).
 */
@Composable
fun DiqotFilterChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    trailingIconContentDescription: String? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
    role: Role = Role.RadioButton,
    contentDescription: String? = null,
    iconSize: Dp = 14.dp,
    fillWidth: Boolean = false,
) {
    val colors = DiqotTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val haptic = rememberHapticTick()
    var iconTrigger by remember { mutableIntStateOf(0) }
    val background by animateColorAsState(
        targetValue = containerColor ?: if (selected) colors.primary else colors.surfaceMuted,
        label = "chipContainer",
    )
    val foreground by animateColorAsState(
        targetValue = contentColor ?: if (selected) colors.onPrimary else colors.textPrimary,
        label = "chipContent",
    )
    val handleClick: () -> Unit = {
        iconTrigger++
        haptic()
        onClick()
    }
    val interactionModifier = if (role == Role.Button) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            enabled = enabled,
            role = role,
            onClick = handleClick,
        )
    } else {
        Modifier.selectable(
            selected = selected,
            interactionSource = interaction,
            indication = LocalIndication.current,
            enabled = enabled,
            role = role,
            onClick = handleClick,
        )
    }
    Box(
        modifier = modifier
            .heightIn(min = DiqotSpacing.TouchTargetMin)
            .diqotPressScale(interaction, enabled = enabled, pressedScale = 0.96f)
            .clip(DiqotShapes.Pill)
            .then(interactionModifier)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            }
            .alpha(if (enabled) 1f else 0.45f),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = 36.dp)
                .clip(DiqotShapes.Pill)
                .background(background)
                .padding(horizontal = DiqotSpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (fillWidth) Arrangement.Center else Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                DiqotAnimatedIcon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(iconSize),
                    trigger = iconTrigger,
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.W700 else FontWeight.W500,
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(6.dp))
                DiqotAnimatedIcon(
                    imageVector = trailingIcon,
                    contentDescription = trailingIconContentDescription,
                    tint = foreground,
                    modifier = Modifier.size(iconSize),
                    trigger = iconTrigger,
                )
            }
        }
    }
}

/** Tombol ikon bulat tonal (target sentuh 48 dp, lingkaran visual 36 dp). */
@Composable
fun DiqotCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = DiqotTheme.colors.surfaceMuted,
    contentColor: Color = DiqotTheme.colors.textPrimary,
    iconSize: Dp = 18.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptic = rememberHapticTick()
    var iconTrigger by remember { mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .size(DiqotSpacing.TouchTargetMin)
            .clip(DiqotShapes.Circle)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    iconTrigger++
                    haptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .diqotPressScale(interaction, enabled = enabled, pressedScale = 0.9f)
                .clip(DiqotShapes.Circle)
                .background(containerColor),
            contentAlignment = Alignment.Center,
        ) {
            DiqotAnimatedIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier
                    .size(iconSize)
                    .alpha(if (enabled) 1f else 0.35f),
                trigger = iconTrigger,
            )
        }
    }
}

/** Tombol ikon polos tanpa latar (target sentuh 48 dp). */
@Composable
fun DiqotPlainIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = DiqotTheme.colors.textPrimary,
    iconSize: Dp = 22.dp,
) {
    val haptic = rememberHapticTick()
    var iconTrigger by remember { mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .size(DiqotSpacing.TouchTargetMin)
            .clip(DiqotShapes.Circle)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    iconTrigger++
                    haptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        DiqotAnimatedIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .alpha(if (enabled) 1f else 0.32f),
            trigger = iconTrigger,
        )
    }
}

/** Padding standar isi kartu. */
val CardContentPadding = PaddingValues(DiqotSpacing.CardPadding)
