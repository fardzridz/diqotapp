package id.farfajr.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme

/**
 * Tombol ikon bulat kaca Liquid Glass (back, info, settings).
 * Target sentuh 48 dp; lingkaran visual 42 dp; lensa + highlight + deformasi tekan LiquidButton.
 */
@Composable
fun FarFajrGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color = FarFajrTheme.colors.textPrimary,
) {
    val haptic = rememberHapticTick()
    var iconTrigger by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    Box(
        modifier = modifier
            .size(FarFajrSpacing.TouchTargetMin)
            .clip(FarFajrShapes.Circle)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = {
                    iconTrigger++
                    haptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        FarFajrGlassSurface(
            modifier = Modifier.size(size),
            shape = FarFajrShapes.Circle,
            interactiveHighlight = highlight,
            contentAlignment = Alignment.Center,
        ) {
            FarFajrAnimatedIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
                trigger = iconTrigger,
            )
        }
    }
}

/** Pill kaca Liquid Glass berisi ikon + label (mis. "Majelis", "Lokasi", "Buku Sholawat"). */
@Composable
fun FarFajrGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    var iconTrigger by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val shape = FarFajrShapes.Pill
    Box(
        modifier = modifier
            .heightIn(min = FarFajrSpacing.TouchTargetMin)
            .clip(shape)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = {
                    iconTrigger++
                    haptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        FarFajrGlassSurface(
            modifier = Modifier.height(42.dp),
            shape = shape,
            interactiveHighlight = highlight,
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    FarFajrAnimatedIcon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                        trigger = iconTrigger,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
