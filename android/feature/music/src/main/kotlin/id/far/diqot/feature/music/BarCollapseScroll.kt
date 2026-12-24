package id.far.diqot.feature.music

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Deteksi scroll vertikal untuk collapse/expand bar Alhan.
 * Ambang 12 dp mencegah jitter saat layar tersenggol; halaman pendek (tidak bisa scroll
 * ke dua arah) diabaikan agar bar tidak pernah collapse di konten yang tidak bisa digulir.
 */
@Composable
internal fun rememberBarCollapseScrollConnection(
    listState: LazyListState,
    isCollapsed: Boolean,
    enabled: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
): NestedScrollConnection {
    val thresholdPx = with(LocalDensity.current) { 12.dp.toPx() }
    val collapsedState = rememberUpdatedState(isCollapsed)
    val enabledState = rememberUpdatedState(enabled)
    val callbackState = rememberUpdatedState(onCollapsedChange)
    return remember(listState, thresholdPx) {
        object : NestedScrollConnection {
            private var accumulated = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (!enabledState.value) return Offset.Zero
                if (!listState.canScrollForward && !listState.canScrollBackward) return Offset.Zero
                val delta = available.y
                if (delta == 0f) return Offset.Zero
                // Arah berubah → mulai hitungan baru.
                if (accumulated != 0f && (accumulated > 0f) != (delta > 0f)) accumulated = 0f
                accumulated += delta
                // delta < 0: konten bergulir ke bawah (jari geser ke atas) → collapse.
                if (delta < 0f && !collapsedState.value && accumulated <= -thresholdPx) {
                    accumulated = 0f
                    callbackState.value(true)
                } else if (delta > 0f && collapsedState.value && accumulated >= thresholdPx) {
                    accumulated = 0f
                    callbackState.value(false)
                }
                return Offset.Zero
            }
        }
    }
}
