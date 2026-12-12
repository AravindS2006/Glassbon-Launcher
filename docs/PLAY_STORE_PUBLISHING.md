# Google Play Console Publishing Guide — Gliss Launcher

This checklist contains the exact metadata, compliance answers, and build steps required to publish **Gliss Launcher** (`com.gliss.launcher`) on Google Play Console.

---

## 1. Repository & Package Setup

- **Application ID:** `com.gliss.launcher` (configured in `app/build.gradle.kts`)
- **App Name:** `Gliss Launcher` (14 characters — well within Play's 30-character limit)
- **One-Time GitHub Step:** Rename the GitHub repository in **GitHub → Settings → General → Repository name** to `Gliss-Launcher` so all links and the hosted Privacy Policy URL resolve cleanly.

---

## 2. Store Listing Copy

- **App Name:** `Gliss Launcher`
- **Short Description (78 chars):**  
  `Minimalist frosted-glass launcher with curved A–Z wave & one-tap screen lock.`
- **Full Description:**
  > Gliss Launcher brings calm, frosted liquid-glass clarity to your Android home screen—designed for effortless one-handed navigation, featherlight battery life, and complete offline privacy.
  >
  > **Key Features**
  > • **Frosted Liquid-Glass Home**: Adaptive grayscale wallpaper, clean typographic clock & calendar pill, and 4–7 compact monochrome squircle shortcuts.
  > • **Dual-Edge Curved A–Z Wave**: Glide along the right alphabet rail—or the hidden left edge—to scrub your entire App Library smoothly with one thumb.
  > • **Smart One-Tap Screen Lock**: Automatically uses your device's Lock Screen app first, or Gliss's optional Accessibility Lock (preserving fingerprint & face unlock). Decline anytime to switch the button to Preferences.
  > • **Ultra-Smooth & Low Power Modes**: Choose 120Hz frosted springs or Low Power mode for near-zero battery and CPU impact.
  > • **Pop-Up App Preview**: Long-press any app to pin favorites, reorder shortcuts, hide clutter, or inspect App Info.
  > • **100% Offline Privacy**: No internet permission, no ads, no analytics, and no tracking.

---

## 3. Privacy Policy & Data Safety

- **Privacy Policy URL:**  
  `https://github.com/AravindS2006/Gliss-Launcher/blob/main/PRIVACY_POLICY.md`
- **Data Safety Form Answers:**
  - *Does your app collect or share any of the required user data types?* → **No**
  - *Is all of the user data collected by your app encrypted in transit?* → *(Not applicable — no data collected)*
  - *Do you provide a way for users to request that their data is deleted?* → *(Not applicable — all settings are local on-device and deleted upon uninstall)*

---

## 4. Accessibility API Declaration (Play Console → App Content)

Because Gliss Launcher declares `GlissLockAccessibilityService` (`BIND_ACCESSIBILITY_SERVICE`) as an optional fallback when no device Lock Screen app is present, complete the **Accessibility API** declaration in Play Console:

- **Core Functionality Explanation (copy-ready):**
  > Gliss Launcher is an Android Home screen launcher (`CATEGORY_HOME`). When a user taps the Home screen's bottom-right Power button on a device that does not have a dedicated Lock Screen app, Gliss displays a prominent in-app disclosure and—only with explicit user consent—uses Android's Accessibility Service exclusively to invoke `GLOBAL_ACTION_LOCK_SCREEN` so the user can lock their screen with one tap without breaking biometric unlock. The service subscribes to zero accessibility events (`canRetrieveWindowContent="false"`), never reads screen content or keystrokes, has no internet permission, and is completely optional (declining switches the button to Gliss Preferences).
- **Short Demo Video Checklist (required by Play Review):**
  1. Open Gliss Launcher on a device with no Lock Screen app installed.
  2. Tap the bottom-right Power (`⏻`) button → show the **Enable One-Tap Screen Lock** prominent disclosure dialog clearly on screen.
  3. Tap **Allow in Settings** → toggle **Gliss One-Tap Screen Lock** ON in Android Accessibility Settings.
  4. Return to Gliss Launcher and tap the Power (`⏻`) button → show the screen locking immediately.

---

## 5. Building & Signing the Play Store `.aab`

Google Play requires a signed **Android App Bundle (`.aab`)** signed with your permanent upload keystore:

1. Generate your upload keystore once (keep it backed up privately — never commit `.jks` files to Git, and keep the alias as `upload`):
   ```bash
   keytool -genkey -v -keystore gliss-upload-key.jks -alias upload \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
   Verify your password and alias locally before adding secrets:
   ```bash
   keytool -list -keystore gliss-upload-key.jks -alias upload
   ```
2. Add GitHub Actions secrets in **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64`:
     - Linux: `base64 -w 0 gliss-upload-key.jks`
     - macOS: `base64 -i gliss-upload-key.jks | tr -d '\n'`
     - Windows (PowerShell): `[Convert]::ToBase64String([IO.File]::ReadAllBytes("gliss-upload-key.jks"))`
   - `STORE_PASSWORD`: your exact keystore password (no trailing spaces)
   - `KEY_PASSWORD`: your exact `upload` key password (for PKCS12 keystores, this is identical to `STORE_PASSWORD`)
3. Push the launch version tag (e.g., `git tag v1.2.0 && git push origin v1.2.0`) or run the **Gliss Launcher Android CI & Release** workflow manually with `release_tag: v1.2.0`.
4. Download `Gliss-v1.2.0-release.aab` from the GitHub Release and upload it to **Play Console → Testing / Production → Create new release**.

### Play Console "What's New" (v1.2.0 — 478 / 500 chars)
```text
Welcome to Gliss Launcher v1.2.0 — our debut Google Play release!
• Frosted liquid-glass Home screen with adaptive wallpaper luminance & compact monochrome icons
• Dual-edge curved A–Z wave rail for effortless one-thumb app browsing
• Smart one-tap screen lock (uses your Lock Screen app first, or optional Accessibility Lock keeping biometrics intact)
• Ultra-Smooth 120Hz & zero-overhead Low Power mode synced with Android Battery Saver
• 100% offline: no internet permission, no ads, no tracking
```
