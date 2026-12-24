package id.far.diqot.core.designsystem

/**
 * Spesifikasi ikon diqot. Sumber:
 * - Ikon beranimasi: Moving Icons (jis3r/icons, MIT; berbasis Lucide) — https://www.movingicons.dev
 * - Fallback statis/animasi tambahan: Lucide (ISC) — https://lucide.dev
 * - Tasbih: IconOven "prayer-beads-tasbih" (MIT) via Iconify.
 *
 * Setiap lapisan menyimpan path SVG di viewport 24x24. `fill = true` berarti lapisan diisi
 * warna (bukan stroke); `strokeWidth = 0f` berarti tanpa stroke.
 */
internal const val DIQOT_ICON_DEFAULT_STROKE = 1.8f

internal data class DiqotIconLayer(
    val pathData: String,
    val fill: Boolean = false,
    val strokeWidth: Float? = null,
)

internal data class DiqotIconSpec(
    val name: String,
    val layers: List<DiqotIconLayer>,
)

internal val DiqotIconSpecs: Map<String, DiqotIconSpec> = mapOf(
    "link" to DiqotIconSpec("link", listOf(DiqotIconLayer("M10 13a5 5 0 0 0 7 0l3-3a5 5 0 0 0-7-7l-2 2 M14 11a5 5 0 0 0-7 0l-3 3a5 5 0 0 0 7 7l2-2"))),
    "clipboard" to DiqotIconSpec("clipboard", listOf(DiqotIconLayer("M9 5H5a1 1 0 0 0-1 1v14a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1V6a1 1 0 0 0-1-1h-4 M9 3h6v4H9z M9 12h6 M9 16h4"))),
    "sort" to DiqotIconSpec("sort", listOf(DiqotIconLayer("M4 6h16 M4 12h12 M4 18h7"))),
    "select" to DiqotIconSpec("select", listOf(DiqotIconLayer("M20 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h10 M8 11l4 4L21 5"))),
    "external" to DiqotIconSpec("external", listOf(DiqotIconLayer("M14 3h7v7 M21 3L11 13 M10 4H5a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2h13a2 2 0 0 0 2-2v-5"))),
    "wifi" to DiqotIconSpec("wifi", listOf(DiqotIconLayer("M2 8a16 16 0 0 1 20 0 M5 12a11 11 0 0 1 14 0 M8.5 16a5.5 5.5 0 0 1 7 0 M12 20h.01"))),
    "house" to DiqotIconSpec(
        "house",
        listOf(
            DiqotIconLayer(
                "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
            ),
            DiqotIconLayer("M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8"),
        ),
    ),
    "user" to DiqotIconSpec(
        "user",
        listOf(
            DiqotIconLayer("M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"),
            DiqotIconLayer("M8,7a4,4 0 1,0 8,0a4,4 0 1,0 -8,0Z"),
        ),
    ),
    "search" to DiqotIconSpec(
        "search",
        listOf(
            DiqotIconLayer("M3,11a8,8 0 1,0 16,0a8,8 0 1,0 -16,0Z"),
            DiqotIconLayer("m21 21-4.3-4.3"),
        ),
    ),
    "arrow-left" to DiqotIconSpec(
        "arrow-left",
        listOf(
            DiqotIconLayer("m12 19-7-7 7-7"),
            DiqotIconLayer("M10 12H5"),
            DiqotIconLayer("M19 12H10"),
        ),
    ),
    "calendar-days" to DiqotIconSpec(
        "calendar-days",
        listOf(
            DiqotIconLayer("M8 2v4"),
            DiqotIconLayer("M16 2v4"),
            DiqotIconLayer("M5,4H19A2,2 0 0 1 21,6V20A2,2 0 0 1 19,22H5A2,2 0 0 1 3,20V6A2,2 0 0 1 5,4Z"),
            DiqotIconLayer("M3 10h18"),
            DiqotIconLayer(
                "M7,14a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            DiqotIconLayer(
                "M11,14a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            DiqotIconLayer(
                "M15,14a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            DiqotIconLayer(
                "M7,18a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            DiqotIconLayer(
                "M11,18a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            DiqotIconLayer(
                "M15,18a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
        ),
    ),
    "compass" to DiqotIconSpec(
        "compass",
        listOf(
            DiqotIconLayer("M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"),
            DiqotIconLayer("M16.24,7.76 L14.12,14.12 L7.76,16.24 L9.88,9.88 L16.24,7.76 Z"),
        ),
    ),
    "x" to DiqotIconSpec(
        "x",
        listOf(
            DiqotIconLayer("M18 6 6 18"),
            DiqotIconLayer("m6 6 12 12"),
        ),
    ),
    "star" to DiqotIconSpec(
        "star",
        listOf(
            DiqotIconLayer(
                "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.123 2.123 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.123 2.123 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.122 2.122 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.122 2.122 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.122 2.122 0 0 0 1.597-1.16z",
            ),
        ),
    ),
    "bookmark" to DiqotIconSpec(
        "bookmark",
        listOf(
            DiqotIconLayer("m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z"),
        ),
    ),
    "tag" to DiqotIconSpec(
        "tag",
        listOf(
            DiqotIconLayer(
                "M12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z",
            ),
            DiqotIconLayer("M7,7.5a0.5,0.5 0 1,0 1,0a0.5,0.5 0 1,0 -1,0Z"),
        ),
    ),
    "book" to DiqotIconSpec(
        "book",
        listOf(
            DiqotIconLayer(
                "M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H19a1 1 0 0 1 1 1v18a1 1 0 0 1-1 1H6.5a1 1 0 0 1 0-5H20",
            ),
        ),
    ),
    "book-open-text" to DiqotIconSpec(
        "book-open-text",
        listOf(
            DiqotIconLayer("M12 7v14"),
            DiqotIconLayer("M16 12h2"),
            DiqotIconLayer("M16 8h2"),
            DiqotIconLayer(
                "M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z",
            ),
            DiqotIconLayer("M6 12h2"),
            DiqotIconLayer("M6 8h2"),
        ),
    ),
    "clock" to DiqotIconSpec(
        "clock",
        listOf(
            DiqotIconLayer("M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"),
            DiqotIconLayer("M12,6L12,12"),
            DiqotIconLayer("M12,12L16,14"),
        ),
    ),
    "grip-vertical" to DiqotIconSpec(
        "grip-vertical",
        listOf(
            DiqotIconLayer("M8,5a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            DiqotIconLayer("M14,5a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            DiqotIconLayer("M8,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            DiqotIconLayer("M14,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            DiqotIconLayer("M8,19a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            DiqotIconLayer("M14,19a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
        ),
    ),
    "settings" to DiqotIconSpec(
        "settings",
        listOf(
            DiqotIconLayer(
                "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z",
            ),
            DiqotIconLayer("M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
        ),
    ),
    "bell" to DiqotIconSpec(
        "bell",
        listOf(
            DiqotIconLayer(
                "M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326",
            ),
            DiqotIconLayer("M10.268 21a2 2 0 0 0 3.464 0"),
        ),
    ),
    "sliders-horizontal" to DiqotIconSpec(
        "sliders-horizontal",
        listOf(
            DiqotIconLayer("M21,4L14,4"),
            DiqotIconLayer("M10,4L3,4"),
            DiqotIconLayer("M14,2L14,6"),
            DiqotIconLayer("M21,12L12,12"),
            DiqotIconLayer("M8,12L3,12"),
            DiqotIconLayer("M8,10L8,14"),
            DiqotIconLayer("M3,20L12,20"),
            DiqotIconLayer("M16,20L21,20"),
            DiqotIconLayer("M16,18L16,22"),
        ),
    ),
    "refresh-cw" to DiqotIconSpec(
        "refresh-cw",
        listOf(
            DiqotIconLayer("M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8"),
            DiqotIconLayer("M21 3v5h-5"),
            DiqotIconLayer("M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16"),
            DiqotIconLayer("M8 16H3v5"),
        ),
    ),
    "history" to DiqotIconSpec(
        "history",
        listOf(
            DiqotIconLayer("M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"),
            DiqotIconLayer("M3 3v5h5"),
            DiqotIconLayer("M12,12L12,7"),
            DiqotIconLayer("M12,12L16,14"),
        ),
    ),
    "pencil" to DiqotIconSpec(
        "pencil",
        listOf(
            DiqotIconLayer(
                "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z",
            ),
            DiqotIconLayer("m15 5 4 4"),
        ),
    ),
    "sun" to DiqotIconSpec(
        "sun",
        listOf(
            DiqotIconLayer("M8,12a4,4 0 1,0 8,0a4,4 0 1,0 -8,0Z"),
            DiqotIconLayer("M12 2v2"),
            DiqotIconLayer("m19.07 4.93-1.41 1.41"),
            DiqotIconLayer("M20 12h2"),
            DiqotIconLayer("m17.66 17.66 1.41 1.41"),
            DiqotIconLayer("M12 20v2"),
            DiqotIconLayer("m6.34 17.66-1.41 1.41"),
            DiqotIconLayer("M2 12h2"),
            DiqotIconLayer("m4.93 4.93 1.41 1.41"),
        ),
    ),
    "gauge" to DiqotIconSpec(
        "gauge",
        listOf(
            DiqotIconLayer("m12 14 4-4"),
            DiqotIconLayer("M3.34 19a10 10 0 1 1 17.32 0"),
        ),
    ),
    "download" to DiqotIconSpec(
        "download",
        listOf(
            DiqotIconLayer("M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"),
            DiqotIconLayer("M7,10 L12,15 L17,10"),
            DiqotIconLayer("M12,15L12,3"),
        ),
    ),
    "expand" to DiqotIconSpec(
        "expand",
        listOf(
            DiqotIconLayer("m21 21-6-6m6 6v-4.8m0 4.8h-4.8"),
            DiqotIconLayer("M3 16.2V21m0 0h4.8M3 21l6-6"),
            DiqotIconLayer("M21 7.8V3m0 0h-4.8M21 3l-6 6"),
            DiqotIconLayer("M3 7.8V3m0 0h4.8M3 3l6 6"),
        ),
    ),
    "shrink" to DiqotIconSpec(
        "shrink",
        listOf(
            DiqotIconLayer("m15 15 6 6m-6-6v4.8m0-4.8h4.8"),
            DiqotIconLayer("M9 19.8V15m0 0H4.2M9 15l-6 6"),
            DiqotIconLayer("M15 4.2V9m0 0h4.8M15 9l6-6"),
            DiqotIconLayer("M9 4.2V9m0 0H4.2M9 9 3 3"),
        ),
    ),
    "chevron-left" to DiqotIconSpec(
        "chevron-left",
        listOf(
            DiqotIconLayer("m15 18-6-6 6-6"),
        ),
    ),
    "chevron-right" to DiqotIconSpec(
        "chevron-right",
        listOf(
            DiqotIconLayer("m9 18 6-6-6-6"),
        ),
    ),
    "chevron-up" to DiqotIconSpec(
        "chevron-up",
        listOf(
            DiqotIconLayer("m18 15-6-6-6 6"),
        ),
    ),
    "chevron-down" to DiqotIconSpec(
        "chevron-down",
        listOf(
            DiqotIconLayer("m6 9 6 6 6-6"),
        ),
    ),
    "plus" to DiqotIconSpec(
        "plus",
        listOf(
            DiqotIconLayer("M5 12h14"),
            DiqotIconLayer("M12 5v14"),
        ),
    ),
    "check" to DiqotIconSpec(
        "check",
        listOf(
            DiqotIconLayer("M4 12l5 5L20 6"),
        ),
    ),
    "trash-2" to DiqotIconSpec(
        "trash-2",
        listOf(
            DiqotIconLayer("M3 6h18"),
            DiqotIconLayer("M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"),
            DiqotIconLayer("M19 8v12c0 1-1 2-2 2H7c-1 0-2-1-2-2V8"),
            DiqotIconLayer("M10,12L10,17"),
            DiqotIconLayer("M14,12L14,17"),
        ),
    ),
    "play" to DiqotIconSpec(
        "play",
        listOf(
            DiqotIconLayer("M6,3 L20,12 L6,21 L6,3 Z"),
        ),
    ),
    "play-filled" to DiqotIconSpec(
        "play-filled",
        listOf(
            DiqotIconLayer("M6,3 L20,12 L6,21 L6,3 Z", fill = true, strokeWidth = 0f),
        ),
    ),
    "share" to DiqotIconSpec(
        "share",
        listOf(
            DiqotIconLayer("M15,5a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
            DiqotIconLayer("M3,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
            DiqotIconLayer("M15,19a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
            DiqotIconLayer("M8.59 13.51l6.83 3.98"),
            DiqotIconLayer("M15.41 6.51l-6.82 3.98"),
        ),
    ),
    "music" to DiqotIconSpec(
        "music",
        listOf(
            DiqotIconLayer("M9 18V5l12-2v13"),
            DiqotIconLayer("M3,18a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
            DiqotIconLayer("M15,16a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
        ),
    ),
    "pause" to DiqotIconSpec(
        "pause",
        listOf(
            DiqotIconLayer("M14 4h4v16h-4z"),
            DiqotIconLayer("M6 4h4v16H6z"),
        ),
    ),
    "pause-filled" to DiqotIconSpec(
        "pause-filled",
        listOf(
            DiqotIconLayer("M14 4h4v16h-4z", fill = true, strokeWidth = 0f),
            DiqotIconLayer("M6 4h4v16H6z", fill = true, strokeWidth = 0f),
        ),
    ),
    "skip-back" to DiqotIconSpec(
        "skip-back",
        listOf(
            DiqotIconLayer("M19 20 9 12l10-8v16z"),
            DiqotIconLayer("M5 19V5"),
        ),
    ),
    "skip-back-filled" to DiqotIconSpec(
        "skip-back-filled",
        listOf(
            DiqotIconLayer("M19 20 9 12l10-8V4z", fill = true, strokeWidth = 0f),
            DiqotIconLayer("M4.5 5h2v14h-2z", fill = true, strokeWidth = 0f),
        ),
    ),
    "skip-forward" to DiqotIconSpec(
        "skip-forward",
        listOf(
            DiqotIconLayer("M5 4l10 8-10 8V4z"),
            DiqotIconLayer("M19 5v14"),
        ),
    ),
    "skip-forward-filled" to DiqotIconSpec(
        "skip-forward-filled",
        listOf(
            DiqotIconLayer("M5 4l10 8-10 8V4z", fill = true, strokeWidth = 0f),
            DiqotIconLayer("M17.5 5h2v14h-2z", fill = true, strokeWidth = 0f),
        ),
    ),
    "cast" to DiqotIconSpec(
        "cast",
        listOf(
            DiqotIconLayer("M2 8V6a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-6"),
            DiqotIconLayer("M2 12a9 9 0 0 1 8 8"),
            DiqotIconLayer("M2 16a5 5 0 0 1 4 4"),
            DiqotIconLayer("M2 20h.01"),
        ),
    ),
    "volume-2" to DiqotIconSpec(
        "volume-2",
        listOf(
            DiqotIconLayer("M11 4.702a.705.705 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.705.705 0 0 0 11 19.298z"),
            DiqotIconLayer("M16 9a5 5 0 0 1 0 6"),
            DiqotIconLayer("M19.364 18.364a9 9 0 0 0 0-12.728"),
        ),
    ),
    "shuffle" to DiqotIconSpec(
        "shuffle",
        listOf(
            DiqotIconLayer("m18 14 4 4-4 4"),
            DiqotIconLayer("m18 2 4 4-4 4"),
            DiqotIconLayer("M2 18h1.973a4 4 0 0 0 3.3-1.7l5.454-8.6a4 4 0 0 1 3.3-1.7H22"),
            DiqotIconLayer("M2 6h1.972a4 4 0 0 1 3.6 2.2"),
            DiqotIconLayer("M22 18h-6.041a4 4 0 0 1-3.3-1.8l-.359-.45"),
        ),
    ),
    "repeat" to DiqotIconSpec(
        "repeat",
        listOf(
            DiqotIconLayer("m17 2 4 4-4 4"),
            DiqotIconLayer("M3 11v-1a4 4 0 0 1 4-4h14"),
            DiqotIconLayer("m7 22-4-4 4-4"),
            DiqotIconLayer("M21 13v1a4 4 0 0 1-4 4H3"),
        ),
    ),
    "repeat-1" to DiqotIconSpec(
        "repeat-1",
        listOf(
            DiqotIconLayer("m17 2 4 4-4 4"),
            DiqotIconLayer("M3 11v-1a4 4 0 0 1 4-4h14"),
            DiqotIconLayer("m7 22-4-4 4-4"),
            DiqotIconLayer("M21 13v1a4 4 0 0 1-4 4H3"),
            DiqotIconLayer("M11 10h1v4"),
        ),
    ),
    "heart" to DiqotIconSpec(
        "heart",
        listOf(
            DiqotIconLayer(
                "M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z",
            ),
        ),
    ),
    "heart-filled" to DiqotIconSpec(
        "heart-filled",
        listOf(
            DiqotIconLayer(
                "M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z",
                fill = true,
                strokeWidth = 0f,
            ),
        ),
    ),
    "undo" to DiqotIconSpec(
        "undo",
        listOf(
            DiqotIconLayer("M3 7v6h6"),
            DiqotIconLayer("M21 17a9 9 0 0 0-9-9 9 9 0 0 0-6 2.3L3 13"),
        ),
    ),
    "shield-check" to DiqotIconSpec(
        "shield-check",
        listOf(
            DiqotIconLayer(
                "M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z",
            ),
            DiqotIconLayer("m9 12 2 2 4-4"),
        ),
    ),
    "library" to DiqotIconSpec(
        "library",
        listOf(
            DiqotIconLayer("m16 6 4 14"),
            DiqotIconLayer("M12 6v14"),
            DiqotIconLayer("M8 8v12"),
            DiqotIconLayer("M4 4v16"),
        ),
    ),
    "folder" to DiqotIconSpec(
        "folder",
        listOf(
            DiqotIconLayer(
                "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z",
            ),
        ),
    ),
    "list" to DiqotIconSpec(
        "list",
        listOf(
            DiqotIconLayer("M3 5h.01"),
            DiqotIconLayer("M3 12h.01"),
            DiqotIconLayer("M3 19h.01"),
            DiqotIconLayer("M8 5h13"),
            DiqotIconLayer("M8 12h13"),
            DiqotIconLayer("M8 19h13"),
        ),
    ),
    "info" to DiqotIconSpec(
        "info",
        listOf(
            DiqotIconLayer("M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"),
            DiqotIconLayer("M12 16v-4"),
            DiqotIconLayer("M12 8h.01"),
        ),
    ),
    "cloud" to DiqotIconSpec(
        "cloud",
        listOf(
            DiqotIconLayer("M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9"),
        ),
    ),
    "cloud-sun" to DiqotIconSpec(
        "cloud-sun",
        listOf(
            DiqotIconLayer("M12 2v2"),
            DiqotIconLayer("m4.93 4.93 1.41 1.41"),
            DiqotIconLayer("M20 12h2"),
            DiqotIconLayer("m19.07 4.93-1.41 1.41"),
            DiqotIconLayer("M15.947 12.65a4 4 0 0 0-5.925-4.128"),
            DiqotIconLayer("M13 22H7a5 5 0 1 1 4.9-6H13a3 3 0 0 1 0 6"),
        ),
    ),
    "sunset" to DiqotIconSpec(
        "sunset",
        listOf(
            DiqotIconLayer("M12 9V3"),
            DiqotIconLayer("m15 6-3 3-3-3"),
            DiqotIconLayer("M16 17a4 4 0 0 0-8 0"),
            DiqotIconLayer("m19.07 9.93-1.41 1.41"),
            DiqotIconLayer("M2 17h2"),
            DiqotIconLayer("M20 17h2"),
            DiqotIconLayer("M22 21H2"),
            DiqotIconLayer("m4.93 9.93 1.41 1.41"),
        ),
    ),
    "moon" to DiqotIconSpec(
        "moon",
        listOf(
            DiqotIconLayer(
                "M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401",
            ),
        ),
    ),
    "globe" to DiqotIconSpec(
        "globe",
        listOf(
            DiqotIconLayer("M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"),
            DiqotIconLayer("M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20"),
            DiqotIconLayer("M2 12h20"),
        ),
    ),
    "database" to DiqotIconSpec(
        "database",
        listOf(
            DiqotIconLayer("M3,5a9,3 0 1,0 18,0a9,3 0 1,0 -18,0Z"),
            DiqotIconLayer("M3 5v14a9 3 0 0 0 18 0V5"),
            DiqotIconLayer("M3 12a9 3 0 0 0 18 0"),
        ),
    ),
    "map-pin" to DiqotIconSpec(
        "map-pin",
        listOf(
            DiqotIconLayer(
                "M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0",
            ),
            DiqotIconLayer("M9,10a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
        ),
    ),
    "ellipsis" to DiqotIconSpec(
        "ellipsis",
        listOf(
            DiqotIconLayer("M11,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            DiqotIconLayer("M18,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            DiqotIconLayer("M4,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
        ),
    ),
    "tasbih" to DiqotIconSpec(
        "tasbih",
        listOf(
            DiqotIconLayer(
                "M8.47 14.6h.01m-2.19-3h.01m-.01-3.7h.01m2.17-3h.01M12 3.75h.01m3.52 1.15h.01m2.17 3h.01m-.01 3.7h.01m-2.19 3h.01",
            ),
            DiqotIconLayer("M10.5,15.75a1.5,1.5 0 1,0 3,0a1.5,1.5 0 1,0 -3,0Z"),
            DiqotIconLayer("M12 17.25v1.25m0 0l-1.5 2.75M12 18.5l1.5 2.75"),
        ),
    ),
    "house-filled" to DiqotIconSpec(
        "house-filled",
        listOf(
            DiqotIconLayer(
                "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
                fill = true,
                strokeWidth = 0.0f,
            ),
            DiqotIconLayer(
                "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
                fill = true,
                strokeWidth = 0.0f,
            ),
        ),
    ),
    "user-filled" to DiqotIconSpec(
        "user-filled",
        listOf(
            DiqotIconLayer(
                "M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2",
                fill = true,
                strokeWidth = 0.0f,
            ),
            DiqotIconLayer(
                "M8,7a4,4 0 1,0 8,0a4,4 0 1,0 -8,0Z",
                fill = true,
                strokeWidth = 0.0f,
            ),
        ),
    ),
    "star-filled" to DiqotIconSpec(
        "star-filled",
        listOf(
            DiqotIconLayer(
                "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.123 2.123 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.123 2.123 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.122 2.122 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.122 2.122 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.122 2.122 0 0 0 1.597-1.16z",
                fill = true,
                strokeWidth = 0.0f,
            ),
        ),
    ),
    "bookmark-filled" to DiqotIconSpec(
        "bookmark-filled",
        listOf(
            DiqotIconLayer(
                "m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z",
                fill = true,
                strokeWidth = 0.0f,
            ),
        ),
    ),
    "library-filled" to DiqotIconSpec(
        "library-filled",
        listOf(
            DiqotIconLayer(
                "m16 6 4 14",
                strokeWidth = 2.6f,
            ),
            DiqotIconLayer(
                "M12 6v14",
                strokeWidth = 2.6f,
            ),
            DiqotIconLayer(
                "M8 8v12",
                strokeWidth = 2.6f,
            ),
            DiqotIconLayer(
                "M4 4v16",
                strokeWidth = 2.6f,
            ),
        ),
    ),
)
