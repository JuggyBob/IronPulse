# IronPulse translation production pipeline

**Status:** pipeline design + source artifacts only. **No content has been translated.**
**Owner (delegated):** translation-pipeline architect (`opencode-go/hy4-flash-free#high`).
**Governance:** internal repository only; no app source, XML, assets or build files are modified by
this work; nothing is pushed to `origin`; no signing material or secrets are accessed.
**Created:** 2026-11-29.

This directory is the contract between the orchestrator, the seven glossary agents, the seven
translation agents and the engineers who will later wire translations into Android resources and
Room. Everything under `docs/i18n/translations/` is a **source or specification artifact**; it is
not application code.

---

## 0. Directory map

| Path | Role | Translated? |
|---|---|---|
| `README.md` | This document — schemas, conventions, quality bar, mapping | No (English spec) |
| `glossary-terms.json` | Canonical English termbase, 327 terms in 12 sections | **No** — seven glossary agents translate it |
| `exercise-batches/batch-01.json` … `batch-10.json` | Locale-independent source data for all 1,334 exercises | No — source data |
| `exercise-batches/manifest.json` | Counts, character totals and SHA-256 of each batch | No |
| `ui-catalog-plan.md` | How the UI audit rows become a deduplicated resource-key catalog | No (plan) |
| `validation-plan.md` | Concrete validation rules and scripts | No (plan) |
| `tools/generate_exercise_batches.py` | Deterministic regeneration of batches + manifest | No (tooling) |
| `tools/generate_glossary.py` | Deterministic regeneration of the English termbase | No (tooling) |
| `exercises/<locale>/batch-NN.json` | **Future** per-locale exercise translations | Yes — produced later |
| `ui/<locale>.json` | **Future** per-locale UI translations | Yes — produced later |

Future paths are deliberately outside the source-batch directory so a source file can never be
overwritten by a translation.

---

## 1. Source facts (measured, not estimated)

- `docs/i18n/audit/exercises.csv`: **1,334** data rows, UTF-8, no BOM, LF line endings, header
  `exercise_id, source_file, name, description, instructions, equipment, primary_muscles,
  secondary_muscles, category, difficulty, notes`.
- `instructions` is one paragraph per row; **16** rows have empty instructions, **16** have empty
  `secondary_muscles`. Length 0–865 characters, average 456.3, total **608,727**.
- `description` and `difficulty` are empty for every built-in row (those fields do not exist in the
  asset) and are therefore omitted from the batches rather than carried as empty noise.
- 16 supplemental weighted exercises (`5202`–`5217`) have an **empty gif path** in the source CSV;
  the key is present but the value is `""`. This is a source fact, not a batching error.
- `notes` encodes the four stable metadata values `bodyPart`, `type`, `fields`, `gif`; it is parsed
  into the `notes` object described below. `type` is renamed to `exerciseType` in the batch.
- Closed vocabularies: 37 equipment values, 7 categories, 10 body parts, 4 exercise types, 6 field
  ids, 26 canonical target labels, 41 dataset target aliases, 40 raw secondary-muscle strings.
- `docs/i18n/audit/ui-strings.csv`: see `ui-catalog-plan.md` for the measured row counts and the
  discrepancy against the mission brief's figures.

---

## 2. JSON schemas

All files are UTF-8, no BOM, LF line endings, `indent = 2`, a final newline, and `ensure_ascii=false`
(no `\uXXXX` escaping for non-ASCII translations). Keys are lower camelCase inside a record; file
metadata uses snake_case. Schema identifiers are versioned; a breaking change requires a new
version (`/v2`) and a new manifest, never an in-place silent edit.

### 2.1 Exercise source batch (`ironpulse.exercise-source-batch/v1`)

One file per batch. Locale-independent: the **same** file is the source for all seven locales.

```json
{
  "schema": "ironpulse.exercise-source-batch/v1",
  "batch_id": "batch-01",
  "source_file": "docs/i18n/audit/exercises.csv",
  "record_count": 132,
  "records": [
    {
      "id": "0001",
      "name": "3/4 Sit-Up",
      "category": "Core",
      "equipment": "Bodyweight",
      "target": "abs",
      "secondaryMuscles": ["Hip flexors", "Lower back"],
      "instructions": "Lie flat on your back ...",
      "notes": {
        "bodyPart": "waist",
        "exerciseType": "PURE_BODYWEIGHT",
        "fields": ["reps"],
        "gif": "videos/0001-2gPfomN.gif"
      }
    }
  ]
}
```

| Field | Type | Required | Meaning / constraint |
|---|---|---|---|
| `schema` | string | yes | Fixed `ironpulse.exercise-source-batch/v1` |
| `batch_id` | string | yes | `batch-NN`, matches filename stem |
| `source_file` | string | yes | Provenance path, not an app asset path |
| `record_count` | integer | yes | Must equal `len(records)` |
| `records[].id` | string | yes | 4-digit dataset id, unique across all batches, stable join key (`sourceId`) |
| `records[].name` | string | yes | Display name **and** de facto English identity key; never rewritten in the DB |
| `records[].category` | string | yes | One of the 7 IronPulse categories |
| `records[].equipment` | string | yes | One of the 37 dataset values |
| `records[].target` | string | yes | Raw dataset primary muscle; may be an alias (`abs`, `lats`, …) |
| `records[].secondaryMuscles` | array of string | yes | 0–6 raw values, order preserved |
| `records[].instructions` | string | yes | One paragraph; may be `""` |
| `records[].notes.bodyPart` | string | yes | Dataset body-part key (lower case); machine key, **not translated** |
| `records[].notes.exerciseType` | string | yes | Stable enum key, **not translated** |
| `records[].notes.fields` | array of string | yes | 1–3 stable field ids, order preserved, **not translated** |
| `records[].notes.gif` | string | yes | `videos/<id>-<token>.gif`, byte-identical, **not translated**; empty for the 16 supplemental weighted exercises (`5202`–`5217`) that have no animation |

The `notes` object exists so a translation worker has the full context (body map, which inputs are
logged, which animation is shown) without opening the app source. None of its values are
translatable strings; their **labels** come from UI resources.

### 2.2 Exercise translation file (`ironpulse.exercise-translations/v1`)

Produced later, one file per locale **per batch**:
`docs/i18n/translations/exercises/<locale>/batch-NN.json`.

```json
{
  "schema": "ironpulse.exercise-translations/v1",
  "locale": "de",
  "batch_id": "batch-01",
  "source_file": "docs/i18n/translations/exercise-batches/batch-01.json",
  "source_sha256": "e178eca5...",
  "translation_version": 1,
  "record_count": 132,
  "records": [
    {
      "id": "0001",
      "name": "...",
      "category": "...",
      "equipment": "...",
      "target": "...",
      "secondaryMuscles": ["...", "..."],
      "instructions": "...",
      "untranslated": []
    }
  ]
}
```

Rules:

- `records[].id` must be present for **every** source id in the batch, in any order; set equality is
  checked, not positional equality.
- A translated field may be omitted, `null` or `""` **only** if its name is listed in that record's
  `untranslated` array. `untranslated` is the explicit declaration of an intentional English
  fallback; it must never be used to hide an unfinished batch.
- `secondaryMuscles` must have the same length and order as the source array; an element may be
  omitted only via the `untranslated` entry `"secondaryMuscles"`, in which case the whole array
  falls back to English.
- `notes`, `id`, enum keys and gif paths never appear as translated values in this file.
- `source_sha256` binds a translation to an immutable source batch. If a source batch changes, its
  hash changes and every locale translation must be regenerated or explicitly re-reviewed.

### 2.3 UI translation file (`ironpulse.ui-translations/v1`)

Produced later from the catalog defined in `ui-catalog-plan.md`:
`docs/i18n/translations/ui/<locale>.json`.

```json
{
  "schema": "ironpulse.ui-translations/v1",
  "locale": "ja",
  "catalog_sha256": "...",
  "strings": {
    "common_cancel": { "value": "キャンセル", "status": "reviewed" },
    "widget_weekly_today_workout": { "value": "今日: %1$s", "status": "reviewed" }
  },
  "plurals": {
    "widget_streak_days": {
      "one": "...",
      "other": "..."
    }
  },
  "arrays": {
    "settings_weight_unit_options": ["Kilograms (kg)", "Pounds (lb)"]
  }
}
```

`status` is one of `draft`, `reviewed`, `approved`. A batch is not shippable until every entry is
`approved`. `translatable: false` brand keys are absent from locale files by design (see §7).

### 2.4 Glossary (`ironpulse.glossary/v1`)

`glossary-terms.json` contains 327 English terms in 12 sections: equipment (37), body parts (10),
categories (7), exercise types (4), muscle groups/targets (26), target aliases (41), secondary
muscle values (40), field labels (6), weekdays/months (19), units (14), common workout/UI verbs and
nouns (80), ambiguous fitness terms (43). Every term carries `term`, `context`, `constraints` and
optional metadata (`raw_key`, `maps_to`, `abbreviation`, `id`, `short_label`, `kind`).

Only `term` is translated. Metadata, keys and constraints stay in English. A locale glossary mirrors
the same `schema`, `version`, `section_count`, `term_count`, section ids and term order.

---

## 3. Naming and batching conventions

### 3.1 Locale identifiers

| Language | Directory in this repo | Android resource dir | BCP-47 tag |
|---|---|---|---|
| English (source/default) | — (source files are English) | `values/` | `en` |
| German | `de` | `values-de/` | `de` |
| French | `fr` | `values-fr/` | `fr` |
| Italian | `it` | `values-it/` | `it` |
| Simplified Chinese | `zh-CN` | `values-zh-rCN/` | `zh-CN` |
| Japanese | `ja` | `values-ja/` | `ja` |
| Brazilian Portuguese | `pt-BR` | `values-pt-rBR/` | `pt-BR` |
| Spanish | `es` | `values-es/` | `es` |

Use these exact spellings. Do not invent `values-zh/` or `values-pt/` fallbacks without explicit
justification recorded in `INTERNATIONALIZATION_PROGRESS.md`.

### 3.2 Batch generation

Regenerate with:

```bat
python docs/i18n/translations/tools/generate_exercise_batches.py
```

Algorithm (deterministic; documented so the output is reproducible and auditable):

1. Parse the CSV with Python's `csv` module (`encoding="utf-8"`, `newline=""`).
2. Build one record per row with the fields in §2.1; split `secondaryMuscles` on `; ` and `fields`
   on `,`; rename notes `type` → `exerciseType`.
3. Sort all records by `(-len(instructions), id ascending)` — longest-processing-time-first.
4. Place each record into the bin with the smallest current **instruction-character** total;
   ties break on fewer records, then lower bin index. `BATCH_COUNT = 10`.
5. Sort records inside each bin by `id` ascending; sort bins by their minimum `id`; name them
   `batch-01.json` … `batch-10.json`.
6. Serialize with `ensure_ascii=False, indent=2`, LF, trailing newline. SHA-256 is computed over
   the exact bytes written and recorded in `manifest.json`.

Result (character totals are over **all translatable source fields**; `characters` = `name` +
`category` + `equipment` + `target` + `secondaryMuscles` (joined with `"; "`) + `instructions`):

| File | Records | Characters | Instruction chars | Bytes | SHA-256 |
|---|---:|---:|---:|---:|---|
| `batch-01.json` | 132 | 69,593 | 60,932 | 123,427 | `e178eca59d0ab618225c81e36ee1e7249799e920d5447d2dcbffe77212654066` |
| `batch-02.json` | 132 | 69,497 | 60,912 | 123,539 | `a50b8b63a2954f40781d6709cb468e80208282704980875ea715543394e8eb83` |
| `batch-03.json` | 132 | 69,256 | 60,918 | 123,108 | `ae44a454298ad1c84f7211f1025c1af98d4f40515f9ee4c9c301b43d992e3138` |
| `batch-04.json` | 132 | 69,500 | 60,893 | 123,037 | `6be7a8e096660b7e7ad9eca168a2db26b72aebc5e0b445f6f9ce3626a8455d4b` |
| `batch-05.json` | 132 | 69,504 | 60,943 | 123,358 | `f7365b4de61df2eb5fe9e081755b7794e0523425525691efbaba3c61c579ad27` |
| `batch-06.json` | 132 | 69,361 | 60,886 | 123,062 | `2e7563ff93c3933a209f3d296fcbc9909f5fd5b1f53c8a236dfa3623d618b400` |
| `batch-07.json` | 132 | 69,341 | 60,951 | 123,056 | `90906c82512b226de72038952998c676f9de61317b5e1c5a3cbeb259fbcc0b1a` |
| `batch-08.json` | 139 | 69,605 | 60,683 | 125,718 | `40799cd99f793baf6d9032b49b85ff8a6fc02defcee12a26f964cbe723fadc5d` |
| `batch-09.json` | 132 | 69,372 | 60,926 | 123,117 | `b741b9848feab5f5427e3aea71872c7cf79b7838bbbb44ce4d8089a4eb70c3fc` |
| `batch-10.json` | 139 | 69,423 | 60,683 | 125,737 | `1d2c61e6309d03d83aa4882f2c3ab484e712eb98e06f4a714f5b91e5ce7e658c` |
| **Total** | **1,334** | **694,452** | **608,727** | — | — |

Balance check: every batch has 132–139 records (requirement: roughly 120–170) and the
instruction-character spread is under 0.45% between the largest and smallest batch. The two
139-record batches compensate with slightly shorter instructions; no batch is disproportionately
large by either measure. Source CSV SHA-256:
`04101b1bd1fc8459d85ecbd89e253b9a3babda1a54853f081ce94feb41930767`.

### 3.3 UI resource-key scheme (summary)

Full proposal in `ui-catalog-plan.md`. Pattern:

```
<feature>_<screen-or-scope>_<semantic-role>[_<qualifier>]
```

Examples: `settings_ai_api_key_setup_label`, `home_greeting_title`, `workout_rest_finished_title`,
`widget_weekly_today_workout`, `common_cancel`, `nav_exercises_label`. Keys are lower snake_case,
ASCII only, no digits-only segments, no punctuation except underscores. Reuse a `common_*` key only
when the English expression and the semantic role are identical.

---

## 4. Placeholder and format-token rules

### 4.1 Android UI strings

- Use **positional** tokens only: `%1$s`, `%2$d`, `%1$.1f`. Bare `%s` / `%d` are rejected by the
  validator and must be converted during catalog creation.
- A translator may **reorder** tokens to match target word order, but must not rename, add, drop or
  change the type of any token. `%1$s` stays `%1$s` even if it moves to the end of the sentence.
- A literal percent sign is `%%`. An apostrophe in an Android string must be escaped (`\'`), and
  XML metacharacters `<`, `>`, `&` must be escaped; use CDATA only as a last resort.
- Kotlin string templates (`${pendingDraft.title}`, `${n}`, `${unit.suffix}`) are **not** Android
  tokens. The catalog converts them to positional tokens and records the mapping. Never ship a
  literal `${...}` in an Android resource — Android treats `$` as an ordinary character and the
  placeholder would remain visible to the user.
- `\n` in a source expression is a literal newline request: keep it as `\n` in the Android string,
  not a physical line break inside `<string>`. Emoji are meaningful content: preserve the exact
  code point (e.g. `📳` in the rest-timer notification), and only move it if the locale's word order
  requires it. Never replace an emoji with a textual description.
- All-caps source styling (`YOUR WEEK`, `WEIGHT`, `HEIGHT`, `WORKOUT STREAK`) is a presentation
  decision, not translatable content: translate the words in normal case and let typography handle
  casing. `.uppercase()` initials (`day.label.take(1)`) are unsafe for CJK and must be redesigned
  in code, not compensated for in translation.

### 4.2 Plurals

- Count-dependent strings (`Best: N workout days`, `workout days`, `streak broken`) become
  `<plurals>` resources with the category set Android requires for that locale.
- Required categories: `de`, `en`, `es`, `fr`, `it`, `pt-BR` → `one` + `other` (add `many` only if a
  locale audit requires it); `ja`, `zh-CN` → `other` only. Every plural defines `other`; missing
  categories fall back to `other` and must be recorded in the locale file's `notes`, not left blank.
- A plural item may contain one positional token (`%d` or `%1$d`) for the count; do not hard-code
  the number in the words.

### 4.3 Exercise translations

- Exercise source text contains **no** placeholders and no `\n`: each `instructions` value is a
  single paragraph. Do not introduce line breaks; the app splits sentences at runtime.
- Preserve numerics and symbols exactly as meaning-bearing tokens: `45°`, `45-degree`, `1RM`,
  `90-degree`, `3/4`, `+`, `-`, `30-second`. Translate the surrounding words, not the token.
- Preserve abbreviations that the runtime sentence splitter protects (`e.g.`, `i.e.`, `etc.`,
  `vs.`, `approx.`, `No.`). Introducing a local abbreviation with a trailing period can split a
  translated sentence incorrectly; flag such cases for the engineering agent instead of working
  around them in text.
- `name` has no token, but the `name` field is also an identity key. Never add locale suffixes,
  parenthesised translations or translations of brand/proper tokens to it.
- `equipment`, `target`, `secondaryMuscles` entries must use the **same term** as the glossary for
  that locale. One source value → one locale term, always. Aliases such as `abs` and canonical
  `Abdominals` both resolve to the glossary's canonical equivalent.

---

## 5. Quality bar and review process

Every translation passes four gates:

1. **Translator (per locale, per batch).** Uses `glossary-terms.json` (translated to that locale by
   the glossary agent) as the binding termbase. Produces the file at the path in §2.2/§2.3. No
   machine-only output is accepted without a human pass.
2. **Automated gate.** `tools/validate_translations.py` (see `validation-plan.md`) checks schema,
   key parity, placeholders, glossary consistency, completeness, encoding and accidental English
   fallback. The gate must exit zero before review starts.
3. **Bilingual reviewer (four-eyes).** A second person reads the translation against the source and
   the glossary. Reviewer sets `status` to `approved`. Reviewer may reject on terminology drift,
   wrong register (anatomical vs conversational), unnatural word order, clipped widget lengths,
   or emoji/placeholder damage.
4. **Engineering smoke check.** Locale switch on a debug build; exercise detail sheet, logging
   screen, settings and widgets inspected; Roborazzi/locale tests pinned. Screenshots are evidence,
   not replacements for the bilingual review.

Acceptance criteria for a translation file:

- 100% of source ids/keys present; zero extras.
- Every non-empty source field has a non-empty translation, or an explicit `untranslated` entry
  with a documented reason (fallback is a deliberate decision, never a default).
- All placeholders match the source exactly as a multiset; plural categories complete.
- No source expression survives verbatim unless it is an approved non-translatable token
  (`IronPulse`, `Gemini`, `AI`, `API`, `URL`, `BMI`, `1RM`, `kg`, `lb`, `km`, `mi`, `reps`, `sets`
  where the locale uses the loanword, emoji, numerals, symbols). Repeated English must be
  explained in the review notes.
- Glossary terms used consistently: one locale equivalent per English term, no per-screen synonyms.
- UTF-8, no BOM, LF, valid JSON, correct schema version, correct `source_sha256` / `catalog_sha256`.
- Natural, concise UI text; buttons fit the existing 9sp single-line widget and compact chip layouts.

Review evidence is recorded in `INTERNATIONALIZATION_PROGRESS.md` by a delegated worker: locale,
files reviewed, validator command + exit code, reviewer name/agent, timestamp, and any waivers.

---

## 6. Completeness and fallback rules

1. **English is canonical.** The `exercises` table keeps its English `name`, `category`,
   `bodyPart`, `target`, `secondaryMuscles`, `equipment`, `exerciseType`, `supportedFields`,
   `sourceId` and `mediaPath`. Nothing in this pipeline rewrites them.
2. **File-level fallback:** if a locale file is missing entirely, the English source is used. This
   is a temporary state during production, not a shippable one.
3. **Field-level fallback:** if a translated field is absent/empty/waived, the resolver returns the
   corresponding English field. Fallback is per field, never per record, so a partially translated
   exercise still shows translated instructions with an English equipment label if needed.
4. **No fallback chains through another locale.** A missing `pt-BR` value never borrows from
   `es` or `pt`; it falls back to English only.
5. **Plural fallback:** missing category → `other`; never to English for a category the locale does
   not use, and never an empty plural item.
6. **Identity fields never fall back by translation:** `sourceId`, `exerciseType`, `fields`, gif path
   and body-part keys are stable in every locale.
7. **User-authored and history text is not retro-translated.** `logged_sets.exerciseName`,
   `saved_routines.exercisesJson`, custom/AI exercises and old notifications keep the language in
   which they were written.
8. **Ship gate:** all eight resource trees complete (English default + seven locales), no missing
   or orphaned keys, and no waived exercise fields without an explicit entry in the progress log.

---

## 7. Mapping to Android resources and to `exercise_translations`

### 7.1 UI translations → Android resources

| Artifact in this pipeline | Android destination | Notes |
|---|---|---|
| `strings.<key>.value` | `<string name="<key>">…</string>` in `app/src/main/res/values-<qualifier>/strings.xml` | Same key set in all 8 trees |
| `plurals.<key>.<category>` | `<plurals name="<key>"><item quantity="…">…</item></plurals>` | Category set per locale (§4.2) |
| `arrays.<key>[]` | `<string-array name="<key>">` | Only where the UI audit confirms an array is the right shape |
| Non-translatable brand keys | `values/strings.xml` only, with `translatable="false"` | e.g. `app_name`; absent from locale trees by design and exempt from parity checks |
| `${...}` source template | positional `%1$s` / `%2$d` in the resource | Conversion table recorded in `ui-catalog-plan.md` |
| `content_description` rows | `<string>` used from `contentDescription` | Translate; never merge with visible text keys |

No new resource directory is created by this pipeline; that is a later delegated implementation
step in phase 3/4 of the mission. This directory only specifies the content.

### 7.2 Exercise translations → `exercise_translations`

Recommended schema from audit `02-exercise-db.md` (hybrid b+c). This pipeline produces the seed
source; the DB work is a separate delegated task.

| Batch field | Translation file field | `exercise_translations` column | Fallback |
|---|---|---|---|
| `id` | `id` | `source_id` (TEXT, part of composite PK with `locale`) | none — required |
| — | `locale` | `locale` (TEXT, e.g. `de`, `zh-CN`) | none — required |
| `name` | `name` | `name` | `exercises.name` |
| `category` | `category` | `category` | `exercises.category` |
| `equipment` | `equipment` | `equipment` | `exercises.equipment` |
| `target` | `target` | `target` | `exercises.target` |
| `secondaryMuscles` | `secondaryMuscles` | `secondary_muscles` (JSON array text) | `exercises.secondaryMuscles` |
| `instructions` | `instructions` | `instructions` | `exercises.instructions` |
| — (no built-in source) | optional | `description` (nullable) | `exercises.description` |
| — | `translation_version` | import/version key, distinct from `DATASET_VERSION` | n/a |
| `notes.bodyPart` | **not translated** | stays in `exercises.bodyPart` | n/a |
| `notes.exerciseType` | **not translated** | stays in `exercises.exerciseType` | n/a |
| `notes.fields` | **not translated** | stays in `exercises.supportedFields` | n/a |
| `notes.gif` | **not translated** | stays in `exercises.mediaPath` | n/a |

Import rules:

- Composite primary key `(source_id, locale)` — one translated row per exercise per locale.
- Key on `sourceId`, **never** on the auto-generated `Exercise.id` (not portable across installs).
- Import is gated by a translation version key independent of `DATASET_VERSION`, so an English asset
  reseed cannot erase translated display text.
- A single resolver (e.g. `ExerciseDisplay(exercise, locale)`) is the only code path that knows
  about locale; it applies field-level fallback and exposes a canonical English `name` for
  `RoutineParser`, `ExerciseSearch`, `libraryNames()` and predefined-template adoption.
- `ExerciseV1` backup identity fields stay unchanged; any translation section added must be
  optional with defaults so old backups still import, and translations are re-seeded after restore.
- Runtime cost: only the active locale's rows are loaded (~1,334 short strings), not seven full
  asset copies.

---

## 8. Handoff sequence (no translation work in this document)

1. Orchestrator assigns the seven glossary agents `glossary-terms.json` (one locale each).
2. Glossary agents return translated glossaries; validator checks parity and term counts.
3. Orchestrator freezes the UI key catalog using `ui-catalog-plan.md` and the UI audit report.
4. UI translation agents produce `ui/<locale>.json` against the frozen catalog hash.
5. Exercise translation agents take one or more batches each and produce
   `exercises/<locale>/batch-NN.json` against the recorded `source_sha256`.
6. Validator (§5 gate 2) runs on every file; bilingual review (gate 3) follows.
7. A separate delegated implementation task creates resource trees and the Room table from the
   approved files, then runs `assembleDebug` / `testDebugUnitTest` / `lintDebug`.

---

## 9. Known risks and open issues

1. **UI audit row-count mismatch.** The mission brief and task statement cite 4,261 UI occurrences
   and 3,297 unique source expressions, but the CSV on disk parses to **4,055** rows and **3,194**
   unique source expressions (3,053 suggested keys, 481 colliding keys). Use the measured file as
   the source of truth and record the discrepancy in the progress log before the catalog is built.
2. **`name` is both display text and a foreign key.** Never write a translated name into
   `exercises.name`; use the translation table and resolver.
3. **Sentence splitting and search are English-specific.** `ExerciseInstructions.steps()` and
   `ExerciseSearch.rank()` need non-Latin punctuation/diacritic handling, or translated instructions
   render as one long line and translated names become hard to find.
4. **Plurals and widget clipping.** Count strings built in code and 9sp single-line widgets need
   resource conversion and locale-aware layout verification.
5. **AndroidForge/CI text assertions** are English-only; they must be pinned to `en-US` or switched
   to `testTag`/resource-id matching before locale smoke tests run.
6. **Glossary drift.** Without enforced one-term-per-source-value, seven agents can choose seven
   different equivalents for the same equipment or muscle term. The validator checks this.
7. **Source hash invalidation.** Editing a source batch after translations start invalidates every
   `source_sha256`; batch content is frozen once translation begins.
8. **Fallback abuse.** `untranslated` and English loanwords are the main routes for accidental
   English fallback; both require explicit review evidence.

---

## 10. Verification commands

```bat
python docs/i18n/translations/tools/generate_exercise_batches.py
python docs/i18n/translations/tools/generate_glossary.py
python docs/i18n/translations/tools/validate_translations.py --source-only
```

Regeneration is idempotent: rerunning the first two commands must reproduce the recorded SHA-256
values exactly. Any difference means the source CSV or the generator changed and the translation
handoff must be paused.
