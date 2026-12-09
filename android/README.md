# Prayer Time Plus ☪️

A modern Android application for displaying Islamic prayer times with an integrated Qibla compass, built with Jetpack Compose and Material Design 3.

## Features 🌟

### Prayer Times
- **Real-time prayer schedule** - Displays all five daily prayers (Fajr, Dhuhr, Asr, Maghrib, Isha) plus Sunrise
- **Live countdown** - Shows time remaining until the next prayer
- **Current prayer indicator** - Highlights the ongoing prayer time
- **Hijri date display** - Shows the Islamic calendar date alongside Gregorian date
- **Auto-location** - Automatically detects your location via GPS for accurate prayer times
- **Manual location refresh** - Tap the location to update your current position
- **Persistent storage** - Remembers your last location for quick app startup

### Qibla Compass
- **Real-time compass** - Uses device sensors to detect orientation
- **Qibla direction** - Calculates and displays the direction to Kaaba in Mecca
- **Visual indicators** - Clear arrow pointing towards Qibla with cardinal directions
- **Location-aware** - Automatically adjusts based on your GPS coordinates
- **Degree display** - Shows exact bearing to Qibla in degrees

### Home Screen Widget
- **Quick access** - View prayer times directly from your home screen
- **Always up-to-date** - Automatically updates with your current location
- **Compact design** - Fits nicely on any home screen layout

## Screenshots 📱

<p align="center">
  <img src="screenshots/prayer_times.png" width="250" alt="Prayer Times Screen"/>
  <img src="screenshots/qibla_compass.png" width="250" alt="Qibla Compass Screen"/>
  <img src="screenshots/widget.png" width="250" alt="Home Screen Widget"/>
</p>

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
- **Retrofit** - HTTP client for API calls
- **Kotlinx Serialization** - JSON parsing
- **Google Play Services Location** - GPS location services

### APIs Used
- **Aladhan API** (https://aladhan.com/prayer-times-api)
  - Prayer times calculation
  - Hijri date conversion
  - Multiple calculation methods support

### Sensors & Hardware
- **GPS** - Location detection for accurate prayer times
- **Rotation Vector Sensor** - Device orientation for Qibla compass
- **Magnetometer & Accelerometer** - Compass functionality

## UI/UX Features 🎨

- **Beautiful gradient backgrounds** - Green gradient theme throughout the app
- **Transparent status bar** - Immersive full-screen experience
- **Dynamic status bar icons** - White on Prayer Times, dark on Qibla (adaptive)
- **Smooth animations** - Fade transitions for past prayers
- **Live clock** - Real-time seconds display
- **Tab navigation** - Easy switching between Prayer Times and Qibla
- **Responsive design** - Adapts to different screen sizes
- **Material You theming** - Follows system color schemes (optional)

## Permissions 📋

The app requires the following permissions:

- **ACCESS_FINE_LOCATION** - For accurate GPS-based prayer time calculations
- **ACCESS_COARSE_LOCATION** - Fallback for approximate location
- **INTERNET** - To fetch prayer times from Aladhan API

## Installation 💾

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 11 or higher
- Android SDK 35
- Gradle 8.0+

### Build Instructions

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/PrayerTimePlus.git
   cd PrayerTimePlus
   ```

2. **Open in Android Studio**
   - Open Android Studio
   - Select "Open an existing project"
   - Navigate to the cloned directory

3. **Sync Gradle**
   - Wait for Gradle sync to complete
   - Download any missing dependencies

4. **Run the app**
   ```bash
   ./gradlew assembleDebug
   # or
   ./gradlew installDebug
   ```
   
   Or simply click the "Run" button in Android Studio

## Project Structure 📁

```
app/src/main/java/app/prayertimeplus/com/
├── MainActivity.kt                 # Main activity with window configuration
├── PrayerViewModel.kt             # ViewModel for prayer times and location
├── LocationManager.kt             # GPS location handling
├── ui/
│   ├── MainScreen.kt              # Tab navigation container
│   ├── PrayerHomeScreen.kt        # Prayer times display screen
│   ├── QiblaScreen.kt             # Qibla compass screen
│   └── theme/                     # Material theme configuration
├── network/
│   ├── ApiService.kt              # Retrofit API definitions
│   └── NetworkModule.kt           # Network configuration
├── utils/
│   ├── PrayerPreferences.kt       # SharedPreferences wrapper
│   └── WidgetUpdateHelper.kt      # Widget update utilities
└── widget/
    └── PrayerTimeWidget.kt        # Home screen widget provider
```

## Configuration ⚙️

### Prayer Time Calculation Method

The app uses **ISNA (Islamic Society of North America)** method by default (method=2). You can modify this in `PrayerViewModel.kt`:

```kotlin
val urlStr = "https://api.aladhan.com/v1/timings?latitude=$latitude&longitude=$longitude&method=2"
```

Available methods:
- 0: Shia Ithna-Ashari
- 1: University of Islamic Sciences, Karachi
- 2: Islamic Society of North America (ISNA)
- 3: Muslim World League (MWL)
- 4: Umm al-Qura, Makkah
- 5: Egyptian General Authority of Survey
- 7: Institute of Geophysics, University of Tehran
- 8: Gulf Region
- 9: Kuwait
- 10: Qatar
- 11: Majlis Ugama Islam Singapura, Singapore
- 12: Union Organization Islamic de France
- 13: Diyanet İşleri Başkanlığı, Turkey

### Default Location

If location permission is denied, the app defaults to:
- **City**: Jakarta, Indonesia
- **Coordinates**: -6.2088°N, 106.8456°E

Modify in `PrayerViewModel.kt`:
```kotlin
fun setDefaultLocation() {
    _locationText.value = "Your City, Your Country (Default)"
    _latitude.value = YOUR_LATITUDE
    _longitude.value = YOUR_LONGITUDE
    // ...
}
```

## Features in Detail 🔍

### Prayer Times Calculation
The app calculates prayer times based on:
1. **GPS coordinates** - Most accurate method
2. **Saved location** - Uses last known location for faster startup
3. **Default location** - Falls back to Jakarta if location unavailable

### Qibla Direction Calculation
Uses the Haversine formula to calculate the great-circle distance and bearing from your location to the Kaaba (21.4225°N, 39.8262°E).

### Widget Updates
The home screen widget automatically updates when:
- App launches
- Location changes
- Prayer times are refreshed

## Customization 🎨

### Theme Colors

Edit colors in `app/src/main/java/app/prayertimeplus/com/ui/theme/Color.kt`:

```kotlin
val PrimaryGreen = Color(0xFF2E7D32)     // Main green color
val SecondaryGreen = Color(0xFF66BB6A)   // Lighter green
```

### Font

The app uses **Amiri** font for time displays. Modify in `Type.kt`:

```kotlin
val AmiriFont = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)
```

## Troubleshooting 🔧

### Location not updating
- Ensure location permissions are granted
- Check if GPS is enabled on device
- Try tapping the location text to manually refresh

### Prayer times incorrect
- Verify your location is correct
- Check if the calculation method suits your region
- Ensure internet connection for API calls

### Compass not working
- Check if device has magnetometer sensor
- Calibrate compass by moving device in figure-8 motion
- Keep device flat for best accuracy

## Contributing 🤝

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the project
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## License 📄

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Acknowledgments 🙏

- **Aladhan API** - For providing free Islamic prayer times API
- **Material Design** - For beautiful design guidelines
- **Jetpack Compose** - For modern Android UI development
- **Islamic community** - For inspiration and requirements

## Contact 📧

Project Link: [https://github.com/yourusername/PrayerTimePlus](https://github.com/yourusername/PrayerTimePlus)

---

Made with ❤️ for the Muslim community

**"Indeed, prayer has been decreed upon the believers a decree of specified times."** - Quran 4:103

