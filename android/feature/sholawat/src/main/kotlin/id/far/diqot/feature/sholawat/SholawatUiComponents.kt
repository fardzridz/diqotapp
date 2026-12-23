package id.far.diqot.feature.sholawat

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
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotTag
import id.far.diqot.core.nativebridge.SholawatVerification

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
    val colors = DiqotTheme.colors
    val fonts = DiqotTheme.fonts
    DiqotCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DiqotOverline(text = item.typeLabel)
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
                Spacer(Modifier.width(DiqotSpacing.Md))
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
            Spacer(Modifier.width(DiqotSpacing.Sm))
            VerificationTag(verification = item.verification)
        }
    }
}

@Composable
internal fun VerificationTag(verification: SholawatVerification?) {
    val colors = DiqotTheme.colors
    val label = verificationLabel(verification)
    when (verification) {
        SholawatVerification.Reviewed -> DiqotTag(
            text = label,
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
        )
        SholawatVerification.Verified -> DiqotTag(
            text = label,
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
        )
        SholawatVerification.Draft, null -> DiqotTag(
            text = label,
            containerColor = colors.surfaceMuted,
            contentColor = colors.textSecondary,
        )
    }
}
