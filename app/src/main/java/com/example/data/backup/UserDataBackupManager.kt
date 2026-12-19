/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.example.BuildConfig
import com.example.R
import com.example.data.DisplayText
import com.example.data.db.AppDatabase
import com.example.data.db.RoutineModelMigration
import com.example.data.model.BodyWeightLog
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ChatSession
import com.example.data.model.Exercise
import com.example.data.model.GeminiSummary
import com.example.data.model.LoggedSet
import com.example.data.model.SavedRoutine
import com.example.data.model.ScheduleDaySlot
import com.example.data.model.SchedulePlan
import com.example.data.model.ScheduledWorkoutDay
import com.example.data.model.SupersetRules
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.seed.DatasetSeeder
import com.example.util.ExerciseMediaStore
import com.example.util.WidgetPhotoStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.coroutineContext

/**
 * Orchestrates export, preflight validation, replacement and rollback.
 *
 * The class deliberately has one entry point per operation and a process-wide mutex around both
 * (19-001: the WorkManager worker builds its own manager instance). A second export or import
 * cannot start while one is running, and no caller has to reason about interleaving.
 */
class UserDataBackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val preferences: BackupPreferencesStore = BackupPreferencesStore(context)
) {

    private val display: DisplayText = DisplayText.from(context)
    private val userPreferences = UserPreferencesRepository(context)

    suspend fun exportToFile(
        destination: File,
        onProgress: suspend (BackupProgress) -> Unit = {}
    ): ExportSummary = withContext(Dispatchers.IO) {
        reconcilePendingRestore()
        operationMutex.withLock {
            val now = System.currentTimeMillis()
            onProgress(BackupProgress(BackupPhase.PREPARING, 0, 8))
            val snapshot = readSnapshot()
            coroutineContext.ensureActive()
            onProgress(BackupProgress(BackupPhase.READING_USER_DATA, 2, 8))

            BackupValidator.validate(snapshot, display)
            onProgress(BackupProgress(BackupPhase.SERIALIZING, 3, 8))
            val counts = writeSnapshotArchive(snapshot, destination, now, onProgress)
            onProgress(BackupProgress(BackupPhase.COMPLETED, 8, 8))
            ExportSummary(
                fileName = destination.name,
                sizeBytes = destination.length(),
                exportedAtEpochMillis = now,
                sectionCounts = counts
            )
        }
    }

    private suspend fun writeSnapshotArchive(
        snapshot: UserDataSnapshot,
        destination: File,
        now: Long,
        onProgress: suspend (BackupProgress) -> Unit = {}
    ): Map<String, Int> {
        val sections = BackupMapper.toSections(snapshot)
        val counts = snapshot.sectionCounts
        onProgress(BackupProgress(BackupPhase.COLLECTING_FILES, 4, 8))

        val manifestSections = LinkedHashMap<String, BackupSectionEntry>()
        for ((name, path) in BackupFormat.REQUIRED_SECTIONS) {
            manifestSections[name] = BackupSectionEntry(
                path = path,
                required = true,
                recordCount = counts[name] ?: 0
            )
        }
        val photo = snapshot.widgetPhoto
        val archivePhotoPath = photo?.let {
            "${BackupFormat.FILE_WIDGET_PHOTO}.${it.extension}"
        }
        val fileEntries = if (photo != null && archivePhotoPath != null) {
            listOf(
                BackupFileEntry(
                    path = archivePhotoPath,
                    role = BackupFormat.ROLE_WIDGET_PHOTO,
                    mediaType = photo.mediaType,
                    size = photo.bytes.size.toLong(),
                    sha256 = BackupArchiveReader.sha256(photo.bytes)
                )
            )
        } else {
            emptyList()
        }
        val manifest = BackupManifest(
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            exportedAt = isoUtc(now),
            exportedAtEpochMillis = now,
            sections = manifestSections,
            files = fileEntries
        )
        val files = if (photo != null && archivePhotoPath != null) {
            mapOf(archivePhotoPath to photo.bytes)
        } else {
            emptyMap()
        }

        onProgress(BackupProgress(BackupPhase.COMPRESSING, 5, 8))
        BackupArchiveReader.writeToFile(
            file = destination,
            payload = ArchivePayload(manifest, sections, files)
        )
        currentCoroutineContext().ensureActive()
        onProgress(BackupProgress(BackupPhase.VERIFYING, 7, 8))
        // writeToFile already verified the archive it moved into place. Reopen the file once more
        // so a storage provider that truncated or replaced it cannot be reported as a success.
        BackupArchiveReader(destination).verify()
        return counts
    }

    private fun restoreJournalFile(): File = File(context.filesDir, RESTORE_JOURNAL_NAME)

    private suspend fun writeRestoreJournal(snapshot: UserDataSnapshot) {
        val journal = restoreJournalFile()
        journal.parentFile?.mkdirs()
        writeSnapshotArchive(snapshot, journal, System.currentTimeMillis())
    }

    /**
     * 19-002: rolls back from the persisted pre-restore journal when a previous import was
     * interrupted by process death. Called lazily before export/apply; the main agent should also
     * call this at app startup so recovery is immediate.
     */
    suspend fun reconcilePendingRestore() = withContext(Dispatchers.IO) {
        operationMutex.withLock {
            val journal = restoreJournalFile()
            if (!journal.isFile || journal.length() <= 0L) return@withLock
            val payload = BackupArchiveReader(journal).read()
            val snapshot = BackupMapper.fromPayload(payload, display)
            val currentKey = userPreferences.geminiApiKeyFlow.first()
            val profileKey = currentKey.ifBlank { snapshot.roomCustomApiKey }
            val conflicts = findLibraryNameConflicts(db.exerciseDao().getAllExercisesList(), snapshot)
            preferences.writeEditedLibraryExerciseIds(snapshot.editedLibraryExerciseIds)
            replaceRoomData(snapshot, profileKey, conflicts)
            DatasetSeeder.seedFresh(context, db.exerciseDao())
            val stagedPhotoPath = snapshot.widgetPhoto?.let { photo ->
                preferences.stageWidgetPhoto(photo)
            }
            val dashboard = snapshot.dashboard.copy(
                photoPresent = snapshot.widgetPhoto != null,
                photoArchivePath = snapshot.widgetPhoto?.let {
                    "${BackupFormat.FILE_WIDGET_PHOTO}.${it.extension}"
                },
                photoMediaType = snapshot.widgetPhoto?.mediaType
            )
            preferences.apply(
                profile = snapshot.dataStoreProfile,
                preferences = snapshot.preferences,
                dashboard = dashboard,
                widgetPhotoPath = stagedPhotoPath
            )
            journal.delete()
            Unit
        }
    }

    suspend fun inspectFile(
        archive: File,
        displayName: String?,
        onProgress: suspend (BackupProgress) -> Unit = {}
    ): PreparedImport = withContext(Dispatchers.IO) {
        operationMutex.withLock {
            inspectFileUnlocked(archive, displayName, onProgress)
        }
    }

    private suspend fun inspectFileUnlocked(
        archive: File,
        displayName: String?,
        onProgress: suspend (BackupProgress) -> Unit = {}
    ): PreparedImport {
        onProgress(BackupProgress(BackupPhase.VALIDATING, 0, 5))
        val payload = BackupArchiveReader(archive).read()
        coroutineContext.ensureActive()
        onProgress(BackupProgress(BackupPhase.VALIDATING, 2, 5))

        val migrated = if (payload.manifest.dataSchemaVersion < BackupFormat.CURRENT_DATA_SCHEMA_VERSION) {
            val trees = LinkedHashMap<String, JsonNode.Obj>()
            for ((name, bytes) in payload.sections) {
                coroutineContext.ensureActive()
                val node = JsonNode.parse(bytes)
                if (node !is JsonNode.Obj) {
                    throw BackupException(
                        display(R.string.data_err_section_not_object),
                        BackupErrorCode.INVALID_DATA
                    )
                }
                trees[name] = node
            }
            BackupSchemaMigrations.migrate(
                sections = trees,
                fromVersion = payload.manifest.dataSchemaVersion,
                toVersion = BackupFormat.CURRENT_DATA_SCHEMA_VERSION
            )
            val migratedSections = trees.mapValues { (_, node) ->
                node.render().toByteArray(Charsets.UTF_8)
            }
            payload.copy(
                manifest = payload.manifest.copy(dataSchemaVersion = BackupFormat.CURRENT_DATA_SCHEMA_VERSION),
                sections = migratedSections
            )
        } else {
            payload
        }

        coroutineContext.ensureActive()
        val parsedSnapshot = try {
            BackupMapper.fromPayload(migrated, display)
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            throw BackupException(
                display(R.string.data_err_malformed_data),
                BackupErrorCode.INVALID_DATA,
                e
            )
        }
        // Archives written before this repair (or by hand) may carry orphaned superset
        // tags; normalize them instead of rejecting the whole backup.
        val snapshot = parsedSnapshot.copy(
            sets = SupersetRules.normalizeSets(parsedSnapshot.sets.map(BackupMapper::setFromDto))
                .map(BackupMapper::setToDto)
        )
        BackupValidator.validate(snapshot, display)
        coroutineContext.ensureActive()
        onProgress(BackupProgress(BackupPhase.VALIDATING, 4, 5))

        for ((name, section) in migrated.manifest.sections) {
            // The preferences count is advisory: schema v2 adds allowlisted fields, and an older
            // archive must still import with its original, smaller count.
            if (name == BackupFormat.SECTION_PREFERENCES) continue
            val expected = snapshot.sectionCounts[name] ?: 0
            if (section.recordCount != expected) {
                throw BackupException(
                    display(R.string.data_err_section_count_mismatch, name),
                    BackupErrorCode.INVALID_DATA
                )
            }
        }

        coroutineContext.ensureActive()
        val preview = BackupPreview(
            fileName = displayName,
            exportedAt = migrated.manifest.exportedAt,
            exportedAtEpochMillis = migrated.manifest.exportedAtEpochMillis,
            appVersionName = migrated.manifest.appVersionName,
            appVersionCode = migrated.manifest.appVersionCode,
            formatVersion = migrated.manifest.formatVersion,
            dataSchemaVersion = migrated.manifest.dataSchemaVersion,
            archiveSizeBytes = archive.length(),
            sectionCounts = snapshot.sectionCounts
        )
        onProgress(BackupProgress(BackupPhase.VALIDATING, 5, 5))
        return PreparedImport(preview = preview, snapshot = snapshot, archiveFile = archive)
    }

    suspend fun applyImport(
        prepared: PreparedImport,
        onProgress: suspend (BackupProgress) -> Unit = {}
    ): ImportSummary = withContext(Dispatchers.IO) {
        reconcilePendingRestore()
        operationMutex.withLock {
            onProgress(BackupProgress(BackupPhase.STAGING, 0, 9))
            // 19-005: the archived endpoint acknowledgement is not destination consent; strip it
            // so the destination must re-acknowledge the exact URL before its key can be sent.
            val rollback = readSnapshot(forRestoreRollback = true)
            val destinationProfileKey = userPreferences.geminiApiKeyFlow.first()
            val currentExercises = db.exerciseDao().getAllExercisesList()
            // A backup written by another build can carry exercise ids that the shipped
            // library has since reassigned to different exercises (the seed dataset evolves
            // between releases). Remap those rows — and every set/routine reference to them —
            // instead of failing the whole restore; see remapCollidingImportedExercises.
            val imported = remapCollidingImportedExercises(
                currentExercises,
                prepared.snapshot.withoutCustomEndpointAcknowledgement()
            )
            val conflictIds = findLibraryNameConflicts(currentExercises, imported)
            validateIdentifierCollisions(currentExercises, imported)

            var trackerChanged = false
            var databaseChanged = false
            var stagedWidgetPhoto: String? = null
            var preferencesChanged = false

            val summary = try {
                // 19-002: persist the rollback snapshot before the first mutation.
                writeRestoreJournal(rollback)
                onProgress(BackupProgress(BackupPhase.APPLYING_DATABASE, 2, 9))
                trackerChanged = true
                preferences.writeEditedLibraryExerciseIds(imported.editedLibraryExerciseIds)

                replaceRoomData(imported, destinationProfileKey, conflictIds)
                databaseChanged = true
                DatasetSeeder.seedFresh(context, db.exerciseDao())
                coroutineContext.ensureActive()

                onProgress(BackupProgress(BackupPhase.RESTORING_FILES, 4, 9))
                stagedWidgetPhoto = imported.widgetPhoto?.let { photo ->
                    preferences.stageWidgetPhoto(photo)
                        ?: throw BackupException(
                            display(R.string.data_err_home_photo_restore_failed),
                            BackupErrorCode.IO_ERROR
                        )
                }

                onProgress(BackupProgress(BackupPhase.APPLYING_PREFERENCES, 5, 9))
                val dashboard = imported.dashboard.copy(
                    photoPresent = imported.widgetPhoto != null,
                    photoArchivePath = imported.widgetPhoto?.let {
                        "${BackupFormat.FILE_WIDGET_PHOTO}.${it.extension}"
                    },
                    photoMediaType = imported.widgetPhoto?.mediaType
                )
                preferencesChanged = true
                preferences.apply(
                    profile = imported.dataStoreProfile,
                    preferences = imported.preferences,
                    dashboard = dashboard,
                    widgetPhotoPath = stagedWidgetPhoto
                )
                coroutineContext.ensureActive()

                // Legacy v1/v2 archives carry the old multi-day routine JSON and no Schedule rows.
                // Convert them after restore, then promote the old active routine if it was set.
                val needsLegacyPlanMigration = imported.schedules.isEmpty() &&
                    imported.routines.any { it.modelVersion < 2 }
                if (needsLegacyPlanMigration) {
                    RoutineModelMigration.migrate(db)
                    verifyLegacyPlanMigration(imported)
                }

                onProgress(BackupProgress(BackupPhase.VERIFYING, 7, 9))
                verifyImport(
                    imported = imported,
                    destinationProfileKey = destinationProfileKey,
                    widgetPhotoPath = stagedWidgetPhoto,
                    skipPlanComparison = needsLegacyPlanMigration
                )
                if (needsLegacyPlanMigration) {
                    val preferenceRepository = UserPreferencesRepository(context)
                    val legacyActiveId = preferenceRepository.activeRoutineIdFlow.first()
                    if (legacyActiveId > 0L) {
                        db.schedulePlanDao().getByLegacyRoutineId(legacyActiveId)?.let { migrated ->
                            preferenceRepository.migrateActiveRoutine(legacyActiveId, migrated.id)
                        }
                    }
                }
                onProgress(BackupProgress(BackupPhase.CLEANING_UP, 8, 9))
                ImportSummary(
                    preview = prepared.preview,
                    restoredCounts = imported.sectionCounts
                )
            } catch (e: CancellationException) {
                val rolledBack = rollbackAfterFailure(
                    rollback = rollback,
                    destinationProfileKey = destinationProfileKey,
                    trackerChanged = trackerChanged,
                    databaseChanged = databaseChanged,
                    stagedWidgetPhoto = stagedWidgetPhoto,
                    preferencesChanged = preferencesChanged
                )
                if (rolledBack) runCatching { restoreJournalFile().delete() }
                if (!rolledBack) {
                    throw BackupException(
                        display(R.string.data_err_rollback_failed),
                        BackupErrorCode.ROLLBACK_FAILED,
                        e
                    )
                }
                throw e
            } catch (e: Exception) {
                val rolledBack = rollbackAfterFailure(
                    rollback = rollback,
                    destinationProfileKey = destinationProfileKey,
                    trackerChanged = trackerChanged,
                    databaseChanged = databaseChanged,
                    stagedWidgetPhoto = stagedWidgetPhoto,
                    preferencesChanged = preferencesChanged
                )
                if (rolledBack) runCatching { restoreJournalFile().delete() }
                if (e is BackupException && e.code == BackupErrorCode.ROLLBACK_FAILED) throw e
                if (!rolledBack) {
                    throw BackupException(
                        display(R.string.data_err_rollback_failed),
                        BackupErrorCode.ROLLBACK_FAILED,
                        e
                    )
                }
                throw BackupException(
                    display(R.string.data_err_import_rolled_back, e.message.orEmpty()).trim(),
                    if (e is BackupException) e.code else BackupErrorCode.IO_ERROR,
                    e,
                    dataPreserved = true
                )
            } finally {
                prepared.cleanup()
            }
            // Commit point (19-006): the verified import is accepted from here on, so the journal
            // is dropped and irreversible deletions run outside the rollback try. Media for
            // exercises that survive in the imported data is kept (19-004).
            runCatching { restoreJournalFile().delete() }
            preferences.cleanWidgetPhotos(stagedWidgetPhoto)
            val importedExerciseIds = imported.exercises.map { it.id }.toSet()
            for (exercise in rollback.exercises) {
                if ((exercise.isCustom || exercise.isAiGenerated) && exercise.id !in importedExerciseIds) {
                    ExerciseMediaStore.delete(context, exercise.id)
                }
            }
            onProgress(BackupProgress(BackupPhase.COMPLETED, 9, 9))
            summary
        }
    }

    private suspend fun readSnapshot(forRestoreRollback: Boolean = false): UserDataSnapshot {
        val editedIds = preferences.readEditedLibraryExerciseIds()
        val room = db.withTransaction {
            RoomPart(
                profile = db.userProfileDao().getProfileDirect(),
                exercises = db.exerciseDao().getAllExercisesList(),
                sessions = db.workoutDao().getAllSessionsOnce(),
                // Repair superset tags before validation/export: deleting one partner's sets
                // can leave a singleton group in the DB, which the strict validator would
                // otherwise (wrongly) treat as fatal backup corruption. Same repair the
                // workout screens apply in memory via SupersetRules.normalizeSets.
                sets = SupersetRules.normalizeSets(db.workoutDao().getAllSets()),
                routines = db.savedRoutineDao().getAllRoutinesOnce(),
                scheduleDays = db.scheduleDao().getAllScheduleDaysOnce(),
                schedules = db.schedulePlanDao().getAllSchedulesOnce(),
                scheduleSlots = db.schedulePlanDao().getAllScheduleSlotsOnce(),
                bodyWeightLogs = db.bodyWeightDao().getAllWeightLogsOnce(),
                chatSessions = db.chatDao().getAllSessionsOnce(),
                chatMessages = db.chatDao().getAllMessagesOnce(),
                geminiSummaries = db.geminiSummaryDao().getAllSummariesOnce(),
                workoutSummaries = db.workoutAiSummaryDao().getAllSummariesOnce()
            )
        }
        val prefs = if (forRestoreRollback) {
            preferences.readSnapshotForRollback()
        } else {
            preferences.readSnapshot()
        }
        val photo = preferences.readWidgetPhoto(
            prefs.widgetPhotoPath,
            tolerateMissing = forRestoreRollback
        )
        val dashboard = prefs.dashboard.copy(
            photoPresent = photo != null,
            photoArchivePath = photo?.let { "${BackupFormat.FILE_WIDGET_PHOTO}.${it.extension}" },
            photoMediaType = photo?.mediaType
        )
        return UserDataSnapshot(
            dataStoreProfile = prefs.dataStoreProfile,
            roomProfile = room.profile?.let { profile ->
                RoomProfileV1(
                    id = profile.id,
                    name = profile.name,
                    heightCm = profile.heightCm,
                    currentWeightKg = profile.currentWeightKg,
                    targetWeightKg = profile.targetWeightKg,
                    age = profile.age,
                    preferredUnit = profile.preferredUnit,
                    fitnessLevel = profile.fitnessLevel
                )
            },
            roomCustomApiKey = "", // 08-007: credentials never enter an archive or its rollback journal
            preferences = prefs.preferences,
            dashboard = dashboard,
            editedLibraryExerciseIds = editedIds,
            exercises = room.exercises
                .asSequence()
                .filter { it.isCustom || it.isAiGenerated || it.id in editedIds }
                .sortedBy { it.id }
                .map(BackupMapper::exerciseToDto)
                .toList(),
            sessions = room.sessions.map(BackupMapper::sessionToDto),
            sets = room.sets.sortedBy { it.id }.map(BackupMapper::setToDto),
            routines = room.routines.map(BackupMapper::routineToDto),
            scheduleDays = room.scheduleDays.map(BackupMapper::scheduleDayToDto),
            schedules = room.schedules.map(BackupMapper::scheduleToDto),
            scheduleSlots = room.scheduleSlots.map(BackupMapper::scheduleSlotToDto),
            bodyWeightLogs = room.bodyWeightLogs.map(BackupMapper::weightLogToDto),
            chatSessions = room.chatSessions.map(BackupMapper::chatSessionToDto),
            chatMessages = room.chatMessages.map(BackupMapper::chatMessageToDto),
            geminiSummaries = room.geminiSummaries.map(BackupMapper::geminiSummaryToDto),
            workoutSummaries = room.workoutSummaries.map(BackupMapper::workoutSummaryToDto),
            widgetPhoto = photo,
            widgetPhotoPath = prefs.widgetPhotoPath.takeIf { it.isNotBlank() }
        )
    }

    private fun findLibraryNameConflicts(
        currentExercises: List<Exercise>,
        imported: UserDataSnapshot
    ): List<Long> {
        val importedCustomNames = imported.exercises
            .filter { it.isCustom || it.isAiGenerated }
            .map { it.name.trim().lowercase() }
            .toSet()
        return currentExercises
            .filter { !it.isCustom && !it.isAiGenerated }
            .filter { it.name.trim().lowercase() in importedCustomNames }
            .filter { row -> imported.exercises.none { it.id == row.id } }
            .map { it.id }
    }

    private fun validateIdentifierCollisions(
        currentExercises: List<Exercise>,
        imported: UserDataSnapshot
    ) {
        val byId = currentExercises.associateBy { it.id }
        for (row in imported.exercises) {
            val existing = byId[row.id] ?: continue
            // A user-owned destination row is deleted before the replacement, so a different
            // custom exercise that happened to receive the same auto-generated id on another device
            // is not a conflict. A shipped library row, however, is not user data and must never be
            // silently overwritten with a different exercise.
            val existingIsUserOwned = existing.isCustom || existing.isAiGenerated
            val sameSourceExercise = row.sourceId.isNotBlank() && existing.sourceId == row.sourceId
            if (!existingIsUserOwned && !sameSourceExercise && !existing.name.equals(row.name, ignoreCase = true)) {
                throw BackupException(
                    display(R.string.data_err_exercise_id_collision),
                    BackupErrorCode.RELATIONSHIP_ERROR
                )
            }
        }
    }

    /**
     * Reassigns imported exercise ids that collide with a DIFFERENT shipped library exercise
     * on this device. The library seed dataset changes between releases (exercises are added,
     * removed and renumbered), so an id that meant one exercise when the backup was written can
     * belong to another exercise in a fresh install — [validateIdentifierCollisions] rightly
     * refuses to overwrite the library row, but failing the whole restore loses every other
     * record in the archive. Instead the imported row is matched by its stable dataset
     * [ExerciseV1.sourceId] when the destination still ships that exercise (under a shifted
     * id), or given a fresh unused id when it no longer does, and every set/routine reference
     * to the old id is rewritten to the new one. The destination library row is never touched.
     */
    private fun remapCollidingImportedExercises(
        currentExercises: List<Exercise>,
        imported: UserDataSnapshot
    ): UserDataSnapshot {
        val destById = currentExercises.associateBy { it.id }
        val destBySourceId = currentExercises
            .filter { it.sourceId.isNotBlank() }
            .associateBy { it.sourceId }
        var nextId = (currentExercises.map { it.id } + imported.exercises.map { it.id })
            .maxOrNull() ?: 0L
        val remap = LinkedHashMap<Long, Long>()
        for (row in imported.exercises) {
            val existing = destById[row.id] ?: continue
            // User-owned destination rows are deleted before the replacement inserts, so an id
            // reused by another custom/AI exercise on this device is not a collision.
            if (existing.isCustom || existing.isAiGenerated) continue
            val sourceTwin = row.sourceId.takeIf { it.isNotBlank() }?.let { destBySourceId[it] }
            when {
                sourceTwin != null && sourceTwin.id != row.id -> remap[row.id] = sourceTwin.id
                sourceTwin != null -> Unit
                existing.name.equals(row.name, ignoreCase = true) -> Unit
                else -> remap[row.id] = ++nextId
            }
        }
        if (remap.isEmpty()) return imported
        val draft = imported.preferences.activeWorkoutDraft
        val draftReferencesRemapped = draft != null && remapExerciseIdsInJson(draft, remap) != draft
        return imported.copy(
            exercises = imported.exercises.map { row ->
                remap[row.id]?.let { row.copy(id = it) } ?: row
            },
            sets = imported.sets.map { set ->
                remap[set.exerciseId]?.let { set.copy(exerciseId = it) } ?: set
            },
            routines = imported.routines.map { routine ->
                val rewritten = remapExerciseIdsInJson(routine.exercisesJson, remap)
                if (rewritten == routine.exercisesJson) routine
                else routine.copy(exercisesJson = rewritten)
            },
            editedLibraryExerciseIds = imported.editedLibraryExerciseIds
                .map { remap[it] ?: it }
                .toSet(),
            preferences = if (draftReferencesRemapped) {
                imported.preferences.copy(activeWorkoutDraft = null)
            } else {
                imported.preferences
            }
        )
    }

    /**
     * Rewrites exerciseId values inside a routine exercises JSON document. Legacy text-format
     * routines reference exercises by name (the model migration resolves names against the
     * restored library), so only JSON documents are rewritten; anything unparseable is left
     * untouched for the existing parsers to handle.
     */
    private fun remapExerciseIdsInJson(raw: String, remap: Map<Long, Long>): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[") && !trimmed.startsWith("{")) return raw
        return runCatching {
            fun walk(node: Any?) {
                when (node) {
                    is JSONObject -> {
                        val exerciseId = node.optLong("exerciseId", -1L)
                        remap[exerciseId]?.let { node.put("exerciseId", it) }
                        for (key in node.keys()) walk(node.opt(key))
                    }
                    is JSONArray -> for (i in 0 until node.length()) walk(node.opt(i))
                    else -> Unit
                }
            }
            if (trimmed.startsWith("[")) {
                val array = JSONArray(trimmed)
                walk(array)
                array.toString()
            } else {
                val obj = JSONObject(trimmed)
                walk(obj)
                obj.toString()
            }
        }.getOrDefault(raw)
    }

    private suspend fun replaceRoomData(
        snapshot: UserDataSnapshot,
        profileApiKey: String,
        conflictIds: List<Long>
    ) {
        val exercises = snapshot.exercises.map(BackupMapper::exerciseFromDto)
        val sessions = snapshot.sessions.map(BackupMapper::sessionFromDto)
        val sets = snapshot.sets.map(BackupMapper::setFromDto)
        val routines = snapshot.routines.map(BackupMapper::routineFromDto)
        val scheduleDays = snapshot.scheduleDays.map(BackupMapper::scheduleDayFromDto)
        val schedules = snapshot.schedules.map(BackupMapper::scheduleFromDto)
        val scheduleSlots = snapshot.scheduleSlots.map(BackupMapper::scheduleSlotFromDto)
        val weights = snapshot.bodyWeightLogs.map(BackupMapper::weightLogFromDto)
        val chats = snapshot.chatSessions.map(BackupMapper::chatSessionFromDto)
        val messages = snapshot.chatMessages.map(BackupMapper::chatMessageFromDto)
        val summaries = snapshot.geminiSummaries.map(BackupMapper::geminiSummaryFromDto)
        val workoutSummaries = snapshot.workoutSummaries.map(BackupMapper::workoutSummaryFromDto)
        val profile = snapshot.roomProfile?.let {
            UserProfile(
                id = 1,
                name = it.name,
                heightCm = it.heightCm,
                currentWeightKg = it.currentWeightKg,
                targetWeightKg = it.targetWeightKg,
                age = it.age,
                preferredUnit = it.preferredUnit,
                fitnessLevel = it.fitnessLevel,
                // 08-007: no credential lives on the profile row any more; the destination
                // device's key is re-attached to the DataStore slot after the transaction.
            )
        }

        // 18-006: an archive without a profile must not delete the destination athlete. Keep the
        // current profile row (with the destination's own key) when the import carries none.
        val preservedProfile = if (profile == null) {
            db.userProfileDao().getProfileDirect()
        } else {
            null
        }

        db.withTransaction {
            db.workoutDao().deleteAllSets()
            db.workoutDao().deleteAllSessions()
            db.savedRoutineDao().deleteAllRoutines()
            db.scheduleDao().deleteAllScheduleDays()
            db.schedulePlanDao().deleteAllScheduleSlots()
            db.schedulePlanDao().deleteAllSchedules()
            db.bodyWeightDao().deleteAllWeightLogs()
            db.chatDao().deleteAllMessages()
            db.chatDao().deleteAllSessions()
            db.geminiSummaryDao().deleteAllSummaries()
            db.workoutAiSummaryDao().deleteAll()
            db.userProfileDao().deleteAllProfiles()
            db.exerciseDao().deleteAllUserExercises()
            if (conflictIds.isNotEmpty()) db.exerciseDao().deleteByIds(conflictIds)

            (profile ?: preservedProfile)?.let { db.userProfileDao().insertOrUpdate(it) }
            if (routines.isNotEmpty()) db.savedRoutineDao().insertRoutines(routines)
            if (schedules.isNotEmpty()) db.schedulePlanDao().insertSchedules(schedules)
            if (scheduleSlots.isNotEmpty()) db.schedulePlanDao().insertDays(scheduleSlots)
            if (exercises.isNotEmpty()) db.exerciseDao().upsertAll(exercises)
            if (sessions.isNotEmpty()) db.workoutDao().insertSessions(sessions)
            if (sets.isNotEmpty()) db.workoutDao().insertSets(sets)
            if (scheduleDays.isNotEmpty()) db.scheduleDao().insertScheduleDays(scheduleDays)
            if (weights.isNotEmpty()) db.bodyWeightDao().insertWeightLogs(weights)
            if (chats.isNotEmpty()) db.chatDao().insertSessions(chats)
            if (messages.isNotEmpty()) db.chatDao().insertMessages(messages)
            if (summaries.isNotEmpty()) db.geminiSummaryDao().insertSummaries(summaries)
            if (workoutSummaries.isNotEmpty()) db.workoutAiSummaryDao().insertAll(workoutSummaries)
        }
        // 08-007: re-attach the destination device's own credential (never from the archive)
        // to the encrypted DataStore slot after the Room transaction commits.
        if (profileApiKey.isNotBlank()) {
            userPreferences.saveGeminiApiKey(profileApiKey)
        }
    }

    private suspend fun verifyImport(
        imported: UserDataSnapshot,
        destinationProfileKey: String,
        widgetPhotoPath: String?,
        skipPlanComparison: Boolean = false
    ) {
        val room = db.withTransaction {
            RoomPart(
                profile = db.userProfileDao().getProfileDirect(),
                exercises = db.exerciseDao().getAllExercisesList(),
                sessions = db.workoutDao().getAllSessionsOnce(),
                // Repair superset tags before validation/export: deleting one partner's sets
                // can leave a singleton group in the DB, which the strict validator would
                // otherwise (wrongly) treat as fatal backup corruption. Same repair the
                // workout screens apply in memory via SupersetRules.normalizeSets.
                sets = SupersetRules.normalizeSets(db.workoutDao().getAllSets()),
                routines = db.savedRoutineDao().getAllRoutinesOnce(),
                scheduleDays = db.scheduleDao().getAllScheduleDaysOnce(),
                schedules = db.schedulePlanDao().getAllSchedulesOnce(),
                scheduleSlots = db.schedulePlanDao().getAllScheduleSlotsOnce(),
                bodyWeightLogs = db.bodyWeightDao().getAllWeightLogsOnce(),
                chatSessions = db.chatDao().getAllSessionsOnce(),
                chatMessages = db.chatDao().getAllMessagesOnce(),
                geminiSummaries = db.geminiSummaryDao().getAllSummariesOnce(),
                workoutSummaries = db.workoutAiSummaryDao().getAllSummariesOnce()
            )
        }

        fun mismatch(labelResId: Int): Nothing = throw BackupException(
            display(R.string.data_err_restore_mismatch, display(labelResId)),
            BackupErrorCode.INVALID_DATA
        )

        val expectedSessions = imported.sessions.map(BackupMapper::sessionFromDto).sortedBy { it.id }
        if (room.sessions.sortedBy { it.id } != expectedSessions) mismatch(R.string.data_label_workout_history)
        val expectedSets = imported.sets.map(BackupMapper::setFromDto).sortedBy { it.id }
        if (room.sets.sortedBy { it.id } != expectedSets) mismatch(R.string.data_label_logged_sets)
        if (!skipPlanComparison) {
            val expectedRoutines = imported.routines.map(BackupMapper::routineFromDto).sortedBy { it.id }
            if (room.routines.sortedBy { it.id } != expectedRoutines) mismatch(R.string.data_label_routines)
            val expectedSchedule = imported.scheduleDays.map(BackupMapper::scheduleDayFromDto).sortedBy { it.dateStart }
            if (room.scheduleDays.sortedBy { it.dateStart } != expectedSchedule) mismatch(R.string.data_label_schedule)
            val expectedSchedules = imported.schedules.map(BackupMapper::scheduleFromDto).sortedBy { it.id }
            if (room.schedules.sortedBy { it.id } != expectedSchedules) mismatch(R.string.data_label_schedules)
            val expectedSlots = imported.scheduleSlots.map(BackupMapper::scheduleSlotFromDto)
                .sortedWith(compareBy({ it.scheduleId }, { it.weekday }))
            if (room.scheduleSlots.sortedWith(compareBy({ it.scheduleId }, { it.weekday })) != expectedSlots) {
                mismatch(R.string.data_label_schedule_days)
            }
        }
        val expectedWeights = imported.bodyWeightLogs.map(BackupMapper::weightLogFromDto).sortedBy { it.id }
        if (room.bodyWeightLogs.sortedBy { it.id } != expectedWeights) mismatch(R.string.data_label_weigh_ins)
        val expectedChats = imported.chatSessions.map(BackupMapper::chatSessionFromDto).sortedBy { it.id }
        if (room.chatSessions.sortedBy { it.id } != expectedChats) mismatch(R.string.data_label_ai_conversations)
        val expectedMessages = imported.chatMessages
            .map(BackupMapper::chatMessageFromDto)
            .sortedWith(compareBy({ it.sessionId }, { it.timestamp }, { it.id }))
        if (room.chatMessages != expectedMessages) mismatch(R.string.data_label_ai_messages)
        val expectedSummaries = imported.geminiSummaries.map(BackupMapper::geminiSummaryFromDto).sortedBy { it.id }
        if (room.geminiSummaries.sortedBy { it.id } != expectedSummaries) mismatch(R.string.data_label_saved_ai_summaries)
        val expectedWorkoutSummaries = imported.workoutSummaries
            .map(BackupMapper::workoutSummaryFromDto)
            .sortedBy { it.id }
        if (room.workoutSummaries.sortedBy { it.id } != expectedWorkoutSummaries) {
            mismatch(R.string.data_label_post_workout_summaries)
        }

        val expectedProfile = imported.roomProfile?.let {
            UserProfile(
                id = 1,
                name = it.name,
                heightCm = it.heightCm,
                currentWeightKg = it.currentWeightKg,
                targetWeightKg = it.targetWeightKg,
                age = it.age,
                preferredUnit = it.preferredUnit,
                fitnessLevel = it.fitnessLevel
            )
        } ?: room.profile
        if (room.profile != expectedProfile) mismatch(R.string.data_label_profile)

        val expectedExercises = imported.exercises.map(BackupMapper::exerciseFromDto).sortedBy { it.id }
        val actualExercises = room.exercises
            .asSequence()
            .filter { it.isCustom || it.isAiGenerated || it.id in imported.editedLibraryExerciseIds }
            .sortedBy { it.id }
            .toList()
        if (actualExercises != expectedExercises) mismatch(R.string.data_label_custom_exercise_library)

        val prefs = preferences.readSnapshot()
        if (prefs.dataStoreProfile != imported.dataStoreProfile) mismatch(R.string.data_label_profile_preferences)
        if (prefs.preferences != imported.preferences) mismatch(R.string.data_label_preferences)
        val expectedPhotoPresent = imported.widgetPhoto != null
        // Hidden widget ids are a set; an older archive may store a different iteration order.
        if (prefs.dashboard.widgetOrder != imported.dashboard.widgetOrder ||
            prefs.dashboard.hiddenWidgetIds?.sorted() != imported.dashboard.hiddenWidgetIds?.sorted() ||
            prefs.dashboard.weeklyGoal != imported.dashboard.weeklyGoal ||
            prefs.dashboard.photoPresent != expectedPhotoPresent
        ) {
            mismatch(R.string.data_label_home_dashboard_configuration)
        }
        if (!widgetPhotoPath.isNullOrBlank() && !WidgetPhotoStore.isUsable(widgetPhotoPath)) {
            mismatch(R.string.data_label_home_photo)
        }
        if (widgetPhotoPath.isNullOrBlank() && prefs.widgetPhotoPath.isNotBlank()) {
            mismatch(R.string.data_label_home_photo_reference)
        }
    }

    private suspend fun rollbackAfterFailure(
        rollback: UserDataSnapshot,
        destinationProfileKey: String,
        trackerChanged: Boolean,
        databaseChanged: Boolean,
        stagedWidgetPhoto: String?,
        preferencesChanged: Boolean
    ): Boolean = withContext(NonCancellable) {
        var allSucceeded = true
        var rollbackPhotoPath = rollback.widgetPhotoPathOrNull()
        if (preferencesChanged) {
            // Restage the captured bytes so prefs never point at a deleted photo (19-006).
            rollback.widgetPhoto?.let { photo ->
                try {
                    rollbackPhotoPath = preferences.stageWidgetPhoto(photo) ?: rollbackPhotoPath
                } catch (rollbackFailure: Exception) {
                    allSucceeded = false
                }
            }
            try {
                preferences.apply(
                    profile = rollback.dataStoreProfile,
                    preferences = rollback.preferences,
                    dashboard = rollback.dashboard,
                    widgetPhotoPath = rollbackPhotoPath
                )
            } catch (rollbackFailure: Exception) {
                allSucceeded = false
            }
        }
        if (stagedWidgetPhoto != null && stagedWidgetPhoto != rollbackPhotoPath) {
            runCatching { File(stagedWidgetPhoto).delete() }
        }
        if (trackerChanged) {
            try {
                preferences.writeEditedLibraryExerciseIds(rollback.editedLibraryExerciseIds)
            } catch (rollbackFailure: Exception) {
                allSucceeded = false
            }
        }
        if (databaseChanged) {
            try {
                val conflicts = findLibraryNameConflicts(
                    db.exerciseDao().getAllExercisesList(),
                    rollback
                )
                replaceRoomData(rollback, destinationProfileKey, conflicts)
                DatasetSeeder.seedFresh(context, db.exerciseDao())
            } catch (rollbackFailure: Exception) {
                allSucceeded = false
            }
        }
        allSucceeded
    }

    private fun UserDataSnapshot.withoutCustomEndpointAcknowledgement(): UserDataSnapshot {
        val ai = preferences.ai ?: return this
        if (ai.customAcknowledgedEndpoint == null) return this
        return copy(preferences = preferences.copy(ai = ai.copy(customAcknowledgedEndpoint = null)))
    }

    private suspend fun verifyLegacyPlanMigration(imported: UserDataSnapshot) {
        val legacyRoutines = imported.routines.filter { it.modelVersion == 0 }
        if (legacyRoutines.isEmpty()) return
        val schedules = db.schedulePlanDao().getAllSchedulesOnce()
        val slots = db.schedulePlanDao().getAllScheduleSlotsOnce()
        fun mismatch(): Nothing = throw BackupException(
            display(R.string.data_err_restore_mismatch, display(R.string.data_label_routines)),
            BackupErrorCode.INVALID_DATA
        )
        for (legacy in legacyRoutines) {
            val schedule = schedules.firstOrNull { it.legacyRoutineId == legacy.id } ?: mismatch()
            val content = legacy.exercisesJson.trim()
            if (content.isNotEmpty() && content != "[]") {
                val hasWorkout = slots.any { it.scheduleId == schedule.id && it.routineId != null }
                if (!hasWorkout) mismatch()
            }
        }
        val activeRoutineId = imported.preferences.activeRoutineId ?: 0L
        if (activeRoutineId in legacyRoutines.map { it.id } &&
            db.schedulePlanDao().getByLegacyRoutineId(activeRoutineId) == null
        ) {
            mismatch()
        }
    }

    private fun UserDataSnapshot.widgetPhotoPathOrNull(): String? = widgetPhotoPath

    private data class RoomPart(
        val profile: UserProfile?,
        val exercises: List<Exercise>,
        val sessions: List<WorkoutSession>,
        val sets: List<LoggedSet>,
        val routines: List<SavedRoutine>,
        val scheduleDays: List<ScheduledWorkoutDay>,
        val schedules: List<SchedulePlan>,
        val scheduleSlots: List<ScheduleDaySlot>,
        val bodyWeightLogs: List<BodyWeightLog>,
        val chatSessions: List<ChatSession>,
        val chatMessages: List<ChatMessageEntity>,
        val geminiSummaries: List<GeminiSummary>,
        val workoutSummaries: List<com.example.data.model.WorkoutAiSummary> = emptyList()
    )

    companion object {
        private const val RESTORE_JOURNAL_NAME = "pending_restore_rollback.ironpulse"

        // 05-008: shared with PlanController's schedule materialization, which must not write
        // restored rows from a pre-import capture while an import is verifying them.
        val operationMutex = Mutex()

        fun isoUtc(epochMillis: Long): String =
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(epochMillis))

        fun suggestedFileName(epochMillis: Long): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getDefault()
            }.let { formatter -> "IronPulse_Backup_${formatter.format(Date(epochMillis))}.${BackupFormat.EXTENSION}" }
    }
}
