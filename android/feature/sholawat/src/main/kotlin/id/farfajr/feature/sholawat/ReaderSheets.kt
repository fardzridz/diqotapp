package id.farfajr.feature.sholawat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrBottomSheet
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrPlainIconButton
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrSegmentedPill
import id.farfajr.core.designsystem.components.FarFajrSlider
import id.farfajr.core.designsystem.components.FarFajrSwitch
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.sholawat.ArabicReaderFont
import id.farfajr.core.sholawat.BaitLayout
import id.farfajr.core.sholawat.LatinReaderFont
import id.farfajr.core.sholawat.ReaderDisplayMode
import id.farfajr.core.sholawat.ReaderPreferences
import id.farfajr.core.sholawat.SholawatBookmark
import kotlin.math.roundToInt

@Composable
internal fun ReaderDisplaySheet(
    prefs: ReaderPreferences,
    onUpdate: ((ReaderPreferences) -> ReaderPreferences) -> Unit,
    onEnterFullscreen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    var arabicDraft by remember { mutableFloatStateOf(prefs.arabicSizeSp.toFloat()) }
    var latinDraft by remember { mutableFloatStateOf(prefs.latinSizeSp.toFloat()) }
    val modes = ReaderDisplayMode.entries
    val arabicFonts = ArabicReaderFont.entries
    val latinFonts = LatinReaderFont.entries

    FarFajrBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Tampilan bacaan",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "Preferensi tersimpan otomatis di perangkat.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
            FarFajrOverline(text = "Mode tampilan")
            FarFajrSegmentedPill(
                options = modes.map { it.label },
                selectedIndex = prefs.displayMode.ordinal,
                onSelect = { index ->
                    val mode = modes[index]
                    onUpdate { it.copy(displayMode = mode) }
                },
            )
            Text(
                text = prefs.displayMode.description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
            FarFajrOverline(text = "Susunan bait")
            FarFajrSegmentedPill(
                options = BaitLayout.entries.map { it.label },
                selectedIndex = prefs.baitLayout.ordinal.coerceIn(0, BaitLayout.entries.lastIndex),
                onSelect = { index ->
                    val layout = BaitLayout.entries[index]
                    onUpdate { it.copy(baitLayout = layout) }
                },
            )
            Text(
                text = prefs.baitLayout.description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            DisplaySwitchRow(
                title = "Rapikan kashida (dua kolom)",
                subtitle = "Tarik huruf dengan ـ agar baris dua kolom lebih rata kanan-kiri.",
                checked = prefs.kashida,
                onCheckedChange = { checked -> onUpdate { it.copy(kashida = checked) } },
            )
        }

        if (arabicFonts.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
                FarFajrOverline(text = "Font Arab")
                FarFajrSegmentedPill(
                    options = arabicFonts.map { it.label },
                    selectedIndex = prefs.arabicFont.ordinal.coerceIn(0, arabicFonts.lastIndex),
                    onSelect = { index ->
                        onUpdate { it.copy(arabicFont = arabicFonts[index]) }
                    },
                )
            }
        }
        if (latinFonts.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm)) {
                FarFajrOverline(text = "Font Latin & arti")
                FarFajrSegmentedPill(
                    options = latinFonts.map { it.label },
                    selectedIndex = prefs.latinFont.ordinal.coerceIn(0, latinFonts.lastIndex),
                    onSelect = { index ->
                        onUpdate { it.copy(latinFont = latinFonts[index]) }
                    },
                )
            }
        }

        DisplaySwitchRow(
            title = "Tebalkan teks Arab",
            subtitle = "Huruf Arab memakai ketebalan bold.",
            checked = prefs.boldArabic,
            onCheckedChange = { checked -> onUpdate { it.copy(boldArabic = checked) } },
        )
        DisplaySwitchRow(
            title = "Tebalkan teks Latin & arti",
            subtitle = "Transliterasi dan terjemahan memakai ketebalan bold.",
            checked = prefs.boldLatin,
            onCheckedChange = { checked -> onUpdate { it.copy(boldLatin = checked) } },
        )

        SliderSettingBlock(
            label = "Ukuran huruf Arab",
            valueLabel = "${arabicDraft.roundToInt()} sp",
            value = arabicDraft,
            range = ReaderPreferences.ARABIC_SIZE_RANGE.first.toFloat()..ReaderPreferences.ARABIC_SIZE_RANGE.last.toFloat(),
            steps = ReaderPreferences.ARABIC_SIZE_RANGE.last - ReaderPreferences.ARABIC_SIZE_RANGE.first - 1,
            onValueChange = { arabicDraft = it },
            onCommit = { onUpdate { it.copy(arabicSizeSp = arabicDraft.roundToInt()) } },
        )
        SliderSettingBlock(
            label = "Ukuran huruf Latin & arti",
            valueLabel = "${latinDraft.roundToInt()} sp",
            value = latinDraft,
            range = ReaderPreferences.LATIN_SIZE_RANGE.first.toFloat()..ReaderPreferences.LATIN_SIZE_RANGE.last.toFloat(),
            steps = ReaderPreferences.LATIN_SIZE_RANGE.last - ReaderPreferences.LATIN_SIZE_RANGE.first - 1,
            onValueChange = { latinDraft = it },
            onCommit = { onUpdate { it.copy(latinSizeSp = latinDraft.roundToInt()) } },
        )

        DisplaySwitchRow(
            title = "Layar tetap menyala",
            subtitle = "Mencegah layar tidur saat membaca.",
            checked = prefs.keepScreenOn,
            onCheckedChange = { checked -> onUpdate { it.copy(keepScreenOn = checked) } },
        )

        FarFajrTonalButton(
            text = "Layar penuh",
            icon = FarFajrIcons.Expand,
            onClick = onEnterFullscreen,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
        FarFajrTonalButton(
            text = "Selesai",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}

@Composable
private fun DisplaySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
        FarFajrSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SliderSettingBlock(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
            )
        }
        FarFajrSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            onValueChangeFinished = onCommit,
        )
    }
}

@Composable
internal fun BookmarkSheet(
    bookmarks: List<SholawatBookmark>,
    currentPassage: ReaderBlock.PassageItem?,
    onSaveCurrent: (ReaderBlock.PassageItem) -> Unit,
    onRemove: (SholawatBookmark) -> Unit,
    onJump: (SholawatBookmark) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    FarFajrBottomSheet(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Bookmark",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = currentPassage?.let {
                    "Posisi saat ini: ${it.sectionTitle}, potongan ke-${it.passageNumberInSection}."
                } ?: "Pilih posisi bacaan untuk ditandai.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        FarFajrPrimaryButton(
            text = "Simpan posisi ini",
            icon = FarFajrIcons.BookmarkOutline,
            onClick = { currentPassage?.let(onSaveCurrent) },
            enabled = currentPassage != null,
            modifier = Modifier.fillMaxWidth(),
        )
        if (bookmarks.isEmpty()) {
            Text(
                text = "Belum ada bookmark di bacaan ini. Bookmark membantumu menandai posisi yang ingin dibuka lagi nanti.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        } else {
            FarFajrOverline(text = "Tersimpan (${bookmarks.size})")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
            ) {
                bookmarks.forEach { bookmark ->
                    FarFajrCard(
                        color = colors.surfaceMuted,
                        elevated = false,
                        shape = RoundedCornerShape(FarFajrRadius.Card),
                        contentPadding = PaddingValues(
                            start = FarFajrSpacing.Md,
                            end = FarFajrSpacing.Xs,
                            top = FarFajrSpacing.Sm,
                            bottom = FarFajrSpacing.Sm,
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(FarFajrRadius.Sm))
                                    .clickable(role = Role.Button) { onJump(bookmark) }
                                    .padding(vertical = FarFajrSpacing.Sm),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${bookmark.sectionTitle} · potongan ${bookmark.passageIndex + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = bookmark.preview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${formatRelativeTime(bookmark.createdAtEpochMs)} · ketuk untuk buka",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary,
                                )
                            }
                            FarFajrPlainIconButton(
                                icon = FarFajrIcons.Trash,
                                contentDescription = "Hapus bookmark",
                                onClick = { onRemove(bookmark) },
                                tint = colors.error,
                                iconSize = 20.dp,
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
