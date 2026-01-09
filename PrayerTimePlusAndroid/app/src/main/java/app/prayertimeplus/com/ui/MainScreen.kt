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
    isLocationDenied: Boolean = false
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

    if (isLocationDenied) {
        LocationDeniedScreen(modifier = modifier)
    } else {
        Scaffold(
            modifier = modifier,
            bottomBar = {
                val colors = MaterialTheme.colorScheme
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    shadowElevation = 3.dp,
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(colors.primary, colors.secondary)
                                )
                            )
                            .navigationBarsPadding()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        AppScreen.entries.forEach { screen ->
                            NavigationBarItem(
                                icon = {
                                    Icon(
                                        imageVector = screen.icon,
                                        contentDescription = screen.title,
                                        modifier = Modifier.size(24.dp),
                                        tint = if (selectedTab == screen)
                                            colors.onPrimary
                                        else
                                            colors.onPrimary.copy(alpha = 0.5f)
                                    )
                                },
                                label = {
                                    Text(
                                        text = screen.title,
                                        style = if (selectedTab == screen) {
                                            MaterialTheme.typography.labelMedium.copy(
                                                shadow = Shadow(
                                                    color = Color.Black.copy(alpha = 0.3f),
                                                    offset = Offset(0f, 2f),
                                                    blurRadius = 4f
                                                ),
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                            )
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        },
                                        color = if (selectedTab == screen)
                                            colors.onPrimary
                                        else
                                            colors.onPrimary.copy(alpha = 0.5f)
                                    )
                                },
                                selected = selectedTab == screen,
                                onClick = { selectedTab = screen },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.onPrimary,
                                    selectedTextColor = colors.onPrimary,
                                    unselectedIconColor = colors.onPrimary.copy(alpha = 0.5f),
                                    unselectedTextColor = colors.onPrimary.copy(alpha = 0.5f),
                                    indicatorColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            when (selectedTab) {
                AppScreen.PRAYER_TIMES -> {
                    // PrayerHomeScreen extends behind status bar with gradient
                    // Only apply bottom padding for navigation bar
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
                        onLocationClick = onLocationClick
                    )
                }
                AppScreen.QIBLA -> {
                    // QiblaScreen has light background that extends behind status bar
                    // Only apply bottom padding for navigation bar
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
                     SettingsScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = paddingValues.calculateBottomPadding())
                     )
                }
            }
        }
    }
}

