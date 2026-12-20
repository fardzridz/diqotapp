package id.farfajr.feature.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrChoice
import id.farfajr.core.designsystem.components.FarFajrField
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrRadioRow
import id.farfajr.core.designsystem.components.FarFajrSegmentedPill
import id.farfajr.core.designsystem.components.FarFajrSingleChoiceSheet
import id.farfajr.core.designsystem.components.FarFajrSwitch
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerMethodPresets
import id.farfajr.core.preferences.PrayerTimeFormat
import id.farfajr.core.preferences.PrayerTimeStandard
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.preferences.applyingPreset

@Composable
internal fun SettingsPrayerSection(
    settings: UserSettings,
    onUpdatePrayer: (PrayerCalculationSettings) -> Unit,
) {
    val colors = FarFajrTheme.colors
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

    Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md)) {
        SettingsSectionHeader(
            title = "Metode & parameter",
            subtitle = "Pilih preset atau ubah manual. Parameter perlu validasi ahli falak sebelum jadi acuan resmi.",
        )

        FarFajrCard(
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(FarFajrRadius.Md))
                    .clickable(role = Role.Button) { showMethodSheet = true }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FarFajrIconTile(icon = FarFajrIcons.Tune)
                Spacer(Modifier.width(FarFajrSpacing.Md))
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
                Spacer(Modifier.width(FarFajrSpacing.Sm))
                Icon(
                    imageVector = FarFajrIcons.ChevronRight,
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
                horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
            ) {
                FarFajrField(
                    label = "Fajr (°)",
                    value = draft.fajrAngle,
                    onValueChange = { value -> updateDraftAsCustom { it.copy(fajrAngle = value) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                FarFajrField(
                    label = "Isya (°)",
                    value = draft.ishaAngle,
                    onValueChange = { value -> updateDraftAsCustom { it.copy(ishaAngle = value) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
            ) {
                FarFajrField(
                    label = "Maghrib (°)",
                    value = draft.maghribAngle,
                    onValueChange = { value -> updateDraftAsCustom { it.copy(maghribAngle = value) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                FarFajrField(
                    label = "Ashar (1/2)",
                    value = draft.asrShadowFactor,
                    onValueChange = { value -> updateDraftAsCustom { it.copy(asrShadowFactor = value) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
            ) {
                FarFajrField(
                    label = "Imsak (mnt)",
                    value = draft.imsakMinutes,
                    onValueChange = { value -> updateDraftAsCustom { it.copy(imsakMinutes = value) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                FarFajrField(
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
                Spacer(Modifier.width(FarFajrSpacing.Sm))
                FarFajrSwitch(
                    checked = draft.altitudeCorrection,
                    onCheckedChange = { checked ->
                        updateDraftAsCustom { it.copy(altitudeCorrection = checked) }
                    },
                )
            }
        }

        FarFajrCard(
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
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

        FarFajrCard(
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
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
                    modifier = Modifier.padding(start = FarFajrSpacing.Xs),
                )
                val formats = PrayerTimeFormat.entries
                FarFajrSegmentedPill(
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
                    modifier = Modifier.padding(start = FarFajrSpacing.Xs, bottom = 2.dp),
                )
                PrayerTimeStandard.entries.forEach { standard ->
                    FarFajrRadioRow(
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
            MessageLine(message, modifier = Modifier.padding(horizontal = FarFajrSpacing.CardPadding))
        }
        FarFajrPrimaryButton(
            text = "Simpan pengaturan waktu sholat",
            onClick = ::savePrayerSettings,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showMethodSheet) {
        val choices = buildList {
            PrayerMethodPresets.all.forEach { preset ->
                add(FarFajrChoice(preset.id, preset.label, preset.description))
            }
            if (knownPreset == null) {
                add(FarFajrChoice(PrayerMethodPresets.CUSTOM_ID, "Kustom", "Parameter diubah manual."))
            }
        }
        FarFajrSingleChoiceSheet(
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
        horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
    ) {
        FarFajrField(
            label = labelA,
            value = valueA,
            onValueChange = onChangeA,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        FarFajrField(
            label = labelB,
            value = valueB,
            onValueChange = onChangeB,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
    }
}
