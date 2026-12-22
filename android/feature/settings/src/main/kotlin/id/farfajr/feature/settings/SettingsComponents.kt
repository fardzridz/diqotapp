package id.farfajr.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrScaffold
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar

internal data class UiMessage(val text: String, val isError: Boolean)

/** Callback kembali untuk top bar subhalaman Pengaturan; disediakan oleh `SettingsScreen`. */
internal val LocalSettingsBack = staticCompositionLocalOf<() -> Unit> { {} }

/** Judul grup pengaturan: memakai [FarFajrOverline] agar sama dengan header seksi layar lain. */
@Composable
internal fun SettingsSectionHeader(title: String, subtitle: String? = null) {
    val colors = FarFajrTheme.colors
    Column(
        modifier = Modifier.padding(horizontal = FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        FarFajrOverline(text = title)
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
internal fun MessageLine(message: UiMessage, modifier: Modifier = Modifier) {
    val colors = FarFajrTheme.colors
    Text(
        text = message.text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = if (message.isError) colors.error else colors.success,
    )
}

/** Subhalaman Pengaturan: top bar kanonik + konten yang dapat digulir di dalam [FarFajrScaffold]. */
@Composable
internal fun SettingsSubpage(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val onBack = LocalSettingsBack.current
    FarFajrScaffold(
        modifier = modifier,
        topBar = { FarFajrSubpageTopBar(title = title, onBack = onBack) },
        topPadding = FarFajrSpacing.Xs,
    ) {
        content()
    }
}
