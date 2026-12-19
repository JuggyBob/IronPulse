# 05 — Resources, build and test infrastructure audit (read-only)

Scope: `A:\Projects\Active\IronPulse\Internal`, inspected 2026-11-29. No source, XML, Gradle or device
operations were performed; no Gradle task was executed. Only this report file was created.

## Executive summary

| Area | Finding |
| --- | --- |
| String resources | **17 strings**, all widget/brand related, in one file (`app/src/main/res/values/strings.xml`). |
| Compose UI strings | **0** `stringResource(...)` calls in 178 main Kotlin files. All app UI text is hardcoded. |
| Locale resources | **0** `values-*` directories; no `resources.arsc` locale variants; no locale-filter config. |
| Plurals / arrays | **0** `<plurals>`, **0** `<string-array>`; 1 formatted string (`%1$s`). |
| Fonts | **0** bundled font files; system `FontFamily.Default`/`Monospace` and system `sans-serif-medium` only. |
| Build variants | **debug** and **release** only; no product flavors; no `applicationIdSuffix`; same application id for both. |
| Tests | **126** unit test files (4 Roborazzi screenshot suites, 20 committed reference PNGs), **1** instrumentation test file. No localization tests. |
| CI | `.github/workflows/ci.yml`: `assembleDebug`, `testDebugUnitTest`, `lintDebug` on JDK 17. No instrumented tests. |
| AndroidForge | Adapter at `.androidforge/project.toml`; UI assertions depend on hardcoded English text. |
| Readiness | The seven-language mission is effectively a **greenfield externalization** effort, not a translation fill-in. |

---

## 1. Resource inventory

### 1.1 `app/src/main/res/values/strings.xml` (complete, 17 keys)

| # | Key | Value | Primary usage |
| --- | --- | --- | --- |
| 1 | `app_name` | `IronPulse` | Manifest `android:label` (app, MainActivity, 9 launcher aliases), `LauncherIcons.kt:192` `TaskDescription` |
| 2 | `widget_streak_name` | `Workout Streak` | Manifest widget receiver label |
| 3 | `widget_streak_description` | `Current and best streak with the alive or burnt-out flame` | `widget_streak_info.xml` `android:description` |
| 4 | `widget_streak_flame` | `Workout streak flame` | Declared; see note below |
| 5 | `widget_weekly_name` | `Weekly Workout Overview` | Manifest widget receiver label |
| 6 | `widget_weekly_description` | `Seven training days and today's workout` | `widget_weekly_info.xml` `android:description` |
| 7 | `widget_weekly_title` | `YOUR WEEK` | Declared; see note below |
| 8 | `widget_weekly_today_workout` | `Today: %1$s` | `WorkoutWidgetUpdater.kt:132` (formatted) |
| 9 | `widget_weekly_today_rest` | `Today is a rest day` | `WorkoutWidgetUpdater.kt:134`; default text in `widget_weekly.xml:140` |
| 10 | `widget_weekly_start` | `Start` | `WorkoutWidgetUpdater.kt:140`; default text in `widget_weekly.xml:159` |
| 11 | `widget_weekly_choose` | `Open` | `WorkoutWidgetUpdater.kt:142` |
| 12 | `widget_profile_name` | `Workout Profile` | Manifest widget receiver label; `widget_profile.xml:48` |
| 13 | `widget_profile_description` | `Name, weight, height and BMI` | `widget_profile_info.xml` `android:description` |
| 14 | `widget_profile_subtitle` | `Profile` | `widget_profile.xml:62` |
| 15 | `widget_profile_weight` | `WEIGHT` | `widget_profile.xml:88` |
| 16 | `widget_profile_height` | `HEIGHT` | `widget_profile.xml:129` |
| 17 | `widget_profile_bmi` | `BMI` | `widget_profile.xml:170` |

Counting check: 1 × `app_name` + 3 × streak + 7 × weekly + 6 × profile = **17** keys
(`strings.xml` lines 2–18; line 19 is the closing `</resources>` tag).

Keys with **no source reference** found in this audit: `widget_streak_flame`, `widget_weekly_title`.
Lint currently reports ~40 warnings including unused resources but they are non-fatal
(`warningsAsErrors = false`), so these dead keys survive. They should not be translated blindly.

### 1.2 Other value resources

- `app/src/main/res/values/colors.xml`, `themes.xml` — no strings, no font families.
  `themes.xml` is a single style: `Theme.MyApplication` parent `android:Theme.DeviceDefault.NoActionBar`.
- No `values-<qualifier>/` directory of any kind (`values-en`, `values-ja`, etc.).
- No `<plurals>`, no `<string-array>`, no `translatable="false"`, no `formatted="false"`.
- Only one placeholder: `%1$s` in `widget_weekly_today_workout`. It is correctly positional, but
  translators must preserve it and may need to move it for target-language word order.
- No `android:text` from string resources in `widget_streak.xml`: values are hardcoded
  `WORKOUT STREAK`, `0`, `workout days`, `Best: 0 workout days` (lines 20, 49, 61, 73, 83) — these
  are the pre-update placeholders, so users briefly see English even after localization unless fixed.

### 1.3 Layouts and widget XML

- 3 widget layouts: `widget_streak.xml`, `widget_weekly.xml`, `widget_profile.xml`.
- 3 widget providers: `widget_streak_info.xml`, `widget_weekly_info.xml`, `widget_profile_info.xml`
  (all `updatePeriodMillis="0"`, `previewLayout` = initialLayout).
- `widget_profile.xml:33` hardcodes `IP` as avatar initials.
- `WorkoutWidgetUpdater.kt:88–92` hardcodes `"workout days"`, `"streak broken"` and
  `"Best: ${n} workout days"`; `:118` uses `day.label.take(1)` from `Locale.getDefault()`-derived
  weekday labels. This is a plural/count string built in code and a one-character truncation that
  will not be meaningful for all scripts.
- `WorkoutWidgetDataSource.kt:220` uses `SimpleDateFormat("EEE", Locale.getDefault())`.

### 1.4 Manifest

- `android:supportsRtl="true"` (good starting point for RTL locales); XML layouts already use
  `paddingStart`/`paddingEnd` in the weekly widget.
- `android:label="@string/app_name"` on the application, MainActivity and all nine launcher
  aliases; three widget receivers use their `*_name` strings.
- No locale metadata, no `android:localeConfig`, no `android:configChanges` locale handling.
- Package/applicationId: `com.aistudio.fitness.ironpulse`; Kotlin namespace: `com.example`.

### 1.5 Hardcoded UI text in code (the real gap)

- `stringResource(` occurs **zero** times in `app/src/main/java`.
- `R.string.` occurs **5** times in main code (4 in `WorkoutWidgetUpdater.kt`, 1 in `LauncherIcons.kt`)
  plus XML/manifest references.
- All Compose screens (126 test files reference them heavily) build text from literals and string
  templates: e.g. `SettingsScreen.kt` `SettingsPage` enum holds `title`/`subtitle` literals, labels
  like `"AI Data Access"`, `"API Key Setup"`, `"Model"`, `"Hide"/"Show"`, `"Invalid endpoint URL."`,
  `"Check for updates"`, `"Home Widgets"`, content descriptions `"Back"`, `"Confirmed"`;
  `MainActivity.kt` has `"Continue"`, `"Discard"`, `"Open the settings"`, `"Cancel"`;
  `HomeScreen.kt` has `"OK"`, `"Got it"`; `MarkdownView.kt`, `RestTimerComponents.kt`,
  `ActiveWorkoutInterface.kt`, `ProgressScreen.kt`, `ProfileScreen.kt`, `AiCoachScreen.kt`,
  `AboutDialog.kt`, etc. follow the same pattern.
- Good news for a later refactor: `testTag` conventions are already used widely
  (`settings_category_*`, `settings_week_start_*`, `accent_preset_*`, etc.), so instrumentation tests
  can be made locale-independent without changing production text.

### 1.6 Notifications

`app/src/main/java/com/example/util/RestTimerReceiver.kt:63–91`:
- Notification channel name: `"Workout Rest Timer"`; description: `"Alerts when your rest timer finishes"`.
- Title: `"Rest Finished! 📳"`; body: `"$timerName is complete. Ready for your next set!"`.
- Android rule: a created channel's name/description are user-visible and effectively immutable;
  a locale switch must either create a locale-specific channel id or accept the old name. Plan for
  this explicitly. The emoji and the interpolation also need translator guidance.

### 1.7 Date/number formatting

`SimpleDateFormat` with `Locale.getDefault()` is used consistently (good), e.g. `HomeScreen.kt:187`,
`ProgressScreen.kt:170,265`, `ProfileScreen.kt:205`, `ProgressWeightSection.kt:85`,
`WidgetAppearanceScreen.kt:98`, `MainViewModel.kt:1834,5099–5102`, `AiCoachScreen.kt:463`,
`WorkoutWidgetDataSource.kt:220`. A few unit tests pin `Locale.US` (`WeighInLogsPanelTest.kt:74,104`)
or switch locale (`WeightConversionTest.kt:62–69`) — useful precedents for locale-aware tests.

---

## 2. Fonts and typography

- No `res/font/` directory, no `.ttf`/`.otf` assets, no downloadable-font declarations, no font
  family XML. `res/font exists: False`, font files in res: **0**.
- Compose typography in `ui/theme/Type.kt` uses `FontFamily.Default` for all styles;
  `MarkdownView.kt:292,529` and `RestTimerComponents.kt:159,417,428,451,756,877` use
  `FontFamily.Monospace`; PDF export uses `Typeface.DEFAULT` (`PdfWriter.kt:405`).
- Widget XML uses system `android:fontFamily="sans-serif-medium"` (21 occurrences) with
  `android:textSize="9sp"`, `maxLines="1"` for weekday initials and `maxLines="2"` for the today line.
- Implications for the seven target languages:
  - CJK/Japanese glyphs rely on the device's system fallback; no bundled font means no guaranteed
    coverage or consistent metrics on older API 24 devices.
  - `FontFamily.Monospace` for the rest timer may render CJK with inconsistent widths; test visually.
  - 9sp / 1-line widgets and all-caps labels (`YOUR WEEK`, `WEIGHT`, `HEIGHT`, `WORKOUT STREAK`)
    are high risk for German, Russian and Japanese expansion; case-based `.uppercase()` dashes
    (`ProfileMetrics`/`WorkoutWidgetUpdater.kt:187`) are meaningless for scripts without case.

---

## 3. Build infrastructure

### 3.1 SDK and toolchain (`app/build.gradle.kts`, root files)

| Setting | Value |
| --- | --- |
| `namespace` | `com.example` |
| `applicationId` | `com.aistudio.fitness.ironpulse` |
| `minSdk` | **24** |
| `targetSdk` | **36** |
| `compileSdk` | **36**, `release(36) { minorApiLevel = 1 }` |
| `versionCode` / `versionName` | **18** / **5.1.3** |
| Java compatibility | 11 (`sourceCompatibility`/`targetCompatibility`) |
| CI JDK | 17 (Temurin) |
| Kotlin | 2.2.10 (Compose plugin) |
| AGP | 9.1.1 |
| Gradle wrapper | **9.3.1** (`gradle-9.3.1-bin.zip`), wrapper jar + `gradlew.bat` present |
| Build features | `compose = true`, `buildConfig = true` |
| `testOptions` | `unitTests { isIncludeAndroidResources = true }` — **important**: enables Robolectric/`stringResource` resolution in unit tests |
| `lint` | `abortOnError = true`, `warningsAsErrors = false`, `checkDependencies = true`; **no `lint.xml`** |
| `dependenciesInfo` | `includeInApk = false`, `includeInBundle = true` |
| Gradle properties | `-Xmx4g`, UTF-8, parallel, caching, configuration cache, 4 workers, in-process Kotlin compiler |

### 3.2 Variants

- `buildTypes`: `debug` and `release` only.
- `debug` has **no** `applicationIdSuffix` or `versionNameSuffix`; it injects `GEMINI_API_KEY` from
  `local.properties` and uses `debugConfig` signing implicitly via default debug keystore.
- `release` uses `my-upload-key.jks` / env signing vars, `isMinifyEnabled = false`,
  `isCrunchPngs = false`.
- **No `productFlavors`, no `flavorDimensions`** → only two variants: `debug` and `release`.
- **No `resourceConfigurations`/`resConfigs` or `androidResources.localeFilters`** → all locales that
  exist in dependencies will be packaged; adding values-* dirs requires no build-script change.
- Firebase/Google services plugin set to WARN when `google-services.json` is absent
  (`MissingGoogleServicesStrategy.WARN` + `googleServices.missing.passthrough=true`), so debug builds
  work without secrets.

### 3.3 CI workflows

- `.github/workflows/ci.yml` — jobs: `build` (`./gradlew assembleDebug --stacktrace`, uploads debug
  APK), `test` (`./gradlew testDebugUnitTest --stacktrace`, uploads HTML reports), `lint`
  (`./gradlew lintDebug --stacktrace`, uploads `lint-results-debug.html`). All on `ubuntu-latest`,
  JDK 17, 30-minute timeout. Comment confirms Roborazzi runs in **compare** mode against committed
  `app/src/test/screenshots/*.png`.
- `.github/workflows/codeql.yml` — Kotlin security-and-quality, explicitly `assembleDebug` only
  (avoids release signing on fork PRs), weekly cron.
- `.github/workflows/secret-scan.yml` — `./scripts/scan-secrets.sh`.
- No localization/lint-translation job exists today.

---

## 4. Test infrastructure

- **126** unit test files under `app/src/test/java/com/example/` (Robolectric 4.16.1, JUnit4,
  kotlinx-coroutines-test, Compose UI test JUnit4). Coverage areas include widgets
  (`AndroidWidgetTest`, `HomeWidgetTest`, `HomeWidgetPreferencesTest`, `HomeWidgetManagerTest`,
  `HomeWidgetCardsTest`), theming, backup, AI, exercises, database migration, formatting.
- **4** Roborazzi screenshot suites: `GreetingScreenshotTest`, `NewUiScreenshotTest`,
  `PolishRoundScreenshotTest`, `ExerciseMediaScreenshotTest`; **20** committed reference PNGs in
  `app/src/test/screenshots/`. These will produce diffs when text is externalized/translated —
  expect to regenerate or add locale-qualified references.
- **1** instrumentation test file: `app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt`.
  Not run in CI; needs a device/emulator.
- `app/src/test/resources/backups/v1-minimal.ironpulse` — backup fixture, unrelated to i18n.
- **No test mentions locale/i18n/translation** other than:
  - `WeightConversionTest.kt:62–69` toggles `Locale.GERMANY`;
  - `WeighInLogsPanelTest.kt:74,104` pins `Locale.US`;
  - `CardioExerciseTest.kt:260` comments on locales using a decimal comma.
- No lint rules for translation completeness are configured; Android lint's `MissingTranslation`
  is a warning by default and `warningsAsErrors = false`, so **missing translations will not fail
  `lintDebug`**. This is the single most important CI gap for the mission.

### Safe baseline commands (report only — not run in this audit)

Run one at a time, after coordinating with other agents (Gradle daemon + 4 workers + 4 GB heap):

```bat
gradlew.bat assembleDebug
gradlew.bat testDebugUnitTest
gradlew.bat lintDebug
gradlew.bat testDebugUnitTest --tests com.example.AndroidWidgetTest
gradlew.bat testDebugUnitTest --tests com.example.GreetingScreenshotTest
```

- Prefer `assembleDebug`/`testDebugUnitTest`/`lintDebug` over `assemble`/`build`: `assembleRelease`
  needs signing secrets and is unnecessary for i18n validation.
- Roborazzi compare runs as part of `testDebugUnitTest`; regenerate references only with an explicit,
  deliberate Roborazzi record task, not as a side effect of a normal test run.
- AndroidForge conformance is a device operation (`.androidforge/conformance/release-smoke.toml`
  → `python conformance/release_smoke.py`) and should be run only by the orchestrator when a device
  is available.

---

## 5. AndroidForge adapter and localization coupling

`.androidforge/project.toml`:
- `package`/`debug_package` = `com.aistudio.fitness.ironpulse`; `default_avd = "ipwork"`;
  `ui.text_verify = true`; hooks `focus-streak`, `open-profile`, `open-notification-settings`.
- Hook verification uses English UI text: `ui_text = "CURRENT STREAK"` and `ui_text = "Appearance"`.
- Fixture `smoke.toml` asserts `text_contains = "IronPulse"`.
- Conformance script `conformance/release_smoke.py` hardcodes many English strings:
  `"CURRENT STREAK"` (lines 78, 113, 128, 129), `"Home"` (84, 126), `"Skip"` (87),
  `"Start training"` (88, 104), `"Update available"` / `"is available"` (109),
  `"Do not show this again"` (111), `"Close"` (112), `"Settings"` (162),
  `"Your account, appearance"` (163).

**Risk:** once device locale is non-English, the entire smoke suite fails even if the app is correct.
Mitigations: force `en-US` for conformance runs (e.g. `adb shell setprop persist.sys.locale en-US`
before launch, or an adapter hook), or switch assertions to `testTag`/resource-id-based matching and
keep only brand text (`IronPulse`) as text assertion. Decide this before adding locale variants.

---

## 6. Risks (prioritized)

1. **Near-total externalization gap.** 0 `stringResource` calls across 178 Kotlin files; hundreds of
   UI literals including whole Settings screens. Translating the 17 existing keys yields almost no
   visible localization. This dominates schedule and diff size.
2. **No locale resource dirs and no enforcement.** Missing translations silently fall back to
   English; lint warnings are non-fatal. Need a translation-completeness check (lint.xml or CI script)
   before the seven-locale rollout.
3. **AndroidForge/CI text coupling.** English-only `ui_text`/`text_contains` assertions in
   `project.toml`, `smoke.toml` and `release_smoke.py` will break under other locales.
4. **Roborazzi goldens.** 20 PNG references capture English text; externalization and translation will
   invalidate them. Needs a locale-pinned baseline or regenerated references.
5. **Plurals and word order.** `"Best: N workout days"`, `"Today: %1$s"`, `"streak broken"`, and
   `"workout days"` in `WorkoutWidgetUpdater`/`widget_streak.xml` are built in code without plurals;
   one hardcoded 1-letter weekday label (`day.label.take(1)`).
6. **Casing and scripts.** All-caps labels and `uppercase()` initials are meaningless/incorrect for
   Japanese and Chinese; 9sp single-line widget TextViews plus German/Russian expansion will clip.
7. **CJK typography.** No bundled fonts; system fallback and Monospace timer text need real-device
   verification on API 24.
8. **Notification channel immutability.** Channel name/description hardcoded in English and cannot
   be renamed after first creation; locale-aware channel ids needed.
9. **Dead/brand strings.** `widget_streak_flame`, `widget_weekly_title` unused; `app_name` is a brand
   and should be excluded from translation (`translatable="false"`) while widget labels should not.
10. **RTL readiness untested.** `supportsRtl="true"` is set, but Compose layouts and widget drawables
    need visual verification with an RTL locale.
11. **Resource key collisions.** Current keys are uniquely `widget_*`-prefixed plus `app_name`, so no
    collision exists today. Risk appears when auto-generated keys are added for hundreds of UI
    strings; enforce a consistent prefix/naming scheme (e.g. `settings_*`, `home_*`, `workout_*`,
    `ai_*`) and keep all seven locale files key-for-key identical.

---

## 7. Recommended validation checklist for the i18n mission

1. Define a key naming convention and a single canonical `values/strings.xml` (e.g. screen/feature
   prefixes; `translatable="false"` for brand-only values).
2. Add `values-{locale}/strings.xml` for all seven languages with **identical key sets**; verify no
   missing/extra keys via a script or lint rule that fails CI (don't rely on `warningsAsErrors`).
3. Convert plural/count strings to `<plurals>`; move all widget/notification literals into resources;
   preserve/reorder `%1$s` per language and add positional formatting where needed.
4. Replace all-caps styling with typography (`letterSpacing`/`textTransform`) where feasible; remove
   `uppercase()` initials or make them script-aware.
5. Pin test locale for screenshot tests (e.g. `Locale.setDefault` in `@Before`, `@Config(qualifiers=...)`)
   and regenerate the 20 Roborazzi goldens deliberately.
6. Add locale-aware unit tests using the already-enabled `isIncludeAndroidResources`: verify
   formatted strings, plurals, and that no hardcoded fallback leaks for each locale.
7. Update AndroidForge `project.toml`, `smoke.toml`, and `conformance/release_smoke.py` to be
   locale-agnostic or force `en-US` during conformance.
8. Verify RTL with Arabic/Hebrew device locale and CJK metrics on a real API 24+ device; check
   widget 9sp truncation and notification channel names.
9. Run `gradlew.bat assembleDebug`, `testDebugUnitTest`, `lintDebug` sequentially (never in parallel
   with other agents' Gradle invocations) and confirm no new lint errors.
10. Confirm no changes to `origin`, `GithubRelease`, signing material or release artifacts — this work
    is internal development only, per `AGENTS.md`.
