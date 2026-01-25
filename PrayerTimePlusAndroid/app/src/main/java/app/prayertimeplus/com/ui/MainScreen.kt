package app.prayertimeplus.com.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.ui.geometry.Offset

enum class AppScreen(val title: String, val icon: ImageVector) {
    PRAYER_TIMES("Prayer Times", Icons.Default.Schedule),
    QIBLA("Qibla", Icons.Default.Explore),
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
    onLocationChanged: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(AppScreen.PRAYER_TIMES) }
    val view = LocalView.current

    // Update status bar icon color based on selected tab
    LaunchedEffect(selectedTab) {
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            // Prayer Times has dark gradient, needs white icons
            // Qibla has light background, needs dark icons
            // Settings has light background, needs dark icons
            isAppearanceLightStatusBars = selectedTab == AppScreen.QIBLA || selectedTab == AppScreen.SETTINGS
        }
    }

    var navigationEvent by remember { mutableStateOf<String?>(null) }

    if (isLocationDenied) {
        LocationDeniedScreen(modifier = modifier)
    } else {
        Scaffold(
            modifier = modifier,
            bottomBar = {
                val colors = MaterialTheme.colorScheme
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp
                ) {
                    AppScreen.entries.forEach { screen ->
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
                AppScreen.SETTINGS -> {
                     SettingsNavHost(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = paddingValues.calculateBottomPadding()),
                        onLocationChanged = onLocationChanged,
                        startDestination = navigationEvent ?: "settings_menu",
                        onNavigationHandled = { navigationEvent = null }
                     )
                }
            }
        }
    }
}

