package id.far.diqot.core.designsystem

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
object DiqotShapes {
    val Xs: RoundedRectangularShape = RoundedRectangle(DiqotRadius.Xs)
    val Sm: RoundedRectangularShape = RoundedRectangle(DiqotRadius.Sm)
    val Md: RoundedRectangularShape = RoundedRectangle(DiqotRadius.Md)
    val Lg: RoundedRectangularShape = RoundedRectangle(DiqotRadius.Lg)
    val Xl: RoundedRectangularShape = RoundedRectangle(DiqotRadius.Xl)
    val Card: RoundedRectangularShape = RoundedRectangle(DiqotRadius.Card)
    val Dialog: RoundedRectangularShape = RoundedRectangle(DiqotRadius.Dialog)

    /** Sheet bawah: hanya sudut atas yang membulat. */
    val Sheet: RoundedRectangularShape = UnevenRoundedRectangle(
        topStart = DiqotRadius.Sheet,
        topEnd = DiqotRadius.Sheet,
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
