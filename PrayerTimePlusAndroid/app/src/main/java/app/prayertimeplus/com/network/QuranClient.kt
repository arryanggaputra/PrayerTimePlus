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
                             translator = obj.optString("translator")
                         )
                     )
                 }
             }
             list
        } ?: emptyList()
    }

    suspend fun getSurahArabic(suraNumber: Int): List<VerseText> = withContext(Dispatchers.IO) {
        val urlString = "$BASE_URL/api/quran/$suraNumber" // Spec: /api/quran/{sura} (removed .json)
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
                            text = obj.optString("text")
                        )
                    )
                }
            }
            list
        } ?: emptyList()
    }

    suspend fun getSurahTranslation(translationId: String, suraNumber: Int): List<VerseText> = withContext(Dispatchers.IO) {
        val urlString = "$BASE_URL/api/translations/$translationId/$suraNumber" // Spec: /api/translations/{id}/{sura} (removed .json)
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
                             text = obj.optString("text")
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
    val translator: String
)

data class VerseText(
    val sura: Int,
    val aya: Int,
    val text: String
)
