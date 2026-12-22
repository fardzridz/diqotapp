package id.farfajr.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.nativebridge.SholawatKind
import id.farfajr.core.sholawat.MajelisList
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState

/**
 * Isi tab Kumpulan Kustom (tahap awal): daftar kumpulan yang sudah ada + mulai/ubah/buat.
 * Bagian catatan & detail kumpulan lengkap menyusul di tahap berikutnya.
 */
@Composable
internal fun KumpulanKustomTab(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    onStartKumpulan: (MajelisList, ReaderSession) -> Unit,
    onCreateKumpulan: () -> Unit,
    onEditKumpulan: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val validIds = remember(catalog, userState.customReadings) {
        catalog.readings(kind = SholawatKind.Sholawat).map { it.id }.toSet() +
            userState.customReadings.map { it.id }
    }
    val lists = userState.majelisLists

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FarFajrSpacing.ScreenMargin,
            end = FarFajrSpacing.ScreenMargin,
            top = FarFajrSpacing.Sm,
            bottom = FarFajrSpacing.Huge,
        ),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Kumpulan",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${lists.size} kumpulan",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }
        }
        if (lists.isEmpty()) {
            item(key = "empty") {
                FarFajrEmptyState(
                    icon = FarFajrIcons.List,
                    title = "Belum ada kumpulan",
                    description = "Buat daftar bacaan untuk dibaca bersama, misalnya rutinan malam Jumat.",
                    actionLabel = "Buat kumpulan",
                    onAction = onCreateKumpulan,
                )
            }
        } else {
            items(items = lists, key = { it.id }) { list ->
                val resolved = list.readingIds.filter { it in validIds }
                val session = ReaderSession(
                    readingIds = resolved,
                    listId = list.id,
                    listName = list.name,
                )
                KumpulanTabCard(
                    list = list,
                    readingCount = resolved.size,
                    onStart = if (resolved.isNotEmpty()) {
                        { onStartKumpulan(list, session) }
                    } else {
                        null
                    },
                    onEdit = { onEditKumpulan(list.id) },
                )
            }
            item(key = "new") {
                FarFajrTonalButton(
                    text = "Buat kumpulan baru",
                    icon = FarFajrIcons.Plus,
                    onClick = onCreateKumpulan,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 52.dp,
                )
            }
        }
    }
}

@Composable
private fun KumpulanTabCard(
    list: MajelisList,
    readingCount: Int,
    onStart: (() -> Unit)?,
    onEdit: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        onClick = onStart,
        contentPadding = PaddingValues(
            start = FarFajrSpacing.Md,
            end = 4.dp,
            top = FarFajrSpacing.Md,
            bottom = FarFajrSpacing.Md,
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FarFajrIconTile(
                icon = FarFajrIcons.List,
                size = 44.dp,
                containerColor = colors.surfaceMuted,
                tint = colors.textPrimary,
            )
            Spacer(Modifier.width(FarFajrSpacing.Md))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = list.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                val noteSuffix = if (list.note.isNotBlank()) " · ada catatan" else ""
                Text(
                    text = "$readingCount bacaan$noteSuffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            FarFajrPlainIconButton(
                icon = FarFajrIcons.Edit,
                contentDescription = "Ubah kumpulan ${list.name}",
                onClick = onEdit,
                tint = colors.textSecondary,
                iconSize = 20.dp,
            )
        }
    }
}
