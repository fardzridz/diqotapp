package id.far.diqot.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.preferences.GENERIC_LOCATION_CURRENT
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.platform.location.DeviceLocationProvider
import id.far.diqot.platform.location.PlaceNameResolver
import kotlinx.coroutines.launch
import java.util.TimeZone

/**
 * Pengaturan → Lokasi: lokasi diambil otomatis dari perangkat (saat aplikasi dibuka & saat kembali
 * ke depan) agar jadwal sholat dan arah kiblat selalu mengikuti tempat pengguna. Halaman ini hanya
 * menampilkan lokasi aktif dan tombol untuk memperbarui sekarang; tidak ada input manual.
 */
@Composable
internal fun SettingsLocationSection(
    location: LocationSettings,
    onUpdateLocation: (LocationSettings) -> Unit,
) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locationProvider = remember(context) { DeviceLocationProvider(context) }
    val placeResolver = remember(context) { PlaceNameResolver(context) }

    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<UiMessage?>(null) }

    fun refreshLocation() {
        if (loading) return
        loading = true
        message = null
        scope.launch {
            val deviceLocation = locationProvider.currentLocation()
            loading = false
            if (deviceLocation == null) {
                message = UiMessage(
                    "Lokasi belum ditemukan. Pastikan GPS aktif lalu coba lagi.",
                    isError = true,
                )
            } else {
                val resolvedName = placeResolver.resolve(deviceLocation.latitude, deviceLocation.longitude)
                    ?: GENERIC_LOCATION_CURRENT
                onUpdateLocation(
                    LocationSettings(
                        name = resolvedName,
                        latitude = deviceLocation.latitude,
                        longitude = deviceLocation.longitude,
                        elevationM = deviceLocation.elevationM ?: 0.0,
                        elevationKnown = deviceLocation.elevationM != null,
                        timezone = TimeZone.getDefault().id,
                        updatedAtEpochMs = deviceLocation.measuredAtEpochMs,
                        accuracyM = deviceLocation.accuracyM?.toDouble() ?: -1.0,
                        source = deviceLocation.provider.orEmpty(),
                    ),
                )
                message = UiMessage("Lokasi diperbarui: $resolvedName.", isError = false)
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
            refreshLocation()
        } else {
            message = UiMessage("Izin lokasi ditolak. Izinkan Lokasi agar jadwal tetap akurat.", isError = true)
        }
    }

    fun requestRefresh() {
        if (loading) return
        if (locationProvider.hasLocationPermission()) {
            refreshLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
        Text(
            text = "Lokasi diambil otomatis dari perangkat saat Diqot dibuka, jadi jadwal sholat dan arah kiblat selalu mengikuti tempatmu. Nama desa/kelurahan diambil dari OpenStreetMap (Nominatim); kecamatan & kabupaten/kota dari Geocoder perangkat.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding),
        )
        DiqotCard(
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DiqotIconTile(icon = DiqotIcons.Location)
                Spacer(Modifier.width(DiqotSpacing.Md))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${formatNumber(location.latitude)}, ${formatNumber(location.longitude)} · ${if (location.elevationKnown) formatNumber(location.elevationM) + " m" else "Tinggi belum tersedia"} · ${location.timezone}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
            DiqotPrimaryButton(
                text = if (loading) "Memperbarui lokasi..." else "Perbarui lokasi sekarang",
                icon = DiqotIcons.Refresh,
                loading = loading,
                enabled = !loading,
                onClick = ::requestRefresh,
                modifier = Modifier.fillMaxWidth(),
            )
            message?.let { MessageLine(it) }
        }
        Text(
            text = "Hanya koordinat yang dikirim untuk mengambil nama tempat (OpenStreetMap/Geocoder); tidak ada akun atau data pribadi yang diunggah. © OpenStreetMap contributors (ODbL 1.0).",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding),
        )
    }
}
