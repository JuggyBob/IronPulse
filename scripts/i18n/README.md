# i18n validation tooling

Reusable, dependency-free Python 3 checks for the IronPulse seven-language mission.
They are **read-only**: they never edit resources, translations, Gradle files or tests.
Use them locally while translating and as CI gates once the data is complete.

All scripts:

* use UTF-8 (UTF-8 BOM is tolerated on JSON inputs);
* emit either human-readable lines or a single JSON document with `--json`;
* exit `0` when there are no errors, `1` when errors exist, `2` on bad invocation;
* accept `--root` to point at another checkout;
* support `--strict`, which promotes warnings to errors (useful as a final CI gate).

JSON shape (common to all three):

```json
{
  "tool": "...",
  "root": "...",
  "ok": true,
  "summary": {"errors": 0, "warnings": 0, "issues": 0},
  "stats": { "...": "..." },
  "issues": [
    {"severity": "error", "code": "MISSING_KEY", "message": "...", "...": "..."}
  ]
}
```

`issues` are sorted deterministically by discovery order; codes are stable and suitable
for CI annotations. Non-ASCII text is escaped in JSON, so output is safe on any console.

---

## 1. `validate_resources.py`

Parses **all** `app/src/main/res/values/strings*.xml` and
`app/src/main/res/values-*/strings*.xml`, including `<string>`, `<plurals>` and
`<string-array>`. Locale directories are mapped with Android region qualifiers:
`values-zh-rCN` -> `zh-CN`, `values-pt-rBR` -> `pt-BR`, etc. Any other `values-*` directory
containing `strings*.xml` is still checked, using its directory name as the locale label.

Checks:

| Code | Meaning |
|---|---|
| `INVALID_XML` | Malformed XML (file skipped afterwards) |
| `DUPLICATE_KEY` | Resource name declared twice, in one file or across files of one locale |
| `MISSING_KEY` / `EXTRA_KEY` | Key-set difference vs English (`translatable="false"` keys excluded) |
| `PLACEHOLDER_MISMATCH` | Format-token counter differs from English (`%1$s`, `%d`, `%1$.2f`, `%%` handled) |
| `PLURAL_MISSING_OTHER`, `PLURAL_MISSING_QUANTITY`, `PLURAL_INVALID_QUANTITY` | Plural quantity-set problems; `ja`/`zh-CN` require only `other`, others require `one`+`other` |
| `EMPTY_VALUE` | Empty/whitespace string, plural item or array item |
| `UNTRANSLATED_IDENTICAL` (warning) | Value identical to English; brand/token allowlist applies |
| `MISSING_LOCALE` (warning) | Expected locale resource tree has no `strings*.xml` yet |

The allowlist accepts a JSON list, a JSON object with `values` / `allow` / `patterns`
(regex strings), or a plain text file (one value per line, `#` comments). Built-in entries
cover brands and tokens (`IronPulse`, `Gemini`, `AI`, `API`, `kg`, `1RM`, ...); values with
no Latin letters are also considered safe.

```bash
python scripts/i18n/validate_resources.py
python scripts/i18n/validate_resources.py --json
python scripts/i18n/validate_resources.py --allow Kettlebell --allow Trapezius
python scripts/i18n/validate_resources.py --allowlist scripts/i18n/allowlist.json --strict
python scripts/i18n/validate_resources.py --res-root app/src/main/res --root .
```

---

## 2. `validate_exercise_translations.py`

Compares the **split** English source units in
`docs/i18n/translations/exercise-batches/split/` with the per-locale outputs in
`docs/i18n/translations/exercises/<locale>/`. It validates at three levels:

1. **Source unit** (`batch-NN-a.json`, `batch-NN-b.json`): schema, `batch_id`,
   `record_count`, SHA-256 from `split-manifest.json`, 66-70 ids per unit, duplicate ids.
2. **Source batch union** (`batch-NN` = `a` + `b`): both units present, no id overlap,
   132-139 ids per union, ten unions / 1,334 unique ids in total.
3. **Locale output**: one translated file per source unit (matched by filename, falling
   back to the document's `batch_id`), exact id-set parity per unit, complete batch-union
   coverage, required document fields (`schema`, `locale`, `batch_id`, `source_sha256`,
   `translation_version`, `record_count`, `records`), required record fields, non-empty
   values, `secondaryMuscles` length parity, no translated `notes`, and well-formed
   `untranslated` lists (only known field names). Unsplit `batch-NN.json` inputs are also
   accepted and treated as one-unit batches.

```bash
python scripts/i18n/validate_exercise_translations.py
python scripts/i18n/validate_exercise_translations.py --locale de --json
python scripts/i18n/validate_exercise_translations.py --locale ja --locale zh-CN --strict
python scripts/i18n/validate_exercise_translations.py --require-all-locales
python scripts/i18n/validate_exercise_translations.py --allow Kettlebell --allow Calisthenics
```

Per-locale `stats` report `units_covered/units_expected`, `batches_covered/batches_expected`
and `ids_covered/ids_expected`, which makes partial translation work easy to track.

---

## 3. `validate_glossaries.py`

Checks the seven `docs/i18n/translations/<locale>/glossary-327.json` files against
`docs/i18n/translations/glossary-terms.json`: 12 sections / 327 terms in the source,
exact section ids, exact `(section, term)` identity-key multiset per file (missing, extra
and duplicate keys), 327 terms per file, non-empty translations, and required term-object
keys (`term`, `translation`). Optional translator metadata (`abbreviation`, `notes`,
`short_label`) is accepted; unknown optional keys produce a warning (use
`--allow-extra-keys` to suppress). Terms repeated in different source sections are
expected and are compared with their multiplicities.

```bash
python scripts/i18n/validate_glossaries.py
python scripts/i18n/validate_glossaries.py --locale de --json
python scripts/i18n/validate_glossaries.py --allow-extra-keys --strict
```

---

## CI integration

Run all three from the repository root and fail the job on any non-zero exit code:

```yaml
- name: Validate i18n data
  shell: bash
  run: |
    python scripts/i18n/validate_resources.py --json > artifacts/i18n-resources.json
    python scripts/i18n/validate_exercise_translations.py --json > artifacts/i18n-exercises.json
    python scripts/i18n/validate_glossaries.py --json > artifacts/i18n-glossaries.json
```

Because the tools exit `1` on errors, the step fails naturally while still uploading the
JSON artifacts for annotation. For a **soft gate** during translation work, capture the
exit code and only publish a warning; switch to the hard gate at the final acceptance
checkpoint:

```yaml
- name: i18n soft gate (in progress)
  continue-on-error: true
  run: python scripts/i18n/validate_exercise_translations.py --json
```

Use `--strict` only once translations are complete: identical-to-English values, duplicate
translation values and missing locale directories are legitimate during the work-in-progress
phase but should be reviewed before release. Pair these checks with the project's
`gradlew.bat assembleDebug` / `gradlew.bat testDebugUnitTest` gates; they validate the data
inputs, not the Kotlin implementation.

### Interpreting the current partial state

The source artifacts (20 split units, 10 batch unions, 1,334 ids; 12 glossary sections,
327 terms) are complete and pass. Locale outputs are still being produced, so the exercise
validator currently reports `MISSING_SPLIT_UNITS` / `MISSING_IDS` / `BATCH_UNION_MISMATCH`
until every locale has all 20 units. Resource locale trees do not exist yet, so the resource
validator reports seven `MISSING_LOCALE` warnings. None of this requires changing the data
to make the tools pass.
