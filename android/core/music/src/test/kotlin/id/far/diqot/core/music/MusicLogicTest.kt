package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicAudioTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicLogicTest {
    @Test
    fun normalizesTextAndSearchQueries() {
        assertEquals("Lagu Populer Indonesia", normalizeMusicText("  Lagu   Populer\tIndonesia  ", 100))
        assertEquals("abc", normalizeMusicText("abcdef", 3))
        assertEquals("a b", normalizeSearchQuery("  a   b  "))
        assertEquals("", normalizeSearchQuery("   "))
        assertEquals("x".repeat(MusicDefaults.MAX_SEARCH_QUERY_CHARS), normalizeSearchQuery("x".repeat(200)))
    }

    @Test
    fun buildsSafeAudioFileNames() {
        assertTrue(isValidMusicVideoId("dQw4w9WgXcQ"))
        assertFalse(isValidMusicVideoId("../abc"))
        assertFalse(isValidMusicVideoId(""))

        assertEquals("m4a", audioFileExtension("audio/mp4; codecs=\"mp4a.40.2\""))
        assertEquals("webm", audioFileExtension("audio/webm; codecs=\"opus\""))
        assertEquals("mp3", audioFileExtension("audio/mpeg"))
        assertEquals("m4a", audioFileExtension("video/mp4"))

        assertEquals("dQw4w9WgXcQ.m4a", musicDownloadFileName("dQw4w9WgXcQ", "audio/mp4"))
        assertEquals("evil.webm", musicDownloadFileName("../evil", "audio/webm"))
        assertEquals("track.m4a", musicDownloadFileName("...", "audio/mp4"))

        assertEquals("lagu-1.m4a", sanitizeMusicFileName("lagu-1.m4a", "vid", "audio/mp4"))
        assertEquals("vid.m4a", sanitizeMusicFileName("../secret.m4a", "vid", "audio/mp4"))
        assertEquals("vid.m4a", sanitizeMusicFileName("sub/dir.m4a", "vid", "audio/mp4"))
        assertEquals("vid.webm", sanitizeMusicFileName("", "vid", "audio/webm"))
    }

    @Test
    fun formatsDurationSizeAndBitrate() {
        assertEquals("—", formatMusicDuration(0))
        assertEquals("—", formatMusicDuration(-5))
        assertEquals("0:59", formatMusicDuration(59))
        assertEquals("3:45", formatMusicDuration(225))
        assertEquals("1:02:03", formatMusicDuration(3723))

        assertEquals("0 B", formatMusicFileSize(0))
        assertEquals("512 B", formatMusicFileSize(512))
        assertEquals("1.5 KB", formatMusicFileSize(1536))
        assertEquals("5.0 MB", formatMusicFileSize(5L * 1024 * 1024))

        assertEquals("—", formatMusicBitrate(0))
        assertEquals("129 kbps", formatMusicBitrate(129_748))
    }

    @Test
    fun networkPolicyRequiresConnectionAndWifiWhenEnabled() {
        assertFalse(canStartMusicDownload(wifiOnly = true, connected = false, onWifi = false))
        assertFalse(canStartMusicDownload(wifiOnly = true, connected = true, onWifi = false))
        assertTrue(canStartMusicDownload(wifiOnly = true, connected = true, onWifi = true))
        assertTrue(canStartMusicDownload(wifiOnly = false, connected = true, onWifi = false))
    }

    @Test
    fun comparesSemverCorrectly() {
        assertTrue(isNewerMusicVersion("1.0.1", "1.0.0"))
        assertFalse(isNewerMusicVersion("1.0.0", "1.0.0"))
        assertTrue(isNewerMusicVersion("1.10.0", "1.9.9"))
        assertTrue(isNewerMusicVersion("2.0", "1.9.9"))
        assertTrue(isNewerMusicVersion("1.0.0", null))
        assertTrue(isNewerMusicVersion("1.0.0", " "))
        assertFalse(isNewerMusicVersion(" ", "1.0.0"))
        assertEquals(MusicAudioTier.Tinggi, parseMusicQuality("Tinggi"))
        assertEquals(MusicDefaults.DEFAULT_QUALITY, parseMusicQuality("Ultra"))
        assertEquals(MusicDefaults.DEFAULT_QUALITY, parseMusicQuality(null))
    }

    @Test
    fun sanitizesFavoritesAndSearchHistory() {
        val favorites = listOf(
            MusicFavorite("  vid-a  ", "  Lagu   A ", listOf("Artis 1", " ", "Artis 1"), -5, " https://img/a ", 100L),
            MusicFavorite("vid-a", "Duplikat lama", emptyList(), 10, "", 50L),
            MusicFavorite("vid-b", "   ", emptyList(), 10, "", 200L),
            MusicFavorite("vid-c", "Lagu C", emptyList(), 999_999, "", 300L),
        ) + (0 until 150).map { MusicFavorite("extra-$it", "Extra $it", emptyList(), 60, "", it.toLong() + 1000L) }
        val history = listOf(
            MusicSearchHistoryEntry("  Lagu   A ", 10L),
            MusicSearchHistoryEntry("lagu a", 20L),
            MusicSearchHistoryEntry("   ", 30L),
        ) + (0 until 5).map { MusicSearchHistoryEntry("query $it", it.toLong() + 1L) }

        val clean = sanitizeMusicState(
            MusicUserState(favorites = favorites, searchHistory = history),
        )

        assertEquals(152, clean.favorites.size)
        assertTrue(clean.favorites.zipWithNext().all { (a, b) -> a.addedAtEpochMs >= b.addedAtEpochMs })
        assertEquals(1, clean.favorites.count { it.videoId == "vid-a" })
        val vidA = clean.favorites.first { it.videoId == "vid-a" }
        assertEquals("Lagu A", vidA.title)
        assertEquals(listOf("Artis 1"), vidA.artists)
        assertEquals(0, vidA.durationSeconds)
        assertTrue(clean.favorites.none { it.videoId == "vid-b" })
        val vidC = clean.favorites.first { it.videoId == "vid-c" }
        assertEquals(MusicDefaults.MAX_DURATION_SECONDS, vidC.durationSeconds)

        val capped = sanitizeMusicState(
            MusicUserState(
                favorites = (0 until 260).map { MusicFavorite("v$it", "T$it", emptyList(), 60, "", it.toLong()) },
            ),
        )
        assertEquals(MusicDefaults.MAX_FAVORITES, capped.favorites.size)

        assertEquals(6, clean.searchHistory.size)
        assertEquals(1, clean.searchHistory.count { it.query.equals("lagu a", ignoreCase = true) })
        assertEquals("lagu a", clean.searchHistory.first().query)
        assertEquals(20L, clean.searchHistory.first().searchedAtEpochMs)
        assertTrue(clean.searchHistory.zipWithNext().all { (a, b) -> a.searchedAtEpochMs >= b.searchedAtEpochMs })

        val cappedHistory = sanitizeMusicState(
            MusicUserState(
                searchHistory = (0 until 15).map { MusicSearchHistoryEntry("q$it", it.toLong()) },
            ),
        )
        assertEquals(MusicDefaults.MAX_SEARCH_HISTORY, cappedHistory.searchHistory.size)
    }

    @Test
    fun sanitizesDownloadsAndLastPlayed() {
        val downloads = listOf(
            MusicDownload("vid-a", "Lagu A Lama", emptyList(), 200, "", "../evil.m4a", "audio/webm", -10, 5_000L, 100L),
            MusicDownload("vid-a", " Lagu A ", listOf("Artis"), 200, "thumb", "vid-a.m4a", "audio/mp4", 128_000, 9_000L, 200L),
            MusicDownload("vid-b", "Lagu B", emptyList(), 200, "", "sub/dir.m4a", "audio/mp4", 128_000, 7_000L, 150L),
            MusicDownload("vid-c", "Tanpa ukuran", emptyList(), 200, "", "vid-c.m4a", "audio/mp4", 128_000, 0L, 300L),
            MusicDownload(" ", "Tanpa id", emptyList(), 200, "", "x.m4a", "audio/mp4", 128_000, 10L, 300L),
        )
        val lastPlayed = MusicLastPlayed(
            videoId = " vid-a ",
            title = " Lagu A ",
            artists = listOf("Artis"),
            durationSeconds = 200,
            thumbnailUrl = "thumb",
            queueIds = listOf(" vid-a ", "vid-a", "", "vid-b"),
            positionMs = 999_999L,
            updatedAtEpochMs = -5L,
        )
        val clean = sanitizeMusicState(
            MusicUserState(downloads = downloads, lastPlayed = lastPlayed),
        )

        assertEquals(listOf("vid-a", "vid-b"), clean.downloads.map { it.videoId })
        val download = clean.downloads.first()
        assertEquals("Lagu A", download.title)
        assertEquals("vid-a.m4a", download.fileName)
        assertEquals("audio/mp4", download.mimeType)
        assertEquals(128_000, download.bitrate)
        assertEquals(200L, download.downloadedAtEpochMs)
        assertEquals("vid-b.m4a", clean.downloads[1].fileName)
        assertTrue(sanitizeMusicState(MusicUserState()).lastPlayed == null)

        val cleanLastPlayed = requireNotNull(clean.lastPlayed)
        assertEquals("vid-a", cleanLastPlayed.videoId)
        assertEquals(listOf("vid-a", "vid-b"), cleanLastPlayed.queueIds)
        assertEquals(200_000L, cleanLastPlayed.positionMs)
        assertEquals(0L, cleanLastPlayed.updatedAtEpochMs)

        val fallbackQueue = sanitizeMusicState(
            MusicUserState(
                lastPlayed = MusicLastPlayed(videoId = "vid-x", title = "X", queueIds = emptyList()),
            ),
        ).lastPlayed
        assertEquals(listOf("vid-x"), fallbackQueue?.queueIds)
        assertNull(sanitizeMusicState(MusicUserState(lastPlayed = MusicLastPlayed(" ", "X"))).lastPlayed)
    }
}
