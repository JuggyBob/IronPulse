> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../README.md](../README.md) and
> [../CHANGELOG.md](../CHANGELOG.md) for IronPulse 5.0.0.

# IronPulse 3.0.0 — Implementation Report

Date: 3 November 2026

## 1. Working directory

Work was done exclusively in:

`A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`

Verified before changes:

- Git root: `A:/AIHarnessProjects/OpenCode/IronPulse-Release-1.2.1`
- Remote: `https://github.com/JuggyBob/IronPulse.git`
- Branch: `main`, HEAD `abbc5b3`
- 85 pending changes already existed before this round; they were preserved.
- `A:\Projects\Active\IronPulse\GithubRelease` was not modified, built from, or copied into.

## 2. Backup location and verification

Two independent backups were created before any source change:

- `A:\Projects\Archive\Backups\IronPulse\IronPulse 3.0.0 Themed-LiquidGlass`
- `A:\Projects\Archive\Backups\IronPulse\IronPulse 3.0.0-pre-workout-streaks-backup`

Both contain 1,041 files and 14,170,209 bytes, including `.git`, source, resources and `local.properties`. Key source/config hashes match the working tree, including `Color.kt`, `Theme.kt`, `MainActivity.kt`, `LiquidGlass.kt`, `SettingsScreen.kt`, `UserPreferencesRepository.kt`, `MainViewModel.kt` and `app/build.gradle.kts`. Build artifacts, `.gradle`, `.tmp`, `.idea` and APK files were excluded. Neither backup was modified afterward.

## 3. Root causes found in Liquid Glass

Four separate causes, not one opacity problem:

1. The dock lived in `Scaffold.bottomBar`. Scaffold reserved a full-width, page-coloured strip under it, so the glass could never sit over the page content.
2. The glass panel body used a near-opaque vertical gradient (`0.84–0.92` alpha). Even if a backdrop had been sampled, this body would have covered it.
3. The implementation had no backdrop capture at all; the source comment explicitly described layered gradients as a substitute for real blur.
4. `detectLiquidGlassLensGesture` discarded the release position and only called `onEnd()`, so the lens could dismiss but could not navigate to the item under the finger.

## 4. Backdrop blur implementation and compatibility

`Modifier.liquidGlassBackdrop` in `ui/components/LiquidGlass.kt` now:

- Wraps the `NavHost` content.
- Draws the page normally.
- Records a second copy of the page into a Compose `GraphicsLayer` (`obtainGraphicsLayer()` + `record`).
- Sets `BlurEffect` (14dp radius, clamp edge treatment) on that layer.
- Clips the layer to the dock's rounded rectangle and draws it in place.

This is genuine sampling of the content behind the dock, not foreground `Modifier.blur` and not a gradient. The important implementation detail is that the RenderEffect must remain set when the frame's display list executes; resetting it immediately after `drawLayer()` makes both copies unblurred. The final code keeps the effect set on the captured layer.

Compatibility:

- **Android 12 / API 31+:** real RenderEffect backdrop blur.
- **API 24–30:** `liquidGlassBackdrop` is intentionally a no-op; the dock falls back to the translucent glass panel. This limitation is documented rather than hidden behind a fake blur.

The glass body was also reduced from 0.84–0.92 alpha to 0.42/0.50/0.58 for the blurred dock, with restrained tint, sheen, inner rim, border and shadow.

## 5. Release-to-navigate

`detectLiquidGlassLensGesture` now receives `onStart(Offset)`, `onMove(Offset)`, `onRelease(Offset)` and `onCancel()`.

- The final pointer position is captured before the gesture state is cleared.
- The up event is consumed so the item under the finger cannot also fire a normal click.
- The release point is converted to root coordinates and hit-tested against each item's measured `boundsInRoot()`.
- `LiquidGlassLens.itemIndexAt` returns null for a release between items, outside the dock, or above/below it.
- A cancelled gesture calls `onCancel()` and never navigates.
- Normal taps still reach the existing `selectable` items.

Verified by holding Home, moving to Profile and releasing: Profile opened. Normal tap on Exercises still works.

## 6. Fullscreen setting and default behaviour

Added:

- DataStore key `fullscreen_mode`.
- `AppSettings.fullscreenEnabled`, `fullscreenEnabledFlow`, `setFullscreenEnabled`.
- `MainViewModel.fullscreenEnabled` and its setter.
- Settings → Preferences → **Fullscreen Mode** switch (tag `settings_fullscreen_mode`), default **on**.

`MainActivity.setFullscreenMode(enabled)`:

- Enabled: hides status and navigation bars, allows short-edge cutout rendering, and keeps transient swipe reveal.
- Disabled: shows both system bars and sets the default cutout mode.
- Reapplied on window focus.
- Applied immediately from a `LaunchedEffect` in the Compose root.

Verified both states, persistence across force-stop/relaunch, gesture navigation and three-button navigation.

## 7. Display cutout and inset handling

- Fullscreen: the Compose root pads `WindowInsets.displayCutout`, so the emulator's 128px punch-hole cutout never covers content. The page background now fills the cutout strip.
- Not fullscreen: the root pads `WindowInsets.safeDrawing`, covering status bar, navigation bar, cutout and waterfall insets.
- The old `consumeWindowInsets`/Scaffold dead-band workaround was removed.
- The floating dock is inside the same inset container, so it stays above a visible system navigation bar but uses the full edge in immersive mode.

## 8. Routine Generator formatting correction

Root cause: the day-count row used `FilterChip`s with equal weights, but the chip's internal start/end padding plus a `fillMaxWidth` label squeezed “3 Days” until it clipped. The fix replaces the chips with equal `Surface` segments:

- `selectable` with `Role.RadioButton`.
- `heightIn(min = 54.dp)` rather than a fixed height.
- Centred value (`3`–`7`) and unit (`days`) lines.
- Selected green / unselected surface + border using the existing palette.
- Vertical padding so large font scales can grow the tile instead of clipping.

Verified all 3–7 options at normal scale and at 1.5× font scale.

## 9. Rest-duration indicators and precedence

The existing effective value is `RoutineExerciseItem.restSeconds`, stored per routine entry in `exercisesJson`. There is no separate routine-wide rest field in the current model; the routine entry is the effective unit. The active workout already reads this exact field when a set is ticked.

Saved-routine rows now show a compact amber tag, for example:

`4 sets x 6 reps` `⏱ Rest 1m 30s`

- Tag is omitted when `restSeconds == 0`.
- Duration formatting: `45s`, `2m`, `1m 30s`.
- The tag uses the same theme roles as the rest of the row.
- Editing/serializing the routine preserves the value (JSON round-trip test).
- Active workout test: a 90s default started the timer at `01:27` after a tick, matching the displayed `1m 30s`.

## 10. Workout streak rules

A scheduled workout day counts when:

- A `ScheduledWorkoutDay` row exists for that date with `exerciseCount > 0`.
- A completed session is linked to that date through `plannedDate`/`plannedDateKey`.
- The session contains at least one completed set.

Rules:

- Rest days do not break or advance the streak.
- An unscheduled workout on a rest day never repairs a missed planned day.
- A planned day that passes without a linked finished session is missed and resets the current streak.
- Today's unfinished planned day is **pending**, not missed.
- Two sessions on the same planned date count once.
- Current streak is consecutive completed planned days; best streak is the maximum ever seen.
- One planned workout per weekday is supported by the current schedule model. Multiple planned sessions on one date are not supported; if two completions occur, the date still counts once.
- Historical days before this feature have no materialized plan rows and are treated as untracked, not retroactively missed.

Completion rule is deliberately documented: a linked finished routine session with at least one completed set. Finishing a routine already saves only completed sets; an abandoned session is never persisted.

## 11. Data model and persistence

Room version 14.

New/changed data:

- `WorkoutSession`: `routineId`, `routineWeekday`, `plannedDate`, `plannedDateKey`.
- New `ScheduledWorkoutDay` table: one row per date, `dateStart`, timezone-stable `dateKey` (`yyyyMMdd`), routine, weekday, day title, exercise count.
- `ActiveRoutineWorkoutState` and `WorkoutDraft`: `plannedDateKey`.
- `LocalDateKey`: timezone-stable key conversion, day arithmetic, week start and ISO weekday.

Migrations:

- `12 -> 13`: session link columns + schedule table.
- `13 -> 14`: `dateKey` and `plannedDateKey`.

Schedule materialization:

- On active routine changes, today and the future are replaced from the parsed week; past rows are untouched.
- Rest days are materialized with `exerciseCount = 0`.
- `delete app data` clears the schedule table.

## 12. Streak widget and heatmap

- New built-in `HomeWidget.STREAK`, default visible.
- Appears in the widget manager as “Workout Streak” with Remove/Up/Down.
- Shows current streak, best streak, ALIVE/BROKEN/NO PLAN/PENDING status, a 12-week heatmap, a legend, and an At-a-Glance column (Done, Missed, Best, Next).
- Heatmap statuses: completed (green), missed (red), rest (neutral), pending (amber outline), future (dim), untracked (dark).
- Today's cell is outlined.

## 13. Alive and burnt-out fire

- Alive: three layered Canvas flame paths, warm palette colours, subtle sway/lift, embers, and an ambient glow.
- Burnt-out: static ash mound, muted grey smoke curls and faint red embers; no flame animation.
- Reduced-motion: static alive flame; two screenshots at animator scale 0 were identical.
- Alive animation: two screenshots 600ms apart differed in the flame region (938 pixels changed).

## 14. Theme compatibility

All new components use the central semantic palette; no new hardcoded theme palettes were introduced.

Visually checked:

- IronPulse: Home, streak widget, floating dock, Settings, routine generator, saved-routine rest tag.
- Dark: Home, streak widget, dock, Settings, routine generator.
- Light: Home, streak widget, dock, heatmap and cards.
- AMOLED: true `#000000` primary background, distinguishable `#101010`/`#1A1A1A` surfaces, streak widget and dock.

The dock blur samples the live theme content, so the glass remains coherent in all four looks.

## 15. Files modified and created

Created:

- `app/src/main/java/com/example/data/model/LocalDateKey.kt`
- `app/src/main/java/com/example/data/model/WorkoutStreak.kt`
- `app/src/main/java/com/example/ui/components/WorkoutStreakCard.kt`
- `app/src/test/java/com/example/FullscreenPreferencesTest.kt`
- `app/src/test/java/com/example/WorkoutStreakTest.kt`
- `app/src/test/java/com/example/RoutineRestFormatTest.kt`
- `docs/WORKOUT_STREAK_UPDATE_CHECKLIST.md`
- `docs/WORKOUT_STREAK_UPDATE_REPORT.md`

Modified (main):

- `MainActivity.kt`
- `data/model/Entities.kt`
- `data/model/RoutineModels.kt`
- `data/model/WorkoutDraft.kt`
- `data/dao/Daos.kt`
- `data/db/AppDatabase.kt`
- `data/repository/FitnessRepository.kt`
- `data/preferences/UserPreferencesRepository.kt`
- `ui/viewmodel/MainViewModel.kt`
- `ui/components/LiquidGlass.kt`
- `ui/components/RoutineComponents.kt`
- `ui/components/HomeComponents.kt`
- `ui/components/HomeWidgetManagerSheet.kt`
- `ui/screens/SettingsScreen.kt`
- `ui/screens/AiCoachScreen.kt`
- `ui/screens/HomeScreen.kt`
- `ui/screens/LogWorkoutScreen.kt`
- `ui/screens/ProgressScreen.kt`
- `ui/screens/ProfileScreen.kt`
- `ui/screens/CreateRoutineScreen.kt`

Modified (tests):

- `DatabaseUpgradePathTest.kt`
- `ExerciseMigration6to7Test.kt`
- `ExerciseMigrationTest.kt`
- `CustomExerciseTest.kt`
- `GeminiSummaryStorageTest.kt`
- `LibraryExerciseEditingTest.kt`
- `WorkoutDataDeletionTest.kt`
- `HomeWidgetTest.kt`
- `LiquidGlassLensTest.kt`

## 16. Build results

Command:

```
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
```

Result: **BUILD SUCCESSFUL**

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Size: **30,734,719 bytes**
- Desktop testing copy: `C:\Users\Ivan\Desktop\IronPulse-Themes-debug.apk`
  (same size, SHA-256 `031DEF9E70A9E7CCCCA5F0860E69AD9EAA36E99BC374C83146354C7D53871025`)

## 17. Automated test results

- **636 tests across 70 classes**
- **0 failures, 0 errors, 0 skipped**
- Lint: **0 errors, 70 warnings**

New coverage includes:

- Fullscreen default, round-trip, and independence from theme/Liquid Glass.
- 12 streak scenarios plus DST and timezone-change tests.
- Rest-duration formatting and routine JSON round-trip.
- Release hit-testing against measured item bounds.
- Schedule table migration and date-key columns.
- Schedule clearing during app-data deletion.
- Home widget default insertion and ordering.

## 18. Actual visual verification results

Device: AVD `ipwork`, `emulator-5556`, 1080×2400, API 36 (punch-hole cutout reported at 128px).

Verified:

- Floating dock with no opaque underbar.
- Backdrop blur visible in IronPulse, Dark, Light and AMOLED.
- Backdrop is live: scrolling the page changed 118,693 pixels inside the dock crop, proving the glass samples the content behind it rather than a fixed gradient.
- Lens activation, magnification and dismissal.
- Release Home → Profile navigates; normal tap still navigates.
- Fullscreen on: both system bars hidden; cutout safe; content fills.
- Fullscreen off: status/navigation bars restored; content padded; dock above system navigation.
- Both gesture and three-button navigation.
- Fullscreen setting persists across restarts (off then on).
- Routine Generator 3–7 options fully visible and centred, including 1.5× font scale.
- Saved-routine `Rest 1m 30s` tag; 90s timer started at 01:27; no tag on zero-rest exercises.
- Streak alive state with current 1, best 1, Done 1, next Thursday, today complete.
- Streak broken state with BROKEN, missed 1, 0 current, burnt-out fire.
- No-plan state with NO PLAN and burnt-out fire.
- Alive fire animation frame diff; reduced-motion static frames.
- Widget manager lists Workout Streak.
- Chat input now sits above the dock; keyboard shown.
- The temporary diagnostic overlay used while validating the blur path was removed before the final build; the all-blue frame seen mid-verification is not present in the final APK.
- Final emulator state: IronPulse theme, fullscreen on, Liquid Glass on, Home dashboard.

## 19. Remaining issues and limitations

- Real RenderEffect blur is API 31+ only; API 24–30 use the documented translucent fallback.
- No physical-device or low-end frame-time benchmark was performed; the blur records a second full-screen layer while the dock is visible.
- The current schedule model supports one planned workout per weekday. Multiple planned sessions on one date are not modeled; multiple completed sessions count once.
- Schedule history before this update is untracked; the app does not retroactively mark those days as missed.
- The streak qualifies a scheduled day when a linked finished routine session has at least one completed set; it does not require every prescribed set to be ticked.
- Cutout safety was verified on the emulator's punch-hole cutout, not every physical notch/camera shape.
- Keyboard testing used the emulator's floating Gboard; the docked-IME path is implemented through IME insets but was not separately photographed.
- The workspace remains dirty with pre-existing changes plus this work. Nothing was committed, pushed or published.
