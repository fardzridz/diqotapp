package id.far.diqot.platform.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Reverse geocoding koordinat GPS menjadi nama tempat yang manusiawi, mis.
 * "Kraksaan, Probolinggo" (kecamatan/kelurahan, kota/kabupaten).
 * Memakai Geocoder sistem Android (bisa online/offline tergantung perangkat);
 * bila gagal mengembalikan null agar pemanggil memakai fallback.
 */
class PlaceNameResolver(context: Context) {
    private val appContext = context.applicationContext

    suspend fun resolve(latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        runCatching {
            @Suppress("DEPRECATION")
            val results = Geocoder(appContext, Locale("id", "ID"))
                .getFromLocation(latitude, longitude, 1)
            val address = results?.firstOrNull() ?: return@withContext null
            format(address)
        }.getOrNull()
    }

    private fun format(address: Address): String? {
        val subLocality = address.subLocality?.trim().orEmpty()
        val locality = address.locality?.trim().orEmpty()
        val subAdmin = address.subAdminArea?.trim().orEmpty()
        val admin = address.adminArea?.trim().orEmpty()

        // Di Indonesia: locality sering berisi "Kecamatan X" dan subAdminArea "Kabupaten/Kota Y",
        // sedangkan subLocality adalah desa/kelurahan. Prioritaskan kecamatan + kabupaten/kota.
        val localityIsDistrict = locality.startsWith("Kecamatan", ignoreCase = true) ||
            locality.startsWith("Distrik", ignoreCase = true)
        val subAdminIsCity = subAdmin.startsWith("Kabupaten", ignoreCase = true) ||
            subAdmin.startsWith("Kota", ignoreCase = true)

        val district: String
        val city: String?
        when {
            localityIsDistrict -> {
                district = locality
                city = subAdmin.takeIf { it.isNotEmpty() && it != district }
                    ?: admin.takeIf { it.isNotEmpty() && it != district }
            }
            subAdminIsCity -> {
                city = subAdmin
                district = subLocality.takeIf { it.isNotEmpty() } ?: locality.takeIf { it != city }.orEmpty()
            }
            else -> {
                district = subLocality.takeIf { it.isNotEmpty() } ?: locality
                city = when {
                    locality.isNotEmpty() && locality != district -> locality
                    subAdmin.isNotEmpty() && subAdmin != district -> subAdmin
                    admin.isNotEmpty() && admin != district -> admin
                    else -> null
                }
            }
        }
        val parts = listOfNotNull(district.takeIf { it.isNotEmpty() }, city?.takeIf { it.isNotEmpty() }).distinct()
        if (parts.isNotEmpty()) return parts.joinToString(", ")
        return address.getAddressLine(0)?.trim()?.takeIf { it.isNotEmpty() }
    }
}
