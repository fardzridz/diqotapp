package id.farfajr.feature.sholawat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrTag
import id.farfajr.core.nativebridge.SholawatVerification

/**
 * Kartu bacaan bersama untuk Hub (hasil cari), Favorit, dan daftar jenis.
 * Menampilkan jenis/kind, judul tampilan, ringkasan, judul Arab, keterangan, dan status verifikasi.
 */
@Composable
internal fun SholawatReadingItemCard(
    item: SholawatItemUi,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val fonts = FarFajrTheme.fonts
    FarFajrCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FarFajrOverline(text = item.typeLabel)
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                if (item.summary.isNotBlank()) {
                    Text(
                        text = item.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (item.arabicTitle.isNotBlank()) {
                Spacer(Modifier.width(FarFajrSpacing.Md))
                Text(
                    text = item.arabicTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = fonts.arabicUi,
                        fontSize = 20.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Normal,
                        textDirection = TextDirection.Rtl,
                        textAlign = TextAlign.Right,
                    ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 112.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(FarFajrSpacing.Sm))
            VerificationTag(verification = item.verification)
        }
    }
}

@Composable
internal fun VerificationTag(verification: SholawatVerification?) {
    val colors = FarFajrTheme.colors
    val label = verificationLabel(verification)
    when (verification) {
        SholawatVerification.Reviewed -> FarFajrTag(
            text = label,
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
        )
        SholawatVerification.Verified -> FarFajrTag(
            text = label,
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
        )
        SholawatVerification.Draft, null -> FarFajrTag(
            text = label,
            containerColor = colors.surfaceMuted,
            contentColor = colors.textSecondary,
        )
    }
}
