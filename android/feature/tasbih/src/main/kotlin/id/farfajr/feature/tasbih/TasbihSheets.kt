package id.farfajr.feature.tasbih

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrBottomSheet
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrDialog
import id.farfajr.core.designsystem.components.FarFajrField
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrTextButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.tasbih.TasbihDefaults
import id.farfajr.core.tasbih.TasbihDzikirPresets
import id.farfajr.core.tasbih.TasbihSession
import id.farfajr.core.tasbih.formatTasbihTimestamp

@Composable
internal fun TasbihDzikirSheet(
    currentDzikir: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val fonts = FarFajrTheme.fonts
    val haptic = rememberHapticTick()
    val isPreset = TasbihDzikirPresets.any { it.label.equals(currentDzikir, ignoreCase = true) }
    var custom by remember(currentDzikir) {
        mutableStateOf(if (isPreset) "" else currentDzikir)
    }

    FarFajrBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Pilih dzikir",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "Ketuk lafaz yang ingin dihitung atau tulis dzikir sendiri.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
            TasbihDzikirPresets.forEach { preset ->
                val selected = preset.label.equals(currentDzikir, ignoreCase = true)
                FarFajrCard(
                    onClick = {
                        haptic()
                        onSelect(preset.label)
                        onDismiss()
                    },
                    color = if (selected) colors.primary else colors.surfaceMuted,
                    elevated = false,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) colors.onPrimary else colors.textPrimary,
                            )
                            Text(
                                text = preset.arabic,
                                style = TextStyle(
                                    fontFamily = fonts.arabicUi,
                                    fontSize = 18.sp,
                                    lineHeight = 28.sp,
                                    textDirection = TextDirection.Rtl,
                                    color = if (selected) {
                                        colors.onPrimary.copy(alpha = 0.82f)
                                    } else {
                                        colors.textSecondary
                                    },
                                ),
                            )
                        }
                        if (selected) {
                            Spacer(Modifier.width(FarFajrSpacing.Sm))
                            Icon(
                                imageVector = FarFajrIcons.Check,
                                contentDescription = "Dipakai",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
            FarFajrOverline(text = "Dzikir kustom")
            FarFajrField(
                value = custom,
                onValueChange = { custom = it.take(TasbihDefaults.MAX_DZIKIR_LENGTH) },
                label = "Teks dzikir",
                placeholder = "Contoh: Hasbunallah wanikmal wakil",
            )
            Text(
                text = "${custom.length}/${TasbihDefaults.MAX_DZIKIR_LENGTH} karakter",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
            FarFajrTonalButton(
                text = "Pakai dzikir ini",
                icon = FarFajrIcons.Check,
                onClick = {
                    val clean = custom.trim()
                    if (clean.isNotEmpty()) {
                        haptic()
                        onSelect(clean)
                        onDismiss()
                    }
                },
                enabled = custom.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
        }
        FarFajrTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}

@Composable
internal fun TasbihHistorySheet(
    history: List<TasbihSession>,
    onDelete: (String) -> Unit,
    onRequestClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val totalCount = history.sumOf { it.count }
    FarFajrBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Riwayat tasbih",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = if (history.isEmpty()) {
                    "Belum ada sesi yang disimpan."
                } else {
                    "${history.size} sesi · total $totalCount ketukan"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        if (history.isEmpty()) {
            FarFajrCard(
                color = colors.surfaceMuted,
                elevated = false,
                contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs),
            ) {
                Text(
                    text = "Belum ada riwayat",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Selesaikan hitungan lalu tekan \"Selesai & Simpan\" agar sesi tercatat di sini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
                history.forEach { session ->
                    FarFajrCard(
                        color = colors.surfaceMuted,
                        elevated = false,
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 4.dp,
                            top = 12.dp,
                            bottom = 12.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = session.dzikir,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${session.count} ketukan · target ${session.target}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = formatTasbihTimestamp(session.completedAtEpochMs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary,
                                )
                            }
                            FarFajrPlainIconButton(
                                icon = FarFajrIcons.Trash,
                                contentDescription = "Hapus riwayat ${session.dzikir}",
                                onClick = { onDelete(session.id) },
                                tint = colors.error,
                                iconSize = 20.dp,
                            )
                        }
                    }
                }
            }
            FarFajrTextButton(
                text = "Hapus semua riwayat",
                icon = FarFajrIcons.Trash,
                color = colors.error,
                onClick = onRequestClearAll,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        FarFajrTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}

@Composable
internal fun TasbihTargetDialog(
    initialTarget: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val colors = FarFajrTheme.colors
    var text by remember { mutableStateOf(initialTarget.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    FarFajrDialog(
        onDismissRequest = onDismiss,
        title = "Target kustom",
        icon = FarFajrIcons.Tune,
        content = {
            FarFajrField(
                value = text,
                onValueChange = { updated ->
                    text = updated.filter { it.isDigit() }.take(3)
                    error = null
                },
                label = "Jumlah target (1–999)",
                placeholder = "Contoh: 500",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Text(
                text = "Hitungan dihitung per putaran sesuai target ini.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            if (error != null) {
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
        },
        buttons = {
            FarFajrPrimaryButton(
                text = "Simpan",
                onClick = {
                    val parsed = text.toIntOrNull()
                    if (parsed == null || parsed !in TasbihDefaults.MIN_TARGET..TasbihDefaults.MAX_TARGET) {
                        error = "Masukkan angka 1 sampai 999."
                    } else {
                        onSave(parsed)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            FarFajrTonalButton(
                text = "Batal",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 48.dp,
            )
        },
    )
}
