package id.far.diqot.feature.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotGroupCard
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.components.DiqotSwitch
import id.far.diqot.core.designsystem.components.diqotPressScale
import id.far.diqot.core.designsystem.components.rememberHapticTick

/** Kartu grup baris pengaturan (putih, sudut 16 dp, tanpa border, baris dipisah divider inset). */
@Composable
internal fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DiqotGroupCard(modifier = modifier, content = content)
}

@Composable
internal fun SettingsGroupDivider(start: androidx.compose.ui.unit.Dp = 60.dp) {
    androidx.compose.material3.HorizontalDivider(
        modifier = Modifier.padding(start = start, end = DiqotSpacing.Lg),
        thickness = 0.8.dp,
        color = DiqotTheme.colors.divider,
    )
}

@Composable
internal fun SettingsUnfoldIcon(modifier: Modifier = Modifier) {
    val colors = DiqotTheme.colors
    Box(modifier = modifier.size(width = 12.dp, height = 16.dp)) {
        Icon(
            imageVector = DiqotIcons.ChevronUp,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .size(12.dp)
                .align(Alignment.TopCenter),
        )
        Icon(
            imageVector = DiqotIcons.ChevronDown,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .size(12.dp)
                .align(Alignment.BottomCenter),
        )
    }
}

@Composable
internal fun SettingsLeadingIcon(icon: ImageVector, enabled: Boolean = true) {
    DiqotIconTile(
        icon = icon,
        size = DiqotIconTileSize.Small,
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
    )
}

@Composable
private fun RowTitleText(title: String, subtitle: String?, color: Color, enabled: Boolean) {
    val colors = DiqotTheme.colors
    Column(
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
internal fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    unfold: Boolean = false,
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
        Box(modifier = Modifier.weight(1f)) {
            RowTitleText(
                title = title,
                subtitle = subtitle,
                color = if (destructive) colors.error else colors.textPrimary,
                enabled = enabled,
            )
        }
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
        if (unfold) {
            SettingsUnfoldIcon()
        } else {
            Icon(
                imageVector = DiqotIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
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
            .padding(start = DiqotSpacing.Lg, end = DiqotSpacing.Md, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsLeadingIcon(icon = icon, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            RowTitleText(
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
internal fun SettingsDestructiveRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    SettingsNavRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        destructive = true,
    )
}

/** Popover menu kaca yang berakar di tombol unfold (lihat `SettingsPopover.kt`). */
@Composable
internal fun SettingsDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchorBounds: Rect,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    SettingsPopoverMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        anchorBounds = anchorBounds,
        width = 224.dp,
    ) {
        options.forEach { option ->
            SettingsPopoverItem(
                text = option,
                selected = option == selected,
                onClick = {
                    onSelect(option)
                    onDismissRequest()
                },
            )
        }
    }
}

@Composable
internal fun SettingsChoiceRow(
    icon: ImageVector,
    title: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val colors = DiqotTheme.colors
    var expanded by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    val haptic = rememberHapticTick()
    Box(
        modifier = modifier.onGloballyPositioned { anchorBounds = it.boundsInRoot() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(enabled = enabled, role = Role.Button) {
                    haptic()
                    expanded = true
                }
                .padding(horizontal = DiqotSpacing.Lg, vertical = DiqotSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsLeadingIcon(icon = icon, enabled = enabled)
            Spacer(Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                RowTitleText(title = title, subtitle = subtitle, color = colors.textPrimary, enabled = enabled)
            }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SettingsUnfoldIcon()
            }
        }
        SettingsDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchorBounds = anchorBounds,
            options = options,
            selected = value,
            onSelect = onValueChange,
        )
    }
}

/** Pill dropdown kecil (nilai + ikon buka-tutup) seperti di kartu pratinjau Tampilan. */
@Composable
internal fun SettingsPillDropdown(
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    var expanded by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    Box(
        modifier = modifier.onGloballyPositioned { anchorBounds = it.boundsInRoot() },
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = DiqotSpacing.TouchTargetMin)
                .diqotPressScale(interaction, pressedScale = 0.96f)
                .clip(DiqotShapes.Pill)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    role = Role.Button,
                ) {
                    haptic()
                    expanded = true
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(DiqotShapes.Pill)
                    .background(colors.surfaceMuted)
                    .height(32.dp)
                    .padding(horizontal = DiqotSpacing.Md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SettingsUnfoldIcon()
            }
        }
        SettingsDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchorBounds = anchorBounds,
            options = options,
            selected = value,
            onSelect = onValueChange,
        )
    }
}

/** Label pill kecil gelap (mis. "Detail", "Info") di dalam baris yang sudah dapat diketuk. */
@Composable
internal fun SettingsPillLabel(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = DiqotTheme.colors
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(DiqotShapes.Pill)
            .background(if (enabled) colors.primary else colors.surfaceMuted)
            .padding(horizontal = DiqotSpacing.Lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) colors.onPrimary else colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

