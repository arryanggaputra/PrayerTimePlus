# Prayer Time Plus — Android ☪️

The Android client for Prayer Time Plus: prayer times, Qibla compass, a prayer tracker, and a
Quran reader, built with Jetpack Compose and Material Design 3.

Published on [Google Play](https://play.google.com/store/apps/details?id=app.prayertimeplus.com).

For the project-wide overview (both platforms) see the [root README](../README.md); for
architecture notes see [`docs/CONTEXT.md`](../docs/CONTEXT.md).

## Features 🌟

### Prayer Times
- **Real-time prayer schedule** - Displays all five daily prayers (Fajr, Dhuhr, Asr, Maghrib, Isha) plus Sunrise
- **Live countdown** - Shows time remaining until the next prayer
- **Current prayer indicator** - Highlights the ongoing prayer time
- **Hijri date display** - Shows the Islamic calendar date alongside Gregorian date
- **Auto-location** - Automatically detects your location via GPS for accurate prayer times
- **Manual location refresh** - Tap the location to update your current position
- **Persistent storage** - Remembers your last location for quick app startup
- **Prayer tracker** - Log completed prayers and track daily streaks

### Qibla Compass
- **Real-time compass** - Uses device sensors to detect orientation
- **Qibla direction** - Calculates and displays the direction to Kaaba in Mecca
- **Visual indicators** - Clear arrow pointing towards Qibla with cardinal directions
- **Location-aware** - Automatically adjusts based on your GPS coordinates
- **Degree display** - Shows exact bearing to Qibla in degrees

### Quran Reader
- **Full Quran text** - Uthmanic and IndoPak font options, offline-capable via local SQLite cache
- **Multiple translations** - Downloadable, swappable translation layers
- **Bookmarks** - Save and revisit verses
- **Verse actions** - Copy Arabic text or translation directly from a verse

### Home Screen Widget
- **Quick access** - View prayer times directly from your home screen
- **Always up-to-date** - Automatically updates with your current location
- **Compact design** - Fits nicely on any home screen layout

## Technical Stack 🛠️

### Architecture & Framework
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM (Model-View-ViewModel)
- **Minimum SDK**: 24 (Android 7.0)
- **Target SDK**: 35 (Android 15)

### Key Libraries
- **Jetpack Compose** - Modern declarative UI toolkit
- **Material Design 3** - Latest Material Design components
- **Kotlin Coroutines** - Asynchronous programming
- **StateFlow** - Reactive state management
- **ViewModel** - Lifecycle-aware state management
- **Google Play Services Location** - GPS location services

Networking is deliberately dependency-free: raw `HttpURLConnection` + `org.json`, no
Retrofit/OkHttp/kotlinx-serialization.

### APIs Used
- **Aladhan API** (https://aladhan.com/prayer-times-api) - used only to convert today's Gregorian
  date to a Hijri date string. Prayer times themselves are always computed locally/offline.
- **AlQuranDB** (`alqurandb.com`) - canonical Arabic text and translations for the Quran reader.
  See [`docs/openapi.json`](../docs/openapi.json) for the spec.
- **Quran.com API** (`api.quran.com/api/v4`) - localized chapter/surah metadata only.

### Sensors & Hardware
- **GPS** - Location detection for accurate prayer times
- **Rotation Vector Sensor** - Device orientation for Qibla compass
- **Magnetometer & Accelerometer** - Compass functionality

## Permissions 📋

- **ACCESS_FINE_LOCATION** - For accurate GPS-based prayer time calculations
- **ACCESS_COARSE_LOCATION** - Fallback for approximate location
- **INTERNET** - To fetch Hijri dates and Quran content

## Build Instructions 💾

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 11 or higher
- Android SDK 35
- Gradle 8.0+

### Build

```bash
cd android
./gradlew installDebug
```

Or use the helper script from this directory: `./run-android.sh`. Or open this directory in
Android Studio and click "Run".

## Project Structure 📁

```
app/src/main/java/app/prayertimeplus/com/
├── MainActivity.kt                 # Main activity with window configuration
├── PrayerViewModel.kt             # ViewModel for prayer times and location
├── QuranViewModel.kt              # ViewModel for the Quran reader
├── LocationManager.kt             # GPS location handling
├── data/                          # Quran SQLite repository/helpers
├── network/                       # HTTP client definitions
├── receivers/                     # BootReceiver, PrayerAlarmReceiver
├── ui/
│   ├── MainScreen.kt              # Tab navigation container
│   ├── PrayerHomeScreen.kt        # Prayer times display screen
│   ├── QiblaScreen.kt             # Qibla compass screen
│   ├── quran/                     # Quran reader screens
│   └── theme/                     # Material theme configuration
├── utils/
│   ├── PrayerPreferences.kt       # SharedPreferences wrapper
│   ├── PrayerTimeCalculator.kt    # Prayer time calculation
│   └── WidgetUpdateHelper.kt      # Widget update utilities
└── widget/
    └── PrayerTimeWidget.kt        # Home screen widget provider
```

## Configuration ⚙️

### Prayer Time Calculation Method

The app uses **ISNA (Islamic Society of North America)** method by default. See
[`docs/CONTEXT.md`](../docs/CONTEXT.md) for the full calculation method catalog and the
non-obvious rules (safety offsets, Isha interval-based methods, etc).

### Default Location

If location permission is denied, the app defaults to Jakarta, Indonesia
(`-6.2088, 106.8456`).

## Theme Colors

Edit colors in `app/src/main/java/app/prayertimeplus/com/ui/theme/Color.kt`.

## Troubleshooting 🔧

### Location not updating
- Ensure location permissions are granted
- Check if GPS is enabled on device
- Try tapping the location text to manually refresh

### Compass not working
- Check if device has magnetometer sensor
- Calibrate compass by moving device in figure-8 motion
- Keep device flat for best accuracy

## License

See the [root LICENSE](../LICENSE).
