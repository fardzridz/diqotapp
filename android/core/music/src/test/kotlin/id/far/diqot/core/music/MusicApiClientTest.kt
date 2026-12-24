package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicAudioFormat
import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicBrowseCard
import id.far.diqot.core.nativebridge.MusicCollectionDetail
import id.far.diqot.core.nativebridge.MusicPlayerClientConfig
import id.far.diqot.core.nativebridge.MusicPlayerResult
import id.far.diqot.core.nativebridge.MusicSearchFilter
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.core.nativebridge.MusicYoutubeConfig
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException

class MusicApiClientTest {
    private val config = MusicYoutubeConfig(
        clientName = 67,
        clientVersion = "1.20260707.12.00",
        userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)",
        visitorData = "visitor-abc",
    )

    private val song = MusicSong(
        videoId = "vid-1",
        title = "Lagu Uji",
        artists = listOf("Artis"),
        durationSeconds = 215,
        thumbnailUrl = "https://img.example/1.jpg",
    )

    private val format = MusicAudioFormat(
        url = "https://rr1.googlevideo.com/videoplayback?expire=1798000200",
        itag = 140,
        mimeType = "audio/mp4; codecs=\"mp4a.40.2\"",
        bitrate = 129_748,
        sampleRate = 44_100,
        channels = 2,
        audioQuality = "AUDIO_QUALITY_MEDIUM",
        contentLength = 3_488_921L,
        expiresAtEpochSeconds = 1_798_000_200L,
    )

    private val player = MusicPlayerResult(
        videoId = "vid-1",
        title = "Lagu Uji",
        author = "Artis",
        durationSeconds = 215,
        audioFormats = listOf(format),
    )

    @Test
    fun buildsInnertubeSearchAndPlayerRequests() {
        val searchBody = JSONObject(buildSearchRequestBody("  Lagu Populer  ", config))
        val client = searchBody.getJSONObject("context").getJSONObject("client")
        assertEquals("WEB_REMIX", client.getString("clientName"))
        assertEquals("1.20260707.12.00", client.getString("clientVersion"))
        assertEquals("id", client.getString("hl"))
        assertEquals("ID", client.getString("gl"))
        assertEquals("visitor-abc", client.getString("visitorData"))
        assertEquals("Lagu Populer", searchBody.getString("query"))

        val noVisitor = config.copy(visitorData = null)
        val contextWithoutVisitor = JSONObject(buildSearchRequestBody("q", noVisitor))
            .getJSONObject("context").getJSONObject("client")
        assertFalse(contextWithoutVisitor.has("visitorData"))

        val playerBody = JSONObject(buildPlayerRequestBody("vid-1", config))
        assertEquals("vid-1", playerBody.getString("videoId"))
        assertTrue(playerBody.getBoolean("contentCheckOk"))
        assertTrue(playerBody.getBoolean("racyCheckOk"))

        val headers = innertubeHeaders(config)
        assertEquals("67", headers["X-YouTube-Client-Name"])
        assertEquals("1.20260707.12.00", headers["X-YouTube-Client-Version"])
        assertEquals("https://music.youtube.com", headers["Origin"])
        assertEquals("https://music.youtube.com/", headers["Referer"])
        assertEquals(config.userAgent, headers["User-Agent"])
        assertEquals("visitor-abc", headers["X-Goog-Visitor-Id"])
        assertFalse(innertubeHeaders(noVisitor).containsKey("X-Goog-Visitor-Id"))
    }

    @Test
    fun searchPostsToSearchEndpointAndParsesResponse() = runBlocking {
        var capturedUrl = ""
        var capturedHeaders = emptyMap<String, String>()
        var capturedBody = ""
        val transport = MusicHttpTransport { url, headers, body ->
            capturedUrl = url
            capturedHeaders = headers
            capturedBody = body
            """{"contents":{}}"""
        }
        val client = MusicApiClient(
            config = config,
            transport = transport,
            parseSearch = { Result.success(listOf(song)) },
            parsePlayer = { Result.success(player) },
            selectFormat = { _, _ -> Result.success(format) },
        )
        val result = client.search("  Lagu Populer  ").getOrThrow()
        assertEquals(listOf(song), result)
        assertEquals("https://music.youtube.com/youtubei/v1/search", capturedUrl)
        assertEquals("67", capturedHeaders["X-YouTube-Client-Name"])
        assertEquals("Lagu Populer", JSONObject(capturedBody).getString("query"))

        val blank = client.search("   ")
        assertTrue(blank.isFailure)
        assertEquals("Kata pencarian tidak boleh kosong.", blank.exceptionOrNull()?.message)

        val parseFailure = MusicApiClient(
            config = config,
            transport = transport,
            parseSearch = { Result.failure(IllegalStateException("respons aneh")) },
        ).search("q")
        assertEquals("respons aneh", parseFailure.exceptionOrNull()?.message)
    }

    @Test
    fun youtubeSearchAndVideoUseNativeRequestsWithSameId() = runBlocking {
        val id = "abcDef_1-23"
        val url = "https://rr1.googlevideo.com/test"
        val client = MusicApiClient(config, MusicHttpTransport { endpoint, headers, body ->
            val request = JSONObject(body)
            assertFalse(headers.containsKey("X-Goog-Api-Key"))
            if (endpoint == "https://www.youtube.com/youtubei/v1/search") {
                assertEquals("ujian", request.getString("query"))
                assertEquals("WEB", request.getJSONObject("context").getJSONObject("client").getString("clientName"))
                val row = """{"videoRenderer":{"videoId":"$id","title":{"simpleText":"Ujian"}}}"""
                """{"contents":{"sectionListRenderer":{"contents":[{"itemSectionRenderer":{"contents":[$row]}}]}}}"""
            } else {
                assertTrue(endpoint.endsWith("/player"))
                assertEquals(id, request.getString("videoId"))
                val stream = """{"url":"$url","mimeType":"video/mp4; codecs=avc1","height":720}"""
                """{"videoDetails":{"videoId":"$id"},"playabilityStatus":{"status":"OK"},"streamingData":{"adaptiveFormats":[$stream]}}"""
            }
        })
        val result = client.searchYoutube(" ujian ").getOrThrow().single()
        assertEquals(id, result.videoId)
        assertEquals(url, client.resolveVideo(result.videoId).getOrThrow())
        assertTrue(client.resolveVideo("device_audio_45_31").isFailure)
        assertTrue(client.searchYoutube(" ").isFailure)
    }

    @Test
    fun clipUsesMusicPairBeforeSearchingAndKeepsTheAudioClock() = runBlocking {
        val song = song.copy(videoId = "aaaaaaaaaaa", title = "Qalbi Fil Madinah", artists = listOf("Maher Zain"), durationSeconds = 205)
        val client = MusicApiClient(config, MusicHttpTransport { url, _, body ->
            assertTrue(url.endsWith("/next"))
            assertEquals(song.videoId, JSONObject(body).getString("videoId"))
            val segment = """{"primaryVideoStartTimeMilliseconds":0,"counterpartVideoStartTimeMilliseconds":3200,"durationMilliseconds":205000}"""
            val pair = """{"counterpartRenderer":{"playlistPanelVideoRenderer":{"videoId":"bbbbbbbbbbb"}},"segmentMap":{"segment":[$segment]}}"""
            """{"playlistPanelVideoWrapperRenderer":{"primaryRenderer":{"playlistPanelVideoRenderer":{"videoId":"aaaaaaaaaaa"}},"counterpart":[$pair]}}"""
        })
        requireNotNull(client.findClip(song, false)).use {
            assertEquals("bbbbbbbbbbb", it.videoId())
            assertEquals(13200L, it.positionMs(10000L))
        }
    }

    @Test
    fun clipSearchHidesMissingAndUnrelatedVideos() = runBlocking {
        val song = song.copy(videoId = "aaaaaaaaaaa", title = "Qalbi Fil Madinah", artists = listOf("Maher Zain"), durationSeconds = 205)
        var name = "Maher Zain - Qalbi Fil Madinah (Official Audio)"
        val client = MusicApiClient(config, MusicHttpTransport { url, _, _ ->
            if (url.endsWith("/next")) "{}" else {
                val row = """{"videoRenderer":{"videoId":"bbbbbbbbbbb","ownerBadges":[{"metadataBadgeRenderer":{"style":"BADGE_STYLE_TYPE_VERIFIED"}}],"title":{"simpleText":"$name"},"lengthText":{"simpleText":"4:08"}}}"""
                """{"contents":{"sectionListRenderer":{"contents":[{"itemSectionRenderer":{"contents":[$row]}}]}}}"""
            }
        })
        assertEquals(null, client.findClip(song, false))
        name = "Maher Zain - Qalbi Fil Madinah (Official Music Video)"
        requireNotNull(client.findClip(song, false)).use { assertEquals("bbbbbbbbbbb", it.videoId()) }
    }

    @Test
    fun searchSendsFilterParamsAndFallsBackToAllWhenSongsEmpty() = runBlocking {
        val bodies = mutableListOf<String>()
        val transport = MusicHttpTransport { _, _, body ->
            bodies += body
            """{"contents":{}}"""
        }
        val client = MusicApiClient(
            config = config,
            transport = transport,
            parseSearch = { Result.success(emptyList()) },
            filterParams = { filter ->
                when (filter) {
                    MusicSearchFilter.Songs -> "SONGS_PARAMS"
                    MusicSearchFilter.Videos -> "VIDEOS_PARAMS"
                    MusicSearchFilter.All -> null
                }
            },
        )
        client.search("cinta", MusicSearchFilter.Songs)
        assertEquals(2, bodies.size)
        assertEquals("SONGS_PARAMS", JSONObject(bodies[0]).getString("params"))
        assertFalse(JSONObject(bodies[1]).has("params"))

        bodies.clear()
        client.search("cinta", MusicSearchFilter.Videos)
        // Never substitute unfiltered songs for an empty video catalogue.
        assertEquals(1, bodies.size)
        assertEquals("VIDEOS_PARAMS", JSONObject(bodies[0]).getString("params"))

        bodies.clear()
        client.search("cinta", MusicSearchFilter.All)
        assertEquals(1, bodies.size)
        assertFalse(JSONObject(bodies[0]).has("params"))
    }

    @Test
    fun suggestPostsInputToSuggestEndpointAndSearchResultsAreRanked() = runBlocking {
        var capturedUrl = ""
        var capturedBody = ""
        val transport = MusicHttpTransport { url, _, body ->
            capturedUrl = url
            capturedBody = body
            """{"contents":[]}"""
        }
        val client = MusicApiClient(
            config = config,
            transport = transport,
            parseSuggestions = { Result.success(listOf("maher zain", "maher zain full album")) },
        )
        val suggestions = client.suggest("  maher ").getOrThrow()
        assertEquals(listOf("maher zain", "maher zain full album"), suggestions)
        assertEquals("https://music.youtube.com/youtubei/v1/music/get_search_suggestions", capturedUrl)
        assertEquals("maher", JSONObject(capturedBody).getString("input"))
        assertTrue(client.suggest("   ").getOrThrow().isEmpty())

        val rankedAlbum = song.copy(videoId = "album", title = "Lagu Uji Full Album", durationSeconds = 3600)
        var rankedQuery = ""
        val ranked = MusicApiClient(
            config = config,
            transport = transport,
            parseSearch = { Result.success(listOf(rankedAlbum, song)) },
            rankSongs = { query, songs ->
                rankedQuery = query
                songs.reversed()
            },
        ).search("  Lagu Uji  ").getOrThrow()
        assertEquals("Lagu Uji", rankedQuery)
        assertEquals(listOf("vid-1", "album"), ranked.map { it.videoId })
    }

    @Test
    fun browseChartsReleasesAndCollectionUseBrowseEndpoint() = runBlocking {
        val bodies = mutableListOf<String>()
        val transport = MusicHttpTransport { _, _, body ->
            bodies += body
            """{"contents":[]}"""
        }
        val card = MusicBrowseCard("VLchart", "Trending 20 Indonesia", "Tangga lagu • 2026", "https://img.example/c.jpg")
        val collection = MusicCollectionDetail(
            title = "Trending 20 Indonesia",
            subtitle = "Tangga lagu • 2026",
            artist = "",
            thumbnailUrl = "https://img.example/c.jpg",
            songs = listOf(song),
        )
        val client = MusicApiClient(
            config = config,
            transport = transport,
            parseBrowseCards = { Result.success(listOf(card)) },
            parseCollection = { Result.success(collection) },
        )
        assertEquals(listOf(card), client.browseCharts().getOrThrow())
        assertEquals("FEmusic_charts", JSONObject(bodies[0]).getString("browseId"))
        assertEquals(listOf(card), client.browseNewReleases().getOrThrow())
        assertEquals("FEmusic_new_releases_albums", JSONObject(bodies[1]).getString("browseId"))
        assertEquals(collection, client.browseCollection(" VLchart ").getOrThrow())
        assertEquals("VLchart", JSONObject(bodies[2]).getString("browseId"))

        val invalid = client.browseCollection("bad/id?x=1")
        assertTrue(invalid.isFailure)
        assertEquals("ID katalog tidak valid.", invalid.exceptionOrNull()?.message)
        assertEquals(3, bodies.size)
    }

    @Test
    fun searchIslamicKeepsOnlyFilteredSongs() = runBlocking {
        val general = song.copy(videoId = "general", title = "Dunia Yang Nanti")
        val islamic = song.copy(videoId = "islamic", title = "Sholawat Badar")
        var capturedQuery = ""
        val client = MusicApiClient(
            config = config,
            transport = MusicHttpTransport { _, _, _ -> """{"contents":[]}""" },
            parseSearch = { Result.success(listOf(general, islamic)) },
            rankSongs = { query, songs -> capturedQuery = query; songs },
            filterIslamic = { songs -> songs.filter { it.title.contains("Sholawat") } },
        )
        assertEquals(listOf(islamic), client.searchIslamic("sholawat").getOrThrow())
        assertEquals("sholawat", capturedQuery)
    }

    @Test
    fun similarSongsPassesSeedQueueAndHistoryToRust() = runBlocking {
        var capturedUrl = ""
        var capturedBody = ""
        val transport = MusicHttpTransport { url, _, body ->
            capturedUrl = url
            capturedBody = body
            """{"contents":[]}"""
        }
        val other = song.copy(videoId = "vid-2", title = "Lagu Lain")
        val client = MusicApiClient(
            config = config,
            transport = transport,
            recommendations = { json, seed, queued, played ->
                assertEquals("""{"contents":[]}""", json)
                assertEquals("vid-1", seed)
                assertEquals(listOf("queued"), queued)
                assertEquals(listOf("played"), played)
                Result.success(listOf(other))
            },
        )
        assertEquals(listOf(other), client.similarSongs(" vid-1 ", listOf("queued"), listOf("played")).getOrThrow())
        assertEquals("https://music.youtube.com/youtubei/v1/next", capturedUrl)
        val body = JSONObject(capturedBody)
        assertEquals("vid-1", body.getString("videoId"))
        assertEquals("RDAMVMvid-1", body.getString("playlistId"))
        assertTrue(client.similarSongs("../x").isFailure)
    }

    @Test
    fun resolveStreamUsesPlayerEndpointAndSelectsFormat() = runBlocking {
        var capturedUrl = ""
        var capturedBody = ""
        var capturedTier: MusicAudioTier? = null
        val transport = MusicHttpTransport { url, _, body ->
            capturedUrl = url
            capturedBody = body
            """{"playabilityStatus":{"status":"OK"}}"""
        }
        val client = MusicApiClient(
            config = config,
            transport = transport,
            parseSearch = { Result.success(emptyList()) },
            parsePlayer = { Result.success(player) },
            selectFormat = { _, tier ->
                capturedTier = tier
                Result.success(format)
            },
        )
        val resolved = client.resolveStream(" vid-1 ", MusicAudioTier.Tinggi).getOrThrow()
        assertEquals(player, resolved.player)
        assertEquals(format, resolved.format)
        assertEquals("https://music.youtube.com/youtubei/v1/player", capturedUrl)
        assertEquals("vid-1", JSONObject(capturedBody).getString("videoId"))
        assertEquals(MusicAudioTier.Tinggi, capturedTier)

        val invalidId = client.resolveStream("../vid", MusicAudioTier.Sedang)
        assertEquals("ID lagu tidak valid.", invalidId.exceptionOrNull()?.message)

        val noFormat = MusicApiClient(
            config = config,
            transport = transport,
            parsePlayer = { Result.success(player) },
            selectFormat = { _, _ -> Result.success(null) },
        ).resolveStream("vid-1", MusicAudioTier.Sedang)
        assertEquals("Format audio tidak tersedia untuk lagu ini.", noFormat.exceptionOrNull()?.message)

        val playerError = MusicApiClient(
            config = config,
            transport = transport,
            parsePlayer = { Result.failure(IllegalStateException("Perlu masuk")) },
        ).resolveStream("vid-1", MusicAudioTier.Sedang)
        assertEquals("Perlu masuk", playerError.exceptionOrNull()?.message)
    }

    @Test
    fun resolveStreamUsesConfiguredPlayerClientAndFallsBack() = runBlocking {
        val iosProducer = MusicPlayerClientConfig(
            clientName = 92,
            clientLabel = "IOS_PRODUCER",
            clientVersion = "0.147.945",
            userAgent = "com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            host = "www.youtube.com",
            visitorData = null,
            deviceMake = "Apple",
            deviceModel = "iPhone16,2",
            osName = "iPhone",
            osVersion = "18.3.2.22D82",
        )
        val calls = mutableListOf<Triple<String, Map<String, String>, String>>()
        val transport = MusicHttpTransport { url, headers, body ->
            calls += Triple(url, headers, body)
            if (url.startsWith("https://www.youtube.com")) {
                """{"playabilityStatus":{"status":"UNPLAYABLE"}}"""
            } else {
                """{"playabilityStatus":{"status":"OK"}}"""
            }
        }
        val client = MusicApiClient(
            config = config.copy(player = iosProducer),
            transport = transport,
            parseSearch = { Result.success(emptyList()) },
            parsePlayer = { response ->
                if (response.contains("UNPLAYABLE")) {
                    Result.failure(IllegalStateException("Halaman perlu dimuat ulang."))
                } else {
                    Result.success(player)
                }
            },
            selectFormat = { _, _ -> Result.success(format) },
        )
        val resolved = client.resolveStream("vid-1", MusicAudioTier.Tinggi).getOrThrow()
        assertEquals(format, resolved.format)
        // Klien pemutar dicoba lebih dulu, lalu fallback ke klien utama saat ditolak.
        assertEquals(2, calls.size)
        assertEquals("https://www.youtube.com/youtubei/v1/player", calls[0].first)
        val iosBody = JSONObject(calls[0].third)
        val iosContext = iosBody.getJSONObject("context").getJSONObject("client")
        assertEquals("IOS_PRODUCER", iosContext.getString("clientName"))
        assertEquals("0.147.945", iosContext.getString("clientVersion"))
        assertEquals("Apple", iosContext.getString("deviceMake"))
        assertEquals("iPhone16,2", iosContext.getString("deviceModel"))
        assertEquals(
            "HTML5_PREF_WANTS",
            iosBody.getJSONObject("playbackContext").getJSONObject("contentPlaybackContext").getString("html5Preference"),
        )
        assertEquals("92", calls[0].second["X-YouTube-Client-Name"])
        assertEquals("https://www.youtube.com", calls[0].second["Origin"])
        assertEquals("com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)", calls[0].second["User-Agent"])

        assertEquals("https://music.youtube.com/youtubei/v1/player", calls[1].first)
        assertEquals("WEB_REMIX", JSONObject(calls[1].third).getJSONObject("context").getJSONObject("client").getString("clientName"))
    }

    @Test
    fun mapsNetworkErrorsToReadableMessages() = runBlocking {
        val httpFailure = MusicApiClient(
            config = config,
            transport = MusicHttpTransport { _, _, _ -> throw IOException("Server membalas HTTP 403.") },
        ).search("q")
        assertEquals("Server membalas HTTP 403.", httpFailure.exceptionOrNull()?.message)

        val offline = MusicApiClient(
            config = config,
            transport = MusicHttpTransport { _, _, _ -> throw UnknownHostException("music.youtube.com") },
        ).search("q")
        assertEquals(
            "Tidak ada koneksi internet atau server tidak dapat dijangkau.",
            offline.exceptionOrNull()?.message,
        )
    }
}
