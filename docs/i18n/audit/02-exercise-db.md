# Audit 02 — Built-in exercise database and exercise models

**Status:** read-only audit. No source, asset, schema or resource file was modified.
**Scope:** built-in exercise catalog, `Exercise` family of models, seeder, DAO/database, backup
serialization, UI display paths. Companion data dump: `docs/i18n/audit/exercises.csv`.

## 1. Executive summary

| Item | Finding |
| --- | --- |
| Built-in exercise count | **1,334 records** in `app/src/main/assets/exercises.json`; **1,333 rows** can be seeded because one pair of names collides after normalization (the later record is dropped by the seeder). |
| Stable identifier | Dataset `id` = 4-digit string (`"0001"`…`"5202"`), stored as `Exercise.sourceId`; DB `Exercise.id` = auto-generated `Long` primary key. All 1,334 ids are unique and numeric. |
| Storage model | **Bundled JSON asset → seeder → single Room `exercises` table**. No localized columns, no translation table, no Android string resources for exercise content. All UI text for exercises is hardcoded Kotlin literals. |
| Translatable fields per exercise | 8 direct text fields (name, category, bodyPart, equipment, target, secondaryMuscles, instructions, legacy description) + 4 key/enum fields with runtime-generated display labels (exerciseType, fields, gifUrl attribution, muscle chips). |
| Non-translatable stable keys | `sourceId`, `Exercise.id`, `name` (unique index + matching key), `exerciseType`, `supportedFields`, `bodyPart`/`target` canonical vocabularies, `mediaPath`, backup `ExerciseV1` field names. |
| Highest risk | `name` is **both** the display string and a de facto foreign key: it is stored as a snapshot in `logged_sets.exerciseName`, in `saved_routines.exercisesJson`, in AI/routine name matching and in the seeder's upsert key. Translating `name` in place breaks history joins, template adoption and reseeds. |
| Recommendation | **Hybrid (b + c): a translation table keyed by `sourceId` + locale, seeded from bundled per-locale asset maps; English stays canonical in `exercises`; English fallback at read time. Do not add translated columns to `exercises` and do not translate stable keys.** |

## 2. Where built-in exercises live

### 2.1 Primary source — bundled JSON asset

`app/src/main/assets/exercises.json` (1,162,791 bytes, 1,334 objects). It is described in
`DatasetSeeder.kt:15-16` as a trimmed export of `hasaneyldrm/exercises-dataset`, English
instructions only, with IronPulse category names. Every record has exactly the same 11 keys:

```json
{
  "id": "0001",
  "name": "3/4 Sit-Up",
  "category": "Core",
  "bodyPart": "waist",
  "equipment": "Bodyweight",
  "target": "abs",
  "secondaryMuscles": ["Hip flexors", "Lower back"],
  "instructions": "Lie flat on your back ...",
  "gifUrl": "videos/0001-2gPfomN.gif",
  "exerciseType": "PURE_BODYWEIGHT",
  "fields": ["reps"]
}
```

Key facts:

- **11 keys per record, all present on all 1,334 records** (no optional/null keys).
- Counts by category: Arms 328, Legs 286, Back 209, Core 171, Chest 165, Shoulders 146,
  Calisthenics 29.
- Counts by `exerciseType`: STANDARD_WEIGHT 949, PURE_BODYWEIGHT 216, ADDED_WEIGHT 138,
  CARDIO 31.
- `instructions`: 16 empty, min 0 / max 865 / avg 456 characters. Instructions are **one
  paragraph**, not a steps array; steps are derived at runtime (§5).
- `secondaryMuscles`: 16 empty, max 6 entries, avg 1.93.
- There are **no `difficulty`, `tips`, `notes`, `technique` or `safety` fields** anywhere in the
  asset or the entity. These requested columns are therefore empty in the CSV.
- All ids are 4-digit numeric strings and unique; no duplicate ids.
- One normalized-name collision: `id=0841 "Weighted Pull-Up"` (asset index 1302) and
  `id=5202 "Weighted Pull-up"` (index 1303). The seeder keeps the first (`0841`), drops the
  second, so a fresh library has **1,333 rows** (test `DatasetSeederTest` asserts exactly one
  survives).
- 37 distinct `equipment` values, 24 distinct raw `target` values, 41 distinct raw
  `secondaryMuscles` values, 10 distinct `bodyPart` values, 7 categories, 6 `fields` ids.

### 2.2 Seeder

`app/src/main/java/com/example/data/seed/DatasetSeeder.kt`:

- `DatasetExercise` DTO (lines 18-59) maps the asset record to a Room `Exercise`.
- `parseAsset()` (173-206) reads `exercises.json`, canonicalizes `bodyPart` and `target` through
  `ExerciseSchema`, resolves `fields` ids through `ExerciseField.fromId`, and serializes
  `secondaryMuscles` as a JSON array string.
- `DATASET_VERSION = 5` (line 96) gates reseeding via `SharedPreferences`; `seed()` on app open,
  `seedFresh()` on fresh DB / restore / "revert catalog".
- `apply()` (129-168) matches existing rows **by normalized name first, then by `sourceId`**,
  updates non-custom rows in place (row `id` never changes), never overwrites custom/AI rows or
  rows flagged in `LibraryEditTracker`, and drops later duplicate names via a `claimed` set.
- `libraryNames()` (118-124) returns the normalized asset names and is used by `MainViewModel` to
  decide whether an exercise was AI-registered.

### 2.3 Room entity and database

`data/model/Entities.kt:81-216` — `Exercise`, table `exercises`, unique index on `name`, 17 columns:

| Column | Type | Role |
| --- | --- | --- |
| `id` | Long PK autoGenerate | DB identity; referenced by `logged_sets.exerciseId` |
| `name` | String (unique index) | Display **and** matching key |
| `category` | String | Muscle-group chip |
| `bodyPart` | String | Body-map key (canonical Title Case) |
| `target` | String | Primary muscle label |
| `secondaryMuscles` | String | JSON array of muscle labels |
| `exerciseType` | String | Enum key, drives badge/logging |
| `instructions` | String | Coaching paragraph (English) |
| `description` | String | Legacy free text for pre-dataset / user-created rows |
| `equipment` | String | Display label |
| `mediaPath` | String | Dataset GIF path (`videos/...gif`) |
| `customMediaUri`, `customMediaIsVideo` | String / Boolean | User-attached media, never on built-ins |
| `sourceId` | String | Dataset record id (`"0001"`) |
| `isCustom`, `isAiGenerated` | Boolean | Ownership |
| `supportedFields` | String | Comma-separated `ExerciseField` ids |

`data/db/AppDatabase.kt` — database version **20**. Migration `6→7` (lines 168-212) rebuilt the
`exercises` table to add `bodyPart`, `target`, `secondaryMuscles`, `instructions`, `mediaPath`,
`sourceId`, `isCustom`, explicitly preserving every row `id` so logged sets stay linked.
Migration `18→19` added `supportedFields`. No migration has introduced localization columns.

`data/dao/Daos.kt`:

- `getAllExercises(): Flow<List<Exercise>>` ordered by `name`; queries also filter by `category`
  and by `name LIKE`.
- `getExerciseBySourceId(sourceId)` (85-86) and `getExerciseByName(name)` (89).
- `applyDatasetPlan()` (317-336) inserts/updates in one transaction.
- `updateDatasetExercise()` (284-307) rewrites name, category, bodyPart, target,
  secondaryMuscles, exerciseType, instructions, equipment, mediaPath, sourceId, supportedFields
  — **everything textual except `description`** — and never touches `id` or ownership flags.

### 2.4 Other Kotlin-held exercise text

These are not "built-in exercise records", but they are built-in exercise-related display data and
must be considered by any 7-language rollout:

- `data/model/ExerciseSchema.kt` — `DATASET_BODY_PARTS`, `BODY_PART_OPTIONS` (10 labels),
  `TARGET_MUSCLES` (25 labels), `TARGET_ALIASES` (~42 English synonyms), `MUSCLE_GROUP_CHIPS`.
- `data/model/MuscleCategory.kt` — 7 chip labels (`Chest`, `Back`, `Legs`, `Shoulders`, `Arms`,
  `Core`, `Calisthenics`).
- `data/model/MusclePart.kt` — 10 body-map `label`s plus English `searchTerms`;
  `MusclePartResolver` infers regions from category → name → equipment → description using
  those English terms.
- `data/model/ExerciseFields.kt` — 6 `ExerciseField` ids with `label`, `plainLabel`,
  `shortLabel` English strings; `ExerciseFieldCatalog.defaultsForType`.
- `data/model/ExerciseType` (in `Entities.kt`) — 4 enum keys with badges rendered as
  "Added Wt / Cali", "Bodyweight", "Cardio", "Standard Wt" in `LogWorkoutScreen` and
  "Added weight", "Bodyweight", "Cardio", "Standard weight" in `ExerciseInfoDialogs`.
- `data/model/ExerciseInstructions.kt` — English-only sentence-boundary/abbreviation rules.
- `data/model/PredefinedRoutines.kt` — three templates whose `name`, `tagline`, `description`,
  `suitedTo`, `goal` and per-day `entries` are English strings; each entry embeds an exercise
  name such as `"Barbell Bench Press (4 x 8)"`, matched against the catalog at adoption time.
- `res/values/strings.xml` — only widget strings; **no exercise text is in Android resources**.
  All exercise UI strings are hardcoded Kotlin literals in
  `ui/screens/LogWorkoutScreen.kt`, `ui/components/ExerciseInfoDialogs.kt`,
  `ui/components/ExerciseEditorDialog.kt`, `ui/components/ExerciseFieldSelector.kt`,
  `ui/components/CustomExerciseComponents.kt`, `ui/components/PredefinedRoutinesSheet.kt`, etc.

## 3. User-facing textual fields per exercise

| Field | Source | Displayed where | Translatable? |
| --- | --- | --- | --- |
| `name` | asset | Card title, detail header, search, history snapshots, routine entries, AI prompts | Yes — but see §6 |
| `category` | asset (IronPulse value) | Filter chips, card/detail subtitle, detail tag | Yes (value is also a filter key) |
| `bodyPart` | asset → canonicalized | Body-map selection, editor dropdown, AI prompts | Yes (value is a machine key for the map) |
| `equipment` | asset | Card/detail subtitle (`equipment • category`), detail tag, editor | Yes |
| `target` | asset → canonicalized | "TARGETS" tag, editor dropdown | Yes (canonical vocabulary) |
| `secondaryMuscles` | asset → canonicalized | "TARGETS" tags, body map via resolver | Yes (canonical vocabulary) |
| `instructions` | asset | Detail sheet split into bullets; card 2-line preview; PDF/XLSX export | Yes |
| `description` | DB only (legacy) | Fallback guidance when `instructions` blank; editor free text | Yes (user-authored text) |
| `exerciseType` | asset enum | Badge/tag label; decides which inputs are shown | Key stable; label translatable |
| `fields` → `ExerciseField` | asset ids | "FIELDS YOU LOG" tags, card `Fields: Sets ...`, column headers | Ids stable; labels translatable |
| `gifUrl` / `mediaPath` | asset | Streamed animation + "© Gym visual" attribution | Path stable; attribution translatable |
| Derived steps | runtime from `instructions` | Bulleted step list | Translated via instructions |

Absent fields (explicitly confirmed): difficulty, tips, technique notes, safety notes, separate
steps array, per-exercise notes.

## 4. Non-translatable identifiers / relationships

1. **`sourceId`** — 4-digit dataset id. Stable across installs, reseeds and backups; the only
   durable join key back to the asset. `getExerciseBySourceId()` queries it; seeder matches on it.
2. **`Exercise.id` (Long)** — DB primary key. Preserved by migration 6→7 and by reseeds.
   `logged_sets.exerciseId`, routine items (`exerciseId`), `editedLibraryExerciseIds` and
   backup ids all point at it. It is **not** stable across installs/restore (auto-generated), so
   translations must not be keyed by it alone.
3. **`name`** — unique index and the seeder's primary match key; also denormalized as
   `logged_sets.exerciseName`, `GeminiSummary.exerciseName`, `RoutineExerciseItem.exerciseName`,
   `saved_routines.exercisesJson` (`id`/`name`). `RoutineParser.findMatchingExercise()` matches
   English plain/alphanumeric/stem tokens and `MODIFIER_WORDS` (English: "band", "dumbbell",
   "incline", "smith", …). `ExerciseSearch.rank()` also scores `name`, `category` and `equipment`.
4. **`exerciseType` / `supportedFields`** — enum keys; changing them changes which inputs appear
   and how history values are read (`ExerciseFieldValues`).
5. **Canonical `bodyPart` / `target` vocabularies** — `ExerciseSchema.canonical*` is applied at
   seed time and at display time; `MusclePartResolver` maps English terms to body-map regions.
   Localizing stored values detaches rows from dropdowns and the body map.
6. **`mediaPath`** — `videos/<id>-<token>.gif`, turned into a GitHub raw URL by `ExerciseMedia`;
   must remain byte-identical.
7. **Backup schema `ExerciseV1`** (`data/backup/BackupSchema.kt:216-233`) serializes id, name,
   category, bodyPart, target, secondaryMuscles, exerciseType, instructions, description,
   equipment, mediaPath, sourceId, isCustom, isAiGenerated, supportedFields. `BackupMapper`
   round-trips all of them; `UserDataBackupManager` filters exported exercises to custom/AI/
   edited-library rows only, then calls `DatasetSeeder.seedFresh()` after import. Field names and
   types are a compatibility contract with older backups.
8. **`LibraryEditTracker.editedLibraryExerciseIds`** — ids of library rows the athlete changed;
   stamped into backups and used to exclude those rows from reseeds.
9. **`DATASET_VERSION`** — compiled-in integer that gates reseeds; any schema/asset addition needs
   a bump, which rewrites every non-edited library row from the asset.

## 5. How exercises are displayed / runtime formatting

- **`LogWorkoutScreen.kt:1807-2009` (`ExerciseCard`)**: `exercise.name`; subtitle is a runtime
  concatenation `"${exercise.equipment} • ${exercise.category}"`; type badge from a `when` over
  `exerciseType`; `"Fields: Sets  " + exerciseFields.joinToString { shortLabel(it, unit) }`;
  2-line inline preview of `instructions.ifBlank { description }`; ownership markers.
- **`ExerciseInfoDialogs.kt:280-637` (`ExerciseDetailDialog`)**: header name; the same
  `equipment • category` concatenation; tag row = type label + category + equipment + ownership
  + resolved muscle label; "FIELDS YOU LOG" from `plainLabel`; animation with attribution;
  "INSTRUCTIONS" = `ExerciseInstructions.steps(instructions.ifBlank { description })`, one bullet
  per sentence; "TARGETS" = `(listOf(target) + secondaryMuscles).map(canonicalTarget).distinctBy
  { lowercase }`; read-only body map; "DEFAULT REST" with hardcoded English copy.
- **`ExerciseInstructions.steps()`** splits on `.`/`!`/`?` + whitespace + capital/digit, protects
  abbreviations (`e.g.`, `i.e.`, `etc.`, `vs.`, `approx.`, `No.`), strips author bullets/numbers.
  **Any target language with different sentence punctuation/capitalization must be handled here**,
  or translated instructions will be rendered as one long line.
- **Search** (`ExerciseSearch.rank()`) fuzzy-ranks over `name`, then `category`, `equipment` using
  ASCII bigram similarity; diacritics and non-Latin scripts need a different normalization.
- **History** (`WorkoutHistoryComponents.kt:1184-1458`, `RecentWorkoutFormatter.kt`) groups sets
  by the **stored snapshot** `set.exerciseName`, not by a join to `exercises`. Past workouts keep
  the language in which they were logged; they are not retro-translated.
- **Export** (`ExportController.kt:193-212`) emits `ExerciseInstructions.steps(...)` to PDF/XLSX.
- **AI** (`MainViewModel.kt`) sends English catalog names/instructions in prompts and parses
  English `bodyPart`/`target`/`exerciseType`/`fields` keys back; a localized catalog must keep a
  stable English key alongside any display translation.

## 6. Data / backup compatibility risks

| Risk | Detail |
| --- | --- |
| Reseed overwrite | Bumping `DATASET_VERSION` rewrites `name`, `equipment`, `instructions`, muscles etc. from the English asset for every non-edited library row. Translations stored in those columns would be silently lost unless the row is in `editedLibraryExerciseIds` — which would also freeze it from real dataset fixes. |
| Unique index | A translation of `name` must remain unique after normalization; two locales sharing a row means one `name` value only. Multi-language names cannot coexist in this column. |
| History correctness | `logged_sets.exerciseName` is an immutable snapshot; changing stored names produces mixed-language history and breaks `getExerciseByName`/`findMatchingExercise` links for old sets. `exerciseId` is the reliable link, but it is auto-generated and differs across installs. |
| Routine templates | 38 embedded English exercise names in `PredefinedRoutines` are matched through `RoutineParser`; localized catalog names would make templates report "not in catalog" unless matching is done on `sourceId` or an English canonical name. |
| AI ownership detection | `DatasetSeeder.libraryNames()` compares normalized English names against AI-created names; a localized catalog would misclassify built-ins as AI-generated and make them editable/deletable. |
| Muscle/body-map logic | `canonicalTarget`, `MusclePartResolver.searchTerms`, editor dropdowns and AI prompt vocabularies are all English strings; localizing stored muscle values breaks all four. |
| Backup restore | `ExerciseV1` has no locale field. A backup from a localized build cannot express which locale a translated row was in, and `seedFresh()` after import restores English. Adding fields to `ExerciseV1` must be optional with defaults to keep old backups importable. |
| Asset size / memory | The asset is ~1.16 MB and is parsed in full on first use; the catalog is held as a `Flow<List<Exercise>>` of ~1,333 objects and fuzzy-ranked on every keystroke. Shipping 7 full translated copies (~8 MB raw) and loading them all is expensive. |
| Instruction splitting | A translation into a language without `[A-Z0-9]` sentence starts, or with different abbreviations, breaks step rendering (§5). |
| Search relevance | ASCII bigram similarity and `MODIFIER_WORDS` are English-only; translated names become hard to find and template/AI name matching degrades. |

## 7. Architecture options

| Option | Data integrity | Fallback | Memory / performance | Migration cost | History compatibility |
| --- | --- | --- | --- | --- | --- |
| **(a) Localized columns on `exercises`** (`name_en`, `name_de`, …) | Low: 7× text columns, reseed must know which locale to overwrite; unique index cannot cover all locales | Trivial (column per locale) but fallback logic duplicated across every query/UI | High row width, Room schema/migration per locale, worst for a wide table | High: new migration + `ExerciseV1` change + unique-index redesign | Poor: `name` semantics change; reseed and history snapshots diverge |
| **(b) Translation table keyed by `sourceId` + locale** (`exercise_translations(source_id, locale, field, value)` or one row per locale with translated columns) | High: canonical English row untouched; translations are additive and independently versioned; composite PK enforces one value per field/locale | Clean: query translation, fall back to canonical English column when absent/incomplete | Low: only load the active locale (≈1k short strings); index on `(source_id, locale)`; join once when building the UI model | Moderate: one new Room entity + migration to create it; no change to `Exercise` columns or backup shape | Excellent: `id`, `sourceId`, `name`, `exerciseType` and history snapshots remain byte-identical |
| **(c) Per-locale JSON/asset maps** (e.g. `exercises_de.json` keyed by `sourceId`) | Medium: no DB integrity constraints; drift from the DB is possible; requires a version/checksum discipline | Easy in code, but must be loaded from disk and merged on every cold start | Medium/high: parse another ~1 MB asset per locale; whole-map in memory; no SQL filtering or search | Low code migration, but asset versioning and OTA correctness are the burden | Good if display-only; poor if used to rewrite stored names |
| **(d) Hybrid (b + c)**: ship per-locale asset maps, import them into the translation table on upgrade/locale change | High: DB constraints + versioned, testable source files; English canonical row stays authoritative | Best: English column always present; partial translations fall back field-by-field | Best: asset parsed only when the locale changes; table read is indexed and small at runtime | Moderate: one table migration + import step + `DATASET_VERSION`-style translation version key | Excellent: no stored key or snapshot changes; history/templates/AI keep English identity |

### Recommendation — hybrid (d), implemented as (b) with (c) as the seed source

1. **Keep `exercises` as the canonical English record.** Do not translate `name`, `category`,
   `bodyPart`, `target`, `secondaryMuscles`, `equipment`, `exerciseType`, `supportedFields`,
   `sourceId`, `mediaPath` in the DB.
2. **Add an `exercise_translations` Room entity** with composite primary key
   `(source_id, locale)` and columns for the translated display text (`name`, `category`,
   `equipment`, `target`, `secondary_muscles` as JSON, `instructions`, optional `description`).
   Key on `sourceId`, never on `Exercise.id` (auto-generated, not portable across installs).
3. **Seed translations from bundled per-locale JSON assets** keyed by the same 4-digit `id`,
   imported once per locale/version (mirroring `DatasetSeeder`'s version gate). Missing entries
   simply stay absent and fall back to English.
4. **Expose a single resolver** (e.g. `ExerciseDisplay(exercise, locale)`) used by every UI path,
   export and AI-facing output. It resolves display strings with field-level fallback to English
   and is the only place that knows about locale. Keep a canonical English `name` field for
   `RoutineParser`, `ExerciseSearch` aliases, `libraryNames()` and predefined-template adoption.
5. **Keep `ExerciseV1` backups unchanged** for identity fields; optionally add a nullable
   `translationsLocale` / `exerciseTranslations` section with defaults so old archives still import,
   and re-seed translations after restore just as `seedFresh()` re-seeds the English catalog.
6. **Move UI chrome labels** (badges, section titles, field labels, muscle chips, template copy)
   into Android string resources for the 7 languages, and adapt `ExerciseInstructions.steps()` and
   `ExerciseSearch.normalize()` for non-Latin scripts and locale-specific punctuation.
7. **Bump `DATASET_VERSION` only for the English asset**; give translations their own version key
   so a catalog fix does not erase translated display text.

This keeps every stable identifier and foreign key intact, preserves history and backups, avoids
duplicated wide rows, and confines localization to one additive table plus one resolver.

---

### Deliverables produced

- `docs/i18n/audit/02-exercise-db.md` — this report.
- `docs/i18n/audit/exercises.csv` — all 1,334 exercises. Columns: `exercise_id`, `source_file`,
  `name`, `description`, `instructions`, `equipment`, `primary_muscles`, `secondary_muscles`,
  `category`, `difficulty`, `notes`. `description`/`difficulty` are empty because those fields do
  not exist in the built-in asset; `primary_muscles` is the raw dataset `target`; `notes` carries
  `bodyPart`, `exerciseType`, `fields` and `gifUrl` (the remaining per-exercise metadata). Cells
  contain the raw English asset text, CSV-quoted and UTF-8 encoded; parsed row count verified as
  1,334.
