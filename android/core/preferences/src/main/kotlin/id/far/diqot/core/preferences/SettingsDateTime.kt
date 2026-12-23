package id.far.diqot.core.preferences

import java.time.ZoneId

const val GENERIC_LOCATION_CURRENT = "Lokasi saat ini"
const val GENERIC_LOCATION_GPS = "Lokasi GPS"

/** Nama lokasi generik (kosong / placeholder GPS) yang perlu di-resolve ke nama tempat nyata. */
fun String.isGenericLocationName(): Boolean {
    val trimmed = trim()
    return trimmed.isEmpty() ||
        trimmed.equals(GENERIC_LOCATION_CURRENT, ignoreCase = true) ||
        trimmed.equals(GENERIC_LOCATION_GPS, ignoreCase = true)
}

/** Zona IANA dengan fallback ke zona perangkat bila nama zona tidak valid. */
fun timezoneOrSystem(timezoneId: String): ZoneId =
    runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.systemDefault())

/**
 * Zona untuk "tanggal hari ini" (Kalender, label Hijriah, tracker sholat):
 * mengikuti pengaturan "Tanggal ikut zona ponsel".
 */
fun UserSettings.dateZone(): ZoneId =
    if (general.dateFollowsPhoneZone) ZoneId.systemDefault() else timezoneOrSystem(location.timezone)
