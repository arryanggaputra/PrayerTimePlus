@file:Suppress("unused", "UNUSED_PARAMETER", "MemberVisibilityCanBePrivate")

package app.prayertimeplus.com

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.prayertimeplus.com.ui.PrayerItem
import app.prayertimeplus.com.utils.PrayerNotificationManager
import app.prayertimeplus.com.utils.PrayerPreferences
import app.prayertimeplus.com.utils.WidgetUpdateHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.*

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
    private val locationManager = LocationManager(application.applicationContext)

    // Expose prayer times via StateFlow so the UI can collect them
    private val _prayers = MutableStateFlow<List<PrayerItem>>(emptyList())
    val prayers: StateFlow<List<PrayerItem>> = _prayers.asStateFlow()

    // Loading and error states
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Hijri date (readable string) - currently not calculated offline
    private val _hijriDate = MutableStateFlow<String?>(null)
    val hijriDate: StateFlow<String?> = _hijriDate.asStateFlow()

    // Location text for display
    private val _locationText = MutableStateFlow("Loading location...")
    val locationText: StateFlow<String> = _locationText.asStateFlow()

    // Calculation Method Name for display
    private val _calculationMethodName = MutableStateFlow("")
    val calculationMethodName: StateFlow<String> = _calculationMethodName.asStateFlow()

    // Latitude and longitude for Qibla compass
    private val _latitude = MutableStateFlow(0.0)
    val latitude: StateFlow<Double> = _latitude.asStateFlow()

    private val _longitude = MutableStateFlow(0.0)
    val longitude: StateFlow<Double> = _longitude.asStateFlow()

    // Current location data
    private var currentLocationData: LocationData? = null

    // Flag to track if location has been fetched before
    private var hasLocationBeenFetched = false
    
    // Job for cancellation
    private var calculationJob: kotlinx.coroutines.Job? = null

    // Cache raw timings to allow re-applying corrections without network call
    private var cachedRawTimings: Map<String, String>? = null

    // App Theme
    private val _appTheme = MutableStateFlow(app.prayertimeplus.com.ui.theme.AppTheme.GREEN)
    val appTheme: StateFlow<app.prayertimeplus.com.ui.theme.AppTheme> = _appTheme.asStateFlow()

    private val _isQuranEnabled = MutableStateFlow(false)
    val isQuranEnabled: StateFlow<Boolean> = _isQuranEnabled.asStateFlow()

    private val prefsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != null) {
            if (key == "calc_method" || key == "juristic_method") {
                 Log.i("PrayerViewModel", "Calculation method changed, recalculating...")
                 // Need to use current lat/lon
                 if (_latitude.value != 0.0) {
                     calculatePrayers(_latitude.value, _longitude.value)
                 }
            } else if (key == "app_theme") {
                val themeStr = PrayerPreferences.getAppTheme(getApplication())
                try {
                    _appTheme.value = app.prayertimeplus.com.ui.theme.AppTheme.valueOf(themeStr)
                } catch (e: Exception) {
                    _appTheme.value = app.prayertimeplus.com.ui.theme.AppTheme.GREEN
                }
            } else if (key == "quran_enabled") {
                _isQuranEnabled.value = PrayerPreferences.isQuranEnabled(getApplication())
            } else if (key == "use_gps") {
                val useGps = PrayerPreferences.useGps(getApplication())
                Log.i("PrayerViewModel", "GPS preference changed: $useGps")
                if (useGps) {
                    fetchCurrentLocation()
                } else {
                    refreshLocationData()
                }
            } else if (key == "timezone_id") {
                Log.i("PrayerViewModel", "Timezone changed in background, recalculating...")
                refreshLocationData()
            } else if (key == "latitude" || key == "longitude" || key == "city") {
                // If manual location changes, refresh data
                val useGps = PrayerPreferences.useGps(getApplication())
                if (!useGps) {
                    Log.i("PrayerViewModel", "Manual location changed ($key), refreshing...")
                    refreshLocationData()
                }
            } else if (key.startsWith("correction_") || key.startsWith("adzan_") || key.startsWith("notif_")) {
                Log.i("PrayerViewModel", "Preference changed: $key, updating list")
                cachedRawTimings?.let { updatePrayerListFromCache(it) }
            }
        }
    }

    init {
        // Log creation - location and prayers will be fetched when permission is granted
        Log.i("PrayerViewModel", "ViewModel created")

        // Register for preference changes
        PrayerPreferences.getPreferences(getApplication()).registerOnSharedPreferenceChangeListener(prefsListener)

        // Check if we have saved location from previous session
        val savedCity = PrayerPreferences.getCity(getApplication())
        val useGps = PrayerPreferences.useGps(getApplication())
        
        Log.i("PrayerViewModel", "INIT: savedCity=$savedCity, useGps=$useGps")
        Log.i("PrayerViewModel", "INIT: lat=${PrayerPreferences.getLatitude(getApplication())}, lon=${PrayerPreferences.getLongitude(getApplication())}")

        if (useGps) {
            Log.i("PrayerViewModel", "INIT: GPS is ON - using saved GPS coordinates")
            // We have GPS location saved from before
            val lat = PrayerPreferences.getLatitude(getApplication())
            val lon = PrayerPreferences.getLongitude(getApplication())
            _locationText.value = "$savedCity, ${PrayerPreferences.getCountry(getApplication())}"
            _latitude.value = lat
            _longitude.value = lon

            // Use saved GPS coordinates
            if (lat != 0.0 && lon != 0.0) {
                hasLocationBeenFetched = true
                fetchPrayersByCoordinates(lat, lon)
            } else {
                Log.w("PrayerViewModel", "INIT: GPS coordinates are 0,0 - using default")
                // GPS coordinates not valid, use default
                setDefaultLocation()
            }
        } else {
            Log.i("PrayerViewModel", "INIT: GPS is OFF - using saved manual location")
            // Use saved manual location coordinates
            val lat = PrayerPreferences.getLatitude(getApplication())
            val lon = PrayerPreferences.getLongitude(getApplication())
            _locationText.value = "$savedCity, ${PrayerPreferences.getCountry(getApplication())}"
            _latitude.value = lat
            _longitude.value = lon
            
            Log.i("PrayerViewModel", "INIT: Manual location loaded - City: $savedCity, Lat: $lat, Lon: $lon")
            Log.i("PrayerViewModel", "INIT: Location text displayed: ${_locationText.value}")
            
            hasLocationBeenFetched = true
            fetchPrayersByCoordinates(lat, lon)
        }


        // Init Theme
        val themeStr = PrayerPreferences.getAppTheme(getApplication())
        try {
            _appTheme.value = app.prayertimeplus.com.ui.theme.AppTheme.valueOf(themeStr)
        } catch (e: Exception) {
            _appTheme.value = app.prayertimeplus.com.ui.theme.AppTheme.GREEN
        }
        
        _isQuranEnabled.value = PrayerPreferences.isQuranEnabled(getApplication())
    }

    fun setDefaultLocation() {
        _locationText.value = "Jakarta, Indonesia (Default)"
        _latitude.value = -6.2088
        _longitude.value = 106.8456
        PrayerPreferences.saveLocation(getApplication(), "Jakarta", "Indonesia", "Asia/Jakarta")
        WidgetUpdateHelper.updateWidgets(getApplication())
        hasLocationBeenFetched = true
        fetchPrayersByCity("Jakarta", "Indonesia")
    }

    // Called when returning from Settings, and on app foreground/resume, to ensure ViewModel has latest data
    fun refreshLocationData() {
        val useGps = PrayerPreferences.useGps(getApplication())

        if (useGps) {
            // GPS mode: get a real fresh fix instead of trusting a possibly-stale cached value
            // (fixes widget/app showing old location after the device has physically moved).
            Log.i("PrayerViewModel", "refreshLocationData: GPS enabled, fetching fresh location...")
            fetchCurrentLocation()
            return
        }

        Log.i("PrayerViewModel", "Refetching location data from preferences...")
        val savedCity = PrayerPreferences.getCity(getApplication())
        val savedCountry = PrayerPreferences.getCountry(getApplication())
        val lat = PrayerPreferences.getLatitude(getApplication())
        val lon = PrayerPreferences.getLongitude(getApplication())

        _locationText.value = "$savedCity, $savedCountry"
        _latitude.value = lat
        _longitude.value = lon
        
        Log.i("PrayerViewModel", "Refreshed data: City=$savedCity, GPS=$useGps, Lat=$lat")
        
        // Re-fetch prayers with updated location
        fetchPrayersByCoordinates(lat, lon)
    }

    fun fetchCurrentLocation() {
        // CRITICAL FIX: If GPS is disabled in preferences, DO NOT fetch GPS location!
        // This prevents overwriting the manual location with "Default Jakarta" when GPS permission is missing.
        val useGps = PrayerPreferences.useGps(getApplication())
        if (!useGps) {
            Log.w("PrayerViewModel", "fetchCurrentLocation called but useGps is FALSE. Aborting GPS fetch to preserve manual location.")
            return
        }

        viewModelScope.launch {
            // Show loading state
            _locationText.value = "Getting your location..."

            try {
                // Add timeout handling
                withTimeout(15000L) { // 15 second timeout
                    locationManager.getCurrentLocation().collect { locationData ->
                        if (locationData != null) {
                            currentLocationData = locationData
                            hasLocationBeenFetched = true
                            _locationText.value = "${locationData.cityName}, ${locationData.countryName}"
                            _latitude.value = locationData.latitude
                            _longitude.value = locationData.longitude
                            Log.i("PrayerViewModel", "Got location: ${locationData.cityName}, ${locationData.countryName}")

                            // Save GPS location to SharedPreferences
                            PrayerPreferences.saveGpsLocation(
                                getApplication(),
                                locationData.latitude,
                                locationData.longitude,
                                locationData.cityName,
                                locationData.countryName,
                                TimeZone.getDefault().id
                            )

                            // Update widget with new location
                            WidgetUpdateHelper.updateWidgets(getApplication())

                            // Fetch prayers by coordinates
                            fetchPrayersByCoordinates(locationData.latitude, locationData.longitude)
                        } else {
                            Log.w("PrayerViewModel", "Location is null, using default")
                            setDefaultLocation()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("PrayerViewModel", "Location fetch failed or timed out: ${e.message}, using default")
                setDefaultLocation()
            }
        }
    }

    // Public helper to retry the last fetch
    fun retry() {
        // Always try to fetch current location first
        if (currentLocationData != null) {
            // If we have previous location data, refetch prayers for that location
            fetchPrayersByCoordinates(currentLocationData!!.latitude, currentLocationData!!.longitude)
        } else {
            // If no location data yet, try to fetch current location again
            fetchCurrentLocation()
        }
    }


    private fun fetchHijriDate() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val dateFormat = java.text.SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                val todayStr = dateFormat.format(Date())
                val urlString = "https://api.aladhan.com/v1/gToH/$todayStr"
                
                val url = URL(urlString)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                
                if (connection.responseCode == 200) {
                    val stream = connection.inputStream
                    val reader = java.io.BufferedReader(java.io.InputStreamReader(stream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()
                    
                    val json = JSONObject(response.toString())
                    val data = json.optJSONObject("data")
                    val hijri = data?.optJSONObject("hijri")
                    
                    val day = hijri?.optString("day") ?: ""
                    val month = hijri?.optJSONObject("month")?.optString("en") ?: ""
                    val year = hijri?.optString("year") ?: ""
                    
                    if (day.isNotEmpty() && month.isNotEmpty() && year.isNotEmpty()) {
                        _hijriDate.value = "$day $month $year"
                    }
                }
                connection.disconnect()
            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Error fetching Hijri date: ${e.message}")
            }
        }
    }
    
    private fun calculatePrayers(latitude: Double, longitude: Double, explicitTimezoneId: String? = null) {
        // Fetch Hijri date in parallel
        fetchHijriDate()

        // Cancel previous calculation if it's still running
        calculationJob?.cancel()
        calculationJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            Log.i("PrayerViewModel", "Starting offline calculation for lat=$latitude, lon=$longitude, explicitTZ=$explicitTimezoneId")

            try {
                // Resolve TimeZone: 
                // 1. Try to get stored timezone.
                val storedTzId = PrayerPreferences.getTimeZoneId(getApplication())
                // USE EXPLICIT IF AVAILABLE, OTHERWISE STORED
                var effectiveTimeZone = if (explicitTimezoneId != null) {
                     TimeZone.getTimeZone(explicitTimezoneId)
                } else if (storedTzId != null) {
                     TimeZone.getTimeZone(storedTzId)
                } else {
                     null
                }
                
                // CRITICAL FIX: Validate if stored timezone makes sense for this longitude
                // If we switched from Manual (London) to GPS (Jakarta), stored might be valid ID ("Europe/London") but wrong for location.
                if (effectiveTimeZone != null) {
                    val tzOffsetMillis = effectiveTimeZone.rawOffset
                    val estimatedOffsetMillis = (longitude / 15.0 * 3600000).toLong()
                    val diffHours = Math.abs(tzOffsetMillis - estimatedOffsetMillis) / 3600000.0
                    
                    if (diffHours > 2.0) {
                        Log.w("PrayerViewModel", "Stored TimeZone ${effectiveTimeZone.id} is suspicious for lon $longitude (diff $diffHours hours). Ignoring.")
                        effectiveTimeZone = null // Force re-evaluation
                    }
                }
                
                // 2. If null, we need to guess or use system.
                if (effectiveTimeZone == null) {
                    val systemTz = TimeZone.getDefault()
                    val systemOffsetMillis = systemTz.rawOffset
                    
                    // Estimate target offset (15 deg = 1 hour = 3600000 ms)
                    val estimatedOffsetMillis = (longitude / 15.0 * 3600000).toLong()
                    
                    // Difference in hours
                    val diffHours = Math.abs(systemOffsetMillis - estimatedOffsetMillis) / 3600000.0
                    
                    if (diffHours < 2.0) {
                        // If the target is within ~2 timezones of the device, it's safer/better to use the System TimeZone 
                        // (it handles DST and political rules better than raw GMT).
                        // e.g. User in Jakarta (GMT+7) searching for Surabaya (GMT+7).
                        Log.i("PrayerViewModel", "Target location roughly matches System Timezone. Using System Default: ${systemTz.id}")
                        effectiveTimeZone = systemTz
                    } else {
                        // Far away. Construct a proper GMT id.
                        // Format MUST be "GMT+07:00" or "GMT-05:00" for guaranteed parsing.
                        val hours = Math.round(longitude / 15.0).toInt()
                        val sign = if (hours >= 0) "+" else "-"
                        val absHours = Math.abs(hours)
                        val gmtId = String.format(Locale.US, "GMT%s%02d:00", sign, absHours)
                        
                        Log.w("PrayerViewModel", "Timezone is NULL and far from system. Using estimated: $gmtId")
                        effectiveTimeZone = TimeZone.getTimeZone(gmtId)
                    }
                
                    // Trigger background fetch to get precise timezone ID (e.g. "Europe/Berlin")
                    fetchAndSaveRealTimeZone(latitude, longitude)
                } 
                
                Log.i("PrayerViewModel", "Calculation using TimeZone: ${effectiveTimeZone!!.id} (${effectiveTimeZone.displayName})")
                
                // Re-sync 'now' to current UTC time but in the target timezone
                val now = Calendar.getInstance(effectiveTimeZone)
                now.time = Date() // Set to current instant
                
                val calcMethodStr = PrayerPreferences.getCalculationMethod(getApplication())
                val juristicStr = PrayerPreferences.getJuristicMethod(getApplication())
                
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

                _calculationMethodName.value = calcMethod.displayName

                // Perform calculation
                val rawMap = app.prayertimeplus.com.utils.PrayerTimeCalculator.calculate(
                    latitude,
                    longitude,
                    now,
                    calcMethod,
                    juristicMethod
                )

                if (rawMap.isNotEmpty()) {
                    cachedRawTimings = rawMap
                    
                    // Save to preferences for widget
                    PrayerPreferences.savePrayerData(getApplication(), rawMap, _hijriDate.value)
                    
                    updatePrayerListFromCache(rawMap)
                    _errorMessage.value = null
                } else {
                    _prayers.value = emptyList()
                    _errorMessage.value = "Failed to calculate prayer times"
                }

            } catch (e: kotlinx.coroutines.CancellationException) {
                Log.i("PrayerViewModel", "Calculation cancelled")
                throw e
            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Failed to calculate", e)
                _prayers.value = emptyList()
                _errorMessage.value = e.message ?: "Calculation error"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun fetchAndSaveRealTimeZone(lat: Double, lon: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Aladhan Timings endpoint returns meta.timezone
                val dateFormat = java.text.SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                val todayStr = dateFormat.format(Date())
                // Use timingsByCity if we had city, but coordinates is safer
                // https://api.aladhan.com/v1/timings/17-07-2007?latitude=51.508515&longitude=-0.1254872&method=2
                // We just want the timezone from meta
                
                val urlString = "https://api.aladhan.com/v1/timings/$todayStr?latitude=$lat&longitude=$lon&method=4" // Method doesn't matter for timezone
                Log.i("PrayerViewModel", "Fetching real timezone from: $urlString")
                
                val url = URL(urlString)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                
                if (connection.responseCode == 200) {
                    val stream = connection.inputStream
                    val reader = java.io.BufferedReader(java.io.InputStreamReader(stream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()
                    
                    val json = JSONObject(response.toString())
                    val data = json.optJSONObject("data")
                    val meta = data?.optJSONObject("meta")
                    val timezoneId = meta?.optString("timezone")
                    
                    Log.i("PrayerViewModel", "API Response Timezone: $timezoneId")
                    
                    if (!timezoneId.isNullOrEmpty()) {
                        Log.i("PrayerViewModel", "Fetched real timezone: $timezoneId. Saving to preferences...")
                        // Save it
                        PrayerPreferences.saveTimeZoneId(getApplication(), timezoneId)
                        // Trigger Recalc on Main Thread - although prefsListener should catch it too
                        withContext(Dispatchers.Main) {
                            Log.i("PrayerViewModel", "Calling calculatePrayers from fetchAndSaveRealTimeZone directly with EXPLICIT ID.")
                            calculatePrayers(lat, lon, timezoneId)
                        }
                    } else {
                         Log.w("PrayerViewModel", "Fetched timezone is empty or null.")
                    }
                } else {
                    Log.e("PrayerViewModel", "Error fetching timezone: Response Code ${connection.responseCode}")
                }
                connection.disconnect()
            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Error fetching real timezone: ${e.message}", e)
            }
        }
    }

    // Replace old fetch references
    fun fetchPrayersByCoordinates(latitude: Double, longitude: Double) {
         calculatePrayers(latitude, longitude)
    }

    fun fetchPrayersByCity(city: String, country: String) {
        val lat = _latitude.value
        val lon = _longitude.value
        if (lat != 0.0 && lon != 0.0) {
            calculatePrayers(lat, lon)
        } else {
            // Check prefs
             val pLat = PrayerPreferences.getLatitude(getApplication())
             val pLon = PrayerPreferences.getLongitude(getApplication())
             if (pLat != 0.0 && pLon != 0.0) {
                 calculatePrayers(pLat, pLon)
             } else {
                 // Fallback to Jakarta default as per original logic
                 calculatePrayers(-6.2088, 106.8456)
             }
        }
    }

    override fun onCleared() {
        super.onCleared()
        PrayerPreferences.getPreferences(getApplication()).unregisterOnSharedPreferenceChangeListener(prefsListener)
    }

    private fun updatePrayerListFromCache(rawMap: Map<String, String>) {
        val order = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
        val listItems = order.mapNotNull { name ->
            val rawTime = rawMap[name]
            if (rawTime == null) null else {
                val correctedTime = applyCorrection(rawTime, name)
                PrayerItem(name = name, timeText = correctedTime)
            }
        }
        _prayers.value = listItems
        
        // Schedule notifications for Today + Next 9 Days (Total 10 Days)
        scheduleFutureNotifications(10)
        
        // Force widget update to reflect new corrections
        app.prayertimeplus.com.utils.WidgetUpdateHelper.updateWidgets(getApplication())
    }

    private fun scheduleFutureNotifications(days: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            val context = getApplication<Application>()
            val baseLat = _latitude.value
            val baseLon = _longitude.value
            
            // If location is invalid, don't schedule
            if (baseLat == 0.0 && baseLon == 0.0) return@launch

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
            
            // Calculate timezone exactly as calculatePrayers does
            val storedTzId = PrayerPreferences.getTimeZoneId(context)
            var effectiveTimeZone = if (storedTzId != null) TimeZone.getTimeZone(storedTzId) else TimeZone.getDefault()
            
            // Loop for X days
            for (i in 0 until days) {
                val calendar = Calendar.getInstance(effectiveTimeZone)
                calendar.add(Calendar.DAY_OF_YEAR, i)
                
                // Calculate for this specific date
                val rawMap = app.prayertimeplus.com.utils.PrayerTimeCalculator.calculate(
                    baseLat,
                    baseLon,
                    calendar,
                    calcMethod,
                    juristicMethod
                )
                
                if (rawMap.isNotEmpty()) {
                    val order = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
                    val listItems = order.mapNotNull { name ->
                        val rawTime = rawMap[name]
                        if (rawTime == null) null else {
                            // Apply same corrections
                            val correctedTime = applyCorrection(rawTime, name)
                            PrayerItem(name = name, timeText = correctedTime)
                        }
                    }
                    
                    // Schedule for this specific date
                    PrayerNotificationManager.schedulePrayerNotificationsForDate(context, listItems, calendar)
                }
            }
            Log.i("PrayerViewModel", "Scheduled notifications for next $days days")
        }
    }

    private fun applyCorrection(originalTime: String, prayerName: String): String {
        try {
            // originalTime is "HH:mm"
            val parts = originalTime.split(":")
            if (parts.size != 2) return originalTime

            var hour = parts[0].toInt()
            var minute = parts[1].toInt()

            val correction = PrayerPreferences.getCorrection(getApplication(), prayerName)
            if (correction != 0) {
                 Log.i("PrayerViewModel", "Applying CORRECTION to $prayerName: $originalTime + $correction min")
            } else {
                 // Log at debug level to confirm no correction
                 Log.d("PrayerViewModel", "No CORRECTION for $prayerName: $originalTime")
            }
            
            if (correction == 0) return originalTime

            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.add(Calendar.MINUTE, correction)

            val newHour = cal.get(Calendar.HOUR_OF_DAY)
            val newMinute = cal.get(Calendar.MINUTE)

            val result = String.format(Locale.getDefault(), "%02d:%02d", newHour, newMinute)
            Log.i("PrayerViewModel", "Correction Result for $prayerName: $originalTime -> $result")
            return result
        } catch (e: Exception) {
            return originalTime
        }
    }
}
