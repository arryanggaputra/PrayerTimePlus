package app.prayertimeplus.com.data

import android.content.Context
import android.util.Log
import app.prayertimeplus.com.network.QuranClient
import app.prayertimeplus.com.network.TranslationItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuranRepository(context: Context) {

    private val dbHelper = QuranDatabaseHelper(context)
    private val client = QuranClient()

    // Cache translations list in memory as it's small and rarely changes during session
    private var cachedTranslations: List<TranslationItem>? = null

    suspend fun getAvailableTranslations(): List<TranslationItem> {
        cachedTranslations?.let { return it }
        val fetched = client.getTranslations()
        if (fetched.isNotEmpty()) {
            cachedTranslations = fetched
        }
        return fetched
    }

    suspend fun getSurahVerses(sura: Int, translationId: String): List<QuranVerseEntity> {
        return withContext(Dispatchers.IO) {
            // 1. Check DB
            if (dbHelper.hasSurah(sura, translationId)) {
                Log.i("QuranRepository", "Fetching Surah $sura ($translationId) from DB")
                return@withContext dbHelper.getVersesForSurah(sura, translationId)
            }

            // 2. Fetch from Network
            Log.i("QuranRepository", "Fetching Surah $sura ($translationId) from Network")
            val arabicVerses = client.getSurahArabic(sura)
            val translationVerses = client.getSurahTranslation(translationId, sura)

            if (arabicVerses.isEmpty() || translationVerses.isEmpty()) {
                Log.e("QuranRepository", "Failed to fetch verses")
                return@withContext emptyList()
            }

            // 3. Merge and Save
            // Assuming 1-to-1 mapping by Aya number.
            val entities = mutableListOf<QuranVerseEntity>()
            val translationMap = translationVerses.associateBy { it.aya }

            arabicVerses.forEach { arabic ->
                val trans = translationMap[arabic.aya]
                val entity = QuranVerseEntity(
                    sura = arabic.sura,
                    aya = arabic.aya,
                    arabicText = arabic.text,
                    translationText = trans?.text ?: "",
                    translationId = translationId
                )
                dbHelper.insertVerse(
                    sura = entity.sura,
                    aya = entity.aya,
                    arabic = entity.arabicText,
                    translation = entity.translationText,
                    translationId = entity.translationId
                )
                entities.add(entity)
            }
            entities
        }
    }
}
