# PrayerTimePlus — Project Context

Reference doc for an AI agent (or human) picking up work on either client. Focused on domain
knowledge and architecture that isn't obvious from file names alone. For Quran *feature/UI* detail,
see `documentation/QuranFeature.md` — this doc only covers Quran at the architecture level.

## Project overview

PrayerTimePlus is a prayer-time companion app (prayer times, Qibla compass, prayer tracker, Quran
reader) shipped as two independently-coded native clients that are meant to behave as one product:
an iOS app in SwiftUI (`prayertimeplus/prayertimeplus/`) and an Android app in Kotlin/Compose
(`PrayerTimePlusAndroid/app/src/main/java/app/prayertimeplus/com/`). There is no shared code or
shared package between the two — domain logic (prayer time math, availability rules, tracker rules)
is hand-ported and re-implemented per platform, so the two codebases can and do drift (see the
"sync vs divergence" section at the bottom).

## Domain model

- **Prayer** — one of six daily events computed in this fixed order: `Fajr, Sunrise, Dhuhr, Asr,
  Maghrib, Isha`. Sunrise is informational only; it is not a prayer and is never toggleable in the
  tracker.
- **CalculationMethod** — an astronomical-angle preset (MWL, ISNA, EGYPT, MAKKAH, KARACHI, TEHRAN,
  JAFARI, FRANCE, RUSSIA, INDONESIA, MALAYSIA, SINGAPORE, GULF, KUWAIT, QATAR, TURKEY, DUBAI,
  TUNISIA, ALGERIA, MOROCCO, PORTUGAL, JORDAN — 22 total, identical set on both platforms). Each
  method supplies a `fajrAngle`, `ishaAngle` (or `ishaInterval` minutes after Maghrib when
  `ishaAngle == 0`), and optionally a `maghribAngle` or `maghribInterval`. Default is `MWL`.
- **JuristicMethod** — `STANDARD` (Shafi/Maliki/Hanbali) vs `HANAFI`, which only affects the Asr
  shadow-length factor (1 vs 2). Default is `STANDARD`.
- **Correction** — a manual, per-prayer-name integer offset in minutes (range -60..+60), persisted
  per prayer, applied *after* the calculator + its built-in safety offset. This is how a user nudges
  the app to match their local mosque's announced time. It is independent of calculation
  method/juristic method and is never reset when those change.
- **Prayer tracker / log** — a per-date, per-prayer boolean completion map, feature-gated by a
  `quran`-style toggle (`prayer_tracker_enabled`, default **off**). A "streak" and "perfect day" are
  defined as 5/5 of the *toggleable* prayers (Fajr, Dhuhr, Asr, Maghrib, Isha — Sunrise excluded)
  completed for that date.
- **Qibla** — the great-circle initial bearing from the user's current coordinates to the Kaaba,
  fixed at `21.4225° N, 39.8262° E` on both platforms, rendered as a compass needle offset from the
  device's live heading.
- **Hijri date** — not computed locally; fetched from a remote Gregorian→Hijri conversion endpoint
  (see External APIs).
- **Quran bookmark/translation model** — see `documentation/QuranFeature.md`; at the architecture
  level, "translation" means a downloadable, swappable text layer keyed by `translationId`
  (e.g. `arabic_base`, `indonesian_ministry`, `english_sahih`) layered over the canonical Arabic text.

## Prayer time calculation rules (non-obvious)

Both platforms port the same PrayTimes.org-style algorithm (`PrayerTimeCalculator` on each side):
sun declination + equation of time from a Julian-day offset, solved per prayer via an hour-angle
equation, then converted from local mean time to the device's timezone using a longitude correction.
Things that are easy to miss when changing this code:

- **"Safety offset" (ihtiyāṭ) is a second, built-in adjustment layer**, separate from the
  user-facing "Correction". It's added in *minutes* after the raw angle-based time is computed:
  `Fajr +2, Sunrise +0, Dhuhr +1, Asr +1, Maghrib +1, Isha +2`. On iOS this single table applies to
  every calculation method. **On Android, `INDONESIA` gets its own override table**
  (`Fajr +2, Sunrise -2, Dhuhr +2, Asr +2, Maghrib +2, Isha +2`), added later and tuned empirically
  against a third-party app's published times (see inline comments in
  `PrayerTimePlusAndroid/.../utils/PrayerTimeCalculator.kt`). iOS never received this override — so
  for `INDONESIA`, Dhuhr/Asr/Maghrib/Isha can differ by several minutes between the two apps today.
  This is drift, not a deliberate platform difference.
- **Maghrib is "sunset" unless the method defines a maghrib angle.** Methods like `TEHRAN` and
  `JAFARI` use a small positive maghrib angle (civil twilight start) instead of geometric sunset;
  most others just alias Maghrib = Sunset, optionally shifted by a few minutes
  (`maghribInterval`, e.g. Jordan +5 min, Portugal +3 min, Malaysia/Singapore +2 min).
- **Isha can be angle-based or interval-based.** When `ishaAngle == 0` (Makkah, Gulf, Qatar,
  Portugal), Isha is instead `Maghrib + ishaInterval minutes` (90 min for Makkah/Gulf/Qatar, 77 min
  for Portugal) rather than a twilight-angle solve.
- **Asr depends on juristic method only** via the shadow factor in `asrAngle` (`STANDARD` = 1,
  `HANAFI` = 2); nothing else in the pipeline branches on juristic method.
- **Longitude correction happens once, at formatting time**, not during the angle solve: `localHours
  = solvedHours - longitude/15 + tzOffsetHours`, then normalized into `[0, 24)`. A `NaN` input
  (polar-latitude edge case where the hour-angle equation has no solution) is formatted as `"00:00"`
  rather than propagating — both platforms guard this explicitly.
- **User "Correction" is applied outside the calculator entirely** — in `PrayerViewModel` on iOS and
  in both `PrayerViewModel`/`BootReceiver` on Android — by re-parsing the already-formatted `HH:mm`
  string and adding minutes with day wraparound. It is not passed into `PrayerTimeCalculator.calculate`.

## Location & Qibla

- Two location modes: **GPS** (continuous updates, auto-saves city/country/lat/lon on move, and
  auto-reverse-geocodes) and **manual** (user-picked city). A `useGps` flag drives which.
- **Fallback location is hardcoded identically on both platforms**: Jakarta, `-6.2088, 106.8456`,
  used whenever no location has ever been saved.
- iOS throttles reverse-geocoding to avoid API throttling: only re-geocodes when the device has
  moved >1000 m or >60 s have elapsed since the last geocode (`LocationManager.swift`). Android's
  location flow (`LocationManager.kt`) is one-shot per request (`setMaxUpdates(1)`), not continuous,
  so this throttle doesn't apply there — a structural difference, not just a tuning difference.
- **Precision divergence**: Android persists latitude/longitude as `Float` in `SharedPreferences`
  (`PrayerPreferences.kt`), iOS persists as `Double`. Negligible for prayer-time accuracy in
  practice, but worth knowing if exact lat/lon round-tripping ever matters.
- Qibla bearing is the same great-circle formula on both platforms (identical Kaaba constants).
  iOS additionally applies an adaptive low-pass filter to the raw compass heading to avoid the
  359°→0° jump and jitter (`CompassManager.swift`, `alpha` 0.05–0.28 depending on how fast the
  heading is changing); Android compares the raw device azimuth directly against the target
  bearing with a tolerance window. Visual result should be equivalent; smoothing behavior will feel
  different.

## Notifications & background scheduling

Both platforms recompute and (re)schedule prayer alerts for the **next 10 days** whenever
settings/location change, but via very different native primitives:

- **iOS**: `UNUserNotificationCenter` local notifications, pre-built and scheduled ahead of time
  (`NotificationManager.swift`). All pending notifications are cleared and the full 10-day batch
  (6 prayers × 10 days = 60) is rescheduled on every recalculation — kept under iOS's 64-pending-local-notification
  cap deliberately (see comment in `PrayerViewModel.calculatePrayers`). Because iOS has no reliable
  always-on background scheduler for this, `AppDelegate` wires the legacy
  `performFetchWithCompletionHandler` background-fetch API to recalculate and reschedule
  opportunistically. Each prayer/day has a unique notification identifier
  (`prayer_<name>_<epochSeconds>`), and sound is either the bundled Adzan file or system default,
  selectable per-user (`adzan_sound_enabled`).
- **Android**: `AlarmManager` exact alarms (`setExactAndAllowWhileIdle`, falling back by API level),
  one `PendingIntent` per (prayer name, day-of-year, year) hash, firing a `BroadcastReceiver`
  (`PrayerAlarmReceiver`) that builds and shows the system notification *at fire time* rather than
  ahead of time (`PrayerNotificationManager.kt`). Because `AlarmManager` alarms do **not** survive a
  reboot, there's a dedicated `BootReceiver` that re-runs the full 10-day calculation + correction +
  scheduling pipeline on `ACTION_BOOT_COMPLETED`. iOS needs no boot receiver since
  `UNCalendarNotificationTrigger`s are OS-persisted. Android also uses two separate notification
  channels (default vs Adzan sound) because channel sound is immutable once created on API 26+;
  iOS can just set sound per-request.
- The Android home-screen widget (`PrayerTimeWidget.kt`) is on a **separate** scheduling path: it
  self-registers its own inexact repeating 1-minute `AlarmManager` alarm purely to refresh its
  `RemoteViews` display, unrelated to the prayer-alarm notification pipeline above. iOS's widget
  (WidgetKit, not shown in the reviewed file list) is instead refreshed reactively via
  `WidgetCenter.shared.reloadAllTimelines()` called from `PrayerPreferences` every time a
  location/correction/calculation-method/tracker preference is written.

## Prayer tracker / log

- Storage is an offline-first map: `{ "yyyy-MM-dd": { "Fajr": true, "Dhuhr": false, ... } }`, JSON
  blob under one key (`prayer_logs`). iOS stores it in an **App Group** `UserDefaults` suite
  (`group.com.prayertimeplus.shared`) so the iOS widget can read it too; Android stores it in plain
  (non-shared) `SharedPreferences` — there's no Android equivalent of the App Group sharing, so the
  Android widget cannot currently read tracker completion state the way iOS's theoretically can.
- `canTogglePrayer`: Sunrise is **never** toggleable; any other prayer can only be toggled once its
  time has passed or is current (prevents marking a future prayer complete). Both platforms encode
  this identically.
- **Known behavioral divergence** in "current prayer" lookup (`getCurrentPrayer`): iOS returns
  `nil` if no prayer has passed yet (e.g. before Fajr, early morning); **Android instead falls back
  to returning the last prayer in the list (Isha)** in that same window. Any UI that highlights "the
  current prayer" will behave differently between platforms in the pre-Fajr window.
- Streak = consecutive days, walking backward from today, with exactly 5/5 toggleable-prayer
  completions; breaks on the first day that isn't a perfect 5. `getBestStreak()` on iOS is a stub
  that just returns the current streak (no historical "best" is actually persisted yet) — flagged
  in-code as a TODO.
- `cleanupOldLogs(olderThanDays: 90)` exists on both platforms to prune old entries for storage/privacy,
  but is a utility method, not wired into any automatic schedule on either platform as reviewed.

## Quran

Short on purpose — see **`documentation/QuranFeature.md`** for the full UI/UX and feature spec.
At the architecture level: the Quran feature is gated by a `quran_enabled` flag that defaults to
**off** on both platforms, and lives behind its own repository/client layer per platform (see
External APIs and Platform architecture below for how the two platforms differ in caching strategy).

## External APIs

- **`alqurandb.com`** ("AlQuranDB API") — the primary, self-hosted Quran content API. Serves the
  canonical Arabic text (`/api/quran/{sura}`), the catalog of available translations
  (`/api/translations/`), per-surah/per-verse translation text, and bulk translation downloads in
  several formats (`/api/translations/download/{id}/{json|csv|sqlite|xml|xlsx}`) used for offline
  caching. **`openapi.json` and `quranapi.json` at the repo root are the same spec** (byte-identical
  in their early content) — despite the names suggesting "prayer API" vs "Quran API", both document
  this one AlQuranDB service. Neither file documents a prayer-times API.
- **`api.quran.com/api/v4`** (Quran.com public API) — used only for localized chapter/surah
  *metadata* (`/chapters?language=...`: simple name, Arabic name, translated meaning, verse count,
  revelation place). It is never used for verse text.
- **`api.aladhan.com/v1`** (Aladhan) — used on both platforms **only** to convert today's Gregorian
  date to a Hijri date string via `/gToH/{dd-MM-yyyy}`. Actual prayer times are **never** fetched
  from Aladhan (or any network service) in the live app — they're always computed locally/offline by
  `PrayerTimeCalculator`. Note: iOS's `APIService.fetchTimings` still calls Aladhan's `/timings`
  endpoint and is fully implemented, but nothing in `PrayerViewModel` calls it — it appears to be
  dead/legacy code left over from an earlier network-based implementation.

## Platform architecture

| | iOS | Android |
|---|---|---|
| UI | SwiftUI | Jetpack Compose |
| MVVM state | `ObservableObject` + `@Published`, Combine pipelines | `AndroidViewModel` + `StateFlow`/`MutableStateFlow` |
| DI / wiring | None — manual composition, static/singleton helpers (`PrayerPreferences`, `NotificationManager.shared`) | None — manual composition, singleton `object`s (`PrayerPreferences`, `PrayerNotificationManager`, `WidgetUpdateHelper`); `NetworkModule.kt` is an explicit empty stub left after removing a Retrofit/OkHttp setup in favor of raw sockets |
| Prefs persistence | `UserDefaults`, App Group suite `group.com.prayertimeplus.shared` (shared with widget) | plain `SharedPreferences` (app-private, not shared with widget) |
| Quran persistence | flat cached JSON file per translation under `Caches/translations/<id>/data.json` | dedicated SQLite DB (`QuranDatabaseHelper`) storing Arabic base text + every translation as rows; Arabic base is downloaded surah-by-surah as a prerequisite before any translation import |
| Networking | `async/await` + `URLSession` + `Codable` | raw `HttpURLConnection` + `org.json` (no Retrofit/OkHttp/kotlinx-serialization by design) |
| Background prayer scheduling | `UNUserNotificationCenter` pre-scheduled local notifications + legacy `performFetchWithCompletionHandler` | `AlarmManager` exact alarms + `BroadcastReceiver` (`PrayerAlarmReceiver`) + `BootReceiver` for reboot survival |
| Widget refresh | `WidgetCenter.reloadAllTimelines()` triggered reactively from preference writes | `AppWidgetProvider` self-scheduling its own repeating 1-minute `AlarmManager` alarm |
| Location | `CLLocationManager`, continuous updates, throttled reverse geocode | Fused Location Provider, one-shot request per fetch |

## Where iOS and Android must stay in sync vs where divergence is fine

**Must stay in sync** (shared domain rules; a change on one side without the other is a product bug):
- The `CalculationMethod` catalog and each method's `fajrAngle`/`ishaAngle`/`ishaInterval`/
  `maghribAngle`/`maghribInterval` values, including the quirky fixed-minute methods (Jordan,
  Portugal, Malaysia/Singapore).
- The ihtiyāṭ "safety offset" table — **currently out of sync** (Android has an `INDONESIA`-specific
  override, iOS doesn't). Worth a deliberate decision: port it to iOS or document it as
  Android-only tuning.
- The `JuristicMethod` Asr shadow-factor rule.
- `PrayerAvailabilityHelper` semantics (Sunrise never toggleable; toggle only once time has passed)
  — **currently out of sync** on the `getCurrentPrayer` fallback behavior before Fajr (iOS: `nil`,
  Android: wraps to Isha). Should be reconciled one way or the other.
- Correction semantics (per-prayer-name minute offset, -60..+60, applied post-calculation, day-wrap
  on overflow).
- Tracker/streak definition (5/5 of the toggleable prayers, Sunrise excluded).
- Default fallback location (Jakarta), default calculation method (`MWL`), default juristic method
  (`STANDARD`), and the external API base URLs/endpoints and what each is used for (Section above).
- Feature-flag defaults that affect first-run behavior (e.g. `quran_enabled` and
  `prayer_tracker_enabled` both default to **off** on both platforms today — keep that aligned if
  either changes).

**Fine to diverge** (native platform concerns, not domain rules):
- Widget technology and its refresh cadence/mechanism.
- Background scheduling primitive (local notifications vs AlarmManager+BroadcastReceiver+BootReceiver).
- Local persistence engine choice (UserDefaults/App-Group vs SharedPreferences+SQLite), as long as
  the stored *values* represent the same domain state.
- Quran offline-cache implementation (flat JSON cache vs SQLite) — an implementation detail as long
  as the same translations/verses end up available offline.
- Compass smoothing/filtering specifics, as long as both converge on the same Qibla bearing.
- Networking library choice (URLSession/Codable vs raw HttpURLConnection/org.json) — both are
  already deliberately dependency-free, so this one is actually in parity, just implemented with
  different platform-native primitives.
