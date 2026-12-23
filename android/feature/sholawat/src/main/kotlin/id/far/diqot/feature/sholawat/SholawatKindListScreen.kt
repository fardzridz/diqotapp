package id.far.diqot.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotEmptyState
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotSubpageTopBar
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.sholawat.MajmukPackActions
import id.far.diqot.core.sholawat.MajmukPackUi
import id.far.diqot.core.sholawat.SholawatCatalog
import id.far.diqot.core.sholawat.SholawatUserState

@Composable
fun SholawatKindListScreen(
    kind: SholawatKind,
    catalog: SholawatCatalog,
    pack: MajmukPackUi,
    userState: SholawatUserState,
    actions: MajmukPackActions,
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
    val needsGate = !pack.installed
    var showPackSheet by remember { mutableStateOf(false) }

    DiqotLazyScaffold(
        topBar = {
            DiqotSubpageTopBar(
                title = info.title,
                onBack = onBack,
                trailing = {
                    if (pack.installed) {
                        SholawatPackTopBarButton(
                            pack = pack,
                            onClick = { showPackSheet = true },
                        )
                    }
                },
            )
        },
        topPadding = DiqotSpacing.Sm,
        bottomInset = DiqotSpacing.Huge,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
    ) {
        if (needsGate) {
            item(key = "pack-gate") {
                SholawatPackGate(
                    kind = kind,
                    info = info,
                    pack = pack,
                    onInstall = { actions.install(kind) },
                )
            }
            return@DiqotLazyScaffold
        }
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

    if (showPackSheet) {
        SholawatPackInfoSheet(
            pack = pack,
            onDismiss = { showPackSheet = false },
            onInstall = { actions.install(kind) },
            onCheckUpdates = actions.checkUpdates,
            onDelete = { actions.deletePack(kind) },
        )
    }
}
