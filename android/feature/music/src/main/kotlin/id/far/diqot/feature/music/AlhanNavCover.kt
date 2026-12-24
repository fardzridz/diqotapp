package id.far.diqot.feature.music

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotShapes

/** Satu putaran penuh sampul di tombol Alhan: pelan, tidak mencolok saat di bottom bar. */
private const val ALHAN_NAV_COVER_TURN_MS = 12_000

/**
 * Sampul lagu Alhan untuk tombol bulat Alhan di bottom bar normal.
 * Ditampilkan dalam lingkaran di dalam tombol kaca 64 dp (padding 4 dp) dan berputar
 * terus selama musik diputar. Pemanggil hanya memasangnya saat `isPlaying` bernilai true.
 */
@Composable
fun AlhanNavCover(
    artworkUrl: String,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "alhanNavCover")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = ALHAN_NAV_COVER_TURN_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "alhanNavCoverRotation",
    )
    MusicArtwork(
        url = artworkUrl,
        contentDescription = null,
        modifier = modifier
            .size(56.dp)
            .graphicsLayer { rotationZ = rotation },
        shape = DiqotShapes.Circle,
    )
}
