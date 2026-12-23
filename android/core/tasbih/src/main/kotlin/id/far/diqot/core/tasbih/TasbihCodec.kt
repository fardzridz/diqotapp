package id.far.diqot.core.tasbih

import org.json.JSONArray
import org.json.JSONObject

/** Codec JSON state Tasbih Digital (dipakai DataStore dan cadangan lokal). */
object TasbihCodec {
    fun encodeState(state: TasbihState): String {
        val clean = sanitizeTasbihState(state)
        return JSONObject().apply {
            put("dzikir", clean.dzikir)
            put("count", clean.count)
            put("target", clean.target)
            put("history", JSONArray().apply {
                clean.history.forEach { session ->
                    put(JSONObject().apply {
                        put("id", session.id)
                        put("dzikir", session.dzikir)
                        put("count", session.count)
                        put("target", session.target)
                        put("completedAtEpochMs", session.completedAtEpochMs)
                    })
                }
            })
        }.toString()
    }

    fun decodeState(raw: String?): TasbihState {
        if (raw.isNullOrBlank()) return TasbihState()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return TasbihState()
        val historyJson = json.optJSONArray("history")
        val history = ArrayList<TasbihSession>()
        if (historyJson != null) {
            for (index in 0 until historyJson.length()) {
                val item = historyJson.optJSONObject(index) ?: continue
                history += TasbihSession(
                    id = item.optString("id").trim(),
                    dzikir = item.optString("dzikir"),
                    count = item.optInt("count", 0),
                    target = item.optInt("target", TasbihDefaults.TARGET),
                    completedAtEpochMs = item.optLong("completedAtEpochMs", 0L),
                )
            }
        }
        val state = TasbihState(
            dzikir = json.optString("dzikir", TasbihDefaults.DZIKIR),
            count = json.optInt("count", 0),
            target = json.optInt("target", TasbihDefaults.TARGET),
            history = history,
        )
        return sanitizeTasbihState(state)
    }
}
