# Exercise translation coverage report

Generated deterministically at `2026-11-29T00:00:00Z` (fixed marker; no wall-clock time).

Source of truth: `app/src/main/assets/exercises.json` — **1334** canonical exercise ids.
The 20 split source units in `docs/i18n/translations/exercise-batches/split/` partition all 1334 ids.

Per-locale assets: `app/src/main/assets/exercise-translations/<locale>.json`.
Only fully translated records from complete batch files are included; no untranslated English records.

| Locale | Translated ids / 1334 | Coverage | Complete batches | Missing batch units | Duplicates | Fields complete | Bad files |
|---|---:|---:|---:|---:|---:|---|---:|
| de | 1334 / 1334 | 100.00% | 20 | 0 | 0 | yes | 0 |
| fr | 1334 / 1334 | 100.00% | 20 | 0 | 0 | yes | 0 |
| it | 1334 / 1334 | 100.00% | 20 | 0 | 0 | yes | 0 |
| zh-CN | 1334 / 1334 | 100.00% | 20 | 0 | 0 | yes | 0 |
| ja | 1334 / 1334 | 100.00% | 20 | 0 | 0 | yes | 0 |
| pt-BR | 1334 / 1334 | 100.00% | 20 | 0 | 0 | yes | 0 |
| es | 1334 / 1334 | 100.00% | 20 | 0 | 0 | yes | 0 |

## Validation

- Every included id exists in `exercises.json`: PASS
- No duplicate ids within or across a locale's batches: PASS
- All required fields (`name`, `category`, `equipment`, `target`, `secondaryMuscles`, `instructions`) non-empty: PASS
- JSON parses as UTF-8 with no BOM: PASS
- Determinism: two independent merge runs on one frozen snapshot — PASS.

## Missing batch units per locale

- **de** (0): none
- **fr** (0): none
- **it** (0): none
- **zh-CN** (0): none
- **ja** (0): none
- **pt-BR** (0): none
- **es** (0): none

## Bad translation files

- None. All currently available batch files passed validation.

## Asset SHA-256

- `app/src/main/assets/exercise-translations/de.json`: `dd3c1bf1e684489dab4bb1dff05cff7087f38ad10a0cf219df371122fa46d6f2`
- `app/src/main/assets/exercise-translations/es.json`: `3e4087cc31f64cd01fc0849e634912f936a894c4a1914301371ad5e2bfe9db1f`
- `app/src/main/assets/exercise-translations/fr.json`: `2bbc14ea7fe59b7505564886423d4414e290d4ee7549e8f8804609c3f149cd1a`
- `app/src/main/assets/exercise-translations/it.json`: `cdccc47e3dfc0d58eacfcbe1539791bc90345e1b7f219654cc501693ff5c67af`
- `app/src/main/assets/exercise-translations/ja.json`: `2bbe67a1f3f110676b19b5a96414afb0cb738495e241ba71ec1fe50452e36a5a`
- `app/src/main/assets/exercise-translations/pt-BR.json`: `878ee55f3901308e039b70f915aac9813bbfec2f4a3f2e653fc0b2e2d279ba91`
- `app/src/main/assets/exercise-translations/zh-CN.json`: `9d719ac364a05dc3662168246b36436008de9b6830ac8f4280f105545b4ca5a9`

## Determinism check

- Result: **PASS** — identical SHA-256 for all 7 locale assets across both runs.
- Frozen source snapshot: 161 files; SHA-256 per file is recorded in `coverage.json` under `source_snapshot`.
