package id.far.diqot.feature.music

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicArtworkUrlTest {
    @Test
    fun rewritesGoogleUserContentSizeKeepingModifiers() {
        val base = "https://yt3.googleusercontent.com/ARUOow1A9ZtW=w120-h120-l90-rj"
        assertEquals(
            "https://yt3.googleusercontent.com/ARUOow1A9ZtW=w1440-h1440-l90-rj",
            highResThumbnailUrl(base, 1440),
        )
        val squared = "https://yt3.googleusercontent.com/HU8A_HMx=w120-h120-s-l90-rj"
        assertEquals(
            "https://yt3.googleusercontent.com/HU8A_HMx=w1440-h1440-s-l90-rj",
            highResThumbnailUrl(squared, 1440),
        )
        val sizeOnly = "https://yt3.googleusercontent.com/abc=w60"
        assertEquals(
            "https://yt3.googleusercontent.com/abc=w480-h480",
            highResThumbnailUrl(sizeOnly, 480),
        )
    }

    @Test
    fun rewritesYtImgVideoThumbnailToMaxRes() {
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg",
            highResThumbnailUrl("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg?sqp=abc", 1440),
        )
    }

    @Test
    fun leavesUnrelatedUrlsUntouched() {
        assertEquals("https://img.example/1.jpg", highResThumbnailUrl("https://img.example/1.jpg", 1440))
        assertEquals("https://img.example/a?w=120", highResThumbnailUrl("https://img.example/a?w=120", 1440))
        assertEquals("content://media/1", highResThumbnailUrl("content://media/1", 1440))
        assertEquals("", highResThumbnailUrl("  ", 1440))
    }
}
