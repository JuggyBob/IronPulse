# IronPulse — i18n Architecture Decisions

**Canonical location:** `docs/i18n/ARCHITECTURE_DECISIONS.md`
**Recorded:** 2026-11-29 by the orchestrator (decision record only — no source, XML or Gradle changes)
**Charter:** `docs/i18n/INTERNATIONALIZATION_MISSION.md`
**Status log:** `docs/i18n/INTERNATIONALIZATION_PROGRESS.md`

These are orchestrator decisions made from the completed audits (`02-exercise-db.md`,
`03-ai-coach.md`, `05-resources-build-tests.md`) plus the in-progress workstreams. They are binding
for delegated implementation. The main agent is **orchestrator only** and must never write
Kotlin/XML/translations or fix implementation bugs; every implementation, translation, test and
bug-fix task goes to `opencode-go/hy4-flash-free#high`. If a decision needs revision, revise this
document first and then tell the workers — do not silently deviate in code.

---

## 1. UI strings — Android resources, feature-owned files

- All user-visible UI text lives in Android string resources; Compose code uses `stringResource()`
  and `pluralStringResource()` for quantity-sensitive text. `getString()` is used outside Compose.
- English is the default and remains authoritative (`app/src/main/res/values/`); locale trees are
  `values-de`, `values-fr`, `values-it`, `values-zh-rCN`, `values-ja`, `values-pt-rBR`, `values-es`.
- Split the single 17-key `strings.xml` into feature-owned English files to avoid contention:
  `strings_home.xml`, `strings_plan.xml`, `strings_workout.xml`, `strings_progress.xml`,
  `strings_settings.xml`, `strings_ai.xml`, `strings_common.xml`, `strings_widgets.xml`.
  Keep `app_name` and manifest/widget labels where Android resolves them today if moving them would
  break the manifest; document any such exception here before moving it.
- **File ownership rule:** one delegated worker owns each resource file at a time. No shared-file
  edits without explicit ownership recorded in the ownership map (charter section 6 / progress log).
  Locale files follow the same owner as their English counterpart.
- Use named format arguments (`%1$s`) and plurals instead of string concatenation; keep `testTag`
  values and non-localizable identifiers out of resources. Content descriptions are localizable.

## 2. Exercise database — canonical English + translation table

- Keep the `exercises` table canonical English. Stable identity and matching fields are never
  translated: ids (4-digit dataset `id` / `sourceId`), names used for matching, muscle vocabularies,
  media paths, `exerciseType`, `supportedFields`, backup/export keys and history snapshots.
- Add an `exercise_translations` Room table with composite primary key `(source_id, locale)` and
  translated display columns: `name`, `category`, `equipment`, `target`, `secondaryMuscles`
  (stored consistently, e.g. JSON), `instructions` (and optional `description`). Key on `sourceId`,
  never on the auto-generated `Exercise.id`.
- Seed translations from bundled per-locale JSON assets keyed by the same 4-digit ids as
  `exercises.json`; import once per locale/version. Missing or partial entries simply stay absent
  and fall back field-by-field to English.
- Implement **one resolver** (e.g. `ExerciseDisplay(exercise, locale)`) used by every UI path,
  export and AI-facing display. It is the only component that applies locale to exercise text and
  always falls back to canonical English per field. Keep an English `name` available for
  `RoutineParser`, search aliases, predefined templates and library matching.
- Version translations independently of `DATASET_VERSION`: reseeding the English catalog must not
  erase translated display text, and updating translations must not rewrite the English dataset.

## 3. AI Coach — canonical instructions, one language directive

- Static coach UI strings (labels, buttons, error display copy) go to Android resources.
- Keep system instructions, task prompts and tool definitions/descriptions in canonical English.
  Never translate tool names, JSON keys, roles, provider keys, model identifiers, stored chats,
  or user/AI-generated message content. Prior conversations are not rewritten.
- Inject a `LanguageProvider` into `AiService`; in `complete()`, resolve the selected language and
  append a concrete response-language directive to the system instruction **before**
  `engine.run()` (so it is inside the system message ahead of engine-added suffixes). Because all
  coach paths route through `complete()`, this covers text completion, chat, proposals,
  generators and workout summaries without touching prompt templates.
- Split display-only error copy from machine-facing `AiException.message` text; translate only the
  display side. Resolve the directive to a real language name/id — never a placeholder phrase.
  Verify with `AUTO`, `NATIVE` and `COMPATIBILITY` tool modes and add parser tests per locale.

## 4. Language selector — persisted, immediate, Android 13+ aware

- Location: Settings > User Preferences.
- Persist the selected language; apply immediately without requiring an activity restart where the
  platform allows, and guarantee it survives process/app restart.
- Integrate Android 13+ per-app locale APIs (`setApplicationLocales` / locale manager); on older
  Android use an app-internal locale override and an explicit fallback to system locale. Final
  details for pre-13 behaviour remain **pending the locale/settings audit (04)** — do not invent
  them in code before that report lands.

## 5. Locale formatting — selected app locale, not system default by accident

- Format dates, times, numbers, weights/measures and units with the **selected app locale**. Do not
  rely blindly on `Locale.getDefault()` or hardcoded `Locale.US` when the app language can differ
  from the system locale. This includes weekday/date labels that enter AI prompts and exports.
- Keep the existing kg/lb and distance-unit preferences independent of language: changing language
  must not change measurement units, and changing units must not change language.

## 6. Testing and fixtures

- Add a locale-parity lint gate: every key present in the default resources must be present in all
  seven locale trees, with no orphaned keys; fail the build on missing translations (with an
  explicit, reviewed exception mechanism if strictly necessary).
- Roborazzi: pin the locale (e.g. `en-US`) in all four screenshot suites before extraction; keep the
  20 committed goldens as the English baseline and regenerate other locales deliberately via an
  explicit record task — never as a side effect of a normal test run.
- AndroidForge fixtures/assertions: use locale-independent selectors and `testTag`s wherever
  possible; translate content descriptions only, never `testTag` values.
- Verification commands remain `gradlew.bat assembleDebug` and `gradlew.bat testDebugUnitTest`,
  plus locale smoke checks for all seven languages before the final report.

---

## Decision provenance

| Decision | Basis |
|---|---|
| 1 UI resources / feature files | `audit/05-resources-build-tests.md`; mission brief |
| 2 Exercise DB hybrid table + resolver | `audit/02-exercise-db.md` §Recommendation |
| 3 AI language directive via `complete()` | `audit/03-ai-coach.md` §recommendations/risks |
| 4 Language selector | Mission brief; details deferred to `audit/04-locale-settings.md` |
| 5 Locale formatting | Mission brief; `audit/03-ai-coach.md` locale-drift risk |
| 6 Testing/fixtures | `audit/05-resources-build-tests.md`; `audit/07-tests-fixtures.md` (in progress) |
