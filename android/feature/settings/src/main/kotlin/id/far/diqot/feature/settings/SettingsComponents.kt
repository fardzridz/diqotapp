package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotScaffold
import id.far.diqot.core.designsystem.components.DiqotSettingsSectionHeader
import id.far.diqot.core.designsystem.components.DiqotSubpageTopBar

internal data class UiMessage(val text: String, val isError: Boolean)

/** Callback kembali untuk top bar subhalaman Pengaturan; disediakan oleh `SettingsScreen`. */
internal val LocalSettingsBack = staticCompositionLocalOf<() -> Unit> { {} }

/** Judul grup pengaturan: memakai komponen kanonik di core agar sama dengan layar lain. */
@Composable
internal fun SettingsSectionHeader(title: String, subtitle: String? = null) {
    DiqotSettingsSectionHeader(title = title, subtitle = subtitle)
}

@Composable
internal fun MessageLine(message: UiMessage, modifier: Modifier = Modifier) {
    val colors = DiqotTheme.colors
    Text(
        text = message.text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = if (message.isError) colors.error else colors.success,
    )
}

/** Subhalaman Pengaturan: top bar kanonik + konten yang dapat digulir di dalam [DiqotScaffold]. */
@Composable
internal fun SettingsSubpage(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val onBack = LocalSettingsBack.current
    DiqotScaffold(
        modifier = modifier,
        topBar = { DiqotSubpageTopBar(title = title, onBack = onBack) },
        topPadding = DiqotSpacing.Xs,
        jadeTopGradient = true,
    ) {
        content()
    }
}
