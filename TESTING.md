# Testing

This document separates what was actually executed from what still needs a phone. The current build is a **compiled and unit-tested test build**, not a device-verified alarm app.

## Build environment

| Item | Value |
| --- | --- |
| Host | GitHub Codespace `mornie-build-2-jj6r5gj4pv59hqgjx` (Ubuntu) |
| JDK | 21 (Adoptium) |
| Gradle | 8.14 |
| Android SDK | Platform 36, build-tools 36.0.0 |
| Build command | `./gradlew :app:assembleDebug :app:testDebugUnitTest` |
| Lint command | `./gradlew :app:lintDebug` |

The app itself targets Java 17 bytecode with core-library desugaring for API 26.

## Final results (8 December 2026)

| Check | Result |
| --- | --- |
| `:app:assembleDebug` | **BUILD SUCCESSFUL** |
| `:app:testDebugUnitTest` | **17 tests, 0 failures** |
| `:app:lintDebug` | **BUILD SUCCESSFUL — 0 errors, 509 warnings, 11 hints** |
| APK file | `dist/Mornie-Alarm-v0.1.0-test.apk` |
| APK size | **31,000,972 bytes** |
| SHA-256 | **`95291daff4bf0f782b155f3cf6b9a668bcd5bfcc356184b48ec3a4fd53905a5e`** |
| APK ZIP inspection | 1,566 entries; contains `AndroidManifest.xml` |
| Device install/launch | **Passes** on Vivo V2437i (Android 16, Funtouch OS 7.0): `adb install` succeeded, package `com.mornie.alarm.debug` launched, process running, no fatal exception in recent log |
| Device alarm/audio/camera/widget tests | **Not run** |

The checksum above is for the final APK after the lint fixes and widget-receiver hardening. If the APK is rebuilt, the checksum changes. Installation and launch were verified on the Vivo phone on 8 December 2026; that is not evidence that any alarm or mission works.

### Unit tests

| Suite | Tests | Covers |
| --- | --- | --- |
| `TimeUtilsTest` | 11 | 12/24-hour formatting, duration formatting, short-relative-time rounding, one-off rollover, weekly next occurrence, skip-next, past-date null, habit daily/masked occurrence, day-mask labels, zone offset labels |
| `UpdateCheckerTest` | 3 | Newer/equal/older semantic versions, `v` prefix, prerelease and build-metadata handling |
| `ImageSignatureTest` | 3 | Zero distance, differing bits, mismatched-length fingerprints |

These are JVM tests only. They do not cover Room, AlarmManager, services, Compose UI, permissions, CameraX, notifications or widgets.

### Lint

The first lint run failed with 9 errors. Each was fixed at its cause:

- `Notifications.show()` now performs the Android 13 notification-permission check inline and checks whether notifications are enabled.
- `PackageInfoCompat.getLongVersionCode()` replaces the API 28-only call on minSdk 26.
- API 27 and API 31 window/splash attributes moved to `values-v27/themes.xml` and `values-v31/themes.xml`.
- `RingSession.state.value` is no longer read during composition in the updates screen.
- `WidgetTickReceiver` validates the broadcast action before refreshing widgets.

The final run has **0 errors**. The 509 warnings are real but non-blocking. Top categories:

| Warning | Count | Notes |
| --- | --- | --- |
| `UnusedResources` | 415 | Mostly unused drawables/strings from the broad UI kit; not yet pruned |
| `UseKtx` | 31 | KTX alternatives available |
| `UnusedAttribute` | 12 | Manifest/theme attributes ignored on some API levels |
| `GradleDependency` / version notices | 8+ | Newer library/AGP versions exist but are intentionally pinned for compileSdk 36 |
| `PluralsCandidate` | 7 | Strings that should use plurals |
| `SmallSp` | 6 | Text below 12 sp |
| `NestedWeights` | 6 | Layout-performance warning |
| `ObsoleteSdkInt` | 5 | Redundant SDK checks |
| `Recycle` | 3 | False positives: streams already use `.use { }` |
| `HardcodedText` | 3 | Remaining hardcoded strings |

Warnings were not suppressed wholesale. A future accessibility/localisation pass should address `SmallSp`, `HardcodedText`, `PluralsCandidate` and `UnusedResources`.

## APK install

The debug build uses application ID `com.mornie.alarm.debug` and version name `0.1.0-debug`. It can coexist with a future release build.

```bash
adb install -r "dist/Mornie-Alarm-v0.1.0-test.apk"
# Launch:
adb shell monkey -p com.mornie.alarm.debug -c android.intent.category.LAUNCHER 1
```

Or copy the APK to the phone and allow installation from the file manager/browser. The APK is debug-signed; Android may warn about an unknown developer.

## Manual device checklist

Run this on the target **Vivo** phone first. Record pass/fail and attach logcat for failures.

### 1. Install and launch

- [ ] APK installs without a package/signature error.
- [ ] App launches to onboarding, not a crash.
- [ ] Onboarding can be completed and does not reappear.
- [ ] Bottom navigation reaches Alarms, World, Timer, Stopwatch, Focus and More.
- [ ] Back navigation does not trap the user.
- [ ] Rotate once and return to portrait; no crash or lost state.

### 2. Permissions and reliability

- [ ] Notification permission can be granted from the in-app permissions screen (Android 13+).
- [ ] Exact-alarm special access opens the correct system screen.
- [ ] Full-screen-intent access opens the correct system screen (Android 14+).
- [ ] Battery-optimisation exemption can be requested and is reflected in the app.
- [ ] On Vivo: enable Auto-start, high background power usage and lock the app in recent apps.
- [ ] Denying notification permission produces a clear in-app warning, not a crash.

### 3. Normal alarm — screen on

- [ ] Create an alarm 2 minutes ahead.
- [ ] It appears in the alarm list with the correct next time.
- [ ] It rings at the expected minute.
- [ ] The ringing screen shows the correct label/time and wallpaper.
- [ ] Sound is audible and vibration works.
- [ ] Dismiss stops sound and closes the ringing screen.
- [ ] The occurrence appears in History as dismissed.

### 4. Normal alarm — screen off / Doze / locked

- [ ] Repeat with the screen off and the phone untouched for 10+ minutes.
- [ ] Full-screen ringing appears over the lock screen, or the notification is usable if the OEM blocks it.
- [ ] Volume buttons do not silence the alarm permanently.
- [ ] Snooze rings again after the configured interval.
- [ ] Snooze limit is enforced.
- [ ] The alarm still fires after a reboot (create it, reboot, wait).
- [ ] The alarm still fires after changing the time zone or clock.
- [ ] The alarm survives force-stop only if the OEM allows receivers; record the result honestly.

### 5. Upcoming reminder and skip

- [ ] Upcoming notification appears at the configured lead time.
- [ ] “Dismiss this occurrence” skips only that occurrence for a normal alarm.
- [ ] A repeating alarm schedules its next occurrence after dismissal.
- [ ] A one-time alarm disables itself after firing.

### 6. Task alarms and missions

- [ ] Task alarm cannot be dismissed from the notification without opening the mission screen.
- [ ] Maths mission accepts a correct answer and rejects a wrong one.
- [ ] Typing, memory, colour, emoji, Simon and sliding puzzle can each be completed.
- [ ] Shake mission responds to real shaking and is not impossible on a bed.
- [ ] Step mission counts real steps and respects the difficulty target.
- [ ] Dance/movement mission detects camera motion.
- [ ] QR mission scans a registered code; an unregistered code fails.
- [ ] Photo mission accepts the registered scene and rejects a clearly different one.
- [ ] Camera permission denial offers a usable alternative or a clear explanation.
- [ ] Emergency dismissal is reachable at all times and stops the alarm.

### 7. Habit reminders

- [ ] Habit notification appears at the configured time and days.
- [ ] Optional sound plays for the chosen duration and stops automatically.
- [ ] Done increments the streak/history.
- [ ] Remind later re-notifies after the chosen delay.
- [ ] Skip records the skip without marking done.
- [ ] No sound plays when sound is set to silent/notification-only.

### 8. Companion tools

- [ ] World clock shows correct local times and offsets; DST city is correct.
- [ ] Timer counts down with the screen off and notification actions work.
- [ ] Pause/resume preserves remaining time; +1 minute works.
- [ ] Stopwatch keeps elapsed time after screen-off and notification restart; laps work.
- [ ] Focus session timer runs; optional accessibility blocking blocks only selected apps.
- [ ] Pomodoro transitions work and history records the session.
- [ ] Bedtime notification appears at the configured wind-down time.
- [ ] Motivation message can be added/edited and appears on the ringing screen.

### 9. Widgets

- [ ] All four widgets can be added from the launcher.
- [ ] Next-alarm widget shows the correct next alarm and updates after dismissal.
- [ ] World-clock widget shows configured cities and updates each minute.
- [ ] Habit widget toggles a habit and refreshes.
- [ ] Timer widget reflects a running timer and its actions work.
- [ ] Widgets survive reboot and app update.
- [ ] Widgets look acceptable at 2×2 and 4×2 sizes on the target launcher.

### 10. Backup, restore and updates

- [ ] Backup creates a ZIP the user can save via the system picker.
- [ ] Restore imports alarms disabled and shows a summary.
- [ ] Restore rejects a corrupt/oversized ZIP without crashing.
- [ ] A media file referenced by an alarm survives export/import or shows a clear missing-file state.
- [ ] Update check reports “no releases” gracefully (there is no published release yet).
- [ ] When a real signed release exists: download, checksum, signature check and installer hand-off work.

### 11. Privacy and security

- [ ] No network request occurs on a fresh launch with updates disabled.
- [ ] A user-entered audio/wallpaper URL contacts only the intended host.
- [ ] Backups and registered photos are stored in app-private storage.
- [ ] Clearing app data removes alarms, photos and media.
- [ ] Uninstalling removes all app data.
- [ ] No analytics/ad SDK traffic appears in a network capture.

### 12. Performance and stability

- [ ] Cold start is acceptable on the target phone.
- [ ] Scrolling alarms/history is smooth.
- [ ] A 20-minute ringing session stops sound at the cap without a crash.
- [ ] No ANR when opening the ringing screen from a cold process.
- [ ] `adb logcat` shows no `FATAL EXCEPTION` during the checklist.

## Capturing evidence

```bash
adb logcat -c
# reproduce the issue
adb logcat -d > mornie-logcat.txt
adb shell dumpsys alarm > mornie-alarms.txt
adb shell dumpsys deviceidle > mornie-doze.txt
```

Attach the log, phone model, Android version, OEM build and exact steps to the report. Do not include personal alarm labels or photos in public issues.

## Test matrix

Minimum for a release candidate:

| Dimension | Values |
| --- | --- |
| Android | 8.0 (26), 12 (31/32), 13 (33), 14 (34), 15 (35), 16 (36) |
| OEM | Vivo/Funtouch OS (primary), one AOSP-like device, one other OEM if available |
| State | screen on, screen off, locked, Doze, rebooted, battery saver |
| Alarm type | normal, task, habit; one-off and repeating |
| Permission state | all granted, notifications denied, exact alarm denied, camera denied |

## Honest conclusion

The source compiles, 17 unit tests pass, lint has no errors, and the APK is packaged, checksummed, installed and launched on a Vivo V2437i. **No alarm, audio, camera, widget or reliability behaviour has been verified.** A green build and a successful launch must not be reported as “the alarm works” until the checklist above has been run and its results recorded.
