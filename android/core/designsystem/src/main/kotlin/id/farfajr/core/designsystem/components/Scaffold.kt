package id.farfajr.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme

/**
 * Kerangka standar halaman far-fajr: latar kanvas, inset status bar, top bar opsional,
 * margin layar 16 dp, jarak antar seksi 16 dp, dan inset bawah yang konsisten.
 * Varian scroll untuk halaman `Column`; [FarFajrLazyScaffold] untuk daftar `LazyColumn`.
 *
 * @param bottomInset ruang bawah tambahan; layar tab memakai `FarFajrSpacing.BottomNavSpace`.
 * @param topPadding jarak konten pertama dari top bar / status bar.
 */
@Composable
fun FarFajrScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomInset: Dp = FarFajrSpacing.Xxl,
    horizontalPadding: Dp = FarFajrSpacing.ScreenMargin,
    topPadding: Dp = FarFajrSpacing.Md,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(FarFajrSpacing.Lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FarFajrTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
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

/**
 * Kerangka standar halaman berdaftar (`LazyColumn`), dengan aturan latar/inset/padding yang sama
 * seperti [FarFajrScaffold].
 *
 * @param bottomBar slot bar bawah tetap (mis. tombol simpan/mulai); bila diisi, inset navigation bar
 * dipindahkan ke bar bawah sehingga daftar bisa digulir tepat di atasnya.
 * @param applyNavigationBarInset `false` untuk layar tab yang sudah memakai `BottomNavSpace`.
 */
@Composable
fun FarFajrLazyScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    bottomInset: Dp = FarFajrSpacing.Xxl,
    horizontalPadding: Dp = FarFajrSpacing.ScreenMargin,
    topPadding: Dp = FarFajrSpacing.Md,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(FarFajrSpacing.Lg),
    applyNavigationBarInset: Boolean = true,
    content: LazyListScope.() -> Unit,
) {
    val colors = FarFajrTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        topBar?.invoke()
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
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
