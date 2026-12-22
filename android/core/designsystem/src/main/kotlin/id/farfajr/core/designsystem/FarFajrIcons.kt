package id.farfajr.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Set ikon far-fajr. Ikon tab (Home/Library/Person/Search) memakai path persis
 * dari `pb0.z0(int, boolean)` Auvalys: outline stroke 1.45/1.4 saat tidak aktif,
 * filled saat aktif. Ikon lain memakai stroke 1.6 rounded.
 */
object FarFajrIcons {
    // --- Ikon tab Auvalys (pb0.z0) ---
    val HomeOutline: ImageVector = mixedIcon(
        "HomeOutline",
        IconPath("M3.75 10.5L12 3.75L20.25 10.5V18.75a2.25 2.25 0 0 1-2.25 2.25H14.5V16.25a2.5 2.5 0 0 0-5 0V21H6a2.25 2.25 0 0 1-2.25-2.25Z", strokeWidth = 1.45f),
    )
    val HomeFilled: ImageVector = mixedIcon(
        "HomeFilled",
        IconPath("M3.75 10.5L12 3.75L20.25 10.5V18.75a2.25 2.25 0 0 1-2.25 2.25H14.5V16.25a2.5 2.5 0 0 0-5 0V21H6a2.25 2.25 0 0 1-2.25-2.25Z", filled = true, strokeWidth = 1.45f),
    )
    val LibraryOutline: ImageVector = mixedIcon(
        "LibraryOutline",
        IconPath("M4.75 17.75a3.25 2.6 0 1 0 6.5 0a3.25 2.6 0 1 0 -6.5 0Z", strokeWidth = 1.4f),
        IconPath("M11.25 17.75V3.25c.6 2.4 2.3 3.6 4.3 4.6c1.9 1 3.1 2.6 2.2 5.4", strokeWidth = 1.6f),
    )
    val LibraryFilled: ImageVector = mixedIcon(
        "LibraryFilled",
        IconPath("M4.75 17.75a3.25 2.6 0 1 0 6.5 0a3.25 2.6 0 1 0 -6.5 0Z", filled = true, strokeWidth = 1.4f),
        IconPath("M11.25 17.75V3.25c.6 2.4 2.3 3.6 4.3 4.6c1.9 1 3.1 2.6 2.2 5.4", strokeWidth = 1.6f),
    )
    val PersonOutline: ImageVector = mixedIcon(
        "PersonOutline",
        IconPath("M8.25 7.25a3.75 3.75 0 1 0 7.5 0a3.75 3.75 0 1 0 -7.5 0Z", strokeWidth = 1.45f),
        IconPath("M4.5 20.25c0-3.9 3.3-6.5 7.5-6.5s7.5 2.6 7.5 6.5a.75.75 0 0 1-.75.75H5.25a.75.75 0 0 1-.75-.75Z", strokeWidth = 1.45f),
    )
    val PersonFilled: ImageVector = mixedIcon(
        "PersonFilled",
        IconPath("M8.25 7.25a3.75 3.75 0 1 0 7.5 0a3.75 3.75 0 1 0 -7.5 0Z", filled = true, strokeWidth = 1.45f),
        IconPath("M4.5 20.25c0-3.9 3.3-6.5 7.5-6.5s7.5 2.6 7.5 6.5a.75.75 0 0 1-.75.75H5.25a.75.75 0 0 1-.75-.75Z", filled = true, strokeWidth = 1.45f),
    )
    val Search: ImageVector = mixedIcon(
        "Search",
        IconPath("M3.75 10.75a7 7 0 1 0 14 0a7 7 0 1 0 -14 0Z", strokeWidth = 1.6f),
        IconPath("M15.9 15.9L20.5 20.5", strokeWidth = 1.6f),
    )

    val ArrowLeft: ImageVector = lineIcon("ArrowLeft", "M19,12 H5", "M11,6 L5,12 L11,18")
    val Calendar: ImageVector = lineIcon(
        "Calendar",
        "M5.5,5.5 H18.5 A1,1 0 0,1 19.5,6.5 V18.5 A1,1 0 0,1 18.5,19.5 H5.5 A1,1 0 0,1 4.5,18.5 V6.5 A1,1 0 0,1 5.5,5.5 Z",
        "M4.5,10 H19.5",
        "M8.5,3.5 V7",
        "M15.5,3.5 V7",
    )
    val Compass: ImageVector = lineIcon(
        "Compass",
        "M12,3.5 A8.5,8.5 0 1,0 12,20.5 A8.5,8.5 0 1,0 12,3.5",
        "M15.5,8.5 L13.4,13.4 L8.5,15.5 L10.6,10.6 Z",
    )
    val Close: ImageVector = lineIcon("Close", "M6,6 L18,18", "M18,6 L6,18")
    val StarOutline: ImageVector = lineIcon(
        "StarOutline",
        "M12,3.6 L14.6,8.9 L20.5,9.7 L16.2,13.8 L17.2,19.7 L12,16.9 L6.8,19.7 L7.8,13.8 L3.5,9.7 L9.4,8.9 Z",
    )
    val StarFilled: ImageVector = filledIcon(
        "StarFilled",
        "M12,3.6 L14.6,8.9 L20.5,9.7 L16.2,13.8 L17.2,19.7 L12,16.9 L6.8,19.7 L7.8,13.8 L3.5,9.7 L9.4,8.9 Z",
    )
    val BookmarkOutline: ImageVector = lineIcon("BookmarkOutline", "M7,4.5 H17 V20 L12,16.2 L7,20 Z")
    val BookmarkFilled: ImageVector = filledIcon("BookmarkFilled", "M7,4.5 H17 V20 L12,16.2 L7,20 Z")
    val Tag: ImageVector = lineIcon(
        "Tag",
        "M4.5,6 H11.6 L19.5,12 L12.4,18 H4.5 Z",
        "M8.2,9.6 A1,1 0 1,0 10.2,9.6 A1,1 0 1,0 8.2,9.6",
    )
    val Folder: ImageVector = lineIcon(
        "Folder",
        "M3.5,7.2 C3.5,6.4 4.1,5.8 4.9,5.8 H9.2 L11.2,7.9 H19.1 C19.9,7.9 20.5,8.5 20.5,9.3 V17 C20.5,17.8 19.9,18.4 19.1,18.4 H4.9 C4.1,18.4 3.5,17.8 3.5,17 Z",
    )
    val More: ImageVector = filledIcon(
        "More",
        "M6,10.5 A1.5,1.5 0 1,0 6,13.5 A1.5,1.5 0 1,0 6,10.5 Z",
        "M12,10.5 A1.5,1.5 0 1,0 12,13.5 A1.5,1.5 0 1,0 12,10.5 Z",
        "M18,10.5 A1.5,1.5 0 1,0 18,13.5 A1.5,1.5 0 1,0 18,10.5 Z",
    )
    val Play: ImageVector = filledIcon("Play", "M8,5.2 L19,12 L8,18.8 Z")
    val Expand: ImageVector = lineIcon("Expand", "M9,4 H4 V9", "M15,4 H20 V9", "M9,20 H4 V15", "M15,20 H20 V15")
    val Collapse: ImageVector = lineIcon("Collapse", "M4,9 H9 V4", "M20,9 H15 V4", "M4,15 H9 V20", "M20,15 H15 V20")
    val ChevronLeft: ImageVector = lineIcon("ChevronLeft", "M14.5,6 L8.5,12 L14.5,18")
    val ChevronRight: ImageVector = lineIcon("ChevronRight", "M9.5,6 L15.5,12 L9.5,18")
    val ChevronRightBold: ImageVector = mixedIcon(
        "ChevronRightBold",
        IconPath("M9.5,6 L15.5,12 L9.5,18", strokeWidth = 2.15f),
    )
    val ChevronUp: ImageVector = lineIcon("ChevronUp", "M6,14.5 L12,8.5 L18,14.5")
    val ChevronDown: ImageVector = lineIcon("ChevronDown", "M6,9.5 L12,15.5 L18,9.5")
    val Plus: ImageVector = lineIcon("Plus", "M12,5 V19", "M5,12 H19")
    val Check: ImageVector = lineIcon("Check", "M5,12.5 L10,17.5 L19,7.5")
    val Trash: ImageVector = lineIcon(
        "Trash",
        "M5,7 H19",
        "M9,7 V4.8 H15 V7",
        "M7,7 L8,20 H16 L17,7",
        "M10.2,11 V16.5",
        "M13.8,11 V16.5",
    )
    val Book: ImageVector = lineIcon(
        "Book",
        "M5,5.2 C5,4.3 5.8,3.6 6.7,3.6 H19 V18.3 H6.7 C5.8,18.3 5,19 5,19.9 Z",
        "M5,19.9 C5,19 5.8,18.3 6.7,18.3 H19",
        "M9,7.8 H15.5",
    )
    val BookOpen: ImageVector = lineIcon(
        "BookOpen",
        "M12,6.4 C10.3,5.1 8,4.8 4.8,5.2 V18.6 C8,18.2 10.3,18.5 12,19.8 C13.7,18.5 16,18.2 19.2,18.6 V5.2 C16,4.8 13.7,5.1 12,6.4 Z",
        "M12,6.4 V19.8",
    )
    val Clock: ImageVector = lineIcon(
        "Clock",
        "M12,3.5 A8.5,8.5 0 1,0 12,20.5 A8.5,8.5 0 1,0 12,3.5",
        "M12,7.5 V12 L15.5,14",
    )
    val List: ImageVector = lineIcon("List", "M5,7 H19", "M5,12 H19", "M5,17 H14")
    val DragHandle: ImageVector = filledIcon(
        "DragHandle",
        "M7.5,6 a1.5,1.5 0 1,0 3,0 a1.5,1.5 0 1,0 -3,0 Z",
        "M13.5,6 a1.5,1.5 0 1,0 3,0 a1.5,1.5 0 1,0 -3,0 Z",
        "M7.5,12 a1.5,1.5 0 1,0 3,0 a1.5,1.5 0 1,0 -3,0 Z",
        "M13.5,12 a1.5,1.5 0 1,0 3,0 a1.5,1.5 0 1,0 -3,0 Z",
        "M7.5,18 a1.5,1.5 0 1,0 3,0 a1.5,1.5 0 1,0 -3,0 Z",
        "M13.5,18 a1.5,1.5 0 1,0 3,0 a1.5,1.5 0 1,0 -3,0 Z",
    )
    val Info: ImageVector = lineIcon(
        "Info",
        "M12,3.5 A8.5,8.5 0 1,0 12,20.5 A8.5,8.5 0 1,0 12,3.5",
        "M12,11 V16.5",
        "M12,7.4 V7.6",
    )
    val Home: ImageVector = HomeOutline
    val Person: ImageVector = PersonOutline
    val Settings: ImageVector = lineIcon(
        "Settings",
        "M12,3 V5 M12,19 V21 M3,12 H5 M19,12 H21",
        "M5.6,5.6 L7,7 M17,17 L18.4,18.4 M18.4,5.6 L17,7 M7,17 L5.6,18.4",
        "M12,5.5 A6.5,6.5 0 1,0 12,18.5 A6.5,6.5 0 1,0 12,5.5",
        "M12,8.4 A3.6,3.6 0 1,0 12,15.6 A3.6,3.6 0 1,0 12,8.4",
    )
    val Bell: ImageVector = lineIcon(
        "Bell",
        "M6,17 V11 A6,6 0 0,1 18,11 V17 L20,19 H4 Z",
        "M10,21 A2,2 0 0,0 14,21",
    )
    val Location: ImageVector = lineIcon(
        "Location",
        "M12,21 C12,21 5,14.8 5,9.5 A7,7 0 1,1 19,9.5 C19,14.8 12,21 12,21 Z",
        "M12,7 A2.5,2.5 0 1,0 12,12 A2.5,2.5 0 1,0 12,7",
    )
    val Tune: ImageVector = lineIcon(
        "Tune",
        "M4,7 H9 M13,7 H20 M4,12 H15 M19,12 H20 M4,17 H7 M11,17 H20",
        "M11,5.4 A1.6,1.6 0 1,0 11,8.6 A1.6,1.6 0 1,0 11,5.4",
        "M17,10.4 A1.6,1.6 0 1,0 17,13.6 A1.6,1.6 0 1,0 17,10.4",
        "M9,15.4 A1.6,1.6 0 1,0 9,18.6 A1.6,1.6 0 1,0 9,15.4",
    )
    val Refresh: ImageVector = lineIcon(
        "Refresh",
        "M20,12 A8,8 0 1,1 17.6,6.2",
        "M17.6,3 V6.4 H14.2",
    )
    val History: ImageVector = lineIcon(
        "History",
        "M4.5,12 A7.5,7.5 0 1,0 7,6.6",
        "M4.5,4 V7.5 H8",
        "M12,8 V12.2 L15,14",
    )
    val Edit: ImageVector = lineIcon(
        "Edit",
        "M5,19 L8.6,18.2 L19,7.8 L16.2,5 L5.8,15.4 Z",
        "M14.2,7 L17,9.8",
    )
    val Tasbih: ImageVector = lineIcon(
        "Tasbih",
        "M12,4.6 A7.4,7.4 0 1,0 12,19.4 A7.4,7.4 0 1,0 12,4.6",
        "M12,2.2 A1.3,1.3 0 1,0 12,4.8 A1.3,1.3 0 1,0 12,2.2",
        "M18.9,8.1 A1.1,1.1 0 1,0 18.9,10.3 A1.1,1.1 0 1,0 18.9,8.1",
        "M5.1,8.1 A1.1,1.1 0 1,0 5.1,10.3 A1.1,1.1 0 1,0 5.1,8.1",
        "M12,19.4 V21.6",
    )
    val Undo: ImageVector = lineIcon(
        "Undo",
        "M8.5,5 L4,9.5 L8.5,14",
        "M4,9.5 H14.5 A5,5 0 0,1 14.5,19.5 H10",
    )

    // --- Ikon waktu sholat untuk hero & jadwal Beranda ---
    val Sun: ImageVector = lineIcon(
        "Sun",
        "M12,8 A4,4 0 1,0 12,16 A4,4 0 1,0 12,8",
        "M12,2.8 V5.2",
        "M12,18.8 V21.2",
        "M2.8,12 H5.2",
        "M18.8,12 H21.2",
        "M5.5,5.5 L7.2,7.2",
        "M16.8,16.8 L18.5,18.5",
        "M18.5,5.5 L16.8,7.2",
        "M7.2,16.8 L5.5,18.5",
    )
    val Cloud: ImageVector = lineIcon(
        "Cloud",
        "M4.8,18.5 H17.5 A4,4 0 0,0 18.5,10.7 A5.4,5.4 0 0,0 8.1,8.8 A5.2,5.2 0 0,0 4.8,18.5 Z",
    )
    val CloudSun: ImageVector = lineIcon(
        "CloudSun",
        "M16.2,5.2 A2.4,2.4 0 1,0 16.2,10 A2.4,2.4 0 1,0 16.2,5.2",
        "M16.2,2.4 V3.6",
        "M21,7.6 H19.8",
        "M20.4,4 L19.5,4.9",
        "M5.5,18.5 H14 A3.2,3.2 0 0,0 14.8,12.2 A4.4,4.4 0 0,0 7.8,11.2 A4,4 0 0,0 5.5,18.5 Z",
    )
    val Sunset: ImageVector = lineIcon(
        "Sunset",
        "M4,18.5 H20",
        "M7.5,18.5 A4.5,4.5 0 0,1 16.5,18.5",
        "M12,6.5 V10",
        "M5.8,11.2 L7.8,13",
        "M18.2,11.2 L16.2,13",
    )
    val Moon: ImageVector = lineIcon(
        "Moon",
        "M20.3,13.4 A8.4,8.4 0 1,1 10.6,3.7 A7.2,7.2 0 0,0 20.3,13.4 Z",
    )

    // --- Ikon halaman Pengaturan ---
    val Speed: ImageVector = lineIcon(
        "Speed",
        "M4.5,16.5 A7.5,7.5 0 0,1 19.5,16.5",
        "M12,16.5 L16,11.5",
        "M12,15 A1.5,1.5 0 1,0 12,18 A1.5,1.5 0 1,0 12,15",
    )
    val Globe: ImageVector = lineIcon(
        "Globe",
        "M12,3.5 A8.5,8.5 0 1,0 12,20.5 A8.5,8.5 0 1,0 12,3.5",
        "M3.8,12 H20.2",
        "M12,3.5 C8.5,7 8.5,17 12,20.5 C15.5,17 15.5,7 12,3.5",
    )
    val Database: ImageVector = lineIcon(
        "Database",
        "M5,6.5 A7,2.8 0 1,0 19,6.5 A7,2.8 0 1,0 5,6.5",
        "M5,6.5 V17.5 C5,19 8.1,20.5 12,20.5 C15.9,20.5 19,19 19,17.5 V6.5",
        "M5,12 C5,13.5 8.1,15 12,15 C15.9,15 19,13.5 19,12",
    )
    val Download: ImageVector = lineIcon(
        "Download",
        "M12,4 V15",
        "M7.5,10.5 L12,15 L16.5,10.5",
        "M5,19.5 H19",
    )
    val Shield: ImageVector = lineIcon(
        "Shield",
        "M12,3.5 L19,6 V12 C19,16.2 15.9,19.4 12,20.5 C8.1,19.4 5,16.2 5,12 V6 Z",
        "M9,12 L11.3,14.3 L15.2,10.2",
    )
}

private data class IconPath(
    val data: String,
    val filled: Boolean = false,
    val strokeWidth: Float = 1.6f,
)

private fun mixedIcon(name: String, vararg paths: IconPath): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    paths.forEach { path ->
        builder.addPath(
            pathData = addPathNodes(path.data),
            fill = if (path.filled) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = path.strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}

private fun lineIcon(name: String, vararg paths: String): ImageVector {
    return mixedIcon(name, *paths.map { IconPath(it, filled = false, strokeWidth = 1.6f) }.toTypedArray())
}

private fun filledIcon(name: String, vararg paths: String): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    paths.forEach { pathData ->
        builder.addPath(
            pathData = addPathNodes(pathData),
            fill = SolidColor(Color.Black),
            stroke = null,
        )
    }
    return builder.build()
}
