# Extraction Ownership — reserved workstreams + general agent split

One writer per file at any time. Files and feature resource files marked **reserved** below are owned by the named specialist workstream and are **excluded** from the general extraction agents. The canonical key set is frozen in `ui-catalog.json`; no agent renames a key. The catalog itself is unchanged by these ownership decisions.

## 1. Reserved — do not assign to general extraction agents

| Owner | Status | Reserved files / feature resource files | Notes |
| --- | --- | --- | --- |
| **RES-01 Pilot** | done | `AboutDialog.kt`, `AppVersionFooter.kt`, `app/src/main/res/values/strings_about.xml` | Pilot extraction is complete; do not reassign. |
| **RES-02 Locale core** | in progress | `MainActivity.kt`, `SettingsScreen.kt (language block)`, `MainViewModel.kt (language state)`, `UserPreferencesRepos.kt`, `BackupPreferencesStore.kt`, `app/build.gradle.kts`, `AndroidManifest.xml` | Owns language selector, locale persistence and build/manifest locale config. Non-language strings in these files stay with this owner (one writer per file). |
| **RES-03 Widget / notifications** | in progress | `widget/** (all Kotlin widget sources)`, `util/RestTimerReceiver.kt`, `widget XML layouts/providers`, `app/src/main/res/values/strings_widgets.xml`, `app/src/main/res/values/strings_notifications.xml` | Widget + notification workstream, including notification channel names/immutability. |
| **RES-04 Exercise data layer** | in progress | `data/model/Entities.kt`, `data/db/AppDatabase.kt`, `data/dao/Daos.kt`, `ExerciseTranslation.kt` | Exercise DB localization and migrations. |
| **RES-05 AI workstream** | separate | `AiCoachScreen.kt`, `AiFeedbackComponents.kt`, `app/src/main/res/values/strings_ai.xml` | AI coach UI and prompts; prompt/protocol entries are non_translatable and must stay stable. |

Consequence for the catalog: entries whose `feature_file` is `strings_about.xml`, `strings_widgets.xml`, `strings_notifications.xml` or `strings_ai.xml` are handled by their reserved workstream, not by a general agent. Reserved Kotlin files (`MainActivity.kt`, `SettingsScreen.kt`, `MainViewModel.kt`, `data/dao/Daos.kt`, `data/model/Entities.kt`, `widget/*`, `util/RestTimerReceiver.kt`, `AiCoachScreen.kt`, `AiFeedbackComponents.kt`, etc.) are likewise out of scope for the general groups. Coordination rule: a general agent that needs a shared key (e.g. in `strings_common.xml` or `strings_settings.xml`) requests it; the owning general agent or reserved workstream adds it — they never edit the same file.

Reserved Kotlin files present in the audit (15): `MainActivity.kt`, `data/backup/BackupPreferencesStore.kt`, `data/dao/Daos.kt`, `data/db/AppDatabase.kt`, `data/model/Entities.kt`, `data/preferences/UserPreferencesRepository.kt`, `ui/components/AboutDialog.kt`, `ui/components/AiFeedbackComponents.kt`, `ui/components/AppVersionFooter.kt`, `ui/screens/AiCoachScreen.kt`, `ui/screens/SettingsScreen.kt`, `ui/viewmodel/MainViewModel.kt`, `util/RestTimerReceiver.kt`, `widget/WorkoutWidgetDataSource.kt`, `widget/WorkoutWidgetUpdater.kt`

## 2. General extraction agents (8 groups)

### GX-01 Home

- Owns resource file(s): `app/src/main/res/values/strings_home.xml`
- Owns Kotlin files (4):
  - `ui/components/HomeComponents.kt`
  - `ui/components/HomeWidgetCards.kt`
  - `ui/components/HomeWidgetManagerSheet.kt`
  - `ui/screens/HomeScreen.kt`

### GX-02 Plan & routines

- Owns resource file(s): `app/src/main/res/values/strings_plan.xml`
- Owns Kotlin files (8):
  - `data/model/PlanTemplates.kt`
  - `data/model/PredefinedRoutines.kt`
  - `data/model/RoutineModels.kt`
  - `ui/components/DayDropdown.kt`
  - `ui/components/RoutineComponents.kt`
  - `ui/screens/CreateRoutineScreen.kt`
  - `ui/screens/PlanScreen.kt`
  - `ui/screens/PromptWorkoutRoutineDialog.kt`

### GX-03 Workout & exercise UI

- Owns resource file(s): `app/src/main/res/values/strings_workout.xml`
- Owns Kotlin files (28):
  - `data/model/AiRoutineSchedule.kt`
  - `data/model/AndroidWidget.kt`
  - `data/model/DistanceFormat.kt`
  - `data/model/EffortScale.kt`
  - `data/model/ExerciseFieldValues.kt`
  - `data/model/ExerciseFields.kt`
  - `data/model/ExerciseFilters.kt`
  - `data/model/ExerciseMedia.kt`
  - `data/model/ExerciseSchema.kt`
  - `data/model/GibberishNameDetector.kt`
  - `data/model/GithubRelease.kt`
  - `data/model/MonthlyExerciseAnalyzer.kt`
  - `data/model/MusclePart.kt`
  - `data/model/ReservedExerciseNames.kt`
  - `data/model/RestTimerModels.kt`
  - `data/model/RoutineSchedule.kt`
  - `data/model/UpdateVerification.kt`
  - `data/model/Weekday.kt`
  - `data/model/WeightConversion.kt`
  - `data/model/WorkoutDraft.kt`
  - `data/model/WorkoutMetrics.kt`
  - `ui/components/CustomExerciseComponents.kt`
  - `ui/components/ExerciseEditorDialog.kt`
  - `ui/components/RestTimerComponents.kt`
  - `ui/screens/ActiveWorkoutInterface.kt`
  - `ui/screens/LogWorkoutScreen.kt`
  - `ui/screens/RoutineWorkoutScreen.kt`
  - `ui/screens/UnstructuredWorkoutDialog.kt`

### GX-04 Progress & history

- Owns resource file(s): `app/src/main/res/values/strings_progress.xml`
- Owns Kotlin files (3):
  - `ui/components/WorkoutHistoryComponents.kt`
  - `ui/screens/ProgressScreen.kt`
  - `ui/screens/ProgressWeightSection.kt`

### GX-05 Settings

- Owns resource file(s): `app/src/main/res/values/strings_settings.xml`
- Owns Kotlin files (2):
  - `data/api/ReleaseApi.kt`
  - `ui/screens/WidgetAppearanceScreen.kt`

### GX-06 Profile

- Owns resource file(s): `app/src/main/res/values/strings_profile.xml`
- Owns Kotlin files (2):
  - `ui/components/AthleteProfileCard.kt`
  - `ui/screens/ProfileScreen.kt`

### GX-07 Onboarding

- Owns resource file(s): `app/src/main/res/values/strings_onboarding.xml`
- Owns Kotlin files (1):
  - `ui/screens/OnboardingScreen.kt`

### GX-08 Common / data-layer messages

- Owns resource file(s): `app/src/main/res/values/strings_common.xml`
- Owns Kotlin files (51):
  - `data/backup/BackupArchiveCodec.kt`
  - `data/backup/BackupJson.kt`
  - `data/backup/BackupMapper.kt`
  - `data/backup/BackupSchema.kt`
  - `data/backup/BackupSchemaMigrations.kt`
  - `data/backup/BackupValidator.kt`
  - `data/backup/JsonNode.kt`
  - `data/backup/UserDataBackupManager.kt`
  - `data/backup/cloud/CloudBackupModels.kt`
  - `data/backup/cloud/CloudBackupRunner.kt`
  - `data/db/RoutineModelMigration.kt`
  - `data/export/ExportController.kt`
  - `data/export/ExportTarget.kt`
  - `data/export/PdfWriter.kt`
  - `data/export/XlsxWriter.kt`
  - `data/model/ExerciseInstructions.kt`
  - `data/repository/PlanRepository.kt`
  - `data/seed/DatasetSeeder.kt`
  - `ui/components/AccentColorPickerDialog.kt`
  - `ui/components/ActivityHeatmapCard.kt`
  - `ui/components/AnalyticsCharts.kt`
  - `ui/components/AutoSaveIndicator.kt`
  - `ui/components/AvatarCropper.kt`
  - `ui/components/CloudBackupPanel.kt`
  - `ui/components/ExerciseFieldSelector.kt`
  - `ui/components/ExerciseInfoDialogs.kt`
  - `ui/components/ExerciseMediaImage.kt`
  - `ui/components/ExportSheet.kt`
  - `ui/components/MarkdownView.kt`
  - `ui/components/MuscleBodyMap.kt`
  - `ui/components/OperationStatusCard.kt`
  - `ui/components/PredefinedRoutinesSheet.kt`
  - `ui/components/RecentWorkoutFormatter.kt`
  - `ui/components/ReleaseNotesText.kt`
  - `ui/components/StartupUpdateDialog.kt`
  - `ui/components/SupportProjectCard.kt`
  - `ui/components/UpdateDialog.kt`
  - `ui/components/WorkoutBadges.kt`
  - `ui/components/WorkoutStreakCard.kt`
  - `ui/components/WorkoutSummaryDialog.kt`
  - `ui/screens/PlanExerciseSearchDialog.kt`
  - `ui/theme/Color.kt`
  - `ui/viewmodel/AiConfigurationController.kt`
  - `ui/viewmodel/AppUpdateController.kt`
  - `ui/viewmodel/DataTransferController.kt`
  - `ui/viewmodel/ProgressAnalyticsController.kt`
  - `ui/viewmodel/QuickWorkoutSessionController.kt`
  - `ui/viewmodel/RestTimerController.kt`
  - `ui/viewmodel/RoutineWorkoutSessionController.kt`
  - `util/ApkInstaller.kt`
  - `util/LauncherIcons.kt`

## 3. Dependency / conflict map

| Resource file | Sole owner | Reserved? | Depends on |
| --- | --- | --- | --- |
| `app/src/main/res/values/strings_about.xml` | RES-01 Pilot | yes | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_ai.xml` | RES-05 AI workstream | yes | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_common.xml` | GX-08 Common / data-layer messages | no | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_home.xml` | GX-01 Home | no | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_notifications.xml` | RES-03 Widget / notifications | yes | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_onboarding.xml` | GX-07 Onboarding | no | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_plan.xml` | GX-02 Plan & routines | no | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_profile.xml` | GX-06 Profile | no | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_progress.xml` | GX-04 Progress & history | no | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_settings.xml` | GX-05 Settings | no | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_widgets.xml` | RES-03 Widget / notifications | yes | Catalog key freeze (`ui-catalog.json`) |
| `app/src/main/res/values/strings_workout.xml` | GX-03 Workout & exercise UI | no | Catalog key freeze (`ui-catalog.json`) |

**Files that must be owned by exactly one agent (no concurrent writers):**

- `app/src/main/res/values/strings.xml` — no agent; legacy 17 keys untouched pending an orchestrated migration. Do not create a new monolithic `strings.xml`.
- `app/src/main/res/values/strings_common.xml` — GX-08 only; all other agents request keys.
- `app/src/main/res/values/strings_settings.xml` — GX-05 only; language-block keys inside `SettingsScreen.kt` come from RES-02 via request, not by editing the file.
- `app/src/main/res/values/strings_widgets.xml`, `strings_notifications.xml` — RES-03 only.
- `app/src/main/res/values/strings_ai.xml` — RES-05 only; AI protocol text stays `non_translatable`.
- `app/src/main/res/values/strings_about.xml` — RES-01 only (done).
- Widget XML / `widget/*` / `util/RestTimerReceiver.kt` — RES-03 only.
- `data/dao/Daos.kt`, `data/model/Entities.kt`, `data/db/AppDatabase.kt`, `ExerciseTranslation.kt` — RES-04 only.
- `app/build.gradle.kts`, `AndroidManifest.xml` — RES-02 only.

## 4. Recommended execution order

1. Freeze `ui-catalog.json` keys (catalog architect) — no agent renames a key.
2. RES-01 (done), RES-02 / RES-03 / RES-04 / RES-05 continue in their reserved lanes; their keys are treated as stable inputs to the general agents.
3. GX-08 Common + GX-07 Onboarding first among general agents (shared tokens).
4. GX-01 Home, GX-05 Settings, GX-06 Profile next.
5. GX-02 Plan, GX-03 Workout, GX-04 Progress in parallel — disjoint file sets.
6. Translation agents consume only frozen default keys after all extraction agents report done.

