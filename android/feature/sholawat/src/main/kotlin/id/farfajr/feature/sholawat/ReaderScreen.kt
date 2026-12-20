package id.farfajr.feature.sholawat

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar
import id.farfajr.core.designsystem.components.LocalFarFajrPageMirror
import id.farfajr.core.designsystem.components.farFajrMirrorSource
import id.farfajr.core.designsystem.components.rememberFarFajrPageMirror
import id.farfajr.core.nativebridge.SholawatPackageInfo
import id.farfajr.core.nativebridge.SholawatReadingDetail
import id.farfajr.core.sholawat.ReaderPreferences
import id.farfajr.core.sholawat.SholawatBookmark
import id.farfajr.core.sholawat.SholawatUserState
import kotlinx.coroutines.launch

/** Konteks mode majelis: daftar bacaan dan urutannya. */
data class MajelisSession(
    val listId: String,
    val listName: String,
    val readingIds: List<String>,
)

@Composable
fun ReaderScreen(
    reading: SholawatReadingDetail?,
    packageInfo: SholawatPackageInfo,
    userState: SholawatUserState,
    majelis: MajelisSession?,
    onBack: () -> Unit,
    onOpenReading: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSaveBookmark: (SholawatBookmark) -> Unit,
    onRemoveBookmark: (String, Int) -> Unit,
    onUpdateReaderPreferences: ((ReaderPreferences) -> ReaderPreferences) -> Unit,
    onRecordOpened: (String) -> Unit,
) {
    if (reading == null) {
        ReaderMissingScreen(onBack = onBack)
        return
    }

    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val pageMirror = rememberFarFajrPageMirror()

    val storedPrefs = userState.readerPreferences
    val prefs = remember(storedPrefs, majelis != null) {
        if (majelis != null) storedPrefs.forMajelisMode() else storedPrefs
    }
    val isFavorite = userState.isFavorite(reading.id)
    val bookmarks = userState.bookmarksFor(reading.id)
    val textStyles = rememberReaderTextStyles(prefs)

    val blocks = remember(reading) { buildReaderBlocks(reading) }
    val blockIndexByPassage = remember(blocks) {
        buildMap {
            blocks.forEachIndexed { blockIndex, block ->
                if (block is ReaderBlock.PassageItem) put(block.flatIndex, blockIndex)
            }
        }
    }

    val listState = rememberLazyListState()
    var fullscreen by remember { mutableStateOf(false) }
    var chromeVisible by remember { mutableStateOf(false) }
    var autoScrollPlaying by remember { mutableStateOf(false) }
    var showDisplaySheet by remember { mutableStateOf(false) }
    var showBookmarkSheet by remember { mutableStateOf(false) }

    val majelisIndex = majelis?.readingIds?.indexOf(reading.id) ?: -1
    val hasPrev = majelis != null && majelisIndex > 0
    val hasNext = majelis != null && majelisIndex in 0 until (majelis?.readingIds?.lastIndex ?: -1)

    LaunchedEffect(reading.id) {
        onRecordOpened(reading.id)
        autoScrollPlaying = false
        showBookmarkSheet = false
        showDisplaySheet = false
        chromeVisible = false
        listState.scrollToItem(0)
    }

    BackHandler {
        if (fullscreen) {
            fullscreen = false
            chromeVisible = false
        } else {
            onBack()
        }
    }

    DisposableEffect(fullscreen) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            if (fullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(prefs.keepScreenOn) {
        val window = activity?.window
        if (prefs.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(autoScrollPlaying, prefs.autoScrollSpeed, reading.id) {
        if (!autoScrollPlaying) return@LaunchedEffect
        val pixelsPerSecond = with(density) { 30.dp.toPx() } * prefs.autoScrollSpeed
        var lastFrameNanos = withFrameNanos { it }
        while (autoScrollPlaying) {
            val nowNanos = withFrameNanos { it }
            val dtSeconds = ((nowNanos - lastFrameNanos).coerceIn(0L, 100_000_000L)) / 1_000_000_000f
            lastFrameNanos = nowNanos
            val delta = pixelsPerSecond * dtSeconds
            if (delta > 0f) {
                val consumed = listState.scrollBy(delta)
                if (consumed == 0f && !listState.canScrollForward) {
                    autoScrollPlaying = false
                }
            }
        }
    }

    val firstVisibleIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    val currentPassageIndex by remember(blocks) {
        derivedStateOf { currentPassageForBlock(firstVisibleIndex, blocks) }
    }
    val currentPassage = blocks.firstOrNull {
        it is ReaderBlock.PassageItem && it.flatIndex == currentPassageIndex
    } as? ReaderBlock.PassageItem

    CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (fullscreen) Modifier else Modifier.systemBarsPadding()),
        ) {
            if (!fullscreen) {
                ReaderTopBar(
                    title = reading.title,
                    subtitle = if (majelis != null) {
                        "Majelis ${majelis.listName} · ${majelisIndex + 1} dari ${majelis.readingIds.size}"
                    } else {
                        "${reading.category.label} · ${reading.author}"
                    },
                    isFavorite = isFavorite,
                    hasBookmarks = bookmarks.isNotEmpty(),
                    onBack = onBack,
                    onToggleFavorite = { onToggleFavorite(reading.id) },
                    onOpenBookmarks = { showBookmarkSheet = true },
                    onEnterFullscreen = {
                        fullscreen = true
                        chromeVisible = false
                    },
                )
                if (bookmarks.isNotEmpty()) {
                    BookmarkResumeBar(
                        bookmark = bookmarks.first(),
                        onJump = {
                            autoScrollPlaying = false
                            scope.launch {
                                listState.animateScrollToItem(
                                    blockIndexByPassage[bookmarks.first().passageIndex] ?: 0
                                )
                            }
                        },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(fullscreen) {
                        awaitPointerEventScope {
                            var downPosition: Offset? = null
                            var movedBeyondSlop = false
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull() ?: continue
                                when (event.type) {
                                    PointerEventType.Press -> {
                                        if (autoScrollPlaying) autoScrollPlaying = false
                                        downPosition = change.position
                                        movedBeyondSlop = false
                                    }
                                    PointerEventType.Move -> {
                                        val start = downPosition
                                        if (start != null &&
                                            (change.position - start).getDistance() > viewConfiguration.touchSlop
                                        ) {
                                            movedBeyondSlop = true
                                        }
                                    }
                                    PointerEventType.Release -> {
                                        val start = downPosition
                                        if (fullscreen && start != null && !movedBeyondSlop) {
                                            chromeVisible = !chromeVisible
                                        }
                                        downPosition = null
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    },
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .farFajrMirrorSource(pageMirror),
                    contentPadding = PaddingValues(
                        start = FarFajrSpacing.ScreenMargin,
                        end = FarFajrSpacing.ScreenMargin,
                        top = if (fullscreen) FarFajrSpacing.Xxl else FarFajrSpacing.Xs,
                        bottom = if (fullscreen) 96.dp else 168.dp,
                    ),
                ) {
                    items(
                        items = blocks,
                        key = { block ->
                            when (block) {
                                ReaderBlock.Header -> "header"
                                is ReaderBlock.SectionHeader -> "section-${block.index}"
                                is ReaderBlock.PassageItem -> "passage-${block.flatIndex}"
                                ReaderBlock.SourceFooter -> "footer"
                            }
                        },
                    ) { block ->
                        when (block) {
                            ReaderBlock.Header -> ReaderHeader(reading = reading)
                            is ReaderBlock.SectionHeader -> {
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textSecondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = FarFajrSpacing.Xs, bottom = FarFajrSpacing.Md),
                                )
                            }
                            is ReaderBlock.PassageItem -> PassageBlock(
                                passage = block.passage,
                                mode = prefs.displayMode,
                                styles = textStyles,
                            )
                            ReaderBlock.SourceFooter -> SourceFooterCard(
                                reading = reading,
                                info = packageInfo,
                            )
                        }
                    }
                }
            }
        }

        if (!fullscreen) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = FarFajrSpacing.ScreenMargin,
                        end = FarFajrSpacing.ScreenMargin,
                        bottom = FarFajrSpacing.Md,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
            ) {
                if (autoScrollPlaying) {
                    SpeedControlRow(
                        speed = prefs.autoScrollSpeed,
                        onSpeedChange = { speed ->
                            onUpdateReaderPreferences { it.copy(autoScrollSpeed = speed) }
                        },
                    )
                }
                ReaderControlBar(
                    autoScrollPlaying = autoScrollPlaying,
                    onToggleAutoScroll = {
                        if (!autoScrollPlaying) chromeVisible = false
                        autoScrollPlaying = !autoScrollPlaying
                    },
                    onOpenDisplaySheet = { showDisplaySheet = true },
                    majelisPosition = if (majelis != null) {
                        "${majelisIndex + 1}/${majelis.readingIds.size}"
                    } else {
                        null
                    },
                    hasPrev = hasPrev,
                    hasNext = hasNext,
                    onPrev = {
                        if (majelis != null && hasPrev) {
                            autoScrollPlaying = false
                            onOpenReading(majelis.readingIds[majelisIndex - 1])
                        }
                    },
                    onNext = {
                        if (majelis != null && hasNext) {
                            autoScrollPlaying = false
                            onOpenReading(majelis.readingIds[majelisIndex + 1])
                        }
                    },
                )
            }
        }

        if (fullscreen && chromeVisible) {
            FullscreenExitPill(
                onExit = {
                    fullscreen = false
                    chromeVisible = false
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = FarFajrSpacing.Xl, start = FarFajrSpacing.Xl),
            )
        }
    }
    }

    if (showDisplaySheet) {
        ReaderDisplaySheet(
            prefs = prefs,
            onUpdate = onUpdateReaderPreferences,
            onDismiss = { showDisplaySheet = false },
        )
    }

    if (showBookmarkSheet) {
        BookmarkSheet(
            bookmarks = bookmarks,
            currentPassage = currentPassage,
            onSaveCurrent = { item ->
                onSaveBookmark(
                    SholawatBookmark(
                        readingId = reading.id,
                        passageIndex = item.flatIndex,
                        sectionTitle = item.sectionTitle,
                        preview = truncatePreview(item.passage.translation),
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                )
            },
            onRemove = { bookmark -> onRemoveBookmark(reading.id, bookmark.passageIndex) },
            onJump = { bookmark ->
                showBookmarkSheet = false
                autoScrollPlaying = false
                scope.launch {
                    listState.animateScrollToItem(
                        blockIndexByPassage[bookmark.passageIndex] ?: 0
                    )
                }
            },
            onDismiss = { showBookmarkSheet = false },
        )
    }
}

@Composable
private fun ReaderMissingScreen(onBack: () -> Unit) {
    val colors = FarFajrTheme.colors
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding(),
    ) {
        FarFajrSubpageTopBar(title = "Buku Sholawat", onBack = onBack)
        FarFajrEmptyState(
            icon = FarFajrIcons.Book,
            title = "Bacaan tidak ditemukan",
            description = "Bacaan ini tidak ada di paket konten terbaru.",
            actionLabel = "Kembali ke katalog",
            onAction = onBack,
            modifier = Modifier.padding(top = FarFajrSpacing.Huge),
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
