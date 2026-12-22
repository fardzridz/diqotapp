package id.farfajr.feature.sholawat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrGlassPillButton
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.farFajrPressScale
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.nativebridge.SholawatKind

internal val hubKindOrder = listOf(
    SholawatKind.KitabMaulid,
    SholawatKind.MahallulQiyam,
    SholawatKind.Rotib,
    SholawatKind.YasinTahlil,
)

internal fun kindIcon(kind: SholawatKind): ImageVector = when (kind) {
    SholawatKind.Sholawat -> FarFajrIcons.Book
    SholawatKind.KitabMaulid -> FarFajrIcons.BookOpen
    SholawatKind.MahallulQiyam -> FarFajrIcons.Sun
    SholawatKind.Rotib -> FarFajrIcons.List
    SholawatKind.YasinTahlil -> FarFajrIcons.Book
}

/**
 * Header hub ringkas: judul "Sholawat" + tombol Favorit.
 * Tombol kecil "Lanjut membaca" muncul di kiri tombol Favorit saat kartu resume disembunyikan.
 */
@Composable
internal fun HubHeader(
    favoriteCount: Int,
    onOpenFavorites: (() -> Unit)?,
    resumeTitle: String? = null,
    showResumeShortcut: Boolean = false,
    onRestoreResume: () -> Unit = {},
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Sholawat",
            style = MaterialTheme.typography.displayLarge,
            color = colors.textPrimary,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(FarFajrSpacing.Sm))
        Row(
            modifier = Modifier.animateContentSize(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs),
        ) {
            if (resumeTitle != null) {
                AnimatedVisibility(
                    visible = showResumeShortcut,
                    enter = fadeIn(tween(200)) + scaleIn(
                        initialScale = 0.6f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
                    ),
                    exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.6f),
                ) {
                    FarFajrGlassCircleButton(
                        icon = FarFajrIcons.BookOpen,
                        contentDescription = "Tampilkan lanjut membaca $resumeTitle",
                        onClick = onRestoreResume,
                        size = 38.dp,
                        iconSize = 18.dp,
                    )
                }
            }
            if (onOpenFavorites != null) {
                FarFajrGlassPillButton(
                    text = if (favoriteCount > 0) favoriteCount.toString() else "Favorit",
                    icon = FarFajrIcons.StarFilled,
                    onClick = onOpenFavorites,
                    modifier = Modifier.semantics {
                        contentDescription = "Favorit, $favoriteCount tersimpan"
                    },
                )
            }
        }
    }
}

/** Kartu "Lanjut membaca" ringkas + Riwayat + tombol X untuk menyembunyikan kartu. */
@Composable
internal fun HubResumeCard(
    item: SholawatItemUi,
    subtitle: String,
    onOpen: () -> Unit,
    onOpenHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    FarFajrCard(
        contentPadding = PaddingValues(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .farFajrPressScale(interaction, pressedScale = 0.985f)
                    .clip(FarFajrShapes.Md)
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                    ) {
                        haptic()
                        onOpen()
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FarFajrIconTile(
                    icon = FarFajrIcons.Book,
                    size = 36.dp,
                    containerColor = colors.surfaceMuted,
                    tint = colors.textPrimary,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    FarFajrOverline(text = "Lanjut membaca")
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.typeLabel} · $subtitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(FarFajrShapes.Pill)
                    .clickable(role = Role.Button) {
                        haptic()
                        onOpenHistory()
                    }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Riwayat",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            FarFajrPlainIconButton(
                icon = FarFajrIcons.Close,
                contentDescription = "Sembunyikan lanjut membaca",
                onClick = onDismiss,
                tint = colors.textTertiary,
                iconSize = 18.dp,
            )
        }
    }
}

/** Kartu unggulan gradient jade "Sholawat Lengkap · Teks Hadroh". */
@Composable
internal fun HubFeaturedCard(
    count: Int,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FarFajrShapes.Lg)
            .background(Brush.linearGradient(listOf(colors.heroTop, colors.heroBottom)))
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
            .padding(FarFajrSpacing.CardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Sholawat Lengkap",
                style = MaterialTheme.typography.titleLarge,
                color = colors.onHero,
            )
            Text(
                text = "Teks Hadroh · Arab, lokal, suluk",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.heroMuted,
            )
            Spacer(Modifier.height(FarFajrSpacing.Sm))
            Text(
                text = "$count sholawat",
                style = MaterialTheme.typography.labelMedium,
                color = colors.heroAccent,
            )
        }
        Spacer(Modifier.width(FarFajrSpacing.Md))
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(FarFajrShapes.Lg)
                .background(colors.onHero.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = FarFajrIcons.Book,
                contentDescription = null,
                tint = colors.heroAccent,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/** Tile menu jenis bacaan ringkas (Kitab Maulid, Mahallul Qiyam, Rotib, Yasin & Tahlil). */
@Composable
internal fun HubKindTile(
    kind: SholawatKind,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val info = kindInfo(kind)
    val subtitle = when {
        count > 0 && info.tagline.isBlank() -> "$count ${info.unitLabel}"
        count > 0 -> "$count ${info.unitLabel} · ${info.tagline}"
        info.tagline.isBlank() -> "Menunggu kurasi"
        else -> "${info.tagline} · Menunggu kurasi"
    }
    FarFajrCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FarFajrIconTile(
                icon = kindIcon(kind),
                size = 30.dp,
                containerColor = colors.surfaceMuted,
                tint = colors.textPrimary,
                iconSize = 16.dp,
            )
            Spacer(Modifier.width(6.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = info.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                RightFadeMarqueeText(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
