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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.FarFajrTag
import id.farfajr.core.designsystem.components.FarFajrTextButton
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

@Composable
internal fun SholawatLengkapTabs(
    selected: SholawatLengkapTab,
    onSelect: (SholawatLengkapTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FarFajrSpacing.ScreenMargin),
        horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
    ) {
        SholawatLengkapTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = FarFajrSpacing.TouchTargetMin)
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    )
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = lengkapTabLabel(tab),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.W700 else FontWeight.W500,
                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else colors.accent.copy(alpha = 0f)),
                )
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(FarFajrRadius.Pill))
            .background(if (selected) colors.primary else colors.surfaceMuted)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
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
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(tags, key = { it.id }) { tag ->
            val label = tagDisplayName(tag.name)
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .background(colors.accentSoft)
                    .clickable(role = Role.Button) { onRemove(tag.id) }
                    .padding(start = 12.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentText,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = FarFajrIcons.Close,
                    contentDescription = "Lepas tag $label",
                    tint = colors.accentText,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        item(key = "reset") {
            FarFajrTextButton(
                text = "Reset",
                onClick = onReset,
                color = colors.textSecondary,
            )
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
        contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.textTertiary,
                modifier = Modifier.width(26.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (jenis != null) {
                        FarFajrTag(
                            text = jenis.label,
                            containerColor = colors.surfaceMuted,
                            contentColor = colors.textSecondary,
                        )
                    }
                    if (entry.isCustom) {
                        FarFajrTag(
                            text = "Kustom",
                            containerColor = colors.accentSoft,
                            contentColor = colors.accentText,
                        )
                    }
                    if (tags.isNotEmpty()) {
                        Text(
                            text = tags.joinToString(" ") { tagDisplayName(it) },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
