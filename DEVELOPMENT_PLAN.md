# Development plan

Mornie is built in small, verifiable phases. A phase is complete only when its code compiles and its verification step has actually run. Device-dependent phases stay open until someone tests on a phone.

Current snapshot: **8 December 2026**, `development`, version `0.1.0` test build.

## Phase overview

| Phase | Scope | Status |
| --- | --- | --- |
| 0 | Repository, toolchain, empty Compose app | Complete |
| 1 | Design system, navigation shell, core screens | Complete |
| 2 | Room/DataStore data layer and settings | Complete |
| 3 | Alarm scheduling, ringing service, notifications, history | Complete in source; device QA open |
| 4 | Wake-up missions and emergency dismissal | Complete in source; device QA open |
| 5 | Habits, world clock, timer, stopwatch, focus, Pomodoro, bedtime | Complete in source; device QA open |
| 6 | Widgets, backup, updates, appearance, onboarding, legal screens | Complete in source; device QA open |
| 7 | Build verification, lint fixes, documentation, test APK | In progress |
| 8 | Physical-device QA and fixes (Vivo first) | Install/launch smoke test passed; checklist not started |
| 9 | Signed release, published release notes, distribution | Not started |

## Phase 0 — Foundation

Done:

- Single-module Gradle project, package `com.mornie.alarm`.
- Kotlin 2.5.0, AGP 8.13.2, Gradle 8.14, compile/target SDK 36, minSdk 26.
- Compose BOM pinned to 2025.10.01 and Navigation 2.9.8 for AGP 8.13 compatibility.
- Codespace setup script and SSH-enabled devcontainer.

## Phase 1 — Design and navigation

Done:

- Mornie palette, Nunito typography, shapes and the reusable component set.
- Light, sunset and midnight palettes; dynamic colour option.
- Bottom navigation (Alarms, World, Timer, Stopwatch, Focus) plus More.
- Every screen reachable from `MornieNavHost`; alarm/habit/focus editors use typed arguments.
- Onboarding, permissions and reliability guidance.

Open:

- Visual comparison against the Figma screens on a real screen.
- Tablet and foldable layouts.
- Localisation beyond English.

## Phase 2 — Data and settings

Done:

- Room schema v1 with alarms, occurrences, habits, completions, cities, timers, presets, focus, Pomodoro, bedtime, motivation, registered codes/photos, media and widget configs.
- DataStore `UserSettings` with theme, time format, snooze defaults, update channel, backup flags and onboarding state.
- `AppContainer` bootstrap seeds motivation messages and the bedtime row, then reschedules alarms.

Open:

- Migration test when schema v2 is introduced.
- Export/import tests at the DAO level.
- Instrumentation test for database constraints.

## Phase 3 — Alarm core

Done:

- Pure next-occurrence calculations for once/date/weekly with skip-next.
- Exact `setAlarmClock` scheduling with `setAndAllowWhileIdle` fallback.
- Upcoming, ringing, snooze and history notifications.
- Foreground ringing service with wake lock, audio focus, Media3 playback, fallback sounds and a 20-minute cap.
- Ringing activity with lock-screen/full-screen flags, recovery store and restart-safe session.
- Boot/update/time/time-zone receivers and a full reschedule path.

Open:

- Device verification of exactness, Doze, reboot, DST and time-zone changes.
- OEM-specific reliability instructions verified on Vivo.
- Missed-alarm reconciliation after a forced stop.
- User-visible exactness status needs a visual check.

## Phase 4 — Missions

Done:

- Mission JSON model, difficulty scaling and random selection.
- 14 concrete missions plus Random: maths, memory, typing, colour, emoji, Simon, sliding puzzle, custom task, motivation reading, shake, steps, dance/movement, QR/barcode, photo matching.
- CameraX preview and analysis, QR registration, photo registration, private reference storage.
- Emergency dismissal independent of mission completion.

Open:

- Calibrate shake/step/movement thresholds on hardware.
- Confirm camera permission and lifecycle behaviour on the target phone.
- Decide whether to strengthen photo matching beyond average hash before calling it anti-cheat.
- Add mission tests where logic can be extracted from Compose.

## Phase 5 — Companion tools

Done:

- World clock with offline city data, IANA zones and saved-city reorder.
- Timer service with wall-clock end time, presets, pause/resume and actions.
- Stopwatch derived from elapsed realtime, with laps and notification.
- Focus sessions/profiles/history and optional accessibility blocking.
- Pomodoro phase flow and session summary.
- Bedtime reminder.

Open:

- Device test notification actions and service restarts.
- Check accessibility policy wording and package visibility on Android 11+.
- Verify timer behaviour across reboot and time changes.

## Phase 6 — Widgets, backup, updates, polish

Done:

- Four native RemoteViews widgets with configuration activity and minute tick.
- ZIP backup/import with entry and size limits; imported alarms stay disabled.
- GitHub Releases update checker, SHA-256 asset support, APK package/version/signature checks and FileProvider installer hand-off.
- Appearance, media library, QR generator, privacy/licences/about, history and diagnostics.
- Debug APK produced and checksummed.

Open:

- Widget visual QA on at least two launchers.
- Published release for the update path (none exists yet).
- Release signing material and a reproducible release build.
- Screenshot/visual regression tests are not planned for 0.1.0.

## Phase 7 — Verification and documentation (current)

Checklist:

- [x] `assembleDebug` succeeds.
- [x] 17 JVM unit tests pass.
- [x] Lint errors identified and fixed at their cause.
- [x] Lint rerun recorded: 0 errors, 509 warnings, 11 hints.
- [x] README, architecture, design, testing, privacy, credits and agent docs written.
- [x] Test APK copied to `dist/` with final SHA-256.
- [x] Final rebuild after lint fixes and checksum refresh.
- [x] Documentation committed to `development` (this commit).

## Phase 8 — Physical-device QA

This is the next substantive milestone. Follow [TESTING.md](TESTING.md) on a Vivo phone first, then one other OEM if available.

Exit criteria:

- Alarm fires at the expected minute with the screen off, in Doze, after reboot and after a time-zone change.
- Full-screen ringing appears over the lock screen or the notification fallback is usable.
- Sound, vibration, audio focus and fallback are audible.
- Snooze and upcoming notifications work and respect limits.
- At least one task alarm can be completed through each mission family: input, sensor and camera.
- Emergency dismissal works while a mission is active.
- Habit sound auto-stops and the notification actions work.
- Widgets render, update and respond to taps.
- Backup/restore round-trips alarms and media.
- No crash appears in logcat during the checklist.

Failures found here are fixed before a release candidate.

## Phase 9 — Release engineering

Not started. Required:

- Decide the release distribution (GitHub Releases first, then F-Droid/Play if desired).
- Generate and securely store a release keystore outside the repository.
- Build a signed release APK/AAB, verify signature and install-over-debug expectations.
- Publish release notes and a checksum asset.
- Verify the in-app updater against a real published release.
- Update `IMPLEMENTATION_STATUS.md` with device evidence.

## Backlog (not required for 0.1.0)

- Localisation and RTL layout pass.
- Tablet/foldable layouts.
- Wear OS companion.
- Stronger photo verification (still offline).
- More deterministic alarm diagnostics on OEMs.
- CI workflow running unit tests and lint on pull requests.
- Room migration and instrumentation test suite.
- Accessibility audit with TalkBack and large-font testing.
- F-Droid metadata and reproducible-build notes.

## Working rules

1. Do not mark a phase complete because it compiles. Say what ran.
2. Fix the cause of a failing check; do not suppress it to get green output.
3. Keep the reference Figma/third-party folders out of the repository.
4. Do not commit APKs, keystores, `local.properties` or secrets.
5. Push normal commits to `development`; never force-push.
6. Update status docs in the same change as the behaviour they describe.
