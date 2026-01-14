package app.prayertimeplus.com.ui.theme

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private fun getDarkColorScheme(theme: AppTheme): ColorScheme {
    return when (theme) {
        AppTheme.BLUE -> darkColorScheme(
            primary = BluePrimaryDark,
            secondary = BlueSecondaryDark,
            tertiary = GoldAccentDark,
            background = DarkSurface,
            surface = DarkSurface,
            onPrimary = LightText,
            onSecondary = LightText,
            onTertiary = LightText,
            onBackground = LightText,
            onSurface = LightText
        )
        AppTheme.PURPLE -> darkColorScheme(
            primary = PurplePrimaryDark,
            secondary = PurpleSecondaryDark,
            tertiary = GoldAccentDark,
            background = DarkSurface,
            surface = DarkSurface,
            onPrimary = LightText,
            onSecondary = LightText,
            onTertiary = LightText,
            onBackground = LightText,
            onSurface = LightText
        )
        AppTheme.BROWN -> darkColorScheme(
            primary = BrownPrimaryDark,
            secondary = BrownSecondaryDark,
            tertiary = GoldAccentDark,
            background = DarkSurface,
            surface = DarkSurface,
            onPrimary = LightText,
            onSecondary = LightText,
            onTertiary = LightText,
            onBackground = LightText,
            onSurface = LightText
        )
        else -> darkColorScheme( // GREEN
            primary = GreenPrimaryDark,
            secondary = GreenSecondaryDark,
            tertiary = GoldAccentDark,
            background = DarkSurface,
            surface = DarkSurface,
            onPrimary = LightText,
            onSecondary = LightText,
            onTertiary = LightText,
            onBackground = LightText,
            onSurface = LightText
        )
    }
}

private fun getLightColorScheme(theme: AppTheme): ColorScheme {
    return when (theme) {
        AppTheme.BLUE -> lightColorScheme(
            primary = BluePrimary,
            secondary = BlueSecondary,
            tertiary = GoldAccent,
            background = OffWhite,
            surface = OffWhite,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onTertiary = DarkText,
            onBackground = DarkText,
            onSurface = DarkText
        )
        AppTheme.PURPLE -> lightColorScheme(
            primary = PurplePrimary,
            secondary = PurpleSecondary,
            tertiary = GoldAccent,
            background = OffWhite,
            surface = OffWhite,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onTertiary = DarkText,
            onBackground = DarkText,
            onSurface = DarkText
        )
        AppTheme.BROWN -> lightColorScheme(
            primary = BrownPrimary,
            secondary = BrownSecondary,
            tertiary = GoldAccent,
            background = OffWhite,
            surface = OffWhite,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onTertiary = DarkText,
            onBackground = DarkText,
            onSurface = DarkText
        )
        else -> lightColorScheme( // GREEN
            primary = GreenPrimary,
            secondary = GreenSecondary,
            tertiary = GoldAccent,
            background = OffWhite,
            surface = OffWhite,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onTertiary = DarkText,
            onBackground = DarkText,
            onSurface = DarkText
        )
    }
}

@Composable
fun PrayerTimePlusTheme(
    // Force light mode by default and disable dynamic color so UI stays consistent
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    appTheme: AppTheme = AppTheme.GREEN,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    
    val colorScheme = when {
        // keep support for dynamic color if explicitly enabled, but default is consistent light
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        
        darkTheme -> getDarkColorScheme(appTheme)
        else -> getLightColorScheme(appTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}