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
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState

@Composable
fun MajelisListScreen(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    onBack: () -> Unit,
    onOpenReading: (String, MajelisSession) -> Unit,
    onCreateList: () -> Unit,
    onEditList: (String) -> Unit,
) {
    val colors = FarFajrTheme.colors
    BackHandler(onBack = onBack)
    val summariesById = remember(catalog) { catalog.readings().associateBy { it.id } }
    val lists = userState.majelisLists

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding(),
    ) {
        FarFajrSubpageTopBar(
            title = "Majelis",
            onBack = onBack,
        )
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
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Daftar majelis",
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Susun urutan bacaan untuk dibaca bersama, lalu mulai dengan teks lebih besar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
            if (lists.isEmpty()) {
                item(key = "empty") {
                    FarFajrEmptyState(
                        icon = FarFajrIcons.List,
                        title = "Belum ada daftar majelis",
                        description = "Buat daftar pertamamu, misalnya untuk rutinan malam Jumat atau majelis keluarga.",
                        actionLabel = "Buat daftar majelis",
                        onAction = onCreateList,
                    )
                }
            } else {
                items(lists, key = { it.id }) { list ->
                    val resolved = list.readingIds.mapNotNull { summariesById[it] }
                    MajelisListCard(
                        list = list,
                        readings = resolved,
                        onStart = {
                            if (resolved.isNotEmpty()) {
                                onOpenReading(
                                    resolved.first().id,
                                    MajelisSession(
                                        listId = list.id,
                                        listName = list.name,
                                        readingIds = resolved.map { it.id },
                                    ),
                                )
                            }
                        },
                        onEdit = { onEditList(list.id) },
                    )
                }
                item(key = "new") {
                    FarFajrTonalButton(
                        text = "Buat daftar baru",
                        icon = FarFajrIcons.Plus,
                        onClick = onCreateList,
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = 52.dp,
                    )
                }
            }
        }
    }
}
