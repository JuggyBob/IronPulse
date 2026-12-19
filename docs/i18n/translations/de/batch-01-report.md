# German exercise translation pilot — batch-01 report

**Date:** 2026-11-29
**Locale:** `de`
**Agent:** delegated German translation agent (`opencode-go/hy4-flash-free#high`, high reasoning)
**Scope:** documentation artifacts only. No app source, asset, XML, Gradle or build file was modified.

## 1. Files produced

| File | Role | Records |
| --- | --- | ---: |
| `docs/i18n/translations/exercises/de/batch-01-a.json` | Canonical German translations, split unit A (`ironpulse.exercise-translations/v1`) | 66 |
| `docs/i18n/translations/exercises/de/batch-01-b.json` | Canonical German translations, split unit B (`ironpulse.exercise-translations/v1`) | 66 |
| `docs/i18n/translations/de/glossary.json` | **Draft** local terminology decisions for this pilot (110 term entries + 10 retained-term groups) | — |
| `docs/i18n/translations/de/batch-01-report.md` | This report | — |

The full 327-term German glossary (`docs/i18n/translations/de/glossary-327.json`) is a separate
deliverable being produced by the glossary workstream. `de/glossary.json` is deliberately kept as a
pilot draft and must be reconciled with `de/glossary-327.json` before ship.

## 2. Source binding

| Split unit | Source file | `source_sha256` |
| --- | --- | --- |
| A | `docs/i18n/translations/exercise-batches/split/batch-01-a.json` | `94feebbd02180532a08842a8cab6cc4699321386b508aed82196300d7ee62b9f` |
| B | `docs/i18n/translations/exercise-batches/split/batch-01-b.json` | `228c5957cb6469f9af15e3986c8b2c95fcad605b9f06f5f88442d8cbb619da42` |

Parent batch: `docs/i18n/translations/exercise-batches/batch-01.json` (132 records,
SHA-256 `e178eca59d0ab618225c81e36ee1e7249799e920d5447d2dcbffe77212654066` per
`exercise-batches/manifest.json`). Split-unit hashes were independently recomputed from the files on
disk and match `split/split-manifest.json`.

Each output file declares `schema`, `locale`, `batch_id`, `source_file`, `source_sha256`,
`translation_version: 1`, `record_count: 66`, `records`, and a per-record `untranslated: []`.
Stable keys, `notes`, enum keys and gif paths are absent from the translated records as required.

## 3. Counts

- Source records: **132** (unit A 66 + unit B 66).
- Translated records: **132** (unit A 66 + unit B 66).
- Distinct translated ids: **132** — every `batch-01` id appears exactly once.
- Records with any empty/untranslated field: **0**.
- `secondaryMuscles` length mismatches against source: **0**.
- Draft glossary terms: **110** (equipment 15, categories 7, target muscles 14, secondary muscles 27,
  instruction verbs/nouns 47) plus **10** retained-English term groups.
  The canonical 327-term glossary is out of scope for this pilot.

## 4. Validation result

Command: `python A:\ToolCache\tmp\opencode\validate_de_batch01.py`

Checks performed and outcome:

| Check | Result |
| --- | --- |
| Both outputs parse as UTF-8 JSON, no BOM, LF endings, trailing newline | PASS |
| `schema` = `ironpulse.exercise-translations/v1`, `locale` = `de`, `translation_version` = 1 | PASS |
| `record_count` = `len(records)` = 66 per file | PASS |
| `source_sha256` matches split file bytes and split manifest | PASS |
| Union of ids equals original `batch-01` id set (132, unique) | PASS |
| Output order matches split source order | PASS |
| All required fields present and non-empty (`name`, `category`, `equipment`, `target`, `secondaryMuscles`, `instructions`) | PASS |
| `untranslated` empty on every record | PASS |
| `secondaryMuscles` array length/order matches source | PASS |
| No accidental verbatim English fallback beyond documented retained terms | PASS |

**Overall: PASS (0 errors).**

The validator flagged 15 fields whose German value equals the English source value. All 15 are
intentional retained fitness terms already recorded in `glossary.json`: `Kettlebell` (equipment and
name), `Calisthenics` (category), `Smith-Maschine`-free retained names `Skin the Cat`,
`Straddle Planche`, `Back Lever`, `Straddle Maltese`, `Squat Jerk`, `Power-Point-Plank`,
`Kettlebell-Bent-Press`, and the `Kettlebell` equipment labels. No unreviewed English fallback exists.

## 5. Glossary decisions (draft)

- **Equipment:** Langhantel, Kurzhantel, EZ-Langhantel, Kabelzug, Körpergewicht, Medizinball,
  Stabilitätsball, Hebelmaschine, Schlittenmaschine, Widerstandsband, Zusatzgewicht, Seil, Rolle.
  Retained: Kettlebell, Smith-Maschine, Calisthenics (category).
- **Categories:** Brust, Rücken, Beine, Schultern, Arme, Rumpf; Calisthenics retained.
  `Core` → `Rumpf` (the loanword `Core` is also used by German lifters; `Rumpf` chosen for natural German).
- **Targets:** Bauchmuskeln, Latissimus, Brustmuskeln, Trizeps, Bizeps, Deltamuskeln, oberer Rücken,
  Quadrizeps, Beinbeuger, Wadenmuskeln, Unterarmmuskeln, Rückenstrecker, Herz-Kreislauf-System,
  Adduktoren. `hamstrings` → `Beinbeuger` (retained loanword `Hamstrings` is also common).
- **Secondary muscles:** Hüftbeuger, unterer Rücken, Rautenmuskeln, Schrägbauchmuskeln,
  hintere Deltamuskeln, Rotatorenmanschette, Knöchel, Füße, Handgelenke, Hände,
  oberer Brustbereich, etc.; one canonical German equivalent per English source value.
- **Instruction register:** Sie-form imperatives; `Oberhandgriff` / `Unterhandgriff` / `Neutralgriff`,
  `Rumpf anspannen`, `Schulterblätter zusammenziehen`, `gewünschte Anzahl an Wiederholungen`,
  `kurz innehalten`, `ausatmen` / `einatmen`. `beugen` is used for the verb *curl* in instructions,
  while `Curl` is retained inside established exercise names. Movement nouns use native German where
  standard: Liegestütz, Kniebeuge, Ausfallschritt, Kreuzheben, Bankdrücken, Negativbank, Schrägbank,
  Überkopfdrücken, Rudern, Latzug, Seitheben, Frontheben; `Fliegen` is used in running text while
  `Reverse Fly` / `Cable Fly` are retained as names.
- **Retained English terms** (documented with rationale in `glossary.json`): Kettlebell,
  Smith-Maschine, EZ-Langhantel, Calisthenics, Plank, Crunch, Sit-up, Curl (in names), Reverse Fly,
  Burpee, Squat Jerk, Back Lever, Straddle Planche, Straddle Maltese, Skin the Cat, Arnold-Press,
  Tate-Press, Bradford-Press, Scott/Preacher-Curl, Skullcrusher, Military Press, Kickback,
  Windmill, Bent Press, Step-up, Crossovers.

## 6. Terms and source records needing review

These do **not** block the pilot; they are flagged for the bilingual reviewer / orchestrator.

1. **Source data typos** (translated by intent, not literally):
   - `0740` name `Sled 45в° Leg Wide Press` contains a Cyrillic `в` instead of `e`. Translated as
     `Schlitten-Beinpresse 45° mit weiter Fußstellung` using the intended `45°`.
   - `2799` `Barbell Sitted Alternate Leg Raise` → `Sitzendes Langhantel-Beinheben, alternierend`
     (`Sitted` treated as `Seated`).
   - `1512` `All Fours Squad Stretch` → `Quadrizeps-Dehnung im Vierfüßlerstand` (`Squad` treated as `Quad`).
2. **Name/instruction inconsistencies in the source:** `0118`, `0209` and `1616` say *reverse grip* in
   the name but describe an overhand/underhand grip in the instructions. The source was followed
   verbatim in both fields; the mismatch is a source defect, not a translation decision.
3. **`3156`** has `equipment: Bodyweight` but the instructions require a dumbbell. Equipment was
   translated as `Körpergewicht` to preserve source parity; flag for data cleanup.
4. **Unusual exercise names** kept or rendered literally and worth a terminology sign-off:
   `0087 Bradford Rocky Press`, `0467 Gorilla Chin`, `3292 Elevator` (`Aufzug`),
   `0332 Iron Cross` (`Eisenkreuz`), `3665 Power Point Plank`.
5. **`target: spine`** (`1314`, `1336`, `1343`, `3231`) was translated as `Rückenstrecker`. The
   canonical vocabulary maps `spine` to `Lower Back`; confirm whether `Rückenstrecker` or
   `unterer Rücken` is the desired German display term for this alias.
6. **Gender markers** `(Male)` in `3231` and `3667` were translated as `(Männer)`.
7. **Loanword decisions** (Kettlebell, Calisthenics, Plank, Crunch, Sit-up, named Press/Curl moves)
   need reconciliation with `de/glossary-327.json` when that file lands, so the pilot draft and the
   canonical glossary do not disagree at ship time.

## 7. Handoff notes

- Translation files are ready for the automated validator in `README.md` §5 gate 2 and for four-eyes
  bilingual review (gate 3). No `status` field exists in the exercise schema; review evidence must be
  recorded in `INTERNATIONALIZATION_PROGRESS.md` by the delegated reviewer.
- The two files are independent split units of `batch-01`; the union covers all 132 ids and no id is
  duplicated. A full-batch file was intentionally not produced because the new split units are the
  validated translation units.
- Nothing was pushed to any remote; no public-release workspace was touched.
