package id.farfajr.core.tasbih

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import kotlin.random.Random

private val Context.tasbihDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "far_fajr_tasbih",
)

/**
 * Penyimpanan Tasbih Digital di DataStore terpisah:
 * sesi berjalan (dzikir, hitungan, target) + riwayat sesi yang diselesaikan.
 */
class TasbihRepository(context: Context) {
    private val dataStore = context.applicationContext.tasbihDataStore

    val state: Flow<TasbihState> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> TasbihCodec.decodeState(preferences[Keys.stateJson]) }

    private suspend fun update(transform: (TasbihState) -> TasbihState) {
        dataStore.edit { preferences ->
            val current = TasbihCodec.decodeState(preferences[Keys.stateJson])
            val next = sanitizeTasbihState(transform(current))
            preferences[Keys.stateJson] = TasbihCodec.encodeState(next)
        }
    }

    suspend fun increment() = update { it.incremented() }

    suspend fun decrement() = update { it.decremented() }

    suspend fun resetCount() = update { it.copy(count = 0) }

    suspend fun setDzikir(label: String) = update { current ->
        current.copy(dzikir = normalizeTasbihDzikir(label, current.dzikir))
    }

    suspend fun setTarget(target: Int) = update { current ->
        current.copy(target = normalizeTasbihTarget(target))
    }

    /** Simpan sesi berjalan (bila ada hitungan) ke riwayat lalu mulai dari 0. */
    suspend fun finishSession(nowMs: Long = System.currentTimeMillis()) = update { current ->
        if (current.count <= 0) return@update current
        val session = TasbihSession(
            id = newTasbihSessionId(nowMs),
            dzikir = current.dzikir,
            count = current.count,
            target = current.target,
            completedAtEpochMs = nowMs,
        )
        current.copy(
            count = 0,
            history = listOf(session) + current.history,
        )
    }

    suspend fun deleteHistoryEntry(sessionId: String) = update { current ->
        current.copy(history = current.history.filterNot { it.id == sessionId })
    }

    suspend fun clearHistory() = update { current -> current.copy(history = emptyList()) }

    /** Ganti seluruh state (dipakai saat memulihkan cadangan lokal). */
    suspend fun replaceState(state: TasbihState) {
        dataStore.edit { preferences ->
            preferences[Keys.stateJson] = TasbihCodec.encodeState(sanitizeTasbihState(state))
        }
    }

    private object Keys {
        val stateJson = stringPreferencesKey("tasbih_state_json")
    }
}

fun newTasbihSessionId(
    epochMs: Long = System.currentTimeMillis(),
    suffix: Int = Random.nextInt(1000, 10_000),
): String = "tasbih-$epochMs-$suffix"
