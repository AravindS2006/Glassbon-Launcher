# Changelog

All notable changes to **Gliss Launcher** are documented in this file.

## [Unreleased]

### Added
- **Gliss Launcher Rebrand & Play Store Package (`com.gliss.app`)**: Rebranded app identity, repository configuration, CI artifacts, and documentation to **Gliss Launcher**, plus a Play Console-ready `PRIVACY_POLICY.md`, `docs/PLAY_STORE_PUBLISHING.md`, and `.aab` release bundle generation.
- **Smart 3-Tier One-Tap Screen Lock**: Automatically uses an installed OEM or third-party Lock Screen app first; when none is installed, displays a Google Play-compliant Prominent Disclosure for Gliss's narrowly scoped Accessibility Service (`GLOBAL_ACTION_LOCK_SCREEN`, zero event subscriptions, `canRetrieveWindowContent="false"`); if declined, smoothly switches the bottom-right button to **Preferences (`⚙`)** while long-pressing always opens **Quick Actions**.
- **Redesigned Studio Mockups**: Replaced legacy documentation renders with three cohesive frosted-glass hardware mockups (`gliss-hero-banner.jpg`, `gliss-home-showcase.jpg`, `gliss-drawer-wave.jpg`).
- **Default Home Switcher & Tour-Skip Hint**: Added quick launcher switching when Gliss is already default Home, plus a self-dismissing frosted Quick Actions discovery hint above the bottom-right button.
- **Smooth Alphabet Glide & Low Power Mode**: Single shared dual-edge A–Z rail with GPU focus spotlight glide and true Low Power mode (zero blur/prewarm/animation overhead).

### Fixed
- **Missing Third-Party App Icons**: Fixed icon drawable cloning, hardware-bitmap software copy, and multi-fallback resolution in `AppIconCache`.
- **Compact Resolution Text Layout**: Enforced responsive horizontal text rendering across Clock/Date, pills, Quick Actions, Walkthrough cards, dialogs, and Settings.
- **Battery, Search & Launch Reliability**: Removed the system-audio media capsule, mirrored Android's system Battery Saver into Low Power mode, trimmed icon cache on memory pressure, upgraded search to accent-insensitive ranked matching, fixed rapid-tap launch debounce, and made favorite/hide DataStore updates atomic.

## [1.0.0] - 2026-11-17

### Added
- Initial release featuring frosted liquid-glass Home & App Library, dual-edge curved A–Z wave, monochrome squircle iconography, Pop-Up App Preview, adaptive wallpaper luminance, and sculpted tactile haptics.
