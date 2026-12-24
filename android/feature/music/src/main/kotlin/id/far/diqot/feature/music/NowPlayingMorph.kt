package id.far.diqot.feature.music

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import androidx.compose.runtime.CompositionLocalProvider
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.designsystem.components.LocalDiqotGlassFallback
import id.far.diqot.core.designsystem.components.LocalDiqotPageMirror
import id.far.diqot.core.designsystem.components.diqotMirrorSource
import id.far.diqot.core.designsystem.components.rememberDiqotPageMirror
import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.MusicPlaylist
import id.far.diqot.core.music.formatMusicDuration
import androidx.core.view.WindowCompat
import id.far.diqot.core.nativebridge.MusicRepeatMode
import id.far.diqot.platform.media.MusicNowPlaying
import id.far.diqot.platform.media.MusicPlayerState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Host overlay morph interaktif Mini Player ↔ Sedang Diputar.
 * [progress] 0f = kapsul Mini Player, 1f = halaman penuh. Gestur geser di Mini Player
 * (dari DiqotApp) dan drag-turun di top bar halaman ini mengubah progress secara real-time.
 */
@Composable
fun NowPlayingMorphHost(
    progress: Float,
    fromCollapsed: Boolean,
    state: MusicPlayerState,
    isFavorite: Boolean,
    downloaded: MusicDownload?,
    downloadTask: MusicDownloadTask?,
    playlists: List<MusicPlaylist>,
    actions: MusicActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    activeTabIcon: ImageVector? = null,
    onCollapseDragStart: () -> Unit = {},
    onCollapseDrag: (Float) -> Unit = {},
    onCollapseDragEnd: () -> Unit = {},
    onCollapseDragCancel: () -> Unit = {},
) {
    val current = state.current ?: return
    val colors = DiqotTheme.colors
    val p = progress.coerceIn(0f, 1f)
    var showQueueSheet by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showOutputSheet by remember { mutableStateOf(false) }
    var showContextMenu by remember { mutableStateOf(false) }
    var deleteSong by remember { mutableStateOf<MusicDownload?>(null) }
    deleteSong?.let { song ->
        id.far.diqot.core.designsystem.components.DiqotConfirmDialog(
            title = "Hapus dari perangkat?",
            message = "${song.title} dan salinan publiknya akan dihapus.",
            confirmLabel = "Hapus lagu",
            destructive = true,
            onConfirm = { actions.deleteSongs(listOf(song)); deleteSong = null },
            onDismiss = { deleteSong = null },
        )
    }
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(2_500L)
            notice = null
        }
    }
    BackHandler(enabled = p > 0.001f || showContextMenu) {
        if (showContextMenu) showContextMenu = false else onBack()
    }

    // Ikon status bar putih saat kontainer sudah menutup penuh area atas (p > 0.5), lalu dipulihkan.
    val view = LocalView.current
    val windowController = remember(view) {
        view.context.findActivity()?.window?.let { WindowCompat.getInsetsController(it, view) }
    }
    val previousLightStatus = remember(windowController) { windowController?.isAppearanceLightStatusBars }
    DisposableEffect(windowController) {
        onDispose {
            if (previousLightStatus != null) {
                windowController?.isAppearanceLightStatusBars = previousLightStatus
            }
        }
    }
    LaunchedEffect(windowController, p > 0.5f) {
        if (previousLightStatus != null) {
            windowController?.isAppearanceLightStatusBars = if (p > 0.5f) false else previousLightStatus
        }
    }

    // Mirror latar Now Playing (latar + sampul + scrim) agar kapsul kaca Kyant0 di atasnya
    // benar-benar menembus/blur konten di belakangnya, bukan sekadar permukaan putih solid.
    val morphMirror = rememberDiqotPageMirror()
    val context = LocalContext.current
    val ambientSeed by produceState(
        initialValue = MusicCoverCache.cachedAmbient(current.thumbnailUrl),
        key1 = current.thumbnailUrl,
    ) {
        value = MusicCoverCache.loadAmbientColor(context, current.thumbnailUrl)
    }
    val ambientBg = remember(ambientSeed, colors.isDark) {
        softAmbientBackground(ambientSeed ?: colors.primary, colors.isDark)
    }
    // Cover ter-blur 32x32 sebagai tekstur ambient pastel; memberi variasi warna yang tembus
    // saat kapsul kaca di atasnya melakukan blur/refraksi.
    val ambientBlur by produceState(
        initialValue = MusicCoverCache.cachedBlurred(current.thumbnailUrl),
        key1 = current.thumbnailUrl,
    ) {
        value = MusicCoverCache.loadBlurred(context, current.thumbnailUrl)
    }
    val onAmbient = if (colors.isDark) Color.White else Color(0xFF15191D)
    val onAmbientSecondary = onAmbient.copy(alpha = 0.66f)
    val accent = colors.primary

    val audioInfo = state.audioInfo
    val effectiveMime = audioInfo?.mimeType
    val effectiveBitrate = audioInfo?.bitrate
    val effectiveSampleRate = audioInfo?.sampleRate
    val effectiveChannels = audioInfo?.channels
    val badgeText = audioBadgeText(effectiveMime, effectiveBitrate) ?: "Info audio"
    val nextTrack = remember(state.queue, state.currentIndex, state.repeatMode, current.videoId) {
        nextTrackOf(state, current.videoId)
    }

    // Kurva alpha sesuai fase: mini fade-out 0–0.22, top bar masuk 0–0.25, isi masuk 0.35–1.
    val miniAlpha = (1f - p / 0.22f).coerceIn(0f, 1f)
    val topBarAlpha = (p / 0.25f).coerceIn(0f, 1f)
    val bodyAlpha = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val ambientAlpha = ((p - 0.22f) / 0.48f).coerceIn(0f, 1f)
    val topScrimAlpha = ((p - 0.05f) / 0.35f).coerceIn(0f, 1f)
    // Fade bawah hanya membantu transisi; saat halaman penuh memudar agar tekstur ambient
    // di belakang kapsul "Setelah ini" terlihat menembus kaca.
    val bottomFadeAlpha = ((p - 0.35f) / 0.40f).coerceIn(0f, 1f) *
        (1f - ((p - 0.80f) / 0.20f).coerceIn(0f, 1f))
    val cornerFraction = ((p - 0.68f) / 0.32f).coerceIn(0f, 1f)
    val artLinear = ((p - 0.12f) / 0.60f).coerceIn(0f, 1f)
    val artProgress = artLinear * artLinear * (3f - 2f * artLinear)
    // Bagian bawah sampul memudar transparan ke latar ambient setelah sampul membesar penuh.
    val artBottomFade = ((p - 0.56f) / 0.36f).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val screenW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val screenH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val navBottomPx = with(density) {
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx()
            }
            val screenMarginPx = with(density) { DiqotSpacing.ScreenMargin.toPx() }
            val bottomBarHeightPx = with(density) { 64.dp.toPx() }
            val bottomBarGapPx = with(density) { 12.dp.toPx() }
            val miniHeightPx = with(density) { 64.dp.toPx() }
            val miniGapPx = with(density) { 8.dp.toPx() }
            val barBottomPx = screenH - navBottomPx - bottomBarGapPx
            val barTopPx = barBottomPx - bottomBarHeightPx
            val expandedMiniBottomPx = barTopPx - miniGapPx
            val expandedMiniTopPx = expandedMiniBottomPx - miniHeightPx
            val startTopPx = if (fromCollapsed) barTopPx else expandedMiniTopPx
            val startBottomPx = startTopPx + miniHeightPx

            // Fase 0–0.25: margin horizontal menyusut 16dp → 0; atas/bawah mengikuti progress linear.
            val marginFraction = (p / 0.25f).coerceIn(0f, 1f)
            val inset = screenMarginPx * (1f - marginFraction)
            val left = inset
            val right = screenW - inset
            val top = lerpFloat(startTopPx, 0f, p)
            val bottom = lerpFloat(startBottomPx, screenH, p)
            val width = (right - left).coerceAtLeast(1f)
            val height = (bottom - top).coerceAtLeast(1f)
            val cornerPx = with(density) { 32.dp.toPx() } * (1f - cornerFraction)
            val shape = if (cornerPx >= height / 2f - 0.5f) {
                DiqotShapes.Pill
            } else {
                DiqotShapes.rounded(with(density) { cornerPx.toDp() })
            }
            val widthDp = with(density) { width.toDp() }
            val heightDp = with(density) { height.toDp() }

            // Shared artwork: thumbnail 40dp di kiri → sampul full-bleed.
            val startThumbLeftPx = with(density) { (if (fromCollapsed) 69.dp else 12.dp).toPx() }
            val startThumbTopPx = with(density) { 8.dp.toPx() }
            val startThumbSizePx = with(density) { 40.dp.toPx() }
            val artworkFinalHeightPx = screenH * 0.54f
            val artLeft = lerpFloat(startThumbLeftPx, 0f, artProgress)
            val artTop = lerpFloat(startThumbTopPx, 0f, artProgress)
            val artWidth = lerpFloat(startThumbSizePx, screenW, artProgress)
            val artHeight = lerpFloat(startThumbSizePx, artworkFinalHeightPx, artProgress)
            val artCornerDp = lerpDp(10.dp, 0.dp, artProgress)
            val artIconSize = lerpDp(18.dp, 64.dp, artProgress)

            Box(
                modifier = Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .size(widthDp, heightDp)
                    .clip(shape)
                    .background(ambientBg),
            ) {
                // Lapisan latar + sampul + scrim; direkam sebagai mirror untuk kaca di atasnya.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .diqotMirrorSource(morphMirror),
                ) {
                    // Latar blur gelap Mini Player (fase awal).
                    Box(modifier = Modifier.matchParentSize()) {
                        AlhanMiniPlayerBackground(artworkUrl = current.thumbnailUrl)
                    }
                    // Latar ambient pastel muncul fase 0.22–0.70: warna dominan + tekstur cover blur.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { alpha = ambientAlpha }
                            .background(ambientBg),
                    ) {
                        ambientBlur?.let { bitmap ->
                            Image(
                                bitmap = bitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = 0.38f },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ambientBg.copy(alpha = 0.48f),
                                            ambientBg.copy(alpha = 0.34f),
                                            ambientBg.copy(alpha = 0.16f),
                                        ),
                                    ),
                                ),
                        )
                    }
                    // Shared-element artwork (resolusi tinggi agar tidak burik saat full-bleed).
                    // Bagian bawahnya di-mask DstIn agar memudar transparan ke latar ambient.
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(artLeft.roundToInt(), artTop.roundToInt()) }
                            .size(
                                width = with(density) { artWidth.toDp() },
                                height = with(density) { artHeight.toDp() },
                            )
                            .graphicsLayer {
                                compositingStrategy = CompositingStrategy.Offscreen
                                alpha = if (state.videoMode) 1f - bodyAlpha else 1f
                            }
                            .drawWithContent {
                                drawContent()
                                if (artBottomFade > 0.001f) {
                                    val fadeStart = 1f - 0.32f * artBottomFade
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0f to Color.Black,
                                                fadeStart to Color.Black,
                                                1f to Color.Transparent,
                                            ),
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                            },
                    ) {
                        MusicArtwork(
                            url = current.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            shape = DiqotShapes.rounded(artCornerDp),
                            iconSize = artIconSize,
                            requestPx = MusicCoverCache.LARGE_REQUEST_PX,
                        )
                    }
                    // Scrim gelap atas untuk teks putih top bar.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .height(200.dp)
                            .graphicsLayer { alpha = topScrimAlpha }
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.62f),
                                        Color.Black.copy(alpha = 0.18f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    // Fade bawah menyatu ke latar ambient.
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(160.dp)
                            .graphicsLayer { alpha = bottomFadeAlpha }
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, ambientBg)),
                            ),
                    )
                }

                // Foreground Mini Player (ikon tab aktif bila mulai dari collapsed, judul, kontrol).
                if (miniAlpha > 0.005f) {
                    if (fromCollapsed && activeTabIcon != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(56.dp)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = activeTabIcon,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = miniAlpha),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = 56.dp)
                                .width(1.dp)
                                .height(24.dp)
                                .graphicsLayer { alpha = miniAlpha }
                                .background(Color.White.copy(alpha = 0.2f)),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = miniAlpha }
                            .padding(
                                start = if (fromCollapsed) 119.dp else 62.dp,
                                end = 4.dp,
                                top = 8.dp,
                                bottom = 8.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = current.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    state.preparing -> "Menyiapkan lagu…"
                                    state.errorMessage != null -> "Gagal memutar · ketuk untuk detail"
                                    else -> current.artists.joinToString(", ").ifBlank { "Tanpa artis" }
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                ),
                                color = Color.White.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) DiqotIcons.PauseFilled else DiqotIcons.PlayFilled,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = DiqotIcons.SkipForwardFilled,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                // Foreground halaman Sedang Diputar (top bar + isi + kapsul Setelah ini).
                if (topBarAlpha > 0.005f || bodyAlpha > 0.005f) {
                    val artworkSpace = with(density) { (height * 0.54f).toDp() }
                    CompositionLocalProvider(LocalDiqotPageMirror provides morphMirror) {
                    NowPlayingForeground(
                        state = state,
                        current = current,
                        isFavorite = isFavorite,
                        actions = actions,
                        onAmbient = onAmbient,
                        onAmbientSecondary = onAmbientSecondary,
                        accent = accent,
                        badgeText = badgeText,
                        nextTrack = nextTrack,
                        topBarAlpha = topBarAlpha,
                        bodyAlpha = bodyAlpha,
                        artworkSpaceHeight = artworkSpace,
                        notice = notice,
                        onOutput = { showOutputSheet = true },
                        onShare = {
                            if (downloaded != null) {
                                actions.shareDownload(downloaded)
                            } else {
                                notice = "Unduh lagu dulu untuk membagikan."
                            }
                        },
                        onMenu = { showContextMenu = true },
                        onBadge = { showQualitySheet = true },
                        onOpenQueue = { showQueueSheet = true },
                        topBarDragModifier = Modifier.pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { onCollapseDragStart() },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    onCollapseDrag(dragAmount)
                                },
                                onDragEnd = { onCollapseDragEnd() },
                                onDragCancel = { onCollapseDragCancel() },
                            )
                        },
                        modifier = Modifier.matchParentSize(),
                    )
                    }
                }

                // Border tipis kaca saat masih berbentuk kapsul.
                if (p < 0.999f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .border(1.dp, Color.White.copy(alpha = 0.15f * (1f - p)), shape),
                    )
                }
            }
        }

        // Context menu kaca & sheet hanya saat halaman penuh.
        if (p > 0.99f) {
            CompositionLocalProvider(
                LocalDiqotPageMirror provides morphMirror,
                LocalDiqotGlassFallback provides ambientBg,
            ) {
                AnimatedVisibility(
                    visible = showContextMenu,
                    enter = fadeIn(tween(140)) + scaleIn(
                        animationSpec = tween(180),
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(1f, 0f),
                    ),
                    exit = fadeOut(tween(120)) + scaleOut(
                        animationSpec = tween(140),
                        targetScale = 0.94f,
                        transformOrigin = TransformOrigin(1f, 0f),
                    ),
                ) {
                    NowPlayingContextMenu(
                        current = current,
                        downloaded = downloaded,
                        downloadTask = downloadTask,
                        onAddToPlaylist = {
                            showContextMenu = false
                            showAddToPlaylist = true
                        },
                        onDownload = {
                            showContextMenu = false
                            actions.downloadSong(current.toSong())
                        },
                        onCancelDownload = {
                            showContextMenu = false
                            actions.cancelDownload(current.videoId)
                        },
                        onShare = {
                            showContextMenu = false
                            if (downloaded != null) {
                                actions.shareDownload(downloaded)
                            } else {
                                notice = "Unduh lagu dulu untuk membagikan."
                            }
                        },
                        onDeleteDownload = {
                            showContextMenu = false
                            deleteSong = downloaded
                        },
                        onClosePlayer = {
                            showContextMenu = false
                            actions.stopPlayback()
                            onBack()
                        },
                        onDismiss = { showContextMenu = false },
                    )
                }
            }
        }
    }

    if (showQueueSheet) {
        MusicQueueSheet(
            queue = state.queue,
            currentVideoId = current.videoId,
            playedIds = state.playedQueueIds,
            onJump = { index ->
                actions.seekToQueueIndex(index)
                showQueueSheet = false
            },
            onReorder = { ids, mode -> actions.reorderQueue(ids, mode) },
            onRemove = { ids -> actions.removeFromQueue(ids) },
            onDismiss = { showQueueSheet = false },
        )
    }
    if (showAddToPlaylist) {
        AddToPlaylistSheet(
            song = current.toSong(),
            playlists = playlists,
            onAdd = { playlistId, song ->
                actions.addSongToPlaylist(playlistId, song)
                notice = "Ditambahkan ke playlist."
            },
            onCreate = { name, song ->
                actions.createPlaylist(name, song)
                notice = "Playlist dibuat."
            },
            onDismiss = { showAddToPlaylist = false },
        )
    }
    if (showQualitySheet) {
        QualityInfoSheet(
            title = current.title,
            mimeType = effectiveMime,
            bitrateBps = effectiveBitrate,
            sampleRateHz = effectiveSampleRate,
            channels = effectiveChannels,
            localSource = audioInfo?.local,
            downloaded = downloaded,
            onDismiss = { showQualitySheet = false },
        )
    }
    if (showOutputSheet) {
        OutputTimerSheet(
            state = state,
            onVolumeChange = actions.setVolume,
            onSetSleepTimer = { minutes -> actions.setSleepTimer(minutes) },
            onSleepAfterCurrent = actions.setSleepAfterCurrent,
            onCancelSleepTimer = actions.cancelSleepTimer,
            onDismiss = { showOutputSheet = false },
        )
    }
}

@Composable
private fun NowPlayingForeground(
    state: MusicPlayerState,
    current: MusicNowPlaying,
    isFavorite: Boolean,
    actions: MusicActions,
    onAmbient: Color,
    onAmbientSecondary: Color,
    accent: Color,
    badgeText: String,
    nextTrack: MusicNowPlaying?,
    topBarAlpha: Float,
    bodyAlpha: Float,
    artworkSpaceHeight: androidx.compose.ui.unit.Dp,
    notice: String?,
    onOutput: () -> Unit,
    onShare: () -> Unit,
    onMenu: () -> Unit,
    onBadge: () -> Unit,
    onOpenQueue: () -> Unit,
    topBarDragModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val durationMs = maxOf(state.durationMs, current.durationSeconds * 1000L, 1L)
    var dragMs by remember(current.videoId) { mutableStateOf<Float?>(null) }
    val sliderValue = (dragMs ?: state.positionMs.toFloat()).coerceIn(0f, durationMs.toFloat())
    val elapsedSeconds = (sliderValue / 1000f).roundToInt().coerceAtLeast(0)
    val remainingSeconds = ((durationMs - sliderValue) / 1000f).roundToInt().coerceAtLeast(0)

    val online = remember(current.videoId) { uniffi.diqot_core.musicOnlineTrack(current.videoId) }
    Box(modifier = modifier) {
        // Top bar overlay di atas sampul.
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .graphicsLayer { alpha = topBarAlpha }
                .then(topBarDragModifier)
                .statusBarsPadding()
                .padding(horizontal = DiqotSpacing.ScreenMargin),
        ) {
            Spacer(Modifier.height(DiqotSpacing.Sm))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(DiqotShapes.Pill)
                        .background(Color.White.copy(alpha = 0.60f)),
                )
            }
            Spacer(Modifier.height(DiqotSpacing.Md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Lagu sekarang",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                    )
                    Text(
                        text = when {
                            !online -> "Musik perangkat"
                            state.videoMode -> "YouTube"
                            else -> "Alhan"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(DiqotSpacing.Sm))
                TopBarGlassCapsule(
                    onOutput = onOutput,
                    onShare = onShare,
                    onMenu = onMenu,
                )
            }
        }

        // Ruang sampul + isi + kapsul Setelah ini.
        Column(modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(artworkSpaceHeight)) {
                if (state.videoAvailable) PlaybackModeSwitch(
                    video = state.videoMode,
                    onSelect = { actions.setVideoMode(current.videoId, it) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp)
                        .graphicsLayer { alpha = bodyAlpha },
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = bodyAlpha
                        translationY = (1f - bodyAlpha) * 18.dp.toPx()
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DiqotSpacing.ScreenMargin),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = onAmbient,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.artists.joinToString(", ").ifBlank { "Tanpa artis" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = onAmbientSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(DiqotShapes.Circle)
                            .background(onAmbient.copy(alpha = 0.08f))
                            .clickable(role = Role.Button) { actions.toggleFavorite(current.toSong()) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isFavorite) DiqotIcons.HeartFilled else DiqotIcons.HeartOutline,
                            contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                            tint = if (isFavorite) accent else onAmbient,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(Modifier.height(DiqotSpacing.Md))
                ThinSeekBar(
                    value = sliderValue,
                    valueRange = 0f..durationMs.toFloat(),
                    onValueChange = { dragMs = it },
                    onValueChangeFinished = {
                        dragMs?.let { actions.seekTo(it.toLong()) }
                        dragMs = null
                    },
                    trackColor = onAmbient.copy(alpha = 0.20f),
                    progressColor = onAmbient,
                    thumbColor = onAmbient,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatPlaybackTime(elapsedSeconds),
                        style = MaterialTheme.typography.labelMedium,
                        color = onAmbientSecondary,
                    )
                    Spacer(Modifier.weight(1f))
                    QualityBadge(
                        text = badgeText,
                        onClick = onBadge,
                        background = onAmbient.copy(alpha = 0.08f),
                        contentColor = onAmbientSecondary,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "-${formatPlaybackTime(remainingSeconds)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = onAmbientSecondary,
                    )
                }
                val errorMessage = state.errorMessage
                if (errorMessage != null) {
                    Spacer(Modifier.height(DiqotSpacing.Md))
                    DiqotCard(
                        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                        )
                        DiqotTonalButton(
                            text = "Coba lagi",
                            icon = DiqotIcons.Refresh,
                            onClick = actions.retryPlayback,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(DiqotSpacing.Lg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TransportButton(
                        icon = DiqotIcons.SkipBackFilled,
                        contentDescription = "Sebelumnya",
                        onClick = actions.previous,
                        tint = onAmbient,
                        buttonSize = 64.dp,
                        iconSize = 34.dp,
                    )
                    PlayPauseTransportButton(
                        isPlaying = state.isPlaying,
                        loading = state.preparing || state.isBuffering,
                        onClick = actions.togglePlayPause,
                        tint = onAmbient,
                    )
                    TransportButton(
                        icon = DiqotIcons.SkipForwardFilled,
                        contentDescription = "Berikutnya",
                        onClick = actions.next,
                        tint = onAmbient,
                        buttonSize = 64.dp,
                        iconSize = 34.dp,
                    )
                }
                notice?.let { message ->
                    Spacer(Modifier.height(DiqotSpacing.Sm))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = onAmbientSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(DiqotSpacing.Sm))
            }
            Box(modifier = Modifier.graphicsLayer { alpha = bodyAlpha }) {
                NextUpPill(
                    next = nextTrack,
                    shuffleEnabled = state.shuffleEnabled,
                    repeatMode = state.repeatMode,
                    onOpenQueue = onOpenQueue,
                    onToggleShuffle = actions.toggleShuffle,
                    onCycleRepeat = actions.cycleRepeat,
                    modifier = Modifier.padding(
                        start = DiqotSpacing.ScreenMargin,
                        end = DiqotSpacing.ScreenMargin,
                        bottom = DiqotSpacing.Md,
                    ),
                )
            }
        }
        if (online) VideoPanel(
            current.videoId, state, actions,
            Modifier.fillMaxWidth().height(artworkSpaceHeight)
                .graphicsLayer { alpha = bodyAlpha }
                .statusBarsPadding().padding(top = 82.dp, bottom = 52.dp),
        )
    }
}

internal fun nextTrackOf(state: MusicPlayerState, currentVideoId: String): MusicNowPlaying? {
    val queue = state.queue
    if (queue.isEmpty()) return null
    val index = state.currentIndex.takeIf { it in queue.indices }
        ?: queue.indexOfFirst { it.videoId == currentVideoId }
    if (index < 0) return null
    val nextIndex = when {
        index + 1 < queue.size -> index + 1
        state.repeatMode == MusicRepeatMode.All -> 0
        else -> -1
    }
    return queue.getOrNull(nextIndex)
}
