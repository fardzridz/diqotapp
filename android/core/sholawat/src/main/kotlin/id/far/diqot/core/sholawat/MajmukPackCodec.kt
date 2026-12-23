package id.far.diqot.core.sholawat

import org.json.JSONArray
import org.json.JSONObject

/**
 * Codec JSON metadata paket konten Majmuk yang terpasang di perangkat, disimpan di
 * DataStore `diqot_sholawat` (key `majmuk_packs_meta_json`). Bukan bagian cadangan pengguna.
 */
object MajmukPackCodec {
    fun encodeInstalledMetas(metas: Map<String, MajmukInstalledPack>): String {
        val array = JSONArray()
        MajmukPacks.all.forEach { descriptor ->
            val meta = metas[descriptor.packId] ?: return@forEach
            array.put(
                JSONObject().apply {
                    put("packId", meta.packId)
                    put("version", meta.version)
                    put("sha256", meta.sha256)
                    put("sizeBytes", meta.sizeBytes)
                    put("releasedAt", meta.releasedAt)
                    put("installedAtEpochMs", meta.installedAtEpochMs)
                    put("readingCount", meta.readingCount)
                    put("passageCount", meta.passageCount)
                    put("title", meta.title)
                    put("notes", meta.notes)
                    put("updatedAt", meta.updatedAt)
                },
            )
        }
        return JSONObject().put("packs", array).toString()
    }

    fun decodeInstalledMetas(raw: String?): Map<String, MajmukInstalledPack> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val array = root.optJSONArray("packs") ?: return emptyMap()
            val result = LinkedHashMap<String, MajmukInstalledPack>()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val packId = item.optString("packId").trim()
                if (packId.isEmpty() || MajmukPacks.all.none { it.packId == packId }) continue
                val version = item.optString("version").trim()
                if (version.isEmpty()) continue
                result[packId] = MajmukInstalledPack(
                    packId = packId,
                    version = version,
                    sha256 = item.optString("sha256", "").trim(),
                    sizeBytes = item.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                    releasedAt = item.optString("releasedAt", "").trim(),
                    installedAtEpochMs = item.optLong("installedAtEpochMs", 0L).coerceAtLeast(0L),
                    readingCount = item.optInt("readingCount", 0).coerceAtLeast(0),
                    passageCount = item.optInt("passageCount", 0).coerceAtLeast(0),
                    title = item.optString("title", "").trim(),
                    notes = item.optString("notes", "").trim(),
                    updatedAt = item.optString("updatedAt", "").trim(),
                )
            }
            result
        }.getOrDefault(emptyMap())
    }
}
