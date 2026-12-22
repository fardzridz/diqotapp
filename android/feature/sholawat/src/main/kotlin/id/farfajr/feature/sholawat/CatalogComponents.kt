package id.farfajr.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrTextButton
import id.farfajr.core.nativebridge.SholawatPackageInfo

/** Kartu status kurasi paket konten di bagian bawah hub Sholawat. */
@Composable
internal fun CurationCard(info: SholawatPackageInfo, onOpenSource: () -> Unit) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        color = colors.surfaceMuted,
        elevated = false,
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
    ) {
        FarFajrOverline(text = "Edisi awal · Draf")
        Text(
            text = "Konten masih dalam kurasi",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Text(
            text = info.notes,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Text(
            text = "${info.packageVersion} · ${info.readingCount} bacaan · ${info.passageCount} potongan",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
        FarFajrTextButton(
            text = "Sumber & atribusi",
            onClick = onOpenSource,
            color = colors.textPrimary,
            modifier = Modifier.align(Alignment.End),
        )
    }
}
