package id.farfajr.core.designsystem

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangularShape
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.UnevenRoundedRectangle

/**
 * Bentuk sudut halus (continuous curvature / squircle G2) dari Kyant0/Shapes
 * (Apache-2.0, di-vendor di paket `com.kyant.shapes`). Semua kartu, tombol, pil,
 * sheet, dialog, dan potongan kecil di aplikasi memakai bentuk ini agar sudutnya
 * terasa lebih halus dibanding `RoundedCornerShape` melingkar biasa.
 */
object FarFajrShapes {
    val Xs: RoundedRectangularShape = RoundedRectangle(FarFajrRadius.Xs)
    val Sm: RoundedRectangularShape = RoundedRectangle(FarFajrRadius.Sm)
    val Md: RoundedRectangularShape = RoundedRectangle(FarFajrRadius.Md)
    val Lg: RoundedRectangularShape = RoundedRectangle(FarFajrRadius.Lg)
    val Xl: RoundedRectangularShape = RoundedRectangle(FarFajrRadius.Xl)
    val Card: RoundedRectangularShape = RoundedRectangle(FarFajrRadius.Card)
    val Dialog: RoundedRectangularShape = RoundedRectangle(FarFajrRadius.Dialog)

    /** Sheet bawah: hanya sudut atas yang membulat. */
    val Sheet: RoundedRectangularShape = UnevenRoundedRectangle(
        topStart = FarFajrRadius.Sheet,
        topEnd = FarFajrRadius.Sheet,
        bottomEnd = 0.dp,
        bottomStart = 0.dp,
    )

    /** Pil & lingkaran penuh: `Capsule()` Kyant0/Shapes. */
    val Pill: RoundedRectangularShape = Capsule()
    val Circle: RoundedRectangularShape = Capsule()

    fun rounded(radius: Dp): RoundedRectangularShape = RoundedRectangle(radius)

    fun rounded(
        topStart: Dp = 0.dp,
        topEnd: Dp = 0.dp,
        bottomEnd: Dp = 0.dp,
        bottomStart: Dp = 0.dp,
    ): RoundedRectangularShape = UnevenRoundedRectangle(
        topStart = topStart,
        topEnd = topEnd,
        bottomEnd = bottomEnd,
        bottomStart = bottomStart,
    )
}
