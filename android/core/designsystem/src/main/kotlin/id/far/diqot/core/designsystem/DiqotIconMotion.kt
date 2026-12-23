package id.far.diqot.core.designsystem

import kotlin.math.PI
import kotlin.math.sin

/**
 * Status visual satu lapisan ikon pada progress animasi 0..1.
 * Semua koordinat memakai viewport 24x24 yang sama dengan path SVG.
 */
internal data class DiqotLayerVisual(
    val alpha: Float = 1f,
    val trimStart: Float = 0f,
    val trimEnd: Float = 1f,
    val translateX: Float = 0f,
    val translateY: Float = 0f,
    val rotate: Float = 0f,
    val pivotX: Float = 12f,
    val pivotY: Float = 12f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val pathOverride: String? = null,
)

/** Transform keseluruhan ikon + override per lapisan. */
internal data class DiqotIconVisual(
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scalePivotX: Float = 12f,
    val scalePivotY: Float = 12f,
    val rotate: Float = 0f,
    val rotatePivotX: Float = 12f,
    val rotatePivotY: Float = 12f,
    val translateX: Float = 0f,
    val translateY: Float = 0f,
    val layers: Map<Int, DiqotLayerVisual> = emptyMap(),
)

/** Durasi animasi per ikon (ms). 0 berarti ikon statis. */
internal fun diqotIconDurationMs(name: String): Int = when (name) {
    "house", "house-filled" -> 800
    "library", "library-filled" -> 850
    "user", "user-filled" -> 800
    "search" -> 900
    "arrow-left" -> 420
    "calendar-days" -> 1300
    "compass" -> 760
    "x" -> 520
    "star", "star-filled" -> 600
    "bookmark", "bookmark-filled" -> 600
    "tag" -> 520
    "book" -> 620
    "book-open-text" -> 1000
    "clock" -> 640
    "grip-vertical" -> 850
    "settings" -> 820
    "bell" -> 1000
    "sliders-horizontal" -> 1000
    "refresh-cw" -> 650
    "history" -> 900
    "pencil" -> 800
    "sun" -> 1200
    "gauge" -> 760
    "download" -> 450
    "expand", "shrink" -> 460
    "chevron-left", "chevron-right", "chevron-up", "chevron-down" -> 360
    "plus" -> 620
    "check" -> 500
    "trash-2" -> 460
    "play" -> 450
    "undo" -> 450
    "shield-check" -> 500
    "moon" -> 900
    "map-pin" -> 620
    "cloud-sun" -> 900
    "sunset" -> 820
    "tasbih" -> 620
    else -> 0
}

/** Keyframe linear dengan easing smoothstep di tiap segmen. */
private fun track(t: Float, vararg frames: Pair<Float, Float>): Float {
    if (frames.isEmpty()) return 0f
    if (t <= frames.first().first) return frames.first().second
    for (i in 0 until frames.lastIndex) {
        val (t0, v0) = frames[i]
        val (t1, v1) = frames[i + 1]
        if (t <= t1) {
            val f = if (t1 <= t0) 1f else (t - t0) / (t1 - t0)
            val s = f.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
            return v0 + (v1 - v0) * s
        }
    }
    return frames.last().second
}

private fun pulse(progress: Float, delay: Float = 0f, span: Float = 0.5f, minAlpha: Float = 0.3f): Float {
    val local = ((progress - delay) / span).coerceIn(0f, 1f)
    if (local <= 0f || local >= 1f) return 1f
    return 1f - (1f - minAlpha) * sin(local * PI.toFloat())
}

internal fun diqotIconVisual(name: String, progress: Float): DiqotIconVisual {
    val t = progress.coerceIn(0f, 1f)
    return when (name) {
        "house" -> DiqotIconVisual(
            layers = mapOf(
                1 to DiqotLayerVisual(
                    alpha = ((t - 0.15f) / 0.15f).coerceIn(0f, 1f),
                    trimEnd = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f),
                ),
            ),
        )

        "house-filled" -> DiqotIconVisual(
            scaleX = track(t, 0f to 1f, 0.22f to 0.55f, 0.5f to 1.28f, 0.78f to 0.94f, 1f to 1f),
            scaleY = track(t, 0f to 1f, 0.22f to 0.55f, 0.5f to 1.28f, 0.78f to 0.94f, 1f to 1f),
            translateY = track(t, 0f to 0f, 0.22f to 4f, 0.5f to -6f, 0.78f to 2f, 1f to 0f),
        )

        "library", "library-filled" -> DiqotIconVisual(
            layers = (0..3).associateWith { index ->
                val local = ((t - index * 0.09f) / 0.55f).coerceIn(0f, 1f)
                DiqotLayerVisual(translateY = sin(local * PI.toFloat()) * 6f)
            },
        )

        "user", "user-filled" -> DiqotIconVisual(
            scaleX = track(t, 0f to 1f, 0.25f to 0.85f, 0.55f to 1.16f, 0.78f to 0.95f, 1f to 1f),
            scaleY = track(t, 0f to 1f, 0.25f to 0.85f, 0.55f to 1.16f, 0.78f to 0.95f, 1f to 1f),
            layers = mapOf(
                0 to DiqotLayerVisual(
                    translateY = track(t, 0f to 0f, 0.25f to 4f, 0.55f to -4f, 0.78f to 1.5f, 1f to 0f),
                ),
                1 to DiqotLayerVisual(
                    translateY = track(t, 0f to 0f, 0.25f to 7f, 0.55f to -7f, 0.78f to 2f, 1f to 0f),
                ),
            ),
        )

        "search" -> DiqotIconVisual(
            translateX = track(t, 0f to 0f, 0.25f to 0f, 0.5f to -3f, 0.75f to 0f, 1f to 0f),
            translateY = track(t, 0f to 0f, 0.25f to -4f, 0.5f to 0f, 1f to 0f),
        )

        "arrow-left" -> DiqotIconVisual(
            layers = mapOf(
                0 to DiqotLayerVisual(translateX = track(t, 0f to 0f, 0.4f to 3f, 1f to 0f)),
                1 to DiqotLayerVisual(translateX = track(t, 0f to 0f, 0.4f to 3f, 1f to 0f)),
            ),
        )

        "calendar-days" -> DiqotIconVisual(
            layers = (4..9).associateWith { index ->
                DiqotLayerVisual(alpha = pulse(t, delay = (index - 4) * 0.17f / 1.3f, span = 0.45f))
            },
        )

        "compass" -> DiqotIconVisual(
            layers = mapOf(1 to DiqotLayerVisual(rotate = t * 360f)),
        )

        "x" -> {
            val first = (t / 0.45f).coerceIn(0f, 1f)
            val second = ((t - 0.5f) / 0.45f).coerceIn(0f, 1f)
            DiqotIconVisual(
                layers = mapOf(
                    0 to DiqotLayerVisual(alpha = if (first > 0f) 1f else 0f, trimEnd = first),
                    1 to DiqotLayerVisual(alpha = if (second > 0f) 1f else 0f, trimEnd = second),
                ),
            )
        }

        "star", "star-filled" -> DiqotIconVisual(
            scaleX = track(t, 0f to 1f, 0.33f to 0.9f, 0.66f to 1.2f, 1f to 1f),
            scaleY = track(t, 0f to 1f, 0.33f to 0.9f, 0.66f to 1.2f, 1f to 1f),
        )

        "bookmark", "bookmark-filled" -> DiqotIconVisual(
            scaleX = track(t, 0f to 1f, 0.25f to 0.9f, 0.5f to 1.1f, 0.75f to 0.95f, 1f to 1f),
            scaleY = track(t, 0f to 1f, 0.25f to 1.3f, 0.5f to 0.9f, 0.75f to 1.05f, 1f to 1f),
        )

        "tag" -> DiqotIconVisual(
            rotate = track(t, 0f to 0f, 0.4f to 10f, 0.8f to -5f, 1f to 0f),
            rotatePivotX = 2f,
            rotatePivotY = 2f,
        )

        "book" -> DiqotIconVisual(
            scaleX = track(t, 0f to 1f, 0.2f to 1.04f, 0.8f to 1.04f, 1f to 1f),
            scaleY = track(t, 0f to 1f, 0.2f to 1.04f, 0.8f to 1.04f, 1f to 1f),
            rotate = track(t, 0f to 0f, 0.2f to -8f, 0.5f to 8f, 0.8f to -8f, 1f to 0f),
            translateY = track(t, 0f to 0f, 0.2f to -2f, 0.8f to -2f, 1f to 0f),
        )

        "book-open-text" -> {
            // Lapisan: 0 center-line, 1 kanan-bawah, 2 kanan-atas, 3 book-path, 4 kiri-bawah, 5 kiri-atas.
            val lineDelays = mapOf(5 to 0.15f, 4 to 0.30f, 2 to 0.45f, 1 to 0.60f)
            DiqotIconVisual(
                scaleY = track(t, 0f to 0.94f, 0.35f to 1f, 1f to 1f),
                layers = lineDelays.mapValues { (_, delay) ->
                    val local = ((t - delay) / 0.22f).coerceIn(0f, 1f)
                    DiqotLayerVisual(alpha = if (local > 0f) 1f else 0f, trimEnd = local)
                } + mapOf(
                    0 to DiqotLayerVisual(scaleY = track(t, 0f to 0.96f, 0.35f to 1f, 1f to 1f), pivotY = 21f),
                    3 to DiqotLayerVisual(scaleX = track(t, 0f to 0.96f, 0.35f to 1f, 1f to 1f)),
                ),
            )
        }

        "clock" -> DiqotIconVisual(
            layers = mapOf(
                1 to DiqotLayerVisual(rotate = track(t, 0f to 0f, 1f to 360f)),
                2 to DiqotLayerVisual(rotate = track(t, 0f to 0f, 0.35f to 30f, 1f to 0f)),
            ),
        )

        "grip-vertical" -> DiqotIconVisual(
            layers = (0..5).associateWith { index ->
                DiqotLayerVisual(alpha = pulse(t, delay = index * 0.25f / 6f, span = 0.5f))
            },
        )

        "settings" -> DiqotIconVisual(rotate = t * 180f)

        "bell" -> {
            val ring = track(t, 0f to 0f, 1f / 6f to 20f, 2f / 6f to -10f, 3f / 6f to 10f, 4f / 6f to -5f, 5f / 6f to 3f, 1f to 0f)
            val clapper = track(
                t,
                0f to 0f, 1f / 7f to -5f, 2f / 7f to 4f, 3f / 7f to -4f,
                4f / 7f to 3f, 5f / 7f to -2f, 6f / 7f to 1.5f, 1f to 0f,
            )
            DiqotIconVisual(
                rotate = ring,
                rotatePivotX = 12f,
                rotatePivotY = 1f,
                layers = mapOf(1 to DiqotLayerVisual(translateX = clapper)),
            )
        }

        "sliders-horizontal" -> {
            val u = if (t < 0.5f) {
                val f = (t * 2f).coerceIn(0f, 1f)
                f * f * (3f - 2f * f)
            } else {
                val f = ((1f - t) * 2f).coerceIn(0f, 1f)
                f * f * (3f - 2f * f)
            }
            fun lerp(a: Float, b: Float): Float = a + (b - a) * u
            val l1a = lerp(14f, 10f); val l1b = lerp(10f, 5f); val l1c = lerp(14f, 9f)
            val l2a = lerp(12f, 18f); val l2b = lerp(8f, 13f); val l2c = lerp(8f, 14f)
            val l3a = lerp(12f, 4f); val l3b = lerp(16f, 8f); val l3c = lerp(16f, 8f)
            val paths = listOf(
                "M21,4L$l1a,4",
                "M$l1b,4L3,4",
                "M$l1c,2L$l1c,6",
                "M21,12L$l2a,12",
                "M$l2b,12L3,12",
                "M$l2c,10L$l2c,14",
                "M3,20L$l3a,20",
                "M$l3b,20L21,20",
                "M$l3c,18L$l3c,22",
            )
            DiqotIconVisual(
                layers = paths.mapIndexed { index, d -> index to DiqotLayerVisual(pathOverride = d) }.toMap(),
            )
        }

        "refresh-cw" -> DiqotIconVisual(rotate = track(t, 0f to 0f, 0.45f to 50f, 1f to 0f))

        "history" -> {
            val arrow = track(t, 0f to 0f, 0.45f to -50f, 1f to 0f)
            DiqotIconVisual(
                layers = mapOf(
                    0 to DiqotLayerVisual(rotate = arrow),
                    1 to DiqotLayerVisual(rotate = arrow),
                    2 to DiqotLayerVisual(rotate = track(t, 0f to 0f, 0.5f to -360f, 1f to -360f)),
                    3 to DiqotLayerVisual(rotate = track(t, 0f to 0f, 0.45f to -45f, 1f to 0f)),
                ),
            )
        }

        "pencil" -> DiqotIconVisual(
            rotate = track(
                t,
                0f to 0f, 0.125f to -15f, 0.375f to 15f, 0.5f to 0f,
                0.625f to -15f, 0.875f to 15f, 1f to 0f,
            ),
        )

        "sun" -> DiqotIconVisual(
            layers = (1..8).associateWith { index ->
                val local = ((t - 0.08f - (index - 1) * 0.07f) / 0.25f).coerceIn(0f, 1f)
                DiqotLayerVisual(alpha = local)
            },
        )

        "gauge" -> DiqotIconVisual(
            layers = mapOf(
                0 to DiqotLayerVisual(
                    rotate = track(t, 0f to 0f, 0.45f to 72f, 1f to 0f),
                    pivotX = 12f,
                    pivotY = 14f,
                ),
            ),
        )

        "download" -> {
            val shift = track(t, 0f to 0f, 0.4f to 2f, 1f to 0f)
            DiqotIconVisual(
                layers = mapOf(
                    1 to DiqotLayerVisual(translateY = shift),
                    2 to DiqotLayerVisual(translateY = shift),
                ),
            )
        }

        "expand" -> {
            val f = track(t, 0f to 0f, 0.45f to 2f, 1f to 0f)
            DiqotIconVisual(
                layers = mapOf(
                    0 to DiqotLayerVisual(translateX = f, translateY = f),
                    1 to DiqotLayerVisual(translateX = -f, translateY = f),
                    2 to DiqotLayerVisual(translateX = f, translateY = -f),
                    3 to DiqotLayerVisual(translateX = -f, translateY = -f),
                ),
            )
        }

        "shrink" -> {
            val f = track(t, 0f to 0f, 0.45f to 1f, 1f to 0f)
            DiqotIconVisual(
                layers = mapOf(
                    0 to DiqotLayerVisual(translateX = f, translateY = f),
                    1 to DiqotLayerVisual(translateX = -f, translateY = f),
                    2 to DiqotLayerVisual(translateX = f, translateY = -f),
                    3 to DiqotLayerVisual(translateX = -f, translateY = -f),
                ),
            )
        }

        "chevron-left", "chevron-right", "chevron-up", "chevron-down" -> {
            val f = track(t, 0f to 0f, 0.45f to 3f, 1f to 0f)
            val layer = when (name) {
                "chevron-right" -> DiqotLayerVisual(translateX = f)
                "chevron-left" -> DiqotLayerVisual(translateX = -f)
                "chevron-down" -> DiqotLayerVisual(translateY = f)
                else -> DiqotLayerVisual(translateY = -f)
            }
            DiqotIconVisual(layers = mapOf(0 to layer))
        }

        "plus" -> {
            val h = (t / 0.42f).coerceIn(0f, 1f)
            val v = ((t - 0.5f) / 0.42f).coerceIn(0f, 1f)
            DiqotIconVisual(
                layers = mapOf(
                    0 to DiqotLayerVisual(alpha = if (h > 0f) 1f else 0f, trimEnd = h),
                    1 to DiqotLayerVisual(alpha = if (v > 0f) 1f else 0f, trimEnd = v),
                ),
            )
        }

        "check" -> {
            val local = ((t - 0.33f) / 0.67f).coerceIn(0f, 1f)
            DiqotIconVisual(
                layers = mapOf(0 to DiqotLayerVisual(alpha = if (local > 0f) 1f else 0f, trimEnd = local)),
            )
        }

        "trash-2" -> {
            val f = track(t, 0f to 0f, 0.35f to 1f, 0.7f to 1f, 1f to 0f)
            DiqotIconVisual(
                layers = mapOf(
                    0 to DiqotLayerVisual(translateY = -f),
                    1 to DiqotLayerVisual(translateY = -f),
                    2 to DiqotLayerVisual(translateY = f),
                    3 to DiqotLayerVisual(translateY = f),
                    4 to DiqotLayerVisual(translateY = f),
                ),
            )
        }

        "play" -> DiqotIconVisual(
            layers = mapOf(0 to DiqotLayerVisual(translateX = track(t, 0f to 0f, 0.4f to 3f, 1f to 0f))),
        )

        "undo" -> DiqotIconVisual(
            rotate = track(t, 0f to 0f, 0.45f to -13f, 1f to 0f),
            rotatePivotX = 12f,
            rotatePivotY = 20f,
        )

        "shield-check" -> {
            val local = ((t - 0.33f) / 0.67f).coerceIn(0f, 1f)
            DiqotIconVisual(
                scaleX = track(t, 0f to 1f, 0.33f to 0.97f, 1f to 1f),
                scaleY = track(t, 0f to 1f, 0.33f to 0.97f, 1f to 1f),
                layers = mapOf(1 to DiqotLayerVisual(alpha = if (local > 0f) 1f else 0f, trimEnd = local)),
            )
        }

        "moon" -> DiqotIconVisual(
            rotate = track(t, 0f to 0f, 0.2f to -10f, 0.4f to 10f, 0.6f to -5f, 0.8f to 5f, 1f to 0f),
        )

        "map-pin" -> DiqotIconVisual(
            translateY = track(t, 0f to 0f, 0.35f to -4f, 0.6f to 0f, 0.8f to -1.5f, 1f to 0f),
        )

        "cloud-sun" -> {
            val rayDelays = listOf(0.05f, 0.12f, 0.19f, 0.26f)
            DiqotIconVisual(
                translateX = track(t, 0f to 0f, 0.25f to -1f, 0.5f to 1f, 0.75f to -1f, 1f to 0f),
                translateY = track(t, 0f to 0f, 0.25f to -1f, 0.5f to 1f, 0.75f to -1f, 1f to 0f),
                layers = rayDelays.mapIndexed { index, delay ->
                    index to DiqotLayerVisual(alpha = ((t - delay) / 0.25f).coerceIn(0f, 1f))
                }.toMap(),
            )
        }

        "sunset" -> {
            val arrow = track(t, 0f to 0f, 0.4f to 1f, 1f to 0f)
            val rayDelays = listOf(0.2f, 0.28f, 0.36f, 0.44f)
            DiqotIconVisual(
                layers = mapOf(
                    0 to DiqotLayerVisual(translateY = arrow),
                    1 to DiqotLayerVisual(translateY = arrow),
                    3 to DiqotLayerVisual(alpha = ((t - rayDelays[0]) / 0.25f).coerceIn(0f, 1f)),
                    4 to DiqotLayerVisual(alpha = ((t - rayDelays[1]) / 0.25f).coerceIn(0f, 1f)),
                    5 to DiqotLayerVisual(alpha = ((t - rayDelays[2]) / 0.25f).coerceIn(0f, 1f)),
                    7 to DiqotLayerVisual(alpha = ((t - rayDelays[3]) / 0.25f).coerceIn(0f, 1f)),
                ),
            )
        }

        "tasbih" -> DiqotIconVisual(
            rotate = track(t, 0f to 0f, 0.25f to -6f, 0.75f to 6f, 1f to 0f),
            rotatePivotX = 12f,
            rotatePivotY = 4f,
            scaleX = track(t, 0f to 1f, 0.3f to 1.06f, 1f to 1f),
            scaleY = track(t, 0f to 1f, 0.3f to 1.06f, 1f to 1f),
        )

        else -> DiqotIconVisual()
    }
}
