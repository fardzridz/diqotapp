package id.far.diqot.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.far.diqot.core.designsystem.DiqotElevation
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme

/**
 * Dialog Auvalys: kartu putih sudut 28 dp tanpa border, ikon bulat opsional,
 * judul & pesan rata tengah, lalu tombol pill lebar di bagian bawah.
 */
@Composable
fun DiqotDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = DiqotIcons.Info,
    message: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
    buttons: @Composable ColumnScope.() -> Unit,
) {
    val colors = DiqotTheme.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // Dialog adalah window terpisah; kaca di dalamnya memakai CanvasBackdrop warna kartu.
        CompositionLocalProvider(
            LocalDiqotPageMirror provides null,
            LocalDiqotGlassFallback provides colors.surface,
        ) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .shadow(
                            elevation = DiqotElevation.Dialog,
                            shape = DiqotShapes.Dialog,
                            ambientColor = colors.shadow.copy(alpha = 0.16f),
                            spotColor = colors.shadow.copy(alpha = 0.20f),
                            clip = false,
                        )
                        .clip(DiqotShapes.Dialog)
                        .background(colors.surface)
                        .padding(horizontal = DiqotSpacing.Xxl, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(DiqotShapes.Pill)
                                .background(colors.surfaceMuted),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.height(DiqotSpacing.Lg))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    if (!message.isNullOrBlank()) {
                        Spacer(Modifier.height(DiqotSpacing.Sm))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    content()
                    Spacer(Modifier.height(DiqotSpacing.Xxl))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
                        content = buttons,
                    )
                }
            }
        }
    }
}

/** Dialog konfirmasi (hapus, reset) dengan tombol pill utama + batal tonal. */
@Composable
fun DiqotConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Batal",
    destructive: Boolean = false,
) {
    val colors = DiqotTheme.colors
    DiqotDialog(
        onDismissRequest = onDismiss,
        title = title,
        icon = if (destructive) DiqotIcons.Trash else DiqotIcons.Info,
        message = message,
        buttons = {
            DiqotPrimaryButton(
                text = confirmLabel,
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (destructive) colors.error else colors.primary,
                contentColor = if (destructive) colors.onError else colors.onPrimary,
            )
            DiqotTonalButton(
                text = dismissLabel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

/** Dialog informasi singkat satu tombol, gaya "Auvalys is free". */
@Composable
fun DiqotInfoDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    buttonLabel: String = "Mengerti",
    icon: ImageVector? = DiqotIcons.Info,
) {
    DiqotDialog(
        onDismissRequest = onDismiss,
        title = title,
        icon = icon,
        message = message,
        buttons = {
            DiqotPrimaryButton(
                text = buttonLabel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

/**
 * Bottom sheet Auvalys: permukaan kaca Liquid Glass (Backdrop Kyant0) dengan sudut atas 28 dp.
 * Dirender oleh [DiqotBottomSheetHost] di jendela yang sama dengan halaman sehingga konten di
 * belakangnya benar-benar diburamkan, direfraksi, dan diberi highlight. Bila host tidak tersedia
 * (mis. pratinjau terisolasi), jatuh kembali ke ModalBottomSheet Material3 solid.
 */
@Composable
fun DiqotBottomSheet(
    onDismissRequest: () -> Unit,
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalDiqotBottomSheetHost.current
    if (host == null) {
        LegacyModalDiqotBottomSheet(
            onDismissRequest = onDismissRequest,
            scrollable = scrollable,
            content = content,
        )
        return
    }
    val key = remember { Any() }
    val latestOnDismiss = rememberUpdatedState(onDismissRequest)
    val latestScrollable = rememberUpdatedState(scrollable)
    val latestContent = rememberUpdatedState(content)
    val entry = remember(key) {
        DiqotBottomSheetEntry(
            key = key,
            scrollable = { latestScrollable.value },
            onDismissRequest = { latestOnDismiss.value() },
            content = { latestContent.value.invoke(this) },
        )
    }
    SideEffect { host.show(entry) }
    DisposableEffect(key) {
        onDispose { host.release(key) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegacyModalDiqotBottomSheet(
    onDismissRequest: () -> Unit,
    scrollable: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DiqotTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = DiqotShapes.Sheet,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = DiqotSpacing.Md, bottom = DiqotSpacing.Xs)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(DiqotShapes.Pill)
                    .background(colors.surfaceInset),
            )
        },
    ) {
        CompositionLocalProvider(
            LocalDiqotPageMirror provides null,
            LocalDiqotGlassFallback provides colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .navigationBarsPadding()
                    .padding(
                        start = DiqotSpacing.ScreenMargin,
                        end = DiqotSpacing.ScreenMargin,
                        top = DiqotSpacing.Xs,
                        bottom = DiqotSpacing.Xxl,
                    ),
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
                content = content,
            )
        }
    }
}

/** Sheet pilihan tunggal dengan tombol radio Auvalys. */
@Composable
fun <T> DiqotSingleChoiceSheet(
    title: String,
    options: List<DiqotChoice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    val colors = DiqotTheme.colors
    DiqotBottomSheet(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { choice ->
                DiqotRadioRow(
                    title = choice.title,
                    description = choice.description,
                    selected = choice.value == selected,
                    onClick = {
                        onSelect(choice.value)
                        onDismiss()
                    },
                )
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
