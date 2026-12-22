package id.farfajr.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar
import id.farfajr.core.nativebridge.SholawatKind
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState

@Composable
fun SholawatKindListScreen(
    kind: SholawatKind,
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    onBack: () -> Unit,
    onOpenSholawatLengkap: () -> Unit,
    onOpenReading: (String, ReaderSession?) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val info = kindInfo(kind)
    BackHandler(onBack = onBack)

    val items = remember(catalog, kind, userState.editedTitles) {
        catalog.readings(kind = kind).map { it.toItemUi(userState.editedTitles) }
    }
    val queueIds = remember(items) { items.map { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding(),
    ) {
        FarFajrSubpageTopBar(title = info.title, onBack = onBack)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = FarFajrSpacing.ScreenMargin,
                end = FarFajrSpacing.ScreenMargin,
                top = FarFajrSpacing.Xs,
                bottom = FarFajrSpacing.Huge,
            ),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
        ) {
            if (items.isEmpty()) {
                item(key = "empty") {
                    FarFajrEmptyState(
                        icon = kindIcon(kind),
                        title = info.emptyTitle,
                        description = info.emptyDescription,
                        actionLabel = "Buka Sholawat Lengkap",
                        onAction = onOpenSholawatLengkap,
                    )
                }
            } else {
                item(key = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = info.listSubtitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "${items.size} ${info.unitLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                    }
                }
                items(items = items, key = { it.id }) { item ->
                    val meta = if (kind == SholawatKind.KitabMaulid) {
                        "${item.author} · ${item.sectionCount} bab"
                    } else {
                        "${item.author} · ${item.sectionCount} bagian"
                    }
                    SholawatReadingItemCard(
                        item = item,
                        meta = meta,
                        onClick = { onOpenReading(item.id, ReaderSession(readingIds = queueIds)) },
                    )
                }
            }
        }
    }
}
