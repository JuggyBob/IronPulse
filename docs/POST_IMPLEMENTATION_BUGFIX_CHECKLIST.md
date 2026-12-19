> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../README.md](../README.md) and
> [../CHANGELOG.md](../CHANGELOG.md) for IronPulse 5.0.0.

# IronPulse 3.0.0 — Post-Implementation Bug Fix Checklist

Status legend: **Not inspected** · **Inspected** · **Implementation required** · **Implemented** · **Tested** · **Verified** · **Blocked**

Backup created before this round:

`A:\Projects\Archive\Backups\IronPulse\IronPulse 3.0.0-post-implementation-bugfix-backup`

Verified: 1,049 files, 14,290,374 bytes, `.git` included, key source hashes match. Existing backups were not modified.

## 1. Progress tab heatmap

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Empty cell visibility | `ActivityHeatmapCard.kt`, `Color.kt` | Inspected | Implemented | Verified | Dark `empty` was #1F1F1F on a #1E1E1E card; AMOLED `empty` was #111111 on #101010. Both were effectively invisible. |
| Empty fill values | `Color.kt` | Inspected | Implemented | Verified | IronPulse #1F252D, Dark #2A2A2A, Light #EBEDF0, AMOLED #1A1A1A. |
| Cell boundary | `ActivityHeatmapCard.kt` | Inspected | Implemented | Verified | Uniform subtle border added; empty cells get a stronger border than active cells. |
| Activity hierarchy | heatmap palette | Inspected | Preserved | Verified | Low/medium/high/max values unchanged; only empty and border changed. |
| Data mapping | `ActivityHeatmap.kt` | Inspected | Preserved | Verified | No calculation changes. |
| All themes | emulator | Inspected | Implemented | Verified | IronPulse, Dark, Light and AMOLED screenshots; empty cells visible in all four. |
| Data states | emulator DB swap | Inspected | Preserved | Verified | Empty (0 sessions), sparse (original 2 sessions) and dense (47 sessions) datasets; empty cells stayed visible and active cells stayed distinct. Original DB restored (2 sessions, 367 schedule rows). |

## 2. Profile → Settings selected tab

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Selected route derivation | `MainActivity.kt` | Inspected | Implemented | Verified | Settings is a pushed detail under Profile; `Screen.selectedTabRoute` resolves Settings to Profile for the dock only. |
| Indicator styling | `MainActivity.kt` | Inspected | Preserved | Verified | Reuses the existing indicator and Profile tab bounds. |
| Back navigation | `MainActivity.kt` | Inspected | Preserved | Verified | Settings remains a normal back stack entry; back returns to Profile. |
| Other entry points | navigation audit | Inspected | Preserved | Verified | Profile is the only Settings entry point in the current app. |

## 3. Drag-to-navigate Home

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Stale route capture | `MainActivity.kt` | Inspected | Implemented | Verified | `pointerInput(Unit)` captured the initial Home route, so selecting Home later was a no-op. The release now reads `rememberUpdatedState(onSelect)`. |
| Hit region scaling | `MainActivity.kt` | Inspected | Implemented | Verified | Item bounds were measured after the lens `graphicsLayer` magnified them, creating overlapping hit regions. Bounds are now measured before scaling. |
| Home release | emulator | Inspected | Implemented | Verified | Profile → drag to Home → release now opens Home. |
| Other tabs | emulator | Inspected | Implemented | Verified | Home → drag to Profile still works. |
| Outside release | emulator | Inspected | Implemented | Verified | Release outside the dock stays on the current tab. |
| Normal tap | emulator | Inspected | Preserved | Verified | Existing selectable taps unaffected. |

## 4. Customize Home popup readability

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Surface inspection | `HomeWidgetManagerSheet.kt`, `LiquidGlass.kt` | Inspected | Implemented | Verified | Sheet used the decorative 0.64–0.80 glass body while containing long text and controls. |
| Content-heavy glass variant | `LiquidGlass.kt` | Inspected | Implemented | Verified | Added `contentHeavy` body alpha 0.94–0.98 with restrained tint/sheen. |
| Sheet integration | `HomeWidgetManagerSheet.kt` | Inspected | Implemented | Verified | Manager sheet uses an opaque `DarkSurface` container and `contentHeavy = true`; Home content no longer bleeds through. |
| Immersive sheet window | `HomeWidgetManagerSheet.kt` | Inspected | Implemented | Verified | `DialogWindowProvider` is used to hide the sheet window's system bars while Fullscreen Mode is on; gated off when it is disabled. |
| All themes | emulator | Inspected | Implemented | Verified | IronPulse, Dark, Light and AMOLED screenshots with the full nine-widget Home page. |

## 5. Fullscreen / top safe area

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Root cause | `MainActivity.kt` | Inspected | Implemented | Verified | `WindowInsets.displayCutout.top` reports the full 128px safe rectangle even though the punch-hole path ends at 97px; 16dp page top padding was added on top. |
| Actual cutout measurement | `MainActivity.kt` | Inspected | Implemented | Verified | API 33+ uses the cutout path bounds; older APIs keep the platform safe top inset. |
| Page top padding | Home/Progress/Profile/Settings/AiCoach/CreateRoutine | Inspected | Implemented | Verified | Reduced from 16dp to 8dp; Home/Progress/Profile/Settings headers now start at y=118 instead of y=170 on the test device. |
| System bars off | `MainActivity.kt` | Inspected | Preserved | Verified | Fullscreen hides both bars; survives restart. |
| System bars on | `MainActivity.kt` | Inspected | Preserved | Verified | `safeDrawing` remains the non-fullscreen path; both bars restore and survive restart. |
| Cutout safety | `MainActivity.kt` | Inspected | Implemented | Verified | Camera path bottom is used as the inset; content starts 21px below the physical cutout. |
| All screens | emulator | Inspected | Implemented | Verified | Home, Progress, Profile and Settings checked; workout screens inherit the same root inset. |

## Verification log

| Check | Result | Notes |
|---|---|---|
| Backup | Passed | 1,049 files / 14,290,374 bytes; hashes match. |
| Build | Passed | `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug`; APK 30,738,808 bytes. |
| Unit tests | Passed | 639 tests across 71 classes; 0 failures, 0 errors, 0 skipped. |
| Lint | Passed | 0 errors, 70 warnings. |
| Progress heatmap all themes | Passed | Empty cells visible and bordered in IronPulse, Dark, Light and AMOLED; no-activity, sparse and dense datasets checked; original DB restored. |
| Profile highlight in Settings | Passed | Settings open with Profile still highlighted; back returns to Profile. |
| Home drag-to-navigate | Passed | Profile → Home, Home → Profile, outside release. |
| Customize Home readability | Passed | Opaque sheet in all four themes with the nine-widget page. |
| Fullscreen top spacing | Passed | Home y=118 (was 170); Progress/Profile/Settings verified. |
| Fullscreen on/off persistence | Passed | Off and on both survive force-stop/relaunch. |
| Regression: navigation/workout/streak | Passed | Streak widget and existing navigation still present; no business logic changed. |

## Discovered during implementation

| Discovery | Resolution |
|---|---|
| Dark/AMOLED empty heatmap fills were one RGB step from the card surface. | Raised empty fill contrast and added a uniform cell border. |
| Settings route is not one of the five tab routes. | The dock maps Settings to Profile for selection only. |
| Lens pointer input captured the first composition's route. | `rememberUpdatedState` supplies the current `onSelect`. |
| Item hit bounds expanded with lens magnification. | `onGloballyPositioned` now observes the slot before `graphicsLayer`. |
| Customize Home sheet used decorative transparency for long content. | Added a content-heavy glass body at 0.94–0.98 alpha and an opaque theme surface. |
| ModalBottomSheet is a separate window and kept the status bar visible in fullscreen. | The sheet window is handled through `DialogWindowProvider`, gated by the fullscreen preference. |
| Full-screen cutout safe rectangle is larger than the physical camera path. | API 33+ uses the actual top cutout path bottom; old APIs keep the safe inset. |
