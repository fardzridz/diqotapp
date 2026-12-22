package id.farfajr.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrPopoverEntry
import id.farfajr.core.designsystem.components.LocalFarFajrPopoverHost
import id.farfajr.core.designsystem.components.rememberHapticTick

/**
 * Mendaftarkan popover ke host di akar Pengaturan. Tidak menggambar apa pun di tempat
 * pemanggilan; seluruh tampilan kaca, posisi, dan animasi ditangani [FarFajrPopoverHost]
 * agar bisa memakai mirror halaman (`drawBackdrop`) tanpa self-inclusion.
 */
@Composable
internal fun SettingsPopoverMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchorBounds: Rect,
    width: Dp = 224.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalFarFajrPopoverHost.current ?: return
    val key = remember { Any() }
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val entry = FarFajrPopoverEntry(
        key = key,
        anchorBounds = anchorBounds,
        width = width,
        onDismissRequest = { currentOnDismiss() },
        content = content,
    )
    SideEffect {
        if (expanded) host.show(entry) else host.hide(key)
    }
    DisposableEffect(key) {
        onDispose { host.release(key) }
    }
}

/** Satu baris opsi di dalam popover menu (judul + deskripsi opsional + centang bila terpilih). */
@Composable
internal fun SettingsPopoverItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val hasDescription = !description.isNullOrBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                haptic()
                onClick()
            }
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = if (hasDescription) 10.dp else 13.dp,
                bottom = if (hasDescription) 10.dp else 13.dp,
            ),
        verticalAlignment = if (hasDescription) Alignment.Top else Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .padding(top = if (hasDescription) 2.dp else 0.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = FarFajrIcons.Check,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = if (hasDescription) 17.sp else 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = if (selected) FontWeight.W600 else FontWeight.W400,
                ),
                color = colors.textPrimary,
            )
            if (hasDescription) {
                Text(
                    text = description.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.W400,
                    ),
                    color = colors.textSecondary,
                )
            }
        }
    }
}
