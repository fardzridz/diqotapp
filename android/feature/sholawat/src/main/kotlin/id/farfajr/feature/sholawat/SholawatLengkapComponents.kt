package id.farfajr.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrGlassSurface
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.nativebridge.SholawatJenis
import id.farfajr.core.sholawat.SholawatListEntry
import id.farfajr.core.sholawat.UserTag
import id.farfajr.core.sholawat.tagDisplayName

/** Urutan chip jenis teks: Suluk, Arab, Lokal. */
internal val jenisChipOrder = listOf(SholawatJenis.Suluk, SholawatJenis.Arab, SholawatJenis.Lokal)

internal fun lengkapTabLabel(tab: SholawatLengkapTab): String = when (tab) {
    SholawatLengkapTab.Semua -> "Semua Sholawat"
    SholawatLengkapTab.Kumpulan -> "Kumpulan Kustom"
}

/** Tab Semua Sholawat / Kumpulan Kustom berupa pill Liquid Glass di bagian bawah layar. */
@Composable
internal fun SholawatLengkapTabs(
    selected: SholawatLengkapTab,
    onSelect: (SholawatLengkapTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    FarFajrGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(FarFajrRadius.Pill),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SholawatLengkapTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val icon = when (tab) {
                    SholawatLengkapTab.Semua -> FarFajrIcons.Book
                    SholawatLengkapTab.Kumpulan -> FarFajrIcons.Folder
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(FarFajrRadius.Pill))
                        .background(if (isSelected) colors.primary else Color.Transparent)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = {
                                haptic()
                                onSelect(tab)
                            },
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) colors.onPrimary else colors.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = lengkapTabLabel(tab),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.W700 else FontWeight.W500,
                        color = if (isSelected) colors.onPrimary else colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun JenisFilterChips(
    selected: SholawatJenis?,
    onSelect: (SholawatJenis?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options: List<Pair<SholawatJenis?, String>> = remember {
        listOf<Pair<SholawatJenis?, String>>(null to "Semua") + jenisChipOrder.map { it to it.label }
    }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(options, key = { it.first?.name ?: "semua" }) { (jenis, label) ->
            JenisPill(
                label = label,
                selected = jenis == selected,
                onClick = { onSelect(jenis) },
            )
        }
    }
}

@Composable
internal fun JenisChoiceChips(
    selected: SholawatJenis,
    onSelect: (SholawatJenis) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        jenisChipOrder.forEach { jenis ->
            JenisPill(
                label = jenis.label,
                selected = jenis == selected,
                onClick = { onSelect(jenis) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun JenisPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(FarFajrRadius.Pill))
            .background(if (selected) colors.primary else colors.surfaceMuted)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.W700 else FontWeight.W500,
            color = if (selected) colors.onPrimary else colors.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
internal fun ActiveTagChips(
    tags: List<UserTag>,
    onRemove: (String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(tags, key = { it.id }) { tag ->
            val label = tagDisplayName(tag.name)
            Row(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .background(colors.accentSoft)
                    .clickable(role = Role.Button) {
                        haptic()
                        onRemove(tag.id)
                    }
                    .padding(start = 10.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.W500,
                    color = colors.accentText,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = FarFajrIcons.Close,
                    contentDescription = "Lepas tag $label",
                    tint = colors.accentText,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        item(key = "reset") {
            Box(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .clickable(role = Role.Button) {
                        haptic()
                        onReset()
                    }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

/** Baris daftar bernomor ala Sholawat Lengkap: nomor, judul, badge jenis, bintang, pensil aksi. */
@Composable
internal fun SholawatLengkapRow(
    number: Int,
    entry: SholawatListEntry,
    tags: List<String>,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val jenis = entry.jenis
    FarFajrCard(
        onClick = onOpen,
        modifier = modifier,
        contentPadding = PaddingValues(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textTertiary,
                modifier = Modifier.width(22.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (jenis != null) {
                        Text(
                            text = jenis.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.W400,
                            ),
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    if (entry.isCustom) {
                        Text(
                            text = "Kustom",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.W400,
                            ),
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    if (tags.isNotEmpty()) {
                        Text(
                            text = tags.joinToString(" ") { tagDisplayName(it) },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.W400,
                            ),
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
            FarFajrPlainIconButton(
                icon = if (isFavorite) FarFajrIcons.StarFilled else FarFajrIcons.StarOutline,
                contentDescription = if (isFavorite) {
                    "Hapus ${entry.title} dari favorit"
                } else {
                    "Tambah ${entry.title} ke favorit"
                },
                onClick = onToggleFavorite,
                tint = if (isFavorite) colors.accentText else colors.textTertiary,
                iconSize = 20.dp,
            )
            FarFajrPlainIconButton(
                icon = FarFajrIcons.Edit,
                contentDescription = "Aksi ${entry.title}",
                onClick = onAction,
                tint = colors.textTertiary,
                iconSize = 20.dp,
            )
        }
    }
}
