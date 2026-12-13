# Music Player — Visual-First & Lightweight Rules

## Core Identity & Scope
- App Name: Music Player
- Language: 100% Kotlin (No Java).
- UI Toolkit: 100% Jetpack Compose (No XML layouts, except Adaptive Icon & Locale XML resources).
- SDK Targets: minSdk = 26, targetSdk = 35+.
- Scope Policy: Lightweight and visual-first. NO heavy features (no equalizer, no Chromecast, no online lyrics scraper, no FFmpeg, no INTERNET permission).
- Offline Policy: 100% Local-First Full Offline.

## Visual Style (Inspired by PixelPlayer / Material 3 Expressive)
- Clean, fluid, expressive aesthetic:
  - Large rounded corners (24.dp–32.dp) on album artwork and cards.
  - Expressive spring-physics animations (`spring(dampingRatio = Spring.DampingRatioLowBouncy)`) between `MiniPlayerBar` and full-screen `NowPlayingSheet`.
  - Wavy progress indicator / squiggly seekbar when audio is playing.

## Theme, Color & Adaptive Icon System
- Default Accent Palette: **Pastel Blue** (Soft Sky / Water Blue pastel).
- Provide 4 built-in Theme Palettes selectable in-app (each with Light & Dark `ColorScheme` variants):
  1. **Pastel Blue** (Default)
  2. **Pastel Red**
  3. **Pastel Green**
  4. **Monochrome** (Clean Black & White UI accents ONLY; NEVER apply grayscale filters to album artwork or thumbnails)
  *(Plus optional System Dynamic Color toggle on Android 12+)*
- Include an explicit in-app **Theme Mode Switcher (Light / Dark / System)** persisted via `DataStore Preferences`.
- Adaptive App Icon: Google Apps-inspired clean white margin background with a Material 3 Expressive **Rosette** badge and centered **Music Note** vector icon (`<monochrome>` layer included for Android 13+ Material You themed icons). Support switching between **5 App Icon Variants (Blue [Default], Red, Green, Monochrome, Dynamic Color)** via `activity-alias`.

## Localization & Tech Stack
- Localization: 4 built-in languages (`values` EN default, `values-in` ID, `values-ms` MY, `values-ja` JP) with an in-app language picker using `AppCompatDelegate.setApplicationLocales()`.
- Audio Engine: AndroidX Media3 (`media3-exoplayer` + `media3-session`) with `MediaSessionService`.
- Storage & Images: `MediaStore.Audio.Media` (API 26–32 & API 33+ permissions) and Coil (`coil-compos
e`).
