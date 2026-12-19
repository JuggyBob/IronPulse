> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../../README.md](../../README.md) and
> [../../CHANGELOG.md](../../CHANGELOG.md) for IronPulse 5.0.0.

# MainViewModel Decoupling Audit

Date: 8 November 2026  
Workspace: `A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`  
Baseline: IronPulse 4.3.0, `versionCode = 11`, `versionName = "4.3.0"`  
Git: branch `main`, old commit `abbc5b3` plus the pre-existing 4.3.0 working-tree changes

## Why this refactor was needed

`MainViewModel` was the application's central god object. In the working copy it was
**5,221 lines** and owned not only the app-level facade but also the implementation of rest timers,
quick workouts, routine workouts, Home dashboard derivation, progress chart derivation, AI provider
configuration, backup/import/export, update checking and several independent preference surfaces.

The protected screen files were not the target of this pass:

- `SettingsScreen.kt`
- `LogWorkoutScreen.kt`
- `AiCoachScreen.kt`
- `HomeScreen.kt`
- `CreateRoutineScreen.kt`
- `ProgressScreen.kt`

They remain untouched. A future UI overhaul will replace or reorganize them; decoupling their
business logic now gives that overhaul clean boundaries without pre-empting its design.

## Original responsibility inventory

| Area | Original owner | Decision |
|---|---|---|
| Rest timer countdown, exact alarms, saved timer presets | `MainViewModel` | Extracted to `RestTimerController` |
| GitHub update check, APK download verification, About release metadata | `MainViewModel` | Extracted to `AppUpdateController` |
| `.ironpulse` export/import validation and transfer state | `MainViewModel` | Extracted to `DataTransferController` |
| AI provider selection, key/model settings, model discovery and connection tests | `MainViewModel` | Extracted to `AiConfigurationController` |
| Progress exercise selection, isolated weight filter and chart series | `MainViewModel` | Extracted to `ProgressAnalyticsController` |
| Quick workout session state and persistence | `MainViewModel` | Extracted to `QuickWorkoutSessionController` |
| Home dashboard, activity heatmap, lifetime counts, week totals, streak and schedule materialization | `MainViewModel` | Extracted to `HomeDashboardController` |
| Routine workout prescription resolution and session persistence | `MainViewModel` | Extracted to `RoutineWorkoutSessionController` |
| AI chat conversations, tool approval, routine proposals and routine generation | `MainViewModel` | Retained for a later, higher-risk pass |
| User profile, body weight and benchmark records | `MainViewModel` | Retained; small and tightly coupled to active workout stamping |
| Exercise library, search, custom exercise editing and media | `MainViewModel` | Retained; large but screen-facing and not part of this first extraction set |
| Routine CRUD and active-routine selection | `MainViewModel` | Retained; thin repository/preference orchestration |
| Settings/home-widget preference facade | `MainViewModel` | Retained for the upcoming Settings overhaul |
| Onboarding | `MainViewModel` | Retained; one transaction over profile, preferences and first weigh-in |
| Backup/import facade | `MainViewModel` | Retained as compatibility wrappers around `DataTransferController` |

## Dependency findings

- `MainViewModel` owns the singleton `AppDatabase`, `FitnessRepository`,
  `UserPreferencesRepository`, `AiConfigurationRepository`, `AiService` and `UserDataBackupManager`.
  Extracted components receive these explicitly; no new service locator or DI framework was added.
- Callbacks are used only where a component would otherwise have to own unrelated ViewModel state:
  import replacement resets, draft reload, widget refresh, AI summary generation, and
  quick/routine workout cross-clearing.
- Every controller receives the existing `viewModelScope`; no independent long-lived scopes were
  introduced. Existing `StateFlow` sharing modes and initial values were preserved.
- The protected screens continue to talk to the same `MainViewModel` properties and methods. No
  screen file needed a wiring change.

## Baseline note

The working copy's `WorkoutStreakTest.future planned days are shown but not counted yet` is
date-sensitive: it asks for `today + 1` in the twelve-week heatmap. On a Sunday the 84-day window ends
today, so the future cell is outside the window and the test throws. The production streak code and
that test were not changed by this refactor. It is recorded as a pre-existing baseline failure rather
than hidden or "fixed" by weakening an assertion.
