> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../README.md](../README.md) and
> [../CHANGELOG.md](../CHANGELOG.md) for IronPulse 5.0.0.

# User-data export/import and license transition checklist

Last updated: 2026-11-04

## 0. Mandatory backup

- [x] Active development directory identified: `A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`
- [x] GitHub release directory `A:\Projects\Active\IronPulse\GithubRelease` left untouched.
- [x] Backup created before any source change:
      `A:\Projects\Archive\Backups\IronPulse\IronPulse 3.0.0-pre-data-export-import-license-transition-backup`
- [x] Backup name was unique; no existing backup was overwritten.
- [x] Backup verified: 542 files, 57,212,667 bytes; `.git`, source, config, docs and license included.
- [x] Key-file SHA-256 comparison passed (`app/build.gradle.kts`, `MainActivity.kt`,
      `settings.gradle.kts`, `gradle/libs.versions.toml`, `LICENSE`).

## 1. Persistence audit

- [x] Room `ironpulse_database` schema v14 audited: 10 entities and all DAOs.
- [x] DataStore `user_preferences` keys audited and split into exportable vs credential/installation.
- [x] SharedPreferences audited: library edits, rest-alert mirror, dataset version.
- [x] App-private files audited: profile media, widget media, exercise media, updates, cache.
- [x] Complete inventory written to `docs/USER_DATA_INVENTORY.md`.
- [x] Derived streak/progress state confirmed to have no separate storage.

## 2. Archive format

- [x] `.ironpulse` ZIP container implemented.
- [x] Manifest with format version, data-schema version, app version, export timestamp, section
      metadata and file metadata implemented.
- [x] SHA-256 checksums implemented and verified on import.
- [x] Required sections and empty-category representation implemented.
- [x] Path traversal, duplicate, directory-entry, size, ratio and unsupported-role checks implemented.
- [x] Streaming per-entry I/O and bounded memory implemented.
- [x] Schema migration registry and JSON tree implemented.
- [x] V1 compatibility fixture committed.
- [x] Format documentation (`docs/BACKUP_FORMAT.md`), architecture
      (`docs/BACKUP_ARCHITECTURE.md`) and migration guide (`docs/BACKUP_MIGRATION_GUIDE.md`).

## 3. Export

- [x] Settings Data Management UI with Export.
- [x] SAF `CreateDocument` and suggested `.ironpulse` name.
- [x] Room transaction snapshot plus DataStore and Home-photo read.
- [x] All eight payload categories serialized.
- [x] API keys, profile picture and exercise media excluded.
- [x] Temp archive verified before copy to the chosen provider.
- [x] Progress phases, error states and cancellation.
- [x] Temp cleanup in `finally`; partial destination deletion attempted on write failure.

## 4. Import

- [x] Settings Data Management UI with Import.
- [x] SAF `OpenDocument` and cache copy.
- [x] Full archive validation before any write.
- [x] Destructive confirmation with metadata and exclusions.
- [x] Full replacement of every exported user table/category.
- [x] Empty categories clear destination data.
- [x] Destination API keys preserved.
- [x] Destination profile picture and avatar path preserved.
- [x] Exercise media never restored; custom media references cleared.
- [x] Room replacement in one transaction; dataset reseed and library-edit handling.
- [x] Widget-photo staging and old-photo cleanup after verification.
- [x] Post-import verification of Room, DataStore and photo state.
- [x] Rollback snapshot and independent rollback steps.
- [x] Post-import ViewModel refresh and imported draft reload.
- [x] Fresh-install import path covered by the same manager.

## 5. Automated tests

- [x] Archive round-trip preserves all fields, ids, timestamps and doubles.
- [x] Archive checksum, truncation, non-ZIP, path traversal, missing section, invalid manifest,
      newer format and newer schema tests.
- [x] Archive size-limit test.
- [x] Deterministic writer test.
- [x] Full replacement integration test.
- [x] Empty-category clearing test.
- [x] Credential preservation test (Google/OpenAI keys, Room legacy key, missing custom key).
- [x] Profile-picture preservation test.
- [x] Exercise-media exclusion and custom-media reset test.
- [x] Home widget-photo restoration and old-photo cleanup test.
- [x] AI conversation/message and Gemini summary restoration.
- [x] Rollback after a simulated preference write failure.
- [x] Corrupt archive does not modify destination.
- [x] Validation tests for orphan set/message, duplicate ids/names, edited-library rules, missing
      photo, unknown theme and credential-bearing URL.
- [x] Migration path tests and v1 fixture test.
- [x] Large-history performance test.
- [ ] Full existing test suite.
- [ ] Lint and debug build.

## 6. Licensing

- [x] Git history, tags, version metadata and existing license inspected.
- [x] Previous license identified as CC BY-NC-SA 4.0.
- [x] Previous license preserved byte-for-byte at `LICENSES/CC-BY-NC-SA-4.0.txt`.
- [x] Official PolyForm Noncommercial 1.0.0 text added unchanged at
      `LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt`.
- [x] New standalone files carry PolyForm headers.
- [x] Historical files receive no blanket PolyForm header.
- [x] Mixed files documented in `LICENSES/LICENSE-BOUNDARY.md`.
- [x] Root `LICENSE` converted to an unambiguous index.
- [x] README license statement updated.
- [x] Exact 3.0.0 release boundary verified from the official release repository: tag `v3.0.0` at
      commit `784fc4d3553dc286db85e576641e4f067993f577`, version name `3.0.0`, version code `7`.
      The published APK independently reports the same values.
- [x] No `Required Notice:` line invented; no verified copyright-holder designation exists.

## 7. Manual verification

Performed on the dedicated IronPulse AVD `ipwork` (1080x2400, API 36), after installing the final
debug APK.

- [x] Build and install debug APK on the emulator.
- [x] Export on a populated install through SAF. The create dialog kept the
      `IronPulse_Backup_2026-11-04.ironpulse` name and the app reported success.
- [x] Inspect the produced archive: 8 payload sections, `checksums.json`, `manifest.json`, no
      `profile_media`/`exercise_media` entries. The same archive then passed the in-app importer.
- [x] Import the archive on a populated install: validation completed, the destructive confirmation
      showed file name, creation time, source version, size and category counts, and
      **Replace My Data** succeeded.
- [x] Home schedule and Progress (`2 completed` exercises) were still populated after the import.
- [x] The Data Management card rendered and remained usable in IronPulse, Dark, Light and AMOLED.
- [x] The destructive confirmation text and the excluded-data wording were checked on the device.
- [ ] Import into a *differently* populated install via the UI. The equivalent full-replacement
      scenario is covered by `UserDataBackupIntegrationTest`, but the on-device manual run used the
      same populated install as the export source.
- [x] API keys and profile picture preservation, exercise-media exclusion and missing-media behaviour
      are covered by automated integration tests; the manual device run had no profile picture or
      custom exercise media to inspect.
- [ ] Liquid Glass explicitly toggled off/on while looking at the new card. The card uses the shared
      surface/border/accent tokens and has no glass-specific drawing; the four-theme check passed.
- [ ] Cancelling the SAF picker and cancelling the confirmation dialog were not separately exercised
      manually. The ViewModel/UI paths are present and the confirmation's Cancel button was visible.

## 8. Final verification

- [x] Full `:app:testDebugUnitTest` passes: **672 tests / 78 classes, 0 failures, 0 errors, 0 skipped**.
- [x] `:app:lintDebug` completes with **0 errors, 70 warnings** (the existing warning baseline).
- [x] `:app:assembleDebug` succeeds: `app-debug.apk`, 30,938,708 bytes, SHA-256
      `801A0DE8692D994B81F27F32824E8CE3271D36066D9C39F2FBA24E4238FB7B84`.
- [x] Final report written to `docs/DATA_EXPORT_IMPORT_REPORT.md`.
- [x] No commit, push, release, APK publication, website change or public announcement.
