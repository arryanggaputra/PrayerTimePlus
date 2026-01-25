package app.prayertimeplus.com.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun SettingsNavHost(
    modifier: Modifier = Modifier,
    onLocationChanged: () -> Unit = {}
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "settings_menu",
        modifier = modifier
    ) {
        composable("settings_menu") {
            SettingsMenuScreen(
                onLocationClick = { navController.navigate("location_settings") },
                onCalculationMethodClick = { navController.navigate("calculation_method_settings") },
                onNotificationsClick = { navController.navigate("notification_settings") },
                onCorrectionsClick = { navController.navigate("prayer_corrections") }
            )
        }

        composable("location_settings") {
            LocationSettingsView(
                onBack = { 
                    onLocationChanged() // Refresh data when leaving settings
                    navController.popBackStack() 
                },
                onManualLocationClick = { navController.navigate("manual_location_search") }
            )
        }

        composable("manual_location_search") {
            ManualLocationSearchView(
                onBack = { navController.popBackStack() },
                onLocationSelected = { 
                    onLocationChanged() // Refresh data immediately after selection
                    navController.popBackStack() 
                }
            )
        }

        composable("calculation_method_settings") {
            CalculationMethodSettingsView(
                onBack = { navController.popBackStack() }
            )
        }

        composable("notification_settings") {
            NotificationSettingsView(
                onBack = { navController.popBackStack() }
            )
        }

        composable("prayer_corrections") {
            PrayerCorrectionsView(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
