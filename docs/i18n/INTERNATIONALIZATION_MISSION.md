# IronPulse — Seven-Language Internationalization Mission

**Canonical location:** `docs/i18n/INTERNATIONALIZATION_MISSION.md`
**Root-level mirror:** `INTERNATIONALIZATION_MISSION.md` (convenience copy; keep in sync)
**Bootstrapped:** 2026-11-29 (Sun) — checkpoint/mission-bootstrap phase, before any source implementation
**Baseline commit:** `4eef0d16212c17e53e84c7fb90256bb7e26fb94b` (short `4eef0d1`), branch `main`

Read `INTERNATIONALIZATION_PROGRESS.md` alongside this document. The progress document is the
living status record; this document is the charter and must not be rewritten to claim work that
has not been done.

---

## 1. Governance — non-negotiable rules

1. **The main agent is ORCHESTRATOR ONLY.** It coordinates, delegates, requests reports and makes
   decisions. It must **never** write Kotlin, XML or translations, and must **never** fix
   implementation bugs itself — not even small ones, not even "just one line".
2. **Every implementation, translation, testing and bug-fix task is delegated to
   `opencode-go/hy4-flash-free#high`.** No other model, no exceptions. If a worker is unavailable,
   stop and report; do not substitute another model and do not do the work in the orchestrator.
3. Delegated workers must be given a concrete scope, the file ownership map (section 6), the
   dependency map (section 7) and the acceptance criteria (section 9), and must report back with
   changed files, verification commands and results.
4. No source implementation may begin until the audit reports and the verified checkpoint exist.
5. Repository rules in `AGENTS.md` remain in force: work in this internal repository only; do not
   push internal-only work to `origin`; never touch `GithubRelease` or signing material; never
   commit or print secrets; use only `assembleDebug` / `testDebugUnitTest` for verification unless
   explicitly instructed otherwise.

## 2. Target locales

| Locale | Resource directory | Status |
|---|---|---|
| English (default) | `app/src/main/res/values/` | Default — source strings; must stay complete |
| German | `app/src/main/res/values-de/` | Target |
| French | `app/src/main/res/values-fr/` | Target |
| Italian | `app/src/main/res/values-it/` | Target |
| Simplified Chinese | `app/src/main/res/values-zh-rCN/` | Target |
| Japanese | `app/src/main/res/values-ja/` | Target |
| Portuguese (prefer Brazilian Portuguese) | `app/src/main/res/values-pt-rBR/` (accept `values-pt/` only with justification) | Target |
| Spanish | `app/src/main/res/values-es/` | Target |

Seven target languages plus the English default. Do not invent additional locales. Use region
qualifiers exactly as written (`zh-rCN`, `pt-rBR`) — Android resource qualifiers are case-sensitive
in the `r` prefix convention.

## 3. Phases (in order)

| # | Phase | Gate / deliverable |
|---|---|---|
| 1 | **Audit** | Five reports under `docs/i18n/audit/` completed by a delegated worker; baseline counts confirmed. |
| 2 | **Checkpoint** | Local tag + local branch + verified ZIP with manifest at HEAD `4eef0d1`; this bootstrap. Nothing pushed. |
| 3 | **Resource architecture / extraction** | Agreed key naming scheme, string-resource files, extraction of hardcoded UI text by delegated workers; no semantic changes. |
| 4 | **Translation** | Seven locale resource trees with key parity and reviewed natural translations. |
| 5 | **Exercise DB localization** | Seeded exercise names/descriptions/categories and DB-displayed text localized without breaking existing data or migrations. |
| 6 | **Locale / formatting / language selector** | Locale-aware dates, times, numbers, weights/units; persisted language selector; fallback behaviour. |
| 7 | **Integration** | Wire resources into all screens, AI coach UI/prompts, navigation and settings; resolve conflicts. |
| 8 | **Testing / final report** | `gradlew.bat assembleDebug`, `gradlew.bat testDebugUnitTest`, locale smoke checks, final report under `docs/i18n/`. |

A phase is not "done" until its evidence is written to `INTERNATIONALIZATION_PROGRESS.md` by a
delegated worker. The orchestrator only records what workers report.

## 4. Verified baseline (measured at checkpoint creation)

- Commit: `4eef0d16212c17e53e84c7fb90256bb7e26fb94b` (`4eef0d1`)
- Tracked files: `652`
- String resources: `17` (all in `app/src/main/res/values/strings.xml`)
- `stringResource()` calls: `0`
- Hardcoded UI text literals: `831` matches of `text = "..."` / `Text("...")` in Kotlin — the
  mission brief's approximate figure of "approximately 900" includes additional string literals;
  treat both numbers as the same baseline family, and let the audit report give the exact final count.
- Locale-specific `values-*` directories: `0` (only the default `app/src/main/res/values/` exists)

The audit phase must refine these numbers before extraction starts.

## 5. Audit report paths (to be produced by delegated workers)

Directory: `docs/i18n/audit/` (index in `docs/i18n/audit/README.md`)

| Path | Scope |
|---|---|
| `docs/i18n/audit/01-ui-strings.md` | Hardcoded user-visible strings in Compose/XML, per screen/file, with proposed resource keys. |
| `docs/i18n/audit/02-exercise-db.md` | Exercise database seed data, names, descriptions, categories, units and user-created content; localization strategy and migration safety. |
| `docs/i18n/audit/03-ai-coach.md` | AI coach UI, prompts, system instructions, canned responses and provider-facing text; what must be localized and what must stay stable for the model. |
| `docs/i18n/audit/04-locale-settings.md` | Current locale/formatting behaviour, settings UI, preferences storage, date/number/weight formatting and language-selector integration points. |
| `docs/i18n/audit/05-resources-build-tests.md` | Resource/build/test inventory: gradle config, current resources, test coverage, commands and risks. |

## 6. File ownership map (placeholder — fill during phase 3)

Delegation rule: one writer per file at a time. Orchestrator owns only the two mission documents
and their root mirrors.

| Area / path pattern | Owner (delegated worker) | Notes |
|---|---|---|
| `docs/i18n/**`, root `INTERNATIONALIZATION_*.md` | Mission worker (bootstrap) | Charters + progress log only |
| `app/src/main/res/values*/**` | **TBD** — assign at phase 3 | Default + seven locale trees |
| `app/src/main/java/**/ui/**` | **TBD** — assign at phase 3 | Screen-by-screen extraction |
| `app/src/main/java/**/data/**` (exercise DB) | **TBD** — assign at phase 3 | Seed data + migrations |
| `app/src/main/java/**/ai/**` | **TBD** — assign at phase 3 | AI coach text |
| `app/src/main/java/**/settings/**`, locale utilities | **TBD** — assign at phase 3 | Language selector + formatting |
| `app/src/test/**`, `app/src/androidTest/**` | **TBD** — assign at phase 3 | Locale tests |

## 7. Dependency map (placeholder — fill during phase 3)

| Phase | Depends on | Blocked by |
|---|---|---|
| 1 Audit | This charter + checkpoint | — |
| 2 Checkpoint | Audit bootstrap | — |
| 3 Resource architecture | All five audit reports | Key scheme agreement |
| 4 Translation | Resource architecture (frozen default keys) | Late default-key renames |
| 5 Exercise DB localization | Phase 3 key scheme | Migration compatibility review |
| 6 Locale / selector | Phases 3–5 where text is surfaced | Settings/formatting audit |
| 7 Integration | Phases 3–6 | Concurrent writers on the same files |
| 8 Testing / final report | Phase 7 | Build/test failures |

## 8. Checkpoints and restoration

All checkpoint artifacts are local only — nothing below was pushed.

| Artifact | Location |
|---|---|
| Git tag | `i18n-pre-implementation-20261129` at `4eef0d16212c17e53e84c7fb90256bb7e26fb94b` |
| Git branch | `i18n/checkpoint-pre-implementation` at `4eef0d16212c17e53e84c7fb90256bb7e26fb94b` |
| ZIP | `A:\Projects\Archive\Backups\IronPulse\IronPulse-pre-i18n-20261129.zip` |
| Manifest | `A:\Projects\Archive\Backups\IronPulse\_archive-manifest_IronPulse-pre-i18n-20261129.txt` |
| Backup guide | `A:\Projects\Archive\BACKUP_GUIDE.md` |

Full size, SHA-256, entry count and exclusions are recorded in the manifest and in
`INTERNATIONALIZATION_PROGRESS.md`; record them there once the backup script finishes.

### Restoration instructions

1. **Git-only restore (tracked files):** from the internal repository run
   `git diff 4eef0d1..HEAD -- <paths>` to inspect, or `git restore --source=i18n-pre-implementation-20261129 -- <paths>`
   to restore selected tracked files. To compare whole trees use
   `git diff --stat i18n-pre-implementation-20261129 HEAD`.
2. **ZIP restore (source tree + untracked project files):** never extract over the live project.
   Verify first: compare `(Get-FileHash <zip> -Algorithm SHA256).Hash` and the zip entry count with
   the manifest. Then extract to a staging directory, e.g.
   `tar.exe -xf <zip> -C A:\ToolCache\tmp\opencode\ironpulse-i18n-restore`, inspect the restored
   `IronPulse-pre-i18n-20261129\` tree, and copy only the needed files into
   `A:\Projects\Active\IronPulse\Internal`.
3. If hash or count mismatches, stop. Do not delete the zip, do not overwrite the source tree.
4. Do not import these zips through IronPulse's Restore screen — they are source-tree backups, not
   app data backups.
5. Do not push the checkpoint tag or branch. Internal work goes only to the `internal` remote when
   the user explicitly requests a publish.

## 9. Acceptance criteria summary (from the mission brief)

Exact wording of the mission brief was not available on disk; this is the summarized criteria set
that the delegated workers must satisfy (see limitation in the progress log):

1. All user-visible UI text is sourced from Android string resources; no hardcoded user-facing
   strings remain in Kotlin/XML, except explicitly justified non-localizable constants.
2. All eight resource trees exist (English default + the seven locales in section 2), every key is
   present in every locale (no missing or orphaned keys), and translations are natural, consistent
   and reviewed.
3. Exercise DB display text (seed data, categories, descriptions, units, user-facing labels) is
   localized with stable keys and without breaking existing databases or migrations.
4. AI coach UI and coach-facing/canned text are localized; model/system instructions that must stay
   in a fixed language are explicitly documented.
5. Dates, times, numbers, weights/measures and units are locale-aware; a language selector exists
   in settings, persists the choice, takes effect correctly and falls back safely.
6. `gradlew.bat assembleDebug` and `gradlew.bat testDebugUnitTest` pass; locale smoke checks cover
   all seven languages; no regressions in existing features.
7. All five audit reports and a final report are present under `docs/i18n/`; progress log records
   evidence per phase.
8. Governance held end-to-end: main agent performed orchestration only; every implementation,
   translation, test and bug-fix was done by `opencode-go/hy4-flash-free#high`; no secrets or
   generated artifacts were added; nothing was pushed to `origin` and no public release occurred.
