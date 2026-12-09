package app.prayertimeplus.com.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.widget.RemoteViews
import app.prayertimeplus.com.MainActivity
import app.prayertimeplus.com.R
import app.prayertimeplus.com.utils.PrayerPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.*

class PrayerTimeWidget : AppWidgetProvider() {

    companion object {
        private const val ACTION_UPDATE = "app.prayertimeplus.com.widget.UPDATE"
        private val scope = CoroutineScope(Dispatchers.IO + Job())
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        Log.d("PrayerTimeWidget", "onUpdate called for ${appWidgetIds.size} widgets")

        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }

        // Schedule next update in 1 minute
        scheduleNextUpdate(context)
    }

    override fun onEnabled(context: Context) {
        Log.d("PrayerTimeWidget", "Widget enabled - scheduling updates")
        scheduleNextUpdate(context)
    }

    override fun onDisabled(context: Context) {
        Log.d("PrayerTimeWidget", "Widget disabled - cancelling updates")
        cancelScheduledUpdates(context)
        scope.cancel()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        Log.d("PrayerTimeWidget", "onReceive: ${intent.action}")

        if (intent.action == ACTION_UPDATE || intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, PrayerTimeWidget::class.java)
            )
            Log.d("PrayerTimeWidget", "Triggering update for ${appWidgetIds.size} widgets")
            onUpdate(context, appWidgetManager, appWidgetIds)
        }
    }

    private fun scheduleNextUpdate(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, PrayerTimeWidget::class.java).apply {
                action = ACTION_UPDATE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Use setInexactRepeating for better battery efficiency and no permission required
            val triggerTime = SystemClock.elapsedRealtime() + 60000 // 1 minute from now
            val intervalMillis = 60000L // Repeat every 1 minute

            alarmManager.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                triggerTime,
                intervalMillis,
                pendingIntent
            )

            Log.d("PrayerTimeWidget", "Next update scheduled (repeating every 1 minute)")
        } catch (e: Exception) {
            Log.e("PrayerTimeWidget", "Failed to schedule update", e)
        }
    }

    private fun cancelScheduledUpdates(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, PrayerTimeWidget::class.java).apply {
                action = ACTION_UPDATE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
            Log.d("PrayerTimeWidget", "Scheduled updates cancelled")
        } catch (e: Exception) {
            Log.e("PrayerTimeWidget", "Failed to cancel updates", e)
        }
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        Log.d("PrayerTimeWidget", "Updating widget $appWidgetId")

        val views = RemoteViews(context.packageName, R.layout.prayer_time_widget)

        // Set up click intent to open main app
        // Use flags to prevent multiple instances stacking in back stack
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)

        // Apply Theme
        val themeStr = PrayerPreferences.getAppTheme(context)
        val (bgRes, accentColor, highlightColor) = when (themeStr) {
            "BLUE" -> Triple(R.drawable.widget_background_blue, 0xFF42A5F5.toInt(), 0x331976D2.toInt())
            "PURPLE" -> Triple(R.drawable.widget_background_purple, 0xFFBA68C8.toInt(), 0x337B1FA2.toInt())
            "BROWN" -> Triple(R.drawable.widget_background_brown, 0xFF8D6E63.toInt(), 0x335D4037.toInt())
            else -> Triple(R.drawable.widget_background_green, 0xFF25D366.toInt(), 0x33039E8C.toInt())
        }
        
        views.setInt(R.id.widget_container, "setBackgroundResource", bgRes)
        views.setTextColor(R.id.widget_prayer_name, accentColor)

        // Try to load cached prayer times first
        val cachedPrayerTimes = loadCachedPrayerTimes(context)
        val cachedHijriDate = loadCachedHijriDate(context)

        if (cachedPrayerTimes.isNotEmpty()) {
            // We have cached data - display it immediately
            Log.d("PrayerTimeWidget", "Using cached prayer times (${cachedPrayerTimes.size} prayers)")
            displayPrayerTimes(context, views, cachedPrayerTimes, cachedHijriDate, appWidgetManager, appWidgetId, highlightColor)
        } else {
            // No cached data - show loading state
            Log.d("PrayerTimeWidget", "No cached data - showing loading state")
            views.setTextViewText(R.id.widget_prayer_name, "Loading")
            views.setTextViewText(R.id.widget_prayer_time, "--:--")
            views.setTextViewText(R.id.widget_countdown, "Please wait...")
            views.setTextViewText(R.id.widget_location, "Loading...")
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        // Fetch fresh data in background
        Thread {
            try {
                Log.d("PrayerTimeWidget", "Starting background fetch for fresh data...")
                val prayerTimes = fetchPrayerTimesBlocking(context)
                val hijriDate = fetchHijriDateBlocking()

                if (prayerTimes.isNotEmpty()) {
                    // Save to cache for next time
                    savePrayerTimesToCache(context, prayerTimes, hijriDate)

                    // Update widget with fresh data
                    displayPrayerTimes(context, views, prayerTimes, hijriDate, appWidgetManager, appWidgetId, highlightColor)
                    Log.d("PrayerTimeWidget", "Widget updated with fresh data")
                }
            } catch (e: Exception) {
                Log.e("PrayerTimeWidget", "Failed to fetch fresh data", e)
                e.printStackTrace()

                // If we don't have cached data, show error
                if (cachedPrayerTimes.isEmpty()) {
                    views.setTextViewText(R.id.widget_prayer_name, "Error")
                    views.setTextViewText(R.id.widget_prayer_time, "--:--")
                    views.setTextViewText(R.id.widget_countdown, "Tap to retry")
                    views.setTextViewText(R.id.widget_location, "Error: ${e.message}")
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
                // If we have cached data, just keep showing it (already displayed above)
            }
        }.start()
    }

    private fun displayPrayerTimes(
        context: Context,
        views: RemoteViews,
        prayerTimes: List<Pair<String, String>>,
        hijriDate: String?,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        highlightColor: Int
    ) {
        val now = Calendar.getInstance()
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        // Find next prayer
        val nextPrayerIndex = prayerTimes.indexOfFirst { (_, time) ->
            timeToMinutes(time) > nowMinutes
        }

        // If no prayer found after current time, next prayer is tomorrow's first prayer (Fajr)
        val nextIndex = if (nextPrayerIndex == -1) 0 else nextPrayerIndex
        val nextPrayer = prayerTimes.getOrNull(nextIndex)

        Log.d("PrayerTimeWidget", "Current time: ${now.get(Calendar.HOUR_OF_DAY)}:${now.get(Calendar.MINUTE)} ($nowMinutes minutes)")
        Log.d("PrayerTimeWidget", "Next prayer index: $nextIndex, prayer: ${nextPrayer?.first}")

        if (nextPrayer != null) {
            // Calculate countdown
            val (prayerName, prayerTime) = nextPrayer
            val nextMinutes = timeToMinutes(prayerTime)
            val diffMinutes = if (nextMinutes > nowMinutes) {
                nextMinutes - nowMinutes
            } else {
                (24 * 60) - nowMinutes + nextMinutes
            }

            val hours = diffMinutes / 60
            val minutes = diffMinutes % 60
            val countdown = String.format(Locale.getDefault(), "In %d hrs, %d min", hours, minutes)

            // Combine prayer name with Hijri date using HTML to style them differently
            // Prayer Name: Bold, White
            // Hijri Date: Normal, Semi-transparent White
            val prayerTitleHtml = if (hijriDate != null) {
                "$prayerName <font color='#B3FFFFFF'> - $hijriDate</font>"
            } else {
                "$prayerName"
            }

            // Update next prayer (main display)
            views.setTextViewText(R.id.widget_prayer_name, android.text.Html.fromHtml(prayerTitleHtml, android.text.Html.FROM_HTML_MODE_LEGACY))
            views.setTextViewText(R.id.widget_prayer_time, prayerTime)
            views.setTextViewText(R.id.widget_countdown, countdown)

            // Update location from SharedPreferences
            val city = PrayerPreferences.getCity(context)
            val locationText = city
            views.setTextViewText(R.id.widget_location, locationText)

            // Find CURRENT prayer (the one we're currently in, not the next one)
            // Current prayer is the last one that has passed
            val foundIndex = prayerTimes.indexOfLast { (_, time) ->
                timeToMinutes(time) <= nowMinutes
            }

            // Logic fix: If foundIndex is -1 (mid-night before Fajr), active prayer is Isha (last item)
            val currentPrayerIndex = if (foundIndex == -1 && prayerTimes.isNotEmpty()) prayerTimes.lastIndex else foundIndex

            Log.d("PrayerTimeWidget", "Current prayer index (in progress): $currentPrayerIndex")

            // Update all prayer times in the bottom row and highlight current prayer
            prayerTimes.forEachIndexed { index, (_, time) ->
                val isCurrentPrayer = index == currentPrayerIndex

                // Set prayer time text
                when (index) {
                    0 -> views.setTextViewText(R.id.widget_prayer_time_0, time)
                    1 -> views.setTextViewText(R.id.widget_prayer_time_1, time)
                    2 -> views.setTextViewText(R.id.widget_prayer_time_2, time)
                    3 -> views.setTextViewText(R.id.widget_prayer_time_3, time)
                    4 -> views.setTextViewText(R.id.widget_prayer_time_4, time)
                    5 -> views.setTextViewText(R.id.widget_prayer_time_5, time)
                }

                // Get the container, time TextView, and label TextView IDs
                val containerId = when (index) {
                    0 -> R.id.widget_prayer_container_0
                    1 -> R.id.widget_prayer_container_1
                    2 -> R.id.widget_prayer_container_2
                    3 -> R.id.widget_prayer_container_3
                    4 -> R.id.widget_prayer_container_4
                    5 -> R.id.widget_prayer_container_5
                    else -> null
                }

                val timeTextViewId = when (index) {
                    0 -> R.id.widget_prayer_time_0
                    1 -> R.id.widget_prayer_time_1
                    2 -> R.id.widget_prayer_time_2
                    3 -> R.id.widget_prayer_time_3
                    4 -> R.id.widget_prayer_time_4
                    5 -> R.id.widget_prayer_time_5
                    else -> null
                }

                val labelTextViewId = when (index) {
                    0 -> R.id.widget_prayer_label_0
                    1 -> R.id.widget_prayer_label_1
                    2 -> R.id.widget_prayer_label_2
                    3 -> R.id.widget_prayer_label_3
                    4 -> R.id.widget_prayer_label_4
                    5 -> R.id.widget_prayer_label_5
                    else -> null
                }

                if (containerId != null && timeTextViewId != null && labelTextViewId != null) {
                    if (isCurrentPrayer) {
                        // Highlight current prayer
                        views.setInt(containerId, "setBackgroundColor", highlightColor)
                        // Set text color to white
                        views.setTextColor(timeTextViewId, 0xFFFFFFFF.toInt())
                        views.setTextColor(labelTextViewId, 0xFFFFFFFF.toInt())
                        Log.d("PrayerTimeWidget", "Highlighting prayer $index as current")
                    } else {
                        // Reset background for others (transparent)
                        views.setInt(containerId, "setBackgroundColor", 0x00000000)
                        // Set text color to Inactive (#f9f9f9)
                        views.setTextColor(timeTextViewId, 0xFFF9F9F9.toInt())
                        views.setTextColor(labelTextViewId, 0xFFF9F9F9.toInt())
                    }
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)

            // Note: We rely on regular ~1 minute updates for prayer time changes
            // This is more battery-efficient than scheduling exact alarms at each prayer time
            // Prayer time changes will be detected within 1 minute, which is acceptable for a widget
        }
    }

    private fun savePrayerTimesToCache(context: Context, prayerTimes: List<Pair<String, String>>, hijriDate: String?) {
        try {
            val map = prayerTimes.toMap()
            PrayerPreferences.savePrayerData(context, map, hijriDate)
            Log.d("PrayerTimeWidget", "Saved ${prayerTimes.size} prayer times to shared preferences")
        } catch (e: Exception) {
            Log.e("PrayerTimeWidget", "Failed to save to cache", e)
        }
    }

    private fun loadCachedPrayerTimes(context: Context): List<Pair<String, String>> {
        try {
            val map = PrayerPreferences.getPrayerData(context)
            if (map.isEmpty()) return emptyList()

            val lastFetch = PrayerPreferences.getLastFetchTime(context)
            val cacheAge = System.currentTimeMillis() - lastFetch
             // Check if cache is less than 24 hours old
            if (cacheAge > 24 * 60 * 60 * 1000) {
                Log.d("PrayerTimeWidget", "Cache is too old (${cacheAge / 1000 / 60 / 60} hours), ignoring")
                return emptyList()
            }

            // Convert map back to list of pairs, maintaining order
            val order = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
            val result = order.mapNotNull { name ->
                val time = map[name]
                if (time != null) Pair(name, time) else null
            }

            Log.d("PrayerTimeWidget", "Loaded ${result.size} prayer times from shared preferences")
            return result
        } catch (e: Exception) {
            Log.e("PrayerTimeWidget", "Failed to load from cache", e)
            return emptyList()
        }
    }

    private fun loadCachedHijriDate(context: Context): String? {
        return PrayerPreferences.getHijriDate(context)
    }

    private fun timeToMinutes(time: String): Int {
        val parts = time.split(':')
        return (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 +
               (parts.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    // Best-effort one-shot GPS check, reusing the same FusedLocationProviderClient flow the
    // foreground app uses. Silently no-ops on timeout, missing permission, or lack of background
    // location access (expected on Android 10+ when the app has no foreground presence).
    private fun tryRefreshGpsLocation(context: Context) {
        try {
            val locationManager = app.prayertimeplus.com.LocationManager(context)
            if (!locationManager.hasLocationPermission()) return

            val fresh = runBlocking {
                withTimeoutOrNull(8000L) {
                    locationManager.getCurrentLocation().firstOrNull()
                }
            } ?: return

            val lastLat = PrayerPreferences.getLatitude(context)
            val lastLon = PrayerPreferences.getLongitude(context)
            val distance = FloatArray(1)
            android.location.Location.distanceBetween(lastLat, lastLon, fresh.latitude, fresh.longitude, distance)

            if (distance[0] > 500f) {
                Log.i("PrayerTimeWidget", "Widget detected move of ${distance[0]}m, refreshing cached location")
                PrayerPreferences.updateGpsCoordinatesSilently(
                    context,
                    fresh.latitude,
                    fresh.longitude,
                    fresh.cityName,
                    fresh.countryName
                )
            }
        } catch (e: Exception) {
            Log.w("PrayerTimeWidget", "Background GPS refresh attempt failed: ${e.message}")
        }
    }

    private fun fetchPrayerTimesBlocking(context: Context): List<Pair<String, String>> {
        try {
            Log.d("PrayerTimeWidget", "Calculating prayer times locally...")

            // Best-effort: try a fresh GPS fix before reading cached coordinates, so the widget
            // can self-correct after the device moves without the user opening the app.
            // NOTE: on Android 10+, this will usually fail silently when the app has no foreground
            // presence (no ACCESS_BACKGROUND_LOCATION) - that's expected; the reliable fix is the
            // app-foreground fetch in PrayerViewModel.refreshLocationData().
            if (PrayerPreferences.useGps(context)) {
                tryRefreshGpsLocation(context)
            }

            // 1. Get Location
            var lat = 0.0
            var lon = 0.0

            if (PrayerPreferences.useGps(context)) {
                lat = PrayerPreferences.getLatitude(context)
                lon = PrayerPreferences.getLongitude(context)
            } else {
                // If city based, we might not have lat/lon in prefs if we never fetched?
                // Actually PrayerViewModel sets default Jakarta lat/lon if nothing else.
                // We should try to check if lat/lon are valid in prefs.
                lat = PrayerPreferences.getLatitude(context)
                lon = PrayerPreferences.getLongitude(context)
                
                if (lat == 0.0 && lon == 0.0) {
                     // Fallback to Jakarta
                     lat = -6.2088
                     lon = 106.8456
                }
            }
            
            Log.d("PrayerTimeWidget", "Using coordinates: lat=$lat, lon=$lon")

            // 2. Get Calculation Parameters from Prefs
            val calcMethodStr = PrayerPreferences.getCalculationMethod(context)
            val juristicStr = PrayerPreferences.getJuristicMethod(context)
            
            val calcMethod = try {
                app.prayertimeplus.com.utils.CalculationMethod.valueOf(calcMethodStr)
            } catch (e: Exception) {
                app.prayertimeplus.com.utils.CalculationMethod.MWL
            }
            
            val juristicMethod = try {
                app.prayertimeplus.com.utils.JuristicMethod.valueOf(juristicStr)
            } catch (e: Exception) {
                app.prayertimeplus.com.utils.JuristicMethod.STANDARD
            }
            
            // 3. Calculate
            // CRITICAL FIX: Use the stored timezone for calculation, NOT the device default!
            val storedTzId = PrayerPreferences.getTimeZoneId(context)
            val timeZone = if (storedTzId != null) TimeZone.getTimeZone(storedTzId) else TimeZone.getDefault()
            
            Log.i("PrayerTimeWidget", "Calculating using TimeZone: ${timeZone.id}")

            val now = Calendar.getInstance(timeZone) // Use the correct timezone
            val rawMap = app.prayertimeplus.com.utils.PrayerTimeCalculator.calculate(
                lat,
                lon,
                now,
                calcMethod,
                juristicMethod
            )
            
            Log.d("PrayerTimeWidget", "Calculation successful: ${rawMap.keys}")
            
            // 4. Format and Correct
            val order = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
            val result = order.mapNotNull { name ->
                val time = rawMap[name]
                if (time == null) null else {
                    val correctedTime = applyCorrection(context, time, name)
                    Pair(name, correctedTime)
                }
            }
            
            return result

        } catch (e: Exception) {
            Log.e("PrayerTimeWidget", "Error calculating prayer times: ${e.message}", e)
            throw e
        }
    }

    private fun applyCorrection(context: Context, originalTime: String, prayerName: String): String {
        try {
            // originalTime is "HH:mm"
            val parts = originalTime.split(":")
            if (parts.size != 2) return originalTime

            var hour = parts[0].toInt()
            var minute = parts[1].toInt()

            val correction = PrayerPreferences.getCorrection(context, prayerName)
            if (correction == 0) return originalTime

            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.add(Calendar.MINUTE, correction)

            val newHour = cal.get(Calendar.HOUR_OF_DAY)
            val newMinute = cal.get(Calendar.MINUTE)

            return String.format(Locale.getDefault(), "%02d:%02d", newHour, newMinute)
        } catch (e: Exception) {
            return originalTime
        }
    }

    private fun fetchHijriDateBlocking(): String? {
        var conn: HttpURLConnection? = null
        try {
            val now = Calendar.getInstance()
            val day = now.get(Calendar.DAY_OF_MONTH)
            val month = now.get(Calendar.MONTH) + 1
            val year = now.get(Calendar.YEAR)
            val dateStr = String.format(Locale.getDefault(), "%02d-%02d-%04d", day, month, year)

            Log.d("PrayerTimeWidget", "Fetching Hijri date for: $dateStr")

            val urlStr = "https://api.aladhan.com/v1/gToH/$dateStr"
            val url = URL(urlStr)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }
            conn.connect()

            val code = conn.responseCode
            if (code != 200) {
                Log.w("PrayerTimeWidget", "Hijri API returned code: $code")
                return null
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            val data = root.optJSONObject("data")
            val hijriObj = data?.optJSONObject("hijri")

            if (hijriObj != null) {
                val hDay = hijriObj.optString("day")
                val hMonthObj = hijriObj.optJSONObject("month")
                val hMonthName = hMonthObj?.optString("en") ?: ""
                val hYear = hijriObj.optString("year")

                if (hDay.isNotEmpty() && hMonthName.isNotEmpty() && hYear.isNotEmpty()) {
                    val hijriDate = "$hDay $hMonthName $hYear H"
                    Log.d("PrayerTimeWidget", "Hijri date: $hijriDate")
                    return hijriDate
                }
            }

            return null
        } catch (e: Exception) {
            Log.e("PrayerTimeWidget", "Error fetching Hijri date: ${e.message}")
            return null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }
}
