> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../README.md](../README.md) and
> [../CHANGELOG.md](../CHANGELOG.md) for IronPulse 5.0.0.

# IronPulse — User-data export/import and license transition report

Date: 2026-11-04
Workspace: `A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`
HEAD: `abbc5b3db37efc8945ad8504be8e7b6692f699f1` (branch `main`)

> This report distinguishes verified behavior from unverified claims. The import is atomic for
> Room and staged/verified for DataStore and files, with rollback; it is not described as one
> cross-store transaction.

---

## 1. Backup path and verification

Created before any project file was modified:

`A:\Projects\Archive\Backups\IronPulse\IronPulse 3.0.0-pre-data-export-import-license-transition-backup`

Verification:

- 542 files, 57,212,667 bytes.
- Includes `.git` metadata, source, tests, Gradle configuration, assets, docs and the pre-transition
  `LICENSE`.
- Key-file SHA-256 comparisons matched the working tree:
  - `app/build.gradle.kts`
  - `app/src/main/java/com/example/MainActivity.kt`
  - `settings.gradle.kts`
  - `gradle/libs.versions.toml`
  - `LICENSE`
- The name was unique; no existing backup was overwritten.
- The GitHub release directory `A:\Projects\Active\IronPulse\GithubRelease` was not used or modified.

## 2. Persistence mechanisms discovered

| Mechanism | Location | Backup role |
|---|---|---|
| Room database | `ironpulse_database`, schema v14, 10 entities | All user tables exported/replaced. |
| Preferences DataStore | `user_preferences.preferences_pb` | Explicit allowlist; credentials and avatar path excluded. |
| SharedPreferences | `ironpulse_library_edits` | Edited library exercise ids exported. |
| SharedPreferences | `rest_timer_alert_prefs` | Mirror rebuilt from imported preferences. |
| SharedPreferences | `ironpulse_dataset` | Dataset-version cache; excluded. |
| Files | `files/home_widget_media/` | Referenced Home photo exported and restored. |
| Files | `files/profile_media/` | Profile picture excluded and preserved locally. |
| Files | `files/exercise_media/` | Exercise images/GIFs excluded and never restored. |
| Files | `files/updates/`, caches | Disposable; excluded. |

The complete category-by-category inventory is `docs/USER_DATA_INVENTORY.md`.

## 3. User-data categories exported

- DataStore profile and Room profile copy (no avatar, no credential).
- Complete workout sessions and every logged set, including incomplete sets, weights, added weight,
  reps, holds, distance, body-weight snapshots, timestamps and planned-date linkage.
- User-created exercises, AI-generated exercises, and built-in library exercises the athlete edited.
- Saved routines with their full exercise/day JSON, plus all materialized schedule days (the source
  for streaks, adherence, heat maps and calendar progress).
- Weigh-in history.
- All AI conversations and messages across every provider (the table is not provider-scoped).
- Every saved Gemini monthly exercise summary.
- Home dashboard order, hidden ids, weekly goal, and the referenced Home widget photo.
- Profile/onboarding state, theme, units, fullscreen, Liquid Glass, rest timer alerts and presets,
  autosave interval, week start, update-check preference, AI provider/model/tool-mode selections,
  personal-record benchmarks, active routine, onboarding completion and the in-progress workout draft.
- Library-edit tracker ids.

Derived data (current streak, best streak, heat maps, charts, weekly totals) has no separate storage;
it is reconstructed from the exported source rows.

## 4. Explicit exclusions

- All provider API keys (`gemini_api_key`, every `ai_api_key_<provider>`).
- Room `UserProfile.customApiKey` (legacy credential).
- Profile picture file and `profile_avatar_path`.
- Exercise `customMediaUri`, `customMediaIsVideo`, custom exercise media bytes, and custom media
  paths.
- Built-in library rows the athlete never edited.
- Downloaded update APKs, compiler/build caches, Coil cache, crash/debug logs, cached GitHub release
  metadata, update-prompt suppression and dataset-version cache.
- Custom AI base URLs containing userinfo, query strings, fragments or obvious token parameters are
  redacted from the export, and their acknowledgement is dropped.

## 5. Archive format and structure

- Extension: `.ironpulse`
- Container: standard ZIP
- Picker MIME: `application/octet-stream` for creation (keeps the extension); import accepts ZIP and
  binary types.
- Entries:

```text
manifest.json
checksums.json
payload/profile.json
payload/preferences.json
payload/dashboard.json
payload/exercises.json
payload/workouts.json
payload/routines.json
payload/progress.json
payload/ai.json
files/widget_photo.<ext>     (only when a Home photo exists)
```

JSON sections are DEFLATED; the already-compressed photo is STORED. Entry timestamps are fixed for
deterministic output; the real timestamp is in the manifest.

Details: `docs/BACKUP_FORMAT.md`.

## 6. Manifest and versioning

`manifest.json` contains:

- Format identifier `ironpulse-backup`.
- Container `formatVersion` (currently 1).
- Independent `dataSchemaVersion` (currently 1).
- Source `appVersionName` / `appVersionCode`.
- ISO-8601 UTC export time and epoch milliseconds.
- Section map with path, required flag and record count.
- File list with path, role, media type, size and SHA-256.
- Checksums filename, serialization and archive identifiers.

The Room schema version and app version are not used to parse the payload. Every JSON/file payload
entry has a SHA-256 in `checksums.json`; import verifies structure, checksum set equality, per-entry
hashes and manifest record counts before touching destination data.

## 7. Migration architecture

- `BackupSchemaMigrations` holds an ordered list of contiguous `BackupSchemaMigration` steps.
- A migration receives mutable `JsonNode` trees, which preserve exact numeric literals.
- Older schemas are migrated in memory after archive validation and before the current DTO mapper.
- Future/newer schemas are rejected before any write. Missing migration steps fail rather than guess.
- The committed fixture `app/src/test/resources/backups/v1-minimal.ironpulse` protects v1
  compatibility; `BackupV1FixtureTest` must keep passing without editing the fixture.
- Add-a-version instructions: `docs/BACKUP_MIGRATION_GUIDE.md`.

## 8. How export works

1. Settings → Data Management → Export launches `CreateDocument`.
2. The app creates a cache temp archive.
3. Room tables are read in one transaction; DataStore and the referenced Home photo are read
   immediately afterwards.
4. The live snapshot is validated, mapped into frozen v1 DTOs, serialized and compressed.
5. Checksums and manifest are written last.
6. The completed archive is reopened and verified.
7. The verified bytes are copied to the SAF document; provider-reported size is checked when present.
8. Temp files are always deleted; a failed destination write is deleted through
   `DocumentsContract.deleteDocument` when supported.

This is a coherent Room snapshot plus a near-simultaneous preference/photo read. Android has no
cross-store transaction; the tiny interval is documented rather than misrepresented as atomic.

## 9. How import works

1. Settings → Data Management → Import launches `OpenDocument`; the file is copied to cache with a
   hard size limit.
2. The entire archive is inspected: ZIP signature, safe paths, duplicate/directory entries, limits,
   manifest, versions, required sections, file roles, checksum-set equality, per-entry SHA-256,
   sizes and record counts.
3. Older schemas are migrated in memory.
4. DTOs are materialized and semantically validated: unique ids, required text, finite/non-negative
   numbers, valid enums, exercise ownership, edited-library rules, every set→session and
   message→conversation relationship, schedule dates, and dashboard/photo consistency.
5. A destructive confirmation displays the source version, creation time, file name, size and
   category counts, and explains replacement, exclusions and irreversibility.

## 10. Destructive replacement

After confirmation, one Room transaction:

- deletes all logged sets, sessions, routines, schedule days, weigh-ins, chat messages, chat sessions,
  Gemini summaries and the profile row;
- deletes every destination custom/AI exercise and any shipped library row whose name is replaced by
  an imported custom exercise;
- inserts the imported profile (with the destination's credential), routines, custom/AI/edited
  exercises, sessions, sets, schedules, weigh-ins, conversations, messages and summaries with their
  original ids and timestamps.

A dataset reseed then restores shipped library rows and reverts destination library edits absent from
the backup. The imported edited-id set is installed first so restored edits are not overwritten.

DataStore is replaced in one edit by removing only the allowlisted exportable keys and writing the
imported values. Empty/absent lists and absent preferences therefore clear the destination category;
nothing is merged.

## 11. Credential and profile-picture preservation

- API keys and the avatar path are not in the DataStore removal list and are never written from the
  archive.
- Imported Room profile rows receive the destination's current `UserProfile.customApiKey`.
- The profile picture directory is never read or written by export/import.
- Integration tests set source and destination keys, a destination Room legacy key, a destination
  avatar path and a destination avatar file, then assert all are unchanged.
- A fresh destination with no profile picture remains without one.

## 12. Rollback and failure recovery

Before modification the manager takes a full in-memory rollback snapshot (Room user data, DataStore
allowlist, Home photo path/bytes). It records whether the library-edit set, Room, staged photo and
preferences have been changed. On any exception, including cancellation, it independently attempts:

1. Reapply rollback preferences/dashboard/photo path.
2. Delete a newly staged photo that is not the old file.
3. Restore the old library-edit ids.
4. Replace Room with the rollback snapshot and reseed the catalog under the old ids.

If all steps succeed, `BackupException.dataPreserved` is true and the UI says the previous data was
restored. If any step fails, `ROLLBACK_FAILED` is reported and the UI does **not** claim preservation.

The Room replacement itself is transactional, so a failure inside it never commits. Rollback after a
simulated preference-write failure is tested. A corrupt archive test verifies destination data is
untouched before the replacement phase.

## 13. Files and components changed

New package `app/src/main/java/com/example/data/backup/`:

- `BackupSchema.kt`
- `JsonNode.kt`
- `BackupSchemaMigrations.kt`
- `BackupJson.kt`
- `BackupArchiveCodec.kt`
- `BackupMapper.kt`
- `BackupValidator.kt`
- `BackupPreferencesStore.kt`
- `UserDataBackupManager.kt`

Existing files modified:

- `app/src/main/java/com/example/data/dao/Daos.kt` — read-all/insert-all/user-exercise helpers.
- `app/src/main/java/com/example/util/WidgetPhotoStore.kt` — exact-byte photo restore.
- `app/src/main/java/com/example/ui/viewmodel/MainViewModel.kt` — SAF/temp handling, transfer state,
  transient reset and post-import refresh.
- `app/src/main/java/com/example/ui/screens/SettingsScreen.kt` — Data Management card, pickers,
  progress/error/success states and confirmation dialog.
- `README.md`, `CHANGELOG.md`, `LICENSE`.

Documentation and licensing:

- `docs/USER_DATA_INVENTORY.md`
- `docs/BACKUP_FORMAT.md`
- `docs/BACKUP_ARCHITECTURE.md`
- `docs/BACKUP_MIGRATION_GUIDE.md`
- `docs/BACKUP_IMPLEMENTATION_CHECKLIST.md`
- `docs/DATA_EXPORT_IMPORT_REPORT.md` (this file)
- `LICENSES/CC-BY-NC-SA-4.0.txt`
- `LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt`
- `LICENSES/LICENSE-BOUNDARY.md`

Tests added:

- `BackupArchiveCodecTest`
- `BackupRoundTripTest`
- `BackupValidationTest`
- `BackupSchemaMigrationTest`
- `BackupV1FixtureTest`
- `BackupPerformanceTest`
- `UserDataBackupIntegrationTest`
- shared `BackupTestFixtures`
- fixture `app/src/test/resources/backups/v1-minimal.ironpulse`

## 14. Build results

| Item | Result |
|---|---|
| `:app:testDebugUnitTest` | **672 tests / 78 classes, 0 failures, 0 errors, 0 skipped** |
| `:app:lintDebug` | **0 errors, 70 warnings** (existing warning baseline; no new backup-code warning) |
| `:app:assembleDebug` | Success |
| APK | `app/build/outputs/apk/debug/app-debug.apk`, 30,938,708 bytes |
| APK SHA-256 | `801A0DE8692D994B81F27F32824E8CE3271D36066D9C39F2FBA24E4238FB7B84` |

## 15. Automated test results

All of the following pass in the final run:

- Export completeness across profile, workouts/sets, exercise history, custom/AI/edited exercises,
  routines, schedules, streaks' source rows, chats, Gemini summaries, dashboard, Home photo and
  preferences.
- Real archive-content exclusion checks for API keys, Room credential, profile-picture path,
  exercise `customMediaUri` and media references.
- Full round trip preserving ids, timestamps, doubles, relationships and settings.
- Full replacement, including deletion of destination records absent from the backup.
- Empty backup categories clear destination categories.
- Credential preservation (Google, OpenAI, Room legacy key) and missing-key remains missing.
- Profile-picture path/file preservation and fresh-destination no-picture state.
- Home widget-photo restore and old-file cleanup.
- Corrupt/truncated/non-ZIP/checksum/missing-section/invalid-manifest/unsupported-format/
  unsupported-schema/path-traversal/oversized archive rejection.
- Duplicate ids, duplicate names, orphan set, orphan message, edited-library and unsafe-media-path
  validation.
- Migration ordering, missing-step rejection, numeric-literal preservation and v1 fixture import.
- Rollback after a simulated preference write failure.
- Corrupt archive leaves destination untouched.
- Large-history performance (500 sessions, 6,000 sets, 100 routines, 400 schedule days, 500 weigh-ins,
  60 chats, 1,200 messages, 100 summaries) within the 30-second test bound and below 64 MB.

## 16. Manual verification performed

On the dedicated IronPulse AVD `ipwork` (1080x2400, API 36) with the final debug APK:

- Exported through the real Android Storage Access Framework. The suggested name retained the
  `.ironpulse` extension; the result was `IronPulse_Backup_2026-11-04.ironpulse`, 8,072 bytes.
- Inspected the produced archive: 8 payload sections, `manifest.json`, `checksums.json`, correct
  record counts (including 370 routine/schedule records) and no profile/exercise media entries.
- Imported the same archive through the picker. The confirmation displayed the file name, source
  version `2.1.0 (7)`, creation time, size and category counts. **Replace My Data** completed and
  reported “Backup restored”.
- Home still showed the weekly schedule and Progress showed `2 completed` exercises after import.
- The Data Management card and success state rendered in IronPulse, Dark, Light and AMOLED themes.

Not manually exercised: import into a *different* populated AVD through the UI, actual API-key and
profile-picture presence on the destination during the manual run, exercise-media fallback, explicit
Liquid Glass off/on toggling for the new card, SAF-picker cancellation and confirmation cancellation.
These are covered by automated tests (except picker/cancellation and the visual toggle).

## 17. Tests that could not be executed

- A real multi-device manual round trip with two emulators and different installed data. The
  automated integration test performs the equivalent full replacement in one process with a fresh
  in-memory Room database and real DataStore/files.
- A real storage-provider failure/insufficient-space case (would require a fault-injecting document
  provider). Archive write/truncation/limit failures and rollback are covered.
- A process kill in the middle of the cross-store application phase. The rollback design handles
  exceptions, not process death after Room commit but before preferences/files commit.
- Import of a genuinely newer schema produced by a future app build (no such build exists); newer
  version rejection is tested with a synthetic manifest.
- Explicit Liquid Glass off/on visual pass for the new card.

## 18. Historical license boundary

Verified from the official release repository and the published release:

- Official tag: `v3.0.0`.
- Source commit: `784fc4d3553dc286db85e576641e4f067993f577`.
- Version name `3.0.0`, version code `7` in both `app/build.gradle.kts` and the published
  `IronPulse3.0.0-release.apk` metadata.
- The pre-transition `LICENSE` was the CC BY-NC-SA 4.0 notice with a canonical URL.

The scope applied is: every file present at `v3.0.0` remains under the historical license; new
standalone files authored after that tag carry PolyForm; modifications inside pre-existing files
remain under CC BY-NC-SA 4.0, including ShareAlike.

## 19. Previous license preserved

- Byte-for-byte copy at `LICENSES/CC-BY-NC-SA-4.0.txt`.
- SHA-256: `FA85B61281939B794CFE70E6C71EB5C18495E592994F43C1A7211CB6310E52AE`.
- Exact terms and canonical URL unchanged.

## 20. PolyForm files and notices

- Official text: `LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt` (canonical plain-text version,
  unmodified).
- New standalone source/test files carry a short PolyForm header.
- Root `LICENSE` is now an unambiguous index pointing to both complete texts and the boundary
  document.
- No `Required Notice:` line was invented because no verified copyright-holder designation exists.

## 21. Licensing status

The 3.0.0 source boundary is verified: tag `v3.0.0`, commit
`784fc4d3553dc286db85e576641e4f067993f577`, version name `3.0.0`, version code `7`. The boundary and
file scope are documented in `LICENSES/LICENSE-BOUNDARY.md`. No unsupported ownership or legal claim
is made.

## 22. Publication confirmation

No commit, push, GitHub release, tag, APK publication, website update, public announcement or other
public action was performed. The GitHub release directory was not used.

## 23. Final Git working-tree status

- HEAD remains `abbc5b3db37efc8945ad8504be8e7b6692f699f1`.
- The tree remains uncommitted and dirty: 119 `git status` entries, consisting of the pre-existing
  101-change work plus this task's new backup package, tests, docs, licenses and fixture.
- No files were staged.
- The task's implementation is complete but intentionally left in the working tree.
