package id.far.diqot.feature.sholawat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.LocalDiqotPageMirror
import id.far.diqot.core.designsystem.components.diqotMirrorSource
import id.far.diqot.core.designsystem.components.rememberDiqotPageMirror
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.nativebridge.SholawatPackageInfo
import id.far.diqot.core.nativebridge.SholawatReadingDetail
import id.far.diqot.core.nativebridge.SholawatReadingSummary
import id.far.diqot.core.sholawat.ReaderPreferences
import id.far.diqot.core.sholawat.SholawatBookmark
import id.far.diqot.core.sholawat.SholawatUserState
import id.far.diqot.core.sholawat.readerQueueIdsFor
import id.far.diqot.core.sholawat.readerSuggestions
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun ReaderScreen(
    reading: SholawatReadingDetail?,
    originalTitle: String,
    catalogReadings: List<SholawatReadingSummary>,
    packageInfo: SholawatPackageInfo,
    userState: SholawatUserState,
    session: ReaderSession?,
    onBack: () -> Unit,
    onOpenReading: (String, ReaderSession?) -> Unit,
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

    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pageMirror = rememberDiqotPageMirror()
    val density = LocalDensity.current
    val edgeGuardPx = remember(density) { with(density) { 24.dp.toPx() } }
    val swipeThresholdPx = remember(density) { with(density) { 72.dp.toPx() } }

    val storedPrefs = userState.readerPreferences
    val isKumpulanMode = session?.isKumpulan == true
    val prefs = remember(storedPrefs, isKumpulanMode) {
        if (isKumpulanMode) storedPrefs.forMajelisMode() else storedPrefs
    }
    val isFavorite = userState.isFavorite(reading.id)
    val bookmarks = userState.bookmarksFor(reading.id)
    val textStyles = rememberReaderTextStyles(prefs)

    val blocks = remember(reading) { buildReaderBlocks(reading) }
    val tocSections = remember(reading) {
        reading.sections.mapIndexed { index, section ->
            TocSectionItem(index = index, title = section.title, passageCount = section.passages.size)
        }
    }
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
    var showDisplaySheet by remember { mutableStateOf(false) }
    var showBookmarkSheet by remember { mutableStateOf(false) }
    var showTocSheet by remember { mutableStateOf(false) }
    var showSourceSheet by remember { mutableStateOf(false) }

    val sessionIndex = session?.readingIds?.indexOf(reading.id) ?: -1
    val hasPrev = session != null && sessionIndex > 0
    val hasNext = session != null && sessionIndex >= 0 && sessionIndex < session.readingIds.lastIndex
    val sessionPosition = if (session != null && sessionIndex >= 0 && session.readingIds.size > 1) {
        "${sessionIndex + 1}/${session.readingIds.size}"
    } else {
        null
    }

    val suggestions = remember(
        reading.id,
        reading.kind,
        reading.jenis,
        session?.readingIds,
        isKumpulanMode,
        catalogReadings,
        userState.customReadings,
        userState.editedTitles,
    ) {
        readerSuggestions(
            currentId = reading.id,
            currentKind = reading.kind,
            currentJenis = reading.jenis,
            queueIds = session?.readingIds.orEmpty(),
            catalogSummaries = catalogReadings,
            customReadings = userState.customReadings,
            editedTitles = userState.editedTitles,
            includeFallback = !isKumpulanMode,
        )
    }

    fun openNext(nextId: String) {
        val current = session
        val nextSession = when {
            current != null && nextId in current.readingIds -> current
            current != null && (current.readingIds.size > 1 || current.isKumpulan) ->
                current.copy(readingIds = current.readingIds + nextId)
            else -> ReaderSession(
                readingIds = readerQueueIdsFor(
                    kind = reading.kind,
                    jenis = reading.jenis,
                    catalogSummaries = catalogReadings,
                    customReadings = userState.customReadings,
                    currentId = nextId,
                    editedTitles = userState.editedTitles,
                ),
            )
        }
        onOpenReading(nextId, nextSession)
    }

    LaunchedEffect(reading.id) {
        onRecordOpened(reading.id)
        showBookmarkSheet = false
        showDisplaySheet = false
        showTocSheet = false
        showSourceSheet = false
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

    ReaderSystemEffects(
        activity = activity,
        view = view,
        fullscreen = fullscreen,
        keepScreenOn = prefs.keepScreenOn,
    )

    val firstVisibleIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    val currentPassageIndex by remember(blocks) {
        derivedStateOf { currentPassageForBlock(firstVisibleIndex, blocks) }
    }
    val currentPassage = blocks.firstOrNull {
        it is ReaderBlock.PassageItem && it.flatIndex == currentPassageIndex
    } as? ReaderBlock.PassageItem
    val currentSectionIndex by remember(blocks) {
        derivedStateOf {
            val visibleBlock = firstVisibleIndex.coerceIn(0, blocks.lastIndex.coerceAtLeast(0))
            var active = 0
            blocks.forEachIndexed { blockIndex, block ->
                if (blockIndex <= visibleBlock && block is ReaderBlock.SectionHeader) {
                    active = block.index
                }
            }
            active
        }
    }

    CompositionLocalProvider(LocalDiqotPageMirror provides pageMirror) {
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
                    // Top bar berada di atas area LazyColumn yang direkam mirror halaman; gunakan
                    // CanvasBackdrop kanvas agar tombol kaca tetap memakai pipeline drawBackdrop Kyant0.
                    CompositionLocalProvider(LocalDiqotPageMirror provides null) {
                        ReaderTopBar(
                            title = reading.title,
                            subtitle = if (isKumpulanMode && session != null) {
                                "Kumpulan ${session.listName.orEmpty()} · ${(sessionIndex + 1).coerceAtLeast(1)} dari ${session.readingIds.size}"
                            } else {
                                "${reading.kind.label} · ${reading.author}"
                            },
                            isFavorite = isFavorite,
                            hasBookmarks = bookmarks.isNotEmpty(),
                            onBack = onBack,
                            onToggleFavorite = { onToggleFavorite(reading.id) },
                            onOpenBookmarks = { showBookmarkSheet = true },
                            onOpenToc = { showTocSheet = true },
                        )
                        if (bookmarks.isNotEmpty()) {
                            BookmarkResumeBar(
                                bookmark = bookmarks.first(),
                                onJump = {
                                    scope.launch {
                                        listState.animateScrollToItem(
                                            blockIndexByPassage[bookmarks.first().passageIndex] ?: 0,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(
                            fullscreen,
                            reading.id,
                            hasPrev,
                            hasNext,
                            session?.readingIds,
                            sessionIndex,
                        ) {
                            val widthPx = size.width.toFloat()
                            awaitPointerEventScope {
                                var downPosition: Offset? = null
                                var lastPosition: Offset? = null
                                var movedBeyondSlop = false
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull() ?: continue
                                    when (event.type) {
                                        PointerEventType.Press -> {
                                            downPosition = change.position
                                            lastPosition = change.position
                                            movedBeyondSlop = false
                                        }
                                        PointerEventType.Move -> {
                                            lastPosition = change.position
                                            val start = downPosition
                                            if (start != null &&
                                                (change.position - start).getDistance() > viewConfiguration.touchSlop
                                            ) {
                                                movedBeyondSlop = true
                                            }
                                        }
                                        PointerEventType.Release -> {
                                            val start = downPosition
                                            val end = lastPosition ?: change.position
                                            if (start != null) {
                                                val dx = end.x - start.x
                                                val dy = end.y - start.y
                                                val fromEdge = start.x < edgeGuardPx ||
                                                    start.x > widthPx - edgeGuardPx
                                                val horizontalSwipe = abs(dx) >= swipeThresholdPx &&
                                                    abs(dx) > abs(dy) * 1.5f &&
                                                    !fromEdge
                                                if (horizontalSwipe && session != null) {
                                                    if (dx < 0f && hasNext) {
                                                        onOpenReading(
                                                            session.readingIds[sessionIndex + 1],
                                                            session,
                                                        )
                                                    } else if (dx > 0f && hasPrev) {
                                                        onOpenReading(
                                                            session.readingIds[sessionIndex - 1],
                                                            session,
                                                        )
                                                    }
                                                } else if (fullscreen && !movedBeyondSlop) {
                                                    chromeVisible = !chromeVisible
                                                }
                                            }
                                            downPosition = null
                                            lastPosition = null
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
                            .diqotMirrorSource(pageMirror)
                            .background(colors.canvas),
                        contentPadding = PaddingValues(
                            start = DiqotSpacing.ScreenMargin,
                            end = DiqotSpacing.ScreenMargin,
                            top = if (fullscreen) 96.dp else DiqotSpacing.Xs,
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
                                ReaderBlock.Header -> ReaderHeader(
                                    reading = reading,
                                    arabicFontFamily = rememberReaderArabicFontFamily(prefs),
                                )
                                is ReaderBlock.SectionHeader -> {
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.W400,
                                        ),
                                        color = colors.textSecondary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = DiqotSpacing.Xs, bottom = DiqotSpacing.Md),
                                    )
                                }
                                is ReaderBlock.PassageItem -> PassageBlock(
                                    passage = block.passage,
                                    mode = prefs.displayMode,
                                    styles = textStyles,
                                    baitLayout = prefs.baitLayout,
                                    kashida = prefs.kashida,
                                )
                                ReaderBlock.SourceFooter -> ReaderSourceButton(
                                    onClick = { showSourceSheet = true },
                                    modifier = Modifier.padding(bottom = DiqotSpacing.Xs),
                                )
                            }
                        }
                        if (suggestions.isNotEmpty()) {
                            item(key = "next-for-you") {
                                ReaderNextForYouSection(
                                    suggestions = suggestions,
                                    onOpen = { suggestion -> openNext(suggestion.id) },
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
                            start = DiqotSpacing.ScreenMargin,
                            end = DiqotSpacing.ScreenMargin,
                            bottom = DiqotSpacing.Md,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
                ) {
                    ReaderControlBar(
                        onOpenDisplaySheet = { showDisplaySheet = true },
                        position = sessionPosition,
                        hasPrev = hasPrev,
                        hasNext = hasNext,
                        onPrev = {
                            val current = session
                            if (current != null && hasPrev) {
                                onOpenReading(current.readingIds[sessionIndex - 1], current)
                            }
                        },
                        onNext = {
                            val current = session
                            if (current != null && hasNext) {
                                onOpenReading(current.readingIds[sessionIndex + 1], current)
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
                        .padding(top = DiqotSpacing.Xl, start = DiqotSpacing.Xl),
                )
            }
        }
    }

    if (showDisplaySheet) {
        ReaderDisplaySheet(
            prefs = prefs,
            onUpdate = onUpdateReaderPreferences,
            onEnterFullscreen = {
                showDisplaySheet = false
                fullscreen = true
                chromeVisible = false
            },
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
                    ),
                )
            },
            onRemove = { bookmark -> onRemoveBookmark(reading.id, bookmark.passageIndex) },
            onJump = { bookmark ->
                showBookmarkSheet = false
                scope.launch {
                    listState.animateScrollToItem(blockIndexByPassage[bookmark.passageIndex] ?: 0)
                }
            },
            onDismiss = { showBookmarkSheet = false },
        )
    }

    if (showTocSheet) {
        ReaderTocSheet(
            title = if (reading.kind == SholawatKind.KitabMaulid) "Daftar Isi Kitab" else "Daftar isi",
            sections = tocSections,
            currentSectionIndex = currentSectionIndex,
            onSelect = { sectionIndex ->
                showTocSheet = false
                val target = blocks.indexOfFirst {
                    it is ReaderBlock.SectionHeader && it.index == sectionIndex
                }
                if (target >= 0) {
                    scope.launch { listState.animateScrollToItem(target) }
                }
            },
            onDismiss = { showTocSheet = false },
        )
    }

    if (showSourceSheet) {
        ReaderSourceSheet(
            reading = reading,
            info = packageInfo,
            originalTitle = originalTitle,
            onDismiss = { showSourceSheet = false },
        )
    }
}
