# Privacy

Mornie Alarm is designed to work without an account, without advertising and without analytics. Your alarms, habits, photos and sounds stay on your device unless you explicitly export or share them.

This policy describes the **0.1.0 test build**. It is a plain-language description of the code, not legal advice.

## Summary

- No account, login or cloud sync.
- No advertising, analytics, crash-reporting or tracking SDK.
- No sale or sharing of personal data.
- Core features work offline.
- Network access is limited to update checks/downloads and media you choose to import.
- You can delete all app data by clearing storage or uninstalling.

## Data stored on your device

Mornie stores the following in app-private storage:

| Data | Where | Why |
| --- | --- | --- |
| Alarms, repeat rules, labels, colours, mission settings | Room database | Scheduling and editing alarms |
| Alarm occurrence history | Room database | History, missed/emergency states |
| Habits, completion/skip records, streaks | Room database | Habit reminders and progress |
| Saved world-clock cities | Room database | World clock |
| Timer/preset/focus/Pomodoro/bedtime data | Room database | Companion tools |
| Motivation messages | Room database | Morning messages |
| Registered QR/barcode values | Room database | QR mission |
| Registered reference photos | App-private `filesDir/reference_photos` | Photo mission; only a 64-bit fingerprint is compared |
| Imported/downloaded sounds and wallpapers | App-private `filesDir/audio`, `filesDir/wallpapers` | Alarm audio and ringing wallpaper |
| Settings | DataStore preferences | Theme, time format, snooze defaults, update channel |
| Widget configuration | Room database | Which cities/appearance each widget uses |
| Backup archives | Location you choose via the system picker | Manual backup/restore |
| Downloaded update APK | App cache | Installation hand-off |

Android cloud backup is disabled (`allowBackup=false`). Mornie does not copy this data to a Mornie server; there is no Mornie server.

## Permissions and special access

| Permission/access | When it is used | Required? |
| --- | --- | --- |
| Notifications (`POST_NOTIFICATIONS`) | Alarm, timer, habit and update notifications | Strongly recommended; alarms can still use the foreground service but the notification may be hidden |
| Exact alarms (`SCHEDULE_EXACT_ALARM`) | Ringing at the exact minute | Optional; without it Mornie falls back to inexact alarms |
| Full-screen intents (`USE_FULL_SCREEN_INTENT`) | Showing the ringing screen over the lock screen | Optional; the notification remains a fallback |
| Battery optimisation exemption | Reliable background ringing | Optional; recommended on Vivo and similar OEMs |
| Wake lock (`WAKE_LOCK`) | Keeping the CPU awake while an alarm rings | Yes for reliable ringing |
| Vibrate (`VIBRATE`) | Alarm/habit vibration | Optional |
| Receive boot completed (`RECEIVE_BOOT_COMPLETED`) | Rescheduling alarms after reboot | Yes for reboot reliability |
| Foreground services (`FOREGROUND_SERVICE`, media playback, special use) | Ringing, timers, focus sessions | Yes for those features |
| Camera (`CAMERA`) | QR and photo missions, wallpaper capture | Only when you use those missions |
| Activity recognition (`ACTIVITY_RECOGNITION`) | Step-counting mission | Only when you use that mission |
| Internet (`INTERNET`, `ACCESS_NETWORK_STATE`) | Update checks, user-requested downloads | Optional; core features work offline |
| Install unknown apps (`REQUEST_INSTALL_PACKAGES`) | Installing a downloaded update | Only when you use the in-app updater |
| Accessibility service | Optional focus app blocking | Off unless you enable it |
| Package visibility (`<queries>`) | Opening the system installer and permission screens | Limited to launcher/installer intents |

Mornie does **not** request location, microphone, contacts, SMS, call logs or broad storage access. File import/export uses the Android system picker, so Mornie only sees the file you choose.

## Network activity

Mornie makes network requests only in these cases:

1. **Update check** (GitHub distribution build, if enabled): requests the GitHub Releases API for `itzSNSR/Mornie-Alarm`. The request includes a `Mornie-Alarm/<version>` User-Agent and no account identifier. GitHub may log the IP address under its own privacy policy.
2. **Update download** (only after you tap download): fetches the APK and optional `.sha256` asset from allowlisted GitHub hosts. The APK is verified before the installer is opened.
3. **Media import/download** (only when you enter a URL or choose a download): contacts the host you specify to fetch audio or a wallpaper. Mornie rejects cleartext HTTP and private/local hosts in its audio downloader, but the remote host’s privacy practices are outside Mornie’s control.
4. **Sharing** (only when you tap share): hands a generated QR image to the app you choose. No network request is made by Mornie itself.

There are no ads, analytics, A/B testing, crash reporting, push notifications or remote configuration endpoints.

## Photos and camera

- Camera frames for QR/photo missions are processed on the device.
- A registered reference photo is copied into app-private storage. Mornie computes an 8×8 average-hash fingerprint and compares distances; it does not upload the photo or run face recognition.
- Wallpaper images are stored in app-private storage.
- QR generation happens locally with ZXing.
- Deleting the app or clearing storage removes these files.

## Backups

Backups are created only when you ask for one. The ZIP contains your alarms, habits, settings and optionally media. It is written to the location you choose with the system picker. You are responsible for that file and wherever you store or share it. Mornie does not upload backups.

Imported backups are treated as untrusted: entry names, sizes, counts and JSON are validated, and alarms are imported disabled.

## Data retention and deletion

- Data remains on the device until you delete it, clear app storage or uninstall Mornie.
- In-app delete actions remove the relevant database rows/files. Some history may remain in a backup you created yourself.
- Clearing Android app storage removes the database, preferences, imported media and reference photos.
- Uninstalling removes app-private data. Files you exported (backups, shared QR images) remain wherever you saved them.
- There is no server-side account or data to delete.

## Children

Mornie is a general-purpose utility, not directed at children. It does not knowingly collect personal information from anyone, including children.

## Third-party components

Mornie uses open-source libraries (AndroidX, Kotlin, Media3, CameraX, ZXing, kotlinx) and the Nunito font. These components do not include advertising or analytics SDKs. See [THIRD_PARTY_REFERENCES.md](THIRD_PARTY_REFERENCES.md) for licences.

## Changes

If a future version adds cloud sync, accounts, analytics or a new network endpoint, this policy and the in-app privacy screen must be updated before that version ships.

## Contact

For privacy questions, open an issue at the project repository:

`https://github.com/itzSNSR/Mornie-Alarm/issues`

Do not include alarm labels, photos, backups or other personal data in a public issue.
