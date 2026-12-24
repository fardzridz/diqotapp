package id.far.diqot.feature.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoDownloaderModelsTest {
    private val sampleProbe = """
        {
          "ok": true,
          "data": {
            "url": "https://youtu.be/demo",
            "title": "Demo Video",
            "site": "YouTube",
            "kind": "video",
            "durationSeconds": 100.0,
            "thumbnails": ["https://i.ytimg.com/vi/demo/maxresdefault.jpg"],
            "items": [{
              "title": "Demo Video",
              "durationSeconds": 100.0,
              "thumbnails": [],
              "formats": [
                {"id":"itag:18","kind":"progressive","container":"mp4","mimeType":"video/mp4","vcodec":"avc1.42001E","acodec":"mp4a.40.2","width":640,"height":360,"fps":25.0,"kbps":444.2,"itag":18},
                {"id":"itag:137","kind":"video","container":"mp4","mimeType":"video/mp4","vcodec":"avc1.640028","width":1920,"height":1080,"fps":25.0,"kbps":4334.0,"sizeBytes":54175000,"itag":137},
                {"id":"itag:248","kind":"video","container":"webm","mimeType":"video/webm","vcodec":"vp9","width":1920,"height":1080,"fps":25.0,"kbps":1549.0,"sizeBytes":19362500,"itag":248},
                {"id":"itag:140","kind":"audio","container":"m4a","mimeType":"audio/mp4","vcodec":null,"acodec":"mp4a.40.2","kbps":130.7,"abr":130.7,"sizeBytes":1633750,"channels":2,"itag":140},
                {"id":"itag:251","kind":"audio","container":"weba","mimeType":"audio/webm","vcodec":null,"acodec":"opus","kbps":136.5,"abr":136.5,"sizeBytes":1706250,"channels":2,"itag":251}
              ],
              "pictures": []
            }]
          }
        }
    """.trimIndent()

    @Test
    fun parsesProbeAndBuildsBothModeQualities() {
        val info = parseDownloaderProbeResponse(sampleProbe).getOrThrow()
        assertEquals("YouTube", info.site)
        assertEquals("https://i.ytimg.com/vi/demo/maxresdefault.jpg", info.thumbnail)
        assertEquals(5, info.first.formats.size)

        val both = downloaderQualities(info, VideoDownloadMode.Both)
        assertEquals(listOf("1080p", "360p"), both.map { it.label })
        val fullHd = both.first()
        assertEquals(listOf("itag:137", "itag:140"), fullHd.formatIds)
        assertEquals("mp4", fullHd.container)
        assertTrue(fullHd.detail.contains("H.264"))
        assertTrue(fullHd.detail.contains("AAC"))
        assertEquals(54175000L + 1633750L, fullHd.sizeBytes)
        assertEquals("itag:18", both[1].formatIds.single())
        assertEquals(0, defaultDownloaderQualityIndex(both, VideoDownloadMode.Both))
    }

    @Test
    fun videoOnlyAndAudioOnlyModesChooseCompatiblePlans() {
        val info = parseDownloaderProbeResponse(sampleProbe).getOrThrow()
        val videoOnly = downloaderQualities(info, VideoDownloadMode.VideoOnly)
        assertEquals("1080p", videoOnly.first().label)
        assertEquals(listOf("itag:137"), videoOnly.first().formatIds)
        assertEquals("mp4", videoOnly.first().container)

        val audioOnly = downloaderQualities(info, VideoDownloadMode.AudioOnly)
        // AAC diprioritaskan untuk output .m4a, jadi kualitas Opus tidak dicampur ke daftar yang sama.
        assertEquals(listOf("131 kbps"), audioOnly.map { it.label })
        val bestAudio = audioOnly.first()
        assertEquals(listOf("itag:140"), bestAudio.formatIds)
        assertEquals("m4a", bestAudio.container)
        assertEquals(0, defaultDownloaderQualityIndex(audioOnly, VideoDownloadMode.AudioOnly))
    }

    @Test
    fun parsesErrorResponse() {
        val result = parseDownloaderProbeResponse("""{"ok":false,"error":"Link belum didukung."}""")
        assertTrue(result.isFailure)
        assertEquals("Link belum didukung.", result.exceptionOrNull()?.message)
    }

    @Test
    fun resolvesRelativeManifestUrls() {
        val manifestJson = """
            {
              "format": 1,
              "version": "1.0.0",
              "releasedAt": "2026-12-24",
              "artifacts": {
                "x86_64": {
                  "url": "addon-x86_64.so",
                  "sha256": "5f1dea82d1eff927bf37d873bc5a93253b6c39d3916efe107578f2cabd8f380a",
                  "sizeBytes": 15797856
                },
                "bogus": {
                  "url": "http://evil.example/addon.so",
                  "sha256": "5f1dea82d1eff927bf37d873bc5a93253b6c39d3916efe107578f2cabd8f380a",
                  "sizeBytes": 123
                }
              }
            }
        """.trimIndent()
        val local = parseDownloaderManifest(manifestJson, "http://10.0.2.2:8765/addon-manifest.json")
        assertEquals("http://10.0.2.2:8765/addon-x86_64.so", local.artifacts["x86_64"]?.url)
        assertNull(local.artifacts["bogus"])

        val prod = parseDownloaderManifest(
            manifestJson,
            "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/downloader/addon-manifest.json",
        )
        assertEquals(
            "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/downloader/addon-x86_64.so",
            prod.artifacts["x86_64"]?.url,
        )
    }

    @Test
    fun hidesAv1WhenDeviceHasNoAv1HardwareDecoder() {
        val info = parseDownloaderProbeResponse(
            """
            {"ok":true,"data":{"url":"https://youtu.be/demo","title":"Demo","site":"YouTube","kind":"video","durationSeconds":10.0,
              "thumbnails":[],"items":[{"title":"Demo","durationSeconds":10.0,"thumbnails":[],"pictures":[],"formats":[
                {"id":"itag:401","kind":"video","container":"mp4","vcodec":"av01.0.12M.08","width":3840,"height":2160,"fps":30.0,"kbps":9000.0,"sizeBytes":10000000},
                {"id":"itag:137","kind":"video","container":"mp4","vcodec":"avc1.640028","width":1920,"height":1080,"fps":30.0,"kbps":4000.0,"sizeBytes":5000000},
                {"id":"itag:140","kind":"audio","container":"m4a","acodec":"mp4a.40.2","abr":130.0,"sizeBytes":160000,"channels":2}
              ]}]}}
            """.trimIndent(),
        ).getOrThrow()
        val withAv1 = downloaderQualities(info, VideoDownloadMode.Both, av1Decoder = true)
        assertEquals(listOf("2160p", "1080p"), withAv1.map { it.label })
        val withoutAv1 = downloaderQualities(info, VideoDownloadMode.Both, av1Decoder = false)
        assertEquals(listOf("1080p"), withoutAv1.map { it.label })
        assertEquals(listOf("itag:137", "itag:140"), withoutAv1.first().formatIds)
    }

    @Test
    fun audioOnlyFallsBackToProgressiveVideoAudio() {
        val info = parseDownloaderProbeResponse(
            """
            {"ok":true,"data":{"url":"https://youtu.be/demo","title":"Demo","site":"YouTube","kind":"video","durationSeconds":100.0,
              "thumbnails":[],"items":[{"title":"Demo","durationSeconds":100.0,"thumbnails":[],"pictures":[],"formats":[
                {"id":"itag:18","kind":"progressive","container":"mp4","vcodec":"avc1.42001E","acodec":"mp4a.40.2","width":640,"height":360,"fps":25.0,"kbps":444.2,"itag":18}
              ]}]}}
            """.trimIndent(),
        ).getOrThrow()
        val audioOnly = downloaderQualities(info, VideoDownloadMode.AudioOnly)
        assertEquals(1, audioOnly.size)
        assertEquals("Kualitas asli", audioOnly.first().label)
        assertEquals(listOf("itag:18"), audioOnly.first().formatIds)
        assertTrue(audioOnly.first().detail.contains("dari video"))
        assertTrue(audioOnly.first().detail.contains("AAC"))
    }

    @Test
    fun findsSupportedLinkInsideSharedText() {
        assertEquals(
            "https://youtu.be/dQw4w9WgXcQ",
            findSupportedDownloaderLink("Coba tonton https://youtu.be/dQw4w9WgXcQ seru!"),
        )
        assertNotNull(findSupportedDownloaderLink("https://www.tiktok.com/@a/video/1"))
        assertNotNull(findSupportedDownloaderLink("https://clips.twitch.tv/ObliviousObservantDunlinRalpherZ"))
        assertEquals("https://vimeo.com/76979871", findSupportedDownloaderLink("vimeo.com/76979871"))
        assertNull(findSupportedDownloaderLink("https://example.com/video"))
        assertNull(findSupportedDownloaderLink("tidak ada link"))
    }

    @Test
    fun recognisesAddedSites() {
        assertNotNull(findSupportedDownloaderLink("https://www.pinterest.com/pin/664281013778109217/"))
        assertNotNull(findSupportedDownloaderLink("https://bsky.app/profile/a.bsky.social/post/abc"))
        assertNotNull(findSupportedDownloaderLink("https://www.snapchat.com/spotlight/W7_x"))
        assertNotNull(findSupportedDownloaderLink("https://fb.watch/abc/"))
        assertNotNull(findSupportedDownloaderLink("https://www.threads.net/@a/post/xyz"))
        assertNotNull(findSupportedDownloaderLink("https://www.instagram.com/p/abc/"))
    }

    @Test
    fun parsesPicturePostAndMarksPicturesOnly() {
        val info = parseDownloaderProbeResponse(
            """
            {"ok":true,"data":{"url":"https://www.pinterest.com/pin/1/","title":"Pin","site":"Pinterest","kind":"picture","durationSeconds":0.0,
              "thumbnails":["https://i.pinimg.com/a.jpg"],"items":[{"title":"Pin","durationSeconds":0.0,"thumbnails":[],"formats":[],
              "pictures":[["https://i.pinimg.com/originals/a.jpg","https://i.pinimg.com/736x/a.jpg"],["https://i.pinimg.com/originals/b.jpg"]]}]}}
            """.trimIndent(),
        ).getOrThrow()
        assertTrue(info.picturesOnly)
        assertEquals(2, info.first.pictures.size)
        assertEquals("https://i.pinimg.com/originals/a.jpg", info.first.pictures.first().first())
        assertTrue(downloaderQualities(info, VideoDownloadMode.Both).isEmpty())
    }

    @Test
    fun keepsUnsizedProgressiveFormatsFromScrapedPages() {
        val info = parseDownloaderProbeResponse(
            """
            {"ok":true,"data":{"url":"https://www.facebook.com/watch/?v=1","title":"FB","site":"Facebook","kind":"video","durationSeconds":0.0,
              "thumbnails":[],"items":[{"title":"FB","durationSeconds":0.0,"thumbnails":[],"pictures":[],"formats":[
                {"id":"mp4:0","kind":"progressive","container":"mp4","vcodec":"avc1","acodec":"mp4a"}
              ]}]}}
            """.trimIndent(),
        ).getOrThrow()
        val options = downloaderQualities(info, VideoDownloadMode.Both)
        assertEquals(1, options.size)
        assertEquals(listOf("mp4:0"), options.first().formatIds)
    }

    @Test
    fun parsesPictureDownloadResult() {
        val json = org.json.JSONObject(
            """
            {"ok":true,"data":{"title":"Foto","suggestedName":"Foto","mode":"picture","container":"jpg","needsMerge":false,
              "parts":[{"path":"/tmp/part-0.jpg","kind":"picture","container":"jpg","mimeType":"image/jpeg","sizeBytes":1234}]}}
            """.trimIndent(),
        )
        val result = parseDownloaderResult(json).getOrThrow()
        assertEquals("picture", result.mode)
        assertEquals("picture", result.parts.single().kind)
    }
}
