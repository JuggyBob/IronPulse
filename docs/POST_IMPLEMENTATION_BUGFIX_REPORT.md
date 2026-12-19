> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../README.md](../README.md) and
> [../CHANGELOG.md](../CHANGELOG.md) for IronPulse 5.0.0.

# IronPulse 3.0.0 — Post-Implementation Bug Fix Report

Date: 3 November 2026

## 1. Backup path and verification

Created before any source change:

`A:\Projects\Archive\Backups\IronPulse\IronPulse 3.0.0-post-implementation-bugfix-backup`

Verified:

- **1,049 files**
- **14,290,374 bytes**
- `.git` included
- Key hashes match the working tree: `MainActivity.kt`, `LiquidGlass.kt`, `WorkoutStreakCard.kt`, `HomeWidgetManagerSheet.kt`, `ActivityHeatmapCard.kt`, `SettingsScreen.kt`, `app/build.gradle.kts`
- Existing backups were not modified.

## 2. Progress heatmap — root cause and fix

**Root cause:** the empty-cell fill was effectively identical to the card surface in Dark and AMOLED:

| Theme | Card surface | Old empty cell |
|---|---|---|
| IronPulse | `#161B22` | `#1B2026` |
| Dark | `#1E1E1E` | `#1F1F1F` |
| Light | `#FFFFFF` | `#EBEDF0` |
| AMOLED | `#101010` | `#111111` |

Dark and AMOLED were one RGB level apart, so the empty squares disappeared. The progress grid also had no border on ordinary cells; only “today” had one.

**Fix:**

- Raised empty fills: IronPulse `#1F252D`, Dark `#2A2A2A`, Light `#EBEDF0`, AMOLED `#1A1A1A`.
- Added a 1dp border to every progress heatmap cell; empty cells get a stronger border than active cells.
- Added the same border to the legend cells.
- Left the low/medium/high/max activity values and every data calculation unchanged.
- Added a palette test requiring at least 20 RGB levels of separation between the empty fill and the card surface in every theme.

**Verification:** empty cells are visible in IronPulse, Dark, Light and AMOLED. Visually checked with 0 sessions, the original sparse data, and a temporary 47-session dense dataset. Active intensity levels remained distinct. The original database was restored (2 sessions, 2 sets, 367 schedule rows).

## 3. Profile → Settings highlight — root cause and fix

**Root cause:** the dock derives its selected index from `currentRoute`, but Settings is a pushed detail route and is not one of the five tab routes. `indexOfFirst` returned `-1`, so the indicator disappeared.

**Fix:** added a pure `Screen.selectedTabRoute(route)` mapping. Settings maps to Profile for selection only:

- Navigation callbacks still compare the real route.
- Settings remains a normal back-stack entry.
- Back returns to Profile with its state intact.
- Profile is the only Settings entry point in the current app.

Added `NavigationSelectionTest` for Settings and ordinary tab routes.

## 4. Drag-to-navigate Home — root cause and fix

Two separate causes were found:

1. **Stale callback capture.** The dock’s `pointerInput(Unit)` block was created on the first composition and kept capturing the original route (Home) and its `navigate` callback. Releasing over Home later called `onSelect(Home)`, which compared against the stale “Home” and did nothing. Every other tab worked because its route differed from the initial route.
2. **Lens-scaled hit bounds.** Item bounds were measured after the lens `graphicsLayer` magnified the items. The Home item’s measured bounds grew from ~203px to ~256px and overlapped Profile, so hit-testing used the wrong geometry.

**Fix:**

- `rememberUpdatedState(onSelect)` supplies the latest navigation callback to the long-lived gesture block.
- `onGloballyPositioned` now observes each tab slot before the `graphicsLayer`, keeping hit regions at their true layout bounds.
- Release still uses the final pointer position and measured item bounds; outside/cancel releases remain non-navigating.

**Verification:** Profile → drag to Home → release opens Home. Home → drag to Profile works. Release outside the dock stays on the current tab. Normal taps still work.

## 5. Customize Home readability — root cause and fix

**Root cause:** the ModalBottomSheet used a transparent container plus the decorative glass body (0.64–0.80 alpha). That is appropriate for a small floating control, not a long list of labels and buttons. Home text showed through the sheet.

**Fix:**

- Added a `contentHeavy` variant to `Modifier.liquidGlass`, using a 0.94–0.98 body with restrained tint/sheen.
- The Customize Home sheet now uses an opaque `DarkSurface` container as its baseline, with the glass chrome on top.
- The sheet window itself hides system bars while Fullscreen Mode is enabled, so opening the sheet does not break immersive mode. This is gated by the persisted fullscreen setting.
- Existing cards, selection indicators and controls inside the sheet are unchanged.

**Verification:** IronPulse, Dark, Light and AMOLED, with the full nine-widget Home page. Text is readable, Home content no longer bleeds through, and the sheet remains visually distinct from the page. Fullscreen-on sheet keeps both system bars hidden; fullscreen-off sheet shows them as expected.

## 6. Fullscreen and top spacing — root cause and fix

**Root cause:** the root reserved `WindowInsets.displayCutout.top`, which on the test device is the full **128px** safe rectangle. The actual punch-hole path ends at **97px**. On top of that, every main page added a 16dp top content padding, so content started at about **170px**.

**Fix:**

- Added `fullscreenCutoutInsets()` in `MainActivity.kt`.
- On API 33+, it reads the actual `DisplayCutout.cutoutPath` bounds. For a top cutout, the path’s bottom (97px) is used as the top reserve; a side/waterfall path cannot become a giant top padding.
- Older APIs keep the platform safe top inset.
- Page top padding was reduced from 16dp to 8dp on Home, Progress, Profile, Settings, AiCoach and Create Routine.
- Non-fullscreen still uses `WindowInsets.safeDrawing`; fullscreen uses the measured cutout inset.
- System bar policy remains unchanged: fullscreen hides both bars, normal mode shows both.

**Result on the test device:** Home header moved from y≈170 to **y≈118**, with the content still 21px below the physical camera cutout. Progress, Profile and Settings use the same inset. The cutout strip is painted with the page background rather than being an unexplained black band.

**Verification:** fullscreen on/off applied immediately, survived force-stop/relaunch in both states, and no duplicate top padding was observed. The mode was checked with gesture navigation; the previous round also verified three-button navigation.

## 7. Files changed

Main:

- `app/src/main/java/com/example/MainActivity.kt`
- `app/src/main/java/com/example/ui/components/ActivityHeatmapCard.kt`
- `app/src/main/java/com/example/ui/theme/Color.kt`
- `app/src/main/java/com/example/ui/components/LiquidGlass.kt`
- `app/src/main/java/com/example/ui/components/HomeWidgetManagerSheet.kt`
- `app/src/main/java/com/example/ui/screens/HomeScreen.kt`
- `app/src/main/java/com/example/ui/screens/ProgressScreen.kt`
- `app/src/main/java/com/example/ui/screens/ProfileScreen.kt`
- `app/src/main/java/com/example/ui/screens/SettingsScreen.kt`
- `app/src/main/java/com/example/ui/screens/AiCoachScreen.kt`
- `app/src/main/java/com/example/ui/screens/CreateRoutineScreen.kt`

Tests:

- `ThemePreferencesTest.kt` — empty heatmap/card contrast in every theme.
- `NavigationSelectionTest.kt` — Settings retains Profile; normal tabs unchanged.

Documentation:

- `docs/POST_IMPLEMENTATION_BUGFIX_CHECKLIST.md`
- `docs/POST_IMPLEMENTATION_BUGFIX_REPORT.md`

## 8. Build and test results

```
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
```

**BUILD SUCCESSFUL**

- **639 tests across 71 classes**
- **0 failures, 0 errors, 0 skipped**
- Lint: **0 errors, 70 warnings**
- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Size: **30,738,808 bytes**
- SHA-256: `370E4D24AE94E6DDD38B5B1D03FDFC71735C783F1683439BAD7294A01EE2C849`

A unit-test rerun (`--rerun-tasks`) was also performed successfully; a non-fatal KSP/AWT warning appeared in the Gradle console but did not affect the test result.

## 9. Visual verification performed

Device: AVD `ipwork`, `emulator-5556`, 1080×2400, API 36, 128px punch-hole cutout.

- Progress heatmap: IronPulse, Dark, Light, AMOLED; empty, sparse and dense data.
- Profile → Settings: Profile highlight preserved; back returns to Profile.
- Liquid Glass drag: Profile → Home, Home → Profile, outside release.
- Customize Home: IronPulse, Dark, Light, AMOLED; full nine-widget page; fullscreen and non-fullscreen sheet.
- Fullscreen: on/off immediate; persistence across restart; bars hidden/visible; sheet-window bars.
- Top spacing: Home y≈118 (previously ≈170); Progress, Profile and Settings share the same inset.
- Final state: IronPulse theme, Fullscreen Mode on, Liquid Glass on, Home dashboard.

## 10. Remaining limitations

- On API <33 the platform safe cutout inset is still used; the exact cutout-path reduction is only available from API 33+.
- Cutout verification used the emulator’s punch-hole shape, not every physical notch/camera configuration.
- The dense/empty heatmap checks were performed with a temporary database swap; the original database was restored and verified at 2 sessions / 367 schedule rows.
- Other dialog windows (About/update/confirmation dialogs) were not separately reworked for immersive system-bar behavior; the Customize Home sheet was fixed because it was the reported popup.
- The workspace remains uncommitted and retains pre-existing changes.

## 11. Repository and release directory status

- Work was performed only in `A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`.
- `A:\Projects\Active\IronPulse\GithubRelease` was not modified, built from, or copied into.
- Nothing was committed, pushed, or published.
- The working tree remains dirty with the pre-existing changes plus this bug-fix round.
