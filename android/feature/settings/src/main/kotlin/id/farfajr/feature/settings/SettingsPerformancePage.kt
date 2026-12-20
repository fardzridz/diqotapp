package id.farfajr.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrTheme

private data class EffectSpec(
    val key: String,
    val title: String,
    val subtitle: String?,
    val icon: ImageVector,
)

private val EffectSpecs = listOf(
    EffectSpec("blur", "Kaca buram", null, FarFajrIcons.Cloud),
    EffectSpec("lens", "Lensa kaca", null, FarFajrIcons.Expand),
    EffectSpec("chromatic", "Distorsi kromatik", null, FarFajrIcons.Sun),
    EffectSpec("highlight", "Kilau interaktif", null, FarFajrIcons.StarOutline),
    EffectSpec("tab", "Animasi tab aktif", null, FarFajrIcons.HomeOutline),
    EffectSpec("marquee", "Marquee lokasi", null, FarFajrIcons.LibraryOutline),
    EffectSpec("haptic", "Getaran halus", null, FarFajrIcons.Tune),
    EffectSpec("preload", "Muat Beranda lebih awal", "Jadwal & Buku Sholawat siap lebih cepat", FarFajrIcons.Download),
)

@Composable
internal fun SettingsPerformancePage(
    state: PlaceholderSettingsState,
    onPlaceholder: (String) -> Unit,
) {
    val colors = FarFajrTheme.colors
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var modeAnchor by remember { mutableStateOf(Rect.Zero) }
    val customMode = state.performanceMode == "Kustom"
    val activeCount = state.effects.values.count { it } + if (state.renderQuality != "Hemat") 1 else 0

    SettingsSubpage(title = "Performa") {
        PerformanceHeroCard(state = state, activeCount = activeCount)

        SettingsSectionHeader(title = "Mode")
        SettingsGroupCard {
            Box(
                modifier = Modifier.onGloballyPositioned { modeAnchor = it.boundsInRoot() },
            ) {
                SettingsNavRow(
                    icon = FarFajrIcons.Tune,
                    title = "Mode performa",
                    subtitle = if (state.performanceMode == "Otomatis") "Otomatis · Maksimal" else state.performanceMode,
                    unfold = true,
                    onClick = { modeMenuExpanded = true },
                )
                SettingsPopoverMenu(
                    expanded = modeMenuExpanded,
                    onDismissRequest = { modeMenuExpanded = false },
                    anchorBounds = modeAnchor,
                    width = 272.dp,
                ) {
                    PerformanceModes.forEach { (mode, description) ->
                        SettingsPopoverItem(
                            text = mode,
                            description = description,
                            selected = mode == state.performanceMode,
                            onClick = {
                                state.performanceMode = mode
                                modeMenuExpanded = false
                            },
                        )
                    }
                }
            }
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Speed,
                title = "Tes ponsel",
                subtitle = "Terakhir: cocok Seimbang, 120 fps",
                onClick = { onPlaceholder("Tes performa ponsel masih placeholder dan akan hadir kemudian.") },
            )
        }

        SettingsSectionHeader(title = "Rincian")
        SettingsGroupCard {
            EffectSpecs.forEachIndexed { index, spec ->
                if (spec.key == "preload") {
                    SettingsSwitchRow(
                        icon = spec.icon,
                        title = spec.title,
                        subtitle = spec.subtitle,
                        checked = state.effects[spec.key] ?: true,
                        enabled = customMode,
                        onCheckedChange = { state.effects[spec.key] = it },
                    )
                } else if (spec.key == "haptic") {
                    SettingsSwitchRow(
                        icon = spec.icon,
                        title = spec.title,
                        checked = state.effects[spec.key] ?: true,
                        enabled = customMode,
                        onCheckedChange = { state.effects[spec.key] = it },
                    )
                    SettingsGroupDivider()
                    SettingsChoiceRow(
                        icon = FarFajrIcons.Refresh,
                        title = "Kualitas render",
                        value = state.renderQuality,
                        options = listOf("Normal", "Hemat"),
                        enabled = customMode,
                        onValueChange = { state.renderQuality = it },
                    )
                } else {
                    SettingsSwitchRow(
                        icon = spec.icon,
                        title = spec.title,
                        checked = state.effects[spec.key] ?: true,
                        enabled = customMode,
                        onCheckedChange = { state.effects[spec.key] = it },
                    )
                }
                if (index < EffectSpecs.lastIndex) SettingsGroupDivider()
            }
        }
        Text(
            text = if (customMode) "Berlaku langsung." else "Ubah lewat Kustom.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun PerformanceHeroCard(
    state: PlaceholderSettingsState,
    activeCount: Int,
) {
    val colors = FarFajrTheme.colors
    val eyebrow = if (state.performanceMode == "Otomatis") "OTOMATIS" else state.performanceMode.uppercase()
    val title = if (state.performanceMode == "Otomatis") "Maksimal" else state.performanceMode
    val caption = when (state.performanceMode) {
        "Otomatis" -> "Disetel untuk ponsel ini."
        "Hemat" -> "Paling ringan untuk perangkat ini."
        "Seimbang" -> "Efek lengkap dengan batas aman."
        "Maksimal" -> "Semua efek aktif."
        else -> "Atur setiap pilihan di bawah."
    }
    val barIcons = listOf(
        FarFajrIcons.Cloud,
        FarFajrIcons.Expand,
        FarFajrIcons.Sun,
        FarFajrIcons.StarOutline,
        FarFajrIcons.LibraryOutline,
        FarFajrIcons.Tune,
        FarFajrIcons.HomeOutline,
        FarFajrIcons.Download,
        FarFajrIcons.Settings,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(colors.perfHeroStart, colors.perfHeroEnd)))
            .padding(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = colors.textSecondary,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = activeCount.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "/9",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Text(
                    text = "efek",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
        ) {
            val count = 9
            val gap = 7.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            val brush = Brush.verticalGradient(listOf(colors.perfBarStart, colors.perfBarEnd))
            for (index in 0 until count) {
                val fraction = 0.40f + 0.60f * (index / (count - 1f))
                val barHeight = size.height * fraction
                val left = index * (barWidth + gap)
                drawRoundRect(
                    color = if (index < activeCount) Color.Transparent else colors.surfaceMuted,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
                if (index < activeCount) {
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            barIcons.forEach { icon ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.textPrimary.copy(alpha = 0.82f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "$activeCount dari 9 efek aktif",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
