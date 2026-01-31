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
                // ... rest of UI ...
                MainScreen_Wrapper(vm, appThemeState)
            }
        }
    }
    
    // Wrapper to keep onCreate clean and allow onResume to be separate
    @Composable 
    private fun MainScreen_Wrapper(vm: PrayerViewModel, appThemeState: androidx.compose.runtime.State<app.prayertimeplus.com.ui.theme.AppTheme>) {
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
             val useGps = PrayerPreferences.useGps(this@MainActivity)
             if (useGps) {
                 val hasLocationSaved = PrayerPreferences.getCity(this@MainActivity) != "Jakarta" ||
                                       PrayerPreferences.useGps(this@MainActivity)

                 if (!hasLocationSaved) {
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
                         vm.fetchCurrentLocation()
                     } else {
                         val permissionsToRequest = mutableListOf(
                             Manifest.permission.ACCESS_FINE_LOCATION,
                             Manifest.permission.ACCESS_COARSE_LOCATION
                         )
                         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                             permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
                         }
                         locationPermissionLauncher.launch(permissionsToRequest.toTypedArray())
                     }
                 }
             }
         }

         // Set status bar to transparent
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
                          if (PrayerPreferences.useGps(this@MainActivity)) {
                              vm.fetchCurrentLocation()
                          }
                      }
                  )
             } else {                     MainScreen(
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
                             vm.fetchCurrentLocation()
                         },
                         isLocationDenied = isLocationDenied,
                         calculationMethodName = calculationMethodState.value,
                         onLocationChanged = {
                             vm.refreshLocationData()
                         },
                         isQuranEnabled = vm.isQuranEnabled.collectAsState(initial = false).value,
                         onQuranToggled = { enabled ->
                             PrayerPreferences.saveQuranEnabled(this@MainActivity, enabled)
                         }
                     )
                 }
         }
    }

    override fun onResume() {
        super.onResume()
        Log.d("MainActivity", "onResume - refreshing data")
        // Refresh data to ensure notifications are rescheduled and day is correct
        vm.refreshLocationData()
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    PrayerTimePlusTheme {
        MainScreen()
    }
}