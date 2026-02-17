package app.prayertimeplus.com.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class QuranClient {

    companion object {
        // Updated to use AlQuranDB API as requested
        private const val BASE_URL = "https://alqurandb.com" 
    }

    suspend fun getTranslations(): List<TranslationItem> = withContext(Dispatchers.IO) {
        val urlString = "$BASE_URL/api/translations" // Spec: /api/translations/ (removed .json)
        fetchJson(urlString) { json ->
             val list = mutableListOf<TranslationItem>()
             // Schema: { total: int, translations: [...] }
             if (json.has("translations")) {
                 val arr = json.getJSONArray("translations")
                 for (i in 0 until arr.length()) {
                     val obj = arr.getJSONObject(i)
                     list.add(
                         TranslationItem(
                             id = obj.optString("id"),
                             language = obj.optString("language"),
                             name = obj.optString("name_in_language", obj.optString("translator")),
                             translator = obj.optString("translator"),
                             name_in_language = obj.optString("name_in_language"),
                             source = obj.optString("source"),
                             isDownloaded = false // Will be updated from DB
                         )
                     )
                 }
             }
             list
        } ?: emptyList()
    }

    suspend fun getSurahArabic(suraNumber: Int, fromAya: Int? = null, toAya: Int? = null): List<VerseText> = withContext(Dispatchers.IO) {
        var urlString = "$BASE_URL/api/quran/$suraNumber"
        val params = mutableListOf<String>()
        if (fromAya != null) params.add("from_aya=$fromAya")
        if (toAya != null) params.add("to_aya=$toAya")
        if (params.isNotEmpty()) {
            urlString += "?" + params.joinToString("&")
        }
        fetchJson(urlString) { json ->
            val list = mutableListOf<VerseText>()
            // Schema: { sura: ..., total: ..., verses: [...] }
            if (json.has("verses")) {
                val arr = json.getJSONArray("verses")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        VerseText(
                            sura = obj.optInt("sura"),
                            aya = obj.optInt("aya"),
                            text = obj.optString("text"),
                            footnotes = obj.optString("footnotes", null)
                        )
                    )
                }
            }
            list
        } ?: emptyList()
    }

    suspend fun getSurahTranslation(translationId: String, suraNumber: Int, fromAya: Int? = null, toAya: Int? = null): List<VerseText> = withContext(Dispatchers.IO) {
        var urlString = "$BASE_URL/api/translations/$translationId/$suraNumber"
        val params = mutableListOf<String>()
        if (fromAya != null) params.add("from_aya=$fromAya")
        if (toAya != null) params.add("to_aya=$toAya")
        if (params.isNotEmpty()) {
            urlString += "?" + params.joinToString("&")
        }
        fetchJson(urlString) { json ->
             val list = mutableListOf<VerseText>()
             if (json.has("verses")) {
                 val arr = json.getJSONArray("verses")
                 for (i in 0 until arr.length()) {
                     val obj = arr.getJSONObject(i)
                     list.add(
                         VerseText(
                             sura = obj.optInt("sura"),
                             aya = obj.optInt("aya"),
                             text = obj.optString("text"),
                             footnotes = obj.optString("footnotes", null)
                         )
                     )
                 }
             }
             list
        } ?: emptyList()
    }

    suspend fun fetchFullTranslation(translationId: String): JSONObject? = withContext(Dispatchers.IO) {
        val urlString = "$BASE_URL/api/translations/download/$translationId/json"
        fetchJson(urlString) { it }
    }

    suspend fun downloadTranslation(translationId: String, filetype: String): String? = withContext(Dispatchers.IO) {
        val urlString = "$BASE_URL/api/translations/download/$translationId/$filetype"
        urlString
    }

    suspend fun getChapters(languageCode: String): List<ChapterItem> = withContext(Dispatchers.IO) {
        val urlString = "https://api.quran.com/api/v4/chapters?language=$languageCode"
        fetchJson(urlString) { json ->
            val list = mutableListOf<ChapterItem>()
            if (json.has("chapters")) {
                val arr = json.getJSONArray("chapters")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val transObj = obj.optJSONObject("translated_name")
                    list.add(
                        ChapterItem(
                            id = obj.optInt("id"),
                            nameSmall = obj.optString("name_simple"),
                            nameArabic = obj.optString("name_arabic"),
                            versesCount = obj.optInt("verses_count"),
                            revelationPlace = obj.optString("revelation_place"),
                            translatedName = transObj?.optString("name") ?: ""
                        )
                    )
                }
            }
            list
        } ?: emptyList()
    }

    private fun <T> fetchJson(urlString: String, parser: (JSONObject) -> T): T? {
        var connection: HttpURLConnection? = null
        try {
            Log.d("QuranClient", "Fetching URL: $urlString")
            val url = URL(urlString)
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 15000

            if (connection.responseCode == 200) {
                val stream = connection.inputStream
                val reader = BufferedReader(InputStreamReader(stream))
                val response = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    response.append(line)
                }
                reader.close()
                return parser(JSONObject(response.toString()))
            } else {
                Log.e("QuranClient", "Error fetching $urlString: Code ${connection.responseCode}")
            }
        } catch (e: Exception) {
            Log.e("QuranClient", "Exception fetching $urlString", e)
        } finally {
            connection?.disconnect()
        }
        return null
    }
}

data class TranslationItem(
    val id: String,
    val language: String,
    val name: String,
    val translator: String,
    val name_in_language: String? = null,
    val source: String? = null,
    var isDownloaded: Boolean = false
)

data class VerseText(
    val sura: Int,
    val aya: Int,
    val text: String,
    val footnotes: String? = null
)

data class ChapterItem(
    val id: Int,
    val nameSmall: String,
    val nameArabic: String,
    val versesCount: Int,
    val revelationPlace: String,
    val translatedName: String
)
