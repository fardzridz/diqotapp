package id.farfajr.feature.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrSlider
import id.farfajr.core.designsystem.components.FarFajrSwitch
import id.farfajr.core.designsystem.components.farFajrPressScale
import id.farfajr.core.designsystem.components.rememberHapticTick

/** Kartu grup baris pengaturan (putih, sudut 16 dp, tanpa border, baris dipisah divider inset). */
@Composable
internal fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    FarFajrCard(
        modifier = modifier,
        shape = RoundedCornerShape(FarFajrRadius.Lg),
        contentPadding = PaddingValues(0.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        content = content,
    )
}

@Composable
internal fun SettingsGroupDivider(start: androidx.compose.ui.unit.Dp = 56.dp) {
    androidx.compose.material3.HorizontalDivider(
        modifier = Modifier.padding(start = start, end = 14.dp),
        thickness = 0.8.dp,
        color = FarFajrTheme.colors.surfaceInset,
    )
}

@Composable
internal fun SettingsUnfoldIcon(modifier: Modifier = Modifier) {
    val colors = FarFajrTheme.colors
    Box(modifier = modifier.size(width = 12.dp, height = 16.dp)) {
        Icon(
            imageVector = FarFajrIcons.ChevronUp,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .size(12.dp)
                .align(Alignment.TopCenter),
        )
        Icon(
            imageVector = FarFajrIcons.ChevronDown,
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
    FarFajrIconTile(
        icon = icon,
        size = 32.dp,
        iconSize = 19.dp,
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
    )
}

@Composable
private fun RowTitleText(title: String, subtitle: String?, color: Color, enabled: Boolean) {
    val colors = FarFajrTheme.colors
    Column(
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.W500,
            ),
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.W400,
                ),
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
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .farFajrPressScale(interaction, enabled = enabled, pressedScale = 0.99f)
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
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
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp),
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(6.dp))
        if (unfold) {
            SettingsUnfoldIcon()
        } else {
            Icon(
                imageVector = FarFajrIcons.ChevronRightBold,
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
            .heightIn(min = 50.dp)
            .padding(start = 14.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsLeadingIcon(icon = icon, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            RowTitleText(
                title = title,
                subtitle = subtitle,
                color = FarFajrTheme.colors.textPrimary,
                enabled = enabled,
            )
        }
        Spacer(Modifier.width(6.dp))
        FarFajrSwitch(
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
    val colors = FarFajrTheme.colors
    var expanded by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    val haptic = rememberHapticTick()
    Box(
        modifier = modifier.onGloballyPositioned { anchorBounds = it.boundsInRoot() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clickable(enabled = enabled, role = Role.Button) {
                    haptic()
                    expanded = true
                }
                .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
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
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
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
    val colors = FarFajrTheme.colors
    var expanded by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    Box(
        modifier = modifier.onGloballyPositioned { anchorBounds = it.boundsInRoot() },
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(FarFajrRadius.Pill))
                .background(colors.surfaceMuted)
                .clickable(role = Role.Button) { expanded = true }
                .height(32.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = colors.textPrimary,
                maxLines = 1,
            )
            SettingsUnfoldIcon()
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

/** Tombol pill kecil gelap (mis. "Kelola", "Aktif") seperti tombol sumber di hub Auvalys. */
@Composable
internal fun SettingsPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(FarFajrRadius.Pill))
            .background(if (enabled) colors.primary else colors.surfaceMuted)
            .clickable(enabled = enabled, role = Role.Button) {
                haptic()
                onClick()
            }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 16.sp),
            color = if (enabled) colors.onPrimary else colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
internal fun SettingsSliderRow(
    icon: ImageVector,
    title: String,
    valueText: String,
    caption: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        SettingsLeadingIcon(icon = icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.W500,
                    ),
                    color = colors.textPrimary,
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.textPrimary,
                )
            }
            FarFajrSlider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
            )
        }
    }
}
