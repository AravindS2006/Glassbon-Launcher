# Contributing to Gliss Launcher

Thank you for helping improve **Gliss Launcher**. Every change should preserve our two core pillars: **calm frosted liquid-glass minimalism** and **zero idle battery or performance impact**.

## Engineering Standards

- **Zero idle overhead**: No background polling, wake locks, or continuous render loops when idle.
- **Smooth GPU transitions**: Animate transforms on `graphicsLayer` / `offset` and respect `effectiveReducedMotion` and `Low Power` mode.
- **Play-safe permissions**: Never add `INTERNET`, broad storage permissions, `BIND_DEVICE_ADMIN`, or screen-reading accessibility flags.
- **Accessibility & testability**: Maintain `>= 48.dp` touch targets, `contentDescription`, and unique `Modifier.testTag(...)` on interactive controls.

## Local Verification

```bash
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:assembleDebug --no-daemon
python3 -m unittest discover -s .github/scripts -p "test_*.py" -v
```

## Pull Requests

1. Fork `AravindS2006/Gliss-Launcher` and create a focused branch.
2. Keep changes modular and add or update unit/Robolectric tests for new behavior.
3. Verify all checks pass and submit a PR using the repository template.
