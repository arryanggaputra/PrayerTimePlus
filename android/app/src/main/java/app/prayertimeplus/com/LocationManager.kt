package app.prayertimeplus.com

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.google.android.gms.location.FusedLocationProviderClient
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Locale

data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val cityName: String = "",
    val countryName: String = ""
)

class LocationManager(private val context: Context) {
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

    fun getCurrentLocation(): Flow<LocationData?> = callbackFlow {
        if (!hasLocationPermission()) {
            Log.w("LocationManager", "No location permission granted")
            trySend(null)
            close()
            return@callbackFlow
        }

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            10000L // 10 seconds
        ).apply {
            setMinUpdateIntervalMillis(5000L)
            setMaxUpdates(1)
        }.build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    val geocoder = Geocoder(context, Locale.getDefault())
                    try {
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                        val cityName = addresses?.firstOrNull()?.locality ?: "Unknown"
                        val countryName = addresses?.firstOrNull()?.countryName ?: "Unknown"

                        Log.i("LocationManager", "Got location: $cityName, $countryName (${location.latitude}, ${location.longitude})")

                        trySend(
                            LocationData(
                                latitude = location.latitude,
                                longitude = location.longitude,
                                cityName = cityName,
                                countryName = countryName
                            )
                        )
                    } catch (e: Exception) {
                        Log.e("LocationManager", "Geocoder error", e)
                        trySend(
                            LocationData(
                                latitude = location.latitude,
                                longitude = location.longitude,
                                cityName = "Unknown",
                                countryName = "Unknown"
                            )
                        )
                    }
                }
                close()
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            Log.e("LocationManager", "Security exception when requesting location", e)
            trySend(null)
            close()
        }

        awaitClose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }
}

