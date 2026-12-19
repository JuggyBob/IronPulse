> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../../README.md](../../README.md) and
> [../../CHANGELOG.md](../../CHANGELOG.md) for IronPulse 5.0.0.

# Decoupling Progress — 4.3.0

Date: 8 November 2026  
Working directory: `A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`

## Implemented changes

| Component | Result |
|---|---|
| `MainViewModel` | Reduced from **5,221** to **3,823 lines** while keeping the existing UI-facing API |
| `RestTimerController` | New; owns rest timer and presets |
| `AppUpdateController` | New; owns release lookup/download/About state |
| `DataTransferController` | New; owns export/import state and archive handling |
| `AiConfigurationController` | New; owns provider/model configuration |
| `ProgressAnalyticsController` | New; owns selection/filter/chart derivation |
| `QuickWorkoutSessionController` | New; owns the live quick workout |
| `HomeDashboardController` | New; owns dashboard, streak, schedule and yearly activity |
| `RoutineWorkoutSessionController` | New; owns the live routine workout |

All new controllers receive the existing `viewModelScope`. No independent scopes, duplicate
repositories, database changes, preference-key changes, AI changes or UI changes were introduced.

## State and lifecycle preservation

- Existing `StateFlow` types, initial values and `SharingStarted` modes were kept.
- `MainViewModel` still exposes the same properties and methods to all screens.
- `HomeDashboardController` is constructed after `weekStartFlow`/`savedRoutines` to preserve the
  original declaration-order initialization.
- Data replacement still resets the same transient states through explicit callbacks.
- Quick/routine workouts still clear the same draft, timer and cross-session state.
- No new background jobs or polling loops were added.

## Testing

- Full JVM suite: **754 tests, 753 passed, 1 failed, 0 skipped**.
- The single failure is the pre-existing date-sensitive
  `WorkoutStreakTest.future planned days are shown but not counted yet`. The test asks for
  `today + 1` inside a twelve-week window; on Sunday the window ends today. The production streak
  code and the test are unchanged by this refactor. Running the untouched pre-refactoring backup's
  `WorkoutStreakTest` on the same date reproduced exactly the same one failure (20 tests, 1 failed),
  confirming it is a baseline issue rather than a regression.
- New controller tests:
  - `QuickWorkoutSessionControllerTest` — 2 tests, pass.
  - `RestTimerControllerTest` — 1 test, pass.
  - `RoutineWorkoutSessionControllerTest` — 1 test, pass.
- `:app:lintDebug` — 0 errors, existing warnings only.
- `:app:assembleDebug` — success.

## Emulator verification

- ADB target: `emulator-5556`.
- Android 16, 1080×2400, 420 dpi, font scale 1.0.
- The signed release app remained installed; a **separate QA package**
  (`com.aistudio.fitness.ironpulse.decouplingtest`) was built with `applicationIdSuffix` and
  installed beside it. No release app data was deleted.
- The release app was a fresh installation at the start of the baseline pass (onboarding shown), so
  reaching the app screens required creating a QA profile and its starting weigh-in. No pre-existing
  workout history or user records existed, and no data was cleared or replaced.
- Baseline screenshots were captured from the untouched release app; QA screenshots were captured
  from the refactored build.
- Home, Settings, Exercises, Progress, AI Coach and Routine Generator screenshots were
  pixel-identical. Profile differed only in the fitness-level text (the QA profile used Beginner
  rather than the baseline's Intermediate). Quick workout differed only in the running elapsed
  timer.
- QA workflows: onboarding, Home, Profile, Settings, Exercises, Progress, AI Coach, Routine
  Generator, quick workout start/exit, theme accent selection and persistence after force-stop/restart.
- No crashes or ANR were observed.

## Protected files

The protected UI files were compared byte-for-byte with the pre-refactoring backup:

- `SettingsScreen.kt`
- `LogWorkoutScreen.kt`
- `AiCoachScreen.kt`
- `HomeScreen.kt`
- `CreateRoutineScreen.kt`
- `ProgressScreen.kt`
- reusable components, theme files, `MainActivity.kt`, manifest, Gradle build and database source

**0 protected files changed.**

## Remaining debt

- AI chat/tool approvals/routine generation still live in `MainViewModel`.
- Routine CRUD, exercise library/media and onboarding remain in `MainViewModel`.
- Settings and Home-widget preference facade remain in `MainViewModel`; extract them with the
  upcoming Settings subscreen work.
- The app still uses a single app-wide Room/DataStore scope, which is the main prerequisite for
  multiple self-hosted account profiles.

## Accounts readiness

The extracted workout, dashboard, analytics, AI provider, backup and update components make feature
boundaries clearer. Self-hosted accounts still require a user/session-scoped repository layer,
account-aware active routine/workout/widget state, credential isolation and synchronization
conflict rules. No account functionality was implemented here.
