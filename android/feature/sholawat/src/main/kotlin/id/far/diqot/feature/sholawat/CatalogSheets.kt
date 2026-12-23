package id.far.diqot.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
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
    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Sumber & atribusi",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "Buku Sholawat Nusantara",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        DiqotCard(
            color = colors.surfaceMuted,
            elevated = false,
            shape = DiqotShapes.Card,
            contentPadding = PaddingValues(horizontal = DiqotSpacing.CardPadding, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            SourceMetaRow(label = "Versi paket", value = info.packageVersion)
            SourceDivider()
            SourceMetaRow(
                label = "Isi",
                value = "${info.readingCount} bacaan · ${info.passageCount} potongan",
            )
            val updated = info.updatedAt.substringBefore('T').trim()
            if (updated.isNotEmpty()) {
                SourceDivider()
                SourceMetaRow(label = "Diperbarui", value = updated)
            }
        }

        if (info.notes.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Catatan kurasi",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                DiqotCard(
                    color = colors.surfaceMuted,
                    elevated = false,
                    shape = DiqotShapes.Card,
                    contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Text(
                        text = info.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }
        SourceSection(
            title = "Status konten",
            body = "Edisi awal masih berstatus draf dan belum direview ahli. Sumber dan atribusi tiap bacaan tampil di bagian akhir bacaan.",
        )
        SourceSection(
            title = "Lisensi",
            body = "Font antarmuka Plus Jakarta Sans dan font bacaan Amiri — SIL Open Font License 1.1.",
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
private fun SourceMetaRow(label: String, value: String) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Spacer(Modifier.width(DiqotSpacing.Md))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun SourceDivider() {
    val colors = DiqotTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.divider),
    )
}

@Composable
private fun SourceSection(title: String, body: String) {
    val colors = DiqotTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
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
