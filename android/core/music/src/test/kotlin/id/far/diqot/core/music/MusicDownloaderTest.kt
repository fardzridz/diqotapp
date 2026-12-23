package id.far.diqot.core.music

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

class MusicDownloaderTest {
    private val dir: File = Files.createTempDirectory("diqot-music-dl").toFile()

    @After
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun download(fileName: String = "vid-1.m4a") = MusicDownload(
        videoId = "vid-1",
        title = "Lagu Uji",
        artists = listOf("Artis"),
        durationSeconds = 200,
        thumbnailUrl = "",
        fileName = fileName,
        mimeType = "audio/mp4",
        bitrate = 128_000,
        sizeBytes = 4L,
        downloadedAtEpochMs = 100L,
    )

    @Test
    fun downloadWritesFinalFileAndReportsProgress() = runBlocking {
        val progress = mutableListOf<Pair<Long, Long>>()
        val downloader = MusicDownloader(dir) { _, target, onProgress ->
            target.writeBytes("abcd".toByteArray())
            onProgress(2L, 4L)
            onProgress(4L, 4L)
        }
        val result = downloader.download(download(), "https://audio.test/1") { read, total ->
            progress += read to total
        }
        val file = result.getOrThrow()
        assertEquals("vid-1.m4a", file.name)
        assertEquals("abcd", file.readText())
        assertEquals(listOf(2L to 4L, 4L to 4L), progress)
        assertTrue(downloader.exists("vid-1.m4a"))
        assertFalse(File(dir, "vid-1.m4a.part").exists())
    }

    @Test
    fun failureCleansPartialFileAndKeepsPreviousDownload() = runBlocking {
        val target = File(dir, "vid-1.m4a")
        dir.mkdirs()
        target.writeText("lama")
        val downloader = MusicDownloader(dir) { _, part, _ ->
            part.writeText("setengah")
            throw IOException("koneksi putus")
        }
        val result = downloader.download(download(), "https://audio.test/1") { _, _ -> }
        assertEquals("koneksi putus", result.exceptionOrNull()?.message)
        assertEquals("lama", target.readText())
        assertFalse(File(dir, "vid-1.m4a.part").exists())
    }

    @Test
    fun emptyResponseFailsAndDeletesPart() = runBlocking {
        val downloader = MusicDownloader(dir) { _, target, _ -> target.writeBytes(ByteArray(0)) }
        val result = downloader.download(download(), "https://audio.test/1") { _, _ -> }
        assertEquals("Berkas audio kosong.", result.exceptionOrNull()?.message)
        assertFalse(File(dir, "vid-1.m4a").exists())
        assertFalse(File(dir, "vid-1.m4a.part").exists())
    }

    @Test
    fun cancellationStopsFetchAndDeletesPartialFile() = runBlocking {
        val firstChunk = CompletableDeferred<Unit>()
        var chunksWritten = 0
        val downloader = MusicDownloader(dir) { _, part, onProgress ->
            part.outputStream().use { output ->
                repeat(200) { index ->
                    output.write(ByteArray(8))
                    chunksWritten = index + 1
                    onProgress(chunksWritten * 8L, 1600L)
                    if (index == 0) firstChunk.complete(Unit)
                    Thread.sleep(15)
                }
            }
        }
        val job = launch(Dispatchers.Default) {
            downloader.download(download(), "https://audio.test/1") { _, _ -> }
        }
        firstChunk.await()
        job.cancel()
        job.join()
        assertTrue(job.isCancelled)
        assertTrue("fetch berhenti lebih awal ($chunksWritten)", chunksWritten < 200)
        assertFalse(File(dir, "vid-1.m4a").exists())
        assertFalse(File(dir, "vid-1.m4a.part").exists())
    }

    @Test
    fun blankUrlFailsAndNamesCannotEscapeAudioDirectory() = runBlocking {
        val downloader = MusicDownloader(dir) { _, target, _ -> target.writeText("x") }
        val blank = downloader.download(download(), "   ") { _, _ -> }
        assertTrue(blank.isFailure)
        assertEquals(File(dir, "evil.m4a"), downloader.audioFile("../evil.m4a"))

        val ok = downloader.download(download("sub/dir/vid-2.m4a"), "https://audio.test/2") { _, _ -> }
        assertEquals(File(dir, "vid-2.m4a"), ok.getOrThrow())
        assertTrue(downloader.delete("vid-2.m4a"))
        assertFalse(downloader.exists("vid-2.m4a"))
    }
}
