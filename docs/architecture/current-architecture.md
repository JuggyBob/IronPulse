# Current Architecture After Decoupling

Date: 15 November 2026  
Baseline: IronPulse 5.0.0

## Result

`MainViewModel` is still the Android application-level ViewModel and compatibility facade, but the
implementation of nine cohesive feature areas lives in dedicated state holders:

| Component | Responsibility | State owned |
|---|---|---|
| `RestTimerController` | Rest countdown, pause/resume, exact-alarm scheduling, saved presets | active timer, saved presets |
| `AppUpdateController` | GitHub release lookup, download verification, About release metadata | update/startup/about states |
| `DataTransferController` | `.ironpulse` export, validation, apply, cancellation | transfer state, prepared import |
| `AiConfigurationController` | Provider selection, keys, models, endpoint acknowledgement, connection tests | provider configuration, model discovery |
| `ProgressAnalyticsController` | Progress exercise selection, weight filter and chart series | selection, filter, chart series |
| `QuickWorkoutSessionController` | Quick workout state, set mutations and finish/discard persistence | active quick session, sets, exercises |
| `HomeDashboardController` | Home activity, week totals and widget-facing dashboard | dashboard flows |
| `RoutineWorkoutSessionController` | Routine prescription resolution, set mutations and finish persistence | active routine workout |
| `PlanController` | Routine/Schedule CRUD, active Schedule, seven weekday projections, streak input and materialization | plans, slots, active plan, streak |

`MainViewModel` still owns:

- Construction of the database, repositories and shared AI services.
- User profile, body weight, benchmark record and exercise-library operations.
- AI chat, tool decisions, routine proposals, prompt generation and parsing.
- Settings and Home-widget preference facade, plus onboarding.
- Compatibility properties and methods consumed by the protected screens.

## Dependency flow

```mermaid
flowchart TD
    UI["Protected Compose screens"] --> VM["MainViewModel<br/>compatibility facade"]
    WIDGETS["Android launcher widgets"] --> REPO
    VM --> QW["QuickWorkoutSessionController"]
    VM --> RW["RoutineWorkoutSessionController"]
    VM --> RT["RestTimerController"]
    VM --> HD["HomeDashboardController"]
    VM --> PA["ProgressAnalyticsController"]
    VM --> AIC["AiConfigurationController"]
    VM --> DT["DataTransferController"]
    VM --> AU["AppUpdateController"]
    VM --> PL["PlanController"]

    QW --> REPO["FitnessRepository"]
    RW --> REPO
    HD --> REPO
    PA --> REPO
    PL --> PREPO["PlanRepository"]
    PREPO --> REPO
    HD --> PREFS["UserPreferencesRepository"]
    AIC --> AIS["AiService"]
    AIC --> REPO
    DT --> BAK["UserDataBackupManager"]
    AU --> REL["ReleaseApi"]
    VM --> AIS
    VM --> PREFS
    VM --> REPO
    REPO --> ROOM[("Room database<br/>schema 19")]
    PREPO --> ROOM
    BAK --> PREFS
```

## State ownership and lifecycle

- Every controller is constructed by `MainViewModel` with `viewModelScope`; the controller's
  `StateFlow`s have the same sharing policy and initial value as the original properties.
- `MainViewModel` exposes them through typed getters and continues to expose the same action
  signatures.
- `QuickWorkoutSessionController` and `RoutineWorkoutSessionController` own their respective live
  sessions. Both still stop the rest timer and clear the same draft through explicit callbacks.
- `PlanController` owns the active Schedule projection, the seven weekday `RoutineDay` views, the
  streak input and the forward-only schedule materialization. It waits for the asynchronous 4.4
  conversion before promoting a legacy active routine.
- `DataTransferController` calls back into the ViewModel for the pre/post-import transient reset,
  draft reload and widget refresh. It does not own those unrelated states.
- No new `CoroutineScope`, `GlobalScope`, DAO or preference store was introduced.

## Package organization

All new components live beside `MainViewModel` in `com.example.ui.viewmodel`. The data layer remains
split between `FitnessRepository` (workouts, exercises, profile, chat) and `PlanRepository`
(routines, schedules, materialized days).
