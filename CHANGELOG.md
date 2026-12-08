# Changelog

All notable changes to Mornie Alarm are recorded here. The project follows [Semantic Versioning](https://semver.org/) for version names.

## [0.1.0] — 2026-12-08 — test build

The first complete source build. It is a **test artifact**, not a published release, and has not been verified on a physical device.

### Added

- Material 3 design system with light, sunset and midnight palettes, Nunito typography, custom components, mascots and optional dynamic colour.
- Normal alarms with repeats, one-off dates, skip-next, labels, colours, sounds, vibration, snooze count/interval and upcoming reminders.
- Task alarms with 14 concrete missions plus Random: maths, memory, typing, colour, emoji, Simon, sliding puzzle, custom task, motivation reading, shake, steps, dance/movement, QR/barcode and photo matching.
- Emergency dismissal for task alarms, available without completing a mission.
- Habit/reminder alarms with day masks, multiple times, streaks, history, optional sound and short auto-stop.
- Ringing foreground service with wake lock, audio focus, Media3 playback, fallback sounds and a 20-minute cap.
- Full-screen ringing screen with lock-screen support and restart recovery.
- World clock with an offline city list, saved cities and DST-aware offsets.
- Countdown timer with presets and notification actions; stopwatch with laps.
- Focus sessions and profiles with optional accessibility app blocking.
- Pomodoro sessions, bedtime wind-down reminders and a motivation library.
- Four native home-screen widgets: next alarm, world clock, habits and timer.
- Local ZIP backup and restore with defensive validation.
- GitHub Releases update checking with SHA-256 and APK package/signature verification, plus system installer hand-off.
- Onboarding, permission/reliability guide, alarm history, diagnostics, privacy, licences and about screens.
- 17 JVM unit tests for time calculations, update version comparison and photo-fingerprint distance.

### Fixed during the first build

- Compose/Navigation versions pinned to releases compatible with AGP 8.13.2 and compileSdk 36.
- Missing Compose imports and API mismatches found by the first full compile.
- Room/KSP and manifest merging issues.
- Library-only splash-theme attribute removed from the app theme.
- Unit-test expectations corrected to match deliberate rounding and build-metadata rules.
- Lint errors fixed: notification runtime-permission check, API 28 version-code call on minSdk 26, API 27/31 theme attributes moved to qualified resources, a StateFlow read during composition, and broadcast-action validation in the widget tick receiver.

### Verification

- `:app:assembleDebug` passes in the GitHub Codespace.
- `:app:testDebugUnitTest` passes 17/17.
- Debug APK: `dist/Mornie-Alarm-v0.1.0-test.apk`, 31,000,972 bytes, SHA-256 `95291daff4bf0f782b155f3cf6b9a668bcd5bfcc356184b48ec3a4fd53905a5e`.
- `:app:lintDebug` passes with 0 errors (509 warnings, 11 hints).
- APK ZIP contains 1,566 entries and an `AndroidManifest.xml`.
- **Installed and launched** on a Vivo V2437i (Android 16 / Funtouch OS 7.0): `adb install` succeeded, package `com.mornie.alarm.debug` opened, process running, no fatal exception in the recent log.
- No alarm, sound, camera, widget or OEM behaviour is verified yet.

### Known limitations

- Debug-signed only; no release keystore is configured.
- No GitHub release exists yet, so the in-app update check has nothing to find.
- English-only UI.
- Photo matching is an approximate average hash, not recognition.
- No tablet layouts, Wear OS app, instrumentation tests or CI workflow.
- Exact alarm reliability depends on the Android exact-alarm grant and OEM battery policy.

## Unreleased

- Documentation set added (README, architecture, status, design, testing, privacy, credits, agent instructions).
- Final lint-fix rebuild, widget broadcast-action hardening and APK checksum refresh.
- Nunito OFL license text bundled in the app assets and referenced by the licenses screen.
