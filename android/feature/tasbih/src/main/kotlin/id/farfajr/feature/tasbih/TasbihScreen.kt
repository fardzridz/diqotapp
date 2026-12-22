package id.farfajr.feature.tasbih

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrConfirmDialog
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.designsystem.components.rememberHapticLongPress
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.tasbih.TasbihDefaults
import id.farfajr.core.tasbih.TasbihState
import id.farfajr.core.tasbih.isTasbihTargetReached

@Composable
fun TasbihScreen(
    state: TasbihState,
    actions: TasbihActions,
    onBack: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val hapticTick = rememberHapticTick()
    val hapticLong = rememberHapticLongPress()
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    var showDzikirSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (fullscreen) fullscreen = false else onBack()
    }

    TasbihFullscreenEffect(fullscreen)

    fun onCounterTap() {
        val next = (state.count + 1).coerceAtMost(TasbihDefaults.MAX_COUNT)
        if (isTasbihTargetReached(next, state.target)) {
            hapticLong()
        } else {
            hapticTick()
        }
        actions.increment()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .then(if (fullscreen) Modifier else Modifier.systemBarsPadding()),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!fullscreen) {
                TasbihTopBar(
                    historyCount = state.history.size,
                    onBack = onBack,
                    onOpenHistory = { showHistorySheet = true },
                    onEnterFullscreen = { fullscreen = true },
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(
                            start = FarFajrSpacing.ScreenMargin,
                            end = FarFajrSpacing.ScreenMargin,
                            top = FarFajrSpacing.Xs,
                            bottom = FarFajrSpacing.Sm,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        FarFajrSpacing.Xl,
                        Alignment.CenterVertically,
                    ),
                ) {
                    if (fullscreen) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "TASBIH DIGITAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary,
                            )
                            Text(
                                text = state.dzikir,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        DzikirSelector(
                            dzikir = state.dzikir,
                            onClick = { showDzikirSheet = true },
                        )
                    }
                    TasbihCounter(
                        count = state.count,
                        target = state.target,
                        onTap = ::onCounterTap,
                    )
                    if (!fullscreen) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
                        ) {
                            TargetSelector(
                                target = state.target,
                                onSelect = actions.setTarget,
                                onCustom = { showTargetDialog = true },
                            )
                            Text(
                                text = "Ketuk lingkaran untuk menghitung",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }
                    }
                }
            }
            if (!fullscreen) {
                TasbihActionBar(
                    count = state.count,
                    onUndo = actions.undo,
                    onReset = { if (state.count > 0) showResetDialog = true },
                    onFinish = actions.finish,
                )
            }
        }

        if (fullscreen) {
            FarFajrGlassCircleButton(
                icon = FarFajrIcons.Collapse,
                contentDescription = "Keluar layar penuh",
                onClick = { fullscreen = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(FarFajrSpacing.ScreenMargin),
            )
        }
    }

    if (showTargetDialog) {
        TasbihTargetDialog(
            initialTarget = state.target,
            onDismiss = { showTargetDialog = false },
            onSave = actions.setTarget,
        )
    }
    if (showResetDialog) {
        FarFajrConfirmDialog(
            title = "Reset hitungan?",
            message = "Hitungan ${state.count} akan dikembalikan ke 0 tanpa disimpan ke riwayat.",
            confirmLabel = "Reset",
            destructive = true,
            onConfirm = {
                showResetDialog = false
                actions.reset()
            },
            onDismiss = { showResetDialog = false },
        )
    }
    if (showClearHistoryDialog) {
        FarFajrConfirmDialog(
            title = "Hapus semua riwayat?",
            message = "${state.history.size} sesi tasbih akan dihapus dari perangkat.",
            confirmLabel = "Hapus",
            destructive = true,
            onConfirm = {
                showClearHistoryDialog = false
                actions.clearHistory()
            },
            onDismiss = { showClearHistoryDialog = false },
        )
    }
    if (showDzikirSheet) {
        TasbihDzikirSheet(
            currentDzikir = state.dzikir,
            onSelect = actions.setDzikir,
            onDismiss = { showDzikirSheet = false },
        )
    }
    if (showHistorySheet) {
        TasbihHistorySheet(
            history = state.history,
            onDelete = actions.deleteHistory,
            onRequestClearAll = {
                showHistorySheet = false
                showClearHistoryDialog = true
            },
            onDismiss = { showHistorySheet = false },
        )
    }
}

@Composable
private fun TasbihTopBar(
    historyCount: Int,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onEnterFullscreen: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FarFajrSpacing.Sm, vertical = FarFajrSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FarFajrGlassCircleButton(
            icon = FarFajrIcons.ArrowLeft,
            contentDescription = "Kembali",
            onClick = onBack,
        )
        Spacer(Modifier.width(FarFajrSpacing.Sm))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = "Tasbih Digital",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Hitung dzikir dengan tenang",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(FarFajrSpacing.Xs))
        FarFajrGlassCircleButton(
            icon = FarFajrIcons.Expand,
            contentDescription = "Masuk layar penuh",
            onClick = onEnterFullscreen,
        )
        Spacer(Modifier.width(FarFajrSpacing.Xs))
        Box {
            FarFajrGlassCircleButton(
                icon = FarFajrIcons.History,
                contentDescription = if (historyCount > 0) {
                    "Riwayat tasbih, $historyCount sesi"
                } else {
                    "Riwayat tasbih"
                },
                onClick = onOpenHistory,
            )
            if (historyCount > 0) {
                val label = if (historyCount > 99) "99+" else historyCount.toString()
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(RoundedCornerShape(FarFajrRadius.Pill))
                        .background(colors.accent)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                        .semantics { contentDescription = "$historyCount sesi tersimpan" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.W700,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun TasbihActionBar(
    count: Int,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = FarFajrSpacing.ScreenMargin,
                end = FarFajrSpacing.ScreenMargin,
                top = FarFajrSpacing.Sm,
                bottom = FarFajrSpacing.Md,
            ),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
        ) {
            FarFajrTonalButton(
                text = "Undo",
                icon = FarFajrIcons.Undo,
                onClick = onUndo,
                enabled = count > 0,
                modifier = Modifier.weight(1f),
                minHeight = 52.dp,
            )
            FarFajrTonalButton(
                text = "Reset",
                icon = FarFajrIcons.Refresh,
                onClick = onReset,
                enabled = count > 0,
                modifier = Modifier.weight(1f),
                minHeight = 52.dp,
            )
        }
        FarFajrPrimaryButton(
            text = "Selesai & Simpan",
            icon = FarFajrIcons.Check,
            onClick = onFinish,
            enabled = count > 0,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
