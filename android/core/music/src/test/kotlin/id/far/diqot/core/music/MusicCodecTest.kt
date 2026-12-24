package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicRepeatMode
import id.far.diqot.core.nativebridge.MusicSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicCodecTest {
    private fun sampleState() = MusicUserState(
        settings = MusicSettings(
            quality = MusicAudioTier.Tinggi,
            wifiOnlyDownload = false,
            saveSearchHistory = false,
            autoplaySimilar = false,
        ),
        favorites = listOf(
            MusicFavorite(
                videoId = "vid-1",
                title = "Lagu Satu",
                artists = listOf("Artis A", "Artis B"),
                durationSeconds = 215,
                thumbnailUrl = "https://img.example/1.jpg",
                addedAtEpochMs = 1_000L,
            ),
        ),
        searchHistory = listOf(
            MusicSearchHistoryEntry("Lagu Populer", 2_000L),
            MusicSearchHistoryEntry("Murottal", 1_000L),
        ),
        downloads = listOf(
            MusicDownload(
                videoId = "vid-1",
                title = "Lagu Satu",
                artists = listOf("Artis A"),
                durationSeconds = 215,
                thumbnailUrl = "https://img.example/1.jpg",
                fileName = "vid-1.m4a",
                mimeType = "audio/mp4; codecs=\"mp4a.40.2\"",
                bitrate = 129_748,
                sizeBytes = 3_488_921L,
                downloadedAtEpochMs = 3_000L,
                publicUri = "content://media/external_audio/media/42",
            ),
        ),
        lastPlayed = MusicLastPlayed(
            videoId = "vid-1",
            title = "Lagu Satu",
            artists = listOf("Artis A"),
            durationSeconds = 215,
            thumbnailUrl = "https://img.example/1.jpg",
            queueIds = listOf("vid-1", "vid-2"),
            queue = listOf(
                MusicSong(
                    videoId = "vid-1",
                    title = "Lagu Satu",
                    artists = listOf("Artis A"),
                    durationSeconds = 215,
                    thumbnailUrl = "https://img.example/1.jpg",
                ),
                MusicSong(
                    videoId = "vid-2",
                    title = "Lagu Dua",
                    artists = listOf("Artis B"),
                    durationSeconds = 180,
                    thumbnailUrl = "https://img.example/2.jpg",
                ),
            ),
            positionMs = 12_000L,
            shuffleEnabled = true,
            repeatMode = MusicRepeatMode.All,
            updatedAtEpochMs = 4_000L,
        ),
        playlists = listOf(
            MusicPlaylist(
                id = "pl-1",
                name = "Lagu Santai",
                songs = listOf(
                    MusicSong(
                        videoId = "vid-1",
                        title = "Lagu Satu",
                        artists = listOf("Artis A"),
                        durationSeconds = 215,
                        thumbnailUrl = "https://img.example/1.jpg",
                    ),
                ),
                createdAtEpochMs = 5_000L,
                updatedAtEpochMs = 6_000L,
            ),
        ),
    )

    @Test
    fun userStateRoundTripsThroughJson() {
        val state = sampleState()
        assertEquals(state, MusicCodec.decodeUserState(MusicCodec.encodeUserState(state)))
    }

    @Test
    fun blankAndBrokenJsonFallBackToDefaultState() {
        assertEquals(MusicUserState(), MusicCodec.decodeUserState(null))
        assertEquals(MusicUserState(), MusicCodec.decodeUserState("  "))
        assertEquals(MusicUserState(), MusicCodec.decodeUserState("{bukan json"))
    }

    @Test
    fun decodeSanitizesOutOfRangeValues() {
        val raw = """
            {
              "settings": {"quality": "Ultra", "wifiOnlyDownload": false},
              "favorites": [
                {"videoId": "vid-a", "title": "  Lagu   A ", "artists": ["Artis", " "], "durationSeconds": -3, "thumbnailUrl": "thumb", "addedAtEpochMs": 10},
                {"videoId": "vid-a", "title": "Duplikat", "durationSeconds": 10, "addedAtEpochMs": 5},
                {"videoId": "", "title": "Tanpa id"}
              ],
              "searchHistory": [
                {"query": "  Lagu   A ", "searchedAtEpochMs": 10},
                {"query": "lagu a", "searchedAtEpochMs": 20},
                {"query": "   ", "searchedAtEpochMs": 30}
              ],
              "downloads": [
                {"videoId": "vid-a", "title": "Lagu A", "fileName": "../evil.m4a", "mimeType": "audio/webm", "bitrate": -1, "sizeBytes": 5000, "downloadedAtEpochMs": 100},
                {"videoId": "vid-b", "title": "Tanpa ukuran", "fileName": "x.m4a", "sizeBytes": 0}
              ],
              "lastPlayed": {"videoId": "vid-a", "title": "Lagu A", "durationSeconds": 100, "positionMs": 999999, "queueIds": ["vid-a", "vid-b", "vid-a"]}
            }
        """.trimIndent()
        val decoded = MusicCodec.decodeUserState(raw)
        assertEquals(MusicDefaults.DEFAULT_QUALITY, decoded.settings.quality)
        assertEquals(false, decoded.settings.wifiOnlyDownload)
        assertEquals(1, decoded.favorites.size)
        assertEquals("Lagu A", decoded.favorites.single().title)
        assertEquals(0, decoded.favorites.single().durationSeconds)
        assertEquals(listOf("lagu a"), decoded.searchHistory.map { it.query })
        assertEquals(20L, decoded.searchHistory.single().searchedAtEpochMs)
        assertEquals(listOf("vid-a"), decoded.downloads.map { it.videoId })
        assertEquals("vid-a.webm", decoded.downloads.single().fileName)
        assertEquals(0, decoded.downloads.single().bitrate)
        val lastPlayed = requireNotNull(decoded.lastPlayed)
        assertEquals(100_000L, lastPlayed.positionMs)
        assertEquals(listOf("vid-a", "vid-b"), lastPlayed.queueIds)
        assertTrue(lastPlayed.queue.isEmpty())
        assertEquals(false, lastPlayed.shuffleEnabled)
        assertEquals(MusicRepeatMode.Off, lastPlayed.repeatMode)
    }

    @Test
    fun lastPlayedQueueSanitizesAndKeepsCurrentTrack() {
        val raw = """
            {
              "lastPlayed": {
                "videoId": "vid-current", "title": "Lagu Aktif", "durationSeconds": 120,
                "positionMs": 3000, "queueIds": ["vid-old"],
                "queue": [
                  {"videoId": " vid-a ", "title": " Lagu A "},
                  {"videoId": "vid-a", "title": "Duplikat"},
                  {"videoId": "vid-b", "title": "Lagu B"},
                  {"videoId": "", "title": "Tanpa id"}
                ],
                "shuffleEnabled": true, "repeatMode": "One"
              }
            }
        """.trimIndent()
        val lastPlayed = requireNotNull(MusicCodec.decodeUserState(raw).lastPlayed)
        assertEquals(listOf("vid-current", "vid-a", "vid-b"), lastPlayed.queueIds)
        assertEquals(listOf("vid-current", "vid-a", "vid-b"), lastPlayed.queue.map { it.videoId })
        assertEquals("Lagu A", lastPlayed.queue[1].title)
        assertEquals(listOf("vid-current"), lastPlayed.queue.take(1).map { it.videoId })
        assertEquals(true, lastPlayed.shuffleEnabled)
        assertEquals(MusicRepeatMode.One, lastPlayed.repeatMode)
        assertEquals(3000L, lastPlayed.positionMs)
    }

    @Test
    fun encodeAppliesSanitization() {
        val encoded = MusicCodec.encodeUserState(
            MusicUserState(
                favorites = List(260) { index ->
                    MusicFavorite("vid-$index", "Lagu $index", emptyList(), 60, "", index.toLong())
                },
                searchHistory = List(20) { index ->
                    MusicSearchHistoryEntry("query $index", index.toLong())
                },
            ),
        )
        val decoded = MusicCodec.decodeUserState(encoded)
        assertEquals(MusicDefaults.MAX_FAVORITES, decoded.favorites.size)
        assertEquals(MusicDefaults.MAX_SEARCH_HISTORY, decoded.searchHistory.size)
    }

    @Test
    fun backupContainsSettingsFavoritesHistoryAndPlaylists() {
        val state = sampleState()
        val backup = MusicCodec.toBackup(state)
        assertEquals(state.settings, backup.settings)
        assertEquals(state.favorites, backup.favorites)
        assertEquals(state.searchHistory, backup.searchHistory)
        assertEquals(state.playlists, backup.playlists)

        assertEquals(backup, MusicCodec.decodeBackup(MusicCodec.encodeBackup(backup)))
        assertEquals(MusicBackup(), MusicCodec.decodeBackup(null))
        assertEquals(MusicBackup(), MusicCodec.decodeBackup("{rusak"))

        val restored = MusicCodec.decodeBackup(
            """{"settings":{"quality":"Hemat"},"favorites":[{"videoId":"v","title":"T","addedAtEpochMs":1}],"downloads":[{"videoId":"x"}]}""",
        )
        assertEquals(MusicAudioTier.Hemat, restored.settings.quality)
        assertEquals(1, restored.favorites.size)
        assertTrue(restored.searchHistory.isEmpty())
        assertTrue(restored.playlists.isEmpty())
    }

    @Test
    fun playlistsRoundTripAndSanitize() {
        val raw = """
            {
              "playlists": [
                {"id": "pl-1", "name": "  Lagu   Santai ", "songs": [
                  {"videoId": "vid-a", "title": " Lagu A ", "artists": ["Artis", " "], "durationSeconds": 120},
                  {"videoId": "vid-a", "title": "Duplikat"},
                  {"videoId": "", "title": "Tanpa id"}
                ], "createdAtEpochMs": 10, "updatedAtEpochMs": 20},
                {"id": "pl-1", "name": "Duplikat"},
                {"id": "pl-2", "name": "   "}
              ]
            }
        """.trimIndent()
        val decoded = MusicCodec.decodeUserState(raw)
        assertEquals(1, decoded.playlists.size)
        val playlist = decoded.playlists.single()
        assertEquals("pl-1", playlist.id)
        assertEquals("Lagu Santai", playlist.name)
        assertEquals(listOf("vid-a"), playlist.songs.map { it.videoId })
        assertEquals("Lagu A", playlist.songs.single().title)

        val longName = "x".repeat(100)
        val encoded = MusicCodec.encodeUserState(
            MusicUserState(playlists = listOf(MusicPlaylist("pl-x", longName, emptyList(), 1, 2))),
        )
        val roundTrip = MusicCodec.decodeUserState(encoded)
        assertEquals(MusicDefaults.MAX_PLAYLIST_NAME_CHARS, roundTrip.playlists.single().name.length)
    }

    @Test
    fun moduleInfoRoundTripsAndRejectsInvalid() {
        val info = MusicModuleInfo(
            version = "1.0.0",
            sha256 = "0123456789ABCDEF0123456789abcdef0123456789abcdef0123456789abcdef",
            sizeBytes = 2_048L,
            installedAtEpochMs = 1_700_000_000_000L,
            releasedAt = "2026-12-23",
            minAppVersion = "0.2.0",
        )
        val decoded = MusicCodec.decodeModuleInfo(MusicCodec.encodeModuleInfo(info))
        assertEquals(info.copy(sha256 = info.sha256.lowercase()), decoded)
        assertNull(MusicCodec.decodeModuleInfo(null))
        assertNull(MusicCodec.decodeModuleInfo("{rusak"))
        assertNull(MusicCodec.decodeModuleInfo("""{"version":"1.0.0","sha256":"abc","sizeBytes":10}"""))
        assertNull(MusicCodec.decodeModuleInfo("""{"version":" ","sha256":"${"a".repeat(64)}","sizeBytes":10}"""))
        assertNull(MusicCodec.decodeModuleInfo("""{"version":"1.0.0","sha256":"${"a".repeat(64)}","sizeBytes":0}"""))
    }
}
