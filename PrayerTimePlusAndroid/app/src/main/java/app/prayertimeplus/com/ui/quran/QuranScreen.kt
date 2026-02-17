package app.prayertimeplus.com.ui.quran

import androidx.activity.compose.BackHandler
import java.text.SimpleDateFormat
import java.util.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import android.widget.Toast
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prayertimeplus.com.R
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import app.prayertimeplus.com.QuranViewModel
import app.prayertimeplus.com.QuranUiEvent
import app.prayertimeplus.com.ui.components.AppHeader
import app.prayertimeplus.com.data.SurahData
import app.prayertimeplus.com.data.QuranVerseEntity

enum class QuranViewMode {
    LIST, DETAIL, SETTINGS, BOOKMARKS
}

val uthmanicFontFamily = FontFamily(
    Font(R.font.uthmanic_hafs_v22)
)

val indopakFontFamily = FontFamily(
    Font(R.font.indopak)
)

val surahNamesFontFamily = FontFamily(
    Font(R.font.surah_name_v4)
)

@Composable
fun QuranScreen(
    modifier: Modifier = Modifier,
    viewModel: QuranViewModel = viewModel(),
    onDetailVisibilityChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val lastReadSurah by viewModel.lastReadSurah.collectAsState()
    var viewMode by remember { mutableStateOf(QuranViewMode.LIST) }
    var selectedSurahIndex by remember { mutableStateOf<Int?>(null) } 
    var previousViewMode by remember { mutableStateOf<QuranViewMode>(QuranViewMode.LIST) }
    var pendingScrollAya by remember { mutableStateOf<Int?>(null) }
    
    // Hoisted states for persistence
    val surahListState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }

    // Auto-open last read removed as per requirements. 
    // Navigation now handled via manual bookmarks menu.

    LaunchedEffect(selectedSurahIndex, viewMode) {
        onDetailVisibilityChanged(selectedSurahIndex != null || viewMode == QuranViewMode.SETTINGS || viewMode == QuranViewMode.BOOKMARKS)
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is QuranUiEvent.OpenUrl -> uriHandler.openUri(event.url)
                is QuranUiEvent.ShowMessage -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BackHandler(enabled = viewMode != QuranViewMode.LIST) {
        if (viewMode == QuranViewMode.SETTINGS || viewMode == QuranViewMode.BOOKMARKS) {
            viewMode = previousViewMode
        } else if (viewMode == QuranViewMode.DETAIL) {
            selectedSurahIndex = null
            pendingScrollAya = null
            viewMode = QuranViewMode.LIST
        }
    }

    Box(modifier = modifier) {
        when (viewMode) {
            QuranViewMode.DETAIL -> {
                val safeIndex = selectedSurahIndex
                val surahList by viewModel.surahList.collectAsState()
                if (safeIndex != null && safeIndex < surahList.size) {
                    val surahNumber = safeIndex + 1
                    QuranDetailView(
                        surahNumber = surahNumber,
                        surahName = surahList[safeIndex].name,
                        viewModel = viewModel,
                        initialAya = pendingScrollAya,
                        onBack = { 
                            selectedSurahIndex = null 
                            viewMode = QuranViewMode.LIST
                            pendingScrollAya = null
                        },
                        onOpenSettings = {
                            previousViewMode = QuranViewMode.DETAIL
                            viewMode = QuranViewMode.SETTINGS
                        }
                    )
                } else {
                    viewMode = QuranViewMode.LIST
                }
            }
            QuranViewMode.SETTINGS -> {
                val translations by viewModel.translations.collectAsState()
                val selectedTranslationIds by viewModel.selectedTranslationIds.collectAsState()
                val downloadingIds by viewModel.downloadingIds.collectAsState()
                val downloadProgress by viewModel.downloadProgress.collectAsState()
                val showTranslation by viewModel.showTranslation.collectAsState()
                val arabicFontSize by viewModel.arabicFontSize.collectAsState()

                val arabicFont by viewModel.arabicFont.collectAsState()
                
                QuranSettingsSubView(
                    translations = translations,
                    selectedIds = selectedTranslationIds,
                    downloadingIds = downloadingIds,
                    downloadProgress = downloadProgress,
                    showTranslation = showTranslation,
                    fontSize = arabicFontSize,
                    selectedFont = arabicFont,
                    onToggle = { viewModel.toggleTranslation(it) },
                    onToggleShowTranslation = { viewModel.toggleShowTranslation() },
                    onFontSizeChange = { viewModel.updateFontSize(it) },
                    onFontChange = { viewModel.updateArabicFont(it) },
                    onDownload = { viewModel.downloadTranslation(it) },
                    onResetCache = { viewModel.clearQuranCache() },
                    onBack = { viewMode = previousViewMode }
                )
            }
            QuranViewMode.LIST -> {
                QuranListView(
                    viewModel = viewModel,
                    surahListState = surahListState,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onSurahClick = { index -> 
                        selectedSurahIndex = index 
                        pendingScrollAya = null
                        viewMode = QuranViewMode.DETAIL
                    },
                    onOpenSettings = {
                        previousViewMode = QuranViewMode.LIST
                        viewMode = QuranViewMode.SETTINGS
                    },
                    onOpenBookmarks = {
                        previousViewMode = QuranViewMode.LIST
                        viewMode = QuranViewMode.BOOKMARKS
                    }
                )
            }
            QuranViewMode.BOOKMARKS -> {
                val bookmarks by viewModel.bookmarks.collectAsState()
                val scope = rememberCoroutineScope()
                QuranBookmarksSubView(
                    bookmarks = bookmarks,
                    onSelect = { surahEntry ->
                        val parts = surahEntry.split(":")
                        if (parts.size >= 2) {
                            selectedSurahIndex = parts[0].toInt() - 1
                            pendingScrollAya = parts[1].toInt()
                            viewMode = QuranViewMode.DETAIL
                        }
                    },
                    onRemove = { viewModel.removeBookmark(it) },
                    onBack = { viewMode = previousViewMode }
                )
            }
        }
    }
    
}

@Composable
fun QuranNumberBadge(
    number: Int,
    badgeSize: Dp = 42.dp
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    val arabicDigits = number.toString().map { digit ->
        (digit.code + (0x0660 - '0'.code)).toChar()
    }.joinToString("")

    val fontSize = if (badgeSize < 40.dp) 24.sp else 32.sp

    Box(
        modifier = Modifier.size(badgeSize),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = arabicDigits,
            fontSize = fontSize,
            lineHeight = fontSize,
            color = primaryColor,
            fontFamily = uthmanicFontFamily,
            textAlign = TextAlign.Center,
            style = LocalTextStyle.current.copy(
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            modifier = Modifier
                .wrapContentSize(Alignment.Center)
                // ⭐ optical centering
                .offset(y = -(badgeSize * 0.09f))
        )
    }
}


@Composable
fun SurahListItem(
    metadata: app.prayertimeplus.com.data.SurahMetadata,
    onClick: () -> Unit,
    isSelected: Boolean = false
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick() },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            QuranNumberBadge(number = metadata.number, badgeSize = 48.dp)
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        text = metadata.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (metadata.type == "Meccan") "🕋" else "🕌",
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = metadata.meaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                Text(
                    text = "${metadata.verseCount} Ayat",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            
            Text(
                text = "surah${metadata.number.toString().padStart(3, '0')}",
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = surahNamesFontFamily,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahListContent(
    surahList: List<app.prayertimeplus.com.data.SurahMetadata>,
    searchQuery: String,
    onSurahClick: (Int) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
    selectedSurahIndex: Int? = null,
    topPadding: Dp = 0.dp
) {
    val filteredSurahs = remember(searchQuery, surahList) {
        surahList.filter { 
            it.name.contains(searchQuery, ignoreCase = true) || 
            it.meaning.contains(searchQuery, ignoreCase = true) 
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding, bottom = 16.dp)
    ) {
        items(filteredSurahs) { metadata ->
            SurahListItem(
                metadata = metadata,
                onClick = { onSurahClick(metadata.number - 1) },
                isSelected = selectedSurahIndex == (metadata.number - 1)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranListView(
    viewModel: QuranViewModel,
    surahListState: androidx.compose.foundation.lazy.LazyListState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSurahClick: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit
) {
    val density = LocalDensity.current
    val searchBarHeight = 100.dp
    val searchBarHeightPx = with(density) { searchBarHeight.toPx() }
    val searchBarOffsetHeightPx = remember { mutableStateOf(0f) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val newOffset = searchBarOffsetHeightPx.value + delta
                searchBarOffsetHeightPx.value = newOffset.coerceIn(-searchBarHeightPx, 0f)
                return Offset.Zero
            }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(nestedScrollConnection),
        topBar = {
            AppHeader(
                title = "Al-Quran",
                actions = {
                    IconButton(onClick = onOpenBookmarks) {
                        Icon(Icons.Default.Book, contentDescription = "Bookmarks", tint = Color.White)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Translations", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFFFCFCFC))
        ) {
            val surahList by viewModel.surahList.collectAsState()
            SurahListContent(
                surahList = surahList,
                searchQuery = searchQuery,
                onSurahClick = onSurahClick,
                listState = surahListState,
                topPadding = searchBarHeight
            )
            
            // Card-style Search Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(x = 0, y = searchBarOffsetHeightPx.value.roundToInt()) }
                    .padding(16.dp)
                    .zIndex(1f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color.Gray
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    TextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search Surah or Meaning...") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear",
                                tint = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranDetailView(
    surahNumber: Int,
    surahName: String,
    viewModel: QuranViewModel,
    initialAya: Int? = null,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val surahList by viewModel.surahList.collectAsState()
    val surahMetadata = remember(surahNumber, surahList) { 
        if (surahNumber <= surahList.size) surahList[surahNumber - 1] else SurahData.surahs[surahNumber - 1]
    }
    val surahDisplayName = "${surahMetadata.number}. ${surahMetadata.name}"
    val versesMap by viewModel.currentVersesMap.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    val translations by viewModel.translations.collectAsState()
    val selectedTranslationIds by viewModel.selectedTranslationIds.collectAsState()
    val downloadingIds by viewModel.downloadingIds.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()
    val arabicFontSize by viewModel.arabicFontSize.collectAsState()
    val arabicFont by viewModel.arabicFont.collectAsState()

    var lastAyaLoaded by remember(surahNumber) { 
        mutableStateOf(if (initialAya != null) (initialAya + 10).coerceAtLeast(20) else 20) 
    } 
    var hasScrolledToInitial by remember(surahNumber, initialAya) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    
    // Header hiding logic
    val density = LocalDensity.current
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val toolbarHeight = 56.dp + statusBarPadding + 16.dp // 56dp Row + status bar + vertical padding (8dp * 2)
    val toolbarHeightPx = with(density) { toolbarHeight.toPx() }
    val toolbarOffsetHeightPx = remember { mutableStateOf(0f) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val newOffset = toolbarOffsetHeightPx.value + delta
                toolbarOffsetHeightPx.value = newOffset.coerceIn(-toolbarHeightPx, 0f)
                return Offset.Zero
            }
        }
    }

    val shouldLoadMore = remember {
        derivedStateOf {
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()
            lastVisibleItem != null && lastVisibleItem.index >= listState.layoutInfo.totalItemsCount - 3
        }
    }

    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value && !isLoading) {
            lastAyaLoaded += 20
        }
    }

    LaunchedEffect(surahNumber, lastAyaLoaded, selectedTranslationIds) {
        viewModel.loadSurah(surahNumber, toAya = lastAyaLoaded)
    }

    LaunchedEffect(versesMap) {
        if (!hasScrolledToInitial && initialAya != null && versesMap.containsKey(initialAya)) {
            val ayaList = versesMap.keys.toList().sorted()
            val index = ayaList.indexOf(initialAya)
            if (index >= 0) {
                hasScrolledToInitial = true
                listState.animateScrollToItem(index)
            }
        }
    }

    val sheetState = rememberModalBottomSheetState()
    var showBottomSheet by remember { mutableStateOf(false) }
    var selectedVerseForActions by remember { mutableStateOf<Pair<Int, List<QuranVerseEntity>>?>(null) }
    val clipboardManager = LocalClipboardManager.current

    if (showBottomSheet && selectedVerseForActions != null) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = sheetState,
            containerColor = Color.Transparent,
            dragHandle = null,
            scrimColor = Color.Black.copy(alpha = 0.4f)
        ) {
            VerseActionBottomSheet(
                surahNumber = surahNumber,
                surahName = surahName,
                ayaNumber = selectedVerseForActions!!.first,
                verses = selectedVerseForActions!!.second,
                isBookmarked = bookmarks.any { it.startsWith("$surahNumber:${selectedVerseForActions!!.first}:") },
                onBookmark = {
                    viewModel.toggleBookmark(surahNumber, selectedVerseForActions!!.first, surahName)
                    showBottomSheet = false
                },
                onCopyVerse = {
                    val arabicText = selectedVerseForActions!!.second.first().arabicText
                    val copyText = "$arabicText\n\n($surahName ${surahNumber}:${selectedVerseForActions!!.first})"
                    clipboardManager.setText(AnnotatedString(copyText))
                    Toast.makeText(context, "Arabic text copied", Toast.LENGTH_SHORT).show()
                    showBottomSheet = false
                },
                onCopyTranslation = {
                    val translationText = selectedVerseForActions!!.second
                        .filter { it.translationId != "arabic_base" }
                        .map { verse ->
                            val name = translations.find { it.id == verse.translationId }?.name ?: verse.translationId
                            "$name: ${verse.translationText}"
                        }.joinToString("\n")
                    val copyText = "$translationText\n\n($surahName ${surahNumber}:${selectedVerseForActions!!.first})"
                    clipboardManager.setText(AnnotatedString(copyText))
                    Toast.makeText(context, "Translation copied", Toast.LENGTH_SHORT).show()
                    showBottomSheet = false
                }
            )
        }
    }

    Scaffold(
        topBar = { /* Header moved to body for scroll-aware offset */ },
        modifier = Modifier.nestedScroll(nestedScrollConnection)
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            // AppHeader placed here to allow dynamic offset
            Box(
                modifier = Modifier
                    .offset { IntOffset(x = 0, y = toolbarOffsetHeightPx.value.roundToInt()) }
                    .zIndex(1f)
            ) {
                AppHeader(
                    title = surahDisplayName,
                    onBack = onBack,
                    titleContent = {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(
                                text = surahDisplayName,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "surah${surahMetadata.number.toString().padStart(3, '0')}",
                                fontFamily = surahNamesFontFamily,
                                fontSize = 24.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "Translations", tint = Color.White)
                        }
                    }
                )
            }

            if (isLoading && versesMap.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(androidx.compose.ui.Alignment.Center))
            } else if (error != null && versesMap.isEmpty()) {
                Text(
                    text = error!!,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.Center)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(top = toolbarHeight, bottom = 12.dp)
                ) {
                    if (surahNumber != 9) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.bismillah),
                                    contentDescription = "Bismillah",
                                    modifier = Modifier.width(200.dp),
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    val ayaList = versesMap.keys.toList().sorted()
                    items(ayaList) { aya ->
                        val versesForAya = versesMap[aya] ?: emptyList()
                        if (versesForAya.isNotEmpty()) {
                            VerseItem(
                                aya = aya, 
                                verses = versesForAya,
                                showTranslation = showTranslation,
                                arabicFontSize = arabicFontSize,
                                arabicFont = arabicFont,
                                onClick = {
                                    selectedVerseForActions = aya to versesForAya
                                    showBottomSheet = true
                                }
                            )
                        }
                    }
                    
                    if (isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VerseItem(
    aya: Int, 
    verses: List<QuranVerseEntity>,
    showTranslation: Boolean,
    arabicFontSize: Int,
    arabicFont: String,
    onClick: () -> Unit
) {
    val fontFamily = when (arabicFont) {
        "indopak" -> indopakFontFamily
        else -> uthmanicFontFamily
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.Top
        ) {
            // Ayah number with same icon as surah numbering
            // Ayah number with same icon as surah numbering
            QuranNumberBadge(number = aya, badgeSize = 54.dp)
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Text(
                text = verses.first().arabicText,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                fontFamily = fontFamily,
                fontSize = arabicFontSize.sp,
                lineHeight = (arabicFontSize * 1.8).sp,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        // Translations
        if (showTranslation) {
            verses.forEach { verse ->
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        text = verse.translationText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.DarkGray,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!verse.footnotes.isNullOrBlank() && verse.footnotes.trim().isNotEmpty()) {
                        Text(
                            text = "Footnote: ${verse.footnotes}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VerseActionBottomSheet(
    surahNumber: Int,
    surahName: String,
    ayaNumber: Int,
    verses: List<QuranVerseEntity>,
    isBookmarked: Boolean,
    onBookmark: () -> Unit,
    onCopyVerse: () -> Unit,
    onCopyTranslation: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        color = Color.White,
        tonalElevation = 8.dp,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                QuranNumberBadge(number = ayaNumber, badgeSize = 32.dp)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = surahName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Verse $ayaNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Actions
            Column(modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { 
                        Text(
                            if (isBookmarked) "Remove Bookmark" else "Add Bookmark",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        ) 
                    },
                    leadingContent = { 
                        Icon(
                            if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkAdd, 
                            contentDescription = null,
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        ) 
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onBookmark() }
                )
                
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f)
                )
                
                ListItem(
                    headlineContent = { 
                        Text(
                            "Copy Verse",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        ) 
                    },
                    leadingContent = { 
                        Icon(
                            Icons.Default.ContentCopy, 
                            contentDescription = null, 
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        ) 
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onCopyVerse() }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f)
                )

                ListItem(
                    headlineContent = { 
                        Text(
                            "Copy Translation",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        ) 
                    },
                    leadingContent = { 
                        Icon(
                            Icons.Default.Translate, 
                            contentDescription = null, 
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        ) 
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onCopyTranslation() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranSettingsSubView(
    translations: List<app.prayertimeplus.com.network.TranslationItem>,
    selectedIds: List<String>,
    downloadingIds: Set<String>,
    downloadProgress: Float?,
    showTranslation: Boolean,
    fontSize: Int,
    selectedFont: String,
    onToggle: (String) -> Unit,
    onToggleShowTranslation: () -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onFontChange: (String) -> Unit,
    onDownload: (String) -> Unit,
    onResetCache: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            AppHeader(
                title = "Translation Settings",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (downloadProgress != null) {
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer
                )
                Text(
                    text = "Downloading Arabic base... ${(downloadProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            ListItem(
                headlineContent = { Text("Show Translation") },
                supportingContent = { Text("Hide or show translation text in the reader") },
                trailingContent = {
                    Switch(
                        checked = showTranslation,
                        onCheckedChange = { onToggleShowTranslation() }
                    )
                },
                modifier = Modifier.clickable { onToggleShowTranslation() }
            )
            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Arabic Font Size (${fontSize}sp)") },
                supportingContent = {
                    Slider(
                        value = fontSize.toFloat(),
                        onValueChange = { onFontSizeChange(it.toInt()) },
                        valueRange = 16f..48f,
                        steps = 32
                    )
                }
            )
            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Arabic Font") },
                supportingContent = {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFont == "uthmanic",
                            onClick = { onFontChange("uthmanic") },
                            label = { Text("Uthmanic") }
                        )
                        FilterChip(
                            selected = selectedFont == "indopak",
                            onClick = { onFontChange("indopak") },
                            label = { Text("IndoPak") }
                        )
                    }
                }
            )
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                items(translations) { item ->
                    ListItem(
                        headlineContent = { Text(item.name) },
                        supportingContent = { Text(item.language) },
                        leadingContent = {
                            Checkbox(
                                checked = selectedIds.contains(item.id),
                                onCheckedChange = { onToggle(item.id) }
                            )
                        },
                        trailingContent = {
                            if (downloadingIds.contains(item.id)) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else if (!item.isDownloaded) {
                                IconButton(onClick = { onDownload(item.id) }) {
                                    Icon(Icons.Default.Download, contentDescription = "Download")
                                }
                            } else {
                                Icon(Icons.Default.Check, contentDescription = "Downloaded", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        modifier = Modifier.clickable { onToggle(item.id) }
                    )
                    HorizontalDivider()
                }
            }
            
            Button(
                onClick = onResetCache,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Reset Quran Cache")
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranBookmarksSubView(
    bookmarks: List<String>,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    Scaffold(
        topBar = {
            AppHeader(
                title = "Bookmarks",
                onBack = onBack
            )
        }
    ) { padding ->
        if (bookmarks.isEmpty()) {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "The best among you are those who learn the Quran and teach it.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Start your journey by adding bookmarks while reading.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        } else {
            var entryToDelete by remember { mutableStateOf<String?>(null) }

            if (entryToDelete != null) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { entryToDelete = null },
                    title = { Text("Delete Bookmark") },
                    text = { Text("Are you sure you want to remove this bookmark?") },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                entryToDelete?.let { onRemove(it) }
                                entryToDelete = null
                            }
                        ) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { entryToDelete = null }) {
                            Text("Cancel")
                        }
                    },
                    containerColor = Color.White,
                    textContentColor = Color.Black,
                    titleContentColor = Color.Black
                )
            }

            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(bookmarks) { entry ->
                    val parts = entry.split(":")
                    if (parts.size >= 4) {
                        val surahNum = parts[0].toIntOrNull() ?: 1
                        val ayaNum = parts[1]
                        val timestamp = parts[3].toLongOrNull() ?: 0L
                        val dateStr = dateFormat.format(Date(timestamp))
                        
                        val metadata = SurahData.surahs[surahNum - 1]

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { onSelect(entry) },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                QuranNumberBadge(number = surahNum, badgeSize = 48.dp)
                                
                                Spacer(modifier = Modifier.width(16.dp))
                                
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = metadata.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = "Aya $ayaNum • $dateStr",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = metadata.meaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                }
                                
                                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                    Text(
                                        text = "surah${metadata.number.toString().padStart(3, '0')}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontFamily = surahNamesFontFamily,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    IconButton(
                                        onClick = { entryToDelete = entry },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline, 
                                            contentDescription = "Remove", 
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
