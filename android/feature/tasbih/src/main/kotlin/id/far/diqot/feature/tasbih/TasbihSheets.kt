package id.far.diqot.feature.tasbih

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
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotDialog
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.tasbih.TasbihDefaults
import id.far.diqot.core.tasbih.TasbihDzikirPresets
import id.far.diqot.core.tasbih.TasbihSession
import id.far.diqot.core.tasbih.formatTasbihTimestamp

@Composable
internal fun TasbihDzikirSheet(
    currentDzikir: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val fonts = DiqotTheme.fonts
    val haptic = rememberHapticTick()
    val isPreset = TasbihDzikirPresets.any { it.label.equals(currentDzikir, ignoreCase = true) }
    var custom by remember(currentDzikir) {
        mutableStateOf(if (isPreset) "" else currentDzikir)
    }

    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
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
        Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
            TasbihDzikirPresets.forEach { preset ->
                val selected = preset.label.equals(currentDzikir, ignoreCase = true)
                DiqotCard(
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
                            Spacer(Modifier.width(DiqotSpacing.Sm))
                            Icon(
                                imageVector = DiqotIcons.Check,
                                contentDescription = "Dipakai",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
            DiqotOverline(text = "Dzikir kustom")
            DiqotField(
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
            DiqotTonalButton(
                text = "Pakai dzikir ini",
                icon = DiqotIcons.Check,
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
        DiqotTonalButton(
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
    val colors = DiqotTheme.colors
    val totalCount = history.sumOf { it.count }
    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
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
            DiqotCard(
                color = colors.surfaceMuted,
                elevated = false,
                contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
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
            Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                history.forEach { session ->
                    DiqotCard(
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
                            DiqotPlainIconButton(
                                icon = DiqotIcons.Trash,
                                contentDescription = "Hapus riwayat ${session.dzikir}",
                                onClick = { onDelete(session.id) },
                                tint = colors.error,
                                iconSize = 20.dp,
                            )
                        }
                    }
                }
            }
            DiqotTextButton(
                text = "Hapus semua riwayat",
                icon = DiqotIcons.Trash,
                color = colors.error,
                onClick = onRequestClearAll,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        DiqotTonalButton(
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
    val colors = DiqotTheme.colors
    var text by remember { mutableStateOf(initialTarget.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    DiqotDialog(
        onDismissRequest = onDismiss,
        title = "Target kustom",
        icon = DiqotIcons.Tune,
        content = {
            DiqotField(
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
            DiqotPrimaryButton(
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
            DiqotTonalButton(
                text = "Batal",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 48.dp,
            )
        },
    )
}
