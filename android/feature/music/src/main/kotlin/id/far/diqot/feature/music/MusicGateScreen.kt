package id.far.diqot.feature.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotIconCircle
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.music.MusicModuleInstallProgress
import id.far.diqot.core.music.formatMusicFileSize
import kotlin.math.roundToInt

/**
 * Halaman gate saat paket Modul Alhan belum terpasang:
 * unduh paket data (manifest + paket JSON), tampilkan progres/kesalahan, lalu fitur terbuka.
 */
@Composable
internal fun MusicGateScreen(
    installProgress: MusicModuleInstallProgress?,
    installError: String?,
    onInstallModule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val installing = installProgress != null
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(
                    start = DiqotSpacing.Xxl,
                    end = DiqotSpacing.Xxl,
                    top = DiqotSpacing.Xl,
                    bottom = DiqotSpacing.BottomNavSpace + DiqotSpacing.Xl,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            DiqotIconCircle(
                icon = DiqotIcons.Music,
                size = 84.dp,
                containerColor = colors.primaryContainer,
                tint = colors.onPrimaryContainer,
                iconSize = 36.dp,
            )
            Spacer(Modifier.height(DiqotSpacing.Xl))
            Text(
                text = "Modul Alhan belum terpasang",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(DiqotSpacing.Sm))
            Text(
                text = "Unduh paket modul sekali untuk mengaktifkan pencarian, pemutar, dan unduhan lagu. " +
                    "Paket modul hanya berisi data pengaturan, bukan aplikasi baru.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            if (installProgress != null) {
                Spacer(Modifier.height(DiqotSpacing.Xl))
                InstallProgressCard(progress = installProgress)
            } else if (!installError.isNullOrBlank()) {
                Spacer(Modifier.height(DiqotSpacing.Xl))
                DiqotCard(
                    contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
                ) {
                    Text(
                        text = "Modul belum terpasang",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = installError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                    )
                }
            }

            Spacer(Modifier.height(DiqotSpacing.Xxl))
            DiqotPrimaryButton(
                text = when {
                    installing -> "Mengunduh modul…"
                    !installError.isNullOrBlank() -> "Coba lagi"
                    else -> "Unduh modul Alhan"
                },
                icon = if (installing) null else DiqotIcons.Download,
                loading = installing,
                enabled = !installing,
                onClick = onInstallModule,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(DiqotSpacing.Lg))
            Text(
                text = "Sumber lagu: YouTube Music (tidak resmi).",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun InstallProgressCard(progress: MusicModuleInstallProgress) {
    val colors = DiqotTheme.colors
    val label = when (progress) {
        MusicModuleInstallProgress.FetchingManifest -> "Mengambil informasi modul…"
        is MusicModuleInstallProgress.Downloading -> "Mengunduh paket modul…"
        MusicModuleInstallProgress.Verifying -> "Memeriksa paket modul…"
    }
    DiqotCard(
        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
        )
        val barModifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(DiqotShapes.Pill)
        val fraction = (progress as? MusicModuleInstallProgress.Downloading)?.fraction
        if (progress is MusicModuleInstallProgress.Downloading && fraction != null) {
            LinearProgressIndicator(
                progress = { fraction },
                modifier = barModifier,
                color = colors.primary,
                trackColor = colors.surfaceInset,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
            )
            val percent = (fraction * 100f).roundToInt()
            val sizeLabel = if (progress.totalBytes > 0L) {
                "${formatMusicFileSize(progress.bytesRead)} / ${formatMusicFileSize(progress.totalBytes)}"
            } else {
                formatMusicFileSize(progress.bytesRead)
            }
            Text(
                text = "$percent% · $sizeLabel",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        } else {
            LinearProgressIndicator(
                modifier = barModifier,
                color = colors.primary,
                trackColor = colors.surfaceInset,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
            )
        }
    }
}
