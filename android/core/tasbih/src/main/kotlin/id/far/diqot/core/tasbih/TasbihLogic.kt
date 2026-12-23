package id.far.diqot.core.tasbih

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Rapikan nama dzikir: spasi berlebih dibuang, dibatasi panjangnya, fallback ke bawaan. */
fun normalizeTasbihDzikir(
    raw: String,
    fallback: String = TasbihDefaults.DZIKIR,
): String {
    val clean = raw.trim().replace(Regex("\\s+"), " ").take(TasbihDefaults.MAX_DZIKIR_LENGTH)
    return clean.ifEmpty { fallback.ifBlank { TasbihDefaults.DZIKIR } }
}

fun normalizeTasbihTarget(raw: Int): Int = raw.coerceIn(TasbihDefaults.MIN_TARGET, TasbihDefaults.MAX_TARGET)

/** Benar saat hitungan menyentuh kelipatan target (33, 66, 99, ...). */
fun isTasbihTargetReached(count: Int, target: Int): Boolean {
    if (count <= 0 || target <= 0) return false
    return count % target == 0
}

/** Progres satu putaran (0..1); penuh tepat saat target tercapai. */
fun tasbihRoundProgress(count: Int, target: Int): Float {
    if (count <= 0 || target <= 0) return 0f
    val mod = count % target
    return if (mod == 0) 1f else mod.toFloat() / target.toFloat()
}

fun completedTasbihRounds(count: Int, target: Int): Int {
    if (count <= 0 || target <= 0) return 0
    return count / target
}

/** Keterangan ringkas di bawah angka hitungan. */
fun tasbihCounterCaption(count: Int, target: Int): String {
    val safeTarget = normalizeTasbihTarget(target)
    return when {
        count <= 0 -> "Target $safeTarget"
        isTasbihTargetReached(count, safeTarget) -> "Target tercapai"
        else -> {
            val remaining = safeTarget - (count % safeTarget)
            "Sisa $remaining · target $safeTarget"
        }
    }
}

/** Bersihkan state sebelum disimpan/dimuat (batas hitungan, target, dzikir, riwayat). */
fun sanitizeTasbihState(state: TasbihState): TasbihState = state.copy(
    dzikir = normalizeTasbihDzikir(state.dzikir),
    count = state.count.coerceIn(0, TasbihDefaults.MAX_COUNT),
    target = normalizeTasbihTarget(state.target),
    history = state.history
        .asSequence()
        .filter { it.id.isNotBlank() && it.count > 0 }
        .sortedByDescending { it.completedAtEpochMs }
        .distinctBy { it.id }
        .map { session ->
            session.copy(
                dzikir = normalizeTasbihDzikir(session.dzikir),
                count = session.count.coerceIn(1, TasbihDefaults.MAX_COUNT),
                target = normalizeTasbihTarget(session.target),
            )
        }
        .take(TasbihDefaults.MAX_HISTORY)
        .toList(),
)

fun formatTasbihTimestamp(
    epochMs: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale("id", "ID"),
): String {
    if (epochMs <= 0L) return "—"
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)
    return Instant.ofEpochMilli(epochMs).atZone(zone).format(formatter)
}
