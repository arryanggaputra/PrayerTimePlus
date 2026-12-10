package app.prayertimeplus.com.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun SettingsNavHost(
    modifier: Modifier = Modifier,
    onLocationChanged: () -> Unit = {},
    startDestination: String = "settings_menu",
    onNavigationHandled: () -> Unit = {},
    isQuranEnabled: Boolean = false,
    onQuranToggled: (Boolean) -> Unit = {}
) {
    val navController = rememberNavController()

    // Handle deep link navigation when startDestination changes
    LaunchedEffect(startDestination) {
        if (startDestination != "settings_menu") {
            navController.navigate(startDestination) {
                // Ensure we don't build up a huge stack if user keeps clicking
                // pops up to settings_menu to avoid duplicates
                popUpTo("settings_menu") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onNavigationHandled()
        }
    }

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
                onCorrectionsClick = { navController.navigate("prayer_corrections") },
                onSupportClick = { navController.navigate("tip_jar") },
                isQuranEnabled = isQuranEnabled,
                onQuranToggled = onQuranToggled
            )
        }

        composable("location_settings") {
            LocationSettingsView(
                onBack = { 
                    onLocationChanged() // Refresh data when leaving settings
                    navController.popBackStack() 
                },
                onManualLocationClick = { navController.navigate("manual_location_search") },
                onLocationSaved = {
                    onLocationChanged() // Refresh data immediately after manual save
                }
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

        composable("tip_jar") {
            TipJarScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
