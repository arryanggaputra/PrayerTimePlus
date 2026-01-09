@file:Suppress("unused", "UNUSED_PARAMETER", "MemberVisibilityCanBePrivate")

package app.prayertimeplus.com

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.prayertimeplus.com.ui.PrayerItem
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

    // Hijri date (readable string) provided by Aladhan gToH API
    private val _hijriDate = MutableStateFlow<String?>(null)
    val hijriDate: StateFlow<String?> = _hijriDate.asStateFlow()

    // Location text for display
    private val _locationText = MutableStateFlow("Loading location...")
    val locationText: StateFlow<String> = _locationText.asStateFlow()

    // Latitude and longitude for Qibla compass
    private val _latitude = MutableStateFlow(0.0)
    val latitude: StateFlow<Double> = _latitude.asStateFlow()

    private val _longitude = MutableStateFlow(0.0)
    val longitude: StateFlow<Double> = _longitude.asStateFlow()

    // Current location data
    private var currentLocationData: LocationData? = null

    // Flag to track if location has been fetched before
    private var hasLocationBeenFetched = false

    init {
        // Log creation - location and prayers will be fetched when permission is granted
        Log.i("PrayerViewModel", "ViewModel created")

        // Check if we have saved location from previous session
        val savedCity = PrayerPreferences.getCity(getApplication())
        val useGps = PrayerPreferences.useGps(getApplication())

        if (useGps) {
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
                // GPS coordinates not valid, use default
                setDefaultLocation()
            }
        } else {
            // Use saved city/country - set default coordinates for Jakarta
            _locationText.value = "$savedCity, ${PrayerPreferences.getCountry(getApplication())}"
            _latitude.value = -6.2088
            _longitude.value = 106.8456
            hasLocationBeenFetched = true
            fetchPrayersByCity(savedCity, PrayerPreferences.getCountry(getApplication()))
        }

        // fetch today's Hijri date from Aladhan
        fetchHijriForToday()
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

    fun fetchCurrentLocation() {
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
        fetchHijriForToday()
    }

    // Fetch Hijri date for today using Aladhan gToH API: https://api.aladhan.com/v1/gToH?date=DD-MM-YYYY
    fun fetchHijriForToday() {
        viewModelScope.launch {
            try {
                val now = Calendar.getInstance()
                val day = now.get(Calendar.DAY_OF_MONTH)
                val month = now.get(Calendar.MONTH) + 1
                val year = now.get(Calendar.YEAR)
                val dateStr = String.format(Locale.getDefault(), "%02d-%02d-%04d", day, month, year)
                Log.i("PrayerViewModel", "Fetching Hijri for date: $dateStr")

                val hijriText = withContext(Dispatchers.IO) {
                    var conn: HttpURLConnection? = null
                    try {
                        val urlStr = "https://api.aladhan.com/v1/gToH/$dateStr"
                        val url = URL(urlStr)
                        conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            connectTimeout = 5000
                            readTimeout = 5000
                        }
                        conn.connect()
                        val code = conn.responseCode
                        Log.i("PrayerViewModel", "Aladhan gToH HTTP code: $code")

                        if (code != 200) {
                            Log.w("PrayerViewModel", "HTTP error $code for Hijri date")
                            return@withContext null
                        }

                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val root = JSONObject(body)
                        val code_str = root.optString("code")

                        if (code_str != "200") {
                            Log.w("PrayerViewModel", "API returned code: $code_str")
                            return@withContext null
                        }

                        val data = root.optJSONObject("data")
                        val hijriObj = data?.optJSONObject("hijri")

                        if (hijriObj != null) {
                            val hDay = hijriObj.optString("day")
                            val hMonthObj = hijriObj.optJSONObject("month")
                            val hMonthName = hMonthObj?.optString("en") ?: ""
                            val hYear = hijriObj.optString("year")

                            if (hDay.isNotEmpty() && hYear.isNotEmpty() && hMonthName.isNotEmpty()) {
                                "$hDay $hMonthName $hYear AH"
                            } else {
                                null
                            }
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        Log.w("PrayerViewModel", "Failed to fetch Hijri date: ${e.message}")
                        null
                    } finally {
                        try { conn?.disconnect() } catch (_: Exception) {}
                    }
                }

                _hijriDate.value = hijriText
                Log.i("PrayerViewModel", "Hijri date set to: $hijriText")

            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Unhandled error fetching hijri", e)
                _hijriDate.value = null
            }
        }
    }

    fun fetchPrayersByCoordinates(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            Log.i("PrayerViewModel", "Starting fetchPrayersByCoordinates for lat=$latitude, lon=$longitude")

            try {
                // Perform network I/O on IO dispatcher and return parsed items
                val items = withContext(Dispatchers.IO) {
                    var conn: HttpURLConnection? = null
                    try {
                        val urlStr = "https://api.aladhan.com/v1/timings?latitude=$latitude&longitude=$longitude&method=2"
                        Log.i("PrayerViewModel", "Fetching URL: $urlStr")

                        val url = URL(urlStr)
                        conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            connectTimeout = 10000
                            readTimeout = 10000
                        }
                        conn.connect()
                        val code = conn.responseCode
                        Log.i("PrayerViewModel", "HTTP response code: $code")
                        if (code != 200) throw Exception("HTTP error: $code")

                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val root = JSONObject(body)
                        val data = root.optJSONObject("data")
                        val timings = data?.optJSONObject("timings")
                        if (timings != null) {
                            val order = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
                            val listItems = order.mapNotNull { name ->
                                val t = timings.optString(name)
                                if (t.isNullOrEmpty()) null else PrayerItem(name = name, timeText = t.take(5))
                            }
                            listItems
                        } else {
                            Log.w("PrayerViewModel", "No timings found in response: $body")
                            emptyList<PrayerItem>()
                        }
                    } catch (e: Exception) {
                        Log.w("PrayerViewModel", "Failed to fetch prayer times in IO", e)
                        emptyList<PrayerItem>()
                    } finally {
                        try { conn?.disconnect() } catch (_: Exception) {}
                    }
                }

                // Update state on main thread
                if (items.isNotEmpty()) {
                    _prayers.value = items
                    _errorMessage.value = null
                } else {
                    _prayers.value = emptyList()
                    _errorMessage.value = "No prayer times available"
                }
            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Failed to fetch prayer times", e)
                _prayers.value = emptyList()
                _errorMessage.value = e.message ?: "Failed to fetch prayer times"
            } finally {
                _isLoading.value = false
                Log.i("PrayerViewModel", "Finished fetchPrayersByCoordinates: isLoading=${_isLoading.value}, error=${_errorMessage.value}")
            }
        }
    }

    fun fetchPrayersByCity(city: String, country: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            Log.i("PrayerViewModel", "Starting fetchPrayersByCity for $city, $country")

            try {
                // Perform network I/O on IO dispatcher and return parsed items
                val items = withContext(Dispatchers.IO) {
                    var conn: HttpURLConnection? = null
                    try {
                        val urlCity = URLEncoder.encode(city, "UTF-8")
                        val urlCountry = URLEncoder.encode(country, "UTF-8")
                        val urlStr = "https://api.aladhan.com/v1/timingsByCity?city=$urlCity&country=$urlCountry&method=2"
                        Log.i("PrayerViewModel", "Fetching URL: $urlStr")

                        val url = URL(urlStr)
                        conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            connectTimeout = 10000
                            readTimeout = 10000
                        }
                        conn.connect()
                        val code = conn.responseCode
                        Log.i("PrayerViewModel", "HTTP response code: $code")
                        if (code != 200) throw Exception("HTTP error: $code")

                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val root = JSONObject(body)
                        val data = root.optJSONObject("data")
                        val timings = data?.optJSONObject("timings")
                        if (timings != null) {
                            val order = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
                            val listItems = order.mapNotNull { name ->
                                val t = timings.optString(name)
                                if (t.isNullOrEmpty()) null else PrayerItem(name = name, timeText = t.take(5))
                            }
                            listItems
                        } else {
                            Log.w("PrayerViewModel", "No timings found in response: $body")
                            emptyList<PrayerItem>()
                        }
                    } catch (e: Exception) {
                        Log.w("PrayerViewModel", "Failed to fetch prayer times in IO", e)
                        emptyList<PrayerItem>()
                    } finally {
                        try { conn?.disconnect() } catch (_: Exception) {}
                    }
                }

                // Update state on main thread
                if (items.isNotEmpty()) {
                    _prayers.value = items
                    _errorMessage.value = null
                } else {
                    _prayers.value = emptyList()
                    _errorMessage.value = "No prayer times available"
                }
            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Failed to fetch prayer times", e)
                _prayers.value = emptyList()
                _errorMessage.value = e.message ?: "Failed to fetch prayer times"
            } finally {
                _isLoading.value = false
                Log.i("PrayerViewModel", "Finished fetchPrayersByCity: isLoading=${_isLoading.value}, error=${_errorMessage.value}")
            }
        }
    }
}
