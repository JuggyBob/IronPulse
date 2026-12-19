> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [README.md](README.md) and
> [CHANGELOG.md](CHANGELOG.md) for IronPulse 5.0.0.

# RELEVANTFILES

Everything done to IronPulse so far, and where it lives. Written at the end of the implementation
round, as a map of the work rather than a changelog.

**Current state:** 608 unit tests pass (0 failures, 0 errors, 0 skipped, 64 test classes). Debug APK
builds at 29.23 MB (SHA-256 `C7F3A8A6A2406433768B56E6D04FD8AD24E30735E80C6DC14ABADCEDF15A719C`).
`versionName = "2.1.0"`, `versionCode = 7`. Room schema v12, dataset version 4.
Lint is a hard gate (0 errors, 70 warnings). The source of truth is this working directory; the
GitHub repository at `A:\Projects\IronPulse` holds the published v2.0.1, and the 2.1.0 work in this
directory is not pushed.

---

## What changed in 2.1.0

### A. Autosave indicator and interval
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/components/AutoSaveIndicator.kt` | The small cloud that lives inside the workout-time box, left of the timer. It pops a check mark when a save lands and settles into a lighter green; there is no separate "Saved" text row any more. Drawn with Compose state, so a save does not restart the timer. |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | `AUTO_SAVE_INTERVAL_SECONDS`, `autoSaveIntervalSecondsFlow`, `setAutoSaveIntervalSeconds`; default 10 s, allowed 5/10/15/30/60. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | The autosave loop reads the interval on every turn, so a new value applies without restarting the app. `saveActiveWorkoutDraftNow()` is unchanged and still runs on `ON_STOP`. |
| `app/src/main/java/com/example/ui/screens/LogWorkoutScreen.kt` | The cloud replaces the old indicator in the quick workout bar. |
| `app/src/main/java/com/example/ui/screens/RoutineWorkoutScreen.kt` | The same cloud in the routine workout bar. |
| `app/src/main/java/com/example/ui/screens/SettingsScreen.kt` | **Autosave interval** chooser under Preferences, with the save cadence explained. |

### B. Startup update check
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/components/StartupUpdateDialog.kt` | **New.** The launch prompt: version, short release notes, **Download** with progress/install/error states, **Close**, and **Close and do not show again**. Reuses the same verified download as the manual check. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `startupUpdate`, `maybeCheckForUpdatesOnStart()`, `closeStartupUpdatePrompt()`, `dismissedUpdatePromptVersionFlow`, and the download retry that accepts the startup release. The check is silent on network failure. |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | `AUTO_CHECK_UPDATES_ON_START` (default true) and `DISMISSED_UPDATE_PROMPT_VERSION` (stored against the installed version, so it lapses after an update). |
| `app/src/main/java/com/example/MainActivity.kt` | Hosts the dialog after onboarding, a pending draft, a routine workout or a quick session is out of the way; shares the install-permission flow with the settings updater. |
| `app/src/main/java/com/example/ui/screens/SettingsScreen.kt` | **Check for updates on app start** toggle under Check for updates. |

### C. One exercise vocabulary
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/ExerciseSchema.kt` | **Canonical Title Case body parts and target muscles** (`Chest`, `Pectorals`, `Deltoids`, `Abdominals`, …), the alias table that folds short dataset words (`abs`, `delts`, `quads`, `traps`, `spine`, `Back`, `Chest`, `Legs`, `Core`, `Shoulders`), `canonicalBodyPart()`, `canonicalTarget()`, `BODY_PART_OPTIONS` and `TARGET_MUSCLES`. This is the single list the editor, the details dialog and the AI use. |
| `app/src/main/java/com/example/data/seed/DatasetSeeder.kt` | Canonicalises the dataset's body part, primary target and every synergist when seeding; `DATASET_VERSION = 4`, so an existing install picks the corrected spelling up on the next open. |
| `app/src/main/java/com/example/ui/components/ExerciseEditorDialog.kt` | Uses the shared lists and canonical initial values instead of a private copy. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | AI-created exercises canonicalise body part, target and secondary muscles; the fallback is `Abdominals`, not `Abs`. |
| `app/src/main/java/com/example/ui/components/ExerciseInfoDialogs.kt` | Renders the canonical target tags and the bulleted steps. |

### D. Instructions as steps
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/ExerciseInstructions.kt` | **New.** `splitInstructions()`: splits on lines first, then sentence boundaries, keeps existing bullet/number markers, and does not split on abbreviations or decimals. |
| `app/src/main/java/com/example/ui/components/ExerciseInfoDialogs.kt` | The INSTRUCTIONS section is a bullet list of those steps instead of one paragraph. |
| `app/src/test/java/com/example/ExerciseInstructionsTest.kt` | **New.** Paragraphs, existing lists, abbreviation dots, decimals and blank input. |

### E. Home widgets
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/screens/HomeScreen.kt` | `HomeWidget` enum and stable ids; a `LazyColumn` whose items merge the saved order with any new widget; long-press anywhere on a card starts a drag, and the order is committed once, on release. **The list is laid out live in the preview order**: `HomeWidget.previewOrder()` moves the dragged card's invisible slot to the insertion point and the other cards animate around it with `animateItem()`, so the gap under the finger is always the result. **The dragged card floats in an overlay above the list** (the source slot keeps its height but is transparent), so it stays under the finger after the slot is disposed; it has a 2 dp `ElectricCyan` outline, 1.02 scale, 20 dp elevation and an opaque `DarkBg` backdrop, and is clamped inside the viewport at the top/bottom edges. Holding near the top or bottom edge auto-scrolls with `listState.dispatchRawDelta` (88 dp zone, 280–1380 px/s by depth); a `TextHandleMove` haptic fires whenever the slot changes. The insertion index and preview use the finger plus the card geometry captured at drag start, so they keep tracking while the list scrolls. On release a 170 ms tween glides the floating card into the gap before the order is committed once. `RecentWorkoutCard` expands in place with bold exercise names, one bullet per set and a rotating arrow; its expansion state is hoisted so the floating copy matches. |
| `app/src/main/java/com/example/ui/components/HomeComponents.kt` | `HomeWidget.previewOrder()`: the visible order with the dragged card held out and re-inserted at the gap, used for every frame of the drag. `HomeWidget.moveToInsertion()`: the order after dropping `id` at an index, shared by the UI and its tests. |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | `HOME_WIDGET_ORDER` and its flow/setter; unknown ids are appended at their default place. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `homeWidgetOrder`, `setHomeWidgetOrder`. |
| `app/src/test/java/com/example/HomeWidgetTest.kt` | **New.** The merge keeps a saved order, appends a new widget and never drops one; `previewOrder` re-inserts the dragged card without losing or duplicating one, clamps an out-of-range index and returns the saved order for the card's own slot; `moveToInsertion` moves a widget up and down without losing or duplicating one. |

### F. Sliding navigation indicators
| File | What |
|---|---|
| `app/src/main/java/com/example/MainActivity.kt` | One bottom-bar pill that animates position, width and colour between destinations; it shrinks to a circle for Home. The pill is full `ElectricCyan` on every destination, and the selected Home icon is dark so it reads as strongly selected as the others. The destination content animates with `AnimatedContent`; a retained workout snapshot feeds the enter/exit transition so the session is not rebuilt mid-animation. |
| `app/src/main/java/com/example/ui/screens/AiCoachScreen.kt` | One sliding underline for AI Coach Chat / Routine Generator / Saved Routines, replacing the per-tab indicator. |

### G. Body weight frozen at the workout
| File | What |
|---|---|
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | Schema v11. `MIGRATION_10_11` backfills `logged_sets.bodyWeightKg` with the latest weigh-in at or before the workout end, then the earliest weigh-in, then the profile weight. Registered in the builder. `onOpen` then runs **the same repair on every launch, whatever the schema version** (`NULLIF(:profileWeightKg, 0)`), and retags custom bodyweight exercises before syncing set types. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | Both finish paths stamp the final profile weight on every saved set before writing the session. A profile edit therefore affects only new workouts. The profile flow merges the DataStore mirror with the Room profile and treats 0 as "not set", so a zero preference cannot shadow a stored weight; `resolveBodyWeightKg()` uses that value for both finish paths. |
| `app/src/main/java/com/example/data/model/BodyWeightTimeline.kt`, `Entities.kt` | Comments now say the stored value is authoritative; the fallback remains only for a set still in progress. `ExerciseType.BODYWEIGHT` / `isBodyweight()` gives the type one meaning. |
| `app/src/test/java/com/example/DatabaseUpgradePathTest.kt` | Opens a real v10 database and checks the 10 → 11 backfill picks the weigh-in at the workout's date, not today's weight. |

### H. The `0KG` bodyweight regression (round 8)
| File | What |
|---|---|
| `app/src/main/java/com/example/data/dao/Daos.kt` | `repairMissingBodyWeights(profileWeightKg)`: idempotent, fills `logged_sets.bodyWeightKg` only where it is still <= 0, resolving the weigh-in at or before the workout end, then the earliest weigh-in, then the profile weight (only when positive). `retagCustomBodyweightExercises()`: custom `STANDARD_WEIGHT` rows with `Bodyweight` equipment and only zero-load history become `ADDED_WEIGHT`, so their 0 now means "bodyweight", not "0 kg". |
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | `onOpen` retags first, then repairs snapshots, then `syncLoggedSetExerciseTypes()`. Runs on every open, including installs already at v11. |
| `app/src/main/java/com/example/data/model/WorkoutMetrics.kt` | `loadLabel()` and `effectiveWeightKg()` name only known bodyweight types (`BODYWEIGHT`, `ADDED_WEIGHT`); an unknown or standard type uses its own weight (default 0), so a zero-load standard set no longer borrows the profile weight. |
| `app/src/main/java/com/example/data/model/BodyWeightTimeline.kt` | `isBodyweightTagCandidate()` and `matchesIsolatedWeight()` restrict the `BW:` tag to actual bodyweight sets, so a zero-load standard set cannot add a tag that then shows `0 kg`. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `availableAddedWeights` and `progressChartPoints` use those helpers; the Progress filter uses `matchesIsolatedWeight`. |
| `app/src/main/java/com/example/data/model/MonthlyExerciseAnalyzer.kt` | The monthly summary describes only bodyweight types as bodyweight; an empty barbell reads `0kg`. |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | Profile weight default is 0.0, not 75.0; `storedProfileWeightKg()` exposes the stored value for the merge. |
| `app/src/test/java/com/example/BodyWeightRepairTest.kt` | **New.** Zero snapshots are repaired from the timeline/profile; positive snapshots are untouched; zero profile weight is ignored; retagging only touches zero-load custom bodyweight rows; a tagged standard zero-load set is rejected. |
| `app/src/test/java/com/example/WorkoutLoadTest.kt`, `MonthlyExerciseAnalyzerTest.kt` | Extended for the retagged types, unknown types and empty-barbell labels. |

### I. Version, database and build
| File | What |
|---|---|
| `app/build.gradle.kts` | `versionCode = 7`, `versionName = "2.1.0"`. |
| `app/src/test/java/com/example/ExerciseSchemaTest.kt` | Canonical spellings, aliases and the editor vocabulary. |
| `app/src/test/java/com/example/DatasetSeederTest.kt` | The seeded rows carry the display spelling, not the dataset's lower-case one. |
| Build | `:app:testDebugUnitTest` 608/608 across 64 classes, `:app:lintDebug` 0 errors (70 warnings), `:app:assembleDebug` 29.23 MB. |

### J. Profile weigh-in panel and Home build stamp (round 9)
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/screens/ProfileScreen.kt` | The weigh-in summary and the full log share one `LazyColumn` item (`weigh_in_logs_panel`), so the gap above and below the panel is identical in both states. `WeighInLogsPanel` cross-animates the two states with matching 280 ms `expandVertically`/`shrinkVertically`; the heading row is `heightIn(min = 48.dp)` so **Hide all** cannot shift it. The open state is one `Card` (`weigh_in_logs_card`) holding every entry, separated by 1 dp `DarkBorder` `HorizontalDivider`s; each row keeps its delete button and `delete_weigh_in_<id>` tag. |
| `app/src/main/java/com/example/ui/screens/HomeScreen.kt` | `AppVersionFooter()` is the last `LazyColumn` item (`app_version_footer`) after the reorderable widgets, so Home shows the build stamp like the other tabs and it moves with the last widget. |
| `app/src/test/java/com/example/WeighInLogsPanelTest.kt` | **New.** The collapsed summary opens into exactly one log card with a row for every weigh-in, and the summary reports the full count. |

### K. Customize Home and portrait-only (round 10)
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/components/HomeComponents.kt` | `HomeWidget` keeps its stable ids and gains `title`, `description`, `defaultEnabled` and `customizable`. `PHOTO` (`photo`) and `GOAL` (`goal`) are optional and hidden by default; the original eight stay visible. `defaultVisible()`, `defaultHiddenIds`, `resolve(order, hiddenIds)`, `available`, `add`, `remove` and `move` keep a saved page complete across new, removed and unknown ids. `merge` still inserts every known widget; `resolve` filters the hidden set. |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | `HomeWidgetConfig(order, hiddenIds)` with a nullable hidden set; `HOME_WIDGET_HIDDEN`, `HOME_WIDGET_PHOTO_PATH` and `HOME_WIDGET_WEEKLY_GOAL` (default 3, clamped 1..7). `setHomeWidgetConfig` writes order and hidden ids in one atomic edit; `resetHomeWidgets` removes only the four widget keys. |
| `app/src/main/java/com/example/util/WidgetPhotoStore.kt` | **New.** App-private `files/home_widget_media`, 16:9 centre crop, downscale, staged JPEG write, `isUsable`, safe `delete` that refuses paths outside its directory, `deleteUnreferenced` and `deleteAll`. |
| `app/src/main/java/com/example/ui/components/HomeWidgetCards.kt` | **New.** `HomePhotoWidget` (picker, replace, remove, loading/empty/unreadable placeholder), `HomeWeeklyGoalWidget` (count, target, reached state, tune button), `HomeWidgetsEmptyState`, `WeeklyGoalStepper` and `WeeklyGoalDialog`. |
| `app/src/main/java/com/example/ui/components/HomeWidgetManagerSheet.kt` | **New.** `HomeWidgetManagerSheet` and the testable `HomeWidgetManagerContent`: enabled rows with **Up**/**Down**/**Remove**, available rows with **Add**, inline photo controls and weekly-goal stepper. |
| `app/src/main/java/com/example/ui/screens/HomeScreen.kt` | Collects the config, photo path, goal and photo error. The tune button (`home_widget_manage_button`) opens the manager; Home renders the photo/goal cards and the empty state, and hosts the manager sheet, goal dialog and photo-error dialog. The existing drag path is unchanged. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `homeWidgetConfig`, `homeWidgetPhotoPath`, `homeWidgetWeeklyGoal`, `widgetPhotoError`, the config/goal setters, `importWidgetPhoto`/`clearWidgetPhoto`/`clearWidgetPhotoError` under one `Mutex`, and `restoreDefaultHomeWidgets(onResult)`. Preference write failures are logged, not fatal. `deleteAllAppData` removes the widget photos under the same mutex. |
| `app/src/main/java/com/example/ui/screens/SettingsScreen.kt` | **Home Widgets → Restore Default Home Widgets** card, irreversible-warning dialog with separate **Cancel**/**Restore Defaults**, and restored/failed messages. The Delete App Data copy now names the widget layout, customizations and saved photos. |
| `app/src/main/AndroidManifest.xml` | `MainActivity` is `android:screenOrientation="portrait"`. |
| `app/src/test/java/com/example/HomeWidgetTest.kt` | Expanded: optional defaults, `resolve` with a null/empty/explicit hidden set, add/remove/move, clamping and no-ops. |
| `app/src/test/java/com/example/WidgetPhotoStoreTest.kt` | **New.** Crop both directions, unchanged 16:9, staged write, usable path, cleanup with and without references, refusal outside the directory, no `.tmp` leftovers. |
| `app/src/test/java/com/example/HomeWidgetPreferencesTest.kt` | **New.** The reset round trip restores all four widget keys and leaves an unrelated setting alone. |
| `app/src/test/java/com/example/HomeWidgetManagerTest.kt` | **New.** Add/remove/reorder reporting, disabled ends, inline photo/goal controls, missing-routine explanation and photo error. |
| `app/src/test/java/com/example/HomeWidgetCardsTest.kt` | **New.** Photo empty/missing state, goal count and reached state, tune button, Home empty state, stepper limits and goal dialog. |
| Build | `:app:testDebugUnitTest` 536/536 across 59 classes, `:app:lintDebug` 0 errors (70 warnings), `:app:assembleDebug` 28.3 MB. |

### L. Multi-provider AI, heatmap date math and routine rest (round 11)
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/ActivityHeatmap.kt` | Local calendar arithmetic for the 12-month grid: `startOfDay()`, `addDays()`, `mondayOf()` and `weeksEndingAt()` use `Calendar`, never fixed 24-hour steps. `DAY_MS` is now documented as a duration constant only. Time still saturates at 90 minutes, Volume at 20,000 kg, and a trained day keeps a visible floor. |
| `app/src/main/java/com/example/data/ai/AiModels.kt` | Provider ids, model descriptors and three-state capabilities, normalized messages/tool calls/results, tool definitions with `READ_ONLY` permission and a 16 KiB result cap, generation config, normalized finish reasons and sanitized `AiException` kinds. |
| `app/src/main/java/com/example/data/ai/AiProvider.kt` | `AiProvider` adapters for Google, OpenAI, Anthropic, OpenRouter, xAI and the custom endpoint; `AiProviderRegistry`; `providerCall` rethrows cancellation instead of turning it into a provider failure. Hosted base URLs are fixed, so a saved key cannot be redirected to another host. |
| `app/src/main/java/com/example/data/ai/OpenAiProtocol.kt`, `AnthropicProtocol.kt`, `GeminiProtocol.kt` | Per-provider request/response conversion, native tool calls, model catalog parsing and capability reporting. Gemini keeps its curated fallback list; the OpenAI-compatible protocol also reads the legacy single `function_call` shape. |
| `app/src/main/java/com/example/data/ai/AiCompatibilityProtocol.kt` | The constrained text fallback: a fenced tool envelope, a single-call shape, a per-turn call cap, and `looksLikeToolRequest()` so an envelope is never shown as prose. |
| `app/src/main/java/com/example/data/ai/AiHttp.kt` | OkHttp transport, error normalization, one retry for 429/5xx, and a no-redirect client for custom endpoints. TLS certificate checks are never disabled. |
| `app/src/main/java/com/example/data/ai/AiConfigurationRepository.kt` | Per-provider DataStore configuration: key, model, base URL, tool mode and acknowledged endpoint. `activeProviderFlow` and `configurationFlow(provider)` keep credentials associated with the provider that owns them. |
| `app/src/main/java/com/example/data/ai/AiEndpointValidator.kt` | URL validation/normalization, chat and models path derivation, loopback/private-network HTTP policy, stable consent identity, and rejection of URL credentials, fragments and non-HTTP schemes. |
| `app/src/main/java/com/example/data/ai/AiTools.kt` | Canonical read-only registry and dispatcher: `search_exercises`, `get_exercise_details`, `list_exercises`, `get_routine`, `list_routines`. Argument validation, ranking, pagination, byte caps, structured errors and cancellation propagation; no SQL, filesystem, network or code execution. |
| `app/src/main/java/com/example/data/ai/AiConversationEngine.kt` | Bounded provider-independent loop: 4 rounds, 12 executed calls, 90 s timeout, one retry, per-conversation deduplication, native-to-text fallback in `AUTO`, a final tool-free request when the budget is exhausted, and cancellation that stays cancellation. |
| `app/src/main/java/com/example/data/ai/AiService.kt` | The single app-facing AI facade: active configuration, known/discovered models, connection test, consent enforcement for custom endpoints, text/chat completion and configuration writes. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | All AI call sites now go through `AiService`; provider/model state, discovery/loading/error state, connection tests, provider-aware errors, chat with tools, and routine rest timer start. Legacy `GeminiSummary` storage names remain for data compatibility. |
| `app/src/main/java/com/example/ui/screens/SettingsScreen.kt` | Provider chips, per-provider key field, model selector dialog with live catalog/manual id/refresh/empty/error states and capability badges, tool-mode selector, custom endpoint field, HTTP warning, first-use consent dialog and provider-aware key help. |
| `app/src/main/java/com/example/data/model/RoutineModels.kt` | `RoutineExerciseItem.restSeconds` (0..600), JSON write only when non-zero, and legacy JSON parsing to 0. |
| `app/src/main/java/com/example/ui/screens/CreateRoutineScreen.kt` | Per-entry **Default rest after each set** control (-15/+15/Off) and the "45s rest" badge. |
| `app/src/main/java/com/example/ui/screens/RoutineWorkoutScreen.kt` | A completed routine set starts the rest timer when its entry has a non-zero default; manual timer changes never rewrite the routine. |
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | Schema 12 and `MIGRATION_11_12`, which creates the nine hot-query indexes. `MIGRATION_11_12` is registered with the full chain. |
| `app/src/main/java/com/example/data/model/Entities.kt` | Index declarations for workout sessions, logged sets, saved routines, body-weight logs and chat sessions/messages, matching the migration. |
| `app/src/main/java/com/example/data/dao/Daos.kt` | `deleteSessionWithMessages()` is a single `@Transaction`, so a chat session and its messages cannot be half-deleted. |
| `app/src/main/java/com/example/data/api/GeminiClient.kt` | **Removed.** It was unused by production code after the shared AI layer landed. The `GeminiSummary` entity/table and legacy DataStore keys stay because they are storage contracts. |
| `app/src/test/java/com/example/ActivityHeatmapDstTest.kt` | **New.** Local midnight and `addDays` across both 2026 DST transitions, a late-evening session, seven distinct midnights per week, the transition day inside its week, and a Monday start. |
| `app/src/test/java/com/example/AiProtocolConversionTest.kt` | **New.** OpenAI, Anthropic, Gemini and compatibility request/response shapes, multiple/legacy tool calls, argument normalization, model catalogs and capability parsing. |
| `app/src/test/java/com/example/AiToolExecutionTest.kt` | **New.** Tool validation/errors, ranking, pagination, routine rest output, byte cap, handler cancellation, native execution, dedupe, text fallback, AUTO/NATIVE behavior, call/round budgets, retry, timeout, outer cancellation and empty answers. |
| `app/src/test/java/com/example/AiEndpointValidatorTest.kt` | **New.** HTTPS normalization, `/v1` and full-path trimming, local/private HTTP, public HTTP rejection, URL credentials/fragments/schemes, consent identity and local-host detection. |
| `app/src/test/java/com/example/RoutineRestDefaultsTest.kt` | **New.** JSON round trip, zero omission, legacy JSON, clamping, per-entry differences, missing catalog exercise and AI tool visibility. |
| `app/src/test/java/com/example/DatabaseUpgradePathTest.kt` | Extended with the real 11 -> 12 migration, all nine indexes and their columns, and data survival. |
| `app/src/test/java/com/example/ExampleRobolectricTest.kt` | The three obsolete `GeminiClient` tests were removed with the class. |
| Build | `:app:testDebugUnitTest` **608/608 across 64 classes**, `:app:lintDebug` **0 errors (70 warnings)**, `:app:assembleDebug` **29.23 MB**. |

---

## Older rounds

The sections below map the work of earlier rounds and are kept as history.

### A. The load a set moved (the bodyweight volume bug)
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/WorkoutMetrics.kt` | The one rule: the external load for a barbell set, the body weight plus the added load for a weighted bodyweight set, the body weight for a bodyweight set, and nothing at all for a cardio set. Also the one Epley formula and the one way a set's load is written. |
| `app/src/main/java/com/example/ui/components/WorkoutHistoryComponents.kt` | The session VOLUME tile used the external load only, so a bodyweight session read as zero and the tile was hidden. It now uses the shared rule. |
| `app/src/main/java/com/example/ui/screens/ProgressScreen.kt` | The per workout set rows showed "+0 kg x 8 reps" for a bodyweight set. They now show "80 kg BW x 8 reps", the same text the history uses. The "BW:" tag also filters the session history by the body weight it names. |
| `app/src/main/java/com/example/data/model/WorkoutDraft.kt` | The auto save blob did not carry the body weight, so a restored workout was measured against today's weight. |
| `app/src/main/java/com/example/data/model/MonthlyExerciseAnalyzer.kt` | The monthly report resolved the body weight by timestamp; it now resolves it per set, so the report and the screens agree. |
| `app/src/test/java/com/example/WorkoutLoadTest.kt` | **New.** The load rule, the volume, the one rep max, the load label and the auto save round trip. |

---

## Where the features of 2.0.0 live

### A. The seven day routine model
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/Weekday.kt` | **New.** The seven weekdays: the names, the ISO numbering (1 = Monday … 7 = Sunday, the same numbering `ActivityHeatmap.isoDayOfWeek` already used), the display order for a Monday-first and a Sunday-first week, and reading a weekday out of a name or a number. |
| `app/src/main/java/com/example/data/model/RoutineSchedule.kt` | **New.** Builds the seven slots out of a routine: a weekday the source named is kept, a workout with no weekday named is laid out on the weekdays that are left over, and every weekday nothing was assigned to is a rest day. |
| `app/src/main/java/com/example/data/model/RoutineModels.kt` | `RoutineExerciseItem.weekday` replaces `dayNumber`; `RoutineDay` is keyed by weekday and knows whether it is a rest day; `parseDays` returns the training days and `parseWeek` the seven slots; the JSON parser reads a named weekday, a new `weekday` key or the old numbered slot. |
| `app/src/main/java/com/example/data/model/RoutineDayClamp.kt` | Now clamps a weekday into the week. A routine cannot be shortened any more, so the only thing left to clamp is a day that is not part of the week. |
| `app/src/main/java/com/example/data/model/WorkoutDraft.kt` | The autosave blob carries the weekday. A draft written before this reads the old `dayNumber` and resolves it against the week start. |
| `app/src/main/java/com/example/data/model/PredefinedRoutines.kt` | The three starter routines name the weekdays they train on. |

### B. The migration of the old routines
| File | What |
|---|---|
| `app/src/main/java/com/example/data/db/RoutineScheduleMigration.kt` | **New.** Binds the old numbered training days to real weekdays: the first day of a split becomes the first day of the week, the second the second day. Everything that says what to train is kept. |
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | `MIGRATION_9_10` adds the `scheduleVersion` flag to `saved_routines`; the open callback runs the migration for the routines that still carry the old format. Each routine is written on its own, so an interrupted run leaves the rest to be migrated next time. |
| `app/src/main/java/com/example/data/dao/Daos.kt` | `getRoutinesNeedingScheduleMigration()` and `updateRoutineSchedule()`. |
| `app/src/main/java/com/example/data/model/Entities.kt` | `SavedRoutine.scheduleVersion`. |

### C. The Home dashboard
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/HomeDashboard.kt` | **New.** The numbers behind the dashboard: the qualifying rule for a training day, the lifetime count, the rolling seven day heat map, the week totals and the week boundaries. Pure functions, so they can be verified without a phone. |
| `app/src/main/java/com/example/data/model/WorkoutMetrics.kt` | **New.** The one definition of a session's duration and of a set's volume. The heat map counted only the external load while the Progress chart counted the load actually lifted; both use this now. |
| `app/src/main/java/com/example/ui/screens/HomeScreen.kt` | **New.** The dashboard: the greeting and the date, today's workout, the week of the scheduled routine, the quick actions, the stat tiles, the heat map, the weigh-in, the last workout and the line of the day. |
| `app/src/main/java/com/example/ui/components/HomeComponents.kt` | **New.** The rolling heat map, the stat tile and the bundled quotes. |
| `app/src/main/java/com/example/MainActivity.kt` | The `Home` destination, the hand built bottom bar with the circular Home button, and the Home start destination. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `homeHeatmap`, `lifetimeTrainingDays`, `weekTotals`, `recentWorkout`, `activeRoutine`, `activeRoutineDays`, `setActiveRoutine`, `requestSavedRoutinesTab`. |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | `WEEK_STARTS_ON_MONDAY` and `ACTIVE_ROUTINE_ID`. |

### D. The week planner and the AI
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/screens/CreateRoutineScreen.kt` | The week planner: seven chips with the exercise count of each day, the rest days marked, and the day that is open is where new exercises land. |
| `app/src/main/java/com/example/ui/components/DayDropdown.kt` | The weekday picker, listing the seven days in the athlete's week order with the count of each. |
| `app/src/main/java/com/example/data/model/AiRoutineSchedule.kt` | **New.** Reads an AI answer into the seven slots. The scheduling rules live here, not in the prompt: a named weekday is kept, unnamed workouts are laid out from the start of the week, two entries that claim the same weekday are merged, and an answer that cannot be read is refused rather than half saved. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | The three routine prompts now ask for the weekdays of a week, and `weekdayPromptRules()` carries the athlete's week start into them. |
| `app/src/main/java/com/example/ui/screens/AiCoachScreen.kt` | "Schedule this week" on a saved routine, and the request that opens the Saved Routines tab from elsewhere in the app. |

---

## Where the fixes from 2.0.1 live

### A. A closed app lost the workout in progress
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/WorkoutDraft.kt` | **New.** `WorkoutDraft` (the session title, start time, exercise ids, every set, the routine metadata) and `WorkoutDraftCodec`, which encodes and decodes it. An unreadable draft is dropped rather than crashing on startup. |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | `ACTIVE_WORKOUT_DRAFT` key, `activeWorkoutDraftFlow`, `saveWorkoutDraft`, `clearWorkoutDraft`. One key, overwritten on every save, so the draft cannot grow without bound. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `saveActiveWorkoutDraftNow()`, `restorePendingWorkoutDraft()`, `discardPendingWorkoutDraft()`, `renameActiveWorkout()`, the 10 s loop in `init`, and the draft load on startup. `AUTO_SAVE_INTERVAL_MS = 10_000`. |
| `app/src/main/java/com/example/MainActivity.kt` | The "Unfinished workout" dialog, and an `ON_STOP` observer that saves the workout the moment the app goes to the background. `onDismissRequest` does nothing: an accidental tap outside must not discard the workout. |
| `app/src/main/java/com/example/ui/components/AutoSaveIndicator.kt` | **New.** The "Saved 5s ago" indicator under the workout title. |
| `app/src/main/java/com/example/ui/screens/LogWorkoutScreen.kt` | The tappable title and the rename dialog; the auto save indicator in the tray header. |
| `app/src/main/java/com/example/ui/screens/RoutineWorkoutScreen.kt` | The auto save indicator in the routine header. |
| `app/src/test/java/com/example/Round6FeaturesTest.kt` | **New.** The draft round trip, including the routine day and its targets. |

### B. A profile picture
| File | What |
|---|---|
| `app/src/main/java/com/example/util/MediaStore.kt` | **New.** The shared copy helper: the picker's grant is revoked the moment the picker closes, so the bytes are copied into the app's own storage while the result is warm. |
| `app/src/main/java/com/example/util/ProfileMediaStore.kt` | **New.** The avatar: one file, one fixed name, the old picture deleted when it is replaced. |
| `app/src/main/java/com/example/util/ExerciseMediaStore.kt` | Now uses `MediaStore`, so there is one copy implementation rather than two. |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | `PROFILE_AVATAR_PATH`, `profileAvatarPathFlow`, `setProfileAvatarPath`. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `profileAvatarPath`, `setProfileAvatar`, `clearProfileAvatar`; the file is deleted by "delete all app data" too, which a database wipe would not have done. |
| `app/src/main/java/com/example/ui/screens/ProfileScreen.kt` | The tappable avatar, the gallery picker, the remove confirmation and the "could not use that picture" dialog. |

### C. AI generated exercises were labelled "Created by you"
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/Entities.kt` | `Exercise.isUserCreated` and `Exercise.isAiCreated`. An AI registered exercise is `isCustom` too, so the AI flag has to win. |
| `app/src/main/java/com/example/ui/screens/LogWorkoutScreen.kt` | The marker on the exercise card. |
| `app/src/main/java/com/example/ui/components/ExerciseInfoDialogs.kt` | The marker in the details dialog. |

### D. Saving an exercise gave no confirmation
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/components/ExerciseEditorDialog.kt` | `SaveConfirmation`: a circle springs in and the check mark lands in it. The dialog stays open and "Cancel" becomes "Close". |

### E. A new weigh-in rewrote the isolated weight tag
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/Entities.kt` | `LoggedSet.bodyWeightKg`: the body weight the set was done at. |
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | `MIGRATION_8_9`, schema v9. |
| `app/src/main/java/com/example/data/model/BodyWeightTimeline.kt` | `bodyWeightForSet` and `bodyWeightForSetOrFallback`: the one resolver. The snapshot wins; a set without one falls back to the current profile weight. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | The snapshot is written when a set is created. `availableAddedWeights` and `progressChartPoints` read the per set weight, so two sets done at different body weights are two different tags. |
| `app/src/main/java/com/example/ui/components/WorkoutHistoryComponents.kt` | The history reads the set's own weight. It used to ignore its timestamp argument and always use today's weight. |

### F. The green prescription tag was too long
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/RoutineModels.kt` | `shortPrescription`: any prescription is reduced to "<sets> sets x <reps> reps". Rep ranges are kept. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | All three AI prompts ask for exactly that shape, and forbid a load, equipment and commentary in it. They also forbid the athlete's body weight in the `weight` field, which is what put "48 kg" on a bodyweight movement. |
| `app/src/main/java/com/example/ui/components/RoutineComponents.kt` | The green tag shows the short form. |

### G. Default added weights in a routine
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/RoutineModels.kt` | `RoutineExerciseItem.targetAddedWeightKg`, written and read by the JSON round trip in **both** branches of the parser. The matched branch overwrites other fields from the catalog, so a field read only in the unmatched branch would have been lost for every exercise in the library. |
| `app/src/main/java/com/example/ui/screens/CreateRoutineScreen.kt` | The name opens the animated added weight panel; the "+20 kg" badge; one panel open at a time. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `withRoutineAddedWeight` turns the exercise into an added weight exercise for the session, and the set is pre-filled with the prescribed added weight. |
| `app/src/test/java/com/example/RoutineAddedWeightTest.kt` | **New.** The badge, the one line rule and the panel that opens on the name. |

### H. Version and lint
| File | What |
|---|---|
| `app/build.gradle.kts` | `versionCode = 3`, `versionName = "1.1.0-release"`. `lint { abortOnError = true }` is back on: the four errors that forced it off are fixed. |
| `app/src/main/java/com/example/util/IronPulseApp.kt` | `ImageDecoderDecoder` is registered only on API 28+, which is what its comment always claimed. |
| `app/src/main/java/com/example/util/VibrationHelper.kt` | The API 26 `Vibrator` overload is suppressed: every caller sits behind an API 26 check, which lint cannot see through a separate function. |
| `app/src/main/java/com/example/ui/components/ExerciseMediaImage.kt` | The two Media3 `@UnstableApi` members are opted into in an isolated `makeVideoPlayerView` helper. |

### I. The keyboard came back on its own
| File | What |
|---|---|
| `app/src/main/java/com/example/MainActivity.kt` | `KeepTheKeyboardFromComingBack()`: the focus is dropped when the keyboard is dismissed, and on the first frame for a focus that came back with the saved state. Without it a field stays selected after the keyboard is gone, and the next launch from the recents brings the keyboard up by itself. |
| `app/src/test/java/com/example/KeyboardFocusTest.kt` | **New.** A field that comes back focused is dropped on the first frame. |

---

## Where the fixes from 1.1.x live

### A. Crash on update / first launch
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | `onboardingCompleted` now also treats an existing profile or any logged data as done, so an update no longer forces an existing athlete back through onboarding and overwrites their profile |
| `app/src/main/java/com/example/data/repository/FitnessRepository.kt` | New `hasAnyLoggedData()` and `weightLogCount()` |
| `app/src/main/java/com/example/data/dao/Daos.kt` | New `BodyWeightDao.weightLogCount()` |
| `app/src/test/java/com/example/DatabaseUpgradePathTest.kt` | **New.** 7 tests walking a real v3 and a real v6 database through the app's full migration chain. The first test that ever covers an upgrade, which is how the crash got through. |

### B. Immersive mode
| File | What |
|---|---|
| `app/src/main/java/com/example/MainActivity.kt` | `goFullScreen()` hides both system bars with transient swipe behaviour, re-applied in `onWindowFocusChanged`. The app Scaffold consumes all insets so nothing reserves space for the bars. `imePadding()` on the root raises the whole app above the keyboard. |
| `app/src/main/java/com/example/ui/screens/RoutineWorkoutScreen.kt` | `imePadding()` on the workout root |
| `app/src/main/java/com/example/ui/screens/LogWorkoutScreen.kt` | `imePadding()` on the quick-workout tray |

### C. Onboarding
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/screens/OnboardingScreen.kt` | Icon scale pop, page fade + slide on the pager, headline offset slide, staggered field entrances, spring page dots. The jitter was the missing `imePadding()` plus an unweighted scroll column; both fixed. Every feature page expanded. |

### D. Exercise editor media and the new types
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/components/CustomExerciseComponents.kt` | `EXERCISE_TYPE_OPTIONS` was missing CARDIO entirely — added. New `onAttachMedia` / `onRemoveMedia` / `hasAttachedMedia` parameters on `CustomExerciseDialog` with a media row. |
| `app/src/main/java/com/example/ui/screens/CreateRoutineScreen.kt` | Gallery picker added; deferred until the new exercise has an id |
| `app/src/main/java/com/example/ui/screens/LogWorkoutScreen.kt` | Same picker wiring, same deferral |
| `app/src/test/java/com/example/ExerciseTypeOptionTest.kt` | **New.** 6 tests on type coverage, the cardio field set and the dataset classification helper |

### E. AI data sharing off by default
| File | What |
|---|---|
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | `shareAthleteDataWithAi` default was `true`; now `false` in both the flow and `AppSettings`. The promise was already in the UI; only the reality was wrong. |

### F. The exercise list was animating
| File | What |
|---|---|
| `app/src/main/java/com/example/util/IronPulseApp.kt` | New `stillFrames(context)` ImageLoader that registers **no** animated decoder, so a GIF request falls through to Coil's built-in `BitmapFactoryDecoder` and decodes frame one as a static bitmap. Shares the disk cache with the animated loader. |
| `app/src/main/java/com/example/ui/components/ExerciseMediaImage.kt` | `ExerciseGifThumbnail` now loads through that loader; a local video skips the image request entirely and shows only the play badge |
| `app/src/test/java/com/example/StillFrameMediaTest.kt` | **New.** 5 tests asserting which decoder each loader hands a GIF to. A screenshot cannot tell frame one of a still from frame one of an animation, which is how the bug survived a visual check. |

### G. Tapping an exercise name during a workout
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/screens/RoutineWorkoutScreen.kt` | The routine workout had no tap target at all. `onShowDetails` added to `RoutineExerciseExecutionCard`, wired to the same `ExerciseDetailDialog` the Exercises tab uses. |
| `app/src/main/java/com/example/ui/screens/LogWorkoutScreen.kt` | Quick workout path (already wired, kept) |

### H. Keyboard covering the set fields
| `MainActivity.kt`, `RoutineWorkoutScreen.kt`, `LogWorkoutScreen.kt`, `OnboardingScreen.kt` | `imePadding()` so the focused field is never covered and the list reflows to it |

### I. Pre-made routines button and sheet
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/screens/AiCoachScreen.kt` | The square button used `Icons.Default.AutoAwesome`, the same AI sparkle as the Gemini summary. Now `FitnessCenter`. |
| `app/src/main/java/com/example/ui/components/PredefinedRoutinesSheet.kt` | One uniform panel surface instead of nested cards with mismatched corners; slide-and-fade entrance; content padding so nothing touches the edge |

### J. AI coach chat
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/screens/AiCoachScreen.kt` | Copy button moved inside the message card as its own last row, icon only, "Copy" text removed. The app version removed from the conversation, where it split the thread, and placed at the foot of the history sidebar. |
| `app/src/main/java/com/example/ui/components/AppVersionFooter.kt` | Gained `textAlign` and `compact` so the sidebar can reuse it without the tab's spacing |

### K. Exercise fields, and low-level editing
| File | What |
|---|---|
| `app/src/main/java/com/example/ui/components/ExerciseEditorDialog.kt` | **New.** The full editor: name, muscle group tag, exercise type (with a live preview of the fields it logs), equipment, body part, target muscle, secondary muscles, instructions, media, and the dataset keys shown read only. |
| `app/src/main/java/com/example/ui/components/ExerciseInfoDialogs.kt` | Pen icon added to the detail header, tinted red for a library row. New `onEdit` parameter. |
| `app/src/main/java/com/example/data/dao/Daos.kt` | New unguarded `updateLibraryExercise`, plus `deleteUserCreatedExercises` / `deleteAiCreatedExercises` and the three counts the revert reports |
| `app/src/main/java/com/example/data/repository/FitnessRepository.kt` | New `updateLibraryExercise` and `revertCatalogToDataset` returning a `RevertReport` |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | New `saveExerciseEdit` (one entry point that routes library rows to the unguarded write and owned rows to the guarded one, both complete) and `revertCatalogToDatabase` |
| `app/src/main/java/com/example/data/seed/LibraryEditTracker.kt` | **New.** Records which library rows the athlete edited, so the dataset reseed that runs on every app open does not silently undo the repair. Cleared only by the revert. |
| `app/src/main/java/com/example/data/seed/DatasetSeeder.kt` | The reseed now skips rows in that tracker |
| `app/src/main/java/com/example/ui/screens/SettingsScreen.kt` | **New** "Revert to Original Database" card with keep-switches for user-created and AI-created exercises (both default to keep) and a confirmation listing what happens |
| `app/src/main/java/com/example/ui/components/WorkoutHistoryComponents.kt` | The history list showed only reps/hold and a body weight. A cardio set now shows its distance and time instead. |
| `app/src/test/java/com/example/LibraryExerciseEditingTest.kt` | **New.** 11 tests: retyping, full-field writes, logged history untouched by a retag, revert by dataset id, row ids surviving a revert, the keep switches, workouts and routines untouched, and the tracker's three properties |

### L. The AI parser dropping "decline"
| File | What |
|---|---|
| `app/src/main/java/com/example/data/model/RoutineModels.kt` | New `resolveAgainstSource`: matches the athlete's own pasted line and only overrides when the source carries a modifier the AI dropped. The parser itself was already correct; the loss was in the ViewModel taking the exact-name hit on the flattened name. |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | The AI import path consults the source first |
| `app/src/test/java/com/example/ModifierParsingTest.kt` | **New.** 11 tests, including "decline push ups must not collapse onto a plain push up" and the mirror case (a plain push up must not be wrongly upgraded) |

---

## Core architecture

| Path | Role |
|---|---|
| `app/src/main/java/com/example/MainActivity.kt` | Single activity. Immersive window, onboarding gate, tab Scaffold and NavHost |
| `app/src/main/java/com/example/util/IronPulseApp.kt` | Coil `ImageLoaderFactory` (animated decoders for the detail view) and the still-frame loader for lists |
| `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` | All app state and side effects |
| `app/src/main/java/com/example/data/repository/FitnessRepository.kt` | The only place DAOs are called from |
| `app/src/main/java/com/example/data/dao/Daos.kt` | Room DAOs and SQL |
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | Schema v12, `MIGRATION_1_2` through `MIGRATION_11_12`, and the open/callback seeding. Contains **no mock athlete data** |
| `app/src/main/java/com/example/data/model/Entities.kt` | `Exercise`, `LoggedSet`, `WorkoutSession`, `SavedRoutine`, `BodyWeightLog`, `UserProfile`, chat and summary entities |
| `app/src/main/java/com/example/data/seed/DatasetSeeder.kt` | Reads `assets/exercises.json` (1,334 exercises) and upserts it, never touching a custom row |
| `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt` | DataStore settings: units, rest timer, autoplay, AI data sharing, onboarding flag, profile mirror |
| `app/src/main/java/com/example/data/ai/AiService.kt` | The single AI facade; provider adapters, model discovery, consent, retries and tool execution live in this package |
| `app/src/main/java/com/example/util/ExerciseMediaStore.kt` | Copies a gallery pick into `filesDir/exercise_media/` and returns the path to persist. The picker's `content://` uri is revoked as soon as the picker closes, so only a path the app owns can be stored |
| `app/src/main/java/com/example/data/seed/LibraryEditTracker.kt` | Which library rows the athlete edited, so the reseed leaves them alone — and so the AI backfill does not re-flag a renamed row as AI generated |

### Screens
| File | Role |
|---|---|
| `ui/screens/HomeScreen.kt` | The landing screen: today's workout, the week, the quick actions, the stats, the heat map, the weigh-in, the last workout |
| `ui/screens/LogWorkoutScreen.kt` | Exercises tab: search, category chips, body-part picker, quick workout tray |
| `ui/screens/ProgressScreen.kt` | Volume, 1RM, training days, activity heatmap, per-exercise analysis and the monthly summary |
| `ui/screens/ProfileScreen.kt` | Profile, weigh-ins, settings entry |
| `ui/screens/SettingsScreen.kt` | Units, week start, timers, autoplay, AI data sharing, provider/model/API key, custom endpoint consent, data management, catalog revert |
| `ui/screens/AiCoachScreen.kt` | Coach chat, routine generator, saved routines, pre-made routines |
| `ui/screens/CreateRoutineScreen.kt` | The week planner: seven days, the exercises of each, the day that is open |
| `ui/screens/RoutineWorkoutScreen.kt` | Running a saved routine |
| `ui/screens/OnboardingScreen.kt` | First-run landing pages, six steps ending in the profile form |
| `ui/screens/UnstructuredWorkoutDialog.kt` | Paste-a-workout parser flow |
| `ui/screens/PromptWorkoutRoutineDialog.kt` | Natural-language routine generation |

### Components
| File | Role |
|---|---|
| `ui/components/HomeComponents.kt` | The rolling heat map, the stat tile and the bundled quotes |
| `ui/components/DayDropdown.kt` | The weekday picker |
|---|---|
| `ui/components/ExerciseInfoDialogs.kt` | Muscle selector dialog, `ExerciseDetailDialog` |
| `ui/components/ExerciseEditorDialog.kt` | The low-level editor (new this round) |
| `ui/components/CustomExerciseComponents.kt` | Create/edit dialog for the athlete's own exercises |
| `ui/components/ExerciseMediaImage.kt` | `ExerciseGif`, `ExerciseGifThumbnail`, placeholders |
| `ui/components/MuscleBodyMap.kt` | Interactive body illustration |
| `ui/components/PredefinedRoutinesSheet.kt` | Starter routine browser — a full-window page, not a floating sheet |
| `ui/components/WorkoutHistoryComponents.kt` | Session and set rendering |
| `ui/components/RestTimerComponents.kt` | Rest timer UI and the docked button |
| `ui/components/AppVersionFooter.kt` | Build stamp from `BuildConfig.VERSION_NAME` |
| `ui/theme/` | Colour, type, Material 3 theme |

---

## Domain rules worth knowing before changing things

- **Kilograms are the storage unit.** Every weight and every distance is stored in kg and km, converted
  only for display. `WeightConversion` is the single place that happens.
- **`exerciseType` decides the fields.** Four types, each with its own logging inputs, its own column
  headers and its own Progress-tab description. Change the type and every surface follows.
- **The library is not frozen.** It used to be, and the freeze is what made wrong fields unfixable.
  The editor writes any row, the library path asks first, and `LibraryEditTracker` protects the edit
  from the reseed. `Revert to Original Database` is the way back.
- **The reseed runs on every database open**, and only when the bundled dataset version has moved.
  It never touches a custom row, never renames a row the athlete owns, and now never overwrites a
  library row they edited.
- **A revert never touches logged history.** Sets keep the type they were recorded under, so
  correcting an exercise does not rewrite past workouts. Library row ids are preserved across a revert
  for the same reason.
- **AI data sharing defaults to off.** `athleteContextPromptBlock()` returns an empty string when the
  setting is off, so nothing personal leaves the device.
- **No binary assets beyond the launcher icons.** Exercise animations stream on demand and are cached
  by Coil; nothing is bundled in the APK.
- **A gallery pick is copied, never referenced.** The photo picker revokes its `content://` grant
  when it closes, so persisting the uri it handed back produces a media slot that can never load
  again. `ExerciseMediaStore` copies the bytes into `filesDir/exercise_media/` while the pick result
  is still warm, and only that path is stored. Removing the media deletes the file too.
- **The detail dialog reads the live row, not a snapshot.** It looks the id up in `allExercises`
  every recomposition, so anything the dialog writes — attach, remove, save from the editor — is
  visible immediately. Holding the object the dialog was opened with is what made media appear one
  reopen late.
- **The editor is not reachable from a running workout.** `onEdit` is null while `activeSession !=
  null` on the Exercises tab, and `RoutineWorkoutScreen` does not offer it at all. Fields an athlete
  is currently logging against do not change underneath a session.
- **A library row an athlete edited is remembered, and that memory is load-bearing.** The dataset
  reseed runs on every open and rewrites non-custom rows from the asset; `LibraryEditTracker` holds
  the ids that must be skipped. It is also the only thing keeping the AI backfill from re-flagging a
  *renamed* library row as AI generated, because the backfill decides ownership by name and a
  rename moves the row out of the asset. Only "Revert to original database" clears it.
- **Kilograms are the storage unit, including for added load.** `set.addedWeight` is kilograms like
  everything else, and the benchmark records are scored on it: more added weight wins, equal load is
  decided by reps. A set typed in pounds is converted on the way in.
- **The preferred unit is a single key that stands on its own.** `preferredUnitFlow` reads it
  without gating on the profile being saved, which is what makes the onboarding unit chips work at
  all — the profile flow emits nothing until the form is submitted.
- **A routine is a week, not a list of numbered days.** There are seven slots, one per weekday, and
  an empty slot IS a rest day. A day can therefore never claim to be a training day while holding
  nothing, and there is no rest flag that could disagree with the exercises.
- **A weekday is an identity, never a position.** The athlete's week may start on Monday or on
  Sunday and the editor may show the days in either order, but a workout on a Wednesday is on a
  Wednesday whatever is displayed first. The week start decides where a week is *displayed* and
  where a sequence with no day of its own *begins* — it never moves a day that is already bound.
- **The schedule is a recommendation, not a restriction.** Any saved workout can be started on any
  day, including a rest day, and starting a different workout never rewrites the week's slots.
- **One definition of a calendar day.** `ActivityHeatmap.startOfDay` is the boundary every screen
  uses, so a workout can never land on two different days depending on which screen is asking.
- **One definition of a session's duration and volume.** `WorkoutMetrics` holds both. The heat map
  used to count only the external load while the Progress chart counted the load actually lifted,
  which meant two screens could disagree about the same week.
- **A stored set owns its body weight.** `LoggedSet.bodyWeightKg` is stamped when the workout is
  finished, and the profile weight is never consulted again for a stored set. If the field is 0 on a
  stored row, that is a migration bug, not an invitation to fall back to today's weight. Changing the
  profile changes only new workouts.
- **The exercise vocabulary is canonical and shared.** `ExerciseSchema` owns the Title Case body
  parts and target muscles; the dataset's short and lower-case words are aliases folded onto it at
  seed time. A new spelling must be added to that file, not to a screen. `DATASET_VERSION` has to be
  bumped for an existing install to reseed and pick the new spelling up.
- **The autosave interval is a cadence, not a debounce.** The loop reads the setting on every turn,
  so a change applies immediately; `ON_STOP` still writes at once. The cloud in the workout bar
  reflects the last successful write, not the fact that something changed.
- **The startup update prompt is version-scoped.** "Do not show again" stores the installed version,
  so it lapses by itself after an update. Closing without that choice is deliberately not persisted.
  The prompt is hosted globally and must wait for onboarding, a pending draft and any live workout.
- **Home widgets are identified by stable ids, never by index.** The saved order is merged with the
  current list, so an update can add a widget without moving or dropping the others; an unknown id
  goes to its default position.

---

## Tests

608 tests across 64 classes. The ones that exist because of a bug:

| Test | Guards |
|---|---|
| `SevenDayScheduleTest` | A routine is seven slots, an empty day is a rest day, exercises never leak between days, and changing the week start never moves a workout off its weekday. |
| `AiRoutineScheduleTest` | The twelve scheduling cases the AI import has to get right, from all seven weekdays named down to a malformed answer. |
| `HomeDashboardTest` | The qualifying rule for a training day, at its exact boundaries, and the rolling heat map and the week totals. |
| `RoutineScheduleMigrationTest` | The old routines keep every exercise, their order and their notes, and the migration runs once. |
| `DatabaseUpgradePathTest` | An upgrade from v3, v6, v10 or v11 must open and must not lose history; 10 → 11 picks the weigh-in at the workout's date, and 11 → 12 creates all nine hot-query indexes with the right columns. The migration path was untested before 2.0.0, which is how the crash shipped. |
| `ActivityHeatmapDstTest` | Local midnight and calendar-day steps across both DST transitions, a late-evening session staying on its own date, and seven distinct weekdays per column. |
| `AiProtocolConversionTest` | OpenAI, Anthropic, Gemini and compatibility requests/responses, including multiple and legacy tool calls, argument normalization and model capabilities. |
| `AiToolExecutionTest` | The read-only registry and bounded loop: validation, structured errors, dedupe, byte caps, native/text execution, call/round budgets, retry, timeout and cancellation. |
| `AiEndpointValidatorTest` | Custom URL normalization, local/private HTTP policy, public HTTP rejection, credential/fragment/scheme rejection and consent identity. |
| `RoutineRestDefaultsTest` | Per-entry rest survives JSON, legacy routines read as 0, values clamp, and the AI routine tool reports the stored rest. |
| `StillFrameMediaTest` | The exercise list must use a decoder that produces a static frame, not an animated one. |
| `ExerciseTypeOptionTest` | Every loggable type must be offered by the editor. CARDIO was missing for several releases. |
| `ModifierParsingTest` | "Decline push ups" must not collapse onto a plain push up, and the reverse must not happen either. |
| `LibraryExerciseEditingTest` | Library edits persist through the reseed, logged history is never rewritten, and a revert restores exactly the dataset values while keeping row ids. |
| `NoMockAthleteDataTest` | The fabricated "Alex Stone" profile, weigh-ins, workouts and routines stay gone. |
| `RoutineDayClampTest` | An exercise never sits on a day that is not part of the week. |
| `WorkoutLoadTest` | A bodyweight set moves the body weight it was done at, the volume and the one rep max follow from it, and the load survives the auto save. |
| `PredefinedRoutinesTest` | The starter routines only reference exercises the real catalog actually contains, loaded from the real asset. |
| `CardioExerciseTest` | Cardio logs minutes and distance and never weight or reps. |
| `OnboardingFieldLayoutTest` | The "About you" form must not squash or wrap its entrance animation — the regression came from `AnimatedVisibility` silently dropping a `Modifier.weight`. |
| `Round6FeaturesTest` | The auto saved workout comes back exactly as it was, the AI flag wins over `isCustom`, the prescription is always short, and a set keeps the body weight it was done at. |
| `RoutineAddedWeightTest` | The added weight badge is visible without opening the panel, it stays on one line, and tapping the exercise name opens the panel. |
| `ExampleRobolectricTest` | The routine parser round trip, including the short prescription. |
| `KeyboardFocusTest` | A text field that comes back focused is dropped on the first frame, so the keyboard does not open by itself. |
| `ExerciseSchemaTest` | Dataset spellings fold onto the Title Case vocabulary, the alias table is complete, and the editor offers exactly the canonical lists. |
| `DatasetSeederTest` | The seeded library stores the display spelling of body parts and targets, and a reseed canonicalises an existing row. |
| `ExerciseInstructionsTest` | A paragraph becomes one bullet per sentence, existing lists survive, and abbreviations and decimals are not split. |
| `HomeWidgetTest` | A saved Home order is kept, a new widget is appended instead of dropped, and duplicates collapse. Round 10 adds the optional photo/goal defaults, the nullable hidden set, resolve/add/remove/move and clamping at both ends. |
| `WidgetPhotoStoreTest` | A picked photo is centre-cropped to 16:9 in both directions, committed through a staging file, and cleanup can only remove files inside the widget directory. |
| `HomeWidgetPreferencesTest` | Restoring the default Home widgets clears the order, hidden set, photo path and weekly goal, and leaves an unrelated preference untouched. |
| `HomeWidgetManagerTest` | The manager lists every available widget, reports add/remove/move by stable id, disables the ends, and shows the inline photo/goal controls and the missing-routine explanation. |
| `HomeWidgetCardsTest` | The photo card stays recoverable when its file is missing, the goal card counts and reports a reached goal, and the empty Home offers a way back to the manager. |



Screenshot tests use Roborazzi: `gradle recordRoborazziDebug --tests "com.example.<TestClass>"`.

---

## Things not yet verified on a device

The emulator is available; these are the items that still need a look on real hardware:

1. **GIF animation actually looping** in the detail view — Robolectric renders frame 1 regardless of
   the decoder, so the animation itself is compile-verified only.
2. **ExoPlayer video playback** for a gallery video.
3. **Onboarding pager swipe and the entrance animations** — timing and smoothness.
4. **Immersive mode on a device with a gesture nav bar** — that the bars stay hidden and that no page
   leaves a dead band at an edge when they transiently appear.
5. **Keyboard behaviour while logging** — that the focused field is always lifted clear.
6. **The pre-made routines sheet** on a small screen — corners, background uniformity, no clipping.
7. **The startup update prompt against a genuinely newer release.** The installed build was the
   newest one available, so only the "up to date" path could be exercised; the prompt itself is
   covered by state tests.
8. **The Home → workout transition on a scheduled routine.** The quick workout path was used for
   the device checks and no routine was scheduled, so only the quick path's animation was seen.
9. **A real 10 → 11 database upgrade on a device.** The emulator's 2.0.1 install could not be
   upgraded in place because the debug build has a different signature; the migration is covered by
   `DatabaseUpgradePathTest` against a real v10 file.
10. **The Home long-press drag gesture.** It could not be re-triggered through `adb input
    motionevent`/`draganddrop` this round; the manager's **Up**/**Down** reorder and the drag helper
    unit tests passed, but the gesture itself was not re-exercised on the emulator.
11. **Physical hardware.** All round-10 and round-11 checks ran on the `ipwork` emulator on port
    5556; no physical device was used.
12. **Live provider generation and native tool calling.** No Google, OpenAI, Anthropic, OpenRouter
    or xAI credentials were available, so no real provider request was made. Protocol conversion,
    model discovery and tool execution are covered by mocked fixtures.
13. **A real custom-endpoint request.** The HTTP warning and consent dialog were exercised, but the
    dialog was cancelled, so no request was sent to the typed endpoint.

Verified on the emulator in this round: the widget manager (8 default cards plus 2 available,
add/remove/reorder, both empty states), the photo picker import and 16:9 app-private copy,
replacement deleting the old file, removal deleting the copy, the corrupt-image **Photo not saved**
dialog, the weekly goal at 5 (`1 / 5`, "4 workouts to go this week."), persistence across
force-stop/relaunch, Settings reset (Cancel keeps everything; Restore Defaults restores the eight
cards, deletes the photo and shows the success message), Delete App Data leaving both media
directories empty, and the portrait lock with `accelerometer_rotation=0`/`user_rotation=1` (display
stayed `ROTATION_0`, screenshot 1080x2400). Earlier rounds verified the autosave cloud (check mark
and lighter green) in the workout bar and the interval chooser, the startup-check toggle, Title Case
body part/target tags and bulleted instructions in exercise details, the Home widget long-press drag
and its persistence across a restart, the expandable Last workout with bold names and per-set
bullets, the sliding bottom-nav pill and AI Coach underline, and the bodyweight fix (a workout saved
at 80 kg still read 80 kg after the profile was changed to 85 kg). Earlier rounds also verified the
auto save indicator, the rename dialog, the "Unfinished workout" prompt and its restore, the save
confirmation animation, the profile picture (including that it survives the gallery original being
deleted), the "AI generated" label on the card and in the details dialog, the added weight panel in
the routine editor, and the keyboard no longer coming back on its own after it has been dismissed.

Round 11 verified on the emulator: the existing database opened at schema 12 with no migration
crash; Progress rendered the 12-month Time/Volume heatmap; the Google and OpenAI key-help dialogs
showed provider-specific instructions; the custom endpoint produced the HTTP warning and the
first-use consent dialog (then cancelled); the model dialog showed a live-catalog empty state for
the custom endpoint and a missing-key error for OpenAI while still allowing manual ids; and a
routine entry set to `45s` persisted `"restSeconds":45` in `exercisesJson`, with ticking its first
set starting the timer at `00:41`.
