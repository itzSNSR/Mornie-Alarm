# Implementation status

Snapshot: **8 December 2026**, branch `development`, version `0.1.0` (test build).
This document distinguishes four different things that are often conflated:

- **Source complete** — the feature has a real implementation, not a placeholder.
- **Compiles** — it is part of a successful `:app:assembleDebug`.
- **Automated test** — a JVM unit test covers some or all of its logic.
- **Device verified** — it was exercised on a real Android phone or emulator.

No feature is marked device verified. The test APK was installed and launched on one Vivo V2437i (Android 16 / Funtouch OS 7.0) on 8 December 2026, but no alarm, audio, camera, widget or background-reliability behaviour has been tested. See [TESTING.md](TESTING.md) for the exact evidence and the manual checklist that still has to be run.

## Build evidence

| Check | Command | Result |
| --- | --- | --- |
| Debug compile and package | `./gradlew :app:assembleDebug` | **Passes** in the build Codespace |
| JVM unit tests | `./gradlew :app:testDebugUnitTest` | **17/17 pass** |
| Android lint | `./gradlew :app:lintDebug` | **Passes** — 0 errors, 509 warnings, 11 hints. Initial 9 errors were fixed at their cause |
| APK packaging | unzip inspection | Valid ZIP, 1,566 entries, contains `AndroidManifest.xml`; 31,000,972 bytes |
| Install and launch | `adb install` | **Passes** on Vivo V2437i (Android 16 / Funtouch OS 7.0), 2026-12-08; package `com.mornie.alarm.debug` launched, process running, no fatal exception in recent log |
| Alarm ringing, sound, vibration, full-screen UI | physical device | **Not run** |
| Camera, sensors, widgets, OEM battery behaviour | physical device | **Not run** |

## Feature status

| Feature | Source | Compiles | Unit test | Device verified |
| --- | --- | --- | --- | --- |
| Alarm list, next alarm hero, enable/disable, delete/undo | Complete | Yes | No | No |
| Alarm editor: time, label, kind, colour, sound, vibration, snooze count/interval | Complete | Yes | No | No |
| Repeat days, one-off date, skip-next, next-occurrence calculation | Complete | Yes | Yes (`TimeUtilsTest`) | No |
| Exact alarms with inexact fallback and permission state in UI | Complete | Yes | No | No |
| Reschedule on boot, update, time/time-zone change | Complete | Yes | No | No |
| Upcoming-alarm notification with dismiss-this-occurrence | Complete | Yes | No | No |
| Full-screen ringing activity, lock-screen flags, clock, wallpaper | Complete | Yes | No | No |
| Media3 playback with fallback chain, audio focus, vibration, 20-minute cap | Complete | Yes | No | No |
| Snooze countdown notification and snooze limit | Complete | Yes | No | No |
| Occurrence history and missed/emergency states | Complete | Yes | No | No |
| Task alarms: maths, typing, memory, colour, emoji, Simon, sliding puzzle, custom task, motivation reading | Complete | Yes | No | No |
| Physical missions: shake, step counting, camera movement/dance | Complete | Yes | No | No |
| QR/barcode mission with camera and registered codes | Complete | Yes | No | No |
| Photo-fingerprint mission (8×8 average hash) | Complete | Yes | Yes (distance only) | No |
| Emergency dismissal always available for task alarms | Complete | Yes | No | No |
| Habit reminders with day masks, multiple times, streaks and history | Complete | Yes | Partial (`nextHabitOccurrence`) | No |
| Habit optional sound with short auto-stop and notification actions | Complete | Yes | No | No |
| World clock, saved cities, DST-aware offsets, reorder | Complete | Yes | Partial (offset label) | No |
| Countdown timer, presets, pause/resume, notification actions, +1 min | Complete | Yes | No | No |
| Stopwatch with lap list and live notification | Complete | Yes | No | No |
| Focus sessions, profiles, history, optional accessibility blocking | Complete | Yes | No | No |
| Pomodoro sessions and summaries | Complete | Yes | No | No |
| Bedtime wind-down reminder | Complete | Yes | No | No |
| Motivation message library and editor | Complete | Yes | No | No |
| Four home-screen widgets (next alarm, world clock, habits, timer) | Complete | Yes | No | No |
| Local ZIP backup/restore with bounds checks and disabled alarm import | Complete | Yes | No | No |
| GitHub Releases update check, checksum and signature verification, installer hand-off | Complete | Yes | Partial (`isNewer`) | No |
| Appearance: light, sunset, midnight, dynamic colour, 12/24h, week start, font scale | Complete | Yes | No | No |
| Onboarding, permissions and OEM reliability guidance | Complete | Yes | No | No |
| Privacy, licences, about, diagnostics | Complete | Yes | No | No |
| English-only resources | Complete | Yes | Not applicable | No |
| Tablet/foldable-specific layouts | Not implemented | — | — | No |
| Wear OS / TV apps | Not implemented | — | — | No |
| Instrumentation or screenshot tests | Not implemented | — | — | No |
| Release signing and published GitHub release | Not configured in repo | — | — | No |
| F-Droid / Google Play listing | Not started | — | — | No |

## What is genuinely verified

1. The Kotlin source compiles against compileSdk 36 with the pinned toolchain.
2. Android resources, manifest merging, KSP/Room schema generation and APK packaging succeed.
3. Seventeen JVM tests pass, covering:
   - 12/24-hour time formatting, duration formatting and short-relative-time rounding;
   - one-off, weekly, skip-next, past-date and habit next-occurrence logic;
   - day-mask labels and time-zone offset labels;
   - semantic version comparison for update checks;
   - photo-fingerprint Hamming distance.
4. The debug APK is a valid ZIP with a manifest and 1,566 entries, 31,000,972 bytes, SHA-256 `95291daff4bf0f782b155f3cf6b9a668bcd5bfcc356184b48ec3a4fd53905a5e`.
5. The debug APK was installed and launched on a Vivo V2437i (Android 16 / Funtouch OS 7.0). An ADB launch succeeded, the process remained alive, and the recent log contained no fatal exception. This proves installation/packaging only.
6. Nine Android lint **errors** were found and fixed:
   - notification posting without an inline runtime-permission check;
   - `PackageInfo.longVersionCode` called below API 28;
   - API 27/31 window attributes declared in the base `values/` theme;
   - a `StateFlow.value` read during Compose composition;
   - a widget system-broadcast receiver that did not validate the incoming action.

The lint rerun **passes with 0 errors**. The 509 warnings (415 unused resources, 31 KTX suggestions, small text, plural candidates, hardcoded strings and similar) are recorded in [TESTING.md](TESTING.md) and are not claimed as fixed.

## What is not verified

Everything beyond app launch that requires Android runtime behaviour:

- whether an alarm actually fires at the right minute, especially in Doze and after reboot;
- whether Vivo/Funtouch OS keeps the app alive or blocks full-screen intents;
- whether sound is audible with the chosen stream, vibration pattern and audio focus;
- whether the full-screen activity appears over the lock screen;
- whether snooze, upcoming notifications and habit sounds behave as designed;
- whether camera missions work on the target phone and whether the photo hash is usable in real light;
- whether step/shake thresholds are reasonable;
- whether widgets render and update correctly on the launcher;
- whether focus accessibility blocking works on Android 11+;
- whether backup/restore round-trips real data correctly;
- whether the updater can install an APK on the target OEM;
- performance, battery use and memory behaviour.

No emulator run is included either. A green compile is **not** evidence that the app works.

## Known functional limits

- Photo matching is a rough average-hash scene check, not face or object recognition. A similar-looking photo can pass; a moved object can fail. This is documented in the UI and is intentional for a free offline app.
- Dance/movement detection uses camera frame difference. Thresholds are uncalibrated on real devices.
- Full-screen intents can be suppressed by the user or OEM; the notification remains the fallback.
- Android 15 limits `mediaPlayback` foreground services to 20 minutes. The sound stops at 20 minutes by design; the notification remains.
- Exact alarms require the system grant on Android 12+. Without it, alarms use `setAndAllowWhileIdle` and can be delayed.
- The update feed points at `itzSNSR/Mornie-Alarm`, which currently has no published release. The check therefore reports “up to date” until a release exists.
- The debug APK is debug-signed. It cannot be upgraded in place by a differently signed release build.
- Room schema version 1 has no migrations. A future schema change needs a migration and test before shipping.
- No CI workflow is committed; builds are run manually or through a Codespace.

## Definition of done for the next milestone

A build can be called **device-tested** only after the checklist in [TESTING.md](TESTING.md) has been executed on at least one physical phone and the results (including failures) are written down. Until then, use the phrase “compiled and unit-tested test build”, not “working alarm app”.
