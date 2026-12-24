package id.far.diqot.feature.music

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotFilterChip
import id.far.diqot.core.designsystem.components.DiqotGlassRecipe
import id.far.diqot.core.designsystem.components.DiqotGlassSurface
import id.far.diqot.core.designsystem.components.DiqotSettingsDivider
import id.far.diqot.core.designsystem.components.DiqotSettingsGroupCard
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.baseAudioMimeType
import id.far.diqot.core.music.formatMusicDuration
import id.far.diqot.core.music.formatMusicFileSize
import id.far.diqot.core.nativebridge.MusicRepeatMode
import id.far.diqot.platform.media.MusicNowPlaying
import id.far.diqot.platform.media.MusicPlayerState
import kotlin.math.roundToInt

/** Latar ambient pastel (tema terang) / gelap lembut (tema gelap) dari warna dominan sampul. */
internal fun softAmbientBackground(base: Color, isDark: Boolean): Color {
    val gray = base.luminance().let { value -> Color(value, value, value, 1f) }
    val soft = lerp(gray, base, 0.55f)
    return if (isDark) {
        lerp(Color(0xFF101417), soft, 0.24f)
    } else {
        lerp(Color(0xFFFCFBFF), soft, 0.22f)
    }
}

internal fun sleepTimerLabel(state: MusicPlayerState): String {
    if (state.sleepTimerStopAfterCurrent) return "Berakhir setelah lagu ini"
    val remaining = state.sleepTimerRemainingMs ?: return "Mati"
    val seconds = ((remaining + 999L) / 1000L).coerceAtLeast(0L).toInt()
    return "Sisa " + if (seconds >= 3600) {
        formatMusicDuration(seconds)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", seconds / 60, seconds % 60)
    }
}

/** Seekbar ramping: track 4 dp yang membesar ke 8 dp saat digeser, tanpa thumb besar. */
@Composable
internal fun ThinSeekBar(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    trackColor: Color,
    progressColor: Color,
    thumbColor: Color,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    val trackHeight by animateDpAsState(
        targetValue = if (dragging) 8.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "seekTrackHeight",
    )
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    val latestRange by rememberUpdatedState(valueRange)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, valueRange)
                setProgress { target ->
                    latestOnValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                    latestOnFinished()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    dragging = true
                    fun update(positionX: Float) {
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val nextFraction = (positionX / width).coerceIn(0f, 1f)
                        latestOnValueChange(latestRange.start + nextFraction * (latestRange.endInclusive - latestRange.start))
                    }
                    update(down.position.x)
                    try {
                        drag(down.id) { change ->
                            change.consume()
                            update(change.position.x)
                        }
                    } finally {
                        dragging = false
                        latestOnFinished()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val height = trackHeight.toPx()
            val centerY = size.height / 2f
            val top = centerY - height / 2f
            val radius = CornerRadius(height / 2f, height / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, height),
                cornerRadius = radius,
            )
            val progressWidth = size.width * fraction
            if (progressWidth > 0f) {
                drawRoundRect(
                    color = progressColor,
                    topLeft = Offset(0f, top),
                    size = Size(progressWidth.coerceAtLeast(height), height),
                    cornerRadius = radius,
                )
            }
            val thumbRadius = if (dragging) 7.dp.toPx() else 4.5.dp.toPx()
            val centerX = (size.width * fraction).coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
            drawCircle(color = thumbColor, radius = thumbRadius, center = Offset(centerX, centerY))
        }
    }
}

/** Slider volume vertikal untuk sheet Output & Timer Tidur. */
@Composable
internal fun VerticalVolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    fun update(positionY: Float) {
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        latestOnValueChange((1f - positionY / height).coerceIn(0f, 1f))
                    }
                    update(down.position.y)
                    drag(down.id) { change ->
                        change.consume()
                        update(change.position.y)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackWidth = 6.dp.toPx()
            val centerX = size.width / 2f
            val top = 8.dp.toPx()
            val bottom = size.height - 8.dp.toPx()
            val usable = (bottom - top).coerceAtLeast(1f)
            val radius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(centerX - trackWidth / 2f, top),
                size = Size(trackWidth, usable),
                cornerRadius = radius,
            )
            val safeValue = value.coerceIn(0f, 1f)
            val fillTop = bottom - usable * safeValue
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(centerX - trackWidth / 2f, fillTop),
                size = Size(trackWidth, (bottom - fillTop).coerceAtLeast(0f)),
                cornerRadius = radius,
            )
            drawCircle(
                color = activeColor,
                radius = 8.dp.toPx(),
                center = Offset(centerX, fillTop.coerceIn(top, bottom)),
            )
        }
    }
}

@Composable
internal fun TopBarGlassCapsule(
    onOutput: () -> Unit,
    onShare: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DiqotGlassSurface(
        modifier = modifier.height(48.dp),
        shape = DiqotShapes.Pill,
        recipe = DiqotGlassRecipe.Control,
        surfaceColor = Color.Black.copy(alpha = 0.28f),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TopBarIconButton(DiqotIcons.Cast, "Output & timer tidur", onOutput)
            TopBarIconButton(DiqotIcons.Share, "Bagikan", onShare)
            TopBarIconButton(DiqotIcons.More, "Menu lagu", onMenu)
        }
    }
}

@Composable
private fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
internal fun QualityBadge(
    text: String,
    onClick: () -> Unit,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(DiqotShapes.Pill)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
        )
    }
}

/** Kontrol utama filled tanpa lingkaran berat. */
@Composable
internal fun TransportButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 60.dp,
    iconSize: Dp = 34.dp,
) {
    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(DiqotShapes.Circle)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
internal fun PlayPauseTransportButton(
    isPlaying: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(82.dp)
            .clip(DiqotShapes.Circle)
            .clickable(enabled = !loading, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                color = tint,
                strokeWidth = 3.dp,
            )
        } else {
            Icon(
                imageVector = if (isPlaying) DiqotIcons.PauseFilled else DiqotIcons.PlayFilled,
                contentDescription = if (isPlaying) "Jeda" else "Putar",
                tint = tint,
                modifier = Modifier.size(48.dp),
            )
        }
    }
}

/** Kapsul "Setelah ini" di paling bawah halaman Sedang Diputar. */
@Composable
internal fun NextUpPill(
    next: MusicNowPlaying?,
    shuffleEnabled: Boolean,
    repeatMode: MusicRepeatMode,
    onOpenQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    DiqotGlassSurface(
        modifier = modifier
            .navigationBarsPadding()
            .height(68.dp),
        shape = DiqotShapes.Pill,
        recipe = DiqotGlassRecipe.Bar,
        // Tint kaca lebih tipis agar latar ambient samar terlihat menembus (bukan pil putih pekat).
        surfaceColor = colors.glassControl.copy(alpha = 0.22f),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(role = Role.Button, onClick = onOpenQueue)
                    .padding(start = 10.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (next != null) {
                    MusicArtwork(
                        url = next.thumbnailUrl,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        shape = DiqotShapes.Sm,
                        iconSize = 18.dp,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(DiqotShapes.Sm)
                            .background(colors.surfaceMuted),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = DiqotIcons.Music,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = "Setelah ini",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = next?.title ?: "Tidak ada lagu berikutnya",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(colors.textSecondary.copy(alpha = 0.22f)),
            )
            PillIconButton(
                icon = DiqotIcons.Shuffle,
                contentDescription = if (shuffleEnabled) "Matikan acak" else "Putar acak",
                tint = if (shuffleEnabled) colors.primary else colors.textSecondary,
                onClick = onToggleShuffle,
            )
            PillIconButton(
                icon = if (repeatMode == MusicRepeatMode.One) DiqotIcons.Repeat1 else DiqotIcons.Repeat,
                contentDescription = when (repeatMode) {
                    MusicRepeatMode.Off -> "Ulang mati"
                    MusicRepeatMode.All -> "Ulang semua lagu"
                    MusicRepeatMode.One -> "Ulang satu lagu"
                },
                tint = if (repeatMode == MusicRepeatMode.Off) colors.textSecondary else colors.primary,
                onClick = onCycleRepeat,
            )
        }
    }
}

@Composable
private fun PillIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Floating context menu kaca Kyant0 untuk halaman Sedang Diputar. */
@Composable
internal fun NowPlayingContextMenu(
    current: MusicNowPlaying,
    downloaded: MusicDownload?,
    downloadTask: MusicDownloadTask?,
    onAddToPlaylist: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onShare: () -> Unit,
    onDeleteDownload: () -> Unit,
    onClosePlayer: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        DiqotGlassSurface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 82.dp, end = DiqotSpacing.ScreenMargin)
                .width(272.dp)
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null,
                    onClick = {},
                ),
            shape = DiqotShapes.Xl,
            recipe = DiqotGlassRecipe.Panel,
            surfaceColor = colors.glassPane,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MusicArtwork(
                        url = current.thumbnailUrl,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        shape = DiqotShapes.Sm,
                        iconSize = 18.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.artists.joinToString(", ").ifBlank { "Tanpa artis" },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                DiqotSettingsDivider()
                MenuActionRow(
                    icon = DiqotIcons.Folder,
                    title = "Tambah ke playlist",
                    onClick = onAddToPlaylist,
                )
                val online = androidx.compose.runtime.remember(current.videoId) { uniffi.diqot_core.musicOnlineTrack(current.videoId) }
                when {
                    downloadTask != null && downloadTask.active -> {
                        val percent = downloadTask.fraction?.let { " · ${(it * 100f).roundToInt()}%" }.orEmpty()
                        MenuActionRow(
                            icon = DiqotIcons.Close,
                            title = "Batalkan unduhan",
                            subtitle = "Mengunduh…$percent",
                            onClick = onCancelDownload,
                        )
                    }

                    !downloadTask?.error.isNullOrBlank() -> MenuActionRow(
                        icon = DiqotIcons.Refresh,
                        title = "Coba unduh lagi",
                        subtitle = downloadTask?.error?.take(80),
                        onClick = onDownload,
                    )

                    online && downloaded == null -> MenuActionRow(
                        icon = DiqotIcons.Download,
                        title = "Unduh",
                        subtitle = "Simpan untuk offline",
                        onClick = onDownload,
                    )
                }
                if (online) MenuActionRow(
                    icon = DiqotIcons.Share,
                    title = "Bagikan",
                    subtitle = if (downloaded == null) "Butuh unduhan offline" else null,
                    onClick = onShare,
                )
                if (downloaded != null) {
                    MenuActionRow(
                        icon = DiqotIcons.Trash,
                        title = "Hapus unduhan",
                        tint = colors.error,
                        onClick = onDeleteDownload,
                    )
                }
                DiqotSettingsDivider()
                MenuActionRow(
                    icon = DiqotIcons.Close,
                    title = "Tutup pemutar",
                    tint = colors.error,
                    onClick = onClosePlayer,
                )
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    tint: Color? = null,
) {
    val colors = DiqotTheme.colors
    val contentColor = tint ?: colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Sheet Kualitas & Info Lagu (dibuka dari badge format/bitrate). */
@Composable
internal fun QualityInfoSheet(
    title: String,
    mimeType: String?,
    bitrateBps: Int?,
    sampleRateHz: Int?,
    channels: Int?,
    localSource: Boolean?,
    downloaded: MusicDownload?,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val codec = audioCodecLabel(mimeType)
    val baseMime = mimeType?.let(::baseAudioMimeType)?.takeIf { it.isNotBlank() }
    val formatText = listOfNotNull(codec, baseMime).distinct().joinToString(" · ").ifBlank { "—" }
    DiqotBottomSheet(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Kualitas & Info Lagu",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DiqotSettingsGroupCard {
            QualityInfoRow("Format berkas", formatText)
            DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
            QualityInfoRow("Bitrate", audioBitrateKbps(bitrateBps)?.let { "$it kbps" } ?: "—")
            DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
            QualityInfoRow("Sample rate", formatSampleRate(sampleRateHz))
            DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
            QualityInfoRow("Kanal", formatAudioChannels(channels))
            DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
            QualityInfoRow(
                "Sumber",
                when (localSource) {
                    true -> "Unduhan offline"
                    false -> "Aliran YouTube Music (tidak resmi)"
                    null -> "Belum diketahui"
                },
            )
            DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
            QualityInfoRow(
                "Lokasi",
                downloaded?.let { "Music/Diqot · ${formatMusicFileSize(it.sizeBytes)}" } ?: "Belum diunduh",
            )
        }
        Text(
            text = if (downloaded != null) {
                "Tersimpan di Music/Diqot dan bisa diputar aplikasi lain."
            } else {
                "Lagu ini belum tersimpan untuk diputar offline."
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}

@Composable
private fun QualityInfoRow(label: String, value: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DiqotSpacing.CardPadding, vertical = DiqotSpacing.Md),
    ) {
        MusicInfoRow(label, value)
    }
}

/** Sheet Output & Timer Tidur: volume vertikal, kartu output, dan kartu timer memanjang. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OutputTimerSheet(
    state: MusicPlayerState,
    onVolumeChange: (Float) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onSleepAfterCurrent: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val timerActive = state.sleepTimerRemainingMs != null || state.sleepTimerStopAfterCurrent
    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Text(
            text = "Output & Timer Tidur",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp),
            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
        ) {
            DiqotCard(
                modifier = Modifier
                    .width(108.dp)
                    .fillMaxHeight(),
                shape = DiqotShapes.Xl,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = DiqotIcons.Volume,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Volume",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
                VerticalVolumeSlider(
                    value = state.volume,
                    onValueChange = onVolumeChange,
                    activeColor = colors.primary,
                    trackColor = colors.surfaceInset,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                Text(
                    text = "${(state.volume.coerceIn(0f, 1f) * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            DiqotCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = DiqotShapes.Xl,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(DiqotShapes.Circle)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = DiqotIcons.Cast,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Speaker ponsel",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Audio diputar di perangkat ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }
        DiqotCard(
            modifier = Modifier.fillMaxWidth(),
            shape = DiqotShapes.Xl,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = DiqotIcons.Clock,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Timer tidur",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = sleepTimerLabel(state),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
            ) {
                listOf(15 to "15 m", 30 to "30 m", 45 to "45 m", 60 to "60 m").forEach { (minutes, label) ->
                    DiqotFilterChip(
                        text = label,
                        selected = !state.sleepTimerStopAfterCurrent && state.sleepTimerSelectedMinutes == minutes,
                        onClick = { onSetSleepTimer(minutes) },
                    )
                }
                DiqotFilterChip(
                    text = "Akhir lagu",
                    selected = state.sleepTimerStopAfterCurrent,
                    onClick = onSleepAfterCurrent,
                )
                if (timerActive) {
                    DiqotFilterChip(
                        text = "Matikan",
                        selected = false,
                        onClick = onCancelSleepTimer,
                    )
                }
            }
        }
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}
