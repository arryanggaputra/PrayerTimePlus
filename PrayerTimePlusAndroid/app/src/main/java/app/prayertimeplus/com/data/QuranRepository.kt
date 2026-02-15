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
        val local = dbHelper.getTranslations()
        if (local.isNotEmpty()) {
            // Sync with network in background or just return local
            // For now, return local and let a background sync happen if needed
            return local
        }
        val fetched = client.getTranslations()
        if (fetched.isNotEmpty()) {
            dbHelper.insertTranslations(fetched)
        }
        return fetched
    }

    suspend fun getDownloadUrl(id: String, filetype: String): String? {
        return client.downloadTranslation(id, filetype)
    }

    suspend fun downloadFullTranslation(id: String): Boolean = withContext(Dispatchers.IO) {
        Log.i("QuranRepository", "Starting download for translation: $id")
        try {
            val json = client.fetchFullTranslation(id)
            if (json == null) {
                Log.e("QuranRepository", "Failed to fetch translation JSON for $id")
                return@withContext false
            }
            
            val verses = mutableListOf<QuranVerseEntity>()
            if (json.has("sura")) {
                val suraObj = json.getJSONObject("sura")
                val suraKeys = suraObj.keys()
                while (suraKeys.hasNext()) {
                    val suraNumStr = suraKeys.next()
                    val suraNum = suraNumStr.toInt()
                    val ayaContainer = suraObj.getJSONObject(suraNumStr)
                    
                    if (ayaContainer.has("aya")) {
                        val ayaObj = ayaContainer.getJSONObject("aya")
                        val ayaKeys = ayaObj.keys()
                        while (ayaKeys.hasNext()) {
                            val ayaNumStr = ayaKeys.next()
                            val ayaNum = ayaNumStr.toInt()
                            val text = ayaObj.getString(ayaNumStr)
                            
                            verses.add(
                                QuranVerseEntity(
                                    sura = suraNum,
                                    aya = ayaNum,
                                    arabicText = "", 
                                    translationText = text,
                                    translationId = id,
                                    footnotes = null // Nested format doesn't seem to have footnotes here
                                )
                            )
                        }
                    }
                }

                if (verses.isNotEmpty()) {
                    Log.i("QuranRepository", "Bulk inserting ${verses.size} verses into DB for $id")
                    dbHelper.bulkInsertVerses(verses)
                    dbHelper.updateDownloadStatus(id, true)
                    Log.i("QuranRepository", "Successfully downloaded and stored translation $id")
                    return@withContext true
                } else {
                    Log.w("QuranRepository", "No verses found in JSON for $id")
                }
            } else {
                Log.e("QuranRepository", "JSON schema mismatch: missing 'sura' object for $id")
            }
            false
        } catch (e: Exception) {
            Log.e("QuranRepository", "Exception during download/storage of $id", e)
            false
        }
    }

    suspend fun getSurahVerses(sura: Int, translationId: String, fromAya: Int? = null, toAya: Int? = null): List<QuranVerseEntity> {
        return withContext(Dispatchers.IO) {
            // 1. Check DB
            val localVerses = dbHelper.getVersesForSurah(sura, translationId)
            
            // Map or filter locally if needed for pagination (simple local filter for now)
            val filtered = if (fromAya != null || toAya != null) {
                localVerses.filter { verse ->
                    (fromAya == null || verse.aya >= fromAya) && (toAya == null || verse.aya <= toAya)
                }
            } else localVerses

            // 2. If we have verses locally
            if (filtered.isNotEmpty()) {
                // Check if Arabic text is missing (e.g., after a full translation download)
                if (filtered.any { it.arabicText.isBlank() }) {
                    val arabicList = client.getSurahArabic(sura)
                    val updated = filtered.map { verse ->
                        if (verse.arabicText.isBlank()) {
                            val arabic = arabicList.find { it.aya == verse.aya }?.text ?: ""
                            val newVerse = verse.copy(arabicText = arabic)
                            // Update DB with merged arabic text
                            dbHelper.insertVerse(
                                newVerse.sura, newVerse.aya, newVerse.arabicText, 
                                newVerse.translationText, newVerse.translationId, newVerse.footnotes
                            )
                            newVerse
                        } else verse
                    }
                    return@withContext updated
                }
                return@withContext filtered
            }

            // 3. Fetch from Network if not in DB
            val transList = client.getSurahTranslation(translationId, sura, fromAya, toAya)
            val arabicList = client.getSurahArabic(sura, fromAya, toAya)

            val merged = transList.map { trans ->
                val arabic = arabicList.find { it.aya == trans.aya }?.text ?: ""
                QuranVerseEntity(
                    sura = sura,
                    aya = trans.aya,
                    arabicText = arabic,
                    translationText = trans.text,
                    translationId = translationId,
                    footnotes = trans.footnotes
                )
            }

            // 4. Cache in DB
            if (merged.isNotEmpty()) {
                dbHelper.bulkInsertVerses(merged)
            }

            merged
        }
    }
}
