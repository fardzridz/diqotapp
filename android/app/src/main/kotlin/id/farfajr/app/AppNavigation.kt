package id.farfajr.app

import androidx.compose.ui.graphics.vector.ImageVector
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.feature.sholawat.MajelisSession

internal enum class AppTab(
    val label: String,
    val iconOutline: ImageVector,
    val iconFilled: ImageVector,
) {
    Beranda("Beranda", FarFajrIcons.HomeOutline, FarFajrIcons.HomeFilled),
    Sholawat("Sholawat", FarFajrIcons.LibraryOutline, FarFajrIcons.LibraryFilled),
    Saya("Saya", FarFajrIcons.PersonOutline, FarFajrIcons.PersonFilled),
}

internal sealed interface AppOverlay {
    data object Settings : AppOverlay
    data object Calendar : AppOverlay
    data object Qibla : AppOverlay
    data object MajelisList : AppOverlay
    data class MajelisEditor(val listId: String?) : AppOverlay
    data class Reader(val readingId: String, val majelis: MajelisSession?) : AppOverlay
}
