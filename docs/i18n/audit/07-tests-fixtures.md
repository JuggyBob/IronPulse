# 07 — Localization-sensitive test and fixture inventory (read-only)

Scope: `A:\Projects\Active\IronPulse\Internal`, inspected 2026-11-29. Read-only audit: no source,
test, XML, Gradle or device changes; no Gradle task executed; no device operations. Only this report
file was created. Companion report: `docs/i18n/audit/05-resources-build-tests.md`.

## Counts at a glance

| Item | Count |
| --- | --- |
| Unit test files (`app/src/test/java/**/*.kt`) | **126** |
| Files with Compose text assertions (`onNodeWithText`/`assertTextEquals`) | **8** |
| Files with literal `assertEquals("...")` assertions | **69** |
| Files touching `Locale.*` | **3** (`WeightConversionTest`, `WeighInLogsPanelTest`, `ActivityHeatmapAndMuscleTest`) |
| Files with `@Config(... qualifiers ...)` | **14** (device size/dpi only — **none pin a locale**) |
| Roborazzi screenshot suites | **4** |
| `captureRoboImage(...)` calls | **16** (3 + 1 + 8 + 4) |
| Committed golden PNGs in `app/src/test/screenshots/` | **20** (16 referenced + **4 orphaned** `probe_*.png`) |
| Instrumentation test files | **1** (`ExampleInstrumentedTest.kt`, not run in CI) |
| AndroidForge English text assertions | **15+** across `project.toml`, `smoke.toml`, `release_smoke.py` |
| Localization-dedicated tests | **0** |

Key correction to report 05: Android lint's `MissingTranslation` is **Error/Fatal by default**, not a
warning. With `abortOnError = true`, `lintDebug` **will fail** on incomplete `values-*` key sets.
`warningsAsErrors = false` only keeps the ~40 non-fatal warnings (e.g. `UnusedResources`) non-blocking.

---

## 1. Roborazzi screenshot suites and committed goldens

All four suites use `@GraphicsMode(NATIVE)`, Robolectric 4.16.1 / Roborazzi 1.59.0 and run in
**compare** mode from `testDebugUnitTest` (CI comment in `.github/workflows/ci.yml:65–67` confirms).
**None pins a locale**: `@Config(qualifiers = ...)` sets device dimensions/dpi only
(`RobolectricDeviceQualifiers.Pixel7/Pixel8`, or `w411dp-h891dp-...`). The screenshot composables
also inject English literals directly, so goldens encode English regardless of device locale.

| Test class / file | Golden path(s) (`app/src/test/screenshots/`) | English content in the image | Locale can be pinned? | Recommended fix |
| --- | --- | --- | --- | --- |
| `GreetingScreenshotTest.kt` | `greeting.png` | `"Hello Robolectric!"` (`MainActivity.kt:1454`) | Not currently; add `Locale.setDefault(Locale.US)` in `@Before` (precedent: `WeightConversionTest.kt:62–69`) or a locale qualifier on `@Config` | Pin `en-US` for the baseline; add per-locale goldens rather than overwriting the English one |
| `NewUiScreenshotTest.kt` (8 goldens) | `muscle_body_map.png`, `muscle_body_map_legs.png`, `muscle_selector_dialog.png`, `exercise_detail_dialog.png`, `activity_heatmap.png`, `day_dropdown.png`, `coach_bubble.png`, `predefined_routines.png` | `"Activity — last 12 months"`, `"Assign added exercises to:"`, `"Keep your elbows tucked and drive through the whole range."`, `"Weighted Pull-up"`, `"Back"`, `"kg"`, exercise names from `exercises.json` | Not currently; same options as above | Pin locale; externalize the three test-authored `Text(...)` fixtures; expect weekday/month labels in `activity_heatmap.png` to change with locale |
| `PolishRoundScreenshotTest.kt` (4 goldens) | `predefined_routines_sheet.png`, `onboarding_profile_page.png`, `weigh_in_log.png`, `editor_dropdown_reference.png` | `"About you"`, `"Name"`, `"Age"`, `"Height (cm)"`, `"Current weight (kg)"`, `"Target weight (kg)"`, `"Fitness level"`, `"Beginner"/"Intermediate"/"Advanced"`, `"Weigh in logs"`, `"Oct 8"/"Oct 1"/"Sep 24"`, formatted weights, `"Equipment *"`, `"Barbell"/"Dumbbell"/"Cable"/"Machine"/"Bodyweight"` | Not currently | Pin locale; replace test-local literals with resources or fixture constants; hardened date fixtures must be locale-neutral (fixed `Locale.US` formatter) |
| `ExerciseMediaScreenshotTest.kt` (3 goldens) | `exercise_media_detail.png`, `exercise_media_paused.png`, `exercise_media_thumbnails.png` | `"Dataset exercise, autoplay on"`, `"Custom exercise, no media"`, `"Autoplay off"`, `"Barbell Bench Press"`, `"Pelican Curl"` | Not currently; `@Config(sdk=[36], qualifiers=Pixel7)` | Pin locale; externalize the three `Text(...)` fixtures |
| **Orphaned PNGs (no capture call found)** | `probe_a.png`, `probe_b.png`, `probe_c.png`, `probe_editor_title.png` | Likely English probing frames; no test references them | n/a | Treat as stale artifacts — confirm with the owning agent before regenerating or removing; do not let them be mistaken for current goldens |

**Regeneration command (report only — do not run during the mission):**
compare is the default via `gradlew.bat testDebugUnitTest`; record mode is an explicit
Roborazzi system property, e.g.
`gradlew.bat testDebugUnitTest -Proborazzi.test.record=true --tests com.example.GreetingScreenshotTest`
(repeat per suite). Record with a pinned locale, commit the intentionally changed goldens, and add
locale-suffixed copies for the seven target languages instead of overwriting the English baseline.
Because Gradle properties enable `org.gradle.parallel=true` and 4 workers, run this sequentially and
only with orchestrator coordination.

---

## 2. Unit tests asserting English UI strings / labels

| Test / fixture | Path | English assertion | Localization impact | Recommended fix |
| --- | --- | --- | --- | --- |
| `ActiveWorkoutInterfaceTest` | `app/src/test/java/com/example/ActiveWorkoutInterfaceTest.kt` | `onNodeWithText("Barbell Front Squat")`, `"Set type"`, `"Undo"`, `"Hold (s)"`, `"Added (kg)"`, `"MORE FIELDS FOR THIS EXERCISE"` (lines 77–271) | Fails under non-English default locale; "MORE FIELDS..." is an all-caps label likely to change | Match by `testTag` or resolve the expected string from resources; keep literal only for data fixture names |
| `HomeWidgetCardsTest` | `.../HomeWidgetCardsTest.kt` | `"Add a picture from your gallery to make this card your own."`, `"2"`, `" / 3"`, `"1 workout to go this week."`, `"Goal reached. Every workout from here is a bonus."` (69–95) | Multiple full sentences and a split `" / 3"` fragment — brittle to translation and word order | Assert via test tags/partial numeric matching; move the sentences to resources in the test expectation |
| `HomeWidgetManagerTest` | `.../HomeWidgetManagerTest.kt` | `"No photo selected"`, `"Target: 3 workouts per week"`, `"Appears once you activate a Schedule."`, `"That image could not be read."` (132–216) | Fails under non-English locale; `"Target:"` prefix may not exist in target languages | Use test tags already present for most rows; externalize the four text expectations |
| `ExerciseDetailDefaultRestTest` | `.../ExerciseDetailDefaultRestTest.kt` | `"TARGETS"`, `"Rest 90s after each set"`, `"Rest 60s after each set"`, `"Rest 75s after each set"` (72–107) | Fails if rest phrasing/localization changes; also couples to English "s" abbreviation | Resolve expected text from resources/plurals; keep numeric assertions on tags |
| `ExerciseDetailReadOnlyTest` | `.../ExerciseDetailReadOnlyTest.kt` | `onNodeWithText("Bentover Rear Delt Fly")` (56) | Data-fixture name (English); safe only if exercise data stays English | Use a `testTag` or a locale-neutral fixture id |
| `ExerciseCardFieldLayoutTest` | `.../ExerciseCardFieldLayoutTest.kt` | `"Fields: Sets  Weight (kg)  Reps  Hold (s)  Distance (km)"` (82–84) | Exact concatenated string; any unit/label translation breaks it | Assert individual field chips by tag, or build expectation from resources |
| `WeighInLogsPanelTest` | `.../WeighInLogsPanelTest.kt` | `"3 weigh-ins recorded"` (111); formats dates with `Locale.US` (74, 104) | English sentence assertion; date format pinned to US so it is *deliberately* locale-independent | Keep `Locale.US` pin; resolve sentence via resource |
| `RoutineAddedWeightTest` | `.../RoutineAddedWeightTest.kt` | `assertTextEquals("+20 kg")`, `assertTextEquals("9 kg")` (85, 139) | English unit formatting/space — breaks if units localize | Assert numeric value from data model, or format via `WeightConversion` with pinned locale |
| `HomeDashboardTest`, `WorkoutLoggingAndHistoryTest`, `WorkoutStreakTest`, `PredefinedRoutinesTest` | `.../<name>.kt` | Heavy use of English data fixtures and titles; no locale pin | Mostly data-driven; failures would indicate data localization, not UI localization | Document as "English data fixtures" rather than converting blindly |

---

## 3. Widget / notification tests

| Test / fixture | Path | English assertion | Localization impact | Recommended fix |
| --- | --- | --- | --- | --- |
| `AndroidWidgetTest` | `app/src/test/java/com/example/AndroidWidgetTest.kt` | `assertEquals("Chest Day", ...)`, `"Widget Athlete"`, `"81 kg"`, `"180 cm"`, `"25.0"`, `"24.2"`, `"—"` (161–231) | Widget snapshot strings are formatted in code with English units; a locale-aware widget will break these | Resolve expected values through the same formatter with a pinned locale; keep `@Config(sdk=[36])` but add a locale |
| `HomeWidgetCardsTest` | `.../HomeWidgetCardsTest.kt` | See section 2 | Same | Same |
| `HomeWidgetManagerTest` | `.../HomeWidgetManagerTest.kt` | See section 2 | Same | Same |
| `HomeWidgetTest`, `HomeWidgetPreferencesTest`, `WidgetPhotoStoreTest` | `.../<name>.kt` | Mostly enum/preference/byte assertions (locale-neutral) | Low | No change needed |
| **Notification tests** | none found | `RestTimerReceiver.kt` hardcodes `"Workout Rest Timer"`, `"Rest Finished! 📳"`, `"$timerName is complete. Ready for your next set!"` but **no test asserts them** | Silent risk: notification strings can be localized (or left English) with zero test coverage | Add a Robolectric notification test reading channel name/title/body from resources for each locale |
| `WorkoutWidgetUpdater` (production, covered indirectly) | `app/src/main/java/com/example/widget/WorkoutWidgetUpdater.kt` | `"workout days"`, `"streak broken"`, `"Best: ${n} workout days"`, `day.label.take(1)` | Widget RemoteViews text built in code; relevant tests do not exercise these literals | Add assertions for the resource-backed strings after externalization |

---

## 4. Dates, numbers, weights, distances and formatting

| Test | Path | English assertion | Localization impact | Recommended fix |
| --- | --- | --- | --- | --- |
| `WeightConversionTest` | `.../WeightConversionTest.kt` | `"100 kg"`, `"220.5 lb"`, `"45 lb"`, `"80.5 kg"` (with `Locale.GERMANY`), `"UNIT: lb"`, `"1102.3 lb-reps"`, `"bodyweight 176.4lb"`, `"100 lbs"`, `"100 kilograms"`, `"102,1"` (53–157) | **Positive precedent**: it already sets/restores `Locale.GERMANY` (62–69), proving locale-sensitive tests are feasible. Still asserts English unit labels and AI payload text | Parameterize expected units per locale; keep the try/finally locale restore; split AI payload text assertions into a prompt-format test |
| `RoutineRestFormatTest` | `.../RoutineRestFormatTest.kt` | `"0s"`, `"45s"`, `"1m 30s"`, `"2m"`, `"10m"` (25–29) | English duration abbreviations | Resolve from the formatting function with a pinned locale or keep `en-US` explicit |
| `RecentWorkoutFormatterTest` | `.../RecentWorkoutFormatterTest.kt` | `"Set 1"`, `"D1"`, `"D2"`, `"A1"`, `"A2"`, `"Set 0"`, `"Legacy A"` (72–249) | English set/drop/superset labels | Keep as data-contract assertions or derive from resources |
| `ActivityHeatmapAndMuscleTest` | `.../ActivityHeatmapAndMuscleTest.kt` | `SimpleDateFormat("MMM", Locale.getDefault())` (99, 117) | Month labels follow the host locale; assertions could diverge on a non-English CI host | Pin `Locale.US` in the test or assert against the formatter output |
| `PolishRoundScreenshotTest` fixtures | `.../PolishRoundScreenshotTest.kt` | Hardcoded `"Oct 8"`, `"Oct 1"`, `"Sep 24"` (257) + formatted weights | English month abbreviations baked into a golden | Use fixed `Locale.US` dates as explicit fixtures |
| `CsvWriterTest` | `.../CsvWriterTest.kt` | `"Bench, Press"`, `"He said ""go"""`, `"'=cmd()"`, `"line\nbreak"`, `"'\u0000=1+1"` (27–50) | English sample data; the assertion targets CSV escaping, not translation | Low risk — document as data fixtures; keep |
| `XlsxWriterTest` | `.../XlsxWriterTest.kt` | `sheet.contains("Push-ups")`, `"Rows &amp; Pulls"` (43–45) | English exercise names in an export artifact | Low risk; switch to locale-neutral fixture names if exports are localized |
| `PdfWriterTest` | `.../PdfWriterTest.kt` | Only `%PDF` header and size (43–44) | No English text assertion | No change |
| `app/src/main/assets/exercises.json` | `app/src/main/assets/exercises.json` | **1,334** English records (first: `"3/4 Sit-Up"`, `"Core"`); consumed by `NewUiScreenshotTest`, `DatasetSeederTest` and the app | High: these strings appear in UI, screenshots and exports and have no translation path | Decide explicitly whether exercise catalog data is translated; if not, document it as untranslatable content |

---

## 5. AI prompt / protocol tests

| Test | Path | English assertion | Localization impact | Recommended fix |
| --- | --- | --- | --- | --- |
| `AiProtocolConversionTest` | `app/src/test/java/com/example/AiProtocolConversionTest.kt` | System prompt `"You are IronPulse."` and user text `"Find a bench press"` asserted for OpenAI (92, 94), Anthropic (254, 260) and Gemini (388, 396); also `"Checking"`, `"Looking\nit up"`, `"Let me check"`, `"Done"` | These are **protocol/data-contract** tests, not UI: they break only if the app's prompt text is localized. If prompts become locale-aware, every provider assertion must change | Treat prompts as untranslatable protocol constants (`translatable="false"` equivalent) or parameterize the expected prompt per locale; do not conflate with UI translation |
| `AiToolExecutionTest` | `.../AiToolExecutionTest.kt` | Tool errors `"unknown_tool"`, `"invalid_arguments"`, `"not_found"`, `"result_too_large"`; fixture names `"Pull-up"`, `"Barbell Bench Press"`, `"Push Day"` (237–418) | Error codes are stable identifiers (safe); fixture names are English data | Keep codes stable; rename fixtures to locale-neutral ids if data is localized |
| `AiWorkoutQueriesTest` | `.../AiWorkoutQueriesTest.kt` | `"Monday"`, `"Push Day"`, `"Push-up"`, `"permission_denied"` (248–467) | Weekday and title strings are English data/prompts | Pin locale or use ids; keep error codes |
| `AiRoutineScheduleTest`, `WorkoutSummaryGenerationTest`, `GeminiSummaryStorageTest` | `.../<name>.kt` | English prompt fragments and generated-markdown fixtures (`"# Original\n\nFirst result."`, `"Generate a routine as JSON."`) | Coupled to English prompt/response contract | Same as `AiProtocolConversionTest` — decide prompt language policy once |

---

## 6. Backup / restore tests

| Test | Path | English assertion | Localization impact | Recommended fix |
| --- | --- | --- | --- | --- |
| `BackupV1FixtureTest` | `app/src/test/java/com/example/BackupV1FixtureTest.kt` | `assertEquals("3.0.0", ...appVersionName)`, `assertEquals("Test Athlete", snapshot.dataStoreProfile?.name)` (43, 47) | Fixture data is English but the assertions are about schema/round-trip, not UI text | Low risk; document fixture data as locale-neutral test input |
| `app/src/test/resources/backups/v1-minimal.ironpulse` | binary/text fixture | Contains English user data (athlete name, etc.) | Low risk — backup format must remain language-agnostic | Keep; add a non-Latin (Japanese/CJK) fixture case to prove UTF-8 round-trip |
| `BackupRoundTripTest`, `UserDataBackupIntegrationTest`, `ExerciseFieldBackupTest`, `WarmupBackupTest`, `BackupFeatureDataTest` | `.../<name>.kt` | Mostly structural/field assertions plus English fixture names | Backups store user-authored text; localization should not change the format | Add one CJK/RTL round-trip test; otherwise no change |
| `BackupValidationTest` | `.../BackupValidationTest.kt` | Error codes only (`e.code`) | No English text assertion | No change |

---

## 7. AndroidForge conformance / smoke fixtures

| Test / fixture | Path | English assertion | Localization impact | Recommended fix |
| --- | --- | --- | --- | --- |
| Adapter hooks | `.androidforge/project.toml` | `[hooks.focus-streak.verify] ui_text = "CURRENT STREAK"`; `[hooks.open-profile.verify] ui_text = "Appearance"`; `ui.text_verify = true` (lines 33, 63–76) | **Fails whenever the device/app locale is not English** — the hook command may succeed but text verification fails | Force `en-US` on the test device for conformance, or replace `ui_text` with test-tag/resource-id verification |
| Smoke fixture | `.androidforge/fixtures/smoke.toml` | `action = { type = "assert", text_contains = "IronPulse" }` (20) | Brand name — locale-safe | Keep |
| Debug round-trip fixture | `.androidforge/fixtures/debug-file-roundtrip.toml`, `debug-marker.json` | Marker JSON text `"purpose":"AndroidForge fixture round-trip marker"` | Status text only, not asserted against UI | No change |
| Conformance script | `conformance/release_smoke.py` | `"CURRENT STREAK"` (78, 113, 128, 129), `"Home"` (84, 126), `"Skip"` (87), `"Start training"` (88, 104), `"Update available"`/`"is available"` (109), `"Do not show this again"` (111), `"Close"` (112), `"Settings"` (162), `"Your account, appearance"` (163) | **All fail under a non-English locale** even if the app is correct; the script's own note (180–181) says UIAutomator sees visible text only | Force device locale to `en-US` in fixture setup, or convert assertions to `testTag`/resource-id where possible; keep only `IronPulse` as text evidence |
| Conformance declaration | `.androidforge/conformance/release-smoke.toml` | `command = ["python", "conformance/release_smoke.py"]` | Inherits all script risks; not part of CI | Document as an orchestrator-run, device-dependent check |

Note: `text_verify = true` in `project.toml` means the adapter actively checks UI text, so these
English strings are hard dependencies, not incidental comments.

---

## 8. CI checks: fail / silently pass / miss regressions

| CI check | Path | Behaviour for i18n changes | Gap |
| --- | --- | --- | --- |
| `assembleDebug` | `.github/workflows/ci.yml:32–44` | **Silently passes.** Compiles resources; missing translations fall back to `values/strings.xml` at runtime, so a half-translated locale builds fine | No check that all seven locales exist or are complete |
| `testDebugUnitTest` | `.github/workflows/ci.yml:64–68` | **Silently passes** under the default Robolectric `en-US` locale; the 8 Compose-text test files keep passing because expectations and app text are both English. Would **fail** if the environment locale changed | No locale matrix; no locale-pinned screenshot comparisons; cannot detect that a translation is wrong or missing |
| `lintDebug` | `.github/workflows/ci.yml:96–97`; `app/build.gradle.kts:90–94` | **Will fail** once `values-*` dirs are added with incomplete key sets: `MissingTranslation` is Error/Fatal by default and `abortOnError = true`. `warningsAsErrors = false` leaves existing ~40 warnings non-fatal | Catches only XML key parity — it cannot see the hundreds of hardcoded Compose literals, which are the actual localization gap. Also flags `app_name` unless marked `translatable="false"` |
| `codeql.yml` | `.github/workflows/codeql.yml` | Unaffected by resource changes | No localization-specific query |
| `secret-scan.yml` | `.github/workflows/secret-scan.yml` | Unaffected | No localization-specific check |
| Instrumented tests | none in CI | Not executed | The single `ExampleInstrumentedTest.kt` and AndroidForge conformance never run in CI |
| Screenshot goldens | `app/src/test/screenshots/*.png` | Compared by `testDebugUnitTest` in English only | No per-locale goldens; 4 orphan PNGs are never compared at all |

---

## 9. Top 10 highest-risk items

1. **AndroidForge text assertions (15+ English strings)** in `project.toml`, `smoke.toml`, and `release_smoke.py` fail on any non-English device — highest immediate breakage risk.
2. **20 Roborazzi goldens, none locale-pinned** — externalizing or translating any UI text invalidates up to 16 active comparisons at once, with no per-locale baseline to catch real layout defects.
3. **8 Compose test files with English `onNodeWithText` assertions** (e.g. `"MORE FIELDS FOR THIS EXERCISE"`, `"Goal reached. Every workout from here is a bonus."`) — brittle under any non-English default locale.
4. **`lintDebug` will fail on partial locale files** (MissingTranslation = Error + `abortOnError = true`) even though the project currently has zero locale dirs — plan full key parity or an explicit, deliberate severity decision before adding `values-*`.
5. **Lint cannot see hardcoded UI strings** — the real gap passes every existing CI check silently; no lint rule or script asserts that screens are resource-backed.
6. **Widget/format tests assert English units and templates** (`"81 kg"`, `"180 cm"`, `"220.5 lb"`, `"1m 30s"`, `"Target: 3 workouts per week"`) — localization of formatting breaks a cluster of tests.
7. **AI prompt/protocol tests pin `"You are IronPulse."` and `"Find a bench press"`** across three providers — if prompt language becomes locale-aware, protocol tests fail; the policy must be decided before externalizing prompts.
8. **`exercises.json` (1,334 English records)** feeds UI, screenshots and exports with no translation path — an untracked source of visible English that no string-resource workflow fixes.
9. **No locale matrix, pseudo-locale, or translation-completeness CI job** — regressions in any of the seven target languages are undetectable by CI.
10. **4 orphaned goldens (`probe_*.png`)** with no capture call — stale English artifacts that can mislead review; confirm ownership before any regeneration/removal.

## 10. Recommended validation sequence (report only)

1. Decide and document the policy for brand strings, exercise catalog data and AI prompts (`translatable="false"` / data-as-is / protocol constants).
2. Pin `en-US` in all four Roborazzi suites (or via a shared Robolectric rule) before touching source; keep the existing 16 goldens as the English baseline.
3. Record locale-specific goldens deliberately with `-Proborazzi.test.record=true --tests <suite>` under a pinned locale; never regenerate all goldens in one unpinned run.
4. Convert English UI-text assertions to `testTag`-based or resource-resolved expectations; keep literal data fixtures only where intentional.
5. Add a locale-parameterized test task (e.g. seven `--tests` runs with `Locale.setDefault`) and a translation-completeness script/check alongside `lintDebug`.
6. Make AndroidForge conformance locale-independent or force `en-US` in fixture setup; run it only via the orchestrator on a device.
7. Add a backup round-trip fixture containing Japanese/CJK and RTL text to prove UTF-8 and layout safety.
