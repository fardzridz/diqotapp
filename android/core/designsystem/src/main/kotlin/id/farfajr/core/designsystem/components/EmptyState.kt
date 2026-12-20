package id.farfajr.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme

/** Empty state gaya Auvalys: ikon bulat tonal, judul tebal, deskripsi, satu tombol pill. */
@Composable
fun FarFajrEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    tone: Color = FarFajrTheme.colors.surfaceMuted,
) {
    val colors = FarFajrTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = FarFajrSpacing.Huge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
    ) {
        FarFajrIconCircle(
            icon = icon,
            size = 64.dp,
            containerColor = tone,
            tint = colors.textSecondary,
            iconSize = 28.dp,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = FarFajrSpacing.Md),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(FarFajrSpacing.Xs))
            FarFajrPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}
