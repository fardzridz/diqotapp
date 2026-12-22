package id.farfajr.core.designsystem.components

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
import id.farfajr.core.designsystem.FarFajrElevation
import id.farfajr.core.designsystem.FarFajrIconTileSize
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme

/**
 * Kartu utama far-fajr: permukaan solid, sudut kontinu 16 dp (`FarFajrShapes.Lg`), padding 16 dp,
 * tanpa border, bayangan sangat tipis. Tekan = scale 0.985 + ripple + getar halus.
 * Untuk kartu kecil/nested yang memang lebih rapat, lewati `shape = FarFajrShapes.Card` (12 dp).
 */
@Composable
fun FarFajrCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = FarFajrShapes.Lg,
    color: Color = FarFajrTheme.colors.surface,
    elevated: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(FarFajrSpacing.CardPadding),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(FarFajrSpacing.Md),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FarFajrTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val haptic = rememberHapticTick()
    var base = modifier.fillMaxWidth()
    if (elevated) {
        val shadowAlpha = if (colors.isDark) 0.28f else 0.05f
        base = base.shadow(
            elevation = if (colors.isDark) 4.dp else FarFajrElevation.Card,
            shape = shape,
            ambientColor = colors.shadow.copy(alpha = shadowAlpha),
            spotColor = colors.shadow.copy(alpha = shadowAlpha * 1.2f),
            clip = false,
        )
    }
    base = base.clip(shape).background(color)
    if (onClick != null) {
        base = base
            .farFajrPressScale(interaction, pressedScale = 0.985f)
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
fun FarFajrGroupCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    FarFajrCard(
        modifier = modifier,
        shape = FarFajrShapes.Lg,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(0.dp),
        content = content,
    )
}

/** Garis pemisah halus di dalam kartu grup (bukan border). */
@Composable
fun FarFajrInsetDivider(
    modifier: Modifier = Modifier,
    start: Dp = FarFajrSpacing.Xl,
    end: Dp = FarFajrSpacing.Xl,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = start, end = end),
        thickness = 0.8.dp,
        color = FarFajrTheme.colors.divider,
    )
}

/** Label kecil gaya Auvalys (mis. "Buku Sholawat Nusantara", "Lanjut membaca") tanpa huruf kapital paksa. */
@Composable
fun FarFajrOverline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = FarFajrTheme.colors.textSecondary,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier,
    )
}

/**
 * Tile ikon netral: kotak `surfaceMuted` + ikon ink (bukan blok abu gelap lagi).
 * Untuk emphasis/featured, pemanggil dapat memberi `containerColor = primary` + `tint = onPrimary`
 * atau jade lembut (`primaryContainer` + `onPrimaryContainer`); `brush` untuk gradien jade.
 * Gunakan skala resmi [FarFajrIconTileSize]: Small 32, Medium 40, Large 48, Hero 60 dp.
 */
@Composable
fun FarFajrIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = FarFajrIconTileSize.Large,
    containerColor: Color = FarFajrTheme.colors.iconTileContainer,
    tint: Color = FarFajrTheme.colors.iconTileTint,
    iconSize: Dp = FarFajrIconTileSize.iconSize(size),
    brush: Brush? = null,
) {
    val corner = FarFajrIconTileSize.corner(size)
    val backgroundModifier = if (brush != null) {
        Modifier.background(brush)
    } else {
        Modifier.background(containerColor)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(FarFajrShapes.rounded(corner))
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

/** Lingkaran avatar/ikon besar dengan latar tonal; ikon mengikuti skala [FarFajrIconTileSize]. */
@Composable
fun FarFajrIconCircle(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    containerColor: Color = FarFajrTheme.colors.surfaceMuted,
    tint: Color = FarFajrTheme.colors.textSecondary,
    iconSize: Dp = when {
        size >= 64.dp -> 30.dp
        size >= FarFajrIconTileSize.Large -> 24.dp
        size >= FarFajrIconTileSize.Medium -> 20.dp
        else -> 18.dp
    },
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(FarFajrShapes.Pill)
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
fun FarFajrCircleArrow(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    containerColor: Color = FarFajrTheme.colors.primary,
    contentColor: Color = FarFajrTheme.colors.onPrimary,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptic = rememberHapticTick()
    Box(
        modifier = modifier
            .size(FarFajrSpacing.TouchTargetMin)
            .clip(FarFajrShapes.Pill)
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
                .farFajrPressScale(interaction, pressedScale = 0.92f)
                .clip(FarFajrShapes.Pill)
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
fun FarFajrStatNumber(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.W700,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontFeatureSettings = "tnum",
        ),
        color = FarFajrTheme.colors.textPrimary,
        modifier = modifier,
    )
}
