package app.prayertimeplus.com.ui.quran

import androidx.activity.compose.BackHandler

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.prayertimeplus.com.QuranViewModel
import app.prayertimeplus.com.QuranUiEvent
import app.prayertimeplus.com.data.SurahData
import app.prayertimeplus.com.data.QuranVerseEntity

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
    var selectedSurahIndex by remember { mutableStateOf<Int?>(null) } 

    LaunchedEffect(lastReadSurah) {
        val lastRead = lastReadSurah
        if (selectedSurahIndex == null && lastRead != null) {
            selectedSurahIndex = lastRead - 1
        }
    }

    LaunchedEffect(selectedSurahIndex) {
        onDetailVisibilityChanged(selectedSurahIndex != null)
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is QuranUiEvent.OpenUrl -> uriHandler.openUri(event.url)
                is QuranUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (selectedSurahIndex != null) {
        BackHandler {
            selectedSurahIndex = null
        }
    }

    Box(modifier = modifier) {
        val safeIndex = selectedSurahIndex
        if (safeIndex != null) {
            val surahNumber = safeIndex + 1
            QuranDetailView(
                surahNumber = surahNumber,
                surahName = SurahData.surahs[safeIndex],
                viewModel = viewModel,
                onBack = { selectedSurahIndex = null }
            )
        } else {
            QuranListView(
                viewModel = viewModel,
                onSurahClick = { index -> selectedSurahIndex = index }
            )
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
    onSurahClick: (Int) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showTranslationModal by remember { mutableStateOf(false) }
    val translations by viewModel.translations.collectAsState()
    val selectedTranslationIds by viewModel.selectedTranslationIds.collectAsState()
    val downloadingIds by viewModel.downloadingIds.collectAsState()

    if (showTranslationModal) {
        TranslationModal(
            translations = translations,
            selectedIds = selectedTranslationIds,
            downloadingIds = downloadingIds,
            onToggle = { viewModel.toggleTranslation(it) },
            onDownload = { viewModel.downloadTranslation(it) },
            onResetCache = { viewModel.clearQuranCache() },
            onDismiss = { showTranslationModal = false }
        )
    }

    Scaffold(
        topBar = {
            QuranHeader(
                title = "Al-Quran",
                actions = {
                    IconButton(onClick = { showTranslationModal = true }) {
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
    onBack: () -> Unit
) {
    val versesMap by viewModel.currentVersesMap.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    val translations by viewModel.translations.collectAsState()
    val selectedTranslationIds by viewModel.selectedTranslationIds.collectAsState()
    val downloadingIds by viewModel.downloadingIds.collectAsState()

    var showTranslationModal by remember { mutableStateOf(false) }
    var lastAyaLoaded by remember(surahNumber) { mutableStateOf(20) } // Initial chunk size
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

    if (showTranslationModal) {
        TranslationModal(
            translations = translations,
            selectedIds = selectedTranslationIds,
            downloadingIds = downloadingIds,
            onToggle = { viewModel.toggleTranslation(it) },
            onDownload = { viewModel.downloadTranslation(it) },
            onResetCache = { viewModel.clearQuranCache() },
            onDismiss = { showTranslationModal = false }
        )
    }

    LaunchedEffect(surahNumber, lastAyaLoaded, selectedTranslationIds) {
        viewModel.loadSurah(surahNumber, toAya = lastAyaLoaded)
    }

    Scaffold(
        topBar = {
            QuranHeader(
                title = surahName,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showTranslationModal = true }) {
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
                            VerseItem(aya, versesForAya)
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
fun VerseItem(aya: Int, verses: List<QuranVerseEntity>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Arabic
        Text(
            text = verses.first().arabicText,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        // Translations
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslationModal(
    translations: List<app.prayertimeplus.com.network.TranslationItem>,
    selectedIds: List<String>,
    downloadingIds: Set<String>,
    onToggle: (String) -> Unit,
    onDownload: (String) -> Unit,
    onResetCache: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Translation Settings") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                items(translations) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(item.id) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedIds.contains(item.id),
                            onCheckedChange = { onToggle(item.id) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.bodyLarge)
                            Text(item.language, style = MaterialTheme.typography.bodySmall)
                            if (item.isDownloaded) {
                                Text(
                                    "Downloaded",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        
                        if (downloadingIds.contains(item.id)) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else if (!item.isDownloaded) {
                            IconButton(onClick = { onDownload(item.id) }) {
                                Icon(Icons.Default.Download, contentDescription = "Download")
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        onResetCache()
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset Cache")
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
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
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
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
