# Agent instructions

This file is for coding agents and human contributors working in this repository. Read it before changing code.

## Project identity

- **App:** Mornie Alarm, package `com.mornie.alarm`, debug suffix `.debug`.
- **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, Media3, CameraX, WorkManager, ZXing.
- **Module:** single `:app`.
- **Branch:** `development` is the integration branch. Do not force-push.
- **License:** GPL-3.0. Contributions are accepted under the same license.

## Read first

1. [README.md](README.md)
2. [ARCHITECTURE.md](ARCHITECTURE.md)
3. [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md)
4. [TESTING.md](TESTING.md)
5. [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) and [DESIGN_GAPS.md](DESIGN_GAPS.md)

## Non-negotiable rules

1. **Do not claim verification you did not perform.** A compile is not a device test. Say “compiles”, “unit tests pass”, “lint passes” or “device-tested” precisely.
2. **Do not fabricate completion.** If a feature is partial, mark it partial in `IMPLEMENTATION_STATUS.md`.
3. **Fix the cause of a failing check.** Do not suppress a lint error, weaken a test or swallow an exception just to get green output.
4. **Never commit secrets, keystores, `local.properties`, APKs, AABs or backups.** Release signing comes only from an untracked `keystore.properties`.
5. **Do not modify or commit** `Ui and Reference/` or `Third Party Reference/`. They are local-only and gitignored.
6. **No new tracking, ads, accounts or cloud dependency** without an explicit product decision and a privacy update.
7. **Do not add AI attribution footers** to commits or files unless the repository owner asks for them.
8. **Do not publish a release or push a tag** without explicit authorization.

## Build and test

The project requires JDK 17+ and Android SDK platform 36. A GitHub Codespace is the known-good environment.

```bash
export ANDROID_HOME="$HOME/android-sdk"
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Expected current state: assemble succeeds, 17 JVM tests pass, lint has 0 errors (warnings are non-blocking).

- Do not upgrade Compose, Navigation or AGP blindly. Compose BOM 2025.10.01 and Navigation 2.9.8 are pinned because newer releases require AGP 9.1/compileSdk 37.
- If you change Room entities, add a migration and a schema/migration test before shipping.
- If you change alarm scheduling, add pure unit tests for the next-occurrence logic and run the manual alarm checklist on a device.
- Do not report a UI change as matching the design unless you compared it on a device. Static inspection is not visual verification.

## Code conventions

- Kotlin, 4-space indent, trailing commas where the file already uses them.
- Compose screens observe `Flow` with `collectAsStateWithLifecycle`; never read `StateFlow.value` during composition.
- Use semantic palette roles from `LocalMorniePalette`/`MaterialTheme`, not raw colours.
- Use `MornieCard`, `PillButton`, `MornieSwitch`, `SettingRow` and the other shared components before creating a one-off.
- Keep platform work out of composables: scheduling, services and receivers live in their feature packages.
- Use `java.time` (desugared), not hand-rolled epoch math.
- Use `ContextCompat.checkSelfPermission` before protected calls and handle `SecurityException`.
- Guard API-level-specific calls; minSdk is 26.
- Coroutines: use `Dispatchers.IO` for disk/network, `lifecycleScope` in services, and structured concurrency.
- Do not introduce a DI framework without a strong reason; `AppContainer` is deliberate.

## Data and security

- Room is the source of truth; DataStore holds settings.
- Never trust imported ZIPs, JSON, URLs or APK metadata. Keep size/entry bounds and package/signature checks.
- Use HTTPS and host allowlists for update downloads; reject private/local hosts for media downloads.
- Keep `FileProvider` non-exported and limited to `cacheDir/updates` and `cacheDir/share`.
- Scope private data to app-private storage; do not add broad storage permissions.
- Validate broadcast actions in exported/system receivers.
- If you add a network feature, update `PRIVACY.md` and the in-app privacy screen in the same change.

## Documentation

Update the relevant docs with any behaviour change:

- `README.md` — user-facing overview, build, install, status.
- `ARCHITECTURE.md` — layers, flows, data model.
- `IMPLEMENTATION_STATUS.md` — feature status and verification evidence.
- `TESTING.md` — commands, results, checksum, manual checklist.
- `DESIGN_SYSTEM.md` / `DESIGN_GAPS.md` — visual tokens and honest gaps.
- `CHANGELOG.md` — user-visible changes.
- `THIRD_PARTY_REFERENCES.md` / `CREDITS.md` — new dependencies/assets.
- `PRIVACY.md` — data/permission/network changes.

Keep status statements in sync with the latest build; stale checksums or “all tests pass” claims are bugs.

## Git

- Commit in focused changes with clear messages, e.g. `Fix exact-alarm fallback when permission is revoked`.
- Do not force-push `development`.
- Do not commit generated build output, APKs, reference material or secrets.
- If a commit changes behaviour, include the verification command/result in the final report, not necessarily in the commit message.

## Definition of done

A change is done when:

1. It addresses the requested behaviour completely.
2. The smallest relevant compile/test/lint check passes.
3. Affected docs and status tables are updated honestly.
4. Any unverified device behaviour is explicitly listed as unverified.
