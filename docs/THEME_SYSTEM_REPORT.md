> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../README.md](../README.md) and
> [../CHANGELOG.md](../CHANGELOG.md) for IronPulse 5.0.0.

# IronPulse Four-Theme System — Implementation Report

Date: 3 November 2026
Workspace: `A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`
Branch: `main` at `abbc5b3` (all theme work remains uncommitted)

## Result

IronPulse now supports four complete, app-wide themes:

| Theme | Storage key | Character |
|---|---|---|
| IronPulse | `ironpulse` | Original dark-blue identity, preserved value for value |
| Dark | `dark` | Neutral charcoal surfaces with the same accent language |
| Light | `light` | Complete light interface with dark, readable text |
| AMOLED Dark | `amoled` | True `#000000` primary backgrounds with stepped-up surfaces |

The theme selector lives at the top of Settings → Preferences, applies immediately, persists across
restarts, and defaults to IronPulse. Liquid Glass remains an independent toggle and works in every
theme. No commits, pushes, releases or signing changes were made.

## 4.3.0 accent update

IronPulse 4.3.0 adds an accent override on top of this palette system. `AccentPreset` and
`AccentColors` in `Color.kt` define the eight presets, HEX parsing, WCAG contrast handling and the
default sentinel. `AppPalettes.forMode(mode, accent)` and `AppPalette.withAccent()` replace only
`accentPrimary`; `ThemeRuntime` and the Material `ColorScheme` then propagate it to the existing
`ElectricCyan` getters and every Material control. `MyApplicationTheme(themeMode, accentColorHex)`
reads the persisted `accent_color` DataStore value. The Settings section and custom picker live in
`SettingsScreen` and `AccentColorPickerDialog`; the picker synchronizes a hue ring,
saturation/brightness square, HEX field and R/G/B fields. The accent is also included in the
allowlisted `.ironpulse` preference backup. This update adds no Room migration and leaves semantic
colors, surfaces and the Liquid Glass implementation unchanged.

## Architecture

### One palette, four values

`app/src/main/java/com/example/ui/theme/Color.kt` now contains:

- `ThemeMode` — the four modes, stable storage keys, display names and descriptions.
- `AppPalette` — one immutable semantic palette with background, surface, border, text, accent,
  danger, content-on-accent, scrim and feedback roles.
- `ChartPalette`, `HeatmapPalette`, `MusclePalette` and `GlassPalette` — nested token groups for
  custom-drawn graphics and the Liquid Glass lens.
- `AppPalettes.ironPulse`, `.dark`, `.light`, `.amoled` — the four complete values.
- `ThemeRuntime.palette` — snapshot-backed global palette state.
- `LocalAppPalette` — composition-local access for new code.
- Dynamic legacy getters (`DarkBg`, `DarkSurface`, `TextWhite`, `ElectricCyan`, …) so the existing
  2,400+ call sites resolve through the selected palette without a mass rename.

`app/src/main/java/com/example/ui/theme/Theme.kt` builds the Material `ColorScheme` from the active
palette and applies it through `MyApplicationTheme(themeMode)`. Material fixed color roles were
removed because Compose BOM `2024.09.00` does not support them.

### Persistence and selection

- `UserPreferencesRepository` stores `THEME_MODE`, exposes `AppSettings.themeMode`, `themeModeFlow`
  and `setThemeMode`.
- Unknown or missing values fall back to `ThemeMode.IRONPULSE`.
- `MainViewModel` exposes `themeMode` as a dedicated `StateFlow`; unrelated setting changes do not
  reset it.
- `MainActivity` collects the flow and wraps the app in `MyApplicationTheme`, so the whole tree
  recomposes immediately.
- `SettingsScreen` contains the `ThemeSelector` dropdown with all four modes, descriptions and a
  selected check. Test tags: `settings_theme_selector`, `settings_theme_menu`,
  `settings_theme_item_<storageKey>`.

### Migration highlights

- Replaced the single static dark palette with four semantic palettes.
- Added `OnAccent` for content on cyan/green/amber surfaces and `OnDanger` for content on FireRed
  surfaces. This preserves Light-theme contrast where the old code used `DarkBg` as foreground.
- Migrated chart paints, heatmap intensity levels, muscle-map fills/outlines, Liquid Glass panel and
  lens tokens, dialog scrims, navigation press washes and custom-exercise overlays.
- Converted static top-level color/border caches to getters or palette-keyed values, including
  `SheetSurface`, workout badge backgrounds, auto-save flash colors, muscle constants,
  `ExerciseCardBorder` and `ExerciseButtonBorder`.
- Kept intentional non-theme literals only where the content is media or brand: the avatar cropper’s
  black canvas, black exercise-media overlays, the home-widget photo gradient, and the YouTube reds
  in the support card.

## Verification

### Code-level

- Audited 104 Kotlin files; 41 reference theme colors and 2,424 color references were routed through
  the centralized palette.
- No `MaterialTheme.colorScheme` usages remain.
- No cached theme-color constants remain outside `ui/theme`.
- No theme conditionals remain in UI components outside the theme package; components read semantic
  roles instead.
- Light-theme pixel audit found zero IronPulse dark-blue surface pixels after the border-cache fix.
- AMOLED uses `#000000` for primary large backgrounds; cards and elevated surfaces use `#101010`,
  `#141414` and `#1A1A1A` so they remain distinguishable.

### Build

Command:

```
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
```

Result: **success**.

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Size: **31,702,493 bytes**

### Automated

- **617 tests across 67 classes**, 0 failures, 0 errors, 0 skipped.
- New `ThemePreferencesTest` (4 tests) covers:
  1. DataStore round-trip for every theme mode.
  2. Theme selection and Liquid Glass are independent.
  3. Unknown keys fall back to IronPulse.
  4. The four palettes are complete and distinct, including AMOLED true black.
- Lint: **0 errors, 70 warnings**.

### Visual

Verified on AVD `ipwork`, `emulator-5556`, 1080×2400 at 420 dpi.

| Theme | Screens and components seen |
|---|---|
| IronPulse | Home, Exercises, Progress, Profile, AI Coach, Settings, muscle map, chart, heatmap, active workout, exercise detail dialog, theme menu, startup update dialog, Liquid Glass lens |
| Dark | Home, Exercises, Progress, Profile, AI Coach, Settings, muscle map, chart, Liquid Glass lens; theme survived a force-stop/relaunch |
| Light | Home, Exercises, Progress, Profile, AI Coach, Settings, Workout History, Saved Routines, Create Routine, exercise detail dialog, theme menu, muscle map, chart; zero IronPulse surface pixels |
| AMOLED Dark | Home, Exercises, Progress, Profile, AI Coach, Settings, muscle map, chart, Liquid Glass lens; primary backgrounds measured `#000000` |

Additional visual checks:

- **Liquid Glass lens:** active in all four themes. Diff bounding box `(661,2175,1015,2384)`;
  34,850–37,941 changed pixels per theme.
- **Glass independence:** disabled in AMOLED, remained disabled after switching to Light, then
  re-enabled.
- **Persistence:** selected theme and app data survived a full force-stop and relaunch.
- **State preservation:** switching themes kept Settings scroll position, navigation state and
  workout data intact.
- **Navigation and animation:** bottom-bar indicator, icon/label transitions and lens press feedback
  retained.
- **Reduced motion:** lens snapping behavior retained from the Liquid Glass work.

## Caveats and scope

- Visual verification covered the main screens and key shared components in all four themes. Rare
  flows such as onboarding, the install-permission prompt, some confirmation sheets and some
  date/time pickers were source-migrated but not individually re-exercised. The checklist marks
  those rows **Migrated** rather than **Verified**.
- Verification was emulator-based this pass; a physical-device smoke test is still recommended.
- The workspace was already dirty before this work and remains uncommitted by design.
- The remaining raw color literals are intentional media/brand values, not theme surfaces.

## Artifacts

- Migration and verification record: `docs/THEME_MIGRATION_CHECKLIST.md`
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (31,702,493 bytes)
- Themed APK copy for device testing: `C:\Users\Ivan\Desktop\IronPulse-Themes-debug.apk`
  (31,702,493 bytes, SHA-256 `144D4FD41653878CFE4784799692762525392EFB00BB5E9B33946D0B97C14E26`)
- Pre-theme APK copy: `C:\Users\Ivan\Desktop\IronPulse-LiquidGlass-current-debug.apk`
  (28,996,040 bytes, SHA-256 `8E6BA798BD6D9835C9FE36D05A06C641E368FDFAE0FFB9707CD1E36B6239ACE2`).
  The original Desktop copy disappeared after a server restart; this copy was rebuilt with
  `:app:assembleDebug` from the verified pre-theme backup `Liquid Glass addition 3.0.0-dev`.
  It was installed on the emulator and confirmed to launch without the Theme selector; the themed
  APK was reinstalled afterward. The backup itself was not modified.
- Verified source backup (untouched): `A:\Projects\Archive\Backups\IronPulse\Liquid Glass addition 3.0.0-dev`
- The emulator was returned to the default **IronPulse** theme at the end of the pass.

## Suggested next steps

1. Smoke-test the debug APK on a physical device, especially onboarding and install-permission
   flows.
2. Review the 70 lint warnings when convenient; none are errors.
3. Commit the theme work when you are satisfied, then tag/publish through your normal release
   process.
