# Privacy Policy — Gliss Launcher

**Effective Date:** December 12, 2026  
**Application:** Gliss Launcher (`com.gliss.launcher`)  
**Developer:** AravindS2006  
**Contact:** aravindselvan2006@gmail.com  

---

## 1. Summary

**Gliss Launcher does not collect, store externally, sell, or share any personal or device data.**

Gliss Launcher is a strictly offline Android home screen launcher. It does **not** declare the `android.permission.INTERNET` permission, includes zero third-party analytics or advertising SDKs, and never transmits data off your device.

---

## 2. Information Stored Locally on Your Device

All customization settings—such as favorite app shortcuts, hidden apps, icon style, typography, performance mode, and any wallpaper you choose—are stored exclusively on your device in private app storage (`DataStore` and local app files). This data is never accessed by or sent to the developer or any third party.

---

## 3. Permissions & Android System APIs Used

### 3.1 Installed Applications (`<queries>` Launcher Discovery)
To function as an Android Home screen launcher, Gliss Launcher queries launchable apps installed on your device (`ACTION_MAIN` + `CATEGORY_LAUNCHER`). This list is used solely to display your Home shortcuts, App Library, and local search results in real time. App lists never leave your device.

### 3.2 Wallpaper Selection (Android Photo Picker)
When you choose a custom wallpaper in Wallpaper Studio, Gliss Launcher uses the zero-permission Android Photo Picker (`PickVisualMedia`). Gliss Launcher only receives read access to the single image you explicitly select and never requests broad storage or media gallery permissions.

### 3.3 Optional Accessibility Service (`GlissLockAccessibilityService`)
When no built-in or third-party Lock Screen app is installed on your device, Gliss Launcher offers an **optional** Accessibility Service (*Gliss One-Tap Screen Lock*) to lock your screen when you tap the Home Power button while keeping biometric unlock (fingerprint / face unlock) active.

- **Exact Purpose:** Invokes Android's `AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN` exclusively when you explicitly tap the Lock Screen button.
- **Zero Data Access:** Configured with zero accessibility event types and `android:canRetrieveWindowContent="false"`. The service **cannot** read screen content, text, passwords, notifications, window layouts, or keystrokes, and performs zero background work.
- **Explicit Consent & Easy Opt-Out:** Gliss Launcher displays an in-app Prominent Disclosure before opening Android Accessibility Settings. If you decline, the bottom-right button simply switches to Gliss Preferences (`⚙`) and the service remains disabled. You can revoke it anytime in Android Settings → Accessibility.

---

## 4. Data Sharing & Third Parties

Gliss Launcher shares **no** data with any third party. No advertising networks, crash reporters, or cloud backends are bundled in the app.

---

## 5. Children's Privacy

Because Gliss Launcher collects no personal information from any user, it does not knowingly collect data from children under 13 (or the applicable age of digital consent in your jurisdiction).

---

## 6. Changes to This Policy

If future versions introduce any change to privacy behavior, this document will be updated with a new effective date prior to release.

---

## 7. Contact

For privacy questions or security reports, contact **aravindselvan2006@gmail.com** or open a private advisory at [github.com/AravindS2006/Gliss-Launcher/security](https://github.com/AravindS2006/Gliss-Launcher/security).
