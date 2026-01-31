package app.prayertimeplus.com.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.prayertimeplus.com.QuranViewModel
import app.prayertimeplus.com.data.SurahData
import app.prayertimeplus.com.data.QuranVerseEntity

@Composable
fun QuranScreen(
    modifier: Modifier = Modifier,
    viewModel: QuranViewModel = viewModel()
) {
    var selectedSurahIndex by remember { mutableStateOf<Int?>(null) } // 0-based index from list -> Sura # is index+1

    if (selectedSurahIndex != null) {
        val surahNumber = selectedSurahIndex!! + 1
        LaunchedEffect(surahNumber) {
            viewModel.loadSurah(surahNumber)
        }
        QuranDetailView(
            surahNumber = surahNumber,
            surahName = SurahData.surahs[selectedSurahIndex!!],
            viewModel = viewModel,
            onBack = { selectedSurahIndex = null }
        )
    } else {
        QuranListView(
            onSurahClick = { index -> selectedSurahIndex = index }
        )
    }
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
    onBack: () -> Unit
) {
    val verses by viewModel.currentVerses.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    val translations by viewModel.translations.collectAsState()
    val selectedTranslationId by viewModel.selectedTranslationId.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(surahName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Simple translation selector menu could go here
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(androidx.compose.ui.Alignment.Center))
            } else if (error != null) {
                Text(
                    text = error!!,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.Center)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(verses) { index, verse ->
                        VerseItem(verse)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun VerseItem(verse: QuranVerseEntity) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Arabic
        Text(
            text = verse.arabicText,
            style = MaterialTheme.typography.headlineSmall, // Bigger for Arabic
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
        Spacer(modifier = Modifier.height(8.dp))
        // Translation
        Text(
            text = "${verse.aya}. ${verse.translationText}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
