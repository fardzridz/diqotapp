package id.far.diqot.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme

/** Tinggi area sapuan gradien jade dari tepi atas layar (45% tinggi layar). */
internal const val JADE_TOP_GRADIENT_FRACTION = 0.45f

/**
 * Sapuan gradien jade terang di 45% teratas layar (pudar ke transparan di bawahnya).
 * Dipakai halaman tab & Pengaturan agar latar terasa bernuansa jade tanpa mengganggu keterbacaan.
 */
@Composable
fun DiqotJadeTopGradient(modifier: Modifier = Modifier) {
    val colors = DiqotTheme.colors
    val jade = if (colors.isDark) colors.primary else Color(0xFF3C947C)
    val startAlpha = if (colors.isDark) 0.46f else 0.46f
    val midAlpha = if (colors.isDark) 0.24f else 0.20f
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to jade.copy(alpha = startAlpha),
                0.55f to jade.copy(alpha = midAlpha),
                1f to jade.copy(alpha = 0f),
            ),
        )
    }
}

/**
 * Kerangka standar halaman diqot: latar kanvas, inset status bar, top bar opsional,
 * margin layar 16 dp, jarak antar seksi 16 dp, dan inset bawah yang konsisten.
 * Varian scroll untuk halaman `Column`; [DiqotLazyScaffold] untuk daftar `LazyColumn`.
 *
 * @param bottomInset ruang bawah tambahan; layar tab memakai `DiqotSpacing.BottomNavSpace`.
 * @param topPadding jarak konten pertama dari top bar / status bar.
 * @param jadeTopGradient tampilkan sapuan gradien jade halus di 30% atas layar.
 */
@Composable
fun DiqotScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomInset: Dp = DiqotSpacing.Xxl,
    horizontalPadding: Dp = DiqotSpacing.ScreenMargin,
    topPadding: Dp = DiqotSpacing.Md,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(DiqotSpacing.Lg),
    jadeTopGradient: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DiqotTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        if (jadeTopGradient) {
            DiqotJadeTopGradient(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(JADE_TOP_GRADIENT_FRACTION)
                    .align(Alignment.TopCenter),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            topBar?.invoke()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = horizontalPadding)
                    .padding(top = topPadding, bottom = bottomInset),
                verticalArrangement = verticalArrangement,
                content = content,
            )
        }
    }
}

/**
 * Kerangka standar halaman berdaftar (`LazyColumn`), dengan aturan latar/inset/padding yang sama
 * seperti [DiqotScaffold].
 *
 * @param bottomBar slot bar bawah tetap (mis. tombol simpan/mulai); bila diisi, inset navigation bar
 * dipindahkan ke bar bawah sehingga daftar bisa digulir tepat di atasnya.
 * @param applyNavigationBarInset `false` untuk layar tab yang sudah memakai `BottomNavSpace`.
 * @param jadeTopGradient tampilkan sapuan gradien jade halus di 30% atas layar.
 */
@Composable
fun DiqotLazyScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    bottomInset: Dp = DiqotSpacing.Xxl,
    horizontalPadding: Dp = DiqotSpacing.ScreenMargin,
    topPadding: Dp = DiqotSpacing.Md,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(DiqotSpacing.Lg),
    applyNavigationBarInset: Boolean = true,
    jadeTopGradient: Boolean = false,
    state: LazyListState = rememberLazyListState(),
    nestedScrollConnection: NestedScrollConnection? = null,
    content: LazyListScope.() -> Unit,
) {
    val colors = DiqotTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        if (jadeTopGradient) {
            DiqotJadeTopGradient(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(JADE_TOP_GRADIENT_FRACTION)
                    .align(Alignment.TopCenter),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            topBar?.invoke()
            LazyColumn(
                state = state,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (nestedScrollConnection != null) {
                            Modifier.nestedScroll(nestedScrollConnection)
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (applyNavigationBarInset && bottomBar == null) {
                            Modifier.navigationBarsPadding()
                        } else {
                            Modifier
                        },
                    ),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = topPadding,
                    bottom = bottomInset,
                ),
                verticalArrangement = verticalArrangement,
                content = content,
            )
            if (bottomBar != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (applyNavigationBarInset) Modifier.navigationBarsPadding() else Modifier),
                ) {
                    bottomBar()
                }
            }
        }
    }
}
