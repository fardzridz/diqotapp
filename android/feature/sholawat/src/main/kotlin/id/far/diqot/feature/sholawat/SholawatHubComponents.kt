package id.far.diqot.feature.sholawat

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
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotGlassCircleButton
import id.far.diqot.core.designsystem.components.DiqotGlassPillButton
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.designsystem.components.diqotPressScale
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.sholawat.MajmukPackUi

internal val hubKindOrder = listOf(
    SholawatKind.KitabMaulid,
    SholawatKind.MahallulQiyam,
    SholawatKind.Rotib,
    SholawatKind.YasinTahlil,
)

internal fun kindIcon(kind: SholawatKind): ImageVector = when (kind) {
    SholawatKind.Sholawat -> DiqotIcons.Book
    SholawatKind.KitabMaulid -> DiqotIcons.BookOpen
    SholawatKind.MahallulQiyam -> DiqotIcons.Sun
    SholawatKind.Rotib -> DiqotIcons.List
    SholawatKind.YasinTahlil -> DiqotIcons.Book
}

/**
 * Header hub ringkas: judul "Majmuk" + tombol Favorit.
 * Tombol kecil "Lanjut membaca" muncul di kiri tombol Favorit saat kartu resume disembunyikan.
 */
@Composable
internal fun HubHeader(
    favoriteCount: Int,
    onOpenFavorites: (() -> Unit)?,
    resumeTitle: String? = null,
    showResumeShortcut: Boolean = false,
    onRestoreResume: () -> Unit = {},
    onOpenSource: (() -> Unit)? = null,
) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Majmuk",
            style = MaterialTheme.typography.displayLarge,
            color = colors.textPrimary,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(DiqotSpacing.Sm))
        Row(
            modifier = Modifier.animateContentSize(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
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
                    DiqotGlassCircleButton(
                        icon = DiqotIcons.BookOpen,
                        contentDescription = "Tampilkan lanjut membaca $resumeTitle",
                        onClick = onRestoreResume,
                        size = 38.dp,
                        iconSize = 18.dp,
                    )
                }
            }
            if (onOpenSource != null) {
                DiqotGlassCircleButton(
                    icon = DiqotIcons.Info,
                    contentDescription = "Sumber & atribusi",
                    onClick = onOpenSource,
                    size = 38.dp,
                    iconSize = 18.dp,
                )
            }
            if (onOpenFavorites != null) {
                DiqotGlassPillButton(
                    text = if (favoriteCount > 0) favoriteCount.toString() else "Favorit",
                    icon = DiqotIcons.StarFilled,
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
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    DiqotCard(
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
                    .diqotPressScale(interaction, pressedScale = 0.985f)
                    .clip(DiqotShapes.Md)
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
                DiqotIconTile(
                    icon = DiqotIcons.Book,
                    size = DiqotIconTileSize.Small,
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    DiqotOverline(text = "Lanjut membaca")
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
                    .clip(DiqotShapes.Pill)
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
            DiqotPlainIconButton(
                icon = DiqotIcons.Close,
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
    updateAvailable: Boolean = false,
    installed: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DiqotShapes.Lg)
            .background(Brush.linearGradient(listOf(colors.heroTop, colors.heroBottom)))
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
            .padding(DiqotSpacing.CardPadding),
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
            Spacer(Modifier.height(DiqotSpacing.Sm))
            Text(
                text = when {
                    !installed -> "Belum terunduh · ketuk untuk unduh"
                    updateAvailable -> "$count sholawat · Pembaruan tersedia"
                    else -> "$count sholawat"
                },
                style = MaterialTheme.typography.labelMedium,
                color = colors.onHero,
            )
        }
        Spacer(Modifier.width(DiqotSpacing.Md))
        DiqotIconTile(
            icon = DiqotIcons.Book,
            size = DiqotIconTileSize.Hero,
            containerColor = colors.onHero.copy(alpha = 0.14f),
            tint = colors.accent,
        )
    }
}

/** Tile menu jenis bacaan ringkas (Kitab Maulid, Mahallul Qiyam, Rotib, Yasin & Tahlil). */
@Composable
internal fun HubKindTile(
    kind: SholawatKind,
    count: Int,
    pack: MajmukPackUi?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val info = kindInfo(kind)
    val subtitle = when {
        pack?.busy == true -> "Mengunduh paket…"
        count > 0 && pack?.updateAvailable == true -> "$count ${info.unitLabel} · Pembaruan tersedia"
        count > 0 && info.tagline.isBlank() -> "$count ${info.unitLabel}"
        count > 0 -> "$count ${info.unitLabel} · ${info.tagline}"
        pack?.installed == true -> "Paket terpasang · belum ada bacaan"
        else -> "Belum terunduh"
    }
    DiqotCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiqotIconTile(
                icon = kindIcon(kind),
                size = DiqotIconTileSize.Small,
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
