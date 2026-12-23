package id.far.diqot.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotEmptyState
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotSubpageTopBar
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.sholawat.SholawatCatalog
import id.far.diqot.core.sholawat.SholawatUserState

@Composable
fun SholawatKindListScreen(
    kind: SholawatKind,
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    onBack: () -> Unit,
    onOpenSholawatLengkap: () -> Unit,
    onOpenReading: (String, ReaderSession?) -> Unit,
) {
    val colors = DiqotTheme.colors
    val info = kindInfo(kind)
    BackHandler(onBack = onBack)

    val items = remember(catalog, kind, userState.editedTitles) {
        catalog.readings(kind = kind).map { it.toItemUi(userState.editedTitles) }
    }
    val queueIds = remember(items) { items.map { it.id } }

    DiqotLazyScaffold(
        topBar = { DiqotSubpageTopBar(title = info.title, onBack = onBack) },
        topPadding = DiqotSpacing.Xs,
        bottomInset = DiqotSpacing.Huge,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
    ) {
        if (items.isEmpty()) {
            item(key = "empty") {
                DiqotEmptyState(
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
