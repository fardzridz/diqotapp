package id.far.diqot.feature.music

import android.content.pm.ActivityInfo
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.platform.media.MusicPlayerState

@Composable
internal fun VideoPanel(id: String, state: MusicPlayerState, actions: MusicActions, modifier: Modifier) {
    var expanded by remember(id, state.videoMode) { mutableStateOf(false) }
    var controls by remember(expanded) { mutableStateOf(true) }
    LifecycleStartEffect(id) {
        actions.showClip(id, true)
        onStopOrDispose { actions.showClip(id, false) }
    }
    if (expanded) {
        BackHandler { expanded = false }
        val activity = LocalContext.current.findActivity()
        DisposableEffect(activity) {
            val orientation = activity?.requestedOrientation
            val bars = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
            bars?.hide(WindowInsetsCompat.Type.systemBars())
            if (state.videoRatio > 1.1f) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            onDispose {
                bars?.show(WindowInsetsCompat.Type.systemBars())
                if (orientation != null) activity.requestedOrientation = orientation
            }
        }
    }
    val bounds = if (expanded) Modifier.fillMaxSize().clickable { controls = !controls } else modifier
    Box(bounds.graphicsLayer { alpha = if (state.videoMode) 1f else 0f }.background(Color.Black),
        contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { context -> TextureView(context).also { actions.bindVideo(it) } },
            modifier = Modifier.aspectRatio(state.videoRatio),
            onRelease = { actions.bindVideo(null) },
            update = { it.keepScreenOn = state.videoMode && state.isPlaying },
        )
        if (state.videoMode && state.videoBuffering) {
            CircularProgressIndicator(Modifier.size(28.dp), color = Color.White, strokeWidth = 2.dp)
        }
        if (state.videoMode && controls) {
            IconButton(onClick = { expanded = !expanded },
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                    .size(40.dp).background(Color.Black.copy(alpha = 0.56f), CircleShape)) {
                Icon(if (expanded) DiqotIcons.Close else DiqotIcons.Expand,
                    if (expanded) "Keluar layar penuh" else "Layar penuh", tint = Color.White,
                    modifier = Modifier.size(20.dp))
            }
            if (expanded && !state.videoBuffering) IconButton(onClick = actions.togglePlayPause,
                modifier = Modifier.size(54.dp).background(Color.Black.copy(alpha = 0.56f), CircleShape)) {
                Icon(if (state.isPlaying) DiqotIcons.PauseFilled else DiqotIcons.PlayFilled,
                    if (state.isPlaying) "Jeda video" else "Putar video", tint = Color.White)
            }
        }
    }
}

@Composable
internal fun PlaybackModeSwitch(video: Boolean, onSelect: (Boolean) -> Unit, modifier: Modifier) {
    Row(
        modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.54f))
            .selectableGroup().padding(2.dp),
    ) {
        for (mode in listOf(false, true)) {
            val selected = mode == video
            Row(
                modifier = Modifier.clip(CircleShape)
                    .background(if (selected) Color.White.copy(alpha = 0.26f) else Color.Transparent)
                    .selectable(selected, role = Role.RadioButton, onClick = { onSelect(mode) })
                    .heightIn(min = 28.dp).padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tint = Color.White.copy(alpha = if (selected) 1f else 0.78f)
                Icon(if (mode) DiqotIcons.Play else DiqotIcons.Music, null, Modifier.size(13.dp), tint)
                Text(if (mode) "Video" else "Audio", style = MaterialTheme.typography.labelMedium, color = tint)
            }
        }
    }
}
