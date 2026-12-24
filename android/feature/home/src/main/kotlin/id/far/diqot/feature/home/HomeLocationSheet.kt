package id.far.diqot.feature.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.preferences.GENERIC_LOCATION_CURRENT
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.platform.location.DeviceLocationProvider
import id.far.diqot.platform.location.PlaceNameResolver
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private data class LocationSheetMessage(val text: String, val isError: Boolean)

/**
 * Bottom sheet info lokasi lengkap dari pil lokasi di hero Beranda:
 * koordinat, ketinggian, zona waktu, akurasi, sumber (GPS/internet), waktu diperbarui,
 * serta tombol "Perbarui lokasi".
 */
@Composable
internal fun HomeLocationSheet(
    location: LocationSettings,
    onUpdateLocation: (LocationSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locationProvider = remember(context) { DeviceLocationProvider(context) }
    val placeResolver = remember(context) { PlaceNameResolver(context) }
    var refreshing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<LocationSheetMessage?>(null) }

    fun refresh() {
        if (refreshing) return
        refreshing = true
        message = null
        scope.launch {
            val device = locationProvider.currentLocation(timeoutMs = 9_000L)
            refreshing = false
            if (device == null) {
                message = LocationSheetMessage("Lokasi belum ditemukan. Pastikan GPS aktif.", isError = true)
            } else {
                val resolvedName = placeResolver.resolve(device.latitude, device.longitude)
                    ?: GENERIC_LOCATION_CURRENT
                onUpdateLocation(
                    LocationSettings(
                        name = resolvedName,
                        latitude = device.latitude,
                        longitude = device.longitude,
                        elevationM = device.elevationM ?: 0.0,
                        elevationKnown = device.elevationM != null,
                        timezone = TimeZone.getDefault().id,
                        updatedAtEpochMs = device.measuredAtEpochMs,
                        accuracyM = device.accuracyM?.toDouble() ?: -1.0,
                        source = device.provider.orEmpty(),
                    ),
                )
                message = LocationSheetMessage("Lokasi diperbarui.", isError = false)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            locationProvider.hasLocationPermission()
        if (granted) {
            refresh()
        } else {
            message = LocationSheetMessage("Izin lokasi diperlukan untuk memperbarui.", isError = true)
        }
    }

    fun requestRefresh() {
        if (locationProvider.hasLocationPermission()) {
            refresh()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Lokasi",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = location.name,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        DiqotCard(
            color = colors.surfaceMuted,
            elevated = false,
            contentPadding = PaddingValues(horizontal = DiqotSpacing.CardPadding, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            LocationInfoRow("Koordinat", formatCoordinate(location.latitude, location.longitude))
            LocationInfoDivider()
            LocationInfoRow("Ketinggian", if (location.elevationKnown) "${location.elevationM.roundToInt()} m" else "Tidak tersedia")
            LocationInfoDivider()
            LocationInfoRow("Zona waktu", location.timezone)
            LocationInfoDivider()
            LocationInfoRow(
                "Akurasi",
                if (location.accuracyM >= 0.0) "±${location.accuracyM.roundToInt()} m" else "—",
            )
            LocationInfoDivider()
            LocationInfoRow("Sumber", locationSourceLabel(location.source))
            LocationInfoDivider()
            LocationInfoRow("Diperbarui", formatLocationUpdatedAt(location.updatedAtEpochMs))
        }

        message?.let { note ->
            Text(
                text = note.text,
                style = MaterialTheme.typography.bodySmall,
                color = if (note.isError) colors.error else colors.success,
            )
        }

        DiqotPrimaryButton(
            text = if (refreshing) "Memperbarui..." else "Perbarui lokasi",
            icon = DiqotIcons.Refresh,
            loading = refreshing,
            enabled = !refreshing,
            onClick = ::requestRefresh,
            modifier = Modifier.fillMaxWidth(),
        )
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 48.dp,
        )
    }
}

@Composable
private fun LocationInfoRow(label: String, value: String) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Spacer(Modifier.width(DiqotSpacing.Md))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun LocationInfoDivider() {
    val colors = DiqotTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.divider),
    )
}

private fun formatCoordinate(latitude: Double, longitude: Double): String =
    String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

private fun locationSourceLabel(source: String): String = when (source.trim().lowercase(Locale.ROOT)) {
    "gps" -> "GPS"
    "network" -> "Internet (jaringan)"
    "passive" -> "Perkiraan jaringan"
    "" -> "—"
    else -> source.trim()
}

private fun formatLocationUpdatedAt(epochMs: Long): String {
    if (epochMs <= 0L) return "Belum tercatat"
    return SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(epochMs))
}
