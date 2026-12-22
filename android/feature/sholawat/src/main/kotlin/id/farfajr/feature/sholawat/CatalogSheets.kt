package id.farfajr.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrBottomSheet
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.nativebridge.SholawatPackageInfo
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatCustomReading
import id.farfajr.core.sholawat.SholawatHistoryEntry

@Composable
internal fun SourceInfoSheet(info: SholawatPackageInfo, onDismiss: () -> Unit) {
    val colors = FarFajrTheme.colors
    FarFajrBottomSheet(onDismissRequest = onDismiss) {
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
        FarFajrCard(
            color = colors.surfaceMuted,
            elevated = false,
            shape = RoundedCornerShape(FarFajrRadius.Card),
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs),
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
            text = "Font bacaan: Amiri (SIL Open Font License 1.1). Font antarmuka: Inter (SIL Open Font License 1.1).",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
        FarFajrTonalButton(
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
    val colors = FarFajrTheme.colors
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
    FarFajrBottomSheet(onDismissRequest = onDismiss) {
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
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
            ) {
                entries.forEach { (item, entry) ->
                    FarFajrCard(
                        onClick = { onOpenReading(item.id) },
                        color = colors.surfaceMuted,
                        elevated = false,
                        shape = RoundedCornerShape(FarFajrRadius.Card),
                        contentPadding = PaddingValues(
                            start = FarFajrSpacing.CardPadding,
                            end = FarFajrSpacing.Md,
                            top = FarFajrSpacing.Md,
                            bottom = FarFajrSpacing.Md,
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
                                imageVector = FarFajrIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier
                                    .padding(start = FarFajrSpacing.Sm)
                                    .size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        FarFajrTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}
