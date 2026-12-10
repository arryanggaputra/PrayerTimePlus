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

## Versioning

The app version for both platforms lives in [`VERSION`](VERSION). To release a new version, change
it in a PR; Android reads it at build time and the iOS release workflow passes it to Xcode for both
the app and the widget. Also update `MARKETING_VERSION` in Xcode so local builds match.
Build numbers (iOS `CFBundleVersion`, Android `versionCode`) are set by CI from the run number.

Merging to `develop` or `main` releases automatically:
- **iOS**: every merge to `develop` or `main` touching `ios/` (or `VERSION`) is uploaded to TestFlight.
- **Android**: only merges to `main` are uploaded. A merge that changes `VERSION` is submitted to the
  Google Play **production** track (Google review, then live). Any other merge touching `android/`
  goes to the **internal** track.

## Documentation

- [`docs/CONTEXT.md`](docs/CONTEXT.md) — domain model and cross-platform architecture notes
- [`docs/QuranFeature.md`](docs/QuranFeature.md) — Quran feature UI/UX and technical spec
- [`docs/openapi.json`](docs/openapi.json) — OpenAPI spec for the Quran content API this app consumes

## License

All rights reserved. See [`LICENSE`](LICENSE).
