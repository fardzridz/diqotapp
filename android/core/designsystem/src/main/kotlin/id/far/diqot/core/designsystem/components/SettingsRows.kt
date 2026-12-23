package id.far.diqot.core.designsystem.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme

/**
 * Komponen baris pengaturan kanonik (dipakai bersama fitur Pengaturan & tab Pengaturan Alhan):
 * kartu grup, header seksi, baris navigasi, baris switch, dan baris aksi destruktif.
 */
@Composable
fun DiqotSettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DiqotGroupCard(modifier = modifier, content = content)
}

@Composable
fun DiqotSettingsDivider(start: Dp = 60.dp) {
    DiqotInsetDivider(start = start, end = DiqotSpacing.Lg)
}

@Composable
fun DiqotSettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val colors = DiqotTheme.colors
    Column(
        modifier = modifier.padding(horizontal = DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        DiqotOverline(text = title)
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun SettingsLeadingIcon(icon: ImageVector, enabled: Boolean) {
    DiqotIconTile(
        icon = icon,
        size = DiqotIconTileSize.Small,
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
    )
}

@Composable
private fun SettingsRowTitle(
    title: String,
    subtitle: String?,
    color: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    Column(
        modifier = modifier.alpha(if (enabled) 1f else 0.45f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Baris pengaturan standar: ikon tile, judul, subtitle opsional 1 baris, nilai kanan opsional, chevron. */
@Composable
fun DiqotSettingsNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingText: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .diqotPressScale(interaction, enabled = enabled, pressedScale = 0.99f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            )
            .padding(horizontal = DiqotSpacing.Lg, vertical = DiqotSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsLeadingIcon(icon = icon, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        SettingsRowTitle(
            title = title,
            subtitle = subtitle,
            color = if (destructive) colors.error else colors.textPrimary,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
        if (!trailingText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = DiqotIcons.ChevronRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .size(20.dp)
                .alpha(if (enabled) 1f else 0.45f),
        )
    }
}

@Composable
fun DiqotSettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = DiqotSpacing.Lg, end = DiqotSpacing.Md, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsLeadingIcon(icon = icon, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            SettingsRowTitle(
                title = title,
                subtitle = subtitle,
                color = DiqotTheme.colors.textPrimary,
                enabled = enabled,
            )
        }
        Spacer(Modifier.width(6.dp))
        DiqotSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
fun DiqotSettingsDestructiveRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    trailingText: String? = null,
) {
    DiqotSettingsNavRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        trailingText = trailingText,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        destructive = true,
    )
}
