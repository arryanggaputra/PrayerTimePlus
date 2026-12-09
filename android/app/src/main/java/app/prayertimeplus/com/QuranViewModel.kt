package app.prayertimeplus.com

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.prayertimeplus.com.data.QuranRepository
import app.prayertimeplus.com.data.QuranVerseEntity
import app.prayertimeplus.com.network.TranslationItem
import app.prayertimeplus.com.utils.PrayerPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import app.prayertimeplus.com.data.SurahData
import app.prayertimeplus.com.data.SurahMetadata
import app.prayertimeplus.com.network.QuranClient

sealed class QuranUiEvent {
    data class OpenUrl(val url: String) : QuranUiEvent()
    data class ShowMessage(val message: String) : QuranUiEvent()
}

class QuranViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: QuranRepository = QuranRepository(application)

    private val _translations = MutableStateFlow<List<TranslationItem>>(emptyList())
    val translations: StateFlow<List<TranslationItem>> = _translations.asStateFlow()

    private val _currentVersesMap = MutableStateFlow<Map<Int, List<QuranVerseEntity>>>(emptyMap())
    val currentVersesMap: StateFlow<Map<Int, List<QuranVerseEntity>>> = _currentVersesMap.asStateFlow()

    private val _selectedTranslationIds = MutableStateFlow<List<String>>(emptyList()) 
    val selectedTranslationIds: StateFlow<List<String>> = _selectedTranslationIds.asStateFlow()

    private val _lastReadSurah = MutableStateFlow<Int?>(null)
    val lastReadSurah: StateFlow<Int?> = _lastReadSurah.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _uiEvent = MutableSharedFlow<QuranUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private val _downloadingIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingIds: StateFlow<Set<String>> = _downloadingIds.asStateFlow()

    private val _bookmarks = MutableStateFlow<List<String>>(emptyList())
    val bookmarks: StateFlow<List<String>> = _bookmarks.asStateFlow()

    private val _showTranslation = MutableStateFlow(true)
    val showTranslation: StateFlow<Boolean> = _showTranslation.asStateFlow()

    private val _arabicFontSize = MutableStateFlow(28)
    val arabicFontSize: StateFlow<Int> = _arabicFontSize.asStateFlow()

    private val _arabicFont = MutableStateFlow("uthmanic")
    val arabicFont: StateFlow<String> = _arabicFont.asStateFlow()

    private val _surahList = MutableStateFlow<List<SurahMetadata>>(SurahData.surahs)
    val surahList: StateFlow<List<SurahMetadata>> = _surahList.asStateFlow()

    private val quranClient = QuranClient()

    val downloadProgress: StateFlow<Float?> = repository.downloadProgress.asStateFlow()

    private var currentSura: Int? = null

    init {
        _selectedTranslationIds.value = PrayerPreferences.getQuranSelectedTranslations(application)
        _lastReadSurah.value = PrayerPreferences.getQuranLastReadSurah(application)
        _bookmarks.value = PrayerPreferences.getQuranBookmarks(application)
        _showTranslation.value = PrayerPreferences.getQuranShowTranslation(application)
        _arabicFontSize.value = PrayerPreferences.getQuranFontSize(application)
        _arabicFont.value = PrayerPreferences.getQuranArabicFont(application)
        loadTranslations()
        refreshDownloadStatus()
    }

    fun toggleBookmark(surah: Int, aya: Int, surahName: String) {
        val existing = _bookmarks.value.find { it.startsWith("$surah:$aya:") }
        if (existing != null) {
            PrayerPreferences.removeQuranBookmark(getApplication(), existing)
        } else {
            PrayerPreferences.addQuranBookmark(getApplication(), surah, aya, surahName)
            viewModelScope.launch {
                _uiEvent.emit(QuranUiEvent.ShowMessage("Bookmark saved: $surahName Aya $aya"))
            }
        }
        _bookmarks.value = PrayerPreferences.getQuranBookmarks(getApplication())
    }

    fun toggleShowTranslation() {
        val next = !_showTranslation.value
        PrayerPreferences.setQuranShowTranslation(getApplication(), next)
        _showTranslation.value = next
    }

    fun updateFontSize(size: Int) {
        PrayerPreferences.setQuranFontSize(getApplication(), size)
        _arabicFontSize.value = size
    }

    fun updateArabicFont(fontName: String) {
        PrayerPreferences.setQuranArabicFont(getApplication(), fontName)
        _arabicFont.value = fontName
    }

    fun removeBookmark(entry: String) {
        PrayerPreferences.removeQuranBookmark(getApplication(), entry)
        _bookmarks.value = PrayerPreferences.getQuranBookmarks(getApplication())
    }

    private fun loadTranslations() {
        viewModelScope.launch {
            try {
                val list = repository.getAvailableTranslations()
                _translations.value = list
                // Ensure default exists in list if possible
                if (list.isNotEmpty() && _selectedTranslationIds.value.isEmpty()) {
                    _selectedTranslationIds.value = listOf(list.first().id)
                }
                updateLocalizedSurahList()
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load translations list."
            }
        }
    }

    private fun updateLocalizedSurahList() {
        val selectedIds = _selectedTranslationIds.value
        val currentTranslations = _translations.value
        val primaryId = selectedIds.lastOrNull() ?: ""
        val targetLang = currentTranslations.find { it.id == primaryId }?.language ?: "english"
        
        // Map common language names to ISO codes if needed for api.quran.com
        val langCode = when (targetLang.lowercase()) {
            "indonesian" -> "id"
            "japanese" -> "ja"
            "turkish" -> "tr"
            "urdu" -> "ur"
            "bengali" -> "bn"
            "french" -> "fr"
            "spanish" -> "es"
            "german" -> "de"
            "russian" -> "ru"
            "hindi" -> "hi"
            "malay" -> "ms"
            "korean" -> "ko"
            "chinese" -> "zh"
            "italian" -> "it"
            "dutch" -> "nl"
            "portuguese" -> "pt"
            "thai" -> "th"
            "vietnamese" -> "vi"
            else -> "en" 
        }

        viewModelScope.launch {
            try {
                val chapters = quranClient.getChapters(langCode)
                if (chapters.isNotEmpty()) {
                    _surahList.value = chapters.map { ch ->
                        SurahMetadata(
                            number = ch.id,
                            name = ch.nameSmall,
                            meaning = ch.translatedName,
                            verseCount = ch.versesCount,
                            type = if (ch.revelationPlace == "makkah") "Meccan" else "Medinan",
                            arabicName = ch.nameArabic
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("QuranViewModel", "Failed to load localized surah list", e)
            }
        }
    }

    fun toggleTranslation(id: String) {
        val current = _selectedTranslationIds.value.toMutableList()
        if (current.contains(id)) {
            if (current.size > 1) current.remove(id)
        } else {
            current.add(id)
        }
        _selectedTranslationIds.value = current
        PrayerPreferences.saveQuranSelectedTranslations(getApplication(), current)
        refreshDownloadStatus()
        updateLocalizedSurahList()
        currentSura?.let { loadSurah(it) }
    }

    fun clearQuranCache() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.clearAllVerses()
                loadTranslations() // Refresh the translations list to update 'isDownloaded' status
                refreshDownloadStatus()
                _uiEvent.emit(QuranUiEvent.ShowMessage("Quran cache cleared."))
            } catch (e: Exception) {
                Log.e("QuranViewModel", "clearQuranCache error", e)
                _errorMessage.value = "Failed to clear cache."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refreshDownloadStatus() {
        viewModelScope.launch {
            try {
                val totalVerses = repository.getTotalVersesCount()
                Log.d("QuranViewModel", "refreshDownloadStatus: Total verses in DB: $totalVerses")
            } catch (e: Exception) {
                Log.e("QuranViewModel", "refreshDownloadStatus error", e)
            }
        }
    }

    fun loadSurah(sura: Int, fromAya: Int? = null, toAya: Int? = null) {
        currentSura = sura
        _lastReadSurah.value = sura
        PrayerPreferences.saveQuranLastReadSurah(getApplication(), sura)
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val newMap = mutableMapOf<Int, MutableList<QuranVerseEntity>>()
                val ids = _selectedTranslationIds.value
                
                for (id in ids) {
                    val verses = repository.getSurahVerses(sura, id, fromAya, toAya)
                    verses.forEach { verse ->
                        newMap.getOrPut(verse.aya) { mutableListOf() }.add(verse)
                    }
                }
                
                // Sort by Aya number and convert to immutable map
                _currentVersesMap.value = newMap.toSortedMap()
                
                if (newMap.isEmpty()) {
                    _errorMessage.value = "Failed to load Surah $sura. Verify internet connection."
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun downloadTranslation(id: String) {
        if (_downloadingIds.value.contains(id)) return
        
        viewModelScope.launch {
            Log.i("QuranViewModel", "User initiated download for $id")
            _downloadingIds.value += id
            _uiEvent.emit(QuranUiEvent.ShowMessage("Downloading $id for offline use..."))
            
            val success = repository.downloadFullTranslation(id)
            
            _downloadingIds.value -= id
            if (success) {
                Log.i("QuranViewModel", "Download succeeded for $id")
                _uiEvent.emit(QuranUiEvent.ShowMessage("Download complete: $id"))
                loadTranslations() // Refresh list to update "isDownloaded" status
            } else {
                Log.e("QuranViewModel", "Download failed for $id")
                _uiEvent.emit(QuranUiEvent.ShowMessage("Failed to download $id."))
            }
        }
    }
}
