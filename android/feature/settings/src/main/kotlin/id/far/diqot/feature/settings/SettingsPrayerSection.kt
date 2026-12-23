package id.far.diqot.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotRadioRow
import id.far.diqot.core.designsystem.components.DiqotSegmentedPill
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.designsystem.components.DiqotSwitch
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerMethodPresets
import id.far.diqot.core.preferences.PrayerTimeFormat
import id.far.diqot.core.preferences.PrayerTimeStandard
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.preferences.applyingPreset

@Composable
internal fun SettingsPrayerSection(
    settings: UserSettings,
    onUpdatePrayer: (PrayerCalculationSettings) -> Unit,
) {
    val colors = DiqotTheme.colors
    var draft by remember(settings.prayer) { mutableStateOf(settings.prayer.toDraft()) }
    var prayerMessage by remember { mutableStateOf<UiMessage?>(null) }
    var showMethodSheet by remember { mutableStateOf(false) }

    fun updateDraftAsCustom(transform: (PrayerDraft) -> PrayerDraft) {
        draft = transform(draft).copy(methodId = PrayerMethodPresets.CUSTOM_ID)
        prayerMessage = null
    }

    fun savePrayerSettings() {
        val result = draft.parse()
        if (result.settings == null) {
            prayerMessage = UiMessage(result.error ?: "Pengaturan tidak valid.", isError = true)
            return
        }
        onUpdatePrayer(result.settings)
        prayerMessage = UiMessage("Pengaturan waktu sholat disimpan.", isError = false)
    }

    val knownPreset = PrayerMethodPresets.find(draft.methodId)
    val methodLabel = knownPreset?.label ?: "Kustom"
    val methodDescription = knownPreset?.description ?: "Parameter diubah manual."

    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
        SettingsSectionHeader(
            title = "Metode & parameter",
            subtitle = "Pilih preset atau ubah manual. Parameter perlu validasi ahli falak sebelum jadi acuan resmi.",
        )

        DiqotCard(
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DiqotShapes.Md)
                    .clickable(role = Role.Button) { showMethodSheet = true }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiqotIconTile(icon = DiqotIcons.Tune)
                Spacer(Modifier.width(DiqotSpacing.Md))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = methodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = methodDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(DiqotSpacing.Sm))
                Icon(
                    imageVector = DiqotIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = "Parameter perhitungan",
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
                text = "Ashar: 1 = Syafi'i/umum, 2 = Hanafi. Imsak & Dhuha adalah interval tambahan.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Koreksi ketinggian",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Perhitungkan elevasi lokasi terhadap horizon.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
                Spacer(Modifier.width(DiqotSpacing.Sm))
                DiqotSwitch(
                    checked = draft.altitudeCorrection,
                    onCheckedChange = { checked ->
                        updateDraftAsCustom { it.copy(altitudeCorrection = checked) }
                    },
                )
            }
        }

        DiqotCard(
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
        ) {
            Text(
                text = "Ihtiyati per waktu (menit)",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "Nilai boleh negatif, misalnya untuk koreksi Terbit.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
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

        DiqotCard(
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
        ) {
            Text(
                text = "Tampilan waktu",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Format jam",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = DiqotSpacing.Xs),
                )
                val formats = PrayerTimeFormat.entries
                DiqotSegmentedPill(
                    options = formats.map { it.label },
                    selectedIndex = formats.indexOf(draft.timeFormat).coerceAtLeast(0),
                    onSelect = { index ->
                        draft = draft.copy(timeFormat = formats[index])
                        prayerMessage = null
                    },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Standar waktu",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = DiqotSpacing.Xs, bottom = 2.dp),
                )
                PrayerTimeStandard.entries.forEach { standard ->
                    DiqotRadioRow(
                        title = standard.label,
                        description = standard.description,
                        selected = draft.timeStandard == standard,
                        onClick = {
                            draft = draft.copy(timeStandard = standard)
                            prayerMessage = null
                        },
                    )
                }
            }
        }

        prayerMessage?.let { message ->
            MessageLine(message, modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding))
        }
        DiqotPrimaryButton(
            text = "Simpan pengaturan waktu sholat",
            onClick = ::savePrayerSettings,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showMethodSheet) {
        val choices = buildList {
            PrayerMethodPresets.all.forEach { preset ->
                add(DiqotChoice(preset.id, preset.label, preset.description))
            }
            if (knownPreset == null) {
                add(DiqotChoice(PrayerMethodPresets.CUSTOM_ID, "Kustom", "Parameter diubah manual."))
            }
        }
        DiqotSingleChoiceSheet(
            title = "Metode hisab",
            subtitle = "Preset pembanding; parameter perlu validasi ahli falak.",
            options = choices,
            selected = if (knownPreset != null) draft.methodId else PrayerMethodPresets.CUSTOM_ID,
            onSelect = { id ->
                if (id == PrayerMethodPresets.CUSTOM_ID) {
                    draft = draft.copy(methodId = PrayerMethodPresets.CUSTOM_ID)
                } else {
                    val preset = PrayerMethodPresets.find(id)
                    if (preset != null) {
                        draft = settings.prayer.applyingPreset(preset).toDraft().copy(
                            timeFormat = draft.timeFormat,
                            timeStandard = draft.timeStandard,
                        )
                    }
                }
                prayerMessage = null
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
