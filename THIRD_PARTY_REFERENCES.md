# Third-party references and licences

Mornie is licensed under GPL-3.0 (see [LICENSE](LICENSE)). It uses open-source libraries and one open-source font. This document records them and the separate reference projects that informed the implementation.

## Runtime and build libraries

| Component | Version | Licence | Use |
| --- | --- | --- | --- |
| Kotlin standard library / kotlinx.coroutines | 2.5.0 / 1.10.x | Apache-2.0 | Language/runtime and coroutines |
| kotlinx.serialization | 1.11.0 | Apache-2.0 | Mission and backup JSON |
| Android Gradle Plugin | 8.13.2 | Apache-2.0 | Build |
| Gradle | 8.14 | Apache-2.0 | Build |
| AndroidX Core KTX | 1.17.0 | Apache-2.0 | Platform helpers |
| AndroidX Activity Compose | 1.11.0 | Apache-2.0 | Compose activity |
| AndroidX Lifecycle (runtime, viewmodel, service, process) | 2.10.0 | Apache-2.0 | Lifecycle-aware UI/services |
| Jetpack Compose (UI, graphics, tooling preview) | BOM 2025.10.01 / UI 1.9.4 | Apache-2.0 | UI toolkit |
| Material 3 (`androidx.compose.material3`) | 1.4.0 | Apache-2.0 | Base components and theming |
| Material Icons Extended | via Compose BOM | Apache-2.0 | Icons |
| Navigation Compose | 2.9.8 | Apache-2.0 | Screen navigation |
| Room (runtime, ktx, compiler) | 2.8.5 | Apache-2.0 | Local database |
| DataStore Preferences | 1.3.0 | Apache-2.0 | Settings |
| WorkManager | 2.12.0 | Apache-2.0 | Daily update-check worker |
| Media3 ExoPlayer / Common | 1.11.1 | Apache-2.0 | Alarm audio playback |
| CameraX (core, camera2, lifecycle, view) | 1.7.0 | Apache-2.0 | QR/photo/dance missions |
| Glance AppWidget / Material3 | 1.2.0 | Apache-2.0 | Declared dependency; the shipped widgets use native RemoteViews instead |
| ZXing Core | 3.5.3 | Apache-2.0 | Offline QR generation |
| AndroidX DocumentFile | 1.1.0 | Apache-2.0 | Document-tree access |
| desugar_jdk_libs | 2.1.5 | GPL-2.0 with Classpath Exception | `java.time` on API 26 |
| JUnit 4 | 4.13.2 | EPL-1.0 | JVM unit tests only |
| kotlinx-coroutines-test | 1.11.0 | Apache-2.0 | JVM unit tests only |
| AndroidX Test JUnit / Espresso | 1.3.0 / 3.7.0 | Apache-2.0 | Declared instrumentation dependencies; no instrumentation tests are included |

Versions are pinned in `gradle/libs.versions.toml`. The Compose BOM and Navigation versions are intentionally held at compileSdk 36-compatible releases.

## Font

**Nunito** is licensed under the **SIL Open Font License, Version 1.1**. It is bundled as `app/src/main/res/font/nunito.ttf`.

- Designer/upstream: Vernon Adams and contributors; distributed via Google Fonts.
- License text: bundled at [`app/src/main/assets/licenses/OFL-Nunito.txt`](app/src/main/assets/licenses/OFL-Nunito.txt).
- The OFL permits bundling and redistribution with an application, provided the license accompanies the font and the font is not sold by itself. The font name is not claimed as a Mornie trademark.

## Generated assets

- The alarm, timer and notification sound files in `res/raw` were generated for this project from simple waveforms. They are original assets released under GPL-3.0 with the app.
- The mascot is drawn procedurally with Compose `Canvas`; no third-party illustration is bundled.
- Launcher and notification icons are original vector drawables or Material icon shapes; no third-party logo is used.
- No images, sounds or code from the reference projects below are included in the repository or APK.

## Reference projects (study only)

The local, gitignored `Third Party Reference/` folder contains projects consulted for behaviour, UX and architecture. They are **not** dependencies and are not bundled:

| Reference | What it informed |
| --- | --- |
| AppUpdater | Update-check UX and verified download flow |
| Clock | Alarm/time UI and scheduling concepts |
| Hazel | Habit/streak presentation ideas |
| InnerTune | Local media library and playback patterns |
| NewPipeExtractor | Media metadata concepts (Mornie does not use YouTube extraction) |
| QuickTube | Media download UX concepts |
| `media` (Android media samples) | Media3/playback patterns |
| qralarm-android | QR-based alarm concept |
| ytdlnis | Media download UX concepts |
| zxing | QR encoding library and usage patterns |

No source files or assets from these projects were copied into Mornie. Their names and trademarks belong to their respective owners. If a future contribution adapts code from one of them, the contributor must record the source, licence and required notices here and in the source header.

## Design references

The **Ui and Reference** folder contains 20 PNG screens supplied by the project owner. It is local-only and gitignored. The implementation follows their palette, tone and component language but is not pixel-verified; see [DESIGN_GAPS.md](DESIGN_GAPS.md).

## Licence compliance notes

- Apache-2.0 libraries require preservation of notices; the APK includes their packaged licence metadata where the libraries provide it. A future release should add a generated open-source notices screen.
- The Nunito OFL text must remain in the repository and should be reachable from the in-app licences screen before a public release.
- GPL-3.0 requires corresponding source for distributed binaries. The public repository is the source of the test build.
- No Google Play Services, Firebase, advertising, analytics or crash-reporting SDK is present.

## Reporting a licensing issue

If you believe something is attributed incorrectly or included without permission, open an issue at:

`https://github.com/itzSNSR/Mornie-Alarm/issues`

Include the file and the licence you believe applies. The material will be removed or corrected promptly.
