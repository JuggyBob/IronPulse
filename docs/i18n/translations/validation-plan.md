# Translation validation plan

**Status:** plan + executable checker. No translations exist yet, so only the `--source-only` mode
can run today; the other modes are specified for the files that later agents will produce.
**Tool:** `python docs/i18n/translations/tools/validate_translations.py [options]`
**Exit codes:** `0` = all enabled checks pass (warnings may still be printed), `1` = at least one
error, `2` = bad invocation / unreadable input. `--strict` promotes warnings to errors.

---

## 1. What is validated, and when

| Check | Inputs | Gate | Severity |
|---|---|---|---|
| JSON schema + encoding | every JSON under `docs/i18n/translations/` | every handoff | error |
| Source batch integrity | batches + manifest + `exercises.csv` | now (source freeze) | error |
| Glossary integrity | `glossary-terms.json` | before glossary handoff | error |
| Translated glossary parity | source + 7 locale glossaries | after glossary agents | error |
| UI catalog integrity | `ui-catalog/keys.json` + `decisions.csv` | before UI translation | error |
| UI translation parity | catalog + `ui/<locale>.json` | after UI agents | error |
| Android resource parity | `app/src/main/res/values*/strings.xml` | before build/lint | error |
| Placeholder parity | default + locale values / catalog entries | same as above | error |
| Plural completeness | `<plurals>` in default + locales | same as above | error |
| Exercise field completeness | source batches + `exercises/<locale>/batch-*.json` | after exercise agents | error |
| Accidental English fallback | translations vs source + allowlist | same as above | error (warnings under `--strict` for ambiguous loanwords) |
| Glossary consistency | translated glossary + UI/exercise translations | final review | error |
| Resource count parity | 8 locale trees | final review | error |

The checker is deliberately independent of Gradle: it can run before any resource files are
created, and it runs without Android SDK or signing material. Gradle (`assembleDebug`,
`testDebugUnitTest`, `lintDebug`) remains a separate, later verification step owned by a delegated
implementation worker.

---

## 2. Concrete rules

### 2.1 JSON schema and encoding

Every JSON file must:

- parse with `json.load` using `encoding="utf-8"`;
- have **no UTF-8 BOM**, no CR bytes (LF only), and a final newline;
- contain no U+FFFD replacement character;
- declare one of the five accepted `schema` values (`ironpulse.exercise-source-batch/v1`,
  `ironpulse.exercise-batch-manifest/v1`, `ironpulse.glossary/v1`,
  `ironpulse.exercise-translations/v1`, `ironpulse.ui-translations/v1`);
- contain the required top-level keys for that schema; extra metadata is allowed only as prefixed
  `x_*` keys, and glossary term keys are checked against a closed allowlist.

### 2.2 Source batch integrity

- `batch_id` equals the filename stem; `record_count == len(records)`.
- Every record has exactly the nine keys in `README.md` §2.1 with the stated types.
- All 1,334 ids are unique across batches and their set equals the id set in `exercises.csv`.
- `notes.bodyPart` ∈ the 10 dataset body-part keys, `notes.exerciseType` ∈ the 4 enums,
  every `notes.fields` entry ∈ the 6 field ids, `notes.gif` is either empty (the 16 supplemental
  weighted exercises `5202`–`5217`) or matches `videos/<id>-*.gif`.
- `instructions` contains no literal `\n` or `\r` (one paragraph, as in the asset).
- `secondaryMuscles` has 0–6 entries and no empty strings.
- Recompute from the bytes of each batch: `record_count`, `characters`, `instruction_characters`,
  `file_bytes`, `sha256` — all must equal the manifest entry. Recompute totals too. This catches a
  source edit that forgot to refresh the manifest.

### 2.3 Glossary integrity

- `section_count == len(sections)`, `term_count == sum(len(s["terms"]))`.
- Section ids are unique and in the expected 12-section order.
- Every term has non-empty `term`, `context`, `constraints`; metadata keys are from the allowed set
  (`raw_key`, `maps_to`, `abbreviation`, `id`, `short_label`, `kind`).
- The 37 equipment terms equal the CSV equipment set; the 10 body-part terms + `raw_key` values
  equal the canonical map; the 7 categories, 4 enum keys and 6 field ids match the model vocabularies.

### 2.4 Translated glossary parity

For each of the 7 locale glossaries:

- same `schema`, `version`, `section_count`, `term_count`, section ids and term **order** as source;
- all metadata fields byte-identical to source; only `term` differs;
- no empty `term`; no source English `term` left unchanged unless the term is in the non-translatable
  allowlist (`IronPulse`, `Gemini`, `AI`, `API`, `URL`, `BMI`, `1RM`, `kg`, `lb`, `km`, `mi`, `s`,
  `min`, `%`, `°`, `PR`, `RPE`, `RIR`, `AMRAP`, `EMOM`, `HIIT`, `TUT`, `BPM`);
- one-to-one mapping: each source term maps to exactly one locale term and no two source terms map
  to the same locale term unless the glossary explicitly declares a merge in `x_merged_terms`.

### 2.5 UI catalog integrity

- `keys.json` entries have unique keys matching the grammar
  `^[a-z][a-z0-9_]*$` with no double/leading/trailing underscore;
- no `${` remains in any `source_expression` without a corresponding `placeholders` entry;
- every occurrence is mapped exactly once — cross-check the occurrence list against all 4,055
  rows of `ui-strings.csv` by `(file, line)`;
- no key appears with two different normalised expressions;
- every `stable`/`code_only` decision in `decisions.csv` has a non-empty reason; no
  `needs_review` decision survives the freeze gate.

### 2.6 UI translation parity

For each `ui/<locale>.json`:

- `catalog_sha256` equals the hash of the frozen `keys.json`;
- key sets of `strings`, `plurals` and `arrays` each equal the catalog's translatable key set; no
  missing keys, no extra keys;
- every value is a non-empty string; `status == "approved"` for a shippable file;
- placeholder multiset per string equals the catalog's `placeholders` multiset; bare `%s` / `%d`
  and literal `${` are errors;
- plural category set for the locale is complete: `one`/`other` for de, en, es, fr, it, pt-BR
  (plus `many` only if declared), `other` only for ja, zh-CN; every plural has `other`;
- arrays have the same item count as the default array.

### 2.7 Android resource parity (8 locales)

Parse each `strings.xml` with `xml.etree.ElementTree`:

- expected directories: `values/`, `values-de/`, `values-fr/`, `values-it/`, `values-zh-rCN/`,
  `values-ja/`, `values-pt-rBR/`, `values-es/` — all must exist and parse;
- build the key set from `<string name>`, `<plurals name>` and `<string-array name>` in each;
- default keys marked `translatable="false"` are exempt from locale files; all other default keys
  must be present in every locale; locale files may not contain a key absent from the default;
- placeholder tokens (`%1$s`, `%2$d`, …) compared as multisets between default and each locale;
  `%%` is removed before comparison; a bare `%s`/`%d` or a literal `${` is an error;
- plural categories checked as in §2.6; array item counts equal across locales;
- no value is empty; no value contains U+FFFD; values with a literal newline are flagged (must be
  `\n` in XML).

### 2.8 Exercise translation completeness

For each locale directory and each of the 10 batches:

- file exists, schema correct, `locale` matches the directory, `batch_id` matches the filename,
  `source_sha256` matches `manifest.json`;
- `record_count` matches, the id set equals the source id set (set comparison, not positional);
- for each record, `untranslated` entries are drawn from the six translatable field names;
- `name`, `category`, `equipment`, `target`, `instructions` are non-empty strings unless waived;
  `secondaryMuscles` is a string array whose length equals the source unless waived;
- translated records contain no `notes` object and no new/extra keys;
- every locale has all 10 batches; no batch file in a locale that is not in the manifest.
- `translation_version` is present and identical across a locale's batches.

### 2.9 Accidental English fallback

- A translated value exactly equal to its source expression is an error unless the source is a
  non-translatable token (brand, unit token, acronym, pure number/symbol/emoji, or a term explicitly
  allowlisted in the locale glossary's `x_untranslated_terms`).
- In Android resources, a locale value equal to the default value is treated the same way; the
  checker prints the offending `key = value` pairs so a reviewer can grant a documented waiver.
- Waivers live in `docs/i18n/translations/waivers.json` with `key`, `locale`, `reason`,
  `approved_by`; a waived equality is downgraded to a note. There are no implicit waivers.

### 2.10 Glossary consistency

For the three glossary-driven fields (`category`, `equipment`, `target`, plus each element of
`secondaryMuscles`) and for UI keys whose source expression is a glossary term:

- the translated value must equal that locale glossary's term for the corresponding source term
  (applying `maps_to` for aliases and raw secondary values);
- two different source terms must not map to the same translated term unless `x_merged_terms`
  declares it;
- `notes.bodyPart`, `notes.exerciseType`, `notes.fields`, `notes.gif` must be byte-identical to
  the source batch.

---

## 3. Checker usage

```bat
python docs/i18n/translations/tools/validate_translations.py --source-only
python docs/i18n/translations/tools/validate_translations.py --glossary-translations docs/i18n/translations/glossary
python docs/i18n/translations/tools/validate_translations.py --ui-catalog docs/i18n/translations/ui-catalog/keys.json
python docs/i18n/translations/tools/validate_translations.py --ui-root docs/i18n/translations/ui --catalog docs/i18n/translations/ui-catalog/keys.json
python docs/i18n/translations/tools/validate_translations.py --exercises-root docs/i18n/translations/exercises
python docs/i18n/translations/tools/validate_translations.py --resources-root app/src/main/res --catalog docs/i18n/translations/ui-catalog/keys.json
python docs/i18n/translations/tools/validate_translations.py --source-only --exercises-root docs/i18n/translations/exercises --strict
```

Modes are additive: supply only the inputs that exist. With no options the tool runs
`--source-only` and prints the available modes. All paths are resolved relative to the repository
root, which the tool finds from its own location.

---

## 4. CI integration (delegated later)

Add a workflow step after the catalog is frozen:

```yaml
- name: Translation completeness
  run: python docs/i18n/translations/tools/validate_translations.py --source-only --ui-root docs/i18n/translations/ui --catalog docs/i18n/translations/ui-catalog/keys.json --exercises-root docs/i18n/translations/exercises --resources-root app/src/main/res --glossary-translations docs/i18n/translations/glossary
```

Do **not** rely on Android lint's `MissingTranslation`: it is a warning and this project sets
`warningsAsErrors = false`, so missing translations would silently pass. The checker above is the
blocking gate; Gradle and lint remain secondary.

---

## 5. Failure handling

1. A failing source-only check freezes the handoff: no agent starts translating from a batch whose
   hash does not match the manifest.
2. A failing locale check returns that locale's file to its translation agent with the exact error
   list; the orchestrator does not edit translations.
3. Waivers require an entry in `waivers.json` with a reason and approver, recorded in
   `INTERNATIONALIZATION_PROGRESS.md`. No waiver for missing keys, missing ids or placeholder
   mismatches — those are always errors.
4. After every check passes, run `gradlew.bat assembleDebug`, `gradlew.bat testDebugUnitTest` and
   `gradlew.bat lintDebug` sequentially (never in parallel with another agent's Gradle run), then
   perform locale smoke checks.
