# Changelog

All notable changes to **Gliss Launcher** are documented in this file.

## [Unreleased]

## [1.2.0] - 2026-12-12

**Initial Google Play Store Launch (`com.gliss.launcher`)**

Welcome to the debut Google Play release of **Gliss Launcher** — a calm, frosted liquid-glass Android home screen engineered for one-handed speed, featherlight battery life, and strict offline privacy.

### Highlights & Core Experience
- **Frosted Liquid-Glass Home Workspace**: Minimalist atmospheric canvas with adaptive grayscale wallpaper luminance, crisp typographic clock & calendar pill, and 4–7 compact monochrome squircle shortcuts.
- **Dual-Edge Curved A–Z Wave Library**: Glide along the right alphabet rail—or the hidden left edge—to scrub your entire single-list App Library with smooth GPU optical focus spotlighting and zero layout jumps.
- **Smart Three-Tier One-Tap Screen Lock**:
  1. Automatically detects and links your device's built-in OEM or installed Lock Screen app first (zero extra permissions).
  2. When no Lock Screen app is present, displays a clear in-app Prominent Disclosure for Gliss's optional, narrowly scoped Accessibility Service (`GLOBAL_ACTION_LOCK_SCREEN`) that preserves fingerprint and face unlock while reading zero screen content (`canRetrieveWindowContent="false"`).
  3. If declined, smoothly transforms the bottom-right button into **Preferences (`⚙`)** while long-pressing always opens **Quick Actions**.
- **Pop-Up App Preview & Organization**: Long-press any app to pin or reorder favorites, hide clutter from the library, inspect App Info, or uninstall without leaving your flow.
- **Wallpaper Studio**: Built-in misty backdrops plus custom photo import powered by the zero-permission Android Photo Picker (`PickVisualMedia`).
- **Default Home Switcher & Discovery Hint**: Set Gliss as your default Home—or switch back to another launcher anytime—from Quick Actions or Preferences, plus a self-dismissing frosted Quick Actions tip if you skip the guided walkthrough.

### Performance, Battery & Search
- **Ultra-Smooth & Low Power Modes**: Enjoy fluid 120Hz frosted springs in *Ultra-Smooth* mode, or engage *Low Power* mode to disable blur passes, icon prewarming, and motion for near-zero CPU and battery overhead.
- **Live Android Battery Saver Sync**: Automatically mirrors system Battery Saver state into Low Power mode and trims icon caches under memory pressure (`onTrimMemory`).
- **Accent-Insensitive Ranked App Search**: Instant local filtering that ranks prefix and word-start matches ahead of substrings while ignoring diacritics and reverse-domain prefixes.

### Reliability & Polish
- **Complete Third-Party Icon Rendering**: Fixed missing adaptive and hardware-bitmap app icons with safe drawable cloning and multi-fallback caching.
- **Responsive Multi-Resolution Typography**: Enforced horizontal text layout across compact and high-DPI displays in the Clock, Date pill, Quick Actions, Walkthrough, dialogs, and Settings.
- **Atomic Preferences & Launch Debounce**: Made favorite and hidden-app DataStore updates atomic, filtered hidden apps out of favorites, refined nested overlay back-navigation, and prevented duplicate rapid-tap launches.

### Privacy & Distribution
- **100% Offline & Zero Telemetry**: Declares zero `INTERNET`, storage, Device Admin, Notification Listener, or `WRITE_SETTINGS` permissions—no ads, no analytics, no tracking.
- **Google Play Ready (`com.gliss.launcher`)**: R8-minified signed `.aab` (Play Store) and `.apk` (direct install) builds with Play Console privacy policy and compliance documentation.

## [1.0.0] - 2026-11-17

### Added
- Initial prototype featuring frosted liquid-glass Home & App Library, curved A–Z wave, monochrome squircle iconography, Pop-Up App Preview, adaptive wallpaper luminance, and sculpted tactile haptics.
