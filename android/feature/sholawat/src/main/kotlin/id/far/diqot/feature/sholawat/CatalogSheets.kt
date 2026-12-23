package id.far.diqot.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.nativebridge.SholawatPackageInfo
import id.far.diqot.core.sholawat.SholawatCatalog
import id.far.diqot.core.sholawat.SholawatCustomReading
import id.far.diqot.core.sholawat.SholawatHistoryEntry

@Composable
internal fun SourceInfoSheet(info: SholawatPackageInfo, onDismiss: () -> Unit) {
    val colors = DiqotTheme.colors
    DiqotBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "Sumber & atribusi",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        Text(
            text = "Paket ${info.title} versi ${info.packageVersion} (${info.packageId}, skema ${info.schemaVersion}). Diperbarui ${info.updatedAt}. Total ${info.readingCount} bacaan dan ${info.passageCount} potongan.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        DiqotCard(
            color = colors.surfaceMuted,
            elevated = false,
            shape = DiqotShapes.Card,
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
        ) {
            Text(
                text = info.notes,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Text(
            text = "Status konten",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Text(
            text = "Seluruh bacaan pada edisi awal berstatus draf dan belum direview ahli. Teks lengkap Burdah, Diba, Barzanji, Simtudduror, Qasidah Mudhariyah, dan bacaan majelis lain menyusul setelah kurasi dan verifikasi. Sumber dan atribusi tiap bacaan tampil di bagian akhir reader.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Text(
            text = "Font bacaan: Amiri (SIL Open Font License 1.1). Font antarmuka: Plus Jakarta Sans (SIL Open Font License 1.1).",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}

@Composable
internal fun HistorySheet(
    history: List<SholawatHistoryEntry>,
    catalog: SholawatCatalog,
    customReadings: List<SholawatCustomReading> = emptyList(),
    editedTitles: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit,
    onOpenReading: (String) -> Unit,
) {
    val colors = DiqotTheme.colors
    val entries = remember(history, catalog, customReadings, editedTitles) {
        val summaryById = catalog.readings().associateBy { it.id }
        val customById = customReadings.associateBy { it.id }
        history.mapNotNull { entry ->
            val item = when {
                summaryById[entry.readingId] != null -> summaryById.getValue(entry.readingId).toItemUi(editedTitles)
                customById[entry.readingId] != null -> customById.getValue(entry.readingId).toItemUi(editedTitles)
                else -> null
            }
            item?.let { it to entry }
        }
    }
    DiqotBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "Riwayat baca",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        if (entries.isEmpty()) {
            Text(
                text = "Belum ada riwayat bacaan.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
            ) {
                entries.forEach { (item, entry) ->
                    DiqotCard(
                        onClick = { onOpenReading(item.id) },
                        color = colors.surfaceMuted,
                        elevated = false,
                        shape = DiqotShapes.Card,
                        contentPadding = PaddingValues(
                            start = DiqotSpacing.CardPadding,
                            end = DiqotSpacing.Md,
                            top = DiqotSpacing.Md,
                            bottom = DiqotSpacing.Md,
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "${item.typeLabel} · ${formatRelativeTime(entry.lastOpenedAtEpochMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                            Icon(
                                imageVector = DiqotIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier
                                    .padding(start = DiqotSpacing.Sm)
                                    .size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}
