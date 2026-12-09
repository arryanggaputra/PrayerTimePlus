# Prayer Time Plus

A prayer-time companion app — prayer times, Qibla compass, prayer tracker, and a Quran reader —
shipped as two independently-coded native clients for iOS and Android.

- **iOS**: [App Store](https://apps.apple.com/id/app/prayer-time-plus/id6757590973)
- **Android**: [Google Play](https://play.google.com/store/apps/details?id=app.prayertimeplus.com)

## Repository layout

```
ios/        SwiftUI app + widget extension (Xcode project)
android/    Kotlin/Compose app (Gradle project)
docs/       Architecture notes, feature specs, API reference
```

The two clients share no code — domain logic (prayer-time math, availability rules, tracker rules)
is independently implemented per platform. See [`docs/CONTEXT.md`](docs/CONTEXT.md) for the full
architecture writeup, including where the two platforms are expected to stay in sync and where they
may deliberately diverge.

## Getting started

### iOS
Open `ios/prayertimeplus.xcodeproj` in Xcode and run the `prayertimeplus` scheme.

### Android
```bash
cd android
./gradlew installDebug
```
Or use the helper script: `android/run-android.sh`.

## Documentation

- [`docs/CONTEXT.md`](docs/CONTEXT.md) — domain model and cross-platform architecture notes
- [`docs/QuranFeature.md`](docs/QuranFeature.md) — Quran feature UI/UX and technical spec
- [`docs/openapi.json`](docs/openapi.json) — OpenAPI spec for the Quran content API this app consumes

## License

All rights reserved. See [`LICENSE`](LICENSE).
