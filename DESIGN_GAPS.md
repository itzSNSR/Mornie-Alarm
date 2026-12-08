# Design gaps

This document exists so the project does not pretend the implementation is pixel-identical to the reference designs. The supplied **Ui and Reference** folder contains flattened PNG screenshots, not the editable Figma file, tokens, components or illustration sources. The app was built from those images plus written requirements.

## What was available

- 20 PNG screens in `Ui and Reference/` (local-only, gitignored).
- A third-party reference folder for behaviour and code-pattern study only.
- No Figma component library, auto-layout values, colour styles, exportable mascots or icon set.
- No official dark-theme screens; Midnight is a derived palette.

## Gap summary

| Area | Reference intent | Implementation | Remaining gap |
| --- | --- | --- | --- |
| Layout | Soft cards on a warm cream canvas | 20 dp gutters, 26 dp cards, warm gradient background | Exact margins, card heights and section rhythm were estimated from screenshots |
| Colour | Warm yellow/peach/mint palette | Named tokens and three palettes derived from sampled colours | Sampled hex values may differ slightly from the Figma styles |
| Typography | Rounded friendly sans | Nunito with a full Material 3 scale | Exact sizes/weights per screen were approximated; no device visual comparison |
| Mascot | Illustrated character in several moods | Procedural Canvas mascot with expressions | Not the original illustration; shapes and proportions differ |
| Illustrations | Custom scene art | Material icons, gradients and simple shapes | No bespoke illustration assets are bundled |
| Icons | Likely custom rounded icons | Material Icons Extended | Visual language is close but not identical |
| Splash | Branded launch | Platform splash (API 31+) and a drawable background on older versions | No custom animated splash; not visually checked |
| Dark mode | Not supplied | Warm Midnight palette invented for the app | Cannot be “faithful” to a reference that does not exist |
| Widgets | In-app card style | Native RemoteViews with duplicated XML colours and platform font | Rounded cards approximate the UI; typography and spacing cannot match Compose exactly |
| Motion | Not specified in stills | Short fades and simple mascot states | No shared-element or bespoke motion matching the design |
| Responsive | Phone screenshots only | Portrait phone layouts | No tablet/foldable-specific composition; landscape not verified |
| Empty/loading/error states | Mostly absent from stills | Implemented per screen in the same visual language | Not compared against a reference |
| Accessibility | Unknown | 48 dp targets, font scaling, semantic roles | No TalkBack/contrast audit; several small-text warnings remain |

## Specific implementation choices

### Mascot

`MornieMascot` draws the character from Compose `Canvas` primitives (body, ears, face, blush, expression). This keeps the APK small and avoids copying reference art with unclear licensing, but it is an interpretation, not a reproduction. Mood changes are state-based; there is no frame animation.

### Surfaces and shadows

The reference uses soft, diffuse shadows. The implementation uses a 3 dp Compose shadow with warm ambient/spot colours in light mode and no shadow in dark mode. On some devices the shadow may look flatter than the reference.

### Colour accessibility

The muted text roles (`onSurfaceMuted`, `onSurfaceFaint`) and the sunshine accent were chosen for a warm look, not verified against WCAG AA on every background. The sunshine accent uses `onAccent` dark brown text to keep button labels legible. A full contrast audit is pending.

### Fonts

Only one Nunito file is bundled. If it is a static weight, Compose synthesises Light/Medium/SemiBold/ExtraBold; the result may look different from the reference’s true weights. The font licence is documented in [THIRD_PARTY_REFERENCES.md](THIRD_PARTY_REFERENCES.md), and the licence text should ship with the font before a public release.

### Widgets

The four widgets are native `RemoteViews`, deliberately not Glance, to keep update behaviour predictable and avoid a Compose runtime in the launcher process. Consequences:

- platform sans-serif instead of Nunito;
- limited shape/elevation control;
- no shared Compose components;
- appearance depends on launcher cell size and padding;
- not visually tested on a real launcher.

### Dark theme and auto theme

Midnight uses `#15151D`/`#23232E` with cream text and sunshine accents. It is not a simple inversion. The AUTO mode uses fixed hours (06:00/17:00/20:00), not sunrise/sunset, because the app is offline-first and does not request location.

### Localisation and text expansion

The UI is English-only (`resourceConfigurations += "en"`). Buttons and labels were written for English lengths. No RTL or German-style long-word layout pass has been done.

### Platform UI

Status/navigation bar colours are set through the theme; edge-to-edge behaviour and gesture-bar contrast were not checked on a device. The ringing activity uses lock-screen and turn-screen-on flags, but OEM rendering is unverified.

## What would close the gaps

1. Obtain the editable Figma file and export tokens, components, mascot vectors and icons with a compatible licence.
2. Compare every screen side-by-side at a defined phone size and record diffs.
3. Replace procedural mascot art with properly licensed vectors.
4. Add a dark-theme design, rather than deriving it.
5. Define widget layouts for 2×2, 4×2 and 4×4 sizes and test on two launchers.
6. Run a contrast and TalkBack audit; fix `SmallSp` and nested-weight warnings.
7. Add tablet/foldable layouts and a large-font pass.
8. Add localisation with RTL and pseudo-locale testing.

Until then, the honest description is: **the implementation follows the references’ palette, tone and component language, but it is not pixel-verified against them.**
