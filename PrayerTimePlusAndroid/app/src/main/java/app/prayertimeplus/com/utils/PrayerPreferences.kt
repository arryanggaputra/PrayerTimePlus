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

    fun getPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveLocation(context: Context, city: String, country: String) {
        getPreferences(context).edit().apply {
            putString(KEY_CITY, city)
            putString(KEY_COUNTRY, country)
            putBoolean(KEY_USE_GPS, false)
            apply()
        }
    }

    fun saveGpsLocation(context: Context, latitude: Double, longitude: Double, city: String, country: String) {
        getPreferences(context).edit().apply {
            putFloat(KEY_LATITUDE, latitude.toFloat())
            putFloat(KEY_LONGITUDE, longitude.toFloat())
            putString(KEY_CITY, city)
            putString(KEY_COUNTRY, country)
            putBoolean(KEY_USE_GPS, true)
            apply()
        }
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
    }
}

