package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.designsystem.components.DiqotSwitch
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerMethodPresets
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.preferences.applyingPreset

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
        draft = transform(draft).copy(methodId = PrayerMethodPresets.CUSTOM_ID)
        prayerMessage = null
    }

    val dirty = draft != settings.prayer.toDraft()
    val savedPreset = PrayerMethodPresets.find(settings.prayer.methodId)
    val methodLabel = if (dirty) "Kustom" else savedPreset?.label ?: "Kustom"
    val methodSubtitle = if (dirty) "Perubahan belum disimpan" else savedPreset?.description ?: "Parameter diubah manual"

    fun saveParameters() {
        val result = draft.parse()
        if (result.settings == null) {
            prayerMessage = UiMessage(result.error ?: "Parameter tidak valid.", isError = true)
            return
        }
        onUpdatePrayer(result.settings)
        prayerMessage = UiMessage("Parameter disimpan.", isError = false)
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
                        label = "Dhuha (mnt)",
                        value = draft.dhuhaMinutes,
                        onValueChange = { value -> updateDraftAsCustom { it.copy(dhuhaMinutes = value) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "Ashar 1 = Syafi'i, 2 = Hanafi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Koreksi ketinggian",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    DiqotSwitch(
                        checked = draft.altitudeCorrection,
                        onCheckedChange = { checked ->
                            updateDraftAsCustom { it.copy(altitudeCorrection = checked) }
                        },
                    )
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
                IhtiyatiRow(
                    labelA = "Maghrib", valueA = draft.ihtiyatiMaghrib,
                    onChangeA = { v -> updateDraftAsCustom { it.copy(ihtiyatiMaghrib = v) } },
                    labelB = "Isya", valueB = draft.ihtiyatiIsha,
                    onChangeB = { v -> updateDraftAsCustom { it.copy(ihtiyatiIsha = v) } },
                )
            }

            prayerMessage?.let { message ->
                MessageLine(message, modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding))
            }
            DiqotPrimaryButton(
                text = "Simpan parameter",
                enabled = dirty,
                onClick = ::saveParameters,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Text(
            text = "Parameter pembanding, bukan acuan resmi.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding),
        )
    }

    if (showMethodSheet) {
        val choices = buildList {
            PrayerMethodPresets.all.forEach { preset ->
                add(DiqotChoice(preset.id, preset.label, preset.description))
            }
            if (savedPreset == null || draft.methodId == PrayerMethodPresets.CUSTOM_ID) {
                add(DiqotChoice(PrayerMethodPresets.CUSTOM_ID, "Kustom", "Parameter diubah manual"))
            }
        }
        DiqotSingleChoiceSheet(
            title = "Metode hisab",
            options = choices,
            selected = if (dirty || savedPreset == null) PrayerMethodPresets.CUSTOM_ID else settings.prayer.methodId,
            onSelect = { id ->
                if (id == PrayerMethodPresets.CUSTOM_ID) {
                    draft = draft.copy(methodId = PrayerMethodPresets.CUSTOM_ID)
                } else {
                    PrayerMethodPresets.find(id)?.let { preset ->
                        onUpdatePrayer(settings.prayer.applyingPreset(preset))
                        prayerMessage = null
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
