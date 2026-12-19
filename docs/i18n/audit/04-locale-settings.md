# 04 — Locale-sensitive formatting, language settings and per-app language infrastructure

**Status:** COMPLETE (read-only audit)
**Date:** 2026-11-29
**Scope:** `app/src/main/**`, `app/src/test/**`, `app/src/main/AndroidManifest.xml`,
`app/build.gradle.kts`, `gradle/libs.versions.toml`, `docs/i18n/`.
**Method:** static search + targeted reads. No source, XML, Gradle or manifest file was modified.
No Gradle task and no device operation was run. Complements `01-ui-strings.md`,
`02-exercise-db.md`, `03-ai-coach.md` and `05-resources-build-tests.md`.
**Line numbers are a snapshot taken during the audit (2026-11-29): phase 3 workers were editing
source concurrently, so a few cited lines may have shifted by a line or two while this report was
written.** The file paths, symbols and conclusions are unaffected.

---

## 1. Executive summary

### 1.1 Measured baseline (main source set only)

| Signal | Count | Files | Note |
|---|---:|---:|---|
| `Locale.getDefault()` call sites | **35** | 21 | Every one implicitly binds to the JVM default, *not* to an app-specific locale. |
| `Locale.US` / `Locale.ROOT` references | **43** | 17 | Mix of correct machine formats (keys, JSON, hashes) and display formats that are hard-wired to US separators. |
| `SimpleDateFormat(...)` constructions | **42** | 25 | No `DateTimeFormatter` anywhere. |
| `Calendar.getInstance()` | **19** | 6 | Local-time arithmetic; mostly correct, locale affects first-day-of-week only. |
| `String.format(...)` (java) | **18** | 11 | Plus ~22 Kotlin `"...".format(...)` calls with percent patterns. |
| Percent-format string literals (`"%...`) | **40** | 24 | Hex digests, test tags, numbers, durations. |
| `DateFormat.getDateTimeInstance(...)` | **1** | 1 | `CloudBackupPanel.kt:487`, implicit default locale. |
| `DateTimeFormatter` / `NumberFormat` / `DecimalFormat` | **0** | 0 | Nothing uses the modern/localized APIs. |
| `.lowercase()` without a locale argument | **86** | many | Mostly canonical-key matching; a few are user-facing. |
| `.uppercase()` without a locale argument | **6** | 5 | Turkish-dotless-i risk where displayed. |
| `LocaleManager` / `AppCompatDelegate.setApplicationLocales` | **0** | 0 | No per-app language infrastructure exists. |
| `android:localeConfig`, `res/xml/locale_config.xml`, `generateLocaleConfig`, `resourceConfigurations` | **0** | 0 | Manifest has `supportsRtl="true"` only. |
| Language-related DataStore key / flow / setter | **0** | 0 | No persisted language preference. |
| Tests touching locale | **2** | 2 | `WeightConversionTest.kt:60–71`, `WeighInLogsPanelTest.kt:74,104`; `ActivityHeatmapAndMuscleTest.kt:99,117` uses `Locale.getDefault()` in assertions. |

Build facts: `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`, AGP `9.1.1`
(`app/build.gradle.kts:15,19–22`; `gradle/libs.versions.toml:2`).
`MainActivity` extends **`ComponentActivity`** (`MainActivity.kt:214`), not `AppCompatActivity`,
and the XML theme is `android:Theme.DeviceDefault.NoActionBar` (`res/values/themes.xml:4`).
There is **no `androidx.appcompat` dependency**. These three facts constrain the per-app language
design in §5.

### 1.2 Key conclusions

1. **The app has no concept of "app language" today.** Every date/number format follows the JVM
   default locale. On Android 13+ a per-app locale can differ from that default, so simply adding a
   language selector will *not* change most formatted output unless formatters are given an explicit
   locale.
2. **Unit settings are already correctly independent of language.** `WEIGHT_UNIT` alone decides
   kg↔lb and km↔mi (`WeightConversion`, `DistanceFormat`); language work must not infer units from
   locale.
3. **Canonical machine formats must stay English/US-stable** (date keys, backup filenames, export
   dates, AI prompt payloads, hashes, test tags). Only *display* formatting should become
   locale-aware. Today the two are mixed in the same helpers.
4. **Settings insertion point is unambiguous:** `SettingsScreen.kt:3302–3556`,
   `UserPreferencesSettingsCard`, immediately before the `"Weight unit"` block at line 3333.
5. **Pre-13 support is unavoidable** (minSdk 24): an Android-13-only API would leave the majority
   of supported devices without a working selector.

---

## 2. Formatter inventory

Legend for "Action": **L** = route through the resolved display locale; **K** = keep fixed/US
(machine or model-facing contract); **R** = review case/composite wording; **S** = stale-cache risk.

### 2.1 Display dates and times (`Locale.getDefault()` patterns)

All of these use hard-coded `SimpleDateFormat` patterns with English ordering and English
AM/PM tokens (`a`), localised only via the JVM default. With per-app language enabled they must
receive an explicit `Locale`, and ideally be replaced by `DateFormat`/`DateTimeFormatter` with a
localized `FormatStyle` so field order and time convention follow the language rather than a fixed
English pattern.

| File:line | Pattern / use | Action |
|---|---|---|
| `widget/WorkoutWidgetDataSource.kt:220` | `EEE` weekday label in remote views | **L** — widget process must read the persisted language, not ambient `Locale.getDefault()`. |
| `ui/viewmodel/ProgressAnalyticsController.kt:86` | `MMM d` chart label | **L** |
| `ui/viewmodel/MainViewModel.kt:1834` | `MMM d` body-weight chart label | **L** |
| `ui/viewmodel/MainViewModel.kt:5098–5102` | `ThreadLocal<SimpleDateFormat>` `yyyy-MM-dd` / `MMM d` | **S** — cached formatters keep the locale they were created with; make locale-keyed or recreate on language change. The `yyyy-MM-dd` one is actually a key → **K**. |
| `MainActivity.kt:1497–1501` | `MMM d, yyyy` `summaryDate()` | **L** |
| `ui/screens/HomeScreen.kt:187`, `:188`, `:1418` | `EEEE d MMMM yyyy`, `d MMM`, `d MMM, HH:mm` | **L** — `:188` is passed into helpers at `:499`, `:579`, `:1058`, `:1170`. |
| `ui/screens/ProfileScreen.kt:205` | `MMM d, yyyy • h:mm a` | **L** — passed as a `SimpleDateFormat` parameter at `:689`, `:808`, `:849`; change the parameter type to a locale-aware formatter/lambda. |
| `ui/screens/ProgressWeightSection.kt:85` | `MMM d, yyyy • h:mm a` | **L** |
| `ui/screens/ProgressScreen.kt:265` | `MMM d, yyyy` history grouping | **L** |
| `ui/screens/ProgressScreen.kt:1280` | top-level `private val summaryDateFormat` | **S/L** — evaluated once at class load; will never observe a language change. |
| `ui/screens/ProgressScreen.kt:1264`, `:1628` | `"Generated … • last N days"` composite | **R/L** — needs a resource with positional args/plural. |
| `ui/screens/WidgetAppearanceScreen.kt:98` | `EEE` preview day | **L** |
| `ui/screens/AiCoachScreen.kt:463` | `MMM d, h:mm a` chat timestamp | **L** |
| `ui/screens/SettingsScreen.kt:4421` | `MMM d, yyyy, HH:mm` backup timestamp | **L** |
| `ui/components/AnalyticsCharts.kt:131` | `MMM d` | **L**; `:195` has English `"Latest: … • Tap graph nodes to inspect"`. |
| `ui/components/AboutDialog.kt:72`, `:138` | `d MMMM yyyy`, `"Published …"` | **R/L** |
| `ui/components/HomeComponents.kt:321` | `EEE d MMM` | **L**; `:402`, `:417`, `:419–422` add English prose (`"No workout recorded on …"`, `"… kg-reps"`). |
| `ui/components/WorkoutHistoryComponents.kt:168`, `:169`, `:238`, `:1178` | `MMM d, yyyy, h:mm a`, `MMM d, yyyy`, `EEEE d MMMM yyyy`, `EEEE, MMMM d, yyyy, h:mm a` | **L**; `:248` calls `.uppercase()` on the formatted day. |
| `ui/components/WorkoutHistoryComponents.kt:904` | `MMMM` month title in date picker | **L** |
| `ui/components/WorkoutStreakCard.kt:109` | `EEE d MMM` | **L**; `:124`, `:307` add `"Next scheduled: …"`. |
| `data/model/ActivityHeatmap.kt:168–169` | `MMM` month labels, used at `:140`, `:158` | **L** |
| `data/model/MonthlyExerciseAnalyzer.kt:220–221`, `:265` | `MMM d` day labels inside the AI prompt | **K/R** — model-facing text: prefer `Locale.US` for consistency (the sibling number formatter at `:120–132` already deliberately uses US). |
| `data/ai/AiTools.kt:1734` | `EEE, MMM d, yyyy` in tool result `dateLabel` | **K/R** — same reason: keep AI inputs stable across device languages. |
| `ui/components/CloudBackupPanel.kt:486–488` | `DateFormat.getDateTimeInstance(MEDIUM, SHORT)` | **L** — pass the resolved locale explicitly. |

### 2.2 Canonical / machine date formats — keep stable

These are storage keys, filenames, hashes or model inputs. They must **not** become locale-aware;
a locale-qualified decimal comma or non-Gregorian calendar would corrupt them.

| File:line | Use |
|---|---|
| `ui/viewmodel/ProgressAnalyticsController.kt:87` | `yyyy-MM-dd` grouping key |
| `ui/viewmodel/MainViewModel.kt:5098–5099` | `yyyy-MM-dd` ThreadLocal key (currently `getDefault()` → change to `Locale.US`) |
| `data/model/LoggedSetNumbering.kt:16–21` | `yyyy-MM-dd` day key for set numbering (currently `getDefault()` → **change to `Locale.US`**) |
| `data/model/ActivityHeatmap.kt:166` | `yyyy-MM` month key |
| `data/ai/AiTools.kt:1722` | `yyyy-MM-dd` tool result `date` |
| `data/ai/WorkoutSummaryGenerator.kt:222` | `yyyy-MM-dd HH:mm` AI prompt |
| `data/export/ExportController.kt:452`, `:456` | export filename and timestamp |
| `data/backup/UserDataBackupManager.kt:684`, `:689` | ISO-ish backup timestamps/filename |
| `data/backup/cloud/CloudBackupModels.kt:158–159` | cloud backup filename |
| `data/api/ReleaseApi.kt:268`, `:294` | GitHub `ISO_INSTANT` parsing |
| `data/backup/BackupArchiveCodec.kt:584`, `data/backup/cloud/CloudBackupRunner.kt:440` | hex digest (Locale.US correct) |
| `ui/theme/Color.kt:106`, `:115–116` | `#RRGGBB` normalization (Locale.US correct) |
| `ui/screens/SettingsScreen.kt:3047`, `:3175`, `:3410`, `:3458`, `:3980` | **test tags** built with `lowercase(Locale.US)` — keep stable so tests stay locale-independent (`05-resources-build-tests.md` agrees). |
| `data/model/WeightConversion.kt:75–105`, `data/model/ExerciseSchema.kt:115–142`, `data/model/Weekday.kt:103–117` etc. | canonical English key matching; use `Locale.ROOT`/`Locale.US`, never the display locale. |

### 2.3 Numbers, weights, distances, durations

**Canonical measurement helpers (currently US-fixed, shared by UI, export and AI):**

| File:line | Current behaviour | Needed decision |
|---|---|---|
| `data/model/WeightConversion.kt:46–61` | `String.format(Locale.US, "%.Nf")`, trims `.0`, appends `kg`/`lb` | Split into (a) canonical `format(...)` for machine/AI/export and (b) `format(..., locale)` for display. **Never change the `kg`/`lb` suffix or the conversion factor.** `WeightConversionTest.kt:60–71` currently pins the dot; if display numbers become localized that test must be narrowed to the canonical overload. |
| `data/model/DistanceFormat.kt:32–37`, `:48` | `Locale.US` `%.2f`/`%.1f`; `suffixFor()` maps LB→`mi`, KG→`km` | Same split; `suffixFor()` stays unit-only. |
| `data/model/ProfileMetrics.kt:24–27` | BMI `Locale.US` `%.1f` | Display locale overload. |
| `data/model/EffortScale.kt:81` | `Locale.US` `%.1f` | Display locale overload. |
| `ui/viewmodel/DataTransferController.kt:307–308`, `ui/screens/SettingsScreen.kt:4416–4417` | `Locale.US` `"%.1f KB/MB"` | Localize number only; unit abbreviation `KB`/`MB` is conventional and may stay. |
| `data/export/ExportController.kt:344`, `:479`, `:506`, `:533`, `:541`, `:560` | `Locale.US` numbers in exported CSV/JSON-like text | **K** — exported data must stay parseable regardless of language. |
| `data/model/MonthlyExerciseAnalyzer.kt:132`, `:412` | `Locale.US` prompt numbers | **K** — deliberate; see its comment at `:120`. |

**Default-locale percent formats (will produce `80,5` under German/Turkish etc.):**

`ui/screens/ProgressScreen.kt:170`;
`ui/components/WorkoutHistoryComponents.kt:130`;
`ui/screens/ActiveWorkoutInterface.kt:1678`;
`ui/screens/CreateRoutineScreen.kt:2509`, `:2691`;
`ui/components/AnalyticsCharts.kt:165`, `:182`, `:189`, `:266`;
`data/model/ExerciseFieldValues.kt:150`;
`ui/screens/HomeScreen.kt:1749`;
`data/model/RoutineModels.kt:599`.

**Duration / timer padding (uses default locale digits):**

`data/model/RestTimerModels.kt:15`, `:38`;
`ui/components/RestTimerComponents.kt:415`, `:449`;
`ui/screens/LogWorkoutScreen.kt:861`;
`ui/screens/RoutineWorkoutScreen.kt:189`.
These are stopwatch-style values; keep them deterministic (ASCII digits) unless the locale
explicitly requires localized numerals. Decide once and test.

**Delegating sites (no own format logic, changed automatically with the helpers):**
`data/model/WorkoutMetrics.kt:173–180`, `:215`, `:241–242`;
`data/model/ExerciseFieldValues.kt:125–144`;
`data/model/MonthlyExerciseAnalyzer.kt:32`;
`ui/components/AthleteProfileCard.kt:208–232`, `:325–330`;
`ui/components/WeightInputField.kt:57`;
`ui/screens/ProfileScreen.kt:345–376`, `:547–550`, `:891`;
`ui/screens/ProgressWeightSection.kt:116`, `:146`;
`ui/screens/HomeScreen.kt:541`, `:1206`, `:1220`;
`ui/screens/OnboardingScreen.kt:917`;
`ui/screens/WidgetAppearanceScreen.kt:178`;
`ui/screens/CreateRoutineScreen.kt:2511`;
`ui/screens/ActiveWorkoutInterface.kt:1680`, `:2556`;
`widget/WorkoutWidgetDataSource.kt:194`;
`ui/viewmodel/MainViewModel.kt:844–847`, `:874`.

### 2.4 Weekdays and calendar assumptions

- `data/model/Weekday.kt:32–40` — `names`, `shortNames`, `initials` are **hard-coded English**
  ("Monday", "Mon", "M"). `localisedName(weekday, locale)` already exists at `:127–132` but has
  **zero production callers**. Display sites that would need it:
  `HomeScreen.kt:951`, `:1015`, `:1026`, `:1106`, `:1126`;
  `PlanScreen.kt:1202`, `:1663`, `:1714`;
  `CreateRoutineScreen.kt:585`, `:955`;
  `AiCoachScreen.kt:808`, `:959`;
  `DayDropdown.kt:79`, `:106`;
  `PredefinedRoutinesSheet.kt:246`, `:309`;
  `RoutineComponents.kt:133`, `:235`, `:245`;
  `WorkoutWidgetDataSource.kt:123`, `:134`;
  `PlanRepository.kt:267`;
  `MainViewModel.kt:3853`;
  `RoutineModelMigration.kt:59`;
  `RoutineSchedule.kt:132`;
  `PredefinedRoutines.kt:45`;
  `RoutineModels.kt:308`.
  **Keep the English names as the canonical storage/AI vocabulary** (`Weekday.fromName()` at
  `:103–117` parses English names and ISO numbers from routines and AI output); add a separate
  localized display path. Do not translate persisted `dayName` strings.
- `Weekday.of()` (`:57–61`), `LocalDateKey` (`:24`, `:41`, `:50`) and `ActivityHeatmap`
  (`:68`, `:82`, `:104`) use `Calendar.getInstance()` in the device time zone, which is correct
  for wall-clock weeks. Locale only matters for `Calendar.getFirstDayOfWeek()`; the app already
  uses the explicit `WEEK_STARTS_ON_MONDAY` preference, so locale must not override it.
- `WorkoutWidgetUpdater.kt:88–92` builds `"Best: N workout days"` and truncates the weekday label
  with `take(1)` — see `05-resources-build-tests.md:72–75`.

### 2.5 Case folding / canonical matching (review, mostly keep as-is)

86 `.lowercase()` calls with no locale. They are predominantly canonical key matching over English
dataset names (Turkish `I` is the classic failure: `"INCREASE".lowercase(tr)` loses the dot).
Highest-value fixes: `Weekday.kt:104`, `:113`; `WeightConversion.kt:76`;
`ExerciseSchema.kt:115`, `:127`, `:142`; `ExportController.kt:166`, `:171`, `:192`, `:237`, `:258`;
`AiTools.kt:262` (already `Locale.ROOT` — use this as the pattern). Where the result is shown to
the user (`HomeScreen.kt:951`, `:1568`; `WorkoutHistoryComponents.kt:248`;
`OperationStatusCard.kt:120`; `WidgetAppearanceScreen.kt:431`; `WorkoutWidgetUpdater.kt:187`),
use a locale-aware uppercase/lowercase or a resource string instead.

### 2.6 Composite English strings around formatted values

These need string resources with positional arguments and plurals in phase 3/4, not just a locale
argument on the formatter: `ProgressScreen.kt:1264`; `AboutDialog.kt:138`;
`HomeScreen.kt:1220`; `HomeComponents.kt:417`, `:419–422`; `WorkoutStreakCard.kt:124`;
`AnalyticsCharts.kt:195`; `WorkoutHistoryComponents.kt:174`, `:248`;
`SettingsScreen.kt:4416–4421` (`KB/MB`); `RecentWorkoutFormatter.kt` and
`WorkoutSummaryDialog.kt` (durations). Coordinate with `01-ui-strings.md`.

### 2.7 Caching hazards

- `MainViewModel.kt:5098–5102` ThreadLocal formatters.
- `ProgressScreen.kt:1280` top-level `val summaryDateFormat`.
- `MainViewModel.kt:1834`, `ActivityHeatmap.kt:169` (factory closes over the ambient locale).
Each must be rebuilt or keyed by locale when the language changes, or replaced by a single injected
`AppFormatter` whose locale is a `StateFlow`.

---

## 3. Settings / preferences architecture

### 3.1 DataStore and repository

- Single DataStore: `val Context.userDataStore by preferencesDataStore("user_preferences")`
  — `data/preferences/UserPreferencesRepository.kt:21`.
- Keys live in `UserPreferencesRepository.Companion` (`:46–271`). Unit-related keys:
  `WEIGHT_UNIT` (`:111`), `EFFORT_DISPLAY` (`:114`), `WEEK_STARTS_ON_MONDAY` (`:187`).
- Read model: `AppSettings` (`:275–319`) is the Settings-screen snapshot; `appSettingsFlow`
  (`:321–341`) maps every key with a default. Individual dedicated flows exist where a change must
  be observed without recomposing everything (`themeModeFlow :452`, `fullscreenEnabledFlow :437`,
  `liquidGlassEnabledFlow :423`, `preferredUnitFlow :852`, etc.).
- Write pattern: small `suspend fun setX(...)` performing one `context.userDataStore.edit`.
- ViewModel: `MainViewModel.kt:213` owns the repository; `appSettings: StateFlow<AppSettings>`
  at `:2611–2616`; setters `setWeekStartsOnMonday :2952`, `setWeightUnit :2985`,
  `setThemeMode :2688`, all `viewModelScope.launch(Dispatchers.IO)`.
- **No language key, flow, enum or setter exists.**
- Backup/restore allowlist: `data/backup/BackupPreferencesStore.kt:433–469` (`EXPORTABLE_KEYS`)
  and `readPreferences()` at `:327–357`; schema `PreferencesSectionV1` in `BackupSchema.kt:456`.
  A new language key is **not** exported/restored unless added there (see §6).
- "Delete App Data": `MainViewModel.kt:1921–1959` → `userPreferencesRepo.clearAllPreferences()`
  at `:1946` (`UserPreferencesRepository.kt:1055–1059` clears the whole DataStore).

### 3.2 Settings screen structure

`ui/screens/SettingsScreen.kt`:

- `SettingsPage` enum `:198–211` — hub + six first-level pages; `USER_PREFERENCES` at `:202`
  (subtitle `"Units, week start, autosave, rest alerts and demos"`).
- `SettingsScreen()` `:221`; `AnimatedContent` over `settingsPage` `:478–494`; the branch for
  `USER_PREFERENCES` is `:582–588` and renders a single `UserPreferencesSettingsCard`.
- Category hub rows `:2990–3029`; "User Preferences" row `:2999–3004`.
- **`UserPreferencesSettingsCard()` `:3302–3556`** — the target card. Current order:
  header/title `:3317–3331`, **Weight unit `:3333–3374`**, Week starts on `:3380–3422`,
  Effort display `:3428–3474`, Autosave interval `:3480–3523`, then three `SettingSwitchRow`s
  `:3529–3553`. Dividers use the `Spacer(14.dp) + HorizontalDivider + Spacer(2.dp)` pattern
  (e.g. `:3376–3378`).
- `SettingSwitchRow` helper `:4232+`; chips are hand-built `Box`es with `testTag`s
  (`settings_unit_* :3362`, `settings_week_start_* :3410`, `settings_effort_display_* :3458`,
  `settings_autosave_* :3511`).

### 3.3 Exact Settings insertion point

> **Insert a "Language" block as the first preference inside `UserPreferencesSettingsCard`,
> between `Spacer(modifier = Modifier.height(14.dp))` at `SettingsScreen.kt:3331` and the
> `"Weight unit"` `Text` at `SettingsScreen.kt:3333`, followed by the standard divider at
> `:3376–3378`.**

Why first: language changes every other label on the page, so it should be the first thing an
athlete sees; it is also a user preference, not an appearance setting, so it belongs in this card
rather than `AppearanceSettingsCard` (`:3098+`). Suggested test tags, following convention:
`settings_language_selector` for the card/row and `settings_language_<bcp47-tag>` for each choice
(e.g. `settings_language_zh-CN`). Keep tags ASCII/locale-independent.

Optional secondary touch points (not required): update the hub subtitle at `SettingsScreen.kt:3001`
and the enum subtitle at `:202` to mention language, e.g. "Language, units, week start, autosave…".

---

## 4. Recommended language selector design

### 4.1 Data model

Introduce a small `AppLanguage` value object/enum in `data/preferences` (or a new
`data/locale/AppLanguages.kt`). Canonical values:

| Choice | Stored tag | Resource dir |
|---|---|---|
| Follow system | `""` (empty) | device locale, fallback `values/` |
| English | `en` | `values/` |
| German | `de` | `values-de/` |
| French | `fr` | `values-fr/` |
| Italian | `it` | `values-it/` |
| Simplified Chinese | `zh-CN` | `values-zh-rCN/` |
| Japanese | `ja` | `values-ja/` |
| Portuguese (Brazil) | `pt-BR` | `values-pt-rBR/` |
| Spanish | `es` | `values-es/` |

Exactly the seven mission locales (`INTERNATIONALIZATION_MISSION.md §2`) plus "Follow system".
Normalize with `Locale.forLanguageTag(raw).toLanguageTag()`; reject unknown tags by falling back to
`""` rather than crashing. **Do not** add a locale inferred from `WEIGHT_UNIT`.

### 4.2 Repository / ViewModel changes (implementation scope for phase 6)

1. `UserPreferencesRepository`: add `LANGUAGE_TAG = stringPreferencesKey("language_tag")`;
   add `languageTagFlow: Flow<String>` (default `""`); add `AppSettings.languageTag: String`
   (default `""`) and map it in `appSettingsFlow`; add `suspend fun setLanguageTag(tag: String)`
   that writes only a canonical tag (or removes the key for `""`). Put it beside `WEIGHT_UNIT`
   (`:111`) and `setWeightUnit` (`:384`).
2. `MainViewModel`: expose `languageTag: StateFlow<String>` near `appSettings` (`:2611`) and
   `setLanguage(tag: String)` near `setWeightUnit` (`:2985`). The setter persists first, then asks
   the platform layer (§5) to apply; on API 33+ the platform may recreate the activity, so persist
   **before** calling it.
3. `SettingsScreen`: wire `appSettings.languageTag` and `viewModel::setLanguage` into the block at
   §3.3. A two-column chip row is consistent with "Weight unit"; an eight-choice dialog/list is
   clearer and avoids cramped labels. Show the native language name ("Deutsch", "简体中文",
   "Português (Brasil)") so it is recognizable in every language, plus "Follow system" first.
4. Formatting: add one `AppLocale` helper (e.g. `data/locale/AppLocale.kt`) exposing
   `fun effectiveLocale(): Locale` from the platform locale when set, else `LocaleList.getDefault()[0]`,
   and a Compose `LocalAppLocale` provided in `MainActivity.kt:398–399` around
   `MyApplicationTheme(...) { CompositionLocalProvider(LocalLiquidGlassEnabled ...) }`.
   Route the §2.1/§2.3 **display** call sites through it; keep §2.2 machine formats untouched.
   Widgets/receivers/background workers read the persisted tag directly from DataStore (no
   CompositionLocal available there).

### 4.3 Behaviour on selection

- Persist tag → apply platform locale → activity/Compose recomposition or recreation → all display
  formatters pick up the new locale.
- "Follow system" writes `""` and resets the platform locale to the empty locale list.
- Changing language must **never** modify `WEIGHT_UNIT`, `WEEK_STARTS_ON_MONDAY`, `EFFORT_DISPLAY`,
  or any stored weight/distance value (§7).

---

## 5. Per-app language plan

### 5.1 Current state

- `AndroidManifest.xml:22–32` — `<application>` has `android:supportsRtl="true"` but **no**
  `android:localeConfig`; no `AppLocalesMetadataHolderService` entry.
- `app/build.gradle.kts:17–29` — no `androidResources { generateLocaleConfig = true }` and no
  `defaultConfig.resourceConfigurations`.
- `res/values/strings.xml` has only 19 widget strings; no `values-*` directories (`05` report).
- `MainActivity : ComponentActivity` (`MainActivity.kt:214`); XML theme is DeviceDefault;
  no appcompat dependency.

### 5.2 Recommended architecture

**Two platform paths, one app-level source of truth (the DataStore tag).**

**Resource declaration (both paths).** Preferred: AGP automatic config, since AGP is 9.1.1:

```
android { androidResources { generateLocaleConfig = true } }
```

plus `app/src/main/res/resources.properties` with `unqualifiedResLocale=en` (or `en-US`), and the
seven `values-*` trees. AGP generates `LocaleConfig` and injects `android:localeConfig` into the
merged manifest. **Do not** also create a manual `res/xml/locale_config.xml` — the build fails if
both exist. Alternatively (manual, fully explicit): add `res/xml/locale_config.xml` listing
`en`, `de`, `fr`, `it`, `zh-CN`, `ja`, `pt-BR`, `es`, set
`android:localeConfig="@xml/locale_config"` on `<application>`, and add the same list to
`defaultConfig.resourceConfigurations` (`b+zh+Hans+CN`, `b+pt+BR` forms as required). Pick one
approach; automatic is recommended. `supportsRtl="true"` stays, even though none of the seven
target locales is RTL.

**API 33+ (Android 13 and newer).** Use the framework `LocaleManager`:
`context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList(tag)`
(or an empty `LocaleList` for "follow system"). This is a write-only surface; read the effective
locale **in-process** via `resources.configuration.locales[0]` / `LocaleList.getDefault()`, never
by reading `LocaleManager` (Android's own docs say apps should treat it as write-side). System
Settings → App Languages then shows the app, and changes made there flow back as a configuration
change; on the next activity start reconcile that in-process locale into the DataStore tag so the
selector reflects reality.

**API 32 and below.** Two viable approaches:

- **A (recommended if a small migration is acceptable): `AppCompatDelegate.setApplicationLocales`.**
  Requires adding `androidx.appcompat:appcompat` (1.6.0+), changing `MainActivity` to extend
  `AppCompatActivity`, and changing `res/values/themes.xml:4` to an AppCompat-parented theme
  (e.g. `Theme.AppCompat.DayNight.NoActionBar`); Compose still supplies the visual Material 3 theme
  through `MyApplicationTheme` (`Theme.kt:85–117`). Add the
  `AppLocalesMetadataHolderService` manifest entry. With `autoStoreLocales=true`, AndroidX handles
  pre-33 storage and applies the locale to the activity context; with `autoStoreLocales=false`,
  the app owns storage (our DataStore) and must call `setApplicationLocales` before `onCreate`,
  keeping a one-time handoff on first launch after an OS upgrade. **Because we already own a
  DataStore preference, `autoStoreLocales=false` + one-time handoff gives a genuinely single source
  of truth**, at the cost of more wiring.
- **B (no new dependency): framework + custom context.** Keep `ComponentActivity`; on API 33+
  use `LocaleManager`; on API ≤32 wrap `attachBaseContext(newBase)` with a `Configuration` whose
  `setLocales(LocaleList(tag))` comes from DataStore, recreate the activity when the tag changes,
  and set the equivalent locale on the `Application` context for widgets/workers. This is more
  manual code and must also handle process-wide `Locale.getDefault()` (see the warning below).

**Critical warning for this codebase:** 35 call sites use `Locale.getDefault()`. Neither an
Android-13 app locale nor an `attachBaseContext` wrapper is guaranteed to change that JVM-global
value. Do **not** rely on it: inject an explicit locale everywhere display formatting happens
(§4.2 step 4). As a transitional shim for non-Compose surfaces only, `Locale.setDefault()` may be
set once at application startup from the resolved locale, but it is global and should not be the
long-term contract.

**Widgets and background surfaces.** `WorkoutWidgetDataSource.kt:220`,
`WorkoutWidgetUpdater.kt:88–92`, `RestTimerReceiver.kt` notification text and
`CloudBackupWorker`/`CloudBackupRunner` filenames/messages run outside Compose. They must resolve
the locale from persisted state (or from `createDeviceProtectedStorageContext`-safe app context
configuration), and notification channel names may need locale-specific IDs because an existing
channel's name cannot be renamed — see `05-resources-build-tests.md:104–111`.

### 5.3 Summary of behaviour by API level

| API | In-app picker | System Settings > App Languages | Persistence |
|---|---|---|---|
| 33+ | `LocaleManager.setApplicationLocales` (or AppCompatDelegate) | Available and kept in sync | System-backed; mirrored to DataStore tag |
| 24–32 | `AppCompatDelegate.setApplicationLocales` (Option A) or custom `attachBaseContext` (Option B) | Not available | DataStore (Option A with `autoStoreLocales=false` keeps one source; with `true`, AppCompat storage is authoritative and DataStore is a mirror) |

---

## 6. Persistence, backup and fallback behaviour

1. **Key:** `language_tag` (string) in the existing `user_preferences` DataStore. `""`/absent =
   "Follow system". No new DataStore file.
2. **Normalization:** accept only the eight canonical tags in §4.1; normalize with
   `Locale.forLanguageTag(...).toLanguageTag()`; unknown/blank → `""`; never let a malformed value
   crash startup or produce a missing-resource exception.
3. **Precedence on cold start:** if DataStore has an explicit tag, apply it to the platform;
   if DataStore is empty but the platform reports an app-specific locale (API 33+), adopt that tag
   into DataStore so the selector is truthful; otherwise follow system.
4. **System-side change (API 33+):** treat the in-process locale as the live value after a
   configuration change and reconcile the DataStore tag on the next start; do not overwrite a
   deliberate in-app choice with a stale cached value.
5. **Backup/restore:** add an optional `language` field to `PreferencesSectionV1`
   (`BackupSchema.kt:456`) with a migration default of `null` so old archives still import, add
   `LANGUAGE_TAG` to `BackupPreferencesStore.EXPORTABLE_KEYS` (`:433–469`) and to
   `readPreferences()`/`apply()` (`:327–357`, `:137–163`). After a restore, re-apply the platform
   locale (activity recreation). Note that API 33+ also backs up per-app locales at system level;
   define the in-app DataStore value as authoritative when present to avoid a split brain.
6. **Delete App Data:** `clearAllPreferences()` (`MainViewModel.kt:1946`) will clear the tag.
   Explicitly also reset platform locales to the empty list, otherwise API 33+ would keep the old
   language while the DataStore says "follow system".
7. **Display fallback chain:** explicit app tag → in-app platform locale (API 33+) → system
   `LocaleList[0]` → bundled default (`values/`, English). Resource resolution itself follows
   Android's normal locale fallback; formatters must use the same resolved locale to avoid a
   translated UI with English dates.
8. **Machine formats:** always `Locale.US`/`Locale.ROOT` regardless of language (§2.2), including
   in exports, backup filenames, AI prompts and test tags.

---

## 7. Unit preferences remain independent of language

- `WEIGHT_UNIT` (`UserPreferencesRepository.kt:111`, default `"kg"`) is the **only** input to
  `WeightConversion` (`kg`↔`lb`, `POUNDS_PER_KILOGRAM` at `WeightConversion.kt:21`) and, through
  `DistanceFormat.suffixFor()` (`DistanceFormat.kt:16`), to `km`↔`mi` (`:24–25`).
- `UserPreferencesRepository.preferredUnitFlow:852–854` deliberately reads the live key first and
  the profile key second; this must keep working when a language tag is added.
- `EFFORT_DISPLAY` (RIR/RPE) and `WEEK_STARTS_ON_MONDAY` are likewise presentation/plan preferences
  and must not be derived from locale (week start in particular is already an explicit override of
  locale convention).
- **Rule for implementation:** the language selector may change only the `Locale` passed to display
  formatters and resource resolution. It must not write `WEIGHT_UNIT`, `PROFILE_PREFERRED_UNIT`,
  `EFFORT_DISPLAY`, `WEEK_STARTS_ON_MONDAY`, any stored kilogram value, or any unit suffix. Tests in
  §8 assert this explicitly.
- Stored data is canonical kg/km by design (`WeightConversion.kt:5–11`, `DistanceFormat.kt:5–11`);
  changing language never rewrites history.

---

## 8. Existing tests and test plan

### 8.1 Existing coverage (baseline)

- `app/src/test/java/com/example/WeightConversionTest.kt:51–71` — conversion, `.0` trimming, and a
  test that temporarily sets `Locale.GERMANY` to prove the dot separator is stable. **This test is
  the decision point for localized display numbers** (§2.3).
- `app/src/test/java/com/example/WeighInLogsPanelTest.kt:74`, `:104` — pins `Locale.US` formatter
  for screenshot-style Compose tests.
- `app/src/test/java/com/example/ActivityHeatmapAndMuscleTest.kt:99`, `:117` — computes expected
  month labels with `Locale.getDefault()`.
- `app/src/test/java/com/example/CardioExerciseTest.kt:223–248` — exact `DistanceFormat` strings.
- `app/src/test/java/com/example/ThemePreferencesTest.kt` and `FullscreenPreferencesTest.kt`,
  `LiquidGlassPreferencesTest.kt`, `HomeWidgetPreferencesTest.kt` — the established Robolectric
  DataStore round-trip pattern (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk=[36])`,
  `ApplicationProvider.getApplicationContext<Context>()`, `flow.first()`, reopened repository).
  `LanguagePreferencesTest` should copy this shape exactly.
- `app/src/test/java/com/example/LoggedSetNumberingTest.kt`,
  `MonthlyExerciseAnalyzerTest.kt`, `RoutineRestFormatTest.kt`, `ExerciseFieldValuesTest.kt`,
  `EffortScaleTest.kt` — cover formatters but not under non-default locales.
- No `androidTest` locale test, no Compose test for a language selector, no test of platform locale
  APIs. `unitTests.isIncludeAndroidResources = true` (`app/build.gradle.kts:76`) is already enabled.

### 8.2 Tests to add (phase 6/8)

| Test | What it proves |
|---|---|
| `AppLanguageTest` (pure JUnit) | All eight tags normalize; unknown tags → `""`; parsing is locale-independent under `Locale.setDefault(Locale("tr"))`. |
| `LanguagePreferencesTest` (Robolectric) | Default is `""`; every tag round-trips through a fresh repository; appears in `appSettingsFlow`; invalid stored value falls back; `setLanguageTag` does **not** change `WEIGHT_UNIT`, `WEEK_STARTS_ON_MONDAY` or `EFFORT_DISPLAY`; `clearAllPreferences()` resets it. |
| `LocaleFormattingTest` (Robolectric, `@Config(qualifiers=...)` for `de`, `fr`, `it`, `ja`, `zh-CN`, `pt-BR`, `es`) | Display dates use localized month/weekday names and expected field order; canonical keys stay `yyyy-MM-dd` with ASCII digits; localized decimal separators where chosen; machine formats (export, backup filename, AI prompt) stay `Locale.US`. |
| `LocalizedFormatterCacheTest` | Formatters produced after a locale change are not stale (covers `MainViewModel:5098`, `ProgressScreen:1280`). |
| `SettingsLanguageSelectorTest` (Compose/Robolectric) | Settings → User Preferences shows `settings_language_selector`; selecting each tag calls the setter; current selection is reflected; tags are unchanged under a non-English default locale. |
| `BackupLanguageRoundTripTest` | A backup with `language=null` imports; a backup with `language="ja"` restores and re-applies the locale; old fixtures still import. |
| Instrumented test (`app/src/androidTest`, API 33+) | `LocaleManager.setApplicationLocales` updates the in-process locale, survives process restart, empty list resets to system; activity recreation does not lose DataStore state. |
| API ≤32 test (Robolectric `attachBaseContext` or instrumented on API 24–32) | Persisted tag is applied on cold start; changing it recreates/recomposes; widgets read the same locale. |
| Conformance suite | Pin locale to `en-US` for screenshot baselines (`05-resources-build-tests.md:249–252`) or regenerate references per locale; run one smoke pass per target language. |

Existing tests that need **updating**, not just adding: `WeightConversionTest.kt:60–71`
(if display numbers become localized), `CardioExerciseTest.kt:223–248`,
`ActivityHeatmapAndMuscleTest.kt:99,117`, and any `WeighInLogsPanelTest`/screenshot baseline that
asserts exact English month names.

---

## 9. Open decisions for the orchestrator

1. **Display decimal separator:** keep `Locale.US` dot everywhere (current behaviour, existing
   test), or use the app locale on display surfaces only? Recommendation: keep US for canonical
   measurement strings and introduce a separate locale-aware display overload; otherwise the
   historical "dot is deliberate" decision (shared with AI prompts and exports) is lost.
2. **AppCompat migration (Option A) vs custom context (Option B):** A is the supported pre-33 path
   and gives system-settings sync, but requires one activity base-class change plus a theme-parent
   change and careful choice of `autoStoreLocales`. B avoids new dependencies but requires manual
   `attachBaseContext`, process-locale handling and widget plumbing.
3. **Automatic vs manual `LocaleConfig`:** automatic (`generateLocaleConfig`) is less code and
   cannot drift from `values-*` dirs; manual is explicit and matches the exact seven-locale list.
   Never enable both.
4. **AI prompt text:** decide that all model-facing dates/numbers stay US/English stable
   (`AiTools.kt:1734`, `MonthlyExerciseAnalyzer.kt:220–265`) while the AI *Coach UI* is localized —
   coordinate with `03-ai-coach.md`.

---

### Appendix — file:line quick index (display formatters to change)

`MainActivity.kt:1497`; `WorkoutWidgetDataSource.kt:220`; `ProgressAnalyticsController.kt:86`;
`MainViewModel.kt:1834,5098–5102`; `AboutDialog.kt:72`; `AiCoachScreen.kt:463`;
`HomeScreen.kt:187,188,1418`; `ProfileScreen.kt:205,689,808,849`;
`ProgressWeightSection.kt:85`; `WidgetAppearanceScreen.kt:98`;
`ProgressScreen.kt:170,265,1280`; `AnalyticsCharts.kt:131`; `ActivityHeatmap.kt:169`;
`SettingsScreen.kt:4421`; `AiTools.kt:1734`; `HomeComponents.kt:321`;
`WorkoutHistoryComponents.kt:130,168,169,238,904,1178`; `WorkoutStreakCard.kt:109`;
`WeightConversion.kt:53`; `DistanceFormat.kt:36,48`; `ProfileMetrics.kt:26`; `EffortScale.kt:81`;
`DataTransferController.kt:307–308`; `SettingsScreen.kt:4416–4417`.
