# Security Policy

## Privacy & Permission Posture

**Gliss Launcher** (`com.gliss.launcher`) is engineered as a strictly offline, privacy-preserving Android launcher:

- **Zero network access**: `android.permission.INTERNET` is not declared.
- **Zero broad storage permissions**: Custom wallpapers use the zero-permission Android Photo Picker (`PickVisualMedia`).
- **Narrowly scoped optional Accessibility Service**: `GlissLockAccessibilityService` is non-exported (`android:exported="false"`), subscribes to zero accessibility events, sets `android:canRetrieveWindowContent="false"`, and is only offered after an in-app prominent disclosure when no Lock Screen app is installed.
- **No Device Admin, Notification Listener, or `WRITE_SETTINGS` permissions**.
- **No secrets or upload keystores** are stored in version control.

## Supported Versions

Security and stability fixes are shipped on the latest release tag and `main` branch.

## Reporting a Vulnerability

If you discover a security or privacy issue, please do **not** open a public issue. Report it privately via:

- GitHub **Security → Advisories → Report a vulnerability** on `AravindS2006/Gliss-Launcher`, or
- Email: `aravindselvan2006@gmail.com`

Include reproduction steps, affected Android version, and expected vs. actual behavior.
