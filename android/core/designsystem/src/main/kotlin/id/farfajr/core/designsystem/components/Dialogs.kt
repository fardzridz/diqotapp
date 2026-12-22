package id.farfajr.core.designsystem.components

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
import id.farfajr.core.designsystem.FarFajrElevation
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme

/**
 * Dialog Auvalys: kartu putih sudut 28 dp tanpa border, ikon bulat opsional,
 * judul & pesan rata tengah, lalu tombol pill lebar di bagian bawah.
 */
@Composable
fun FarFajrDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = FarFajrIcons.Info,
    message: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
    buttons: @Composable ColumnScope.() -> Unit,
) {
    val colors = FarFajrTheme.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // Dialog adalah window terpisah; kaca di dalamnya memakai CanvasBackdrop warna kartu.
        CompositionLocalProvider(
            LocalFarFajrPageMirror provides null,
            LocalFarFajrGlassFallback provides colors.surface,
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
                            elevation = FarFajrElevation.Dialog,
                            shape = FarFajrShapes.Dialog,
                            ambientColor = colors.shadow.copy(alpha = 0.16f),
                            spotColor = colors.shadow.copy(alpha = 0.20f),
                            clip = false,
                        )
                        .clip(FarFajrShapes.Dialog)
                        .background(colors.surface)
                        .padding(horizontal = FarFajrSpacing.Xxl, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(FarFajrShapes.Pill)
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
                        Spacer(Modifier.height(FarFajrSpacing.Lg))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    if (!message.isNullOrBlank()) {
                        Spacer(Modifier.height(FarFajrSpacing.Sm))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    content()
                    Spacer(Modifier.height(FarFajrSpacing.Xxl))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
                        content = buttons,
                    )
                }
            }
        }
    }
}

/** Dialog konfirmasi (hapus, reset) dengan tombol pill utama + batal tonal. */
@Composable
fun FarFajrConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Batal",
    destructive: Boolean = false,
) {
    val colors = FarFajrTheme.colors
    FarFajrDialog(
        onDismissRequest = onDismiss,
        title = title,
        icon = if (destructive) FarFajrIcons.Trash else FarFajrIcons.Info,
        message = message,
        buttons = {
            FarFajrPrimaryButton(
                text = confirmLabel,
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (destructive) colors.error else colors.primary,
                contentColor = if (destructive) colors.onError else colors.onPrimary,
            )
            FarFajrTonalButton(
                text = dismissLabel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

/** Dialog informasi singkat satu tombol, gaya "Auvalys is free". */
@Composable
fun FarFajrInfoDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    buttonLabel: String = "Mengerti",
    icon: ImageVector? = FarFajrIcons.Info,
) {
    FarFajrDialog(
        onDismissRequest = onDismiss,
        title = title,
        icon = icon,
        message = message,
        buttons = {
            FarFajrPrimaryButton(
                text = buttonLabel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

/** Bottom sheet Auvalys: sudut atas 28 dp, permukaan penuh, handle tipis, tanpa border. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarFajrBottomSheet(
    onDismissRequest: () -> Unit,
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FarFajrTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = FarFajrShapes.Sheet,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = FarFajrSpacing.Md, bottom = FarFajrSpacing.Xs)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(FarFajrShapes.Pill)
                    .background(colors.surfaceInset),
            )
        },
    ) {
        // Sheet adalah window terpisah; mirror halaman (LayerBackdrop) tidak sejajar koordinat
        // dan tidak boleh memantulkan konten di balik sheet. Kontrol di dalam sheet memakai
        // fallback kaca solid (warna permukaan) agar LiquidButton/Toggle/Slider tetap benar.
        CompositionLocalProvider(
            LocalFarFajrPageMirror provides null,
            LocalFarFajrGlassFallback provides colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .navigationBarsPadding()
                    .padding(
                        start = FarFajrSpacing.ScreenMargin,
                        end = FarFajrSpacing.ScreenMargin,
                        top = FarFajrSpacing.Xs,
                        bottom = FarFajrSpacing.Xxl,
                    ),
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
                content = content,
            )
        }
    }
}

/** Sheet pilihan tunggal dengan tombol radio Auvalys. */
@Composable
fun <T> FarFajrSingleChoiceSheet(
    title: String,
    options: List<FarFajrChoice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    val colors = FarFajrTheme.colors
    FarFajrBottomSheet(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs)) {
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
                FarFajrRadioRow(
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
        FarFajrTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}
