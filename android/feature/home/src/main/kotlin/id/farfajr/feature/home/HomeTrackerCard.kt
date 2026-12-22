package id.farfajr.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.LocalFarFajrEffects
import id.farfajr.core.designsystem.components.FarFajrAnimatedIcon
import id.farfajr.core.designsystem.components.farFajrPressScale
import id.farfajr.core.designsystem.components.rememberHapticTick

/**
 * Prayer Tracker Card melayang di garis batas hero & content sheet.
 * Glassmorphism: `drawBackdrop` (vibrancy + blur 16 dp) di atas latar hero+sheet,
 * permukaan putih transparan, hairline putih 1 dp, bayangan lembut, radius pil 28 dp.
 * Teks utama + subtext di kiri; tombol ikon centang melingkar di kanan; seluruh kartu dapat di-tap.
 */
@Composable
internal fun HomeTrackerCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val fx = LocalFarFajrEffects.current
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    var iconTrigger by remember { mutableIntStateOf(0) }
    val shape = FarFajrShapes.rounded(28.dp)
    val cardHighlight: (() -> Highlight?)? = if (fx.highlight) {
        { Highlight.Default.copy(alpha = if (colors.isDark) 0.32f else 0.45f) }
    } else {
        null
    }
    val glassSurface: DrawScope.() -> Unit = remember(colors.surface, colors.isDark) {
        {
            drawRect(
                colors.surface.copy(alpha = if (colors.isDark) 0.62f else 0.60f)
            )
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .farFajrPressScale(interaction, pressedScale = 0.98f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    iconTrigger++
                    haptic()
                    onToggle()
                },
            )
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    if (fx.rich) vibrancy()
                    if (fx.blur) blur(16.dp.toPx())
                },
                highlight = cardHighlight,
                shadow = {
                    Shadow(
                        radius = 20.dp,
                        color = colors.shadow.copy(alpha = if (colors.isDark) 0.36f else 0.16f),
                    )
                },
                onDrawSurface = glassSurface,
                onDrawFront = {
                    drawOutline(
                        outline = shape.createOutline(size, layoutDirection, this),
                        color = colors.onHero.copy(alpha = if (colors.isDark) 0.22f else 0.55f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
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
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(FarFajrShapes.Circle)
                    .background(
                        if (checked) colors.heroAccent
                        else colors.surface.copy(alpha = if (colors.isDark) 0.18f else 0.72f)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                FarFajrAnimatedIcon(
                    imageVector = FarFajrIcons.Check,
                    contentDescription = if (checked) "Tandai belum sholat" else "Tandai sudah sholat",
                    tint = if (checked) colors.onAccent else colors.textPrimary,
                    modifier = Modifier.size(19.dp),
                    trigger = iconTrigger,
                )
            }
        }
    }
}
