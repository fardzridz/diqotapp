package id.far.diqot.feature.music

import id.far.diqot.core.music.MusicDownload
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadLibraryTest {
    private fun file(key: String, mime: String, size: Long, added: Long) =
        DownloadItem(key, key, mime, size, added, "Diqot")

    @Test fun keepsPlayerSongsSeparateFromExternalAudio() {
        val track = MusicDownload(
            videoId = "alhan", title = "Lagu", fileName = "alhan.m4a",
            sizeBytes = 134L, publicUri = "content://audio/1",
        )
        val library = groupDownloads(listOf(track), listOf(
            file("content://audio/1", "audio/mp4", 134, 0),
            file("content://audio/2", "audio/mp4", 210, 0),
            file("video", "video/mp4", 405, 1),
            file("image", "image/webp", 170, 2),
            file("image", "image/webp", 170, 2),
        ), LibraryOrder.Latest)
        assertEquals(listOf(134L, 405L, 170L, 210L), library.map { it.bytes })
        assertEquals(track, library[MediaCategory.Songs.ordinal].items.single().song)
        assertEquals("content://audio/2", library[MediaCategory.Audio.ordinal].items.single().key)
    }

    @Test fun libraryOrdersAreStableAcrossRefresh() {
        val photos = listOf(file("a", "image/jpeg", 10, 0), file("Z", "image/jpeg", 20, 1),
            file("c", "image/jpeg", 2, 4))
        fun first(order: LibraryOrder) =
            groupDownloads(emptyList(), photos, order)[MediaCategory.Photos.ordinal].items.first().key
        assertEquals("a", first(LibraryOrder.Name))
        assertEquals("Z", first(LibraryOrder.Size))
        assertEquals("c", first(LibraryOrder.Latest))
    }

    @Test fun choosesHighestAvailableWithinPreference() {
        val options = listOf(2160, 1080, 720, 360).map {
            DownloaderQuality("$it", "${it}p", "", 1, listOf("$it"), "mp4", it)
        }
        assertEquals(2, defaultDownloaderQualityIndex(options, VideoDownloadMode.Both, 720))
        assertEquals(3, defaultDownloaderQualityIndex(options, VideoDownloadMode.VideoOnly, 480))
        assertEquals(1, defaultDownloaderQualityIndex(options, VideoDownloadMode.Both))
    }
}
