# Design system

Mornie’s visual language is warm, soft and quiet: cream paper, rounded shapes, a friendly mascot and colour used as a gentle signal rather than decoration. The implementation lives in `ui/theme` and `ui/components`; this document describes what is actually in the code.

The original visual direction came from the supplied **Ui and Reference** Figma screenshots. Those folders are local-only and are not bundled. Where the implementation had to approximate a flattened reference, [DESIGN_GAPS.md](DESIGN_GAPS.md) records it.

## Principles

1. **Calm before loud.** Large type, generous spacing and low-contrast surfaces; only alarms and destructive actions use strong colour.
2. **Round and tactile.** Cards use 26 dp corners, small cards 20 dp, controls are pills. Shadows are warm and soft in light mode, absent in dark mode.
3. **One clear action.** Each card or ringing screen has an obvious primary action; secondary actions are quieter.
4. **Warm dark mode.** Midnight is a warm charcoal, not pure black, with cream text and sunshine accents.
5. **Motion is optional.** Transitions are short fades; a reduced-motion flag and font-scale setting are available.

## Colour tokens

Defined in `ui/theme/Color.kt`.

| Token | Hex | Role |
| --- | --- | --- |
| Cream | `#FFF5E6` | Default light background |
| CreamDeep | `#F6E7D2` | Warm tonal fill |
| Sunshine | `#FFD166` | Primary brand yellow |
| SunshineDeep | `#F0B24A` | Accessible accent on cream |
| Peach | `#FFAB91` | Secondary / sunset accent |
| PeachDeep | `#F08A6C` | Sunset accent |
| Mint | `#B9DFC5` | Success / habit tint |
| MintDeep | `#8DC9A6` | Success border |
| Lavender | `#C8B6FF` | Focus / tertiary |
| LavenderDeep | `#A88BF5` | Focus accent |
| Midnight | `#15151D` | Dark background |
| Charcoal | `#23232E` | Dark surface |
| Brown | `#594439` | Primary text on cream |
| BrownSoft | `#7A6558` | Muted text on cream |
| Paper | `#FFFFFF` | Light card surface |
| Rose | `#E57373` | Error fill |
| Leaf | `#5E9C76` | Success text |

### Palettes

`MorniePalette` exposes semantic roles rather than raw colours:

`background`, `backgroundAlt`, `surface`, `surfaceAlt`, `surfaceElevated`, `onSurface`, `onSurfaceMuted`, `onSurfaceFaint`, `outline`, `navSurface`, `accent`, `onAccent`, `sunshine`, `peach`, `mint`, `lavender`, `danger`, `success`, `warningSurface`.

| Palette | Background | Surface | Text | Accent |
| --- | --- | --- | --- | --- |
| Sunshine | `#FFF5E6` | white | `#594439` | `#F0B24A` |
| Sunset | `#FFF1E8` | white | `#594439` | `#F08A6C` |
| Midnight | `#15151D` | `#23232E` | `#F6EFE7` | `#FFD166` |

The user can override the accent with sunshine, peach, mint or lavender. In the dark palette the on-accent text is forced dark so the accent remains readable.

### Theme modes

`ThemeMode`: `SYSTEM`, `SUNSHINE`, `SUNSET`, `MIDNIGHT`, `AUTO`.

- `SYSTEM` follows the system dark setting.
- `AUTO` follows a fixed local schedule: sunshine 06:00–17:00, sunset 17:00–20:00, midnight after 20:00 and before 06:00. The schedule is editable in code via `ThemeSchedule`; it never uses the network or sunrise data.
- Theme resolution is a pure function covered by the UI path; it is not currently unit-tested.

## Typography

One family: **Nunito** (`res/font/nunito.ttf`), referenced for Light, Normal, Medium, SemiBold, Bold and ExtraBold weights. If the bundled font is a static instance, Compose synthesises unavailable weights; this has not been visually checked on device.

`MornieTypography` (sp):

| Style | Weight | Size / line | Tracking |
| --- | --- | --- | --- |
| displayLarge | ExtraBold | 64 / 68 | −1.5 |
| displayMedium | ExtraBold | 48 / 54 | −1.0 |
| displaySmall | Bold | 38 / 44 | −0.5 |
| headlineLarge | Bold | 32 / 38 | 0 |
| headlineMedium | Bold | 26 / 32 | 0 |
| headlineSmall | Bold | 22 / 28 | 0 |
| titleLarge | Bold | 20 / 26 | 0 |
| titleMedium | SemiBold | 17 / 23 | 0 |
| titleSmall | SemiBold | 15 / 20 | 0 |
| bodyLarge | Normal | 17 / 24 | 0 |
| bodyMedium | Normal | 15 / 21 | 0 |
| bodySmall | Normal | 13 / 18 | 0 |
| labelLarge | Bold | 15 / 20 | 0 |
| labelMedium | SemiBold | 12 / 16 | 0.4 |
| labelSmall | SemiBold | 11 / 14 | 0.6 |

The in-app font-scale setting multiplies size and line height by `0.8–1.4`. It does not change the app’s layout breakpoints; large-font layouts are not device-tested.

## Shape, spacing and elevation

| Token | Value | Use |
| --- | --- | --- |
| `CardShape` | 26 dp rounded | Standard cards, dialogs |
| `SmallCardShape` | 20 dp rounded | Compact cards, sheets |
| `PillShape` | 50% | Buttons, chips, badges, toggles |
| `ScreenPadding` | 20 dp | Horizontal screen gutter |
| Card content padding | 18 dp | Default `MornieCard` |
| Setting row min height | 56 dp | Tappable settings |
| Minimum tap target | 48 dp | `MinimumTapTarget` helper |

Additional local radii seen in screens: 14, 18, 22, 24, 28 and 32 dp for specific surfaces. Cards use a 3 dp ambient/spot shadow in light mode; dark mode removes the shadow and relies on surface contrast.

## Components

Implemented in `ui/components`:

- `MornieBackground` — vertical cream/midnight gradient with a soft light direction.
- `MornieScaffold` — transparent scaffold with safe-drawing insets.
- `MornieCard` / `MornieSectionCard` — rounded surface, optional click, border and custom padding.
- `PillButton` — filled, tonal, outline and text styles.
- `MornieSwitch` — custom track/thumb colours per palette.
- `SettingRow` / `ValueRow` — icon, title, subtitle, value and chevron patterns.
- `SectionHeader` — title plus optional text action.
- `ScreenTitle` — large back-title block.
- `MornieTextField` — rounded input with label and error.
- `MornieDialog` — rounded confirmation surface.
- `NumberStepper` — −/+ numeric control with bounds.
- `InlineChoiceRow` — segmented pill choices.
- `DayToggleRow` — weekday selector using the Monday-bit mask.
- `TimeCard` — big time display for editors and the ringing screen.
- `ProgressPill` — rounded linear progress.
- `MornieBadge` — small status pill.
- `InlineError` — error text with retry.
- `MornieBottomBar` — five destinations plus More; hides on detail screens.
- `MornieMascot` — procedural Canvas mascot with expressions.

Icons are Material Icons Extended; no bespoke icon font is bundled.

## Motion

- Navigation enter/exit: fades of 220 ms and 160 ms; pop fades of 200/160 ms.
- `LocalReducedMotion` is provided by the theme and available to screens; not every animation currently reads it.
- The mascot uses simple Canvas states rather than Lottie or video.
- No custom spring choreography or shared-element transitions are implemented.

Motion has not been reviewed for vestibular safety on a device.

## Widget styling

Widgets use native `RemoteViews`, so they cannot use Compose tokens directly. Colours are duplicated in `res/values/colors.xml` and `res/values-night/colors.xml`, with rounded `drawable` backgrounds and the same cream/sunshine/midnight intent. Widget typography uses the platform sans-serif, not Nunito, because remote views cannot reliably load an app font.

This is the largest visual gap; see [DESIGN_GAPS.md](DESIGN_GAPS.md).

## Accessibility

Implemented:

- 48 dp minimum tap target helper.
- Semantic roles on clickable cards and buttons.
- Content descriptions on icon-only controls where added.
- Font scaling inside the app.
- Light and dark palettes with muted text roles.
- No colour-only state for switches (track + thumb both change).

Not verified:

- TalkBack traversal and labels.
- Contrast ratios for every muted/faint pairing.
- Large-font and display-zoom layouts.
- Reduced-motion behaviour across all screens.
- Landscape, tablet and foldable layouts.
- Lint reports 6 `SmallSp` and 6 `NestedWeights` warnings; these are not claimed as fixed.

## Usage rules

1. Use semantic palette roles, not raw `Color(...)`, in new UI.
2. Use `MornieCard`/`PillButton` instead of raw Material surfaces/buttons unless a screen needs a deliberate exception.
3. Keep one primary action per card; destructive actions use `palette.danger` and a confirmation.
4. Do not introduce a second font family without updating this document and the licences.
5. Check both Sunshine and Midnight when adding a component.
6. Do not describe a visual change as matching the reference unless it was compared on a device.
