package id.far.diqot.platform.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Reverse geocoding koordinat menjadi nama tempat yang manusiawi, mis.
 * "Desa Wringinanom, Kecamatan Tongas, Kabupaten Probolinggo".
 *
 * Nama desa/kelurahan diambil dari OpenStreetMap (Nominatim) karena data Geocoder perangkat
 * (Google) di beberapa wilayah pedesaan memakai nama dusun/blok atau batas yang kurang tepat.
 * Kecamatan & kabupaten/kota dilengkapi dari Geocoder perangkat; bila tidak tersedia dipakai
 * komponen dari OpenStreetMap. Saat offline/gagal, otomatis kembali ke Geocoder perangkat.
 */
class PlaceNameResolver(context: Context) {
    private val appContext = context.applicationContext

    suspend fun resolve(latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        val device = resolveWithGeocoder(latitude, longitude)
        val osm = resolveWithOpenStreetMap(latitude, longitude)
        formatCombined(device, osm) ?: device?.rawLine?.takeIf { it.isNotBlank() }
    }

    private fun resolveWithGeocoder(latitude: Double, longitude: Double): PlaceParts? {
        val address = runCatching {
            @Suppress("DEPRECATION")
            Geocoder(appContext, Locale("id", "ID"))
                .getFromLocation(latitude, longitude, 1)
                ?.firstOrNull()
        }.getOrNull() ?: return null
        return parseAddress(address)
    }

    private fun parseAddress(address: Address): PlaceParts {
        val subLocality = address.subLocality.cleanPart()
        val locality = address.locality.cleanPart()
        val subAdmin = address.subAdminArea.cleanPart()
        val admin = address.adminArea.cleanPart()
        val rawLine = address.getAddressLine(0)?.cleanPart()?.takeIf { it.isNotEmpty() }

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
        return PlaceParts(village = village, district = district, city = city, rawLine = rawLine)
    }

    private fun resolveWithOpenStreetMap(latitude: Double, longitude: Double): PlaceParts? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=14&addressdetails=1&accept-language=id" +
                    "&lat=$latitude&lon=$longitude",
            )
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 2_500
                readTimeout = 2_500
                setRequestProperty("User-Agent", "Diqot-Android/0.2 (id.far.diqot.app)")
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val address = JSONObject(body).optJSONObject("address") ?: return null

            val village = firstNonBlank(address, "village", "suburb", "town", "quarter", "hamlet")
            val county = address.optString("county").cleanPart()
            val cityField = address.optString("city").cleanPart()
            val city = when {
                county.isNotEmpty() && county != "null" -> withRegionalPrefix(county, "Kabupaten")
                cityField.isNotEmpty() && cityField != "null" -> withRegionalPrefix(cityField, "Kota")
                else -> null
            }
            val districtRaw = firstNonBlank(address, "city_district", "municipality", "district", "subdistrict")
            val district = districtRaw?.let {
                if (it.startsWith("Kecamatan", true) || it.startsWith("Distrik", true) || it.startsWith("Kota", true)) {
                    it
                } else {
                    "Kecamatan $it"
                }
            }
            if (village == null && district == null && city == null) return null
            PlaceParts(village = village, district = district, city = city)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun formatCombined(device: PlaceParts?, osm: PlaceParts?): String? {
        // Desa/kelurahan: utamakan OpenStreetMap; kecamatan & kabupaten/kota: utamakan Geocoder perangkat.
        val village = osm?.village?.takeIf { it.isNotBlank() } ?: device?.village?.takeIf { it.isNotBlank() }
        val district = device?.district?.takeIf { it.isNotBlank() } ?: osm?.district?.takeIf { it.isNotBlank() }
        val city = device?.city?.takeIf { it.isNotBlank() } ?: osm?.city?.takeIf { it.isNotBlank() }
        val villageLabel = labelVillage(village, city)
        val parts = listOfNotNull(villageLabel, district, city)
            .distinctBy { it.lowercase(Locale.ROOT) }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    private fun labelVillage(village: String?, city: String?): String? {
        if (village.isNullOrBlank()) return null
        return when {
            village.startsWith("Desa", true) || village.startsWith("Kelurahan", true) ||
                village.startsWith("Ds.", true) || village.startsWith("Kel.", true) -> village
            city?.startsWith("Kota", true) == true -> "Kelurahan $village"
            city?.startsWith("Kabupaten", true) == true -> "Desa $village"
            else -> village
        }
    }
}

private data class PlaceParts(
    val village: String? = null,
    val district: String? = null,
    val city: String? = null,
    val rawLine: String? = null,
)

private fun String?.cleanPart(): String = this?.trim().orEmpty()

private fun withRegionalPrefix(name: String, prefix: String): String =
    if (name.startsWith("Kabupaten", true) || name.startsWith("Kota", true)) name else "$prefix $name"

private fun firstNonBlank(json: JSONObject, vararg keys: String): String? {
    for (key in keys) {
        val value = json.optString(key).cleanPart()
        if (value.isNotEmpty() && value != "null") return value
    }
    return null
}
