package app.prayertimeplus.com.data

import android.content.Context
import android.util.Log
import app.prayertimeplus.com.network.QuranClient
import app.prayertimeplus.com.network.TranslationItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow

class QuranRepository(context: Context) {


    private val dbHelper = QuranDatabaseHelper(context)
    private val client = QuranClient()
    
    val downloadProgress = MutableStateFlow<Float?>(null)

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

    private suspend fun ensureArabicBase(): Boolean {
        val count = dbHelper.getTranslationVerseCount("arabic_base")
        if (count >= 6236) {
            Log.i("QuranRepository", "Arabic base already cached (count: $count).")
            return true 
        }

        Log.i("QuranRepository", "Arabic base missing or incomplete ($count). Starting surah-by-surah download...")
        try {
            for (sura in 1..114) {
                if (dbHelper.hasSurah(sura, "arabic_base")) {
                    downloadProgress.value = sura / 114f
                    continue
                }
                
                Log.d("QuranRepository", "Downloading Arabic base for Surah $sura/114...")
                downloadProgress.value = sura / 114f
                val verses = client.getSurahArabic(sura)
                if (verses.isNotEmpty()) {
                    val entities = verses.map { 
                        QuranVerseEntity(it.sura, it.aya, it.text, "", "arabic_base", it.footnotes)
                    }
                    dbHelper.bulkInsertVerses(entities)
                } else {
                    Log.e("QuranRepository", "Failed to fetch Arabic text for Surah $sura. Aborting.")
                    downloadProgress.value = null
                    return false
                }
            }
            downloadProgress.value = null
            return true
        } catch (e: Exception) {
            Log.e("QuranRepository", "Error during Arabic base download", e)
            downloadProgress.value = null
            return false
        }
    }

    private fun getArabicBaseMap(): Map<String, String> {
        val allBase = dbHelper.getVersesForSurah(-1, "arabic_base")
        Log.i("QuranRepository", "Loading Arabic base map from DB. Found ${allBase.size} verses.")
        return allBase.associateBy({ "${it.sura}:${it.aya}" }, { it.arabicText })
    }

    suspend fun downloadFullTranslation(id: String): Boolean = withContext(Dispatchers.IO) {
        Log.i("QuranRepository", "Starting download for translation: $id")
        try {
            // 1. Ensure we have Arabic base first (surah by surah if needed)
            val arabicReady = ensureArabicBase()
            if (!arabicReady) {
                Log.e("QuranRepository", "ERROR: Arabic base could not be prepared! Aborting translation download for $id.")
                return@withContext false
            }
            
            val arabicMap = getArabicBaseMap()
            if (arabicMap.isEmpty()) {
                Log.e("QuranRepository", "ERROR: Arabic base map is empty after ensure! Aborting translation download for $id.")
                return@withContext false
            }

            // 2. Fetch Translation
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
                            
                            val arabic = arabicMap["$suraNum:$ayaNum"] ?: ""
                            
                            verses.add(
                                QuranVerseEntity(
                                    sura = suraNum,
                                    aya = ayaNum,
                                    arabicText = arabic, 
                                    translationText = text,
                                    translationId = id,
                                    footnotes = null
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
                }
            }
            false
        } catch (e: Exception) {
            Log.e("QuranRepository", "Exception during download/storage of $id", e)
            false
        }
    }


    suspend fun isSurahDownloaded(sura: Int, translationIds: List<String>): Boolean {
        return withContext(Dispatchers.IO) {
            if (translationIds.isEmpty()) return@withContext false
            for (id in translationIds) {
                val exists = dbHelper.hasSurah(sura, id)
                if (!exists) return@withContext false
            }
            true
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
                    Log.i("QuranRepository", "Localized Arabic text missing for Surah $sura. Checking local base...")
                    val localArabic = dbHelper.getVersesForSurah(sura, "arabic_base")
                    
                    if (localArabic.size >= filtered.size) {
                        val updated = filtered.map { verse ->
                            if (verse.arabicText.isBlank()) {
                                val arabic = localArabic.find { it.aya == verse.aya }?.arabicText ?: ""
                                verse.copy(arabicText = arabic)
                            } else verse
                        }
                        // Optional: update DB to save the merge
                        dbHelper.bulkInsertVerses(updated)
                        return@withContext updated
                    }

                    // Fallback to network if local base also missing
                    Log.i("QuranRepository", "Local Arabic base also missing for Surah $sura. Fetching from network...")
                    val arabicList = client.getSurahArabic(sura)
                    val updated = filtered.map { verse ->
                        if (verse.arabicText.isBlank()) {
                            val arabic = arabicList.find { it.aya == verse.aya }?.text ?: ""
                            val newVerse = verse.copy(arabicText = arabic)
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

    suspend fun getTotalVersesCount(): Int {
        return withContext(Dispatchers.IO) {
            dbHelper.getVersesCount()
        }
    }

    suspend fun clearAllVerses() {
        return withContext(Dispatchers.IO) {
            dbHelper.clearVerses()
        }
    }
}
