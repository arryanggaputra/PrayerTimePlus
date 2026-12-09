# Release Changelog - Prayer Time Plus

## Version [Latest]

### What's New (Play Store Version)
- **Improved Prayer Time Accuracy**: Implemented safety offsets for more precise local calculations.
- **Enhanced Timezone Support**: Fixed issues where manual locations incorrectly used the device's default timezone.
- **Reliable Home Widget**: The widget now correctly displays times for your selected location, even when traveling across timezones.
- **Instant UI Updates**: Fixed a background race condition—location and time updates now appear immediately without needing to restart the app.
- **Smoother Qibla Compass**: Advanced filtering implemented for a smoother, jitter-free compass experience with better haptic feedback.
- **Robust Notifications**: Re-engineered notification engine to ensure prayer alerts are scheduled reliably for up to 10 days in advance.
- **Bug Fixes & Refinements**: General UI polish, improved Hijri date accuracy, and better permission handling.

---

### Technical Change Log (Git Commit History)
- `f790eb0`: Add cancellation for ongoing prayer time calculations to prevent UI race conditions.
- `6b347fc`: Sync widget timezone logic with app preferences; force refresh on location Change.
- `32102b2`: Implement adaptive low-pass filter for Smoother Qibla rotation.
- `3fc4063`: Add method-specific prayer time safety offsets and logcat debugging tools.
- `9207c4a`: Improve GPS preference handling and notification intent routing.
- `da1601b`: Refine notification and location permission request logic.
- `0baed80`: Enhanced Quran feature integration and storage.
- `8064ef8`: Rate limiting for reverse geocoding to prevent API throttling.
- `eaf008f`: Multi-day notification scheduling (up to 10 days) and foreground data refresh.
