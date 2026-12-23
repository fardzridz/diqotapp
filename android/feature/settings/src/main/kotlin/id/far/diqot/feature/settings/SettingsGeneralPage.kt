package id.far.diqot.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.preferences.GeneralSettings
import id.far.diqot.core.preferences.InsertPosition

@Composable
internal fun SettingsGeneralPage(
    general: GeneralSettings,
    onUpdateGeneral: (GeneralSettings) -> Unit,
    onOpenHelp: () -> Unit,
) {
    var showInsertSheet by remember { mutableStateOf(false) }

    SettingsSubpage(title = "Umum") {
        SettingsSectionHeader(title = "Tanggal")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Moon,
                title = "Tanggal ikut zona ponsel",
                subtitle = "Tanggal Hijriah mengikuti zona perangkat",
                checked = general.dateFollowsPhoneZone,
                onCheckedChange = { onUpdateGeneral(general.copy(dateFollowsPhoneZone = it)) },
            )
        }

        SettingsSectionHeader(title = "Bacaan")
        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.List,
                title = "Letak bacaan baru",
                subtitle = "Saat menambah ke kumpulan",
                trailingText = general.insertPosition.label,
                onClick = { showInsertSheet = true },
            )
        }

        SettingsSectionHeader(title = "Bantuan")
        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Globe,
                title = "Panduan & FAQ",
                subtitle = "Cara pakai & solusi singkat",
                onClick = onOpenHelp,
            )
        }
    }

    if (showInsertSheet) {
        DiqotSingleChoiceSheet(
            title = "Letak bacaan baru",
            options = InsertPosition.entries.map { DiqotChoice(it, it.label) },
            selected = general.insertPosition,
            onSelect = { position -> onUpdateGeneral(general.copy(insertPosition = position)) },
            onDismiss = { showInsertSheet = false },
        )
    }
}
