package id.farfajr.core.designsystem

/**
 * Spesifikasi ikon far-fajr. Sumber:
 * - Ikon beranimasi: Moving Icons (jis3r/icons, MIT; berbasis Lucide) — https://www.movingicons.dev
 * - Fallback statis/animasi tambahan: Lucide (ISC) — https://lucide.dev
 * - Tasbih: IconOven "prayer-beads-tasbih" (MIT) via Iconify.
 *
 * Setiap lapisan menyimpan path SVG di viewport 24x24. `fill = true` berarti lapisan diisi
 * warna (bukan stroke); `strokeWidth = 0f` berarti tanpa stroke.
 */
internal const val FARFAJR_ICON_DEFAULT_STROKE = 1.8f

internal data class FarFajrIconLayer(
    val pathData: String,
    val fill: Boolean = false,
    val strokeWidth: Float? = null,
)

internal data class FarFajrIconSpec(
    val name: String,
    val layers: List<FarFajrIconLayer>,
)

internal val FarFajrIconSpecs: Map<String, FarFajrIconSpec> = mapOf(
    "house" to FarFajrIconSpec(
        "house",
        listOf(
            FarFajrIconLayer(
                "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
            ),
            FarFajrIconLayer("M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8"),
        ),
    ),
    "user" to FarFajrIconSpec(
        "user",
        listOf(
            FarFajrIconLayer("M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"),
            FarFajrIconLayer("M8,7a4,4 0 1,0 8,0a4,4 0 1,0 -8,0Z"),
        ),
    ),
    "search" to FarFajrIconSpec(
        "search",
        listOf(
            FarFajrIconLayer("M3,11a8,8 0 1,0 16,0a8,8 0 1,0 -16,0Z"),
            FarFajrIconLayer("m21 21-4.3-4.3"),
        ),
    ),
    "arrow-left" to FarFajrIconSpec(
        "arrow-left",
        listOf(
            FarFajrIconLayer("m12 19-7-7 7-7"),
            FarFajrIconLayer("M10 12H5"),
            FarFajrIconLayer("M19 12H10"),
        ),
    ),
    "calendar-days" to FarFajrIconSpec(
        "calendar-days",
        listOf(
            FarFajrIconLayer("M8 2v4"),
            FarFajrIconLayer("M16 2v4"),
            FarFajrIconLayer("M5,4H19A2,2 0 0 1 21,6V20A2,2 0 0 1 19,22H5A2,2 0 0 1 3,20V6A2,2 0 0 1 5,4Z"),
            FarFajrIconLayer("M3 10h18"),
            FarFajrIconLayer(
                "M7,14a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            FarFajrIconLayer(
                "M11,14a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            FarFajrIconLayer(
                "M15,14a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            FarFajrIconLayer(
                "M7,18a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            FarFajrIconLayer(
                "M11,18a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
            FarFajrIconLayer(
                "M15,18a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z",
                fill = true,
            ),
        ),
    ),
    "compass" to FarFajrIconSpec(
        "compass",
        listOf(
            FarFajrIconLayer("M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"),
            FarFajrIconLayer("M16.24,7.76 L14.12,14.12 L7.76,16.24 L9.88,9.88 L16.24,7.76 Z"),
        ),
    ),
    "x" to FarFajrIconSpec(
        "x",
        listOf(
            FarFajrIconLayer("M18 6 6 18"),
            FarFajrIconLayer("m6 6 12 12"),
        ),
    ),
    "star" to FarFajrIconSpec(
        "star",
        listOf(
            FarFajrIconLayer(
                "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.123 2.123 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.123 2.123 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.122 2.122 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.122 2.122 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.122 2.122 0 0 0 1.597-1.16z",
            ),
        ),
    ),
    "bookmark" to FarFajrIconSpec(
        "bookmark",
        listOf(
            FarFajrIconLayer("m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z"),
        ),
    ),
    "tag" to FarFajrIconSpec(
        "tag",
        listOf(
            FarFajrIconLayer(
                "M12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z",
            ),
            FarFajrIconLayer("M7,7.5a0.5,0.5 0 1,0 1,0a0.5,0.5 0 1,0 -1,0Z"),
        ),
    ),
    "book" to FarFajrIconSpec(
        "book",
        listOf(
            FarFajrIconLayer(
                "M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H19a1 1 0 0 1 1 1v18a1 1 0 0 1-1 1H6.5a1 1 0 0 1 0-5H20",
            ),
        ),
    ),
    "book-open-text" to FarFajrIconSpec(
        "book-open-text",
        listOf(
            FarFajrIconLayer("M12 7v14"),
            FarFajrIconLayer("M16 12h2"),
            FarFajrIconLayer("M16 8h2"),
            FarFajrIconLayer(
                "M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z",
            ),
            FarFajrIconLayer("M6 12h2"),
            FarFajrIconLayer("M6 8h2"),
        ),
    ),
    "clock" to FarFajrIconSpec(
        "clock",
        listOf(
            FarFajrIconLayer("M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"),
            FarFajrIconLayer("M12,6L12,12"),
            FarFajrIconLayer("M12,12L16,14"),
        ),
    ),
    "grip-vertical" to FarFajrIconSpec(
        "grip-vertical",
        listOf(
            FarFajrIconLayer("M8,5a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            FarFajrIconLayer("M14,5a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            FarFajrIconLayer("M8,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            FarFajrIconLayer("M14,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            FarFajrIconLayer("M8,19a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            FarFajrIconLayer("M14,19a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
        ),
    ),
    "settings" to FarFajrIconSpec(
        "settings",
        listOf(
            FarFajrIconLayer(
                "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z",
            ),
            FarFajrIconLayer("M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
        ),
    ),
    "bell" to FarFajrIconSpec(
        "bell",
        listOf(
            FarFajrIconLayer(
                "M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326",
            ),
            FarFajrIconLayer("M10.268 21a2 2 0 0 0 3.464 0"),
        ),
    ),
    "sliders-horizontal" to FarFajrIconSpec(
        "sliders-horizontal",
        listOf(
            FarFajrIconLayer("M21,4L14,4"),
            FarFajrIconLayer("M10,4L3,4"),
            FarFajrIconLayer("M14,2L14,6"),
            FarFajrIconLayer("M21,12L12,12"),
            FarFajrIconLayer("M8,12L3,12"),
            FarFajrIconLayer("M8,10L8,14"),
            FarFajrIconLayer("M3,20L12,20"),
            FarFajrIconLayer("M16,20L21,20"),
            FarFajrIconLayer("M16,18L16,22"),
        ),
    ),
    "refresh-cw" to FarFajrIconSpec(
        "refresh-cw",
        listOf(
            FarFajrIconLayer("M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8"),
            FarFajrIconLayer("M21 3v5h-5"),
            FarFajrIconLayer("M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16"),
            FarFajrIconLayer("M8 16H3v5"),
        ),
    ),
    "history" to FarFajrIconSpec(
        "history",
        listOf(
            FarFajrIconLayer("M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"),
            FarFajrIconLayer("M3 3v5h5"),
            FarFajrIconLayer("M12,12L12,7"),
            FarFajrIconLayer("M12,12L16,14"),
        ),
    ),
    "pencil" to FarFajrIconSpec(
        "pencil",
        listOf(
            FarFajrIconLayer(
                "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z",
            ),
            FarFajrIconLayer("m15 5 4 4"),
        ),
    ),
    "sun" to FarFajrIconSpec(
        "sun",
        listOf(
            FarFajrIconLayer("M8,12a4,4 0 1,0 8,0a4,4 0 1,0 -8,0Z"),
            FarFajrIconLayer("M12 2v2"),
            FarFajrIconLayer("m19.07 4.93-1.41 1.41"),
            FarFajrIconLayer("M20 12h2"),
            FarFajrIconLayer("m17.66 17.66 1.41 1.41"),
            FarFajrIconLayer("M12 20v2"),
            FarFajrIconLayer("m6.34 17.66-1.41 1.41"),
            FarFajrIconLayer("M2 12h2"),
            FarFajrIconLayer("m4.93 4.93 1.41 1.41"),
        ),
    ),
    "gauge" to FarFajrIconSpec(
        "gauge",
        listOf(
            FarFajrIconLayer("m12 14 4-4"),
            FarFajrIconLayer("M3.34 19a10 10 0 1 1 17.32 0"),
        ),
    ),
    "download" to FarFajrIconSpec(
        "download",
        listOf(
            FarFajrIconLayer("M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"),
            FarFajrIconLayer("M7,10 L12,15 L17,10"),
            FarFajrIconLayer("M12,15L12,3"),
        ),
    ),
    "expand" to FarFajrIconSpec(
        "expand",
        listOf(
            FarFajrIconLayer("m21 21-6-6m6 6v-4.8m0 4.8h-4.8"),
            FarFajrIconLayer("M3 16.2V21m0 0h4.8M3 21l6-6"),
            FarFajrIconLayer("M21 7.8V3m0 0h-4.8M21 3l-6 6"),
            FarFajrIconLayer("M3 7.8V3m0 0h4.8M3 3l6 6"),
        ),
    ),
    "shrink" to FarFajrIconSpec(
        "shrink",
        listOf(
            FarFajrIconLayer("m15 15 6 6m-6-6v4.8m0-4.8h4.8"),
            FarFajrIconLayer("M9 19.8V15m0 0H4.2M9 15l-6 6"),
            FarFajrIconLayer("M15 4.2V9m0 0h4.8M15 9l6-6"),
            FarFajrIconLayer("M9 4.2V9m0 0H4.2M9 9 3 3"),
        ),
    ),
    "chevron-left" to FarFajrIconSpec(
        "chevron-left",
        listOf(
            FarFajrIconLayer("m15 18-6-6 6-6"),
        ),
    ),
    "chevron-right" to FarFajrIconSpec(
        "chevron-right",
        listOf(
            FarFajrIconLayer("m9 18 6-6-6-6"),
        ),
    ),
    "chevron-up" to FarFajrIconSpec(
        "chevron-up",
        listOf(
            FarFajrIconLayer("m18 15-6-6-6 6"),
        ),
    ),
    "chevron-down" to FarFajrIconSpec(
        "chevron-down",
        listOf(
            FarFajrIconLayer("m6 9 6 6 6-6"),
        ),
    ),
    "plus" to FarFajrIconSpec(
        "plus",
        listOf(
            FarFajrIconLayer("M5 12h14"),
            FarFajrIconLayer("M12 5v14"),
        ),
    ),
    "check" to FarFajrIconSpec(
        "check",
        listOf(
            FarFajrIconLayer("M4 12l5 5L20 6"),
        ),
    ),
    "trash-2" to FarFajrIconSpec(
        "trash-2",
        listOf(
            FarFajrIconLayer("M3 6h18"),
            FarFajrIconLayer("M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"),
            FarFajrIconLayer("M19 8v12c0 1-1 2-2 2H7c-1 0-2-1-2-2V8"),
            FarFajrIconLayer("M10,12L10,17"),
            FarFajrIconLayer("M14,12L14,17"),
        ),
    ),
    "play" to FarFajrIconSpec(
        "play",
        listOf(
            FarFajrIconLayer("M6,3 L20,12 L6,21 L6,3 Z"),
        ),
    ),
    "undo" to FarFajrIconSpec(
        "undo",
        listOf(
            FarFajrIconLayer("M3 7v6h6"),
            FarFajrIconLayer("M21 17a9 9 0 0 0-9-9 9 9 0 0 0-6 2.3L3 13"),
        ),
    ),
    "shield-check" to FarFajrIconSpec(
        "shield-check",
        listOf(
            FarFajrIconLayer(
                "M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z",
            ),
            FarFajrIconLayer("m9 12 2 2 4-4"),
        ),
    ),
    "library" to FarFajrIconSpec(
        "library",
        listOf(
            FarFajrIconLayer("m16 6 4 14"),
            FarFajrIconLayer("M12 6v14"),
            FarFajrIconLayer("M8 8v12"),
            FarFajrIconLayer("M4 4v16"),
        ),
    ),
    "folder" to FarFajrIconSpec(
        "folder",
        listOf(
            FarFajrIconLayer(
                "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z",
            ),
        ),
    ),
    "list" to FarFajrIconSpec(
        "list",
        listOf(
            FarFajrIconLayer("M3 5h.01"),
            FarFajrIconLayer("M3 12h.01"),
            FarFajrIconLayer("M3 19h.01"),
            FarFajrIconLayer("M8 5h13"),
            FarFajrIconLayer("M8 12h13"),
            FarFajrIconLayer("M8 19h13"),
        ),
    ),
    "info" to FarFajrIconSpec(
        "info",
        listOf(
            FarFajrIconLayer("M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"),
            FarFajrIconLayer("M12 16v-4"),
            FarFajrIconLayer("M12 8h.01"),
        ),
    ),
    "cloud" to FarFajrIconSpec(
        "cloud",
        listOf(
            FarFajrIconLayer("M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9"),
        ),
    ),
    "cloud-sun" to FarFajrIconSpec(
        "cloud-sun",
        listOf(
            FarFajrIconLayer("M12 2v2"),
            FarFajrIconLayer("m4.93 4.93 1.41 1.41"),
            FarFajrIconLayer("M20 12h2"),
            FarFajrIconLayer("m19.07 4.93-1.41 1.41"),
            FarFajrIconLayer("M15.947 12.65a4 4 0 0 0-5.925-4.128"),
            FarFajrIconLayer("M13 22H7a5 5 0 1 1 4.9-6H13a3 3 0 0 1 0 6"),
        ),
    ),
    "sunset" to FarFajrIconSpec(
        "sunset",
        listOf(
            FarFajrIconLayer("M12 9V3"),
            FarFajrIconLayer("m15 6-3 3-3-3"),
            FarFajrIconLayer("M16 17a4 4 0 0 0-8 0"),
            FarFajrIconLayer("m19.07 9.93-1.41 1.41"),
            FarFajrIconLayer("M2 17h2"),
            FarFajrIconLayer("M20 17h2"),
            FarFajrIconLayer("M22 21H2"),
            FarFajrIconLayer("m4.93 9.93 1.41 1.41"),
        ),
    ),
    "moon" to FarFajrIconSpec(
        "moon",
        listOf(
            FarFajrIconLayer(
                "M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401",
            ),
        ),
    ),
    "globe" to FarFajrIconSpec(
        "globe",
        listOf(
            FarFajrIconLayer("M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"),
            FarFajrIconLayer("M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20"),
            FarFajrIconLayer("M2 12h20"),
        ),
    ),
    "database" to FarFajrIconSpec(
        "database",
        listOf(
            FarFajrIconLayer("M3,5a9,3 0 1,0 18,0a9,3 0 1,0 -18,0Z"),
            FarFajrIconLayer("M3 5v14a9 3 0 0 0 18 0V5"),
            FarFajrIconLayer("M3 12a9 3 0 0 0 18 0"),
        ),
    ),
    "map-pin" to FarFajrIconSpec(
        "map-pin",
        listOf(
            FarFajrIconLayer(
                "M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0",
            ),
            FarFajrIconLayer("M9,10a3,3 0 1,0 6,0a3,3 0 1,0 -6,0Z"),
        ),
    ),
    "ellipsis" to FarFajrIconSpec(
        "ellipsis",
        listOf(
            FarFajrIconLayer("M11,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            FarFajrIconLayer("M18,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            FarFajrIconLayer("M4,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
        ),
    ),
    "tasbih" to FarFajrIconSpec(
        "tasbih",
        listOf(
            FarFajrIconLayer(
                "M8.47 14.6h.01m-2.19-3h.01m-.01-3.7h.01m2.17-3h.01M12 3.75h.01m3.52 1.15h.01m2.17 3h.01m-.01 3.7h.01m-2.19 3h.01",
            ),
            FarFajrIconLayer("M10.5,15.75a1.5,1.5 0 1,0 3,0a1.5,1.5 0 1,0 -3,0Z"),
            FarFajrIconLayer("M12 17.25v1.25m0 0l-1.5 2.75M12 18.5l1.5 2.75"),
        ),
    ),
    "house-filled" to FarFajrIconSpec(
        "house-filled",
        listOf(
            FarFajrIconLayer(
                "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
                fill = true,
                strokeWidth = 0.0f,
            ),
            FarFajrIconLayer(
                "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
                fill = true,
                strokeWidth = 0.0f,
            ),
        ),
    ),
    "user-filled" to FarFajrIconSpec(
        "user-filled",
        listOf(
            FarFajrIconLayer(
                "M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2",
                fill = true,
                strokeWidth = 0.0f,
            ),
            FarFajrIconLayer(
                "M8,7a4,4 0 1,0 8,0a4,4 0 1,0 -8,0Z",
                fill = true,
                strokeWidth = 0.0f,
            ),
        ),
    ),
    "star-filled" to FarFajrIconSpec(
        "star-filled",
        listOf(
            FarFajrIconLayer(
                "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.123 2.123 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.123 2.123 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.122 2.122 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.122 2.122 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.122 2.122 0 0 0 1.597-1.16z",
                fill = true,
                strokeWidth = 0.0f,
            ),
        ),
    ),
    "bookmark-filled" to FarFajrIconSpec(
        "bookmark-filled",
        listOf(
            FarFajrIconLayer(
                "m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z",
                fill = true,
                strokeWidth = 0.0f,
            ),
        ),
    ),
    "library-filled" to FarFajrIconSpec(
        "library-filled",
        listOf(
            FarFajrIconLayer(
                "m16 6 4 14",
                strokeWidth = 2.6f,
            ),
            FarFajrIconLayer(
                "M12 6v14",
                strokeWidth = 2.6f,
            ),
            FarFajrIconLayer(
                "M8 8v12",
                strokeWidth = 2.6f,
            ),
            FarFajrIconLayer(
                "M4 4v16",
                strokeWidth = 2.6f,
            ),
        ),
    ),
)
