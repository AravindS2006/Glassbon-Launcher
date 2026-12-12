<p align="center">
  <img src="docs/media/gliss-hero-banner.jpg" alt="Gliss Launcher — Minimalist Frosted Glass Android Launcher" width="100%" />
</p>

# Gliss Launcher

<p align="left">
  <a href="https://github.com/AravindS2006/Gliss-Launcher/actions/workflows/android-release.yml">
    <img src="https://github.com/AravindS2006/Gliss-Launcher/actions/workflows/android-release.yml/badge.svg" alt="Android CI" />
  </a>
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9336)-222328?style=flat&labelColor=111216" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Package-com.gliss.launcher-222328?style=flat&labelColor=111216" alt="Package com.gliss.launcher" />
  <img src="https://img.shields.io/badge/Privacy-100%25%20Offline-222328?style=flat&labelColor=111216" alt="100% Offline" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-222328?style=flat&labelColor=111216" alt="MIT License" />
  </a>
</p>

**Gliss Launcher** is a calm, frosted liquid-glass home screen for Android built with Jetpack Compose. Designed for distraction-free daily speed, featherlight battery life, and complete offline privacy.

---

## Preview

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/media/gliss-home-showcase.jpg" alt="Gliss Launcher Home Workspace and Quick Actions" width="100%" />
      <br /><sub><strong>Home Workspace &amp; Quick Actions</strong> — Calm misty backdrop, monochrome squircles &amp; one-tap lock</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/media/gliss-drawer-wave.jpg" alt="Gliss Launcher Curved Alphabet Wave and Pop-Up Preview" width="100%" />
      <br /><sub><strong>Curved A–Z Wave &amp; Pop-Up Preview</strong> — Single-thumb scrub with optical focus blur</sub>
    </td>
  </tr>
</table>

---

## Highlights

- **Calm Frosted-Glass Workspace** — Adaptive grayscale atmospheric wallpaper, crisp top-left clock and calendar pill, and 4–7 compact monochrome squircle shortcuts.
- **Dual-Edge Curved A–Z Wave** — Glide along the visible right alphabet rail—or the hidden left edge—to scrub the single alphabetic App Library with smooth GPU focus depth.
- **Smart Three-Tier Screen Lock** — Uses your device's built-in or installed Lock Screen app first with zero extra permissions. If none is installed, offers Gliss's optional Accessibility Lock (with biometric unlock intact); declining smoothly switches the button to **Preferences (`⚙`)** while long-pressing always opens **Quick Actions**.
- **Ultra-Smooth & Low Power Modes** — Enjoy 120Hz GPU springs and pre-cached frosted layers in *Ultra-Smooth*, or switch to *Low Power* to strip blur, animations, and icon prewarming for near-zero system impact.
- **Pop-Up App Preview** — Long-press any app to pin or reorder favorites, hide clutter, inspect App Info, or uninstall without leaving your flow.
- **Instant Default Home Switching** — Set Gliss as your default Home or switch back to another launcher anytime from Quick Actions or Preferences.

---

## Privacy & Permissions

Gliss Launcher is **100% offline**—it declares **no `INTERNET` permission**, no analytics, no ads, and no background trackers.

| Capability | Android Mechanism | Scope & Privacy |
| :--- | :--- | :--- |
| **App Discovery** | `<queries>` (`MAIN` / `LAUNCHER`) | Lists launchable apps locally on device only |
| **Custom Wallpapers** | Android Photo Picker (`PickVisualMedia`) | Zero storage permissions; only your chosen image is copied locally |
| **One-Tap Screen Lock** | Installed Lock App → Optional `GlissLockAccessibilityService` | Only requested if no Lock Screen app exists and after an in-app disclosure. Subscribes to zero events (`canRetrieveWindowContent="false"`) and invokes `GLOBAL_ACTION_LOCK_SCREEN` exclusively on tap |
| **Network & Telemetry** | None | Zero network access, zero cloud sync, zero data collection |

Read the full [**Privacy Policy**](PRIVACY_POLICY.md) and [**Google Play Publishing Guide**](docs/PLAY_STORE_PUBLISHING.md).

---

## Download & Build

- **Pre-built Releases**: Grab the latest signed `Gliss-v*-release.apk` or Play Store `Gliss-v*-release.aab` from [**GitHub Releases**](https://github.com/AravindS2006/Gliss-Launcher/releases).
- **Build from Source** (JDK 21 + Android SDK 36):

```bash
git clone https://github.com/AravindS2006/Gliss-Launcher.git
cd Gliss-Launcher

# Run unit & Robolectric UI tests
./gradlew :app:testDebugUnitTest --no-daemon

# Build debug APK or Play Store release bundle (.aab)
./gradlew :app:assembleDebug --no-daemon
./gradlew :app:bundleRelease --no-daemon
```

---

## License

Released under the [MIT License](LICENSE). Contributions are welcome—see [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md).
