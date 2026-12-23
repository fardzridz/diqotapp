package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicAudioConfig
import id.far.diqot.core.nativebridge.MusicHomeConfig
import id.far.diqot.core.nativebridge.MusicModuleManifest
import id.far.diqot.core.nativebridge.MusicModulePack
import id.far.diqot.core.nativebridge.MusicYoutubeConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class MusicModuleInstallerTest {
    private val manifestUrl = "https://manifest.test/music-module-manifest.json"
    private val packUrl = "https://example.com/diqot/music-module.json"
    private val packJson = """{"format":1,"moduleId":"music","version":"1.0.0"}"""
    private val packBytes: ByteArray = packJson.toByteArray(Charsets.UTF_8)
    private val manifestBytes = """{"format":1,"version":"1.0.0"}""".toByteArray(Charsets.UTF_8)

    private fun manifest(
        version: String = "1.0.0",
        sha256: String = sha256Hex(packBytes),
        sizeBytes: Long = packBytes.size.toLong(),
    ) = MusicModuleManifest(
        format = 1,
        version = version,
        packUrl = packUrl,
        sha256 = sha256,
        sizeBytes = sizeBytes,
    )

    private fun pack(version: String = "1.0.0") = MusicModulePack(
        format = 1,
        moduleId = "music",
        version = version,
        releasedAt = "2026-12-23",
        minAppVersion = "0.2.0",
        youtubeMusic = MusicYoutubeConfig(
            clientName = 67,
            clientVersion = "1.20260707.12.00",
            userAgent = "Mozilla/5.0",
            visitorData = null,
        ),
        audio = MusicAudioConfig(emptyList()),
        home = MusicHomeConfig(listOf("Lagu populer Indonesia")),
        flags = emptyMap(),
    )

    private fun installer(
        fetcher: MusicModuleFetcher,
        manifestResult: MusicModuleManifest = manifest(),
        packResult: (String) -> Result<MusicModulePack> = { Result.success(pack()) },
    ) = MusicModuleInstaller(
        fetcher = fetcher,
        manifestUrl = manifestUrl,
        parseManifest = { Result.success(manifestResult) },
        validatePack = packResult,
        nowMs = { 1_700_000_000_000L },
    )

    @Test
    fun sha256HexMatchesKnownVectors() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            sha256Hex("abc".toByteArray(Charsets.UTF_8)),
        )
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            sha256Hex(ByteArray(0)),
        )
    }

    @Test
    fun verifyModulePackBytesChecksSizeAndHash() {
        val valid = manifest()
        assertNull(verifyModulePackBytes(packBytes, valid))
        assertTrue(verifyModulePackBytes(ByteArray(0), valid)!!.contains("kosong"))
        assertTrue(
            verifyModulePackBytes(packBytes, manifest(sizeBytes = packBytes.size + 1L))!!.contains("Ukuran"),
        )
        assertTrue(
            verifyModulePackBytes(packBytes, manifest(sha256 = "0".repeat(64)))!!.contains("Hash"),
        )
        // Hash dibandingkan tanpa peduli huruf besar/kecil.
        assertNull(verifyModulePackBytes(packBytes, manifest(sha256 = sha256Hex(packBytes).uppercase())))
    }

    @Test
    fun prepareInstallDownloadsVerifiesAndReturnsPreparedModule() = runBlocking {
        val manifest = manifest()
        val calls = mutableListOf<String>()
        val fetcher = MusicModuleFetcher { url, _, onProgress ->
            calls += url
            if (url == manifestUrl) {
                manifestBytes
            } else {
                onProgress(packBytes.size.toLong() / 2, packBytes.size.toLong())
                onProgress(packBytes.size.toLong(), packBytes.size.toLong())
                packBytes
            }
        }
        val progress = mutableListOf<MusicModuleInstallProgress>()
        val prepared = installer(fetcher, manifest).prepareInstall { progress += it }.getOrThrow()

        assertEquals(listOf(manifestUrl, packUrl), calls)
        assertEquals(packJson, prepared.rawPackJson)
        assertEquals("1.0.0", prepared.info.version)
        assertEquals(manifest.sha256, prepared.info.sha256)
        assertEquals(packBytes.size.toLong(), prepared.info.sizeBytes)
        assertEquals(1_700_000_000_000L, prepared.info.installedAtEpochMs)
        assertEquals("2026-12-23", prepared.info.releasedAt)
        assertEquals("0.2.0", prepared.info.minAppVersion)

        assertEquals(MusicModuleInstallProgress.FetchingManifest, progress.first())
        assertTrue(progress.any { it is MusicModuleInstallProgress.Downloading && it.fraction == 1f })
        assertEquals(MusicModuleInstallProgress.Verifying, progress.last())
    }

    @Test
    fun prepareInstallRejectsBadIntegrityMismatchedVersionAndNetworkErrors() = runBlocking {
        val fetcher = MusicModuleFetcher { url, _, _ ->
            if (url == manifestUrl) manifestBytes else packBytes
        }
        val badHash = installer(fetcher, manifest(sha256 = "0".repeat(64))).prepareInstall()
        assertTrue(badHash.exceptionOrNull()?.message.orEmpty().contains("Hash"))

        val badSize = installer(fetcher, manifest(sizeBytes = packBytes.size + 5L)).prepareInstall()
        assertTrue(badSize.exceptionOrNull()?.message.orEmpty().contains("Ukuran"))

        val mismatched = installer(fetcher, manifest(), packResult = { Result.success(pack("2.0.0")) })
            .prepareInstall()
        assertTrue(mismatched.exceptionOrNull()?.message.orEmpty().contains("tidak cocok"))

        val failingFetcher = MusicModuleFetcher { _, _, _ -> throw IOException("jaringan putus") }
        val networkError = installer(failingFetcher).prepareInstall()
        assertTrue(networkError.exceptionOrNull()?.message.orEmpty().contains("Gagal mengunduh modul: jaringan putus"))

        val invalidPack = installer(fetcher, manifest(), packResult = { Result.failure(IllegalStateException("paket rusak")) })
            .prepareInstall()
        assertTrue(invalidPack.exceptionOrNull()?.message.orEmpty().contains("paket rusak"))
    }

    @Test
    fun checkUpdateReturnsManifestOnlyWhenNewer() = runBlocking {
        val fetcher = MusicModuleFetcher { _, _, _ -> manifestBytes }
        val newerInstaller = installer(fetcher, manifest(version = "1.1.0"))
        assertNotNull(newerInstaller.checkUpdate("1.0.0").getOrThrow())
        assertNotNull(newerInstaller.checkUpdate(null).getOrThrow())

        val sameInstaller = installer(fetcher, manifest(version = "1.0.0"))
        assertNull(sameInstaller.checkUpdate("1.0.0").getOrThrow())
    }
}
