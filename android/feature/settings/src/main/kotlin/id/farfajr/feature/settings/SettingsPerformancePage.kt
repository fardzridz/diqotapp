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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.preferences.DeviceTier
import id.farfajr.core.preferences.EffectKey
import id.farfajr.core.preferences.EffectivePerformance
import id.farfajr.core.preferences.PerformanceMode
import id.farfajr.core.preferences.PerformanceSettings
import id.farfajr.core.preferences.RenderQuality
import id.farfajr.core.preferences.effective
import id.farfajr.core.preferences.selectMode
import id.farfajr.core.preferences.withEffect
import id.farfajr.core.preferences.withRenderQuality

internal fun effectIcon(key: EffectKey): ImageVector = when (key) {
    EffectKey.Blur -> FarFajrIcons.Cloud
    EffectKey.Lens -> FarFajrIcons.Expand
    EffectKey.Chromatic -> FarFajrIcons.Sun
    EffectKey.Highlight -> FarFajrIcons.StarOutline
    EffectKey.Tab -> FarFajrIcons.HomeOutline
    EffectKey.Marquee -> FarFajrIcons.LibraryOutline
    EffectKey.Haptic -> FarFajrIcons.Tune
    EffectKey.Preload -> FarFajrIcons.Download
}

internal fun performanceModeSummary(effective: EffectivePerformance): String {
    return if (effective.mode == PerformanceMode.Auto) {
        "${effective.mode.label} · ${effective.resolved.label}"
    } else {
        effective.resolved.label
    }
}

@Composable
internal fun SettingsPerformancePage(
    performance: PerformanceSettings,
    tier: DeviceTier,
    onUpdatePerformance: (PerformanceSettings) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val effective = remember(performance, tier) { performance.effective(tier) }
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var modeAnchor by remember { mutableStateOf(Rect.Zero) }
    var showBenchmark by remember { mutableStateOf(false) }
    val customMode = performance.mode == PerformanceMode.Custom
    val activeCount = effective.activeCount

    SettingsSubpage(title = "Performa") {
        PerformanceHeroCard(effective = effective, activeCount = activeCount)

        SettingsSectionHeader(title = "Mode")
        SettingsGroupCard {
            Box(
                modifier = Modifier.onGloballyPositioned { modeAnchor = it.boundsInRoot() },
            ) {
                SettingsNavRow(
                    icon = FarFajrIcons.Tune,
                    title = "Mode performa",
                    subtitle = performanceModeSummary(effective),
                    unfold = true,
                    onClick = { modeMenuExpanded = true },
                )
                SettingsPopoverMenu(
                    expanded = modeMenuExpanded,
                    onDismissRequest = { modeMenuExpanded = false },
                    anchorBounds = modeAnchor,
                    width = 272.dp,
                ) {
                    PerformanceMode.entries.forEach { mode ->
                        SettingsPopoverItem(
                            text = mode.label,
                            description = performanceModeDescription(mode),
                            selected = mode == performance.mode,
                            onClick = {
                                onUpdatePerformance(performance.selectMode(tier, mode))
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
                subtitle = if (performance.lastBenchmarkAtMs > 0L) {
                    "Terakhir: ${performance.lastBenchmarkSummary}"
                } else {
                    "Belum diuji · ukur performa ponsel"
                },
                onClick = { showBenchmark = true },
            )
        }

        SettingsSectionHeader(title = "Rincian")
        SettingsGroupCard {
            val beforeQuality = listOf(
                EffectKey.Blur,
                EffectKey.Lens,
                EffectKey.Chromatic,
                EffectKey.Highlight,
                EffectKey.Tab,
                EffectKey.Marquee,
                EffectKey.Haptic,
            )
            beforeQuality.forEach { key ->
                EffectSwitchRow(
                    key = key,
                    checked = effective.effects.isEnabled(key),
                    enabled = customMode,
                    onCheckedChange = { onUpdatePerformance(performance.withEffect(tier, key, it)) },
                )
                SettingsGroupDivider()
            }
            SettingsChoiceRow(
                icon = FarFajrIcons.Refresh,
                title = "Kualitas render",
                value = effective.renderQuality.label,
                options = RenderQuality.entries.map { it.label },
                enabled = customMode,
                onValueChange = { label ->
                    onUpdatePerformance(
                        performance.withRenderQuality(RenderQuality.entries.first { it.label == label })
                    )
                },
            )
            SettingsGroupDivider()
            EffectSwitchRow(
                key = EffectKey.Preload,
                checked = effective.effects.isEnabled(EffectKey.Preload),
                enabled = customMode,
                onCheckedChange = { onUpdatePerformance(performance.withEffect(tier, EffectKey.Preload, it)) },
            )
        }
        Text(
            text = if (customMode) "Berlaku langsung." else "Ubah lewat Kustom.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    if (showBenchmark) {
        PerformanceBenchmarkDialog(
            onDismiss = { showBenchmark = false },
            onApplyRecommendation = { fps, summary, recommendedMode ->
                val updated = performance.selectMode(tier, recommendedMode).copy(
                    lastBenchmarkFps = fps,
                    lastBenchmarkSummary = summary,
                    lastBenchmarkAtMs = System.currentTimeMillis(),
                )
                onUpdatePerformance(updated)
                showBenchmark = false
            },
        )
    }
}

@Composable
private fun EffectSwitchRow(
    key: EffectKey,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val subtitle = when (key) {
        EffectKey.Blur -> "Blur latar di balik semua kaca Liquid Glass"
        EffectKey.Lens -> "Refraksi tepi lensa kaca Kyant0"
        EffectKey.Chromatic -> "Pinggiran warna pelangi pada lensa (butuh Lensa kaca)"
        EffectKey.Highlight -> "Kilau & deformasi interaktif saat kaca disentuh"
        EffectKey.Tab -> "Kapsul tab bawah bergeser mengikuti jari"
        EffectKey.Marquee -> "Teks lokasi berjalan di Beranda"
        EffectKey.Haptic -> "Getaran halus saat tombol ditekan"
        EffectKey.Preload -> "Paket Buku Sholawat dimuat sejak aplikasi dibuka"
    }
    SettingsSwitchRow(
        icon = effectIcon(key),
        title = key.label,
        subtitle = subtitle,
        checked = checked,
        enabled = enabled,
        onCheckedChange = onCheckedChange,
    )
}

@Composable
private fun PerformanceHeroCard(
    effective: EffectivePerformance,
    activeCount: Int,
) {
    val colors = FarFajrTheme.colors
    val eyebrow = if (effective.mode == PerformanceMode.Auto) "OTOMATIS" else effective.mode.label.uppercase()
    val title = effective.resolved.label
    val caption = when (effective.resolved) {
        PerformanceMode.Low -> "Paling ringan untuk perangkat ini."
        PerformanceMode.Balanced -> "Efek lengkap dengan batas aman."
        PerformanceMode.Max -> if (effective.mode == PerformanceMode.Auto) "Disetel untuk ponsel ini." else "Semua efek aktif."
        PerformanceMode.Custom -> "Atur setiap pilihan di bawah."
        PerformanceMode.Auto -> "Disetel untuk ponsel ini."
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
            .clip(FarFajrShapes.Lg)
            .background(Brush.linearGradient(listOf(colors.perfHeroStart, colors.perfHeroEnd)))
            .padding(FarFajrSpacing.Lg),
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
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = activeCount.toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "/${effective.maxCount}",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Text(
                    text = "efek",
                    style = MaterialTheme.typography.bodySmall,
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
            val count = effective.maxCount
            val gap = 7.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            val brush = Brush.verticalGradient(listOf(colors.perfBarStart, colors.perfBarEnd))
            for (index in 0 until count) {
                val fraction = 0.40f + 0.60f * (index / (count - 1f))
                val barHeight = size.height * fraction
                val left = index * (barWidth + gap)
                val barOutline = FarFajrShapes.Pill.createOutline(
                    size = Size(barWidth, barHeight),
                    layoutDirection = layoutDirection,
                    density = this,
                )
                translate(left = left, top = size.height - barHeight) {
                    if (index >= activeCount) {
                        drawOutline(barOutline, colors.surfaceMuted)
                    } else {
                        drawOutline(barOutline, brush)
                    }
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
            text = "$activeCount dari ${effective.maxCount} efek aktif",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
