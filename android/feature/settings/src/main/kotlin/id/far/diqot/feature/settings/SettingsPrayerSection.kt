package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.far.diqot.core.common.toCalculationConfig
import id.far.diqot.core.common.toSettings
import id.far.diqot.core.common.validatePrayerSchedule
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.designsystem.components.DiqotSwitch
import id.far.diqot.core.nativebridge.PrayerCalculationConfig
import id.far.diqot.core.nativebridge.PrayerNativeBridge
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.UserSettings

private const val CUSTOM = "custom"

private fun PrayerCalculationConfig.choice(): DiqotChoice<String> {
    val title = when (methodId) {
        "indonesia-20-18" -> "Indonesia"
        "falak-19.8-17.8" -> "Falak · Digital Falak 2.4.7"
        "mwl-18-17" -> "Muslim World League"
        "isna-15-15" -> "ISNA"
        "egypt-19.5-17.5" -> "Mesir"
        "karachi-18-18" -> "Karachi"
        else -> methodId
    }
    fun degrees(angle: Double) = formatNumber(angle).replace('.', ',') + "°"
    val dhuha = dhuhaAngle?.let { "+${degrees(it)}" } ?: "+$dhuhaMinutesAfterSunrise mnt"
    return DiqotChoice(methodId, title, "Subuh −${degrees(fajrAngle)} · Isya −${degrees(ishaAngle)} · Dhuha $dhuha")
}

/**
 * Pengaturan → Waktu Sholat: metode hisab (preset langsung tersimpan) dan parameter lanjutan
 * yang dilipat (sudut, Ashar, Imsak/Dhuha, koreksi ketinggian, ihtiyati) dengan tombol Simpan.
 */
@Composable
internal fun SettingsPrayerSection(
    settings: UserSettings,
    onUpdatePrayer: (PrayerCalculationSettings) -> Unit,
) {
    val colors = DiqotTheme.colors
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    var draft by remember(settings.prayer) { mutableStateOf(settings.prayer.toDraft()) }
    var prayerMessage by remember { mutableStateOf<UiMessage?>(null) }
    var showMethodSheet by remember { mutableStateOf(false) }

    fun updateDraftAsCustom(transform: (PrayerDraft) -> PrayerDraft) {
        draft = transform(draft).copy(methodId = CUSTOM)
        prayerMessage = null
    }

    val dirty = draft != settings.prayer.toDraft()
    val profiles = remember { runCatching { PrayerNativeBridge.presets() } }
    val presets = profiles.getOrDefault(emptyList())
    val savedPreset = presets.find { it == settings.prayer.toCalculationConfig() }?.choice()
    val methodLabel = if (dirty) "Kustom" else savedPreset?.title ?: "Kustom"
    val methodSubtitle = if (dirty) "Perubahan belum disimpan" else savedPreset?.description ?: "Parameter diubah manual"

    fun saveValidated(candidate: PrayerCalculationSettings) {
        val error = settings.copy(prayer = candidate).validatePrayerSchedule().exceptionOrNull()
        if (error != null) {
            prayerMessage = UiMessage(error.message ?: "Jadwal tidak valid.", isError = true)
            return
        }
        draft = candidate.toDraft()
        onUpdatePrayer(candidate)
        prayerMessage = UiMessage("Parameter disimpan.", isError = false)
    }

    fun saveParameters() {
        val result = draft.parse()
        if (result.settings == null) {
            prayerMessage = UiMessage(result.error ?: "Parameter tidak valid.", isError = true)
            return
        }
        saveValidated(result.settings)
    }

    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
        SettingsSectionHeader(title = "Metode hisab")
        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Tune,
                title = methodLabel,
                subtitle = methodSubtitle,
                onClick = { showMethodSheet = true },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Settings,
                title = "Parameter lanjutan",
                trailingText = when {
                    dirty -> "Belum disimpan"
                    advancedExpanded -> "Tutup"
                    else -> "Ubah"
                },
                onClick = { advancedExpanded = !advancedExpanded },
            )
        }

        if (profiles.isFailure) {
            MessageLine(UiMessage("Profil hisab gagal dimuat.", isError = true))
        }
        if (advancedExpanded) {
            DiqotCard(
                contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
            ) {
                Text(
                    text = "Sudut & interval",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
                ) {
                    DiqotField(
                        label = "Fajr (°)",
                        value = draft.fajrAngle,
                        onValueChange = { value -> updateDraftAsCustom { it.copy(fajrAngle = value) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    DiqotField(
                        label = "Isya (°)",
                        value = draft.ishaAngle,
                        onValueChange = { value -> updateDraftAsCustom { it.copy(ishaAngle = value) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
                ) {
                    DiqotField(
                        label = "Maghrib (°)",
                        value = draft.maghribAngle,
                        onValueChange = { value -> updateDraftAsCustom { it.copy(maghribAngle = value) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    DiqotField(
                        label = "Ashar (1/2)",
                        value = draft.asrShadowFactor,
                        onValueChange = { value -> updateDraftAsCustom { it.copy(asrShadowFactor = value) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                DiqotField(
                    label = "Terbit (° di bawah ufuk)",
                    value = draft.sunriseAngle,
                    onValueChange = { value -> updateDraftAsCustom { it.copy(sunriseAngle = value) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                ParameterSwitch("Gunakan tabel Digital Falak 2.4.7", draft.falakTable) { checked ->
                    updateDraftAsCustom { it.copy(falakTable = checked) }
                }
                ParameterSwitch("Imsak dari Subuh setelah ihtiyati", !draft.imsakFromBase) { checked ->
                    updateDraftAsCustom { it.copy(imsakFromBase = !checked) }
                }
                ParameterSwitch("Dhuha berdasarkan sudut Matahari", draft.dhuhaByAngle) { checked ->
                    updateDraftAsCustom {
                        it.copy(
                            dhuhaByAngle = checked,
                            dhuhaAngle = if (checked) it.dhuhaAngle else formatNumber(settings.prayer.dhuhaAngle),
                            dhuhaMinutes = if (checked) settings.prayer.dhuhaMinutesAfterSunrise.toString() else it.dhuhaMinutes,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
                ) {
                    DiqotField(
                        label = "Imsak (mnt)",
                        value = draft.imsakMinutes,
                        onValueChange = { value -> updateDraftAsCustom { it.copy(imsakMinutes = value) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    DiqotField(
                        label = if (draft.dhuhaByAngle) "Dhuha (°)" else "Dhuha (mnt)",
                        value = if (draft.dhuhaByAngle) draft.dhuhaAngle else draft.dhuhaMinutes,
                        onValueChange = { value ->
                            updateDraftAsCustom {
                                if (it.dhuhaByAngle) it.copy(dhuhaAngle = value) else it.copy(dhuhaMinutes = value)
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "Ashar 1 = Syafi'i, 2 = Hanafi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                ParameterSwitch("Koreksi ketinggian", draft.altitudeCorrection) { checked ->
                    updateDraftAsCustom { it.copy(altitudeCorrection = checked) }
                }
                if (draft.altitudeCorrection) {
                    ParameterSwitch("Gunakan koefisien ketinggian Falak", draft.falakDip) { checked ->
                        updateDraftAsCustom { it.copy(falakDip = checked) }
                    }
                    if (!settings.location.elevationKnown) {
                        Text("Ketinggian belum tersedia. Jadwal dihitung tanpa koreksi tinggi.")
                    }
                }
                HorizontalDivider(thickness = 0.8.dp, color = colors.divider)
                Text(
                    text = "Ihtiyati per waktu (menit)",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                IhtiyatiRow(
                    labelA = "Imsak", valueA = draft.ihtiyatiImsak,
                    onChangeA = { v -> updateDraftAsCustom { it.copy(ihtiyatiImsak = v) } },
                    labelB = "Subuh", valueB = draft.ihtiyatiFajr,
                    onChangeB = { v -> updateDraftAsCustom { it.copy(ihtiyatiFajr = v) } },
                )
                IhtiyatiRow(
                    labelA = "Terbit", valueA = draft.ihtiyatiSunrise,
                    onChangeA = { v -> updateDraftAsCustom { it.copy(ihtiyatiSunrise = v) } },
                    labelB = "Dhuha", valueB = draft.ihtiyatiDhuha,
                    onChangeB = { v -> updateDraftAsCustom { it.copy(ihtiyatiDhuha = v) } },
                )
                IhtiyatiRow(
                    labelA = "Dzuhur", valueA = draft.ihtiyatiDhuhr,
                    onChangeA = { v -> updateDraftAsCustom { it.copy(ihtiyatiDhuhr = v) } },
                    labelB = "Ashar", valueB = draft.ihtiyatiAsr,
                    onChangeB = { v -> updateDraftAsCustom { it.copy(ihtiyatiAsr = v) } },
                )
                DiqotField(
                    label = "Tambahan Dzuhur (detik)",
                    value = draft.dhuhrExtraSeconds,
                    onValueChange = { value -> updateDraftAsCustom { it.copy(dhuhrExtraSeconds = value) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                IhtiyatiRow(
                    labelA = "Maghrib", valueA = draft.ihtiyatiMaghrib,
                    onChangeA = { v -> updateDraftAsCustom { it.copy(ihtiyatiMaghrib = v) } },
                    labelB = "Isya", valueB = draft.ihtiyatiIsha,
                    onChangeB = { v -> updateDraftAsCustom { it.copy(ihtiyatiIsha = v) } },
                )
            }

            DiqotPrimaryButton(
                text = "Simpan parameter",
                enabled = dirty,
                onClick = ::saveParameters,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        prayerMessage?.let { message ->
            MessageLine(message, modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding))
        }
        Text(
            text = if (draft.falakTable) {
                "Tabel Digital Falak 2.4.7 aktif. Samakan koordinat, zona waktu, koreksi tinggi dan ihtiyati saat membandingkan detik."
            } else {
                "Perhitungan Matahari memakai NOAA/Meeus. Pilih Falak untuk mengikuti tabel Digital Falak 2.4.7."
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding),
        )
    }

    if (showMethodSheet) {
        val choices = buildList {
            presets.forEach { add(it.choice()) }
            add(DiqotChoice(CUSTOM, "Kustom", "Atur sudut, interval dan ihtiyati"))
        }
        DiqotSingleChoiceSheet(
            title = "Metode hisab",
            options = choices,
            selected = if (dirty || savedPreset == null) CUSTOM else settings.prayer.methodId,
            onSelect = { id ->
                if (id == CUSTOM) {
                    advancedExpanded = true
                    draft = draft.copy(methodId = CUSTOM)
                } else {
                    presets.find { it.methodId == id }?.let { preset ->
                        saveValidated(preset.toSettings(settings.prayer))
                    }
                }
            },
            onDismiss = { showMethodSheet = false },
        )
    }
}

@Composable
private fun IhtiyatiRow(
    labelA: String,
    valueA: String,
    onChangeA: (String) -> Unit,
    labelB: String,
    valueB: String,
    onChangeB: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        DiqotField(
            label = labelA,
            value = valueA,
            onValueChange = onChangeA,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        DiqotField(
            label = labelB,
            value = valueB,
            onValueChange = onChangeB,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ParameterSwitch(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = DiqotTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        DiqotSwitch(checked = checked, onCheckedChange = onChecked)
    }
}
