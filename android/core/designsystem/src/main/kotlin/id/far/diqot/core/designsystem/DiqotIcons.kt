package id.far.diqot.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Set ikon diqot yang dipakai seluruh aplikasi.
 *
 * Sumber:
 * - Ikon beranimasi: Moving Icons (jis3r/icons, MIT; path Lucide) — https://www.movingicons.dev
 * - Fallback statis/animasi tambahan: Lucide (ISC) — https://lucide.dev
 * - Tasbih: IconOven "prayer-beads-tasbih" (MIT) via Iconify.
 *
 * Nama `ImageVector` sama dengan nama spesifikasi di [DiqotIconSpecs], sehingga
 * `DiqotAnimatedIcon` bisa memutar animasi yang sesuai. Tidak ada lagi alias ganda
 * (`Home`, `Person`, `ChevronRightBold` dihapus; pakai `HomeOutline`/`HomeFilled`,
 * `PersonOutline`/`PersonFilled`, dan `ChevronRight`).
 */
object DiqotIcons {
    // --- Ikon tab & navigasi utama ---
    val HomeOutline: ImageVector = iconVector("house")
    val HomeFilled: ImageVector = iconVector("house-filled")
    val LibraryOutline: ImageVector = iconVector("library")
    val LibraryFilled: ImageVector = iconVector("library-filled")
    val PersonOutline: ImageVector = iconVector("user")
    val PersonFilled: ImageVector = iconVector("user-filled")
    val Search: ImageVector = iconVector("search")
    val ArrowLeft: ImageVector = iconVector("arrow-left")
    val Close: ImageVector = iconVector("x")
    val More: ImageVector = iconVector("ellipsis")
    val ChevronLeft: ImageVector = iconVector("chevron-left")
    val ChevronRight: ImageVector = iconVector("chevron-right")
    val ChevronUp: ImageVector = iconVector("chevron-up")
    val ChevronDown: ImageVector = iconVector("chevron-down")
    val Plus: ImageVector = iconVector("plus")
    val Check: ImageVector = iconVector("check")
    val Expand: ImageVector = iconVector("expand")
    val Collapse: ImageVector = iconVector("shrink")

    // --- Aksi & konten ---
    val Calendar: ImageVector = iconVector("calendar-days")
    val Compass: ImageVector = iconVector("compass")
    val StarOutline: ImageVector = iconVector("star")
    val StarFilled: ImageVector = iconVector("star-filled")
    val BookmarkOutline: ImageVector = iconVector("bookmark")
    val BookmarkFilled: ImageVector = iconVector("bookmark-filled")
    val Tag: ImageVector = iconVector("tag")
    val Folder: ImageVector = iconVector("folder")
    val Play: ImageVector = iconVector("play")
    val PlayFilled: ImageVector = iconVector("play-filled")
    val Trash: ImageVector = iconVector("trash-2")
    val Book: ImageVector = iconVector("book")
    val BookOpen: ImageVector = iconVector("book-open-text")
    val Clock: ImageVector = iconVector("clock")
    val List: ImageVector = iconVector("list")
    val DragHandle: ImageVector = iconVector("grip-vertical")
    val Info: ImageVector = iconVector("info")
    val Settings: ImageVector = iconVector("settings")
    val Bell: ImageVector = iconVector("bell")
    val Location: ImageVector = iconVector("map-pin")
    val Tune: ImageVector = iconVector("sliders-horizontal")
    val Refresh: ImageVector = iconVector("refresh-cw")
    val History: ImageVector = iconVector("history")
    val Edit: ImageVector = iconVector("pencil")
    val Tasbih: ImageVector = iconVector("tasbih")
    val Undo: ImageVector = iconVector("undo")
    val Music: ImageVector = iconVector("music")
    val Pause: ImageVector = iconVector("pause")
    val PauseFilled: ImageVector = iconVector("pause-filled")
    val SkipBack: ImageVector = iconVector("skip-back")
    val SkipBackFilled: ImageVector = iconVector("skip-back-filled")
    val SkipForward: ImageVector = iconVector("skip-forward")
    val SkipForwardFilled: ImageVector = iconVector("skip-forward-filled")
    val Cast: ImageVector = iconVector("cast")
    val Volume: ImageVector = iconVector("volume-2")
    val Shuffle: ImageVector = iconVector("shuffle")
    val Repeat: ImageVector = iconVector("repeat")
    val Repeat1: ImageVector = iconVector("repeat-1")
    val HeartOutline: ImageVector = iconVector("heart")
    val HeartFilled: ImageVector = iconVector("heart-filled")
    val Share: ImageVector = iconVector("share")

    // --- Ikon waktu sholat untuk hero & jadwal Beranda ---
    val Sun: ImageVector = iconVector("sun")
    val Cloud: ImageVector = iconVector("cloud")
    val CloudSun: ImageVector = iconVector("cloud-sun")
    val Sunset: ImageVector = iconVector("sunset")
    val Moon: ImageVector = iconVector("moon")

    // --- Ikon halaman Pengaturan ---
    val Speed: ImageVector = iconVector("gauge")
    val Globe: ImageVector = iconVector("globe")
    val Database: ImageVector = iconVector("database")
    val Download: ImageVector = iconVector("download")
    val Link: ImageVector = iconVector("link")
    val Clipboard: ImageVector = iconVector("clipboard")
    val Sort: ImageVector = iconVector("sort")
    val Select: ImageVector = iconVector("select")
    val External: ImageVector = iconVector("external")
    val Wifi: ImageVector = iconVector("wifi")
    val Shield: ImageVector = iconVector("shield-check")
}

private fun iconVector(name: String): ImageVector {
    val spec = DiqotIconSpecs.getValue(name)
    val builder = ImageVector.Builder(
        name = spec.name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    spec.layers.forEach { layer ->
        val sw = layer.strokeWidth ?: DIQOT_ICON_DEFAULT_STROKE
        builder.addPath(
            pathData = addPathNodes(layer.pathData),
            fill = if (layer.fill) SolidColor(Color.Black) else null,
            stroke = if (sw > 0f) SolidColor(Color.Black) else null,
            strokeLineWidth = if (sw > 0f) sw else 0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}
