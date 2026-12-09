# Mornie Alarm v1.0 — Initial Testing Baseline

The v1.0 pre-release is the update-testing baseline for Mornie Alarm. It is built
from the source commit `a709cf3` (`development`) with the production application
ID, so later builds with a higher versionCode can replace it in place.

| Item | Value |
| --- | --- |
| Release | https://github.com/itzSNSR/Mornie-Alarm/releases/tag/v1.0 |
| File | `dist/Mornie-Alarm-v1.0-baseline.apk` (local, not committed) |
| Package | `com.mornie.alarm` |
| versionName / versionCode | `0.1.0` / `1` |
| Size | 6,130,285 bytes |
| SHA-256 | `1b4fa708c1670d8027d8ea58a0c9c22a07573291e7855b657a546438a620762b` |
| Signing certificate SHA-256 | `6afeec0563112bfa310ebe3c8539e3ddbde1ff3f33ac23d51d4457fe19f3e4ff` |
| Signed with | Mornie test key (`mornie-test.jks`, untracked; password in untracked `keystore.properties`) |
| Release type | Pre-release, not production |

## Why this build, not the earlier debug APK

The previously tested APK was `com.mornie.alarm.debug` (versionCode 1), signed
with a throwaway Android debug key created in a Codespace that GitHub has since
deleted. That private key no longer exists, so no later build could replace that
exact APK.

This v1.0 baseline is compiled from the same pre-overhaul source, uses the real
application ID `com.mornie.alarm`, and is signed with a stable test key that is
kept outside Git. Later test builds use the same key. This makes a real
`v1.0 → v1.1` in-place update test possible.

The untouched earlier debug APK is also preserved locally as
`baseline/Mornie-Alarm-v1.0-baseline-debug.apk`
(SHA-256 `95291daff4bf0f782b155f3cf6b9a668bcd5bfcc356184b48ec3a4fd53905a5e`)
for history. It is not the release asset because its package cannot be updated
by the stable test key.

## Known limitations

- Early flat interface; the UI overhaul is not in this build.
- Onboarding persistence bug present.
- Alarm sound preview unreliable.
- Alarm firing, lock-screen behaviour, camera missions, widgets and OEM
  background behaviour were not device-tested.
- No automatic update discovery. Install v1.1 manually over this build to test
  the upgrade path.

This is a testing artifact. Do not rely on it as a daily alarm clock.
