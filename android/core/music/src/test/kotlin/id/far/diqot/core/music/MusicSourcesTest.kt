package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.toBridge
import id.far.diqot.core.nativebridge.toUniFfi
import org.junit.Assert.*
import org.junit.Test
import uniffi.diqot_core.*

class MusicSourcesTest {
    @Test fun deviceItemsSurvivePersistenceWithoutBeingTreatedAsOnline() {
        val song = musicDeviceLibrary(listOf(
            MusicDeviceRow(81L, 12000L, "", "Habib", "Sholawat.flac", 120000L),
        )).single().toBridge()
        assertEquals("Sholawat", song.title)
        assertEquals(listOf(0u), musicMatchingIndices("habib", listOf(song.toUniFfi())))
        val state = MusicUserState(favorites = listOf(song.toFavorite(1)),
            playlists = listOf(MusicPlaylist("one", "Lokal", listOf(song))))
        val saved = MusicCodec.decodeUserState(MusicCodec.encodeUserState(state))
        assertEquals(song, saved.favorites.single().toSong())
        assertEquals(song, saved.playlists.single().songs.single())
        assertEquals(81L, musicDeviceKey(song.videoId)?.row)
        assertFalse(musicOnlineTrack(song.videoId))
        assertTrue(musicOnlineTrack("oldTrack123"))
    }

    @Test fun youtubeResultHasSameIdentityInPlaylistsAndQueue() {
        val row = """{"videoRenderer":{"videoId":"abcdefghijk","title":{"simpleText":"Video A"}}}"""
        val json = """{"contents":{"sectionListRenderer":{"contents":[{"itemSectionRenderer":{"contents":[$row,$row]}}]}}}"""
        val video = musicYoutubeResults(json).single().toBridge()
        assertTrue(musicOnlineTrack(video.videoId))
        assertNull(musicDeviceKey(video.videoId))
        assertEquals("abcdefghijk", video.videoId)
        val saved = MusicUserState(playlists = listOf(MusicPlaylist("one", "Video", listOf(video))))
        assertEquals(video, MusicCodec.decodeUserState(MusicCodec.encodeUserState(saved)).playlists.single().songs.single())
    }

    @Test fun pcmFfiPreservesBufferSizeAndOffState() {
        val pcm = ByteArray(4096) { it.toByte() }
        MusicLeveler(2u, 48000u).use { leveler ->
            assertArrayEquals(pcm, leveler.process(pcm, false))
            repeat(40) { assertEquals(pcm.size, leveler.process(pcm, true).size) }
        }
    }
}
