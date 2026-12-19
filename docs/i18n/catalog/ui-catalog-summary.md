# IronPulse UI String Catalog — Summary

Generated from `docs/i18n/audit/ui-strings.csv` (the canonical audit of hardcoded UI text).
This catalog is the extraction/translation source of truth. No app source was modified and
no string was translated; English source text is preserved verbatim, including placeholders.

## 1. Headline counts

| Metric | Count |
| --- | --- |
| CSV occurrences parsed | 4055 |
| Unique entries after dedupe (text + semantic context) | **3307** |
| Duplicate occurrences collapsed | 748 |
| Distinct Kotlin files referenced | 129 |
| Entries flagged DE/FR max-length risk | 1692 |

> Note: the mission brief quoted ~4,261 rows; a strict CSV parse of the current file yields 4055 data rows because some audit rows span multiple physical lines. All figures below use the parsed rows.

## 2. Counts by kind

| Kind | Entries | Meaning |
| --- | --- | --- |
| `user_facing` | 1654 | Visible UI chrome: buttons, titles, messages, hints, inline text |
| `accessibility` | 106 | Screen-reader content descriptions |
| `data_label` | 775 | Exercise/category/weekday/export labels shown to users but owned as data |
| `dynamic` | 318 | Interpolated/formatted messages; must retain placeholder order |
| `non_translatable` | 454 | IDs, enum/serialization keys, SQL, logs, AI/protocol constants, stored values |
| `needs_review` | 0 | Ambiguous context requiring a human decision before extraction |

## 3. Counts by feature resource file

| File | Entries | Owner area |
| --- | --- | --- |
| `app/src/main/res/values/strings_ai.xml` | 477 | AI coach UI and AI prompt/protocol constants |
| `app/src/main/res/values/strings_common.xml` | 1202 | Shared tokens, dialogs in MainActivity, generic data-layer errors |
| `app/src/main/res/values/strings_home.xml` | 170 | Home dashboard + home widget cards |
| `app/src/main/res/values/strings_onboarding.xml` | 62 | Onboarding flow |
| `app/src/main/res/values/strings_plan.xml` | 348 | Plan / routine creation / day schedule |
| `app/src/main/res/values/strings_profile.xml` | 40 | Profile screen and athlete profile card |
| `app/src/main/res/values/strings_progress.xml` | 119 | Progress / history / weigh-ins |
| `app/src/main/res/values/strings_settings.xml` | 395 | Settings, appearance, API/provider setup, preferences |
| `app/src/main/res/values/strings_widgets.xml` | 10 | Home-screen widget display text |
| `app/src/main/res/values/strings_workout.xml` | 484 | Log workout, active workout, exercise editor, rest timer, exercise data labels |

## 4. Occurrence contexts

| Semantic context | Entries |
| --- | --- |
| `ui_button` | 1441 |
| `ai_protocol` | 374 |
| `data_generic` | 361 |
| `dynamic_ui` | 318 |
| `exercise_data` | 166 |
| `plan_data` | 142 |
| `a11y` | 106 |
| `export_header` | 99 |
| `ui_subtitle` | 59 |
| `ui_title` | 56 |
| `sql_log` | 48 |
| `ui_label` | 46 |
| `internal_id` | 31 |
| `ui_message` | 25 |
| `ui_list` | 12 |
| `widget_display` | 9 |
| `weekday` | 7 |
| `notification` | 4 |
| `ui_hint` | 2 |
| `stored_value` | 1 |

## 5. Key naming convention

`<feature>_<english_slug>[_<kind_suffix>]` — lower_snake_case, ≤ 52-char slug, kind suffix `a11y` / `data` / `fmt` / `raw` / `review` added for non-default kinds. Numeric suffix `_2`, `_3` resolves any remaining collision. Each key is owned by exactly one `strings_*.xml` file in the table above; do not create a monolithic `strings.xml`.

## 6. Borderline decisions (manual review)

| English text | Decision | Rationale |
| --- | --- | --- |
| `Back` | 3 keys: `common_back_a11y` (accessibility), `workout_back_data` (body-part category), `ai_back_raw` (AI prompt category example) | Identical text in three unrelated semantic contexts. |
| `Set` | 1 key: `common_set_data` (export column header, noun) | No verb usage as a standalone UI literal was found. |
| `Rest` | 2 keys: `common_rest_data` (export column header) and `common_rest` (rest-day label / legend) | Noun column header vs user-facing rest-day status. |
| `Start` | 1 shared key, owned by `strings_common.xml` | Identical button label across 5 screens; same semantic context. |
| `Beginner / Intermediate / Advanced` | 2 groups: user-facing `*_data` labels and non-translatable stored values | Values are persisted as English keys; only the displayed labels are localized. |
| `Weekday names` | data labels, shared across plan/settings/AI; AI prompt examples marked `raw` | Same words are both UI labels and stable protocol examples. |
| `Notification channel name` | user_facing with `NOTIFICATION_CHANNEL_IMMUTABLE` note | Android channel names cannot be renamed after creation; locale-aware channel ids needed. |
| ``YOUR WEEK`, `WORKOUT STREAK`, `WEIGHT`, `HEIGHT`` | user_facing with `MAX_LENGTH_RISK_DE_FR` | All-caps 9sp widget text; German/French expansion and case-less scripts will clip. |

## 7. Strings that must remain dynamic or untranslated

The full machine-readable list is in `ui-catalog.json` / `ui-catalog.csv` filtered by `kind = dynamic | non_translatable`. Representative categories:

- **Non-translatable IDs / keys:** model ids (`gemini-3.5-flash-lite`), provider ids (`openrouter`), route ids (`log_workout`, `nav_*`), enum constants, tool error codes (`unknown_tool`, `permission_denied`), API key/token strings.
- **SQL / persistence:** every `data/dao/` `@Query` literal, PRAGMA/SELECT/INSERT statements.
- **AI protocol:** system prompts, `IRONPULSE TOOL PROTOCOL`, `REQUEST FORMAT`, tool JSON schemas, tool descriptions and category/weekday examples embedded in prompts — these must stay in a fixed language for the model and are marked `AI_MODEL_STABLE`.
- **Logs / internal diagnostics:** `data/backup/` validation exceptions, checksum/update API errors that are never surfaced as UI text.
- **Stored values:** fitness-level and other preference defaults (`Beginner`, `Intermediate`, `Advanced`) marked `STORED_VALUE_STABLE`.
- **Dynamic:** every interpolated or concatenated user-facing message (e.g. `Best: ${n} workout days`, `Today: %1$s`, `Hello $name!`, `"$count ex"`) with `PLACEHOLDER_ORDER` note — implement as formatted resources / plurals, preserving token order per locale.

Total dynamic: **318**; non-translatable: **454**.

## 8. Kotlin-file → extraction-workstream map

Each Kotlin file maps to exactly one extraction workstream (feature file owner). Files with mixed content follow the dominant UI area; data-layer files are grouped with the feature whose data they describe. This map is the dependency input for `EXTRACTION_OWNERSHIP.md`.

| Kotlin file (audit path) | Occurrences | Owning workstream | Status |
| --- | --- | --- | --- |
| `MainActivity.kt` | 24 | RES-02 Locale core | in progress |
| `data/ai/AiCompatibilityProtocol.kt` | 25 | strings_ai.xml | general extraction |
| `data/ai/AiConversationEngine.kt` | 21 | strings_ai.xml | general extraction |
| `data/ai/AiEndpointValidator.kt` | 7 | strings_ai.xml | general extraction |
| `data/ai/AiExerciseFactory.kt` | 16 | strings_ai.xml | general extraction |
| `data/ai/AiHttp.kt` | 26 | strings_ai.xml | general extraction |
| `data/ai/AiModels.kt` | 11 | strings_ai.xml | general extraction |
| `data/ai/AiProvider.kt` | 16 | strings_ai.xml | general extraction |
| `data/ai/AiService.kt` | 18 | strings_ai.xml | general extraction |
| `data/ai/AiTools.kt` | 161 | strings_ai.xml | general extraction |
| `data/ai/AnthropicProtocol.kt` | 3 | strings_ai.xml | general extraction |
| `data/ai/GeminiProtocol.kt` | 31 | strings_ai.xml | general extraction |
| `data/ai/NewRoutineProposal.kt` | 7 | strings_ai.xml | general extraction |
| `data/ai/OpenAiProtocol.kt` | 3 | strings_ai.xml | general extraction |
| `data/ai/RoutineModificationService.kt` | 28 | strings_ai.xml | general extraction |
| `data/ai/WorkoutSummaryGenerator.kt` | 62 | strings_ai.xml | general extraction |
| `data/api/ReleaseApi.kt` | 17 | strings_settings.xml | general extraction |
| `data/backup/BackupArchiveCodec.kt` | 69 | strings_common.xml | general extraction |
| `data/backup/BackupJson.kt` | 2 | strings_common.xml | general extraction |
| `data/backup/BackupMapper.kt` | 2 | strings_common.xml | general extraction |
| `data/backup/BackupPreferencesStore.kt` | 8 | RES-02 Locale core | in progress |
| `data/backup/BackupSchema.kt` | 15 | strings_common.xml | general extraction |
| `data/backup/BackupSchemaMigrations.kt` | 3 | strings_common.xml | general extraction |
| `data/backup/BackupValidator.kt` | 151 | strings_common.xml | general extraction |
| `data/backup/JsonNode.kt` | 5 | strings_common.xml | general extraction |
| `data/backup/UserDataBackupManager.kt` | 22 | strings_common.xml | general extraction |
| `data/backup/cloud/CloudBackupModels.kt` | 6 | strings_common.xml | general extraction |
| `data/backup/cloud/CloudBackupRunner.kt` | 32 | strings_common.xml | general extraction |
| `data/dao/Daos.kt` | 59 | RES-04 Exercise data layer | in progress |
| `data/db/AppDatabase.kt` | 42 | RES-04 Exercise data layer | in progress |
| `data/db/RoutineModelMigration.kt` | 1 | strings_common.xml | general extraction |
| `data/export/ExportController.kt` | 91 | strings_common.xml | general extraction |
| `data/export/ExportTarget.kt` | 1 | strings_common.xml | general extraction |
| `data/export/PdfWriter.kt` | 2 | strings_common.xml | general extraction |
| `data/export/XlsxWriter.kt` | 50 | strings_common.xml | general extraction |
| `data/model/AiRoutineSchedule.kt` | 11 | strings_workout.xml | general extraction |
| `data/model/AndroidWidget.kt` | 6 | strings_workout.xml | general extraction |
| `data/model/DistanceFormat.kt` | 1 | strings_workout.xml | general extraction |
| `data/model/EffortScale.kt` | 6 | strings_workout.xml | general extraction |
| `data/model/Entities.kt` | 20 | RES-04 Exercise data layer | in progress |
| `data/model/ExerciseFieldValues.kt` | 3 | strings_workout.xml | general extraction |
| `data/model/ExerciseFields.kt` | 23 | strings_workout.xml | general extraction |
| `data/model/ExerciseFilters.kt` | 3 | strings_workout.xml | general extraction |
| `data/model/ExerciseInstructions.kt` | 6 | strings_common.xml | general extraction |
| `data/model/ExerciseMedia.kt` | 1 | strings_workout.xml | general extraction |
| `data/model/ExerciseSchema.kt` | 99 | strings_workout.xml | general extraction |
| `data/model/GibberishNameDetector.kt` | 5 | strings_workout.xml | general extraction |
| `data/model/GithubRelease.kt` | 5 | strings_workout.xml | general extraction |
| `data/model/MonthlyExerciseAnalyzer.kt` | 61 | strings_workout.xml | general extraction |
| `data/model/MusclePart.kt` | 73 | strings_workout.xml | general extraction |
| `data/model/PlanTemplates.kt` | 85 | strings_plan.xml | general extraction |
| `data/model/PredefinedRoutines.kt` | 74 | strings_plan.xml | general extraction |
| `data/model/ReservedExerciseNames.kt` | 2 | strings_workout.xml | general extraction |
| `data/model/RestTimerModels.kt` | 2 | strings_workout.xml | general extraction |
| `data/model/RoutineModels.kt` | 57 | strings_plan.xml | general extraction |
| `data/model/RoutineSchedule.kt` | 1 | strings_workout.xml | general extraction |
| `data/model/UpdateVerification.kt` | 2 | strings_workout.xml | general extraction |
| `data/model/Weekday.kt` | 8 | strings_workout.xml | general extraction |
| `data/model/WeightConversion.kt` | 4 | strings_workout.xml | general extraction |
| `data/model/WorkoutDraft.kt` | 2 | strings_workout.xml | general extraction |
| `data/model/WorkoutMetrics.kt` | 10 | strings_workout.xml | general extraction |
| `data/preferences/UserPreferencesRepository.kt` | 10 | RES-02 Locale core | in progress |
| `data/repository/PlanRepository.kt` | 6 | strings_common.xml | general extraction |
| `data/seed/DatasetSeeder.kt` | 1 | strings_common.xml | general extraction |
| `ui/components/AboutDialog.kt` | 12 | RES-01 Pilot | done |
| `ui/components/AccentColorPickerDialog.kt` | 10 | strings_common.xml | general extraction |
| `ui/components/ActivityHeatmapCard.kt` | 7 | strings_common.xml | general extraction |
| `ui/components/AiFeedbackComponents.kt` | 1 | RES-05 AI workstream | separate |
| `ui/components/AnalyticsCharts.kt` | 8 | strings_common.xml | general extraction |
| `ui/components/AppVersionFooter.kt` | 1 | RES-01 Pilot | done |
| `ui/components/AthleteProfileCard.kt` | 32 | strings_profile.xml | general extraction |
| `ui/components/AutoSaveIndicator.kt` | 3 | strings_common.xml | general extraction |
| `ui/components/AvatarCropper.kt` | 4 | strings_common.xml | general extraction |
| `ui/components/CloudBackupPanel.kt` | 39 | strings_common.xml | general extraction |
| `ui/components/CustomExerciseComponents.kt` | 56 | strings_workout.xml | general extraction |
| `ui/components/DayDropdown.kt` | 3 | strings_plan.xml | general extraction |
| `ui/components/ExerciseEditorDialog.kt` | 73 | strings_workout.xml | general extraction |
| `ui/components/ExerciseFieldSelector.kt` | 14 | strings_common.xml | general extraction |
| `ui/components/ExerciseInfoDialogs.kt` | 28 | strings_common.xml | general extraction |
| `ui/components/ExerciseMediaImage.kt` | 6 | strings_common.xml | general extraction |
| `ui/components/ExportSheet.kt` | 13 | strings_common.xml | general extraction |
| `ui/components/HomeComponents.kt` | 66 | strings_home.xml | general extraction |
| `ui/components/HomeWidgetCards.kt` | 28 | strings_home.xml | general extraction |
| `ui/components/HomeWidgetManagerSheet.kt` | 25 | strings_home.xml | general extraction |
| `ui/components/MarkdownView.kt` | 1 | strings_common.xml | general extraction |
| `ui/components/MuscleBodyMap.kt` | 4 | strings_common.xml | general extraction |
| `ui/components/OperationStatusCard.kt` | 1 | strings_common.xml | general extraction |
| `ui/components/PredefinedRoutinesSheet.kt` | 12 | strings_common.xml | general extraction |
| `ui/components/RecentWorkoutFormatter.kt` | 3 | strings_common.xml | general extraction |
| `ui/components/ReleaseNotesText.kt` | 1 | strings_common.xml | general extraction |
| `ui/components/RestTimerComponents.kt` | 27 | strings_workout.xml | general extraction |
| `ui/components/RoutineComponents.kt` | 20 | strings_plan.xml | general extraction |
| `ui/components/StartupUpdateDialog.kt` | 11 | strings_common.xml | general extraction |
| `ui/components/SupportProjectCard.kt` | 4 | strings_common.xml | general extraction |
| `ui/components/UpdateDialog.kt` | 24 | strings_common.xml | general extraction |
| `ui/components/WorkoutBadges.kt` | 4 | strings_common.xml | general extraction |
| `ui/components/WorkoutHistoryComponents.kt` | 57 | strings_progress.xml | general extraction |
| `ui/components/WorkoutStreakCard.kt` | 37 | strings_common.xml | general extraction |
| `ui/components/WorkoutSummaryDialog.kt` | 10 | strings_common.xml | general extraction |
| `ui/screens/ActiveWorkoutInterface.kt` | 56 | strings_workout.xml | general extraction |
| `ui/screens/AiCoachScreen.kt` | 101 | RES-05 AI workstream | separate |
| `ui/screens/CreateRoutineScreen.kt` | 91 | strings_plan.xml | general extraction |
| `ui/screens/HomeScreen.kt` | 71 | strings_home.xml | general extraction |
| `ui/screens/LogWorkoutScreen.kt` | 71 | strings_workout.xml | general extraction |
| `ui/screens/OnboardingScreen.kt` | 70 | strings_onboarding.xml | general extraction |
| `ui/screens/PlanExerciseSearchDialog.kt` | 16 | strings_common.xml | general extraction |
| `ui/screens/PlanScreen.kt` | 124 | strings_plan.xml | general extraction |
| `ui/screens/ProfileScreen.kt` | 46 | strings_profile.xml | general extraction |
| `ui/screens/ProgressScreen.kt` | 86 | strings_progress.xml | general extraction |
| `ui/screens/ProgressWeightSection.kt` | 14 | strings_progress.xml | general extraction |
| `ui/screens/PromptWorkoutRoutineDialog.kt` | 32 | strings_plan.xml | general extraction |
| `ui/screens/RoutineWorkoutScreen.kt` | 19 | strings_workout.xml | general extraction |
| `ui/screens/SettingsScreen.kt` | 412 | RES-02 Locale core | in progress |
| `ui/screens/UnstructuredWorkoutDialog.kt` | 28 | strings_workout.xml | general extraction |
| `ui/screens/WidgetAppearanceScreen.kt` | 20 | strings_settings.xml | general extraction |
| `ui/theme/Color.kt` | 15 | strings_common.xml | general extraction |
| `ui/viewmodel/AiConfigurationController.kt` | 4 | strings_common.xml | general extraction |
| `ui/viewmodel/AppUpdateController.kt` | 5 | strings_common.xml | general extraction |
| `ui/viewmodel/DataTransferController.kt` | 17 | strings_common.xml | general extraction |
| `ui/viewmodel/MainViewModel.kt` | 446 | RES-02 Locale core | in progress |
| `ui/viewmodel/ProgressAnalyticsController.kt` | 2 | strings_common.xml | general extraction |
| `ui/viewmodel/QuickWorkoutSessionController.kt` | 2 | strings_common.xml | general extraction |
| `ui/viewmodel/RestTimerController.kt` | 3 | strings_common.xml | general extraction |
| `ui/viewmodel/RoutineWorkoutSessionController.kt` | 4 | strings_common.xml | general extraction |
| `util/ApkInstaller.kt` | 5 | strings_common.xml | general extraction |
| `util/LauncherIcons.kt` | 15 | strings_common.xml | general extraction |
| `util/RestTimerReceiver.kt` | 5 | RES-03 Widget / notifications | in progress |
| `widget/WorkoutWidgetDataSource.kt` | 3 | RES-03 Widget / notifications | in progress |
| `widget/WorkoutWidgetUpdater.kt` | 3 | RES-03 Widget / notifications | in progress |

## 9. Placeholder & risk reporting

| Token type | Entries containing |
| --- | --- |
| `expr` | 566 |
| `escape` | 159 |
| `format` | 11 |
| `emoji` | 9 |

Emoji present: 9 entries; `\n` escapes: 159 entries.

