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

    // Cache raw timings to allow re-applying corrections without network call
    private var cachedRawTimings: Map<String, String>? = null

    // App Theme
    private val _appTheme = MutableStateFlow(app.prayertimeplus.com.ui.theme.AppTheme.GREEN)
    val appTheme: StateFlow<app.prayertimeplus.com.ui.theme.AppTheme> = _appTheme.asStateFlow()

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
    }

    fun setDefaultLocation() {
        _locationText.value = "Jakarta, Indonesia (Default)"
        _latitude.value = -6.2088
        _longitude.value = 106.8456
        PrayerPreferences.saveLocation(getApplication(), "Jakarta", "Indonesia")
        WidgetUpdateHelper.updateWidgets(getApplication())
        hasLocationBeenFetched = true
        fetchPrayersByCity("Jakarta", "Indonesia")
    }

    // Called when returning from Settings to ensure ViewModel has latest data
    fun refreshLocationData() {
        Log.i("PrayerViewModel", "Refetching location data from preferences...")
        val savedCity = PrayerPreferences.getCity(getApplication())
        val savedCountry = PrayerPreferences.getCountry(getApplication())
        val lat = PrayerPreferences.getLatitude(getApplication())
        val lon = PrayerPreferences.getLongitude(getApplication())
        val useGps = PrayerPreferences.useGps(getApplication())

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
                                locationData.countryName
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
                    
                    // Format: "14 Ramadan 1445" - We need to manually construct or rely on API "date" field
                    // iOS uses `result.data?.hijri?.formatted`? No, struct definition not visible but let's check JSON
                    // Aladhan API returns formatted string often under `date` or we build it.
                    // Let's assume we want "Day Month Year"
                    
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
    
    private fun calculatePrayers(latitude: Double, longitude: Double) {
        // Fetch Hijri date in parallel
        fetchHijriDate()

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            Log.i("PrayerViewModel", "Starting offline calculation for lat=$latitude, lon=$longitude")

            try {
                val now = Calendar.getInstance()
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

            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Failed to calculate", e)
                _prayers.value = emptyList()
                _errorMessage.value = e.message ?: "Calculation error"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Replace old fetch references
    fun fetchPrayersByCoordinates(latitude: Double, longitude: Double) {
         calculatePrayers(latitude, longitude)
    }

    fun fetchPrayersByCity(city: String, country: String) {
        // City-based lookup is harder offline without a geocoding database.
        // For now, we reuse the existing latitude/longitude if available, or warn.
        // But the init block sets default lat/lon for Jakarta if mostly offline.
        // If the user manually inputs city (which isn't in requirements yet, just coords/location),
        // we normally rely on the LocationManager to give us coords.
        // If this method is called, it's likely from legacy code or init.
        // We will just use the current known lat/long from state or prefs.
        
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
        
        // Schedule notifications for the updated list
        PrayerNotificationManager.schedulePrayerNotifications(getApplication(), listItems)
        
        // Force widget update to reflect new corrections
        app.prayertimeplus.com.utils.WidgetUpdateHelper.updateWidgets(getApplication())
    }

    private fun applyCorrection(originalTime: String, prayerName: String): String {
        try {
            // originalTime is "HH:mm"
            val parts = originalTime.split(":")
            if (parts.size != 2) return originalTime

            var hour = parts[0].toInt()
            var minute = parts[1].toInt()

            val correction = PrayerPreferences.getCorrection(getApplication(), prayerName)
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
}
