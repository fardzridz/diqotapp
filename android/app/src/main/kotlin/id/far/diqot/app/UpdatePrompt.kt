package id.far.diqot.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotDialog
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotTextButton
import kotlinx.coroutines.launch

@Composable
internal fun UpdatePrompt() {
    val context = LocalContext.current
    val updates = remember(context) { AppUpdates.get(context) }
    val state by updates.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var canInstall by remember { mutableStateOf(false) }
    var installError by remember(state.visible) { mutableStateOf<String?>(null) }
    LifecycleResumeEffect(updates) {
        canInstall = context.packageManager.canRequestPackageInstalls()
        updates.onResume()
        onPauseOrDispose { }
    }
    if (!state.visible) return
    val stage = state.stage
    val release = state.release
    val version = release?.version?.versionLabel() ?: BuildConfig.VERSION_NAME.versionLabel()
    val size = release?.let { Formatter.formatFileSize(context, it.size) }
    val title = when (stage) {
        UpdateStage.Checking -> "Memeriksa pembaruan"
        UpdateStage.Current -> "Diqot sudah terbaru"
        UpdateStage.Available -> "Pembaruan tersedia"
        UpdateStage.Downloading -> if (state.percent == 100) "Memeriksa APK" else "Mengunduh pembaruan"
        UpdateStage.Ready -> "Siap dipasang"
        UpdateStage.Verifying -> "Memeriksa APK"
        UpdateStage.Error -> "Pembaruan tertunda"
    }
    val message = when (stage) {
        UpdateStage.Available -> "Diqot $version · $size\nUnduh pembaruan sekarang?"
        UpdateStage.Ready -> if (canInstall) "Diqot $version\nKonfirmasi pemasangan di Android."
            else "Diqot $version\nIzinkan Diqot memasang aplikasi dari sumber ini, lalu kembali dan pilih Pasang."
        UpdateStage.Downloading -> "${state.percent}% dari $size"
        UpdateStage.Error -> state.error
        else -> "Diqot $version"
    }

    fun launch(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            installError = "Pemasang aplikasi tidak tersedia di perangkat ini."
        } catch (_: SecurityException) {
            installError = "Android memblokir pemasangan aplikasi."
        }
    }

    DiqotDialog(
        onDismissRequest = updates::dismiss,
        title = title,
        message = message,
        icon = if (stage == UpdateStage.Current) DiqotIcons.Check else DiqotIcons.Download,
        content = {
            val bar = Modifier.fillMaxWidth().padding(top = 16.dp)
            when (stage) {
                UpdateStage.Checking, UpdateStage.Verifying -> LinearProgressIndicator(modifier = bar)
                UpdateStage.Downloading -> LinearProgressIndicator(progress = { state.percent / 100f }, modifier = bar)
                else -> Unit
            }
            installError?.let { Text(it, color = DiqotTheme.colors.error, style = MaterialTheme.typography.bodySmall) }
        },
        buttons = {
            val width = Modifier.fillMaxWidth()
            when (stage) {
                UpdateStage.Available -> DiqotPrimaryButton("Unduh", updates::download, width)
                UpdateStage.Ready -> DiqotPrimaryButton(if (canInstall) "Pasang" else "Buka izin", {
                    installError = null
                    if (context.packageManager.canRequestPackageInstalls()) {
                        scope.launch { updates.installer()?.let { if (updates.state.value.visible) launch(it) } }
                    } else {
                        launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                    }
                }, width)
                UpdateStage.Error -> DiqotPrimaryButton("Coba lagi", {
                    if (release == null) updates.open() else updates.download()
                }, width)
                UpdateStage.Downloading -> DiqotTextButton("Batalkan unduhan", updates::cancel, width)
                else -> Unit
            }
            val label = when (stage) {
                UpdateStage.Ready, UpdateStage.Available -> "Nanti"
                UpdateStage.Downloading -> "Sembunyikan"
                else -> "Tutup"
            }
            DiqotTextButton(label, updates::dismiss, width)
        },
    )
}
