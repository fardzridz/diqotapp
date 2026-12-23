package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.MajmukManifestInfo
import id.far.diqot.core.nativebridge.MajmukPackManifestInfo
import id.far.diqot.core.nativebridge.SholawatKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class MajmukPackInstallerTest {
    private fun packManifest(
        kind: SholawatKind,
        id: String = MajmukPacks.forKind(kind).packId,
        version: String = "1.0.0",
        sha256: String = "a".repeat(64),
        sizeBytes: Long = 8L,
        removedIds: List<String> = emptyList(),
        packUrl: String = "https://example.com/majmuk/$id.json",
    ) = MajmukPackManifestInfo(
        id = id,
        title = "Paket $id",
        kind = kind,
        version = version,
        releasedAt = "2026-12-23",
        minAppVersion = "0.2.0",
        packUrl = packUrl,
        sha256 = sha256,
        sizeBytes = sizeBytes,
        removedIds = removedIds,
    )

    private fun manifestOf(vararg packs: MajmukPackManifestInfo) = MajmukManifestInfo(
        format = 1,
        updatedAt = "2026-12-23",
        packs = packs.toList(),
    )

    @Test
    fun comparesSemverWithPrereleaseAndMultiDigitSegments() {
        assertTrue(isNewerMajmukVersion("1.0.0", null))
        assertTrue(isNewerMajmukVersion("1.0.0", ""))
        assertTrue(isNewerMajmukVersion("1.0.0", "0.2.0-draft"))
        assertTrue(isNewerMajmukVersion("0.2.0", "0.2.0-draft"))
        assertFalse(isNewerMajmukVersion("0.2.0-draft", "0.2.0"))
        assertTrue(isNewerMajmukVersion("1.0.1", "1.0.0"))
        assertFalse(isNewerMajmukVersion("1.0.0", "1.0.0"))
        assertFalse(isNewerMajmukVersion("1.0.0", "1.0.1"))
        assertTrue(isNewerMajmukVersion("1.10.0", "1.9.9"))
        assertFalse(isNewerMajmukVersion("1.9.9", "1.10.0"))
        assertTrue(isNewerMajmukVersion("2.0", "1.9.9"))
    }

    @Test
    fun verifiesSizeAndSha256AgainstManifest() {
        val bytes = "konten".toByteArray()
        val good = packManifest(
            SholawatKind.Rotib,
            sha256 = sha256MajmukHex(bytes),
            sizeBytes = bytes.size.toLong(),
        )
        assertNull(verifyMajmukPackBytes(bytes, good))
        assertEquals(
            "Ukuran paket konten tidak sesuai manifest.",
            verifyMajmukPackBytes("lain".toByteArray(), good),
        )
        assertEquals(
            "Hash paket konten tidak cocok.",
            verifyMajmukPackBytes(bytes, good.copy(sha256 = "b".repeat(64))),
        )
        assertTrue(verifyMajmukPackBytes(ByteArray(0), good)!!.contains("kosong"))
    }

    @Test
    fun fetchesAndValidatesManifestThroughInjectedParser() = runBlocking {
        val calls = mutableListOf<Pair<String, Int>>()
        val installer = MajmukPackInstaller(
            fetcher = { url, maxBytes, _ ->
                calls += url to maxBytes
                """{"format":1,"module":"majmuk","updatedAt":"2026-12-23","packs":[]}""".toByteArray()
            },
            manifestUrl = "https://example.com/majmuk-manifest.json",
            parseManifest = { json ->
                assertEquals(true, json.contains("\"module\":\"majmuk\""))
                Result.success(manifestOf(packManifest(SholawatKind.Rotib)))
            },
            mergePack = { _, _, _, _ -> Result.success("{}") },
        )
        val manifest = installer.fetchManifest().getOrThrow()
        assertEquals(1, manifest.packs.size)
        assertEquals("https://example.com/majmuk-manifest.json" to MajmukDefaults.MAX_MANIFEST_BYTES, calls.single())
        assertEquals(SholawatKind.Rotib, installer.findPack(manifest, SholawatKind.Rotib)?.kind)
        assertNull(installer.findPack(manifest, SholawatKind.YasinTahlil))
    }

    @Test
    fun fetchManifestFailureKeepsReadableMessage() = runBlocking {
        val networkInstaller = MajmukPackInstaller(
            fetcher = { _, _, _ -> throw IOException("Server membalas HTTP 404.") },
            parseManifest = { Result.failure(IllegalStateException("tidak dipakai")) },
            mergePack = { _, _, _, _ -> Result.success("{}") },
        )
        val networkResult = networkInstaller.fetchManifest()
        assertTrue(networkResult.isFailure)
        assertTrue(networkResult.exceptionOrNull()!!.message!!.contains("HTTP 404"))

        val parseInstaller = MajmukPackInstaller(
            fetcher = { _, _, _ -> "{}".toByteArray() },
            parseManifest = { Result.failure(IllegalStateException("module manifest harus 'majmuk'")) },
            mergePack = { _, _, _, _ -> Result.success("{}") },
        )
        val parseResult = parseInstaller.fetchManifest()
        assertEquals("module manifest harus 'majmuk'", parseResult.exceptionOrNull()?.message)
    }

    @Test
    fun downloadsVerifiesAndMergesWithOldPackAndRemovedIds() = runBlocking {
        val packBytes = "{\"paket\":\"baru\"}".toByteArray()
        val pack = packManifest(
            SholawatKind.KitabMaulid,
            version = "1.1.0",
            sha256 = sha256MajmukHex(packBytes),
            sizeBytes = packBytes.size.toLong(),
            removedIds = listOf("maulid-lama"),
        )
        var mergeArgs: Triple<String?, String, SholawatKind>? = null
        var mergeRemoved: List<String>? = null
        val stages = mutableListOf<MajmukPackStage>()
        val installer = MajmukPackInstaller(
            fetcher = { url, maxBytes, onProgress ->
                assertEquals(pack.packUrl, url)
                assertEquals(packBytes.size, maxBytes)
                onProgress(packBytes.size.toLong(), packBytes.size.toLong())
                packBytes
            },
            parseManifest = { Result.success(manifestOf(pack)) },
            mergePack = { oldJson, newJson, kind, removedIds ->
                mergeArgs = Triple(oldJson, newJson, kind)
                mergeRemoved = removedIds
                Result.success("{\"gabungan\":true}")
            },
        )
        val merged = installer.downloadAndMerge(pack, "{\"paket\":\"lama\"}") { task ->
            if (task is MajmukPackTask.Running) stages += task.stage
        }.getOrThrow()
        assertEquals("{\"gabungan\":true}", merged)
        assertEquals("{\"paket\":\"lama\"}", mergeArgs?.first)
        assertEquals("{\"paket\":\"baru\"}", mergeArgs?.second)
        assertEquals(SholawatKind.KitabMaulid, mergeArgs?.third)
        assertEquals(listOf("maulid-lama"), mergeRemoved)
        assertEquals(
            listOf(
                MajmukPackStage.Downloading,
                MajmukPackStage.Downloading,
                MajmukPackStage.Verifying,
                MajmukPackStage.Merging,
            ),
            stages,
        )
    }

    @Test
    fun downloadRejectsHashMismatchAndNetworkFailure() = runBlocking {
        val pack = packManifest(SholawatKind.Rotib, sha256 = "c".repeat(64), sizeBytes = 4L)
        var mergeCalled = false
        val mismatchInstaller = MajmukPackInstaller(
            fetcher = { _, _, _ -> "abcd".toByteArray() },
            parseManifest = { Result.success(manifestOf(pack)) },
            mergePack = { _, _, _, _ ->
                mergeCalled = true
                Result.success("{}")
            },
        )
        val mismatch = mismatchInstaller.downloadAndMerge(pack, null)
        assertEquals("Hash paket konten tidak cocok.", mismatch.exceptionOrNull()?.message)
        assertFalse(mergeCalled)

        val offlineInstaller = MajmukPackInstaller(
            fetcher = { _, _, _ -> throw IOException("Tidak ada koneksi.") },
            parseManifest = { Result.success(manifestOf(pack)) },
            mergePack = { _, _, _, _ -> Result.success("{}") },
        )
        val offline = offlineInstaller.downloadAndMerge(pack, null)
        assertTrue(offline.isFailure)
        assertTrue(offline.exceptionOrNull()!!.message!!.contains("Tidak ada koneksi."))
    }

    @Test
    fun codecRoundTripsInstalledPacksAndSanitizesInvalidEntries() {
        val meta = MajmukInstalledPack(
            packId = "kitab-maulid",
            version = "1.2.0",
            sha256 = "d".repeat(64),
            sizeBytes = 2048L,
            releasedAt = "2026-12-23",
            installedAtEpochMs = 1000L,
            readingCount = 3,
            passageCount = 40,
            title = "Paket Kitab Maulid",
            notes = "catatan",
            updatedAt = "2026-12-23",
        )
        val encoded = MajmukPackCodec.encodeInstalledMetas(mapOf("kitab-maulid" to meta, "tidak-dikenal" to meta))
        val decoded = MajmukPackCodec.decodeInstalledMetas(encoded)
        assertEquals(mapOf("kitab-maulid" to meta), decoded)
        assertTrue(MajmukPackCodec.decodeInstalledMetas(null).isEmpty())
        assertTrue(MajmukPackCodec.decodeInstalledMetas("{ rusak").isEmpty())
        // Versi kosong & packId asing diabaikan.
        val dirty = """{"packs":[{"packId":"rotib","version":""},{"packId":"asing","version":"1.0.0"}]}"""
        assertTrue(MajmukPackCodec.decodeInstalledMetas(dirty).isEmpty())
    }
}
