package id.farfajr.feature.settings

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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrField
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.preferences.GENERIC_LOCATION_CURRENT
import id.farfajr.core.preferences.LocationSettings
import id.farfajr.platform.location.DeviceLocationProvider
import id.farfajr.platform.location.PlaceNameResolver
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.TimeZone

@Composable
internal fun SettingsLocationSection(
    location: LocationSettings,
    onUpdateLocation: (LocationSettings) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locationProvider = remember(context) { DeviceLocationProvider(context) }
    val placeResolver = remember(context) { PlaceNameResolver(context) }

    var gpsLoading by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<UiMessage?>(null) }
    var name by remember(location) { mutableStateOf(location.name) }
    var latitude by remember(location) { mutableStateOf(formatNumber(location.latitude)) }
    var longitude by remember(location) { mutableStateOf(formatNumber(location.longitude)) }
    var elevation by remember(location) { mutableStateOf(formatNumber(location.elevationM)) }
    var timezone by remember(location) { mutableStateOf(location.timezone) }

    fun fetchGpsLocation() {
        gpsLoading = true
        locationMessage = null
        scope.launch {
            val deviceLocation = locationProvider.currentLocation()
            gpsLoading = false
            if (deviceLocation == null) {
                locationMessage = UiMessage(
                    "Lokasi tidak ditemukan. Pastikan GPS aktif atau isi lokasi manual.",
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
                        elevationM = deviceLocation.elevationM,
                        timezone = TimeZone.getDefault().id,
                    )
                )
                locationMessage = UiMessage(
                    "Lokasi GPS diperbarui: $resolvedName (${"%.4f".format(deviceLocation.latitude)}, ${"%.4f".format(deviceLocation.longitude)}).",
                    isError = false,
                )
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
            fetchGpsLocation()
        } else {
            locationMessage = UiMessage("Izin lokasi ditolak. Kamu tetap bisa mengisi lokasi manual.", isError = true)
        }
    }

    fun requestGps() {
        if (gpsLoading) return
        if (locationProvider.hasLocationPermission()) {
            fetchGpsLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    fun saveManualLocation() {
        val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
        val lon = longitude.trim().replace(',', '.').toDoubleOrNull()
        val elev = elevation.trim().replace(',', '.').toDoubleOrNull()
        val tz = timezone.trim()
        val error = when {
            name.isBlank() -> "Nama lokasi tidak boleh kosong."
            lat == null || lat !in -90.0..90.0 -> "Lintang harus angka -90 sampai 90."
            lon == null || lon !in -180.0..180.0 -> "Bujur harus angka -180 sampai 180."
            elev == null || elev !in -500.0..9000.0 -> "Ketinggian harus angka -500 sampai 9000 meter."
            tz.isBlank() || runCatching { ZoneId.of(tz) }.isFailure -> "Zona waktu harus nama IANA, contoh Asia/Jakarta."
            else -> null
        }
        if (error != null) {
            locationMessage = UiMessage(error, isError = true)
            return
        }
        if (lat == null || lon == null || elev == null) return
        onUpdateLocation(
            LocationSettings(
                name = name.trim(),
                latitude = lat,
                longitude = lon,
                elevationM = elev,
                timezone = tz,
            )
        )
        locationMessage = UiMessage("Lokasi manual disimpan.", isError = false)
    }

    Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md)) {
        Text(
            text = "Dipakai untuk jadwal sholat. Semua diproses lokal di perangkat.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = FarFajrSpacing.CardPadding),
        )
        FarFajrCard(
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FarFajrIconTile(icon = FarFajrIcons.Location)
                Spacer(Modifier.width(FarFajrSpacing.Md))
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
                        text = "${formatNumber(location.latitude)}, ${formatNumber(location.longitude)} · ${formatNumber(location.elevationM)} m · ${location.timezone}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
            FarFajrPrimaryButton(
                text = if (gpsLoading) "Mencari lokasi..." else "Gunakan lokasi GPS",
                icon = FarFajrIcons.Location,
                loading = gpsLoading,
                enabled = !gpsLoading,
                onClick = ::requestGps,
                modifier = Modifier.fillMaxWidth(),
            )
            locationMessage?.let { MessageLine(it) }
        }

        FarFajrCard(
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
        ) {
            Text(
                text = "Lokasi manual",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            FarFajrField(
                label = "Nama lokasi",
                value = name,
                onValueChange = { name = it; locationMessage = null },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
            ) {
                FarFajrField(
                    label = "Lintang",
                    value = latitude,
                    onValueChange = { latitude = it; locationMessage = null },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                FarFajrField(
                    label = "Bujur",
                    value = longitude,
                    onValueChange = { longitude = it; locationMessage = null },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
            ) {
                FarFajrField(
                    label = "Ketinggian (m)",
                    value = elevation,
                    onValueChange = { elevation = it; locationMessage = null },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                FarFajrField(
                    label = "Zona waktu",
                    value = timezone,
                    onValueChange = { timezone = it; locationMessage = null },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.weight(1f),
                )
            }
            FarFajrTonalButton(
                text = "Simpan lokasi manual",
                onClick = ::saveManualLocation,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
        }
    }
}
