package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.components.DiqotSettingsDestructiveRow
import id.far.diqot.core.designsystem.components.DiqotSettingsDivider
import id.far.diqot.core.designsystem.components.DiqotSettingsGroupCard
import id.far.diqot.core.designsystem.components.DiqotSettingsNavRow
import id.far.diqot.core.designsystem.components.DiqotSettingsSwitchRow

/**
 * Alias internal Pengaturan untuk komponen baris kanonik di `core:designsystem`
 * (`DiqotSettings*`), agar fitur lain (mis. tab Pengaturan Alhan) memakai komponen yang sama.
 */
@Composable
internal fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DiqotSettingsGroupCard(modifier = modifier, content = content)
}

@Composable
internal fun SettingsGroupDivider(start: Dp = 60.dp) {
    DiqotSettingsDivider(start = start)
}

@Composable
internal fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingText: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    DiqotSettingsNavRow(
        icon = icon,
        title = title,
        onClick = onClick,
        modifier = modifier,
        subtitle = subtitle,
        trailingText = trailingText,
        enabled = enabled,
        destructive = destructive,
    )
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
    DiqotSettingsSwitchRow(
        icon = icon,
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        subtitle = subtitle,
        enabled = enabled,
    )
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
    DiqotSettingsDestructiveRow(
        icon = icon,
        title = title,
        onClick = onClick,
        modifier = modifier,
        subtitle = subtitle,
        enabled = enabled,
    )
}
