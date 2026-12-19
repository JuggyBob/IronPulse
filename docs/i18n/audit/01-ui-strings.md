# UI String Audit — IronPulse (seven-language i18n mission)

**Audit type:** read-only, point-in-time snapshot of `app/src/main/java/com/example`
**Companion data:** `docs/i18n/audit/ui-strings.csv` (UTF-8, one row per occurrence)
**Model:** opencode-go/hy4-flash-free#high

> **Snapshot caveat.** This audit was produced while sibling agents were already localizing
> individual screens. At audit time `ui/components/AboutDialog.kt` and
> `ui/components/AppVersionFooter.kt` had begun moving literals into
> `res/values/strings_about.xml`. Row line numbers therefore reflect the tree as scanned;
> re-verify line numbers before mechanically applying any change. Strings already replaced by
> `stringResource(...)` are out of scope and are not reported as hardcoded occurrences.

---

## 1. Methodology

1. **Enumeration.** A Python scanner walked every `.kt` file under
   `app/src/main/java/com/example` and extracted every double-quoted literal containing at least
   one ASCII letter, with file, line number and a ±1-line context window (8,288 literals in
   total). Triple-quoted blocks were inspected separately (predominantly SQL and AI protocol
   scaffolding). `rg` was used throughout for cross-checks.
2. **Classification.** Each literal was classified using the surrounding source expression:
   composable parameters (`text =`, `title =`, `subtitle =`, `label =`, `contentDescription =`,
   `placeholder =`, `message =`, `actionLabel =`, `detail =`, `description =`), direct
   `Text("…")` calls, snackbar/toast arguments, notification builders, `RemoteViews`
   `setTextViewText`, enum/data-class display-name/description constructors, `listOf`/`arrayOf`
   of display text, concatenation fragments and interpolated templates. Anything else that
   *looked* like natural language was retained as an inferred `text` or `borderline` row rather
   than silently dropped.
3. **Exclusions.** Internal identifiers, preference/serialization/database keys, `testTag` and
   analytics labels, `PerfTrace` labels, navigation routes, MIME types, URIs/package names,
   regexes, format specifiers, SQL, `BuildConfig` sentinels, comparison/substring tokens, log
   messages, comments and JSON scaffolding were excluded. AI system/protocol prompts were **not**
   silently excluded — they are captured as `borderline` rows with an explicit note.
4. **Verification.** A reverse check enumerated every *excluded* literal that still looked like
   display text; the 46 survivors were reviewed by hand and found to be date-format patterns,
   SQL, or already-included strings at shifted line numbers (see snapshot caveat). Targeted
   reads verified widgets, notifications, update/install error paths, and data-model label
   containers.
5. **Never modified source.** Only files under `docs/i18n/audit/` were written; no Gradle or
   device operations were run.

### Kind taxonomy used in the CSV

| kind | Meaning |
|---|---|
| `text` | Body/label text in a Composable or inferred from a display-looking literal in UI source |
| `content_description` | Accessibility label (`contentDescription`, `.semantics`) |
| `title` / `subtitle` | Section, dialog and card headings and supporting copy |
| `label` | Buttons, tabs, chips, action labels, icon-picker names |
| `message` | Snackbar, toast, error and validation messages shown to the user |
| `hint` | Placeholder / input hint |
| `template` | Interpolated or concatenated strings (one row per fragment) |
| `display_data` | Enum/data-class display names, units and description pairs |
| `array` | Display strings stored in `listOf` / `arrayOf` |
| `notification` | Notification channel name/description, title and body text |
| `widget` | Text rendered into a home-screen widget via `RemoteViews` |
| `borderline` | Uncertain — flagged for a human decision, not for blind extraction |

---

## 2. Counts

### 2.1 By kind

| kind | occurrences |
|---|---:|
| text | 1,780 |
| borderline | 1,052 |
| template | 528 |
| display_data | 310 |
| content_description | 130 |
| subtitle | 76 |
| title | 56 |
| label | 54 |
| message | 27 |
| array | 20 |
| notification | 11 |
| widget | 9 |
| hint | 2 |
| **Total** | **4,055** |

### 2.2 By area

| area | occurrences |
|---|---:|
| `ui/` (screens, components, viewmodels) | 2,400 |
| `data/` (models, AI, backup, export, DAO/DB) | 1,600 |
| `util/` | 25 |
| `MainActivity.kt` | 24 |
| `widget/` | 6 |

**129 Kotlin files affected.**

### 2.3 Highest-volume files

| file | rows |
|---|---:|
| `ui/viewmodel/MainViewModel.kt` | 446 |
| `ui/screens/SettingsScreen.kt` | 412 |
| `data/ai/AiTools.kt` | 161 |
| `data/backup/BackupValidator.kt` | 151 |
| `ui/screens/PlanScreen.kt` | 124 |
| `ui/screens/AiCoachScreen.kt` | 101 |
| `data/model/ExerciseSchema.kt` | 99 |
| `data/export/ExportController.kt` | 91 |
| `ui/screens/CreateRoutineScreen.kt` | 91 |
| `ui/screens/ProgressScreen.kt` | 86 |
| `data/model/PlanTemplates.kt` | 85 |
| `data/model/PredefinedRoutines.kt` | 74 |
| `data/model/MusclePart.kt` | 73 |
| `ui/components/ExerciseEditorDialog.kt` | 73 |

### 2.4 Unique vs occurrence counts

| measure | count |
|---|---:|
| Rows / occurrences | 4,055 |
| Unique literal texts (whole project) | 3,194 |
| Unique (file, literal) pairs | 3,611 |
| Unique suggested keys | 3,053 |
| Unique (file, key) pairs | 3,540 |

**Interpretation.** Only ~861 occurrences are repeats of a literal used elsewhere (notably
`"Reps"`, `"Weight"`, `"kg"`, `"Back"`, `"None"`, `"Not logged"`, `"Try again"`, `"Close"` and
status strings such as `"Status: API key saved"`). Reuse is therefore limited: a single global
`strings.xml` key can only be shared for a minority of cases. Roughly 250 rows are concatenation
fragments and 278 are interpolations, so the number of *messages* is smaller than the number of
rows — a single user-visible sentence may occupy 2–4 CSV rows. Plan extraction around whole
messages, not around rows.

---

## 3. Proposed resource-key and file convention

Existing resources already use two conventions: `strings.xml` uses `widget_*` prefixed keys,
and the in-flight `strings_about.xml` uses an `about_*` prefix. Extend that pattern.

**Key grammar:** `<area>_<screen-or-feature>_<element>_<qualifier>`

* lowercase snake_case, ASCII only, max ~48 characters (matches `suggested_key` width);
* `<area>` ∈ `common`, `home`, `workout`, `routine`, `plan`, `progress`, `profile`, `settings`,
  `onboarding`, `aicoach`, `widget`, `notification`, `export`, `backup`, `dialog`, ` validation`;
* `<element>` describes the UI role: `title`, `subtitle`, `label`, `button`, `hint`, `message`,
  `content_desc`, `unit`, `error`, `empty`, `success`, `help`;
* qualifiers: `_short`, `_long`, `_plural`, `_template`, `_a11y`.

Examples:

| source | proposed key |
|---|---|
| `text = "Unfinished workout"` | `common_unfinished_workout_title` |
| `contentDescription = "Add exercise to this workout"` | `workout_add_exercise_content_desc` |
| `"Best: ${data.streak.best} workout days"` | `widget_streak_best_template` |
| `label = "Setup needed"` | `settings_ai_setup_needed_label` |
| `IllegalStateException("The downloaded file is empty.")` | `validation_update_file_empty_message` |

**File layout (split by feature, mirroring the existing `strings_about.xml`):**

```
res/values/strings.xml              app name + existing widget_* keys (unchanged)
res/values/strings_common.xml       shared buttons, units, generic errors, weekdays
res/values/strings_home.xml
res/values/strings_workout.xml      active workout, rest timer, snackbar templates
res/values/strings_routine.xml      routine editor, plan, predefined routines
res/values/strings_progress.xml
res/values/strings_profile.xml
res/values/strings_settings.xml
res/values/strings_onboarding.xml
res/values/strings_aicoach.xml
res/values/strings_dialogs.xml      dialogs, sheets, permission explanations
res/values/strings_backup.xml
res/values/strings_export.xml       export headers and labels
res/values/strings_widget.xml
res/values/strings_notification.xml
res/values/strings_validation.xml   form and runtime validation messages
```

Translation directories (`values-<locale>/`) should contain only overrides; do not duplicate
keys that are identical across languages. Format templates must use positional `%1$s`, `%2$d`
arguments — never concatenate translated fragments.

---

## 4. Ambiguous and borderline decisions

These were **flagged, not silently excluded**. All 1,052 `borderline` rows carry a note explaining
the decision.

1. **AI prompts and protocol text (79 rows).** `data/ai/AiTools.kt`, `AiCompatibilityProtocol.kt`,
   `AiService.kt`, `GeminiProtocol.kt` contain long English instructions sent to the model. They
   are not displayed verbatim, so they are *not* ordinary UI strings — but they directly shape
   AI behaviour and may appear in error/approval surfaces. Decision: flag as borderline; a
   product decision is needed on whether prompts should be localized (e.g. to keep AI output in
   the athlete's language).
2. **AI user-facing error messages in `data/ai/` and `data/model/`.** Strings such as
   `"The AI provider timed out. …"`, `"No endpoint is configured."`,
   `"The AI answer could not be read as a routine."` are thrown as `AiException` and later shown
   in the Coach UI. They are genuinely user-facing but live outside `ui/`, which is why they are
   borderline rather than `message`. Promote them to `strings_aicoach.xml` / `strings_validation.xml`.
3. **Data-model display labels (370 rows).** `Weekday.kt`, `MusclePart.kt`, `EffortScale.kt`,
   `ExerciseFields.kt`, `PlanTemplates.kt`, `PredefinedRoutines.kt`, `AndroidWidget.kt` hold
   names, units (`"kg"`, `"reps"`, `"Hold (s)"`) and descriptions. Some entries are **search
   aliases** (`"pec"`, `"bench"`, `"flye"`) used for matching rather than display — these must not
   be translated as display text, or search will break in other languages. They are flagged for
   a per-value decision.
4. **Export headers (48 rows).** `ExportController.kt` / `XlsxWriter.kt` / `PdfWriter.kt` literals
   become user-visible PDF/XLSX column headings. They are user-facing but need a separate
   translation pass because exported documents are consumed outside the app.
5. **Date/number format patterns.** `SimpleDateFormat("MMM d, yyyy")`, `"EEE d MMM"`, `"%.1f"`
   etc. are deliberately **excluded** from the CSV. They are not translatable literals; i18n must
   use `DateTimeFormatter`/`formatDateTime` with the device locale instead. Listed here because
   they are a common source of untranslated dates and a frequent false negative in audits.
6. **Status-string comparisons.** e.g. `statusText == "Status: API key saved"` and
   `statusText.contains("ready")`. The literal doubles as a comparison token and as display copy.
   The display side is captured; a keyed comparison should replace the string comparison during
   extraction to avoid breaking logic when translated.
7. **Concatenation fragments (250 rows).** Multi-line English sentences are stored as separate
   literals joined with `+`. Each fragment is a row; do not extract them independently. Rebuild
   each sentence as a single formatted resource. `SettingsScreen.kt` lines 674–676 and `AboutDialog`
   release-note copy are typical examples.
8. **Notification and widget strings.** Three widget name/description strings plus several
   widget labels already live in `strings.xml`; the remaining hardcoded widget literals
   (`"workout days"`, `"streak broken"`, `"Best: … workout days"`) are in `WorkoutWidgetUpdater.kt`
   and must be added to `strings_widget.xml`.
9. **Already-localized files.** `AboutDialog.kt` and `AppVersionFooter.kt` were mid-conversion
   during the audit; their rows may be stale. Re-run the scan after sibling agents finish.

---

## 5. Top 10 highest-risk files / screens

Ranked by volume, string complexity and user impact.

1. **`ui/viewmodel/MainViewModel.kt` (446)** — mixes AI prompts, exercise-generation errors,
   display labels and validation in one 5,105-line file. Highest chance of conflating an AI
   instruction with a user message.
2. **`ui/screens/SettingsScreen.kt` (412)** — dense settings/help copy, long concatenated
   sentences, `when`-branch status strings, permission/privacy explanations. Seven languages
   will expose every hard-coded English sentence and plural gap.
3. **`data/ai/AiTools.kt` (161)** — tool descriptions are English-only protocol text; a decision
   is required before any extraction, and naive translation would change tool-call semantics.
4. **`data/backup/BackupValidator.kt` (151)** — backup/restore failure messages; precise,
   safety-critical wording surfaced in panels and dialogs.
5. **`ui/screens/PlanScreen.kt` (124)** — plan editor labels, schedule states and empty states;
   many strings are conditional on weekday and routine state.
6. **`ui/screens/AiCoachScreen.kt` (101)** — chat error states, approval banners and empty
   states; text arrives from both the UI layer and `data/ai` exceptions.
7. **`data/model/ExerciseSchema.kt` (99)** — field labels/units mixed with search aliases;
   translation of the wrong subset breaks exercise search and logging.
8. **`data/export/ExportController.kt` (91)** — exported-document headings; users see these
   outside the app, and column widths depend on string length.
9. **`ui/screens/CreateRoutineScreen.kt` (91)** — validation messages and editor copy;
   templates embed numbers and exercise names.
10. **`ui/screens/ProgressScreen.kt` (86)** — analytics labels plus `SimpleDateFormat` patterns;
    high risk of untranslated dates and of `text = "SELECT EXERCISE"`-style all-caps labels that
    need locale-aware casing.

Honorable mentions: `ui/screens/ActiveWorkoutInterface.kt` (snackbar interpolation
`"${exercise.name} removed from this workout"` + `"Undo"`), `ui/screens/OnboardingScreen.kt`
(first-run copy), `widget/WorkoutWidgetUpdater.kt` (RemoteViews text), `util/RestTimerReceiver.kt`
(notification title/body/channel name).

---

## 6. Recommended extraction order

Work in this order; each step is independently verifiable and avoids the cross-cutting mistakes
above.

1. **Freeze and re-scan.** Wait for sibling agents to finish in-flight localizations, then
   re-run the enumeration. Reconcile the CSV against the final tree (line numbers will have moved).
2. **Shared vocabulary first (`strings_common.xml`, `strings_validation.xml`).** Buttons, units,
   weekdays, yes/no/OK/cancel, generic errors and the update/install error messages proven to
   surface in dialogs. Small, high-reuse set; establishes key naming for everything else.
3. **Screens in user-journey order:** `strings_onboarding.xml` → `strings_home.xml` →
   `strings_workout.xml` → `strings_routine.xml` → `strings_progress.xml` → `strings_profile.xml`.
   Do not start with Settings or the viewmodels.
4. **Dialogs, sheets and accessibility (`strings_dialogs.xml`).** Dialog titles/bodies,
   permission explanations, bottom sheets, and all 130 `contentDescription` rows together —
   accessibility strings are easy to forget once visual text is extracted.
5. **Settings and AI Coach (`strings_settings.xml`, `strings_aicoach.xml`).** Resolve the AI
   prompt question first; then extract long help/privacy copy and AI error messages as whole
   formatted strings.
6. **System surfaces (`strings_notification.xml`, `strings_widget.xml`).** Notification
   channel name/description/title/body and the three hardcoded widget literals. Verify on a
   device that RemoteViews lengths still fit.
7. **Data-layer labels (`strings_backup.xml`, `strings_export.xml`).** Decide per value whether
   each `data/model` literal is a display label or a search alias; extract only display labels.
8. **Templates and concatenations last.** Rebuild each multi-fragment sentence as one resource
   with positional `%1$s` / `%2$s` arguments, and replace string comparisons with typed state.
   This is the only phase that requires touching control flow.
9. **Locale pass.** Replace `SimpleDateFormat` with locale-aware formatters; verify plural rules
   for all seven languages; check key coverage per locale and run a pseudo-locale (pseudolocale)
   build to catch overflow and any leftover English literals.
10. **Final audit.** Re-run the scanner; target zero unclassified `borderline` rows and zero
    hardcoded display literals outside `res/values/`. Archive this audit next to the results.
