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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prayertimeplus.com.R
import androidx.lifecycle.viewmodel.compose.viewModel
import app.prayertimeplus.com.QuranViewModel
import app.prayertimeplus.com.QuranUiEvent
import app.prayertimeplus.com.data.SurahData
import app.prayertimeplus.com.data.QuranVerseEntity

enum class QuranViewMode {
    LIST, DETAIL, SETTINGS, BOOKMARKS
}

val uthmanicFontFamily = FontFamily(
    Font(R.font.uthmanic_hafs)
)

@Composable
fun QuranScreen(
    modifier: Modifier = Modifier,
    viewModel: QuranViewModel = viewModel(),
    onDetailVisibilityChanged: (Boolean) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val lastReadSurah by viewModel.lastReadSurah.collectAsState()
    var viewMode by remember { mutableStateOf(QuranViewMode.LIST) }
    var selectedSurahIndex by remember { mutableStateOf<Int?>(null) } 
    var previousViewMode by remember { mutableStateOf<QuranViewMode>(QuranViewMode.LIST) }
    var pendingScrollAya by remember { mutableStateOf<Int?>(null) }

    // Auto-open last read removed as per requirements. 
    // Navigation now handled via manual bookmarks menu.

    LaunchedEffect(selectedSurahIndex, viewMode) {
        onDetailVisibilityChanged(selectedSurahIndex != null || viewMode == QuranViewMode.SETTINGS || viewMode == QuranViewMode.BOOKMARKS)
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is QuranUiEvent.OpenUrl -> uriHandler.openUri(event.url)
                is QuranUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    BackHandler(enabled = viewMode != QuranViewMode.LIST) {
        if (viewMode == QuranViewMode.SETTINGS || viewMode == QuranViewMode.BOOKMARKS) {
            viewMode = previousViewMode
        } else if (viewMode == QuranViewMode.DETAIL) {
            selectedSurahIndex = null
            viewMode = QuranViewMode.LIST
        }
    }

    Box(modifier = modifier) {
        when (viewMode) {
            QuranViewMode.DETAIL -> {
                val safeIndex = selectedSurahIndex
                if (safeIndex != null) {
                    val surahNumber = safeIndex + 1
                    QuranDetailView(
                        surahNumber = surahNumber,
                        surahName = SurahData.surahs[safeIndex],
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

                QuranSettingsSubView(
                    translations = translations,
                    selectedIds = selectedTranslationIds,
                    downloadingIds = downloadingIds,
                    downloadProgress = downloadProgress,
                    showTranslation = showTranslation,
                    fontSize = arabicFontSize,
                    onToggle = { viewModel.toggleTranslation(it) },
                    onToggleShowTranslation = { viewModel.toggleShowTranslation() },
                    onFontSizeChange = { viewModel.updateFontSize(it) },
                    onDownload = { viewModel.downloadTranslation(it) },
                    onResetCache = { viewModel.clearQuranCache() },
                    onBack = { viewMode = previousViewMode }
                )
            }
            QuranViewMode.LIST -> {
                QuranListView(
                    viewModel = viewModel,
                    onSurahClick = { index -> 
                        selectedSurahIndex = index 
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
    
    SnackbarHost(hostState = snackbarHostState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahListContent(
    searchQuery: String,
    onSurahClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedSurahIndex: Int? = null
) {
    val filteredSurahs = remember(searchQuery) {
        SurahData.surahs.mapIndexed { index, name -> index to name }
            .filter { it.second.contains(searchQuery, ignoreCase = true) }
    }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(filteredSurahs) { (originalIndex, name) ->
            ListItem(
                headlineContent = { Text(text = "${originalIndex + 1}. $name") },
                modifier = Modifier.clickable { onSurahClick(originalIndex) },
                leadingContent = {
                    Icon(Icons.Default.Book, contentDescription = null)
                },
                colors = if (selectedSurahIndex == originalIndex) {
                    ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                } else ListItemDefaults.colors(),
                trailingContent = {
                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                }
            )
            HorizontalDivider()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranListView(
    viewModel: QuranViewModel,
    onSurahClick: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            QuranHeader(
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
        Column(modifier = Modifier.padding(padding)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search Surah...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
            SurahListContent(
                searchQuery = searchQuery,
                onSurahClick = onSurahClick
            )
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
    val versesMap by viewModel.currentVersesMap.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    val translations by viewModel.translations.collectAsState()
    val selectedTranslationIds by viewModel.selectedTranslationIds.collectAsState()
    val downloadingIds by viewModel.downloadingIds.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()
    val arabicFontSize by viewModel.arabicFontSize.collectAsState()

    var lastAyaLoaded by remember(surahNumber) { 
        mutableStateOf(if (initialAya != null) (initialAya + 10).coerceAtLeast(20) else 20) 
    } 
    val listState = rememberLazyListState()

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
        if (initialAya != null && versesMap.containsKey(initialAya)) {
            val ayaList = versesMap.keys.toList().sorted()
            val index = ayaList.indexOf(initialAya)
            if (index >= 0) {
                listState.animateScrollToItem(index)
            }
        }
    }

    Scaffold(
        topBar = {
            QuranHeader(
                title = surahName,
                onBack = onBack,
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Translations", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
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
                    state = listState
                ) {
                    val ayaList = versesMap.keys.toList().sorted()
                    items(ayaList) { aya ->
                        val versesForAya = versesMap[aya] ?: emptyList()
                        if (versesForAya.isNotEmpty()) {
                            VerseItem(
                                aya = aya, 
                                verses = versesForAya,
                                isBookmarked = bookmarks.any { it.startsWith("$surahNumber:$aya:") },
                                showTranslation = showTranslation,
                                arabicFontSize = arabicFontSize,
                                onBookmark = { viewModel.toggleBookmark(surahNumber, aya, surahName) }
                            )
                            HorizontalDivider()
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
    isBookmarked: Boolean,
    showTranslation: Boolean,
    arabicFontSize: Int,
    onBookmark: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            IconButton(onClick = onBookmark) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkAdd,
                    contentDescription = if (isBookmarked) "Remove Bookmark" else "Bookmark Aya $aya",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = verses.first().arabicText,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                fontFamily = uthmanicFontFamily,
                fontSize = arabicFontSize.sp,
                lineHeight = (arabicFontSize * 1.8).sp
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        
        // Translations
        if (showTranslation) {
            verses.forEach { verse ->
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        text = "${aya}. ${verse.translationText}",
                        style = MaterialTheme.typography.bodyMedium,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranSettingsSubView(
    translations: List<app.prayertimeplus.com.network.TranslationItem>,
    selectedIds: List<String>,
    downloadingIds: Set<String>,
    downloadProgress: Float?,
    showTranslation: Boolean,
    fontSize: Int,
    onToggle: (String) -> Unit,
    onToggleShowTranslation: () -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onDownload: (String) -> Unit,
    onResetCache: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            QuranHeader(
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

@Composable
fun QuranHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(colors.primary, colors.secondary)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
            
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            
            Row(content = actions)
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
            QuranHeader(
                title = "Reading History",
                onBack = onBack
            )
        }
    ) { padding ->
        if (bookmarks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text("No bookmarks yet. Save your progress while reading!")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                items(bookmarks) { entry ->
                    val parts = entry.split(":")
                    if (parts.size >= 4) {
                        val surahNum = parts[0]
                        val ayaNum = parts[1]
                        val surahName = parts[2]
                        val timestamp = parts[3].toLongOrNull() ?: 0L
                        val dateStr = dateFormat.format(Date(timestamp))

                        ListItem(
                            headlineContent = { Text(surahName) },
                            supportingContent = { Text("Aya $ayaNum • $dateStr") },
                            leadingContent = {
                                Icon(Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = {
                                IconButton(onClick = { onRemove(entry) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                                }
                            },
                            modifier = Modifier.clickable { onSelect(entry) }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
