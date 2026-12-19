> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../README.md](../README.md) and
> [../CHANGELOG.md](../CHANGELOG.md) for IronPulse 5.0.0.

# IronPulse 3.0.0 — Customization, Liquid Glass, Immersive Display & Streak Update

Persistent implementation record for the current development round.

Status legend: **Not inspected** · **Inspected** · **Implementation required** · **Implemented** · **Tested** · **Verified** · **Blocked**

Verification is only **Verified** after the running app was inspected, not merely because code changed.

## A. Liquid Glass

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Root causes | `MainActivity.kt`, `LiquidGlass.kt` | Inspected | Implemented | Verified | Scaffold-reserved bottom strip, near-opaque gradient body, no backdrop sampling, and discarded release coordinates were the four causes. |
| Floating navbar | `MainActivity.kt` | Inspected | Implemented | Verified | Dock is a Box overlay above full-screen content; no Scaffold bottomBar. |
| Opaque underbar removed | `MainActivity.kt` | Inspected | Implemented | Verified | Page content now extends behind the dock. |
| Genuine backdrop blur | `LiquidGlass.kt` | Inspected | Implemented | Verified API 31+ | GraphicsLayer capture + RenderEffect blur clipped to the dock; scrolling changed 118,693 pixels inside the dock crop, confirming live sampling. API 24–30 fall back to the translucent panel; no fake blur claim. |
| Glass material corrections | `LiquidGlass.kt` | Inspected | Implemented | Verified | Body alpha reduced; tint, specular sheen, inner rim, border and shadow retained. |
| Lens preserved | `LiquidGlass.kt`, `MainActivity.kt` | Inspected | Implemented | Verified | Hold activation, falloff, magnification, lift, dismissal and press feedback retained. |
| Release-to-navigate | `LiquidGlass.kt`, `MainActivity.kt` | Inspected | Implemented | Verified | Final release point hit-tested against measured item bounds; release-over-tab and normal-tap both verified. |
| Gesture cancellation | `LiquidGlass.kt` | Inspected | Implemented | Tested | Cancellation path does not navigate; release outside bounds returns no destination. |
| Normal tap behaviour | `MainActivity.kt` | Inspected | Implemented | Verified | Tap navigation still works with the lens detector installed. |
| Navigation regression | `MainActivity.kt` | Inspected | Implemented | Verified | All five destinations and the workout transition checked. |
| Performance | `LiquidGlass.kt` | Inspected | Implemented | Not benchmarked | The layer is recorded only while glass is on, the dock is laid out and no keyboard change is pending; no physical-device frame-time benchmark was run. |

## B. Fullscreen

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Settings toggle | `SettingsScreen.kt` | Inspected | Implemented | Verified | Preferences card, `settings_fullscreen_mode`. |
| Default enabled | `UserPreferencesRepository.kt` | Inspected | Implemented | Tested | Default `true`; DataStore default test. |
| Persistence | `UserPreferencesRepository.kt`, `MainViewModel.kt` | Inspected | Implemented | Verified | Disabled state survived force-stop/relaunch; re-enabled state also survived. |
| Status bar handling | `MainActivity.kt` | Inspected | Implemented | Verified | Hidden/shown immediately; transient swipe reveal in fullscreen. |
| Navigation bar handling | `MainActivity.kt` | Inspected | Implemented | Verified | Hidden/shown immediately; dock respects visible nav area. |
| Display cutout safety | `MainActivity.kt` | Inspected | Implemented | Verified | Emulator’s 128px punch-hole cutout padded in fullscreen; page background fills the strip. |
| Insets | `MainActivity.kt` | Inspected | Implemented | Verified | `displayCutout` in fullscreen; `safeDrawing` when bars are visible. |
| Keyboard compatibility | `MainActivity.kt`, `AiCoachScreen.kt` | Inspected | Implemented | Verified | Chat input now clears the floating dock; IME inset path hides the dock for docked keyboards. Floating emulator keyboard tested. |
| Dialog compatibility | multiple | Inspected | Implemented | Verified | Day picker, finish-workout, exit-workout and settings dialogs used in both states. |
| Navigation modes | `MainActivity.kt` | Inspected | Implemented | Verified | Gesture navigation and three-button navigation both checked with bars visible. |

## C. Routine Generator

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Component inspection | `AiCoachScreen.kt` | Inspected | Implemented | Verified | FilterChip label padding + equal-weight cells clipped the text. |
| Day-count alignment | `AiCoachScreen.kt` | Inspected | Implemented | Verified | Replaced with equal segmented boxes and centred value/unit lines. |
| Text visibility | `AiCoachScreen.kt` | Inspected | Implemented | Verified | All 3–7 values visible at normal scale and at 1.5× font scale. |
| Selection behaviour | `AiCoachScreen.kt` | Inspected | Implemented | Verified | Selected state still writes `routineDaysPerWeek`. |
| Screen widths | emulator | Inspected | Implemented | Verified | Weight-based width, no fixed field width. |
| Font scaling | emulator | Inspected | Implemented | Verified | `heightIn(min = 54.dp)` plus vertical padding replaced the fixed height. |

## D. Rest-duration indicators

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Existing rest configuration | `RoutineModels.kt` | Inspected | Implemented | Verified | `RoutineExerciseItem.restSeconds` is the per-routine-entry effective default. No separate routine-wide default exists in the current model. |
| Exercise-level defaults | `RoutineModels.kt` | Inspected | Implemented | Tested | Serialized and parsed back; JSON round-trip test. |
| Effective resolution | `RoutineComponents.kt` | Inspected | Implemented | Verified | Tag uses the exact same `item.restSeconds` field the active workout reads. |
| Tag rendering | `RoutineComponents.kt` | Inspected | Implemented | Verified | Compact amber `Rest 1m 30s` pill beside the green prescription. |
| No misleading tag | `RoutineComponents.kt` | Inspected | Implemented | Verified | No tag for `restSeconds = 0`; other exercises show only their prescription. |
| Saved routine consistency | `RoutineComponents.kt` | Inspected | Implemented | Verified | DB edit followed by a cold launch showed the updated tag. |
| Active workout consistency | `RoutineWorkoutScreen.kt` | Inspected | Implemented | Verified | 90s default started the timer at `01:27` after a tick; indicator displayed `Rest 1m 30s`. |

## E. Workout streak system

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Data-model inspection | `Entities.kt`, `SavedRoutine`, `RoutineModels.kt` | Inspected | Implemented | Verified | No session-to-routine link existed; added explicit link + schedule table. |
| Planned identification | `ScheduledWorkoutDay` | Inspected | Implemented | Verified | One materialized row per calendar date, including rest days. |
| Completed identification | `WorkoutSession` | Inspected | Implemented | Verified | `routineId`, `routineWeekday`, `plannedDate`, `plannedDateKey`. |
| Missed handling | `WorkoutStreak.kt` | Inspected | Implemented | Verified | Past planned day with no linked completed session breaks the current streak. |
| Rest-day handling | `WorkoutStreak.kt` | Inspected | Implemented | Verified | No planned day leaves the streak unchanged. |
| Pending today | `WorkoutStreak.kt` | Inspected | Implemented | Verified | Today’s unfinished plan is pending, not missed. |
| Historical schedule | `ScheduledWorkoutDay` | Inspected | Implemented | Verified | Past rows are immutable; routine edits replace today/future only. |
| Timezone/DST | `LocalDateKey.kt`, `WorkoutStreak.kt` | Inspected | Implemented | Tested | `yyyyMMdd` date keys; DST and timezone-change unit tests pass. |
| Current streak | `WorkoutStreak.kt` | Inspected | Implemented | Verified | Derived from planned dates and linked sessions, never a tap counter. |
| Best streak | `WorkoutStreak.kt` | Inspected | Implemented | Verified | Maximum consecutive completed planned days. |
| Duplicate prevention | `WorkoutStreak.kt` | Inspected | Implemented | Tested | Completion is a set of date keys; two sessions on one planned day count once. |
| Persistence | Room + DataStore | Inspected | Implemented | Verified | Active streak survived force-stop/relaunch. |
| Routine editing | `MainViewModel.kt` | Inspected | Implemented | Verified | Future rows rebuilt; a schedule edit produced the expected BROKEN state, then the original routine restored. |
| Multiple planned workouts/day | data model | Inspected | Not supported | Documented | Current app has one plan per weekday; multiple completions on a date count once. |

## F. Streak widget

| Item | Relevant file / model | Inspection | Implementation | Testing | Remaining issues |
|---|---|---|---|---|---|
| Dashboard integration | `HomeScreen.kt`, `HomeWidget` | Inspected | Implemented | Verified | New built-in `STREAK` widget. |
| Default visibility | `HomeComponents.kt` | Inspected | Implemented | Tested | `defaultEnabled = true`; merge test covers insertion. |
| Current streak | `WorkoutStreakCard.kt` | Inspected | Implemented | Verified | Large number + “workout day(s)”. |
| Best streak | `WorkoutStreakCard.kt` | Inspected | Implemented | Verified | Secondary line and At-a-Glance stat. |
| At-a-glance column | `WorkoutStreakCard.kt` | Inspected | Implemented | Verified | Fills the right side with Done / Missed / Best / Next. |
| Dedicated heatmap | `WorkoutStreakCard.kt` | Inspected | Implemented | Verified | 12 calendar weeks of schedule adherence. |
| Completed/missed/rest/pending/future | `WorkoutStreakCard.kt` | Inspected | Implemented | Verified | Green, red, neutral, amber outline and dim future cells. |
| Alive fire animation | `WorkoutStreakCard.kt` | Inspected | Implemented | Verified | Animated layered flame + embers; frame diff confirms motion. |
| Burnt-out fire | `WorkoutStreakCard.kt` | Inspected | Implemented | Verified | Static ash/smoke/ember state; verified in BROKEN and NO PLAN states. |
| Theme compatibility | all new UI | Inspected | Implemented | Verified | IronPulse, Dark, Light and AMOLED screenshots. |
| Reduced motion | `WorkoutStreakCard.kt` | Inspected | Implemented | Verified | Animator scale 0 produced identical frames; static flame remains readable. |
| Widget manager | `HomeWidgetManagerSheet.kt` | Inspected | Implemented | Verified | Listed as “Workout Streak” with Remove/Up/Down controls. |

## Verification log

| Check | Result | Notes |
|---|---|---|
| Backup created and verified | Passed | `IronPulse 3.0.0 Themed-LiquidGlass` and `IronPulse 3.0.0-pre-workout-streaks-backup`; 1,041 files each, 14,170,209 bytes, key hashes match. |
| Build | Passed | `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug`; APK 30,734,719 bytes. |
| Unit tests | Passed | 636 tests across 70 classes; 0 failures, 0 errors, 0 skipped. |
| Lint | Passed | 0 errors, 70 warnings. |
| Liquid Glass visual | Passed | Floating dock, no opaque underbar, genuine blurred backdrop, preserved lens. |
| Release-to-navigate | Passed | Held Home, moved to Profile, released; Profile opened. Normal tap still works. |
| Fullscreen off/on | Passed | Bars visible/hidden immediately; both states survive restart. |
| Cutout safety | Passed | 128px punch-hole cutout padded; no content underneath. |
| Gesture + three-button | Passed | Both navigation modes checked with bars visible. |
| Routine Generator | Passed | 3–7 visible and centred; 1.5× font scale verified. |
| Rest indicator | Passed | `Rest 1m 30s`; active timer 01:27 after tick; no tag at 0. |
| Streak scenarios | Passed | 12 unit scenarios: consecutive, rest, missed, pending, new streak, arbitrary rest-day workout, duplicate sessions, future, editing, DST, timezone, date maths. |
| Streak widget visual | Passed | Alive, broken and no-plan states; At-a-Glance column; heatmap. |
| Fire animation | Passed | Frame diff shows flame motion; reduced-motion frames are identical. |
| Theme pass | Passed | IronPulse, Dark, Light, AMOLED; AMOLED true-black primary background. |
| Persistence | Passed | Streak and schedule survived relaunch; fullscreen state and theme also survived. |
| Chat/ime clearance | Passed | Input sits above the floating dock; keyboard shown. |
| Widget manager | Passed | Streak widget listed and removable. |

## Discovered during implementation

| Discovery | Resolution |
|---|---|
| `detectLiquidGlassLensGesture` discarded release coordinates. | Added `onRelease(Offset)` and `onCancel()`; hit-testing uses measured item bounds. |
| Glass body at 0.84–0.92 alpha covered any backdrop. | Added lower-alpha dock material and a real GraphicsLayer/RenderEffect backdrop. |
| `Scaffold.bottomBar` reserved an opaque page strip and prevented content behind the dock. | Replaced with a Box overlay; added list bottom clearance. |
| `WorkoutSession` had no planned-day link. | Added `routineId`, `routineWeekday`, `plannedDate`, `plannedDateKey`. |
| Editing a routine would rewrite historical plans. | Added per-date `scheduled_workout_days`; only today/future rebuilt. |
| Local-midnight epoch alone was not timezone-stable. | Added `LocalDateKey` `yyyyMMdd` keys; migration 13→14; calculator falls back for old rows. |
| FilterChip label padding clipped “3 Days”. | Replaced with equal segmented boxes and two-line centred labels. |
| Fixed 54dp day tiles clipped at 1.5× font scale. | Switched to `heightIn(min = 54.dp)` with vertical padding. |
| Chat input was hidden behind the overlay dock. | Added conditional 92dp dock clearance when the IME is closed. |
| Empty right side of streak widget. | Added At-a-Glance column (Done, Missed, Best, Next). |
| Rest-day arbitrary workout made the widget say “today complete”. | `todayCompleted` now requires a planned day; heatmap rest days stay rest. |
