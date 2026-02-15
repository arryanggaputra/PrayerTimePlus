package app.prayertimeplus.com.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.prayertimeplus.com.QuranViewModel
import app.prayertimeplus.com.QuranUiEvent
import app.prayertimeplus.com.data.SurahData
import app.prayertimeplus.com.data.QuranVerseEntity

@Composable
fun QuranScreen(
    modifier: Modifier = Modifier,
    viewModel: QuranViewModel = viewModel()
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val lastReadSurah by viewModel.lastReadSurah.collectAsState()
    var selectedSurahIndex by remember { mutableStateOf<Int?>(null) } 

    LaunchedEffect(lastReadSurah) {
        if (selectedSurahIndex == null && lastReadSurah != null) {
            selectedSurahIndex = lastReadSurah!! - 1
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is QuranUiEvent.OpenUrl -> uriHandler.openUri(event.url)
                is QuranUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Select Surah",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleLarge
                )
                HorizontalDivider()
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(SurahData.surahs) { index, name ->
                        NavigationDrawerItem(
                            label = { Text("${index + 1}. $name") },
                            selected = selectedSurahIndex == index,
                            onClick = {
                                selectedSurahIndex = index
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                }
            }
        }
    ) {
        if (selectedSurahIndex != null) {
            val surahNumber = selectedSurahIndex!! + 1
            QuranDetailView(
                surahNumber = surahNumber,
                surahName = SurahData.surahs[selectedSurahIndex!!],
                viewModel = viewModel,
                onBack = { selectedSurahIndex = null },
                onOpenDrawer = { scope.launch { drawerState.open() } }
            )
        } else {
            QuranListView(
                onSurahClick = { index -> selectedSurahIndex = index }
            )
        }
    }
    
    SnackbarHost(hostState = snackbarHostState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranListView(
    onSurahClick: (Int) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Al-Quran") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            itemsIndexed(SurahData.surahs) { index, name ->
                ListItem(
                    headlineContent = { Text(text = "${index + 1}. $name") },
                    modifier = Modifier.clickable { onSurahClick(index) },
                    leadingContent = {
                        Icon(Icons.Default.Book, contentDescription = null)
                    }
                )
                HorizontalDivider()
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
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    val versesMap by viewModel.currentVersesMap.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    val translations by viewModel.translations.collectAsState()
    val selectedTranslationIds by viewModel.selectedTranslationIds.collectAsState()
    val downloadingIds by viewModel.downloadingIds.collectAsState()

    var showTranslationModal by remember { mutableStateOf(false) }
    var lastAyaLoaded by remember(surahNumber) { mutableStateOf(20) } // Initial chunk size

    if (showTranslationModal) {
        TranslationModal(
            translations = translations,
            selectedIds = selectedTranslationIds,
            downloadingIds = downloadingIds,
            onToggle = { viewModel.toggleTranslation(it) },
            onDownload = { viewModel.downloadTranslation(it) },
            onDismiss = { showTranslationModal = false }
        )
    }

    LaunchedEffect(surahNumber, lastAyaLoaded, selectedTranslationIds) {
        viewModel.loadSurah(surahNumber, toAya = lastAyaLoaded)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(surahName) },
                navigationIcon = {
                    Row {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                        IconButton(onClick = onOpenDrawer) {
                            Icon(Icons.Default.Menu, contentDescription = "Surah List")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showTranslationModal = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Translations")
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
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    val ayaList = versesMap.keys.toList().sorted()
                    items(ayaList) { aya ->
                        val versesForAya = versesMap[aya] ?: emptyList()
                        if (versesForAya.isNotEmpty()) {
                            VerseItem(aya, versesForAya)
                            HorizontalDivider()
                        }
                    }
                    
                    item {
                        Button(
                            onClick = { lastAyaLoaded += 20 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Load More Verses")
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
                if (!verse.footnotes.isNullOrBlank()) {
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
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
