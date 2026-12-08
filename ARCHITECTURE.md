# Architecture

Mornie is a single-module Android app written in Kotlin with Jetpack Compose. The architecture is intentionally small: one process, one Room database, one explicit service container, and platform components for the work Android requires in the background.

## Design goals

1. **Alarms must not depend on the UI.** Scheduling, ringing, audio and occurrence recording live outside Compose.
2. **Offline first.** Every core feature works without a network. Downloads and update checks are opt-in.
3. **No hidden state.** Room and DataStore are the sources of truth; notifications, widgets and the ringing screen read from them.
4. **Graceful degradation.** If exact alarms, full-screen access, notifications or a chosen sound are unavailable, the app still attempts a sensible fallback and tells the user.
5. **No lock-in.** Exports are plain ZIP + JSON; data can be deleted locally; there is no account or server.

## Layers

```
Compose UI (ui/)
   │  observes Flow, calls repositories/services
   ▼
AppContainer (core/)
   │  db, settings, scheduler, appScope
   ▼
Data (data/)            Platform engines (alarm/, timer/, etc.)
Room + DataStore        AlarmManager, services, receivers, Media3, CameraX
```

There is no repository layer between screens and DAOs because the app has no remote data source and no multi-source caching. `AppContainer` exposes the database, settings and scheduler directly. This is a deliberate trade-off for a small app, not a claim that it scales to a large team.

### Package map

| Package | Responsibility |
| --- | --- |
| `core` | `AppContainer`, notification channels/helpers, time math, composition locals |
| `data` | Room entities, DAOs, database, `SettingsRepository`, mission JSON model |
| `alarm` | scheduling, receivers, ringing service/session, ringing UI, mission engine |
| `audio` | built-in/system sound resolution, Media3 playback, audio downloads/preview |
| `timer` | timer foreground service and notification actions |
| `stopwatch` | elapsed-realtime stopwatch state and notification |
| `focus` | focus session store, service, optional accessibility blocking |
| `bedtime` | wind-down reminder scheduling and notification |
| `backup` | ZIP export/import with validation and path rewriting |
| `update` | GitHub release checking, APK verification, daily worker |
| `widgets` | four native AppWidget providers, RemoteViews rendering, config activity |
| `qr` | offline ZXing QR bitmaps and sharing |
| `ui` | theme, components, screens, navigation, media/wallpaper utilities |

## Application startup

`MornieApp.onCreate()`:

1. Creates notification channels.
2. Creates `AppContainer`.
3. Calls `startBootstrap()` on an IO coroutine.

`AppContainer.bootstrap()`:

- seeds the built-in motivation messages if the table is empty;
- ensures the single bedtime row exists;
- reschedules all enabled alarms and active habits;
- schedules the daily update-check worker for the GitHub distribution channel when enabled.

The UI is not required for any of this.

## Data model

Room database `mornie.db` (version 1; `exportSchema = true` and a schema location are configured, but no schema JSON is committed yet):

| Table | Purpose |
| --- | --- |
| `alarms` | All three alarm kinds; one row per alarm definition |
| `alarm_occurrences` | Each scheduled occurrence and its state (`RINGING`, `DISMISSED`, `SNOOZED`, `MISSED`, `UPCOMING_DISMISSED`, `EMERGENCY_DISMISSED`) |
| `habits` | Habit/reminder definitions, times, day mask, optional sound and tracking |
| `habit_completions` | Per-day completion count/skip records |
| `world_clock_cities` | Saved IANA zones with order and favourite flag |
| `timers` | Wall-clock countdown definitions and paused remaining time |
| `timer_presets` | User presets |
| `focus_profiles` | Focus durations, blocked package list and message |
| `focus_sessions` | Focus history |
| `pomodoro_sessions` | Completed Pomodoro summaries |
| `bedtime_schedule` | Single row (`id = 1`) for wind-down settings |
| `motivation_messages` | Built-in and user messages |
| `registered_codes` | QR/barcode values used by the mission |
| `registered_photos` | Private reference photo path and 64-bit fingerprint |
| `media_assets` | Downloaded/imported audio and wallpaper metadata |
| `widget_configs` | Per-widget city list, appearance and time format |

Settings are stored in DataStore Preferences (`mornie_prefs`), represented by the immutable `UserSettings` data class. Files live in app-private storage:

- `filesDir/audio` — downloaded or imported sounds.
- `filesDir/wallpapers` — imported alarm wallpapers.
- `filesDir/reference_photos` — photo-mission references.
- `cacheDir/updates` — downloaded APK (temporary).
- `cacheDir/share` — generated QR images for sharing.

`allowBackup=false`; Mornie does not rely on Android cloud backup. The local backup feature is the supported migration path.

## Alarm scheduling flow

1. The editor inserts/updates an `AlarmEntity`.
2. `AlarmScheduler.schedule()` cancels the previous `PendingIntent`, calculates the next occurrence with `TimeUtils.nextAlarmOccurrence()` (pure, unit-tested), and writes `nextTriggerAt`.
3. If exact alarms are allowed, it uses `setAlarmClock`; otherwise `setAndAllowWhileIdle`.
4. If `upcomingMinutes > 0`, a separate `UpcomingAlarmReceiver` alarm is scheduled before the ring time.
5. After firing, `AlarmScheduler.afterTriggered()` disables one-time alarms or schedules the next weekly occurrence from a fresh clock calculation.

`TimeUtils` handles weekly masks (Monday bit 0), one-off dates, skip-next epoch days, DST gaps and time-zone changes through `java.time`. It does not hand-roll UTC offsets.

Rescheduling triggers: `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`, exact-alarm permission changes, opening the app, and boot restoration of active ringing.

## Ringing flow

```
AlarmManager
  → AlarmReceiver (BroadcastReceiver)
      → RingService.startForegroundService
      → records occurrence in Room
  → RingService (LifecycleService, mediaPlayback FGS)
      → wake lock + audio focus
      → AlarmAudioPlayer (Media3 ExoPlayer)
      → RingSession (StateFlow)
      → ringing notification (full-screen intent)
  → RingActivity
      → wallpaper + clock + mascot + controls
      → MissionGate for task alarms
```

Key decisions:

- **Audio is the critical path.** `AlarmAudioPlayer` tries the chosen URI, then the configured fallback, then a bundled WAV. It only reports success after ExoPlayer prepares.
- **The UI is disposable.** `RingSession` is process state; `RingActivity` renders it. If the activity is recreated, `ActiveRingStore` and `RingService.ACTION_RESTORE_RING` recover the session.
- **20-minute cap.** Android 15 limits `mediaPlayback` foreground services to 20 minutes. The service stops itself at that point and leaves the notification. This is a platform constraint, documented rather than hidden.
- **Task alarms cannot be dismissed from the notification.** Their notification action opens the mission screen. The ringing screen exposes “Emergency dismissal” at all times.
- **Normal alarms can dismiss early.** The upcoming notification includes “Dismiss this occurrence” only for normal alarms.
- **Snooze** schedules a separate exact/inexact alarm and a countdown notification. The occurrence records the snooze count.

## Missions

`MissionConfig` is serialized JSON in `alarms.missionsJson` (kotlinx.serialization). `MissionGate` resolves each configured mission to a composable:

- maths, typing, memory, colour, emoji, Simon, sliding puzzle, custom task, motivation reading;
- shake, step counting, camera movement/dance;
- QR/barcode scanning and photo-fingerprint matching with CameraX.

A physical mission exposes a non-physical alternative where appropriate. `EMERGENCY` is a global escape hatch and is not gated behind a mission. Photo matching uses an 8×8 average hash and Hamming distance; it is a rough scene check, **not** face or object recognition.

## Habit reminders

Habits are separate from ringing alarms. `HabitReceiver` posts a notification and starts a short `RingService` session only when a sound is configured. Sound duration is capped (1, 3, 5, 10, 15 or 30 seconds in the editor; the service clamps to 60 seconds as a safety bound). The notification stays after the sound stops and offers Done, Remind later and Skip.

## Timers, stopwatch and focus

- `TimerService` stores a wall-clock `endsAt`, uses `Chronometer` notifications and recomputes state from Room. Pausing stores `remainingMs`.
- `StopwatchStore` derives elapsed time from `SystemClock.elapsedRealtime()`, so it survives process death and notification service restarts.
- `FocusService` keeps a session timer. `FocusAccessibilityService` is optional and only blocks packages listed in the active profile; the timer works without accessibility.
- `BedtimeScheduler` posts a wind-down notification before the configured bedtime. The wake-up itself is a normal alarm.

## Widgets

The four widgets are native `AppWidgetProvider` + `RemoteViews`, not Glance compositions:

- `NextAlarmWidgetReceiver` — next alarm time, label and relative day.
- `WorldClockWidgetReceiver` — up to three cities from `widget_configs`.
- `HabitWidgetReceiver` — three active habits with tap-to-complete.
- `TimerWidgetReceiver` — nearest running timer with pause/+1 minute.

`MornieWidgetUpdater` renders from Room and schedules a single inexact minute tick while any widget exists. Taps go through `WidgetActionReceiver`; no widget keeps private state. `WidgetConfigActivity` configures the world clock and returns `RESULT_OK` with the widget id as the launcher requires.

## Backup

`BackupManager` writes a ZIP containing `backup.json` and optional media. Import:

- rejects unsafe entry names, paths containing `..`, and absolute paths;
- bounds entry size (8 MiB), total size (120 MiB) and entry count (2,000);
- parses JSON with kotlinx.serialization (no code execution);
- rewrites media references to the new app-private paths;
- imports alarms **disabled** so nothing rings unexpectedly;
- rescans habits and bedtime but leaves imported one-time alarms off until reviewed.

## Updates

Only the GitHub distribution build (`DISTRIBUTION_CHANNEL=github`) checks for updates. The Play build defers to Google Play.

`UpdateChecker`:

- queries the GitHub Releases API;
- only accepts HTTPS download hosts on an allowlist;
- reads an optional `.sha256` asset and rejects a mismatch;
- validates the downloaded APK's package name, `versionCode` and signing certificate against the installed app;
- launches the system installer through `FileProvider` after explicit user action;
- never installs silently and refuses while an alarm is ringing.

`UpdateCheckWorker` runs at most daily with a network constraint. It posts a notification; downloading still requires the user to open Updates.

## Security and privacy boundaries

- `android:usesCleartextTraffic="false"`.
- Network downloads validate HTTPS and reject private/local hosts in the audio downloader.
- File sharing uses a non-exported `FileProvider` with only `cacheDir/updates` and `cacheDir/share` exposed.
- No WebView, JavaScript bridge, analytics SDK or remote config.
- Registered photos are copied into app-private storage; only a 64-bit fingerprint is compared.
- Camera and accessibility permissions are optional and feature-scoped.
- Backup and update code treat external content as hostile input (size caps, JSON parsing, package/signature checks).

## Build and distribution

- One `:app` module, `com.mornie.alarm`.
- `minSdk 26`, `compileSdk/targetSdk 36`.
- Kotlin 2.5.0, AGP 8.13.2, Gradle 8.14, JDK 17 bytecode target.
- `DISTRIBUTION_CHANNEL`, `UPDATE_REPO_OWNER` and `UPDATE_REPO_NAME` are BuildConfig fields; no secrets.
- Release signing is configured only from an untracked `keystore.properties`. The test APK is debug-signed.
- Current Compose/Navigation versions are pinned to compileSdk 36-compatible releases.

## Known architectural limits

- No multi-process handling; widgets and receivers assume the same process.
- Room schema version 1 has no migrations yet. Adding tables/columns requires a migration and a schema test before release.
- Alarm exactness depends on the OEM and the exact-alarm grant. There is no server-side push fallback.
- The foreground-service cap and full-screen-intent restrictions are platform behaviours, not bugs that code can fully bypass.
- The mission engine is intentionally local and offline; it cannot verify identity or prevent a determined user from using emergency dismissal.
- The app is English-only (`resourceConfigurations += "en"`) in this build.
