package id.far.diqot.core.music

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicNativeBridge
import id.far.diqot.core.nativebridge.MusicSong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.musicDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "diqot_music",
)

/**
 * Penyimpanan Modul Musik:
 * - `music_state_json`: pengaturan, favorit, riwayat pencarian, metadata unduhan, sesi terakhir;
 * - `music_module_pack_json` + `music_module_info_json`: paket modul yang terpasang (bukan bagian backup).
 */
class MusicRepository(context: Context) {
    private val dataStore = context.applicationContext.musicDataStore

    val userState: Flow<MusicUserState> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> MusicCodec.decodeUserState(preferences[Keys.userStateJson]) }

    val moduleState: Flow<MusicModuleState> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::readModuleState)

    private fun readModuleState(preferences: Preferences): MusicModuleState {
        val info = MusicCodec.decodeModuleInfo(preferences[Keys.moduleInfoJson])
            ?: return MusicModuleState.NotInstalled
        val rawPack = preferences[Keys.modulePackJson]
            ?: return MusicModuleState.NotInstalled
        val pack = MusicNativeBridge.validatePack(rawPack).getOrNull()
            ?: return MusicModuleState.NotInstalled
        if (pack.version != info.version) return MusicModuleState.NotInstalled
        return MusicModuleState.Installed(info = info, pack = pack)
    }

    private suspend fun update(transform: (MusicUserState) -> MusicUserState) {
        dataStore.edit { preferences ->
            val current = MusicCodec.decodeUserState(preferences[Keys.userStateJson])
            val next = sanitizeMusicState(transform(current))
            preferences[Keys.userStateJson] = MusicCodec.encodeUserState(next)
        }
    }

    suspend fun setQuality(tier: MusicAudioTier) = update { state ->
        state.copy(settings = state.settings.copy(quality = tier))
    }

    suspend fun setWifiOnlyDownload(enabled: Boolean) = update { state ->
        state.copy(settings = state.settings.copy(wifiOnlyDownload = enabled))
    }

    suspend fun setSaveSearchHistory(enabled: Boolean) = update { state ->
        state.copy(settings = state.settings.copy(saveSearchHistory = enabled))
    }

    suspend fun toggleFavorite(song: MusicSong, nowMs: Long = System.currentTimeMillis()) = update { state ->
        val exists = state.favorites.any { it.videoId == song.videoId.trim() }
        if (exists) {
            state.copy(favorites = state.favorites.filterNot { it.videoId == song.videoId.trim() })
        } else {
            state.copy(favorites = listOf(song.toFavorite(nowMs)) + state.favorites)
        }
    }

    suspend fun recordSearch(query: String, nowMs: Long = System.currentTimeMillis()) = update { state ->
        if (!state.settings.saveSearchHistory) return@update state
        val clean = normalizeSearchQuery(query)
        if (clean.isEmpty()) return@update state
        val entry = MusicSearchHistoryEntry(query = clean, searchedAtEpochMs = nowMs)
        state.copy(
            searchHistory = listOf(entry) + state.searchHistory.filterNot {
                it.query.equals(clean, ignoreCase = true)
            },
        )
    }

    suspend fun removeSearchHistory(query: String) = update { state ->
        state.copy(searchHistory = state.searchHistory.filterNot { it.query == query })
    }

    suspend fun clearSearchHistory() = update { state ->
        state.copy(searchHistory = emptyList())
    }

    suspend fun saveDownload(download: MusicDownload) = update { state ->
        state.copy(
            downloads = listOf(download) + state.downloads.filterNot { it.videoId == download.videoId },
        )
    }

    suspend fun removeDownload(videoId: String) = update { state ->
        state.copy(downloads = state.downloads.filterNot { it.videoId == videoId })
    }

    suspend fun clearDownloads() = update { state ->
        state.copy(downloads = emptyList())
    }

    suspend fun saveLastPlayed(snapshot: MusicLastPlayed) = update { state ->
        state.copy(lastPlayed = snapshot)
    }

    suspend fun clearLastPlayed() = update { state ->
        state.copy(lastPlayed = null)
    }

    /** Pulihkan pengaturan, favorit, dan riwayat pencarian dari cadangan; unduhan & sesi lokal tidak disentuh. */
    suspend fun restoreUserData(backup: MusicBackup) = update { state ->
        state.copy(
            settings = backup.settings,
            favorites = backup.favorites,
            searchHistory = backup.searchHistory,
        )
    }

    suspend fun installModule(rawPackJson: String, info: MusicModuleInfo) {
        dataStore.edit { preferences ->
            preferences[Keys.modulePackJson] = rawPackJson
            preferences[Keys.moduleInfoJson] = MusicCodec.encodeModuleInfo(info)
        }
    }

    suspend fun uninstallModule() {
        dataStore.edit { preferences ->
            preferences.remove(Keys.modulePackJson)
            preferences.remove(Keys.moduleInfoJson)
        }
    }

    private object Keys {
        val userStateJson = stringPreferencesKey("music_state_json")
        val modulePackJson = stringPreferencesKey("music_module_pack_json")
        val moduleInfoJson = stringPreferencesKey("music_module_info_json")
    }
}
