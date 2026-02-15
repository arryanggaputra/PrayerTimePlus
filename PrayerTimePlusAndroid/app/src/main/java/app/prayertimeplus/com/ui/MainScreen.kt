package app.prayertimeplus.com.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import app.prayertimeplus.com.ui.quran.QuranScreen

enum class AppScreen(val title: String, val icon: ImageVector) {
    PRAYER_TIMES("Prayer Times", Icons.Default.Schedule),
    QIBLA("Qibla", Icons.Default.Explore),
    QURAN("Quran", Icons.Default.Book),
    SETTINGS("Settings", Icons.Default.Settings)
}

// Helper to find Activity from Context
private fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    prayers: List<PrayerItem> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    hijriDate: String? = null,
    locationText: String = "Unknown Location",
    onLocationClick: () -> Unit = {},
    latitude: Double = 0.0,
    longitude: Double = 0.0,
    isLocationDenied: Boolean = false,
    calculationMethodName: String = "",
    onLocationChanged: () -> Unit = {},
    isQuranEnabled: Boolean = false,
    onQuranToggled: (Boolean) -> Unit = {}
) {
    var selectedTab by remember  { mutableStateOf(AppScreen.PRAYER_TIMES) }
    var isQuranDetailActive by remember { mutableStateOf(false) }
    val view = LocalView.current
    
    // Reset tab if Quran disabled while selected
    LaunchedEffect (isQuranEnabled) {
        if (!isQuranEnabled && selectedTab == AppScreen.QURAN) {
            selectedTab = AppScreen.PRAYER_TIMES
        }
    }

    // Update status bar icon color based on selected tab
    LaunchedEffect(selectedTab) {
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            // Prayer Times has dark gradient, needs white icons
            // Qibla, Quran, Settings has light background, needs dark icons
            isAppearanceLightStatusBars = selectedTab == AppScreen.QIBLA || selectedTab == AppScreen.SETTINGS || selectedTab == AppScreen.QURAN
        }
    }

    var navigationEvent by remember { mutableStateOf<String?>(null) }

    if (isLocationDenied) {
        LocationDeniedScreen(modifier = modifier)
    } else {
        Scaffold (
            modifier = modifier,
            bottomBar = {
                if (!(selectedTab == AppScreen.QURAN && isQuranDetailActive)) {
                    val colors = MaterialTheme.colorScheme
                    NavigationBar (
                        containerColor = Color.White,
                        tonalElevation = 8.dp
                    ) {
                        val screens = if (isQuranEnabled) AppScreen.entries else AppScreen.entries.filter { it != AppScreen.QURAN }
                        
                        screens.forEach { screen ->
                            val isSelected = selectedTab == screen
                            NavigationBarItem(
                                icon = {
                                    Icon(
                                        imageVector = screen.icon,
                                        contentDescription = screen.title
                                    )
                                },
                                label = {
                                    Text(
                                        text = screen.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
                                    )
                                },
                                selected = isSelected,
                                onClick = {
                                    selectedTab = screen
                                    if (screen == AppScreen.PRAYER_TIMES) {
                                        onRetry()
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.primary,
                                    selectedTextColor = colors.primary,
                                    indicatorColor = colors.primary.copy(alpha = 0.1f),
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                )
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            when (selectedTab) {
                AppScreen.PRAYER_TIMES -> {
                    PrayerHomeScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = paddingValues.calculateBottomPadding()),
                        locationText = locationText,
                        prayers = prayers,
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        onRetry = onRetry,
                        hijriDate = hijriDate,
                        onLocationClick = { 
                            selectedTab = AppScreen.SETTINGS
                            navigationEvent = "location_settings"
                        },
                        onCalculationMethodClick = {
                            selectedTab = AppScreen.SETTINGS
                            navigationEvent = "calculation_method_settings"
                        },
                        calculationMethodName = calculationMethodName
                    )
                }
                AppScreen.QIBLA -> {
                    QiblaScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = paddingValues.calculateBottomPadding()),
                        latitude = latitude,
                        longitude = longitude,
                        locationText = locationText
                    )
                }
                AppScreen.QURAN -> {
                    QuranScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = paddingValues.calculateBottomPadding()),
                        onDetailVisibilityChanged = { isQuranDetailActive = it }
                    )
                }
                AppScreen.SETTINGS -> {
                     SettingsNavHost(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = paddingValues.calculateBottomPadding()),
                        onLocationChanged = onLocationChanged,
                        startDestination = navigationEvent ?: "settings_menu",
                        onNavigationHandled = { navigationEvent = null },
                        isQuranEnabled = isQuranEnabled,
                        onQuranToggled = onQuranToggled
                     )
                }
            }
        }
    }
}


