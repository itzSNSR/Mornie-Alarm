# Mornie Alarm

Mornie is a free, open-source Android alarm clock and gentle productivity companion. It is built with Kotlin, Jetpack Compose and Material 3, with no account, no ads, no subscriptions and no analytics.

The app combines three kinds of alarms (normal, task and habit/reminder) with a small set of calm tools: world clock, timer, stopwatch, focus sessions, Pomodoro, bedtime reminders, motivational messages, QR/photo wake-up missions and home-screen widgets.

> **Status: v0.1.0 test build (8 December 2026).**
> The debug APK compiles, all 17 JVM unit tests pass, and lint reports 0 errors. It has been **installed and launched** on a Vivo V2437i (Android 16 / Funtouch OS 7.0), with the app process running and no fatal exception in the recent log. Alarm ringing, sound/vibration, lock-screen behaviour, OEM reliability, camera missions and widgets have **not** been device-tested yet. See [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md) and [TESTING.md](TESTING.md) before treating this as a finished release.

## Test build

| Item | Value |
| --- | --- |
| File | `dist/Mornie-Alarm-v0.1.0-test.apk` (local build output, not committed) |
| Size | 31,000,972 bytes (29.6 MiB) |
| SHA-256 | `95291daff4bf0f782b155f3cf6b9a668bcd5bfcc356184b48ec3a4fd53905a5e` |
| Package | `com.mornie.alarm.debug` |
| Version | `0.1.0-debug` (versionCode 1) |
| Build type | Debug, signed with the standard Android debug key |
| Min Android | 8.0 (API 26) |
| Target/compile SDK | 36 |

The `.debug` package suffix means this build can be installed alongside a future release build. It is a test artifact, not a production-signed release.

### Install on a phone

1. Copy the APK to the phone.
2. Allow installation from the file manager or browser you use (Android will ask).
3. Open Mornie and complete onboarding.
4. Open **Settings → Permissions & reliability** and grant the permissions you want Mornie to use:
   - Notifications (Android 13+).
   - Exact alarms, if your Android version exposes the switch.
   - Full-screen alarms, if your Android version exposes the switch.
   - Battery optimisation exemption. This matters on Vivo, Oppo, Xiaomi and similar OEM builds.
5. On Vivo/Funtouch OS, also enable **Auto-start**, **Background activity** and lock Mornie in the recent-apps view if the system offers those controls.
6. Create an alarm and use the in-app **test alarm** before relying on it.

Mornie never asks for an account and never uploads your alarms, habits, photos or audio.

## What is implemented

| Area | State |
| --- | --- |
| Normal alarms with repeats, one-off dates, skip-next, snooze and upcoming reminder | Implemented and compiled |
| Task alarms with 14 mission types plus Random and an always-available emergency dismissal | Implemented and compiled |
| Habit/reminder alarms with optional sound, capped duration and notification actions | Implemented and compiled |
| Full-screen ringing screen, lock-screen flags, audio focus, vibration and sound fallback chain | Implemented and compiled |
| World clock with offline IANA city list and daylight-saving handling | Implemented and compiled |
| Timer, stopwatch, focus sessions, Pomodoro, bedtime reminder | Implemented and compiled |
| QR/barcode and photo-fingerprint missions, camera movement mission | Implemented and compiled; camera and matching not device-tested |
| Four native home-screen widgets (next alarm, world clock, habits, timer) | Implemented and compiled; not visually tested |
| Local ZIP backup/restore with validation | Implemented and compiled |
| GitHub Releases update check with package/signature verification | Implemented and compiled; no release exists yet |
| Material 3 theme system, light/sunset/midnight palettes, mascots, onboarding, permissions guide | Implemented and compiled |

A detailed, feature-by-feature status table is in [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md).

## Build from source

Requirements:

- JDK 17 or newer (the build environment uses JDK 21).
- Android SDK with platform 36 and build-tools 35.0.0 or newer.
- Gradle 8.14 (or use the wrapper).
- No API keys, accounts, or cloud services are required.

```bash
# Point Gradle at your SDK (or create local.properties with sdk.dir=...)
export ANDROID_HOME="$HOME/android-sdk"

./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Codespace can prepare the toolchain with:

```bash
bash scripts/setup-codespace.sh
```

The script installs the Android command-line tools, platform 36, build-tools 36.0.0 and Gradle 8.14, then writes `local.properties`. The `.devcontainer` includes the SSH server feature so `gh codespace ssh` can run builds non-interactively.

### Toolchain

| Component | Version |
| --- | --- |
| Android Gradle Plugin | 8.13.2 |
| Kotlin / KSP | 2.5.0 / 2.3.15 |
| Gradle | 8.14 |
| Compose BOM | 2025.10.01 (Compose UI 1.9.4, Material3 1.4.0) |
| Navigation Compose | 2.9.8 |
| Room | 2.8.5 |
| Media3 | 1.11.1 |
| CameraX | 1.7.0 |
| DataStore | 1.3.0 |
| WorkManager | 2.12.0 |
| ZXing core | 3.5.3 |

The Compose and Navigation versions are deliberately pinned to releases compatible with AGP 8.13.2 and compileSdk 36. Newer AndroidX releases require AGP 9.1/compileSdk 37 and were not used.

## Project layout

```
app/src/main/java/com/mornie/alarm/
  alarm/            alarm scheduling, ringing service, receivers, missions
  audio/            sound resolution, Media3 playback, audio downloads
  backup/           local ZIP backup and defensive restore
  bedtime/          wind-down scheduling
  core/             app container, notifications, time utilities
  data/             Room entities/DAOs/database, DataStore settings, mission config
  focus/            focus sessions and optional accessibility app blocking
  qr/               offline QR generation
  stopwatch/        stopwatch state and notification
  timer/            timer foreground service
  ui/               Compose theme, components, screens, navigation, wallpapers
  update/           GitHub release checking and update worker
  widgets/          native RemoteViews widgets, updater, tick receiver, config
```

The project is a single `:app` module. It deliberately avoids a DI framework: `AppContainer` creates the small object graph once per process.

## Reliability model

- Exact, user-visible alarms use `AlarmManager.setAlarmClock` when the system allows exact alarms.
- If exact alarms are unavailable, Mornie falls back to `setAndAllowWhileIdle` and the UI reports the degraded state instead of pretending everything is exact.
- Alarms are rescheduled after boot, app update, time/time-zone changes and exact-alarm permission changes.
- A one-time alarm disables itself after firing. Repeating alarms calculate their next occurrence from a fresh wall-clock calculation.
- The ringing foreground service keeps a wake lock, requests alarm audio focus and always ends with a sound bundled in the APK if the chosen sound cannot be played.
- The service stops after 20 minutes, within Android 15's media-playback foreground-service limit. The notification remains available.
- Every occurrence is recorded in Room so history and duplicate prevention are not UI-dependent.
- The ringing UI can crash or be recreated without stopping the alarm; `ActiveRingStore` allows recovery.

These are design guarantees, not device-verified guarantees. OEM battery managers can still interfere; the manual test checklist covers the relevant cases.

## Privacy

Mornie keeps alarms, habits, settings, photos, audio and backup files on the device. There is no account, analytics, advertising SDK or crash-reporting service. Network access is used only for:

- checking GitHub Releases for an update, when enabled;
- downloading an update the user explicitly requests;
- downloading audio/wallpaper files the user explicitly chooses;
- resolving nothing else. Wallpapers and sounds bundled with the app work offline.

See [PRIVACY.md](PRIVACY.md) for the permission-by-permission explanation.

## Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md) — layers, runtime flows and data model.
- [DEVELOPMENT_PLAN.md](DEVELOPMENT_PLAN.md) — completed phases and next steps.
- [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md) — what compiles, what is tested, what is missing.
- [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) — colours, type, spacing, components and motion.
- [DESIGN_GAPS.md](DESIGN_GAPS.md) — honest differences from the visual references.
- [TESTING.md](TESTING.md) — build evidence, unit tests and the Vivo-focused manual checklist.
- [THIRD_PARTY_REFERENCES.md](THIRD_PARTY_REFERENCES.md) — libraries, licences and reference projects.
- [CHANGELOG.md](CHANGELOG.md) — release history.
- [PRIVACY.md](PRIVACY.md) — data and permissions.
- [CREDITS.md](CREDITS.md) — people, references and assets.
- [AGENTS.md](AGENTS.md) — repository instructions for coding agents.

## License

Mornie Alarm is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE). Third-party components retain their own licences; see [THIRD_PARTY_REFERENCES.md](THIRD_PARTY_REFERENCES.md).

## Contributing

Bug reports and focused pull requests are welcome. Please read [AGENTS.md](AGENTS.md) and [TESTING.md](TESTING.md) first, and do not describe an untested change as verified. The `development` branch is the integration branch; no release is published automatically from it.
