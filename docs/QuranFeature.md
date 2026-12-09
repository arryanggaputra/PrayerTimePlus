# 📖 Al-Quran Feature Documentation

Comprehensive documentation for the Al-Quran module in PrayerTimePlus.

---

## 🌟 Feature Overview

The Quran feature is designed to provide a premium, immersive, and highly customizable reading experience. It balances modern UI/UX principles with traditional Uthmanic aesthetics.

---

## 📱 User Interface & Experience

### 1. Surah List & Search
- **Scroll Persistence**: Search results and scroll position are preserved when navigating between list and detail views.
- **Auto-Hiding Search Bar**: The search bar smoothly slides up and disappears on scroll down to maximize reading space, and reappears on scroll up for quick access.
- **Dynamic Localization**: Surah names and meanings are fetched dynamically from the **Quran.com API**.
- **Language Sync**: Meanings automatically update based on the user's selected translation (e.g., Indonesian shows "Sapi Betina" for Al-Baqarah).
- **Search**: A card-style persistent search bar allows users to filter by Surah name or meaning instantly.

### 2. Reading Mode (Detail View)
- **Calligraphic Opening**: Every Surah (except At-Tawbah) begins with a beautiful **SVG-backed Bismillah** ornament for a consistent, high-quality look.
- **Uthmanic Aesthetics**: Uses the premium "Uthmanic" font for a classic mushaf feel.
- **Smart Navigation**: Remembers the last read Surah for quick access.

### 3. Ayah & Surah Numbering
- **Premium Badges**: High-contrast, large circular badges enclose the Ayah numbers.
- **Arabic Digits**: Numbering uses traditional Arabic glyphs (٠١٢٣) for authenticity.
- **Responsive Layout**: Badges scale and center perfectly even with large Uthmanic text.

---

## 🛠️ Core Functionality

### 1. Verse Interaction (Bottom Sheet)
Tapping any Ayah opens an interactive Menu (Bottom Sheet) with several actions:
- **Copy Verse**: Copies only the Arabic text to the clipboard.
- **Copy Translation**: Copies the translation text with Surah/Aya metadata.
- **Bookmark**: Toggles a bookmark for that specific verse.

### 2. Bookmark System
- **Quick Save**: Add bookmarks from the detail view bottom sheet.
- **Bookmark View**: A dedicated list view with premium card styling and Surah metadata.
- **Reliable Persistence**: Optimized logic prevents accidental duplicates and ensures state is saved across app restarts.
- **Delete Confirmation**: A Material 3 confirmation dialog prevents accidental bookmark removal.

### 3. Settings & Customization
A dedicated sub-view for personalizing the reading experience:
- **Dynamic Fonts**: Toggle between **Uthmanic** (Premium) and **IndoPak** fonts.
- **Font Size**: Real-time slider to adjust Arabic text scale.
- **Translation Selection**: Multi-select support for different languages and translators.
- **Offline Mode**: Ability to download full translations for offline reading.
- **Cache Management**: Button to clear downloaded data and refresh the local database.

---

## 🏗️ Technical Architecture

### MVVM Pattern
- **QuranViewModel**: Manages state for UI modes, search queries, localized metadata, and repository interactions.
- **QuranUiEvent**: Uses a SharedFlow to handle one-time UI events like Toasts or URL openings.

### Data Layer
- **QuranClient**: Handles network requests to `api.quran.com` (metadata) and `alqurandb.com` (verse text/translations).
- **QuranRepository**: Orchestrates data flow between the API and the local SQLite database (Room).
- **PrayerPreferences**: Manages persistent user settings (font size, selected translation, etc.).

### UI Stack
- **Jetpack Compose**: Built entirely with Compose for a reactive, modern UI.
- **Vector Graphics**: Uses Android Vector Drawables for resolution-independent calligraphy.
- **State Management**: Heavily utilizes `StateFlow` and `collectAsStateWithLifecycle` for efficient UI updates.

---

## 🚀 Key Improvements Made
- **SVG Transition**: Moved from Unicode ornaments to SVG for platform-wide consistency.
- **Dynamic Logic**: Switched from hardcoded lists to real-time API-driven localization.
- **UI Polishing**: Tightened vertical grids and removed unnecessary button backgrounds for a cleaner "Modern Minimalist" look.
