package id.far.diqot.feature.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import id.far.diqot.core.music.MusicLastPlayed

@Composable
internal fun AlhanHeader(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.displayLarge,
            color = DiqotTheme.colors.textPrimary)
        actions()
    }
}

@Composable
internal fun AlhanTabs(labels: List<String>, selected: Int, select: (Int) -> Unit) {
    val colors = DiqotTheme.colors
    Row(Modifier.fillMaxWidth().clip(DiqotShapes.Pill).background(colors.surfaceInset)
        .selectableGroup().padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { i, label ->
            val active = i == selected
            Box(Modifier.weight(1f).clip(DiqotShapes.Pill)
                .background(if (active) colors.surface else Color.Transparent)
                .selectable(active, role = Role.Tab, onClick = { select(i) })
                .heightIn(min = 44.dp).padding(horizontal = 3.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center) {
                Text(label, style = MaterialTheme.typography.labelLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = if (active) colors.primary else colors.textSecondary)
            }
        }
    }
}

@Composable
internal fun ResumeSong(last: MusicLastPlayed, resume: () -> Unit) {
    val dark = Color(0xFF103B33)
    Box(Modifier.fillMaxWidth().clip(DiqotShapes.Lg).background(dark).clickable(onClick = resume)) {
        if (last.thumbnailUrl.isNotBlank()) {
            MusicArtwork(last.thumbnailUrl, null, Modifier.matchParentSize(), shape = DiqotShapes.Lg, requestPx = 900)
        }
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            listOf(dark, dark.copy(alpha = .9f), dark.copy(alpha = .4f)),
        )))
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(DiqotIcons.History, null, Modifier.size(16.dp), tint = Color.White)
                    Text("Lanjut putar", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(12.dp))
                Text(last.title, color = Color.White, style = MaterialTheme.typography.titleLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                val position = formatPlaybackTime((last.positionMs / 1000L).toInt())
                Text(listOf(last.artists.joinToString(", "), position).filter { it.isNotBlank() }.joinToString(" · "),
                    color = Color.White, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (last.durationSeconds > 0) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { (last.positionMs / (1000f * last.durationSeconds)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(.68f).height(3.dp).clip(DiqotShapes.Pill),
                        color = Color.White, trackColor = Color.White.copy(alpha = .3f), gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
            }
            Box(Modifier.size(46.dp).clip(DiqotShapes.Circle).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(DiqotIcons.Play, null, tint = dark)
            }
        }
    }
}

@Composable
internal fun AlhanRow(
    title: String,
    subtitle: String,
    click: () -> Unit,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    titleLines: Int = 1,
) {
    val colors = DiqotTheme.colors
    Row(modifier.fillMaxWidth().clickable(onClick = click).padding(start = 12.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically) {
        leading()
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = titleLines, overflow = TextOverflow.Ellipsis,
                color = if (highlighted) colors.primary else colors.textPrimary)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis, color = colors.textSecondary)
        }
        trailing()
    }
}
