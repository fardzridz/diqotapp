package id.far.diqot.platform.prayeraudio

import androidx.annotation.RawRes

/** Satu aset audio peringatan sholat yang dibundel di `res/raw`. */
data class PrayerAudioAsset(
    val id: String,
    val title: String,
    @RawRes val resId: Int,
)

/** Katalog aset audio: chime singkat + azan Subuh & Reguler. */
object PrayerAudioCatalog {
    const val DEFAULT_CHIME_ID = "notif_chime_040"
    const val DEFAULT_ADHAN_SUBUH_ID = "adhan_subuh_afasy"
    const val DEFAULT_ADHAN_REGULER_ID = "adhan_reguler_hamathani"

    val chimes: List<PrayerAudioAsset> = listOf(
        PrayerAudioAsset("notif_chime_click", "Klik lembut", R.raw.notif_chime_click),
        PrayerAudioAsset("notif_chime_018", "Notif 018", R.raw.notif_chime_018),
        PrayerAudioAsset("notif_chime_040", "Notif 040", R.raw.notif_chime_040),
        PrayerAudioAsset("notif_chime_051", "Notif 051", R.raw.notif_chime_051),
        PrayerAudioAsset("notif_chime_056", "Notif 056", R.raw.notif_chime_056),
        PrayerAudioAsset("notif_chime_060", "Notif 060", R.raw.notif_chime_060),
        PrayerAudioAsset("notif_chime_09", "Notif 09", R.raw.notif_chime_09),
    )

    val adhanSubuh: List<PrayerAudioAsset> = listOf(
        PrayerAudioAsset("adhan_subuh_afasy", "Mishary Rashid Alafasy (Subuh)", R.raw.adhan_subuh_afasy),
    )

    val adhanReguler: List<PrayerAudioAsset> = listOf(
        PrayerAudioAsset("adhan_reguler_hamathani", "Majed al Hamathani (Reguler)", R.raw.adhan_reguler_hamathani),
    )

    fun findChime(id: String?): PrayerAudioAsset? = chimes.firstOrNull { it.id == id }

    fun findAdhanSubuh(id: String?): PrayerAudioAsset? = adhanSubuh.firstOrNull { it.id == id }

    fun findAdhanReguler(id: String?): PrayerAudioAsset? = adhanReguler.firstOrNull { it.id == id }

    fun resolveChime(id: String?): PrayerAudioAsset =
        findChime(id) ?: chimes.first { it.id == DEFAULT_CHIME_ID }

    fun resolveAdhanSubuh(id: String?): PrayerAudioAsset =
        findAdhanSubuh(id) ?: adhanSubuh.first { it.id == DEFAULT_ADHAN_SUBUH_ID }

    fun resolveAdhanReguler(id: String?): PrayerAudioAsset =
        findAdhanReguler(id) ?: adhanReguler.first { it.id == DEFAULT_ADHAN_REGULER_ID }
}
