package app.prayertimeplus.com.utils

import android.content.Context
import android.content.SharedPreferences

object PrayerPreferences {
    private const val PREFS_NAME = "prayer_time_prefs"
    private const val KEY_CITY = "city"
    private const val KEY_COUNTRY = "country"
    private const val KEY_LATITUDE = "latitude"
    private const val KEY_LONGITUDE = "longitude"
    private const val KEY_USE_GPS = "use_gps"

    private const val KEY_TIMEZONE = "timezone_id"

    fun getPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveLocation(context: Context, city: String, country: String, timeZoneId: String) {
        getPreferences(context).edit().apply {
            putString(KEY_CITY, city)
            putString(KEY_COUNTRY, country)
            putString(KEY_TIMEZONE, timeZoneId)
            putBoolean(KEY_USE_GPS, false)
            apply()
        }
    }

    // Save manual location (GPS OFF)
    fun saveManualLocation(context: Context, latitude: Double, longitude: Double, city: String, country: String, timeZoneId: String) {
        android.util.Log.i("PrayerPreferences", "saveManualLocation: $city, $country (lat=$latitude, lon=$longitude, tz=$timeZoneId) - Setting GPS to FALSE")
        getPreferences(context).edit().apply {
            putFloat(KEY_LATITUDE, latitude.toFloat())
            putFloat(KEY_LONGITUDE, longitude.toFloat())
            putString(KEY_CITY, city)
            putString(KEY_COUNTRY, country)
            putString(KEY_TIMEZONE, timeZoneId)
            putBoolean(KEY_USE_GPS, false) // Manual location, so GPS is OFF
            apply()
        }
        android.util.Log.i("PrayerPreferences", "saveManualLocation: Saved. GPS setting is now: ${useGps(context)}")
        // Trigger widget update which will recalculate prayer times
        WidgetUpdateHelper.updateWidgets(context)
    }
    
    // Save GPS location (GPS ON)
    fun saveGpsLocation(context: Context, latitude: Double, longitude: Double, city: String, country: String, timeZoneId: String) {
        android.util.Log.i("PrayerPreferences", "saveGpsLocation: $city, $country (lat=$latitude, lon=$longitude, tz=$timeZoneId) - Setting GPS to TRUE")
        getPreferences(context).edit().apply {
            putFloat(KEY_LATITUDE, latitude.toFloat())
            putFloat(KEY_LONGITUDE, longitude.toFloat())
            putString(KEY_CITY, city)
            putString(KEY_COUNTRY, country)
            putString(KEY_TIMEZONE, timeZoneId)
            putBoolean(KEY_USE_GPS, true) // GPS location, so GPS stays ON
            apply()
        }
        android.util.Log.i("PrayerPreferences", "saveGpsLocation: Saved. GPS setting is now: ${useGps(context)}")
        // Trigger widget update which will recalculate prayer times
        WidgetUpdateHelper.updateWidgets(context)
    }
    
    // Update GPS coordinates without broadcasting a widget update. Used by the widget's own
    // background refresh so it doesn't re-trigger itself via WidgetUpdateHelper.updateWidgets().
    fun updateGpsCoordinatesSilently(context: Context, latitude: Double, longitude: Double, city: String, country: String) {
        getPreferences(context).edit().apply {
            putFloat(KEY_LATITUDE, latitude.toFloat())
            putFloat(KEY_LONGITUDE, longitude.toFloat())
            putString(KEY_CITY, city)
            putString(KEY_COUNTRY, country)
            apply()
        }
    }

    fun getTimeZoneId(context: Context): String? {
        val id = getPreferences(context).getString(KEY_TIMEZONE, null)
        return if (id.isNullOrEmpty()) null else id
    }

    fun saveTimeZoneId(context: Context, timeZoneId: String) {
        getPreferences(context).edit().putString(KEY_TIMEZONE, timeZoneId).apply()
    }

    fun getCity(context: Context): String {
        return getPreferences(context).getString(KEY_CITY, "Jakarta") ?: "Jakarta"
    }

    fun getCountry(context: Context): String {
        return getPreferences(context).getString(KEY_COUNTRY, "Indonesia") ?: "Indonesia"
    }

    fun getLatitude(context: Context): Double {
        return getPreferences(context).getFloat(KEY_LATITUDE, 0f).toDouble()
    }

    fun getLongitude(context: Context): Double {
        return getPreferences(context).getFloat(KEY_LONGITUDE, 0f).toDouble()
    }

    fun useGps(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_USE_GPS, false)
    }
    
    fun saveUseGps(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_USE_GPS, enabled).apply()
    }
    
    private const val KEY_ADZAN_ENABLED = "adzan_enabled"
    private const val KEY_NOTIF_PREFIX = "notif_"
    private const val KEY_CORRECTION_PREFIX = "correction_"

    fun isAdzanSoundEnabled(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_ADZAN_ENABLED, true)
    }

    fun saveAdzanSoundEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_ADZAN_ENABLED, enabled).apply()
    }

    fun getNotificationEnabled(context: Context, prayerName: String): Boolean {
        return getPreferences(context).getBoolean(KEY_NOTIF_PREFIX + prayerName, true)
    }

    fun saveNotificationEnabled(context: Context, prayerName: String, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_NOTIF_PREFIX + prayerName, enabled).apply()
    }

    fun getCorrection(context: Context, prayerName: String): Int {
        return getPreferences(context).getInt(KEY_CORRECTION_PREFIX + prayerName, 0)
    }

    fun saveCorrection(context: Context, prayerName: String, minutes: Int) {
        getPreferences(context).edit().putInt(KEY_CORRECTION_PREFIX + prayerName, minutes).apply()
        WidgetUpdateHelper.updateWidgets(context)
    }

    // New methods to store prayer times and Hijri date for widget sharing
    private const val KEY_PRAYER_TIMES_JSON = "prayer_times_json"
    private const val KEY_HIJRI_DATE = "hijri_date"
    private const val KEY_LAST_FETCH_TIME = "last_fetch_time"

    fun savePrayerData(context: Context, prayerTimesMap: Map<String, String>, hijriDate: String?) {
        val jsonObject = org.json.JSONObject()
        prayerTimesMap.forEach { (key, value) ->
            jsonObject.put(key, value)
        }
        
        getPreferences(context).edit().apply {
            putString(KEY_PRAYER_TIMES_JSON, jsonObject.toString())
            if (hijriDate != null) {
                putString(KEY_HIJRI_DATE, hijriDate)
            }
            putLong(KEY_LAST_FETCH_TIME, System.currentTimeMillis())
            apply()
        }
    }

    fun getPrayerData(context: Context): Map<String, String> {
        val jsonString = getPreferences(context).getString(KEY_PRAYER_TIMES_JSON, null) ?: return emptyMap()
        val map = mutableMapOf<String, String>()
        try {
            val jsonObject = org.json.JSONObject(jsonString)
            val keys = jsonObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = jsonObject.getString(key)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return map
    }

    fun getHijriDate(context: Context): String? {
        return getPreferences(context).getString(KEY_HIJRI_DATE, null)
    }
    
    fun getLastFetchTime(context: Context): Long {
        return getPreferences(context).getLong(KEY_LAST_FETCH_TIME, 0)
    }
    // Calculation Methods
    private const val KEY_CALC_METHOD = "calc_method"
    private const val KEY_JURISTIC_METHOD = "juristic_method"

    fun getCalculationMethod(context: Context): String {
        return getPreferences(context).getString(KEY_CALC_METHOD, "MWL") ?: "MWL"
    }

    fun saveCalculationMethod(context: Context, method: String) {
        getPreferences(context).edit().putString(KEY_CALC_METHOD, method).apply()
        WidgetUpdateHelper.updateWidgets(context)
    }

    fun getJuristicMethod(context: Context): String {
        return getPreferences(context).getString(KEY_JURISTIC_METHOD, "STANDARD") ?: "STANDARD"
    }

    fun saveJuristicMethod(context: Context, method: String) {
        getPreferences(context).edit().putString(KEY_JURISTIC_METHOD, method).apply()
        WidgetUpdateHelper.updateWidgets(context)
    }

    // Theme Configuration
    private const val KEY_APP_THEME = "app_theme"

    fun getAppTheme(context: Context): String {
        return getPreferences(context).getString(KEY_APP_THEME, "GREEN") ?: "GREEN"
    }

    fun saveAppTheme(context: Context, theme: String) {
        getPreferences(context).edit().putString(KEY_APP_THEME, theme).apply()
        WidgetUpdateHelper.updateWidgets(context)
    }

    // Prayer Tracker
    private const val KEY_PRAYER_LOGS = "prayer_logs"
    private const val KEY_PRAYER_TRACKER_ENABLED = "prayer_tracker_enabled"
    private const val KEY_COACH_MARK_SHOWN = "prayer_tracker_coach_mark_shown"

    fun getPrayerLogs(context: Context): String {
        return getPreferences(context).getString(KEY_PRAYER_LOGS, "") ?: ""
    }

    fun savePrayerLogs(context: Context, jsonString: String) {
        getPreferences(context).edit().putString(KEY_PRAYER_LOGS, jsonString).apply()
    }

    fun isPrayerTrackerEnabled(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_PRAYER_TRACKER_ENABLED, false)
    }

    fun savePrayerTrackerEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_PRAYER_TRACKER_ENABLED, enabled).apply()
    }

    fun isCoachMarkShown(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_COACH_MARK_SHOWN, false)
    }

    fun saveCoachMarkShown(context: Context, shown: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_COACH_MARK_SHOWN, shown).apply()
    }

    // Aliases for notification settings views

    // Aliases for notification settings views
    fun isAdzanEnabled(context: Context): Boolean = isAdzanSoundEnabled(context)
    fun setAdzanEnabled(context: Context, enabled: Boolean) = saveAdzanSoundEnabled(context, enabled)
    
    fun isPrayerNotificationEnabled(context: Context, prayerName: String): Boolean = getNotificationEnabled(context, prayerName)
    fun setPrayerNotificationEnabled(context: Context, prayerName: String, enabled: Boolean) = saveNotificationEnabled(context, prayerName, enabled)
    
    fun getPrayerCorrection(context: Context, prayerName: String): Int = getCorrection(context, prayerName)
    fun savePrayerCorrection(context: Context, prayerName: String, minutes: Int) = saveCorrection(context, prayerName, minutes)

    // Onboarding
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

    fun isOnboardingCompleted(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_ONBOARDING_COMPLETED, false)
    }

    fun setOnboardingCompleted(context: Context, completed: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    // Quran Feature Toggle
    private const val KEY_QURAN_ENABLED = "quran_enabled"

    fun isQuranEnabled(context: Context): Boolean {
        // Disabled by default as per requirements
        return getPreferences(context).getBoolean(KEY_QURAN_ENABLED, false)
    }

    fun saveQuranEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_QURAN_ENABLED, enabled).apply()
    }

    // Quran Preferences
    private const val KEY_QURAN_SELECTED_TRANSLATIONS = "quran_selected_translations"
    private const val KEY_QURAN_LAST_READ_SURAH = "quran_last_read_surah"
    private const val KEY_QURAN_SHOW_TRANSLATION = "quran_show_translation"
    private const val KEY_QURAN_FONT_SIZE = "quran_font_size"
    private const val KEY_QURAN_ARABIC_FONT = "quran_arabic_font"

    fun getQuranSelectedTranslations(context: Context): List<String> {
        val stored = getPreferences(context).getString(KEY_QURAN_SELECTED_TRANSLATIONS, null)
        return if (stored.isNullOrEmpty()) listOf("indonesian_ministry") else stored.split(",")
    }

    fun saveQuranSelectedTranslations(context: Context, ids: List<String>) {
        getPreferences(context).edit().putString(KEY_QURAN_SELECTED_TRANSLATIONS, ids.joinToString(",")).apply()
    }

    fun getQuranLastReadSurah(context: Context): Int? {
        val surah = getPreferences(context).getInt(KEY_QURAN_LAST_READ_SURAH, -1)
        return if (surah == -1) null else surah
    }

    fun getQuranShowTranslation(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_QURAN_SHOW_TRANSLATION, true)
    }

    fun setQuranShowTranslation(context: Context, show: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_QURAN_SHOW_TRANSLATION, show).apply()
    }

    fun getQuranFontSize(context: Context): Int {
        return getPreferences(context).getInt(KEY_QURAN_FONT_SIZE, 28) // Default 28sp
    }

    fun setQuranFontSize(context: Context, size: Int) {
        getPreferences(context).edit().putInt(KEY_QURAN_FONT_SIZE, size).apply()
    }

    fun getQuranArabicFont(context: Context): String {
        return getPreferences(context).getString(KEY_QURAN_ARABIC_FONT, "uthmanic") ?: "uthmanic"
    }

    fun setQuranArabicFont(context: Context, fontName: String) {
        getPreferences(context).edit().putString(KEY_QURAN_ARABIC_FONT, fontName).apply()
    }

    fun saveQuranLastReadSurah(context: Context, surahNumber: Int) {
        getPreferences(context).edit().putInt(KEY_QURAN_LAST_READ_SURAH, surahNumber).apply()
    }

    // Bookmarks: SurahNum:AyaNum:SurahName:Timestamp
    private const val KEY_QURAN_BOOKMARKS = "quran_bookmarks"

    fun getQuranBookmarks(context: Context): List<String> {
        val stored = getPreferences(context).getString(KEY_QURAN_BOOKMARKS, null)
        return if (stored.isNullOrEmpty()) emptyList() else stored.split("||")
    }

    fun saveQuranBookmarks(context: Context, bookmarks: List<String>) {
        getPreferences(context).edit().putString(KEY_QURAN_BOOKMARKS, bookmarks.joinToString("||")).apply()
    }

    fun addQuranBookmark(context: Context, surah: Int, aya: Int, surahName: String) {
        val current = getQuranBookmarks(context).toMutableList()
        val timestamp = System.currentTimeMillis()
        val entry = "$surah:$aya:$surahName:$timestamp"
        current.add(0, entry) // Add to top
        // Limit to last 50 bookmarks?
        val limited = if (current.size > 50) current.take(50) else current
        saveQuranBookmarks(context, limited)
    }

    fun removeQuranBookmark(context: Context, entry: String) {
        val current = getQuranBookmarks(context).toMutableList()
        current.remove(entry)
        saveQuranBookmarks(context, current)
    }
}
