# IronPulse — Internationalization Progress Log

**Canonical location:** `docs/i18n/INTERNATIONALIZATION_PROGRESS.md`
**Root-level mirror:** `INTERNATIONALIZATION_PROGRESS.md` (convenience copy; keep in sync)
**Charter:** `docs/i18n/INTERNATIONALIZATION_MISSION.md`
**Architecture decisions:** `docs/i18n/ARCHITECTURE_DECISIONS.md` (orchestrator decisions, binding on workers)
**Started:** 2026-11-29 — bootstrap / checkpoint phase. Source implementation was performed only by delegated workers and is now complete.

## Governance (read first)

- The main agent is **ORCHESTRATOR ONLY**: it must never write Kotlin/XML/translations and must never fix implementation bugs. It records decisions and status in docs only.
- Every implementation, translation, testing and bug-fix task must be delegated to **opencode-go/hy4-flash-free#high**. No other model, no exceptions.
- Only delegated workers update this file with results; the orchestrator records only what was reported and verified.

---

## Phase status

| # | Phase | Status | Evidence |
|---|---|---|---|
| 1 | Audit | **COMPLETE — 7 of 7 reports** | All paths listed in the audit checklist below |
| 2 | Checkpoint | **COMPLETE** | Pre-implementation tag/branch/ZIP/manifest below; final ZIP in "Final verification" |
| 3 | Resource architecture / extraction | **COMPLETE** | 27+ feature files per locale plus `strings_widget_legacy.xml`; validator 0 errors; 2,096 English strings + 54 plurals across 224 XML files in 8 resource dirs |
| 4 | Translation (7 locales) | **COMPLETE** | de, fr, it, zh-CN, ja, pt-BR, es (default English); UI resources translated and validated; exercise translations 1,334/1,334 IDs in every locale |
| 5 | Exercise DB localization | **COMPLETE** | `merge_exercise_translations.py` → 1,334/1,334 every locale, 0 validation problems, determinism PASS; asset hashes below |
| 6 | Locale / formatting / language selector | **COMPLETE** | All eight languages verified on device; per-app locale `[es]` on API 34; selection survives force-stop; weekday header, category chips and field summary localized |
| 7 | Integration | **COMPLETE** | `:app:assembleDebug` BUILD SUCCESSFUL; all verified screens translated; theme descriptions resource-backed with 4 new keys in 8 locales |
| 8 | Testing / final report | **COMPLETE WITH CAVEATS** | `:app:testDebugUnitTest` 1,031 tests / 0 failed / 1 skipped; lint toolchain crash; Roborazzi goldens, notifications/widgets and live AI not exercised — see "Known limitations" |

## Audit report checklist

- [x] `docs/i18n/audit/01-ui-strings.md` — **complete** (4,055 occurrences / 3,307 catalog entries; collection in `audit/ui-strings.csv`)
- [x] `docs/i18n/audit/02-exercise-db.md` — **complete** (collection in `audit/exercises.csv`)
- [x] `docs/i18n/audit/03-ai-coach.md` — **complete**
- [x] `docs/i18n/audit/04-locale-settings.md` — **complete**
- [x] `docs/i18n/audit/05-resources-build-tests.md` — **complete**
- [x] `docs/i18n/audit/06-device-baseline.md` — **complete** (supporting audit)
- [x] `docs/i18n/audit/07-tests-fixtures.md` — **complete** (supporting audit)

## Ownership / dependency map — completed

One owner per file at a time; no shared-file edits without ownership. Charter sections 6 and 7
hold the original placeholders and dependency graph. All areas below are **COMPLETE**.

| Area | Owner / final status |
|---|---|
| Locale core | Delegated worker (`opencode-go/hy4-flash-free#high`) — COMPLETE; MainActivity, Settings language block, MainViewModel language state, preferences, build and manifest; verified on device |
| Widgets / notifications | Delegated worker — COMPLETE (resource localization; visual verification not performed — see Known limitations) |
| AI UI extraction | Delegated worker — COMPLETE (`strings_ai.xml`) |
| Exercise data layer | Delegated worker — COMPLETE (`ExerciseTranslation` table, DAO, seeder/resolver, migration 20→21) |
| Extraction agents | Delegated workers — COMPLETE (Home, Plan, Routine, Workout, History, Profile/Onboarding, Progress, Common UI, Exercise taxonomy, Data/backup/export) |
| Settings / MainActivity / MainViewModel extraction | COMPLETE |
| UI translation | COMPLETE (7 locales + default English) |
| Exercise translation batches 01–10 | COMPLETE (20/20 split units in every locale) |
| Validation scripts (`scripts/i18n`) | COMPLETE (`validate_resources.py`, `merge_exercise_translations.py`) |

All dependencies in the dependency graph are resolved; no workstream remains blocked.

## Checkpoint record (phase 2)

- Baseline HEAD: `4eef0d16212c17e53e84c7fb90256bb7e26fb94b` (short `4eef0d1`), branch `main`.
- Working tree before bootstrap: clean tracked tree; untracked `.androidforge/`, `.artifacts/`,
  `conformance/`, `docs/screenshots/5.1.0/` (plus the four new i18n documents created by this step).
- Local tag created: `i18n-pre-implementation-20261129` at baseline HEAD — **not pushed**.
- Local branch created: `i18n/checkpoint-pre-implementation` at baseline HEAD — **not pushed**.
- ZIP: `A:\Projects\Archive\Backups\IronPulse\IronPulse-pre-i18n-20261129.zip`
- Manifest: `A:\Projects\Archive\Backups\IronPulse\_archive-manifest_IronPulse-pre-i18n-20261129.txt`
- Verified values: **677 entries**, uncompressed bytes **34,035,032**, ZIP size **25,750,241 B**,
  SHA-256 **`491824B01933F8BC1655B0B7CE71305D94EDE4E9B48FFAD204C84D2A10C74620`**. Exclusion list
  is in the manifest. Verification: zip reopened and counted, exclusion scan clean, charter entry
  read back, full extraction to a staging folder reproduced 677 files / 34,035,032 bytes, hash
  confirmed. (The zip snapshot predates the final line of this log; it contains the bootstrap docs.)
- Excluded by rule: `.git`, `build`, `.gradle`, `.idea`, `.kotlin`, `.artifacts`, `.tmp`, local
  machine state, `local.properties`, `.env` / `.env.*` (including the tracked `.env.example`),
  keystores, generated binaries and archives (`*.apk`, `*.aab`, `*.zip`, etc.).
- Included beyond tracked files: `.androidforge/`, `conformance/`, `docs/screenshots/5.1.0/` and
  the new i18n documents. These were scanned for secret-looking content; none found.

## Checkpoint quick reference

Tag `i18n-pre-implementation-20261129` and local branch `i18n/checkpoint-pre-implementation` both
point at HEAD `4eef0d16212c17e53e84c7fb90256bb7e26fb94b`. ZIP:
`A:\Projects\Archive\Backups\IronPulse\IronPulse-pre-i18n-20261129.zip` — 25,750,241 B, SHA-256
`491824B01933F8BC1655B0B7CE71305D94EDE4E9B48FFAD204C84D2A10C74620`, 677 verified entries. Full
exclusions and verification details are in the checkpoint record above and in the manifest.
Neither ref nor archive was pushed anywhere.

## Current state (2026-11-29)

All implementation, translation, integration and verification work is complete. No phase is in
progress or queued. Authoritative evidence is in "Final verification (2026-11-29)" below; items
deliberately not exercised are in "Known limitations".

- All seven audits: `docs/i18n/audit/01-ui-strings.md`, `docs/i18n/audit/02-exercise-db.md`,
  `docs/i18n/audit/03-ai-coach.md`, `docs/i18n/audit/04-locale-settings.md`,
  `docs/i18n/audit/05-resources-build-tests.md`, `docs/i18n/audit/06-device-baseline.md`,
  `docs/i18n/audit/07-tests-fixtures.md`.
- Pre-implementation checkpoint: tag, branch and ZIP recorded above; verified by reopening and full
  extraction; nothing pushed. Final checkpoint recorded under "Final verification".
- Translation pipeline: 10 source batches, 20 split units, a 327-term glossary source, 7/7 language
  glossaries; all batches landed in all 7 locales.
- UI resource extraction and translation: 27+ feature files per locale plus `strings_widget_legacy.xml`.
- Exercise data layer and all 1,334 exercise IDs translated in all 7 locales; merge determinism PASS.
- Locale core, formatting, language selector and per-app locale persistence verified on device.
- Debug build, unit tests and final checkpoint completed and recorded below.

## Key counts (audit baseline and final collections)

| Metric | Count |
|---|---|
| Exercises in bundled dataset | **1,334** |
| Exercises actually seeded | **1,333** (one name collision after normalization) |
| Existing string resources at bootstrap | **17** (all in default `values/strings.xml`) |
| UI occurrences (final audit 01) | **4,055** |
| Catalog entries (final audit 01) | **3,307** |
| Unit test files at audit time | **126** |
| Roborazzi suites / committed PNG references | **4 / 20** (goldens remain pinned to en-US) |
| Translation source batches | **10** |
| Translation split units | **20** |
| Glossary source terms | **327** |
| Language glossaries complete | **7 / 7** |
| Exercise data-layer tests passed | **5** |
| UI feature resource files per locale | **27+** plus `strings_widget_legacy.xml` |
| English strings (final) | **2,096** |
| Plurals (final) | **54** |
| XML resource files (final) | **224** across **8** resource dirs |
| Exercise translations per locale | **1,334 / 1,334** IDs |
| Split units per locale | **20 / 20** (10 batches) |
| Unit tests executed (final) | **1,031** (0 failed, 1 skipped) |

Earlier figures are retained for traceability: the bootstrap regex measured 831 literal matches,
and the preliminary audit snapshot measured 4,261 occurrences / 3,297 unique expressions. The
**final audit 01** figures above (4,055 occurrences / 3,307 catalog entries) supersede both.

## Final status

All previously queued work is complete and the integration/build/test gates are recorded below.
Architecture details for every step are in `docs/i18n/ARCHITECTURE_DECISIONS.md`. No source edits
were authorized from the orchestrator; all work was delegated to `opencode-go/hy4-flash-free#high`.

## Final verification (2026-11-29)

### Build

- `gradlew.bat :app:assembleDebug` → **BUILD SUCCESSFUL**.
- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- versionName **5.1.3** / versionCode **18**.
- Size **37,144,694 bytes**; SHA-256 `0a853d0570ccbb30d6d9fea914d67ae7d566ed33c2356bd2fba1a9a993364a05`.
- Debug signing certificate: `F4E64544845E602BA4F52C4A34ED0EFC18B381539DAA2EA5EF0D84BDF397092C`.

### Tests

- `:app:testDebugUnitTest` → **BUILD SUCCESSFUL**: **1,031** tests, **0 failed**, **1 skipped**
  (Roborazzi finalize skipped by configuration).
- `:app:lintDebug` did not complete: see Known limitations. It is not a passing gate.

### Resource parity

- Seven target locales: **de, fr, it, zh-CN, ja, pt-BR, es**; default **English**.
- **27+** feature files per locale plus `strings_widget_legacy.xml`.
- `scripts/i18n/validate_resources.py` → **0 errors**; **742** `UNTRANSLATED_IDENTICAL` warnings
  (reviewed: brand/technical/format-only) and **238** `NONTRANSLATABLE_IN_LOCALE` structural warnings.
- **2,096** English strings + **54** plurals across **224** XML files in **8** resource dirs.

### Exercise database

- Exercise translations: **1,334/1,334** IDs in all 7 locales, **20/20** split units, **10/10** batches
  each, **0** validator errors; **136** declared empty-source fields (`instructions` / `secondaryMuscles`).
- `merge_exercise_translations.py` → **1,334/1,334** for every locale, **0** validation problems,
  determinism **PASS**.
- Final-merge asset hashes (SHA-256):
  - de `dd3c1bf1e684489dab4bb1dff05cff7087f38ad10a0cf219df371122fa46d6f2`
  - es `3e4087cc31f64cd01fc0849e634912f936a894c4a1914301371ad5e2bfe9db1f`
  - fr `2bbc14ea7fe59b7505564886423d4414e290d4ee7549e8f8804609c3f149cd1a`
  - it `cdccc47e3dfc0d58eacfcbe1539791bc90345e1b7f219654cc501693ff5c67af`
  - ja `2bbe67a1f3f110676b19b5a96414afb0cb738495e241ba71ec1fe50452e36a5a`
  - pt-BR `878ee55f3901308e039b70f915aac9813bbfec2f4a3f2e653fc0b2e2d279ba91`
  - zh-CN `9d719ac364a05dc3662168246b36436008de9b6830ac8f4280f105545b4ca5a9`

### Device matrix

- Device: Poco X4 GT `DM9X8LFQYHSSQKIN`, Android 14 / HyperOS V816, 1080x2460.
- Fresh install after authorized uninstall. MIUI required a manual first install through
  Files → Package Installer (`adb install` → `INSTALL_FAILED_USER_RESTRICTED`); after that
  `adb install -r` worked and the final build was installed as an update with data preserved
  (`lastUpdateTime 01:54:44`).
- All eight languages selected and visually verified: English (default), Deutsch, Français,
  Italiano, 简体中文, 日本語, Português (Brasil), Español.
- Language selector shows flags, native names, a check mark, a localized title and Cancel.
- Per-app locale on API 34 is `[es]` (`cmd locale get-app-locales`); force-stop + relaunch keeps Spanish.
- No FATAL / AndroidRuntime crashes in logcat.
- Settings hub, User Preferences, language dialog, progress screen, exercise library and home are translated.
- Exercise names/instructions are localized from assets; weekday header now `HOY • DOMINGO`;
  category chips now `Todos/Pecho/Espalda/Piernas/...`; field summary now `Campos: series Sostener (s)`.
- Theme descriptions are resource-backed with 4 new keys in 8 locales.

### AI

- Canonical prompts and tools are unchanged.
- Chat `systemInstruction` now appends a response-language directive for non-English locales;
  structured/JSON generation paths intentionally stay English.
- Live AI response-language behavior was **not** exercised (no API key used).

### Checkpoint

- Final ZIP: `A:\Projects\Archive\Backups\IronPulse\IronPulse-i18n-final-20261129.zip`.
- **1,155** entries, **54,765,654** uncompressed bytes, **26,399,153** ZIP bytes.
- SHA-256 `8151f89374e078be7b8cdeee6f138be178ee9deced2faa6cd67e88a3867db2d0`; manifest next to it.

### Known limitations

- Per-locale Roborazzi goldens were not recorded; existing goldens remain pinned to en-US.
- Notifications and widgets were not visually verified beyond their resources.
- Live AI responses were not tested.
- Long-string layout spot-checks were limited to the screens listed in "Device matrix".
- `:app:lintDebug` fails inside AGP lint analysis with a toolchain crash
  `Bad parent: org.jetbrains.kotlin.psi.KtNameReferenceExpression` while analyzing `MainActivity.kt`.
  This is a lint/Kotlin plugin bug, not a reported code violation; it is documented as a known
  toolchain limitation and is **not** a passing gate.
- No public release; nothing was pushed to `origin`.
- Working tree was uncommitted at the time of writing; an internal commit will follow.

## Outstanding

No implementation work remains in progress or queued. The caveats above are tracking items, not
pending implementation tasks; see "Known limitations" for the complete list.

## Log

| Date | Actor | Entry |
|---|---|---|
| 2026-11-29 | Delegated bootstrap worker (`opencode-go/hy4-flash-free#high`) | Read `AGENTS.md` and `A:\Projects\Archive\BACKUP_GUIDE.md`; verified baseline counts (17 strings, 0 `stringResource()` calls, 831 hardcoded literal matches, 0 locale `values-*` dirs, 652 tracked files); created `docs/i18n/` + `audit/` with README index; wrote charter and this log plus root mirrors; created local tag and branch; created ZIP + manifest; verified by reopening, exclusion scan, read-back and full extraction to staging (677 files / 34,035,032 bytes). No Kotlin/XML/build files modified; nothing committed, nothing pushed. |
| 2026-11-29 | Orchestrator (documentation state update) | Created `docs/i18n/ARCHITECTURE_DECISIONS.md` recording binding decisions for UI resources/feature-owned files, exercise translation table + resolver, AI Coach language directive via `LanguageProvider`, language selector, locale formatting and testing/fixtures. Updated this log + root mirror with checkpoint quick reference, audit completion/in-progress status, authoritative counts (1,334/1,333 exercises, 17 strings, 4,261 occurrences / 3,297 unique expressions, 126 test files, 4 Roborazzi suites / 20 PNGs) and next-phase order. No source/XML/audit report edits, no commits, no pushes. |
| 2026-11-29 | Orchestrator (documentation state update) | Updated this log + root mirror with the current wave state: all seven audits complete (final audit 01 counts 4,055 occurrences / 3,307 catalog entries), checkpoint still valid, translation pipeline (10 batches / 20 split units / 327-term glossary source / 7 of 7 glossaries), pilot extraction plus passing `:app:assembleDebug`, exercise data layer (table, migration 20→21, DAO, 5 tests), and current ownership/in-progress/queued/outstanding state. No source edits, no commits, no pushes. |
| 2026-11-29 | Delegated documentation worker (`opencode-go/hy4-flash-free#high`) | Rewrote the phase table to all COMPLETE (Testing / final report COMPLETE WITH CAVEATS), converted the ownership map, wave status, next-queue and outstanding sections to the completed state, and added "Final verification (2026-11-29)" with Build, Tests, Resource parity, Exercise database, Device matrix, AI, Checkpoint and Known limitations. Recorded only verified results; synced the root mirror. No source, resource, translation or Gradle edits; no commits, no pushes. |

## Limitations / open items

- The literal mission brief was not available as a file in the repository or archive. Acceptance
  criteria in charter section 9 remain a faithful summary of the delegated task description.
- Earlier UI measurements (831 bootstrap regex matches; 4,261 occurrences / 3,297 unique
  expressions in the preliminary audit snapshot) are kept only for traceability. The final audit
  01 figures are **4,055 occurrences / 3,307 catalog entries** (see Key counts).
- Audit 04 is complete; language-selector implementation, including older-Android fallback, is
  complete and verified on device. `ARCHITECTURE_DECISIONS.md` remains the decision record.
- The phase-2 ZIP excludes `.env.example` because the repository backup rules exclude `.env.*`;
  restoration of tracked files is still fully covered by the git tag/branch.
- Another delegated worker was writing audit artifacts in parallel while the phase-2 ZIP was
  created. That ZIP is a point-in-time snapshot (00:07:51 local) and therefore contains the audit
  files that existed at that moment; subsequent edits to those files are not in it. The git
  tag/branch remain the authoritative source-code restore point at `4eef0d1`.
