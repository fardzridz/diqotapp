package id.far.diqot.core.designsystem.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.far.diqot.core.designsystem.DiqotElevation
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme

/**
 * Kartu utama diqot: permukaan solid, sudut kontinu 16 dp (`DiqotShapes.Lg`), padding 16 dp,
 * tanpa border, bayangan sangat tipis. Tekan = scale 0.985 + ripple + getar halus.
 * Untuk kartu kecil/nested yang memang lebih rapat, lewati `shape = DiqotShapes.Card` (12 dp).
 */
@Composable
fun DiqotCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = DiqotShapes.Lg,
    color: Color = DiqotTheme.colors.surface,
    elevated: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(DiqotSpacing.CardPadding),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(DiqotSpacing.Md),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DiqotTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val haptic = rememberHapticTick()
    var base = modifier.fillMaxWidth()
    if (elevated) {
        val shadowAlpha = if (colors.isDark) 0.28f else 0.05f
        base = base.shadow(
            elevation = if (colors.isDark) 4.dp else DiqotElevation.Card,
            shape = shape,
            ambientColor = colors.shadow.copy(alpha = shadowAlpha),
            spotColor = colors.shadow.copy(alpha = shadowAlpha * 1.2f),
            clip = false,
        )
    }
    base = base.clip(shape).background(color)
    if (onClick != null) {
        base = base
            .diqotPressScale(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            )
    }
    Column(
        modifier = base.padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

/**
 * Kartu grup untuk daftar baris (mis. Pengaturan): permukaan kartu utama tanpa padding dalam,
 * baris dipisah divider inset. Pengganti kanonik `SettingsGroupCard` lokal fitur.
 */
@Composable
fun DiqotGroupCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    DiqotCard(
        modifier = modifier,
        shape = DiqotShapes.Lg,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(0.dp),
        content = content,
    )
}

/** Garis pemisah halus di dalam kartu grup (bukan border). */
@Composable
fun DiqotInsetDivider(
    modifier: Modifier = Modifier,
    start: Dp = DiqotSpacing.Xl,
    end: Dp = DiqotSpacing.Xl,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = start, end = end),
        thickness = 0.8.dp,
        color = DiqotTheme.colors.divider,
    )
}

/** Label kecil gaya Auvalys (mis. "Buku Sholawat Nusantara", "Lanjut membaca") tanpa huruf kapital paksa. */
@Composable
fun DiqotOverline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = DiqotTheme.colors.textSecondary,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier,
    )
}

/**
 * Tile ikon jade: kotak `primary` + ikon `onPrimary` (putih di tema terang, ink di tema gelap).
 * Pemanggil tetap bisa override `containerColor`/`tint`/`brush` untuk kebutuhan khusus.
 * Gunakan skala resmi [DiqotIconTileSize]: Small 32, Medium 40, Large 48, Hero 60 dp.
 */
@Composable
fun DiqotIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = DiqotIconTileSize.Large,
    containerColor: Color = DiqotTheme.colors.iconTileContainer,
    tint: Color = DiqotTheme.colors.iconTileTint,
    iconSize: Dp = DiqotIconTileSize.iconSize(size),
    brush: Brush? = null,
) {
    val corner = DiqotIconTileSize.corner(size)
    val backgroundModifier = if (brush != null) {
        Modifier.background(brush)
    } else {
        Modifier.background(containerColor)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(DiqotShapes.rounded(corner))
            .then(backgroundModifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Lingkaran avatar/ikon besar dengan latar tonal; ikon mengikuti skala [DiqotIconTileSize]. */
@Composable
fun DiqotIconCircle(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    containerColor: Color = DiqotTheme.colors.surfaceMuted,
    tint: Color = DiqotTheme.colors.textSecondary,
    iconSize: Dp = when {
        size >= 64.dp -> 30.dp
        size >= DiqotIconTileSize.Large -> 24.dp
        size >= DiqotIconTileSize.Medium -> 20.dp
        else -> 18.dp
    },
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(DiqotShapes.Pill)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Tombol panah bulat gelap di pojok kartu (detail Auvalys "The year 2026"). */
@Composable
fun DiqotCircleArrow(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    containerColor: Color = DiqotTheme.colors.primary,
    contentColor: Color = DiqotTheme.colors.onPrimary,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptic = rememberHapticTick()
    Box(
        modifier = modifier
            .size(DiqotSpacing.TouchTargetMin)
            .clip(DiqotShapes.Pill)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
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
                .size(size)
                .diqotPressScale(interaction, pressedScale = 0.92f)
                .clip(DiqotShapes.Pill)
                .background(containerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Gaya teks angka besar (statistik) dengan angka tabular. */
@Composable
fun DiqotStatNumber(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.W700,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontFeatureSettings = "tnum",
        ),
        color = DiqotTheme.colors.textPrimary,
        modifier = modifier,
    )
}
