package id.farfajr.feature.sholawat

import androidx.compose.animation.AnimatedContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrEmptyState
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrGlassPillButton
import id.farfajr.core.designsystem.components.FarFajrPopoverActionItem
import id.farfajr.core.designsystem.components.FarFajrPopoverHost
import id.farfajr.core.designsystem.components.FarFajrPopoverHostState
import id.farfajr.core.designsystem.components.FarFajrPopoverMenu
import id.farfajr.core.designsystem.components.FarFajrSearchField
import id.farfajr.core.designsystem.components.FarFajrSubpageTopBar
import id.farfajr.core.designsystem.components.LocalFarFajrPageMirror
import id.farfajr.core.designsystem.components.LocalFarFajrEffects
import id.farfajr.core.designsystem.components.LocalFarFajrPopoverHost
import id.farfajr.core.designsystem.components.farFajrHorizontalSwipe
import id.farfajr.core.designsystem.components.farFajrMirrorSource
import id.farfajr.core.designsystem.components.rememberFarFajrPageMirror
import id.farfajr.core.nativebridge.SholawatJenis
import id.farfajr.core.nativebridge.SholawatKind
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState
import id.farfajr.core.sholawat.buildSholawatList
import id.farfajr.core.sholawat.customReadingMatchesQuery
import id.farfajr.core.sholawat.displayTitle

private enum class TagSheetState { Filter, Manage }

@Composable
fun SholawatLengkapScreen(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    actions: SholawatLibraryActions,
    initialTab: SholawatLengkapTab = SholawatLengkapTab.Semua,
    onBack: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenReading: (String, ReaderSession?) -> Unit,
    onCreateCustomReading: () -> Unit,
    onEditCustomReading: (String) -> Unit,
    onOpenKumpulan: (String) -> Unit,
    onCreateKumpulan: () -> Unit,
    onEditKumpulan: (String) -> Unit,
    onOpenNote: (String?) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val focusManager = LocalFocusManager.current
    val animationsEnabled = LocalFarFajrEffects.current.tab
    BackHandler(onBack = onBack)

    var tabOrdinal by rememberSaveable { mutableIntStateOf(initialTab.ordinal.coerceIn(0, SholawatLengkapTab.entries.lastIndex)) }
    val tab = SholawatLengkapTab.entries.getOrElse(tabOrdinal) { SholawatLengkapTab.Semua }

    var query by remember { mutableStateOf("") }
    var selectedJenis by remember { mutableStateOf<SholawatJenis?>(null) }
    var selectedTagIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var tagSheet by remember { mutableStateOf<TagSheetState?>(null) }
    var actionReadingId by remember { mutableStateOf<String?>(null) }
    var showPlusMenu by remember { mutableStateOf(false) }
    var plusBounds by remember { mutableStateOf(Rect.Zero) }
    val pageMirror = rememberFarFajrPageMirror()
    val popoverHost = remember { FarFajrPopoverHostState() }

    val catalogSholawat = remember(catalog) { catalog.readings(kind = SholawatKind.Sholawat) }
    val catalogById = remember(catalogSholawat) { catalogSholawat.associateBy { it.id } }
    val customById = remember(userState.customReadings) { userState.customReadings.associateBy { it.id } }
    val validTagIds = remember(userState.userTags) { userState.userTags.map { it.id }.toSet() }
    val activeSelectedTagIds = remember(selectedTagIds, validTagIds) { selectedTagIds.intersect(validTagIds) }
    LaunchedEffect(validTagIds) {
        if (selectedTagIds.any { it !in validTagIds }) {
            selectedTagIds = selectedTagIds.intersect(validTagIds)
        }
    }
    val activeSelectedTags = remember(userState.userTags, activeSelectedTagIds) {
        userState.userTags.filter { it.id in activeSelectedTagIds }
    }
    val tagCounts = remember(userState.userTags, userState.readingTags) {
        userState.userTags.associate { tag ->
            tag.id to userState.readingTags.values.count { tag.id in it }
        }
    }
    val tagNames = remember(userState.userTags) { userState.userTags.associate { it.id to it.name } }

    val entries = remember(
        catalog,
        catalogSholawat,
        userState.customReadings,
        userState.readingTags,
        userState.editedTitles,
        query,
        selectedJenis,
        activeSelectedTagIds,
    ) {
        buildSholawatList(
            catalogAllSholawat = catalogSholawat,
            customReadings = userState.customReadings,
            query = query,
            catalogSearch = { catalog.search(it) },
            customSearch = ::customReadingMatchesQuery,
            jenis = selectedJenis,
            selectedTagIds = activeSelectedTagIds,
            readingTags = userState.readingTags,
            editedTitles = userState.editedTitles,
        )
    }
    val queueIds = remember(entries) { entries.map { it.id } }

    val actionTarget = actionReadingId?.let { id ->
        val originalTitle = catalogById[id]?.title ?: customById[id]?.title
        if (originalTitle == null) {
            null
        } else {
            ReadingActionTarget(
                id = id,
                originalTitle = originalTitle,
                displayTitle = displayTitle(originalTitle, id, userState.editedTitles),
                currentAlias = userState.aliasFor(id).orEmpty(),
                isKustom = customById.containsKey(id),
            )
        }
    }
    LaunchedEffect(actionReadingId, actionTarget) {
        if (actionReadingId != null && actionTarget == null) actionReadingId = null
    }

    CompositionLocalProvider(LocalFarFajrPopoverHost provides popoverHost) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
      Box(
          modifier = Modifier
              .fillMaxSize()
              .farFajrMirrorSource(pageMirror)
              .background(colors.canvas)
              .systemBarsPadding(),
      ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FarFajrSubpageTopBar(
                title = "Sholawat Lengkap",
                onBack = onBack,
                trailing = {
                    Box(
                        modifier = Modifier.onGloballyPositioned { coordinates ->
                            plusBounds = coordinates.boundsInRoot()
                        },
                    ) {
                        FarFajrGlassCircleButton(
                            icon = FarFajrIcons.Plus,
                            contentDescription = "Tambah",
                            onClick = { showPlusMenu = !showPlusMenu },
                        )
                    }
                },
            )
            AnimatedContent(
                targetState = tab,
                transitionSpec = { lengkapTabTransition(animationsEnabled) },
                contentKey = { it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .farFajrHorizontalSwipe(
                        onSwipeLeft = {
                            SholawatLengkapTab.entries.getOrNull(tab.ordinal + 1)?.let { next ->
                                showPlusMenu = false
                                tabOrdinal = next.ordinal
                            }
                        },
                        onSwipeRight = {
                            SholawatLengkapTab.entries.getOrNull(tab.ordinal - 1)?.let { prev ->
                                showPlusMenu = false
                                tabOrdinal = prev.ordinal
                            }
                        },
                    ),
                label = "lengkapTab",
            ) { currentTab ->
                when (currentTab) {
                    SholawatLengkapTab.Semua -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = FarFajrSpacing.ScreenMargin,
                                    end = FarFajrSpacing.ScreenMargin,
                                    top = FarFajrSpacing.Sm,
                                    bottom = 96.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
                            ) {
                                item(key = "search-tag") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        FarFajrSearchField(
                                            value = query,
                                            onValueChange = { query = it },
                                            placeholder = "Cari judul atau isi sholawat...",
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(FarFajrSpacing.Sm))
                                        FarFajrGlassPillButton(
                                            text = if (activeSelectedTagIds.isEmpty()) {
                                                "Tag"
                                            } else {
                                                "Tag · ${activeSelectedTagIds.size}"
                                            },
                                            icon = FarFajrIcons.Tag,
                                            onClick = { tagSheet = TagSheetState.Filter },
                                        )
                                    }
                                }
                                item(key = "jenis") {
                                    JenisFilterChips(
                                        selected = selectedJenis,
                                        onSelect = { selectedJenis = it },
                                    )
                                }
                                if (activeSelectedTags.isNotEmpty()) {
                                    item(key = "active-tags") {
                                        ActiveTagChips(
                                            tags = activeSelectedTags,
                                            onRemove = { tagId -> selectedTagIds = selectedTagIds - tagId },
                                            onReset = { selectedTagIds = emptySet() },
                                        )
                                    }
                                }
                                if (entries.isNotEmpty()) {
                                    itemsIndexed(
                                        items = entries,
                                        key = { _, entry -> entry.id },
                                    ) { index, entry ->
                                        val tags = userState.readingTags[entry.id].orEmpty()
                                            .mapNotNull { tagNames[it] }
                                            .take(2)
                                        SholawatLengkapRow(
                                            number = index + 1,
                                            entry = entry,
                                            tags = tags,
                                            isFavorite = entry.id in userState.favorites,
                                            onOpen = {
                                                onOpenReading(
                                                    entry.id,
                                                    ReaderSession(readingIds = queueIds),
                                                )
                                            },
                                            onToggleFavorite = { onToggleFavorite(entry.id) },
                                            onAction = { actionReadingId = entry.id },
                                        )
                                    }
                                } else {
                                    item(key = "empty") {
                                        LengkapEmptyState(
                                            query = query.trim(),
                                            hasActiveTags = activeSelectedTagIds.isNotEmpty(),
                                            selectedJenis = selectedJenis,
                                            onClearSearch = {
                                                query = ""
                                                focusManager.clearFocus()
                                            },
                                            onResetTags = { selectedTagIds = emptySet() },
                                            onClearJenis = { selectedJenis = null },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    SholawatLengkapTab.Kumpulan -> {
                        KumpulanKustomTab(
                            catalog = catalog,
                            userState = userState,
                            actions = actions,
                            onOpenKumpulan = onOpenKumpulan,
                            onEditKumpulan = onEditKumpulan,
                            onOpenNote = onOpenNote,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
      }

      // Tab kaca melayang di luar mirror source agar bisa merefraksi konten daftar di belakangnya.
      CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror) {
          SholawatLengkapTabs(
              selected = tab,
              onSelect = { next ->
                  showPlusMenu = false
                  tabOrdinal = next.ordinal
              },
              modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .navigationBarsPadding()
                  .padding(bottom = FarFajrSpacing.Md),
          )
      }

      FarFajrPopoverMenu(
          expanded = showPlusMenu,
          onDismissRequest = { showPlusMenu = false },
          anchorBounds = plusBounds,
          width = 268.dp,
      ) {
          FarFajrPopoverActionItem(
              icon = FarFajrIcons.Plus,
              title = "Tambah Sholawat",
              subtitle = "Buat teks sholawat kustom baru",
              onClick = {
                  showPlusMenu = false
                  onCreateCustomReading()
              },
          )
          FarFajrPopoverActionItem(
              icon = FarFajrIcons.Edit,
              title = "Buat Catatan",
              subtitle = "Catatan pribadi, bisa dikaitkan ke kumpulan",
              onClick = {
                  showPlusMenu = false
                  onOpenNote(null)
              },
          )
          FarFajrPopoverActionItem(
              icon = FarFajrIcons.Folder,
              title = "Buat Kumpulan",
              subtitle = "Susun daftar bacaan untuk dibaca bersama",
              onClick = {
                  showPlusMenu = false
                  onCreateKumpulan()
              },
          )
      }

      CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror) {
          FarFajrPopoverHost(
              state = popoverHost,
              modifier = Modifier.fillMaxSize(),
          )
      }
    }
    }

    when (tagSheet) {
        TagSheetState.Filter -> TagFilterSheet(
            tags = userState.userTags,
            counts = tagCounts,
            selectedTagIds = activeSelectedTagIds,
            onToggle = { tagId ->
                selectedTagIds = if (tagId in activeSelectedTagIds) {
                    selectedTagIds - tagId
                } else {
                    selectedTagIds + tagId
                }
            },
            onReset = { selectedTagIds = emptySet() },
            onOpenManage = { tagSheet = TagSheetState.Manage },
            onDismiss = { tagSheet = null },
        )
        TagSheetState.Manage -> TagManageSheet(
            tags = userState.userTags,
            counts = tagCounts,
            actions = actions,
            onBack = { tagSheet = TagSheetState.Filter },
        )
        null -> Unit
    }

    actionTarget?.let { target ->
        ReadingActionSheet(
            target = target,
            userState = userState,
            actions = actions,
            onEditCustom = {
                actionReadingId = null
                onEditCustomReading(target.id)
            },
            onDismiss = { actionReadingId = null },
        )
    }
}

@Composable
private fun LengkapEmptyState(
    query: String,
    hasActiveTags: Boolean,
    selectedJenis: SholawatJenis?,
    onClearSearch: () -> Unit,
    onResetTags: () -> Unit,
    onClearJenis: () -> Unit,
) {
    when {
        query.isNotEmpty() -> FarFajrEmptyState(
            icon = FarFajrIcons.Search,
            title = "Belum ada yang cocok",
            description = "Tidak ada bacaan yang cocok dengan \"$query\". Coba kata kunci lain.",
            actionLabel = "Hapus pencarian",
            onAction = onClearSearch,
        )
        hasActiveTags -> FarFajrEmptyState(
            icon = FarFajrIcons.Tag,
            title = "Tidak ada teks dengan kombinasi tag ini",
            description = "Lepas salah satu tag atau reset filter tag untuk melihat bacaan lain.",
            actionLabel = "Reset tag",
            onAction = onResetTags,
        )
        selectedJenis != null -> FarFajrEmptyState(
            icon = FarFajrIcons.Book,
            title = "Belum ada teks ${selectedJenis.label}",
            description = "Edisi konten ini belum memuat bacaan untuk jenis tersebut.",
            actionLabel = "Lihat semua jenis",
            onAction = onClearJenis,
        )
        else -> FarFajrEmptyState(
            icon = FarFajrIcons.Book,
            title = "Belum ada teks sholawat",
            description = "Paket konten belum memuat teks sholawat yang bisa ditampilkan.",
        )
    }
}
