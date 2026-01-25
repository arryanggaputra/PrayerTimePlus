package app.prayertimeplus.com

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import app.prayertimeplus.com.ui.MainScreen
import app.prayertimeplus.com.ui.SplashScreen
import app.prayertimeplus.com.ui.theme.PrayerTimePlusTheme
import app.prayertimeplus.com.utils.PrayerNotificationManager
import app.prayertimeplus.com.utils.PrayerPreferences
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val vm: PrayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("MainActivity", "onCreate - initializing UI and ViewModel")

        enableEdgeToEdge()
        
        // Initialize Notification Channel
        PrayerNotificationManager.createNotificationChannel(this)

        setContent {
            val appThemeState = vm.appTheme.collectAsState()

            // Force the app to use the light theme consistently
            PrayerTimePlusTheme(darkTheme = false, dynamicColor = false, appTheme = appThemeState.value) {
                val prayersState = vm.prayers.collectAsState(initial = emptyList())
                val isLoadingState = vm.isLoading.collectAsState(initial = false)
                val errorState = vm.errorMessage.collectAsState(initial = null)
                val hijriState = vm.hijriDate.collectAsState(initial = null)
                val locationState = vm.locationText.collectAsState(initial = "Loading location...")
                val latitudeState = vm.latitude.collectAsState(initial = 0.0)
                val longitudeState = vm.longitude.collectAsState(initial = 0.0)
                val calculationMethodState = vm.calculationMethodName.collectAsState(initial = "")

                var showSplash by remember { mutableStateOf(true) }
                var isLocationDenied by remember { mutableStateOf(false) }

                // Splash Screen Timer
                LaunchedEffect(Unit) {
                    delay(2000)
                    showSplash = false
                }

                // Location permission launcher
                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
                    val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
                    
                    // We don't strictly block on notification permission, just log it
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                         val notifGranted = permissions[Manifest.permission.POST_NOTIFICATIONS] ?: false
                         Log.d("MainActivity", "Notification permission granted: $notifGranted")
                    }

                    if (fineLocationGranted || coarseLocationGranted) {
                        Log.d("MainActivity", "Location permission granted")
                        isLocationDenied = false
                        vm.fetchCurrentLocation()
                    } else {
                        Log.d("MainActivity", "Location permission denied")
                        isLocationDenied = true
                        vm.setDefaultLocation()
                    }
                }

                // Request location permission on first composition
                LaunchedEffect(Unit) {
                    // Check if GPS is enabled in preferences
                    val useGps = PrayerPreferences.useGps(this@MainActivity)
                    Log.d("MainActivity", "LaunchedEffect: useGps = $useGps")
                    
                    // Only request GPS if use_gps is true
                    if (useGps) {
                        Log.d("MainActivity", "GPS is ON - checking if we need to fetch location")
                        // Check if we already have a saved location from previous session
                        val hasLocationSaved = PrayerPreferences.getCity(this@MainActivity) != "Jakarta" ||
                                              PrayerPreferences.useGps(this@MainActivity)

                        // Only fetch location if we don't have any saved location yet
                        if (!hasLocationSaved) {
                            Log.d("MainActivity", "No saved location - requesting GPS")
                            val hasLocationPermission = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            
                            val needsNotifPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            } else false

                            if (hasLocationPermission && !needsNotifPermission) {
                                Log.d("MainActivity", "Has permissions - calling fetchCurrentLocation()")
                                vm.fetchCurrentLocation()
                            } else {
                                Log.d("MainActivity", "Missing permissions - launching permission request")
                                val permissionsToRequest = mutableListOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                
                                locationPermissionLauncher.launch(permissionsToRequest.toTypedArray())
                            }
                        } else {
                            Log.d("MainActivity", "Location already saved - skipping GPS fetch")
                        }
                    } else {
                        Log.d("MainActivity", "GPS is OFF - using saved manual location")
                    }
                    // If GPS is disabled or location is already saved, ViewModel will use saved location from init
                }

                // Reference loading/error for lint and debugging (read values directly)
                Log.d("MainActivity", "prayers=${prayersState.value.size}, isLoading=${isLoadingState.value}, error=${errorState.value}")

                // Set status bar to transparent so header gradient shows through
                SideEffect {
                    val window = this@MainActivity.window
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                }

                if (showSplash) {
                    SplashScreen()
                } else {
                    var onboardingCompleted by remember { mutableStateOf(PrayerPreferences.isOnboardingCompleted(this@MainActivity)) }
                    
                    if (!onboardingCompleted) {
                         app.prayertimeplus.com.ui.OnboardingScreen(
                             onFinish = {
                                 onboardingCompleted = true
                                 // Permissions might have been granted in onboarding, refresh location if needed
                                 if (PrayerPreferences.useGps(this@MainActivity)) {
                                     vm.fetchCurrentLocation()
                                 }
                             }
                         )
                    } else {
                        MainScreen(
                            prayers = prayersState.value,
                            modifier = Modifier.fillMaxSize(),
                            isLoading = isLoadingState.value,
                            errorMessage = errorState.value,
                            onRetry = { vm.retry() },
                            hijriDate = hijriState.value,
                            locationText = locationState.value,
                            latitude = latitudeState.value,
                            longitude = longitudeState.value,
                            onLocationClick = {
                                Log.d("MainActivity", "Location text clicked - refetching location")
                                vm.fetchCurrentLocation()
                            },
                            isLocationDenied = isLocationDenied,
                            calculationMethodName = calculationMethodState.value,
                            onLocationChanged = {
                                Log.d("MainActivity", "Location changed callback received - refreshing data")
                                vm.refreshLocationData()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    PrayerTimePlusTheme {
        MainScreen()
    }
}