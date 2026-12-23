package id.far.diqot.platform.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Reverse geocoding koordinat GPS menjadi nama tempat yang manusiawi, mis.
 * "Desa Tongas Wetan, Kecamatan Tongas, Kabupaten Probolinggo".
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
        val subLocality = address.subLocality.cleanPart()
        val locality = address.locality.cleanPart()
        val subAdmin = address.subAdminArea.cleanPart()
        val admin = address.adminArea.cleanPart()

        val localityIsDistrict = locality.startsWith("Kecamatan", ignoreCase = true) ||
            locality.startsWith("Distrik", ignoreCase = true)
        val subAdminIsCity = subAdmin.startsWith("Kabupaten", ignoreCase = true) ||
            subAdmin.startsWith("Kota", ignoreCase = true)
        val subLocalityIsDistrict = subLocality.startsWith("Kecamatan", ignoreCase = true) ||
            subLocality.startsWith("Distrik", ignoreCase = true)

        var district: String? = null
        var city: String? = null
        var village: String? = null

        when {
            localityIsDistrict -> {
                district = locality
                city = subAdmin.ifEmpty { null } ?: admin.ifEmpty { null }
                village = subLocality.takeIf {
                    it.isNotEmpty() && !it.equals(district, true) && !it.equals(city, true)
                }
            }

            subAdminIsCity -> {
                city = subAdmin
                if (subLocalityIsDistrict) {
                    district = subLocality
                    village = locality.takeIf {
                        it.isNotEmpty() && !it.equals(district, true) && !it.equals(city, true)
                    }
                } else {
                    village = subLocality.takeIf { it.isNotEmpty() && !it.equals(city, true) }
                    district = locality.takeIf {
                        it.isNotEmpty() && !it.equals(city, true) && !it.equals(village, true)
                    }
                }
            }

            else -> {
                city = when {
                    subAdmin.isNotEmpty() && !subAdmin.equals(admin, true) -> subAdmin
                    admin.isNotEmpty() -> admin
                    else -> null
                }
                if (subLocalityIsDistrict) {
                    district = subLocality
                } else {
                    village = subLocality.takeIf {
                        it.isNotEmpty() && !it.equals(locality, true) && !it.equals(city, true)
                    }
                    district = locality.takeIf {
                        it.isNotEmpty() && !it.equals(city, true) && !it.equals(village, true)
                    }
                }
            }
        }

        // Beri label Desa/Kelurahan bila nama desa belum menyertakan label dan jenis kota diketahui.
        val villageLabel = when {
            village == null -> null
            village.startsWith("Desa", true) || village.startsWith("Kelurahan", true) ||
                village.startsWith("Ds.", true) || village.startsWith("Kel.", true) -> village
            city?.startsWith("Kota", true) == true -> "Kelurahan $village"
            city?.startsWith("Kabupaten", true) == true -> "Desa $village"
            else -> village
        }
        val parts = listOfNotNull(
            villageLabel?.takeIf { it.isNotBlank() },
            district?.takeIf { it.isNotBlank() },
            city?.takeIf { it.isNotBlank() },
        ).distinctBy { it.lowercase(Locale.ROOT) }
        if (parts.isNotEmpty()) return parts.joinToString(", ")
        return address.getAddressLine(0)?.cleanPart()?.takeIf { it.isNotEmpty() }
    }
}

private fun String?.cleanPart(): String = this?.trim().orEmpty()
