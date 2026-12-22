package id.farfajr.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.worshipTrackerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "far_fajr_worship",
)

private const val KEY_PREFIX = "completed_"
private const val RETENTION_DAYS = 60L
private const val LEGACY_PREFS_NAME = "far_fajr_home_tracker"
private const val LEGACY_DATE_PREFIX = "tracker_"
private const val LEGACY_MIGRATED_KEY = "migrated_to_datastore"

/**
 * Catatan sholat harian per tanggal (5 waktu wajib) di DataStore.
 * - Reaktif lewat [entries] (peta tanggal ISO → nama key sholat yang selesai).
 * - Key lebih tua dari 60 hari dipangkas otomatis saat data diubah.
 * - Dipakai Beranda, ikut backup/restore, dan bisa dihapus dari Pengaturan → Data.
 */
class WorshipTrackerRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.worshipTrackerDataStore

    val entries: Flow<Map<String, Set<String>>> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toTrackerEntries() }

    suspend fun toggle(date: LocalDate, slotKey: String) {
        if (slotKey.isBlank()) return
        dataStore.edit { preferences ->
            // Pakai tanggal catatan (mengikuti dateZone pengguna), bukan zona ponsel default.
            pruneOldEntries(preferences, today = date)
            val key = trackerKey(date)
            val current = preferences[key] ?: emptySet()
            val next = if (slotKey in current) current - slotKey else current + slotKey
            if (next.isEmpty()) {
                preferences.remove(key)
            } else {
                preferences[key] = next
            }
        }
    }

    /** Ganti seluruh catatan (dipakai saat memulihkan cadangan lokal). */
    suspend fun replaceAll(entries: Map<String, Set<String>>) {
        val sanitized = sanitizeTrackerEntries(entries)
        dataStore.edit { preferences ->
            val existingKeys = preferences.asMap().keys
                .map { it.name }
                .filter { it.startsWith(KEY_PREFIX) }
            existingKeys.forEach { name ->
                preferences.remove(stringSetPreferencesKey(name))
            }
            sanitized.forEach { (date, keys) ->
                val parsedDate = LocalDate.parse(date)
                preferences[trackerKey(parsedDate)] = keys
            }
        }
    }

    suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.asMap().keys
                .map { it.name }
                .filter { it.startsWith(KEY_PREFIX) }
                .forEach { name -> preferences.remove(stringSetPreferencesKey(name)) }
        }
    }

    /**
     * Pindahkan catatan lama dari SharedPreferences (`far_fajr_home_tracker`, versi sebelum Tahap 2)
     * ke DataStore satu kali, lalu tandai selesai agar tidak diulang.
     */
    suspend fun migrateLegacyPrefs() {
        val prefs = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(LEGACY_MIGRATED_KEY, false)) return
        val legacy = prefs.all.mapNotNull { (rawKey, value) ->
            if (!rawKey.startsWith(LEGACY_DATE_PREFIX)) return@mapNotNull null
            val date = runCatching {
                LocalDate.parse(rawKey.removePrefix(LEGACY_DATE_PREFIX))
            }.getOrNull() ?: return@mapNotNull null
            @Suppress("UNCHECKED_CAST")
            val keys = (value as? Set<String>).orEmpty().filter { it.isNotBlank() }.toSet()
            if (keys.isEmpty()) null else date to keys
        }
        if (legacy.isNotEmpty()) {
            dataStore.edit { preferences ->
                pruneOldEntries(preferences)
                legacy.forEach { (date, keys) ->
                    val key = trackerKey(date)
                    val existing = preferences[key].orEmpty()
                    preferences[key] = existing + keys
                }
            }
        }
        val editor = prefs.edit()
        prefs.all.keys
            .filter { it.startsWith(LEGACY_DATE_PREFIX) }
            .forEach { editor.remove(it) }
        editor.putBoolean(LEGACY_MIGRATED_KEY, true).apply()
    }
}

private fun trackerKey(date: LocalDate) = stringSetPreferencesKey(KEY_PREFIX + date.toString())

/** Buang tanggal tidak valid / key kosong sebelum disimpan (dipakai restore cadangan). */
internal fun sanitizeTrackerEntries(entries: Map<String, Set<String>>): Map<String, Set<String>> = buildMap {
    entries.forEach { (date, keys) ->
        val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull() ?: return@forEach
        val cleaned = keys.filter { it.isNotBlank() }.toSet()
        if (cleaned.isNotEmpty()) put(parsedDate.toString(), cleaned)
    }
}

private fun Preferences.toTrackerEntries(today: LocalDate = LocalDate.now()): Map<String, Set<String>> {
    val cutoff = today.minusDays(RETENTION_DAYS)
    return buildMap {
        asMap().forEach { (key, value) ->
            val name = key.name
            if (!name.startsWith(KEY_PREFIX)) return@forEach
            val date = runCatching { LocalDate.parse(name.removePrefix(KEY_PREFIX)) }.getOrNull() ?: return@forEach
            if (date.isBefore(cutoff)) return@forEach
            @Suppress("UNCHECKED_CAST")
            val keys = (value as? Set<String>) ?: return@forEach
            if (keys.isNotEmpty()) put(date.toString(), keys.toSet())
        }
    }
}

private fun pruneOldEntries(preferences: MutablePreferences, today: LocalDate = LocalDate.now()) {
    val cutoff = today.minusDays(RETENTION_DAYS)
    val staleNames = preferences.asMap().keys
        .map { it.name }
        .filter { name ->
            if (!name.startsWith(KEY_PREFIX)) return@filter false
            val date = runCatching { LocalDate.parse(name.removePrefix(KEY_PREFIX)) }.getOrNull()
            date == null || date.isBefore(cutoff)
        }
    staleNames.forEach { name -> preferences.remove(stringSetPreferencesKey(name)) }
}
