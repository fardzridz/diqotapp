package id.farfajr.feature.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp

/** Satu popover aktif yang dirender host di akar layar Pengaturan (di atas mirror halaman). */
internal class SettingsPopoverEntry(
    val key: Any,
    val anchorBounds: Rect,
    val width: Dp,
    val onDismissRequest: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit,
)

/** Status host popover: hanya satu popover terbuka pada satu waktu. */
@Stable
internal class SettingsPopoverHostState {
    var entry by mutableStateOf<SettingsPopoverEntry?>(null)
        private set
    var visible by mutableStateOf(false)
        private set

    fun show(entry: SettingsPopoverEntry) {
        this.entry = entry
        visible = true
    }

    fun hide(key: Any) {
        if (entry?.key == key) visible = false
    }

    fun release(key: Any) {
        if (entry?.key == key) visible = false
    }

    fun clear(key: Any) {
        if (entry?.key == key && !visible) entry = null
    }

    fun dismiss() {
        val current = entry ?: return
        if (!visible) return
        visible = false
        current.onDismissRequest()
    }
}

internal val LocalSettingsPopoverHost = staticCompositionLocalOf<SettingsPopoverHostState?> { null }

