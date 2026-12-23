package id.far.diqot.feature.sholawat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.designsystem.components.LocalDiqotPageMirror
import id.far.diqot.core.nativebridge.SholawatPackageInfo
import id.far.diqot.core.nativebridge.SholawatReadingDetail
import id.far.diqot.core.nativebridge.SholawatVerification
import id.far.diqot.core.sholawat.isCustomReading

/** Tombol pill kecil "Sumber & atribusi" di akhir bacaan; membuka sheet info lengkap. */
@Composable
internal fun ReaderSourceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // Tombol ini berada di dalam LazyColumn yang direkam sebagai mirror halaman.
        // Jangan biarkan glass surface memakai mirror yang sama sebagai backdrop (self-inclusion
        // memicu RenderNode cycle / native crash saat item ini masuk viewport).
        CompositionLocalProvider(LocalDiqotPageMirror provides null) {
            DiqotTonalButton(
                text = "Sumber & atribusi",
                icon = DiqotIcons.Info,
                onClick = onClick,
                minHeight = 40.dp,
                horizontalPadding = DiqotSpacing.Lg,
            )
        }
    }
}

@Composable
internal fun ReaderSourceSheet(
    reading: SholawatReadingDetail,
    info: SholawatPackageInfo?,
    originalTitle: String,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val custom = reading.isCustomReading
    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Text(
            text = "Sumber & atribusi",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
            MetaRow(
                label = "Penyusun / penisbatan",
                value = if (custom) "Konten pribadi pengguna" else reading.author,
            )
            MetaRow(label = "Sumber teks", value = if (custom) "-" else reading.source)
            MetaRow(label = "Atribusi", value = if (custom) "-" else reading.attribution)
            MetaRow(label = "Lisensi", value = if (custom) "-" else reading.license)
            if (originalTitle.isNotBlank() && originalTitle != reading.title) {
                MetaRow(label = "Judul asli", value = originalTitle)
            }
            MetaRow(
                label = "Status konten",
                value = if (custom) {
                    KUSTOM_VERIFICATION_LABEL
                } else {
                    when (reading.verification) {
                        SholawatVerification.Draft -> "Draf, belum direview ahli"
                        SholawatVerification.Reviewed -> "Sudah ditinjau"
                        SholawatVerification.Verified -> "Terverifikasi"
                    }
                },
            )
        }
        if (custom) {
            Text(
                text = "Konten ini dibuat pengguna di perangkat ini dan bukan bagian dari paket konten terverifikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceMuted, DiqotShapes.Md)
                    .padding(DiqotSpacing.Md),
            )
        } else if (reading.verification == SholawatVerification.Draft) {
            Text(
                text = "Teks, transliterasi, dan terjemahan ini belum direview ahli. Gunakan sebagai draf bacaan, bukan rujukan tunggal.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceMuted, DiqotShapes.Md)
                    .padding(DiqotSpacing.Md),
            )
        }
        if (info != null) {
            Text(
                text = "${info.title} · ${info.packageVersion} · ${info.readingCount} bacaan, ${info.passageCount} potongan",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        } else {
            Text(
                text = "Konten kustom pengguna",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    val colors = DiqotTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
        )
    }
}
