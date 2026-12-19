# UI resource-key catalog plan

**Status:** plan only. The full catalog is **not** built here; the UI audit report and
`docs/i18n/audit/ui-strings.csv` are its input.
**Scope:** turn the UI audit's occurrence list into a deduplicated, frozen key catalog that seven
locale files can mirror key-for-key. No Kotlin, XML or resource file is modified by this plan.

---

## 1. Input inventory (measured from the CSV on disk)

| Kind | Occurrences | Unique expressions | Treatment |
|---|---:|---:|---|
| `text` | 1,780 | 1,427 | Primary translatable set; `Text()` / `text =` literals |
| `borderline` | 1,052 | 859 | **Triage required** — identifiers vs user-visible text (§4) |
| `template` | 528 | 471 | Convert `${...}` to positional Android tokens (§5) |
| `display_data` | 310 | 257 | Navigation screen label/description pairs (§4.1) |
| `content_description` | 130 | 106 | Translatable accessibility strings; separate keys |
| `subtitle` | 76 | 75 | Translatable |
| `title` | 56 | 56 | Translatable |
| `label` | 54 | 47 | Translatable |
| `message` | 27 | 25 | Translatable; preserve punctuation |
| `array` | 20 | 17 | Candidate `<string-array>`; decide per list |
| `notification` | 11 | 4 | Translatable; channel immutability risk |
| `widget` | 9 | 9 | Translatable; 9sp / 1-line clipping risk |
| `hint` | 2 | 2 | Translatable |
| **Total** | **4,055** | **3,194** | — |

Additional measurements: 3,053 distinct `suggested_key` values, **481** of which are reused by more
than one expression (most reused: `reps` ×44, `cancel` ×38, `bodyweight` ×24, `close` ×18,
`kg` ×13). 342 unique expressions contain `${` or `%` and need token conversion. 2,771 of the
3,194 unique expressions occur only once. Strings span 129 source files; the heaviest are
`ui/viewmodel/MainViewModel.kt` (446), `ui/screens/SettingsScreen.kt` (412),
`data/ai/AiTools.kt` (161) and `data/backup/BackupValidator.kt` (151).

> **Discrepancy to resolve before the catalog build.** The mission/task statement cites
> **4,261** occurrences and **3,297** unique source expressions. The CSV on disk parses to
> **4,055 / 3,194** (verified with Python's `csv` module: 4,056 physical lines including the header,
> 4,055 data rows, no embedded newlines, no BOM, CRLF endings). Use the file as the source of truth
> and record the delta in `INTERNATIONALIZATION_PROGRESS.md`. Do not silently renumber or pad the
> audit to match the brief.

The catalog should end up **materially smaller than 3,194 keys** — a planning range of roughly
1,200–1,800 keys is realistic once semantic duplicates and shared `common_*` expressions are
merged. The exact number is a measured deliverable of the catalog build, not a target to hit.

---

## 2. Canonical key scheme

### 2.1 Grammar

```
<feature>_<screen-or-scope>_<semantic-role>[_<qualifier>]
```

- Lowercase ASCII letters, digits and `_` only. No leading/trailing/double `_`, no hyphens, no dots.
- `<feature>` is a stable domain prefix from this closed list:
  `common`, `nav`, `home`, `workout`, `exercise`, `plan`, `progress`, `profile`, `settings`,
  `ai`, `widget`, `notify`, `backup`, `export`, `auth`, `update`, `about`, `onboarding`.
- `<screen-or-scope>` is the screen or subsystem, e.g. `log_workout`, `settings_ai`, `widget_weekly`.
  Use `common` as the scope for expressions reused across three or more features.
- `<semantic-role>` is one of a closed list: `title`, `subtitle`, `label`, `hint`, `message`,
  `button`, `content_desc`, `section`, `error`, `status`, `item`, `option`, `template`, `plural`,
  `attribution`.
- `<qualifier>` is optional and only for disambiguation: `_short`, `_long`, `_badge`, `_option1`,
  `_aria`, `_1` … `_n` for array items.

### 2.2 Examples

| Audit expression | File / kind | Proposed key | Role |
|---|---|---|---|
| `Cancel` | MainActivity.kt, `text` | `common_cancel` | button |
| `AI Coach` | MainActivity.kt, `display_data` | `nav_ai_coach_label` | label |
| `Android Widgets` | MainActivity.kt, `text` | `settings_home_widgets_title` | title |
| `Today: %1$s` | strings.xml, formatted | `widget_weekly_today_workout` | template |
| `A workout was in progress when the app closed.` | MainActivity.kt, `text` | `home_unfinished_workout_message` | message |
| `${pendingDraft.title}: ${pendingDraft.sets.size} sets … Continue?` | MainActivity.kt, `template` | `home_unfinished_draft_summary_template` | template |
| `Workout Rest Timer` | RestTimerReceiver.kt, `notification` | `notify_rest_channel_name` | label |
| `Reps` | ExerciseFields.kt, `text` | `exercise_field_reps_label` | label |
| `Back` | content description | `common_back_content_desc` | content_desc |
| `IronPulse` | brand | `app_name`, `translatable="false"` | brand — excluded |

### 2.3 Collision resolution

The 481 colliding suggested keys are resolved by **namespacing by feature + role**, never by
appending a random suffix. Example: the 44 occurrences of `reps` split into
`exercise_field_reps_label`, `exercise_field_reps_short`, `workout_set_reps_header`,
`routine_reps_option`, and so on, depending on the actual screen and role. A key is only shared
when both the English expression **and** the semantic role are identical; `Save` as a button and
`Save` as a status label get different keys.

---

## 3. Dedupe strategy

Apply in this order; each step records before/after counts in the catalog build report.

1. **Normalise for comparison only** — trim surrounding whitespace, unwrap the CSV's outer
   quotes, collapse internal whitespace to one space, and case-fold. Never mutate the stored source
   expression; the original stays in the catalog for the reviewer.
2. **Group by normalised expression**, then split groups where the semantic role differs
   (`title` vs `button` vs `content_desc`) or where the surrounding screen changes the meaning
   (`Back` navigation vs `Back` muscle body part vs `Back` equipment context).
3. **Separate placeholders** — expressions that differ only by variable names but have the same
   slot structure and word order are candidates for one key with positional tokens; expressions
   with different wording stay separate. See §5.
4. **Merge true duplicates** — identical expression + role across screens becomes one `common_*`
   or domain key. Require at least three distinct features before using `common_*`; two features
   get the domain prefix of the primary screen.
5. **Do not merge near-duplicates by fuzzy similarity.** `"Start"` and `"Start training"` are
   different strings. `"Continue"` and `"Continue?"` differ by punctuation and must stay separate.
6. **Canonical-variant grouping** — join expressions that differ only in case because of Android
   all-caps styling (`WEIGHT` / `Weight`) into one normal-case key; translation supplies the words,
   typography supplies the casing.
7. **Assign the key** from §2.1, then validate: no duplicate keys, no key reused for two different
   normalised expressions, no expression split across two keys without a recorded role difference.

Catalog artifact (built later): `docs/i18n/translations/ui-catalog/keys.json` with one entry per key:

```json
{
  "key": "common_cancel",
  "source_expression": "\"Cancel\"",
  "normalised_expression": "cancel",
  "role": "button",
  "kind": "text",
  "feature": "common",
  "placeholders": [],
  "translatable": true,
  "occurrences": ["MainActivity.kt:612", "SettingsScreen.kt:88"],
  "decision": "merged",
  "notes": "Same role in 38 occurrences"
}
```

`keys.json` is hashed; that hash is recorded as `catalog_sha256` in every `ui/<locale>.json`.

---

## 4. Borderline and display_data handling

### 4.1 `display_data` (310 rows)

These are mostly the `Screen(route, label, description, icon, …)` navigation objects in
`MainActivity.kt`. Rules:

- The **route** (`"log_workout"`, `"home"`, …) is a stable identifier and is never translated.
- The **label/description** is user-visible in the navigation drawer and is translated with a
  `nav_<route>_label` key.
- Keys are derived from the route, not from the English label, so a label rename cannot orphan the
  key.
- Where a row is a display-looking literal in a non-UI source file (e.g. a data class `name`
  rendered in a chip), classify it as `text` or `label` before assigning the key; do not inherit
  `display_data` just because the audit labelled it so.

### 4.2 `borderline` (1,052 rows) — triage matrix

Every borderline row gets one of four decisions, recorded in
`docs/i18n/translations/ui-catalog/decisions.csv` with `file`, `line`, `expression`, `decision`,
`reason`, `reviewer`:

| Decision | Criteria | Examples | Resource effect |
|---|---|---|---|
| `translate` | Rendered to a user or read by accessibility/TTS | UI headings, status text, dialog bodies | Key in all 8 trees |
| `stable` | Used as a map key, DB/enum value, JSON field name, intent extra, testTag, route, analytics label or protocol token | `"reps"`, `"STANDARD_WEIGHT"`, `"settings_category_*"`, `compat_${n}` | No key; document as non-localizable |
| `code_only` | Log/error message, assertion text or compiler-visible constant never shown in UI | backup validator messages, debug logs | No key; document with file/line evidence |
| `needs_review` | Ambiguous; engineer must confirm at the call site | string constants passed through several layers | Blocked until resolved; never default to `translate` |

Default rule: **when in doubt, mark `needs_review`, not `translate`.** Translating an identifier is
worse than leaving an untranslated log message. The AI-coach audit (`03-ai-coach.md`) is the
authority for prompt/provider-facing text that must stay in a fixed language; such rows are
`code_only` or `stable` even if they look like prose.

### 4.3 Other special kinds

- `content_description` (130): translate into `*_content_desc` keys; do not merge with the visible
  label even when the English words are the same.
- `notification` (11): four unique expressions; translate the title/body but plan for Android's
  immutable notification-channel name/description — a locale switch needs a locale-specific
  channel id or an explicitly accepted stale channel name.
- `widget` (9): translate, then verify 9sp single-line truncation and the one-character weekday
  initial (`day.label.take(1)`), which must be fixed in code for CJK.
- `array` (20): build `<string-array>` only where the UI iterates a fixed option list; otherwise
  split into individual keys. Never ship an array whose items are locale-dependent in count unless
  the code reads the array length dynamically.
- `error` / `message` rows: preserve trailing periods and question marks; the validator checks
  punctuation parity.

---

## 5. `${...}` / `%` template conversion

The audit found 342 unique expressions with `${` or `%`. Conversion table:

| Source pattern | Android token | Rule |
|---|---|---|
| `${pendingDraft.title}` | `%1$s` | Number slots left-to-right in the final English sentence |
| `${pendingDraft.sets.size}` | `%2$d` | Whole numbers use `d`, not `s` |
| `${n}` / `${count}` | `%1$d` | Count tokens are positional and appear in `<plurals>` when count-dependent |
| `${unit.suffix}` | `%1$s` | Unit token comes from user preferences; never hard-code `kg`/`lb` |
| `${requestTimeoutMillis / 1000}` | `%1$d` | Compute in code, pass the final number |
| `${tool.name}: ${tool.description}\n` | `%1$s: %2$s\n` | Keep `\n` literal; translator may reorder around it |
| literal `%` in prose | `%%` | Escaped; validator distinguishes from a token |

For each converted template, `keys.json` records `placeholders` as an ordered list
(`["%1$s", "%2$d"]`) plus the original Kotlin expressions in `notes`. Translation may reorder the
tokens but must keep the list identical as a multiset. A template that becomes count-dependent is
promoted to a `<plurals>` key with the `other` category present in every locale.

---

## 6. Build sequence and freeze gate

1. Re-read `ui-strings.csv` (4,055 rows) and the five audit reports, especially `01-ui-strings.md`
   when available.
2. Apply §3 normalisation and grouping; produce a before/after count table.
3. Triage all `borderline` and `display_data` rows (§4); resolve every `needs_review`.
4. Assign keys (§2), resolve the 481 collisions, and write `keys.json` + `decisions.csv`.
5. Run the catalog validation: unique keys, every occurrence mapped exactly once, no `${` left in
   `source_expression` without a `placeholders` mapping, no `stable` key in a locale file.
6. **Freeze** `keys.json` and publish its SHA-256. From that point, key renames require orchestrator
   approval and invalidate all seven `ui/<locale>.json` files (late renames are the mission's
   stated blocker for phase 4).

---

## 7. Acceptance criteria for the catalog

- Every one of the 4,055 CSV rows is accounted for exactly once: translated key, stable/code-only
  with reason, or `needs_review` resolved before freeze.
- Key grammar (§2.1) holds for 100% of keys; zero collisions; zero orphaned keys.
- Every placeholder-bearing key has a `placeholders` array and a Kotlin→Android mapping note.
- All `borderline` rows have a decision and a reason; no silent inclusion.
- The catalog hash is recorded in `INTERNATIONALIZATION_PROGRESS.md` by a delegated worker.

---

## 8. Risks

1. **Brief/file count mismatch** (§1) — must be recorded, not papered over.
2. **Over-dedupe** — merging expressions that look identical but differ in role produces a key that
   cannot be translated naturally in German or Japanese. Role-aware grouping prevents this.
3. **Under-dedupe** — keeping 3,000 near-duplicate keys multiplies review work and invites
   terminology drift; use `common_*` aggressively for true duplicates.
4. **Identifier mistranslation** — `reps`, `kg`, enum values, routes and testTags must stay stable.
5. **Template drift** — a `${...}` expression converted without a recorded slot map can be
   reordered wrongly by a translator and produce a wrong number in the UI.
6. **Late key renames** — invalidate every locale file; enforce the freeze gate.
7. **English-only assertions** — AndroidForge/CI text checks break under non-English locales; fix
   by pinning `en-US` or using testTags before locale smoke tests.
