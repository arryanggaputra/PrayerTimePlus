package app.prayertimeplus.com

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.prayertimeplus.com.data.QuranRepository
import app.prayertimeplus.com.data.QuranVerseEntity
import app.prayertimeplus.com.network.TranslationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class QuranViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = QuranRepository(application)

    private val _translations = MutableStateFlow<List<TranslationItem>>(emptyList())
    val translations: StateFlow<List<TranslationItem>> = _translations.asStateFlow()

    private val _currentVerses = MutableStateFlow<List<QuranVerseEntity>>(emptyList())
    val currentVerses: StateFlow<List<QuranVerseEntity>> = _currentVerses.asStateFlow()

    private val _selectedTranslationId = MutableStateFlow("en.sahih") // Default
    val selectedTranslationId: StateFlow<String> = _selectedTranslationId.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        loadTranslations()
    }

    private fun loadTranslations() {
        viewModelScope.launch {
            try {
                val list = repository.getAvailableTranslations()
                _translations.value = list
                // If current selected not in list, pick first
                if (list.isNotEmpty() && list.none { it.id == _selectedTranslationId.value }) {
                    _selectedTranslationId.value = list.first().id
                }
            } catch (e: Exception) {
                // error
            }
        }
    }

    fun selectTranslation(id: String) {
        _selectedTranslationId.value = id
        // If we are viewing a surah, reload it with new translation?
        // Logic handled in UI or by re-requesting.
    }

    fun loadSurah(suraResult: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val verses = repository.getSurahVerses(suraResult, _selectedTranslationId.value)
                if (verses.isEmpty()) {
                     _errorMessage.value = "Failed to load Surah $suraResult. Verify internet connection."
                }
                _currentVerses.value = verses
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }
}
