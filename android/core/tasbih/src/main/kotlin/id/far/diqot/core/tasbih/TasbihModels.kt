package id.far.diqot.core.tasbih

/** Satu sesi tasbih yang sudah diselesaikan dan disimpan ke riwayat. */
data class TasbihSession(
    val id: String,
    val dzikir: String,
    val count: Int,
    val target: Int,
    val completedAtEpochMs: Long,
)

/** Keadaan tasbih yang tersimpan di perangkat (sesi berjalan + riwayat). */
data class TasbihState(
    val dzikir: String = TasbihDefaults.DZIKIR,
    val count: Int = 0,
    val target: Int = TasbihDefaults.TARGET,
    val history: List<TasbihSession> = emptyList(),
) {
    val isTargetReached: Boolean get() = isTasbihTargetReached(count, target)

    val roundProgress: Float get() = tasbihRoundProgress(count, target)

    fun incremented(): TasbihState = copy(count = (count + 1).coerceAtMost(TasbihDefaults.MAX_COUNT))

    fun decremented(): TasbihState = copy(count = (count - 1).coerceAtLeast(0))
}

object TasbihDefaults {
    const val DZIKIR = "Subhanallah"
    const val TARGET = 33
    const val MIN_TARGET = 1
    const val MAX_TARGET = 999
    const val MAX_COUNT = 99_999
    const val MAX_DZIKIR_LENGTH = 40
    const val MAX_HISTORY = 50
    val TARGET_PRESETS = listOf(33, 99, 100)
}

/** Pilihan lafaz dzikir bawaan (label Latin + teks Arab untuk tampilan). */
data class TasbihDzikirPreset(
    val label: String,
    val arabic: String,
)

val TasbihDzikirPresets: List<TasbihDzikirPreset> = listOf(
    TasbihDzikirPreset("Subhanallah", "سُبْحَانَ اللّٰه"),
    TasbihDzikirPreset("Alhamdulillah", "اَلْحَمْدُ لِلّٰه"),
    TasbihDzikirPreset("Allahu Akbar", "اَللّٰهُ أَكْبَر"),
    TasbihDzikirPreset("La ilaha illallah", "لَا إِلٰهَ إِلَّا اللّٰه"),
    TasbihDzikirPreset("Astaghfirullah", "أَسْتَغْفِرُ اللّٰه"),
)
