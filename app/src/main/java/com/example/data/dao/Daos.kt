package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Update
import androidx.room.Upsert
import com.example.data.model.BodyWeightLog
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ChatSession
import com.example.data.model.Exercise
import com.example.data.model.ExerciseTranslation
import com.example.data.model.GeminiSummary
import com.example.data.model.LoggedSet
import com.example.data.model.SavedRoutine
import com.example.data.model.ScheduleDaySlot
import com.example.data.model.SchedulePlan
import com.example.data.model.ScheduledWorkoutDay
import com.example.data.model.SessionWithSets
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutAiSummary
import com.example.data.model.WorkoutSession
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY name ASC")
    fun getAllExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises WHERE category = :category ORDER BY name ASC")
    fun getExercisesByCategory(category: String): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises WHERE name LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchExercises(query: String): Flow<List<Exercise>>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun getCount(): Int

    /** Exercises the user typed themselves (custom, but not registered by the AI parser). */
    @Query("SELECT * FROM exercises WHERE isCustom = 1 AND isAiGenerated = 0 ORDER BY name ASC")
    fun getUserCreatedExercises(): Flow<List<Exercise>>

    /** Exercises the AI parser registered on its own (the "ai_generated" search flag). */
    @Query("SELECT * FROM exercises WHERE isAiGenerated = 1 ORDER BY name ASC")
    fun getAiGeneratedExercises(): Flow<List<Exercise>>

    /** Every exercise the user is allowed to edit or delete (their own + the AI generated ones). */
    @Query("SELECT * FROM exercises WHERE id = :id AND (isCustom = 1 OR isAiGenerated = 1) LIMIT 1")
    suspend fun getEditableExerciseById(id: Long): Exercise?

    /** Kept for the user owned exercises only, see [getEditableExerciseById]. */
    @Query("SELECT * FROM exercises WHERE id = :id AND isCustom = 1 AND isAiGenerated = 0 LIMIT 1")
    suspend fun getUserCreatedExerciseById(id: Long): Exercise?

    @Query("SELECT name FROM exercises")
    suspend fun getAllExerciseNames(): List<String>

    /** Every exercise row, used by the dataset seeder to decide what to insert or update. */
    @Query("SELECT * FROM exercises")
    suspend fun getAllExercisesList(): List<Exercise>

    /** Every row for the given stable ids, used to verify a restored backup. */
    @Query("SELECT * FROM exercises WHERE id IN (:ids)")
    suspend fun getExercisesByIds(ids: List<Long>): List<Exercise>

    /** Every exercise the athlete owns, whichever way it was created. */
    @Query("DELETE FROM exercises WHERE isCustom = 1 OR isAiGenerated = 1")
    suspend fun deleteAllUserExercises()

    /** Deletes specific rows, used to remove a destination library row a restored custom exercise replaces. */
    @Query("DELETE FROM exercises WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    /** Restores rows with their original identifiers, used only by the backup importer. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(exercises: List<Exercise>)

    /** Finds an exercise by its stable row id. Used by the AI tool layer. */
    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getExerciseById(id: Long): Exercise?

    /** Finds an exercise by its dataset record id, or null when it was never imported. */
    @Query("SELECT * FROM exercises WHERE sourceId = :sourceId ORDER BY id ASC LIMIT 1")
    suspend fun getExerciseBySourceId(sourceId: String): Exercise?

    /** Finds an exercise by name (case insensitive), or null. */
    @Query("SELECT * FROM exercises WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getExerciseByName(name: String): Exercise?

    @Query("UPDATE logged_sets SET exerciseId = :survivorId WHERE exerciseId = :duplicateId")
    suspend fun repointLoggedSetsToExercise(survivorId: Long, duplicateId: Long): Int

    /**
     * Merges case/space-variant duplicate exercises into one survivor per normalized name.
     *
     * The survivor prefers a user-created row, then an AI-generated row, then any row carrying
     * user edits or media; ties keep the lowest id, matching the old MIN(id) behaviour. Logged
     * sets are repointed to the survivor before each duplicate is deleted, so history never
     * dangles on a deleted id.
     *
     * @return the number of duplicate rows deleted.
     */
    @androidx.room.Transaction
    suspend fun deduplicateByName(): Int {
        val groups = getAllExercisesList().groupBy { it.name.trim().lowercase(Locale.ROOT) }
        var deleted = 0
        for (group in groups.values) {
            if (group.size < 2) continue
            val survivor = group.maxWithOrNull(
                compareBy<Exercise> { exercise ->
                    when {
                        exercise.isUserCreated -> 2
                        exercise.isAiGenerated -> 1
                        else -> 0
                    }
                }.thenBy { it.customMediaUri.isNotBlank() }
                    .thenBy { it.description.isNotBlank() }
                    .thenBy { it.instructions.isNotBlank() }
                    .thenBy { it.supportedFields.isNotBlank() }
                    .thenByDescending { it.id }
            ) ?: continue
            for (duplicate in group) {
                if (duplicate.id == survivor.id) continue
                repointLoggedSetsToExercise(survivor.id, duplicate.id)
                deleteByIds(listOf(duplicate.id))
                deleted++
            }
        }
        return deleted
    }

    @Query("DELETE FROM exercises WHERE name IN (:names)")
    suspend fun deleteByNames(names: List<String>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(exercises: List<Exercise>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(exercise: Exercise): Long

    @Query("UPDATE exercises SET exerciseType = :exerciseType WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))")
    suspend fun updateExerciseType(name: String, exerciseType: String)

    @Query(
        """
        UPDATE exercises
        SET exerciseType = CASE
            WHEN EXISTS (
                SELECT 1 FROM logged_sets s
                WHERE LOWER(TRIM(s.exerciseName)) = LOWER(TRIM(exercises.name))
                  AND s.holdDurationSeconds > 0
            ) AND NOT EXISTS (
                SELECT 1 FROM logged_sets s
                WHERE LOWER(TRIM(s.exerciseName)) = LOWER(TRIM(exercises.name))
                  AND s.reps > 0
            ) THEN 'PURE_BODYWEIGHT'
            ELSE 'ADDED_WEIGHT'
        END
        WHERE isCustom = 1
          AND TRIM(supportedFields) = ''
          AND exerciseType = 'STANDARD_WEIGHT'
          AND LOWER(TRIM(equipment)) = 'bodyweight'
          AND EXISTS (
              SELECT 1 FROM logged_sets s
              WHERE LOWER(TRIM(s.exerciseName)) = LOWER(TRIM(exercises.name))
          )
          AND NOT EXISTS (
              SELECT 1 FROM logged_sets s
              WHERE LOWER(TRIM(s.exerciseName)) = LOWER(TRIM(exercises.name))
                AND (s.weight > 0 OR s.addedWeight > 0)
          )
        """
    )
    suspend fun retagCustomBodyweightExercises(): Int

    /** Every distinct exercise name currently stored, used by the AI parser prompts. */
    @Query("SELECT name FROM exercises ORDER BY name ASC")
    suspend fun getCatalogNames(): List<String>

    /** The library names the athlete already has history for, used to bias the AI parser. */
    @Query("SELECT DISTINCT exerciseName FROM logged_sets ORDER BY exerciseName ASC")
    suspend fun getLoggedExerciseNames(): List<String>

    /**
     * Updates an exercise the user owns (created themselves) or that the AI parser registered.
     * The guard makes it impossible to ever modify a built-in IronPulse library exercise,
     * no matter what the UI sends.
     * @return number of updated rows (0 when the exercise belongs to the built-in library).
     */
    @Query(
        """
        UPDATE exercises
        SET name = :name, category = :category, exerciseType = :exerciseType,
            equipment = :equipment, description = :description,
            instructions = :instructions, bodyPart = :bodyPart, target = :target,
            secondaryMuscles = :secondaryMuscles, supportedFields = :supportedFields
        WHERE id = :id AND (isCustom = 1 OR isAiGenerated = 1)
        """
    )
    suspend fun updateEditableExercise(
        id: Long,
        name: String,
        category: String,
        exerciseType: String,
        equipment: String,
        description: String,
        instructions: String,
        bodyPart: String,
        target: String,
        secondaryMuscles: String,
        supportedFields: String
    ): Int

    /**
     * Full update of a catalog row, with no ownership guard.
     *
     * This exists because the shipped library is not always right, and an athlete who can see a
     * mistake on the detail screen had no way to fix it. Every field the editor offers is written
     * here, including the ones the guarded query above leaves alone, so a mislabelled exercise can be
     * corrected completely rather than partially.
     *
     * The guard is deliberately absent and the confirmation it requires lives in the UI: a guarded
     * query would make the library permanently immutable, which is the bug. The row id is never
     * touched, so logged sets keep pointing at the same exercise.
     *
     * @return number of updated rows (1 on success, 0 if the row vanished concurrently).
     */
    @Query(
        """
        UPDATE exercises
        SET name = :name, category = :category, exerciseType = :exerciseType,
            equipment = :equipment, description = :description,
            instructions = :instructions, bodyPart = :bodyPart, target = :target,
            secondaryMuscles = :secondaryMuscles, supportedFields = :supportedFields
        WHERE id = :id
        """
    )
    suspend fun updateLibraryExercise(
        id: Long,
        name: String,
        category: String,
        exerciseType: String,
        equipment: String,
        description: String,
        instructions: String,
        bodyPart: String,
        target: String,
        secondaryMuscles: String,
        supportedFields: String
    ): Int

    /**
     * Rewrites history after a rename: logged sets keep their recorded type, but the name (and
     * id) snapshot follows the exercise, and routine items are renamed in place. Without this a
     * rename splits name-keyed history between the old and new names.
     */
    @Query("UPDATE logged_sets SET exerciseName = :newName, exerciseId = :exerciseId WHERE LOWER(TRIM(exerciseName)) = LOWER(TRIM(:oldName))")
    suspend fun renameLoggedSetsForExercise(oldName: String, newName: String, exerciseId: Long): Int

    @Query("SELECT * FROM saved_routines ORDER BY createdAt DESC")
    suspend fun getRoutinesForExerciseRename(): List<SavedRoutine>

    @Query("UPDATE saved_routines SET exercisesJson = :exercisesJson WHERE id = :id")
    suspend fun updateRoutineExercisesJson(id: Long, exercisesJson: String): Int

    suspend fun renameHistoryAfterExerciseRename(oldName: String, newName: String, exerciseId: Long) {
        renameLoggedSetsForExercise(oldName, newName, exerciseId)
        for (routine in getRoutinesForExerciseRename()) {
            val rewritten = rewriteRoutineExerciseNames(
                routine.exercisesJson, oldName, newName, exerciseId
            )
            if (rewritten != null && rewritten != routine.exercisesJson) {
                updateRoutineExercisesJson(routine.id, rewritten)
            }
        }
    }

    /** [updateEditableExercise] plus the history rename, in one transaction. */
    @androidx.room.Transaction
    suspend fun updateEditableExerciseWithHistoryRename(
        id: Long,
        name: String,
        category: String,
        exerciseType: String,
        equipment: String,
        description: String,
        instructions: String,
        bodyPart: String,
        target: String,
        secondaryMuscles: String,
        supportedFields: String
    ): Boolean {
        val oldName = getExerciseById(id)?.name
        val updated = updateEditableExercise(
            id, name, category, exerciseType, equipment, description,
            instructions, bodyPart, target, secondaryMuscles, supportedFields
        ) > 0
        if (updated && oldName != null && oldName != name) {
            renameHistoryAfterExerciseRename(oldName, name, id)
        }
        return updated
    }

    /** [updateLibraryExercise] plus the history rename, in one transaction. */
    @androidx.room.Transaction
    suspend fun updateLibraryExerciseWithHistoryRename(
        id: Long,
        name: String,
        category: String,
        exerciseType: String,
        equipment: String,
        description: String,
        instructions: String,
        bodyPart: String,
        target: String,
        secondaryMuscles: String,
        supportedFields: String
    ): Boolean {
        val oldName = getExerciseById(id)?.name
        val updated = updateLibraryExercise(
            id, name, category, exerciseType, equipment, description,
            instructions, bodyPart, target, secondaryMuscles, supportedFields
        ) > 0
        if (updated && oldName != null && oldName != name) {
            renameHistoryAfterExerciseRename(oldName, name, id)
        }
        return updated
    }

    /**
     * Sets or clears the photo / video the athlete attached to one of their own exercises.
     *
     * Guarded on ownership, like every other edit. The dataset rows are locked, so this can never
     * repoint a shipped exercise at local media (which the next catalog reseed would overwrite
     * anyway).
     *
     * @return number of updated rows (0 for a library exercise).
     */
    @Query(
        """
        UPDATE exercises
        SET customMediaUri = :uri, customMediaIsVideo = :isVideo
        WHERE id = :id AND (isCustom = 1 OR isAiGenerated = 1)
        """
    )
    suspend fun updateEditableMedia(id: Long, uri: String, isVideo: Boolean): Int

    /** Deletes an exercise the user owns or the AI registered (guarded, see updateEditableExercise). */
    @Query("DELETE FROM exercises WHERE id = :id AND (isCustom = 1 OR isAiGenerated = 1)")
    suspend fun deleteEditableExercise(id: Long): Int

    /**
     * Deletes every exercise the athlete created by hand.
     *
     * Part of "Revert to original database". The library rows are restored in place by the seeder, so
     * the row ids survive; these rows are the athlete's own and have no dataset record to restore.
     *
     * Logged sets are untouched by design: history is stored against exercise names, not ids, so a
     * deleted exercise's history stays readable rather than vanishing with the row.
     */
    @Query("DELETE FROM exercises WHERE isCustom = 1 AND isAiGenerated = 0")
    suspend fun deleteUserCreatedExercises(): Int

    /** Deletes every exercise the AI parser registered. Same reasoning as [deleteUserCreatedExercises]. */
    @Query("DELETE FROM exercises WHERE isCustom = 1 AND isAiGenerated = 1")
    suspend fun deleteAiCreatedExercises(): Int

    /** How many library rows exist, used to report what a revert restored. */
    @Query("SELECT COUNT(*) FROM exercises WHERE isCustom = 0 AND isAiGenerated = 0")
    suspend fun libraryExerciseCount(): Int

    /** How many rows the athlete created by hand, for the same report. */
    @Query("SELECT COUNT(*) FROM exercises WHERE isCustom = 1 AND isAiGenerated = 0")
    suspend fun userCreatedExerciseCount(): Int

    /** How many rows the AI parser registered, for the same report. */
    @Query("SELECT COUNT(*) FROM exercises WHERE isCustom = 1 AND isAiGenerated = 1")
    suspend fun aiCreatedExerciseCount(): Int

    /**
     * Flags an exercise as AI generated. Used to mark the exercises that older app versions
     * already stored without a flag, so the "ai_generated" search also finds them.
     * @return number of updated rows.
     */
    @Query(
        """
        UPDATE exercises
        SET isAiGenerated = 1
        WHERE id = :id AND isCustom = 0 AND isAiGenerated = 0
        """
    )
    suspend fun markAsAiGenerated(id: Long): Int

    /**
     * Refreshes the static catalog fields of a non custom exercise during a dataset reseed.
     * The row id is never touched, so logged sets keep pointing at the same exercise.
     * @return number of updated rows (0 when the exercise is custom and must be left alone).
     */
    @Query(
        """
        UPDATE exercises
        SET name = :name, category = :category, bodyPart = :bodyPart, target = :target,
            secondaryMuscles = :secondaryMuscles, exerciseType = :exerciseType,
            instructions = :instructions, equipment = :equipment, mediaPath = :mediaPath,
            sourceId = :sourceId, sourceIdKey = CASE WHEN :sourceId = '' THEN NULL ELSE :sourceId END, supportedFields = :supportedFields
        WHERE id = :id AND isCustom = 0 AND isAiGenerated = 0
        """
    )
    suspend fun updateDatasetExercise(
        id: Long,
        name: String,
        category: String,
        bodyPart: String,
        target: String,
        secondaryMuscles: String,
        exerciseType: String,
        instructions: String,
        equipment: String,
        mediaPath: String,
        sourceId: String,
        supportedFields: String
    ): Int

    /**
     * Applies a whole dataset reseed in one transaction.
     *
     * Atomicity matters: the catalog is observed live by the exercise list, so inserting row by
     * row would publish a half filled catalog several times over and the UI would show a partial
     * library that then silently grows. One transaction means observers only ever see the old
     * catalog or the complete new one.
     */
    @androidx.room.Transaction
    suspend fun applyDatasetPlan(inserts: List<Exercise>, updates: List<DatasetExerciseUpdate>) {
        if (inserts.isNotEmpty()) insertAll(inserts)
        for (u in updates) {
            val affected = updateDatasetExercise(
                id = u.id,
                name = u.name,
                category = u.category,
                bodyPart = u.bodyPart,
                target = u.target,
                secondaryMuscles = u.secondaryMuscles,
                exerciseType = u.exerciseType,
                instructions = u.instructions,
                equipment = u.equipment,
                mediaPath = u.mediaPath,
                sourceId = u.sourceId,
                supportedFields = u.supportedFields
            )
            if (affected == 0) {
                throw IllegalStateException("Dataset update dropped for exercise id=${u.id}")
            }
        }
    }
}

/**
 * Renames one exercise inside stored routine JSON, touching only matching items.
 *
 * Handles the current flat array and the legacy {"days": [...]} object; anything else
 * (including prose legacy formats) is left untouched and reports null.
 */
private fun rewriteRoutineExerciseNames(
    raw: String,
    oldName: String,
    newName: String,
    exerciseId: Long
): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val oldKey = oldName.trim().lowercase(Locale.ROOT)
    var changed = false

    fun rewriteObject(obj: JSONObject) {
        val itemName = obj.optString("name").ifBlank { obj.optString("exerciseName") }
        val matchesId = exerciseId > 0L && obj.optLong("id", 0L) == exerciseId
        val matchesName = itemName.isNotBlank() &&
            itemName.trim().lowercase(Locale.ROOT) == oldKey
        if (!matchesId && !matchesName) return
        obj.put("name", newName)
        if (obj.has("exerciseName")) obj.put("exerciseName", newName)
        if (obj.has("id")) obj.put("id", exerciseId)
        changed = true
    }

    return try {
        when {
            trimmed.startsWith("[") -> {
                val array = JSONArray(trimmed)
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.let { rewriteObject(it) }
                }
                if (changed) array.toString() else null
            }
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                val days = root.optJSONArray("days") ?: return null
                for (d in 0 until days.length()) {
                    val exercises = days.optJSONObject(d)?.optJSONArray("exercises") ?: continue
                    for (i in 0 until exercises.length()) {
                        exercises.optJSONObject(i)?.let { rewriteObject(it) }
                    }
                }
                if (changed) root.toString() else null
            }
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

/** One row of [ExerciseDao.applyDatasetPlan], carrying the existing id it updates in place. */
data class DatasetExerciseUpdate(
    val id: Long,
    val name: String,
    val category: String,
    val bodyPart: String,
    val target: String,
    val secondaryMuscles: String,
    val exerciseType: String,
    val instructions: String,
    val equipment: String,
    val mediaPath: String,
    val sourceId: String,
    val supportedFields: String
)

/**
 * Additive display translations for the built-in exercise catalog.
 *
 * Every query is keyed by the dataset [Exercise.sourceId], never by the auto-generated
 * [Exercise.id], so translations survive reseeds, restores and backup imports. The
 * canonical English row and every history snapshot stay untouched; a locale with no
 * row here simply falls back field by field in the display resolver.
 */
@Dao
interface ExerciseTranslationDao {
    /** Every translated row for one locale, observed live, in stable dataset order. */
    @Query("SELECT * FROM exercise_translations WHERE locale = :locale ORDER BY sourceId ASC")
    fun observeTranslations(locale: String): Flow<List<ExerciseTranslation>>

    /** One translated row, or null when that exercise has no text for the locale. */
    @Query("SELECT * FROM exercise_translations WHERE sourceId = :sourceId AND locale = :locale LIMIT 1")
    suspend fun getTranslation(sourceId: String, locale: String): ExerciseTranslation?

    /**
     * Inserts new rows and replaces existing ones sharing the (sourceId, locale) key.
     * Re-importing a locale is therefore idempotent, and a changed translation
     * overwrites the stale row without duplicating it or touching any other locale.
     */
    @Upsert
    suspend fun upsertTranslations(translations: List<ExerciseTranslation>)

    /** Removes every translated row for a locale, e.g. when it is re-imported from scratch. */
    @Query("DELETE FROM exercise_translations WHERE locale = :locale")
    suspend fun deleteTranslationsForLocale(locale: String)

    /** Atomic locale replacement (13-010): delete + upsert in one transaction. */
    @androidx.room.Transaction
    suspend fun replaceTranslationsForLocale(locale: String, translations: List<ExerciseTranslation>) {
        deleteTranslationsForLocale(locale)
        upsertTranslations(translations)
    }

    /** How many exercises have text for a locale; 0 means fall back entirely to English. */
    @Query("SELECT COUNT(*) FROM exercise_translations WHERE locale = :locale")
    suspend fun countTranslationsForLocale(locale: String): Int
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<WorkoutSession>>

    /** One consistent session snapshot for the backup exporter. */
    @Query("SELECT * FROM workout_sessions ORDER BY id ASC")
    suspend fun getAllSessionsOnce(): List<WorkoutSession>

    /** Completed sessions with their sets, for AI query tools and workout widgets. */
    @androidx.room.Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY startTime ASC")
    suspend fun getAllSessionsWithSetsOnce(): List<SessionWithSets>

    /** Bounded history window for AI query tools (16-005): newest first, caller pages via offset. */
    @androidx.room.Transaction
    @Query(
        "SELECT * FROM workout_sessions WHERE startTime >= :fromMillis AND startTime <= :toMillis " +
            "ORDER BY startTime DESC LIMIT :limit OFFSET :offset"
    )
    suspend fun getSessionsWithSetsInRange(fromMillis: Long, toMillis: Long, limit: Int, offset: Int): List<SessionWithSets>

    @androidx.room.Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionWithSetsOnce(id: Long): SessionWithSets?

    /** Restores sessions with their original identifiers. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<WorkoutSession>)

    /** Every logged set, used to recompute the athlete's benchmark personal records. */
    @Query("SELECT * FROM logged_sets")
    suspend fun getAllSets(): List<LoggedSet>

    /**
     * Every session with its sets.
     *
     * The activity heat map sums the training time and the lifted volume per day from this, so it
     * never needs a second query per session.
     */
    @androidx.room.Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY startTime DESC")
    fun getAllSessionsWithSets(): Flow<List<SessionWithSets>>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): WorkoutSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSession): Long

    /**
     * Saves a finished workout and its sets atomically. Superset and drop-set relationships span
     * rows, so a crash between the two inserts must not leave a session without its sets.
     */
    @androidx.room.Transaction
    suspend fun insertSessionWithSets(session: WorkoutSession, sets: List<LoggedSet>): Long {
        val sessionId = insertSession(session)
        if (sets.isNotEmpty()) {
            insertSets(sets.map { it.copy(sessionId = sessionId) })
        }
        return sessionId
    }

    @Delete
    suspend fun deleteSession(session: WorkoutSession)

    /**
     * Deletes a workout session together with every logged set that belongs to it.
     * Without this, orphaned sets would keep showing up in the Progress page analytics.
     */
    @androidx.room.Transaction
    suspend fun deleteSessionWithSets(session: WorkoutSession) {
        deleteSetsBySessionId(session.id)
        deleteSession(session)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<LoggedSet>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: LoggedSet): Long

    @Update
    suspend fun updateSet(set: LoggedSet)

    @Delete
    suspend fun deleteSet(set: LoggedSet)

    @Delete
    suspend fun deleteSets(sets: List<LoggedSet>)

    @Query("DELETE FROM logged_sets WHERE id = :id")
    suspend fun deleteSetById(id: Long)

    @Query("DELETE FROM logged_sets WHERE sessionId = :sessionId")
    suspend fun deleteSetsBySessionId(sessionId: Long)

    @Query("DELETE FROM logged_sets")
    suspend fun deleteAllSets()

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAllSessions()

    @Query("DELETE FROM saved_routines")
    suspend fun deleteAllSavedRoutinesForWipe()

    @Query("DELETE FROM schedule_days")
    suspend fun deleteAllScheduleDaySlotsForWipe()

    @Query("DELETE FROM schedules")
    suspend fun deleteAllSchedulesForWipe()

    @Query("DELETE FROM scheduled_workout_days")
    suspend fun deleteAllScheduleDaysForWipe()

    @Query("DELETE FROM body_weight_logs")
    suspend fun deleteAllWeightLogsForWipe()

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllChatMessagesForWipe()

    @Query("DELETE FROM chat_sessions")
    suspend fun deleteAllChatSessionsForWipe()

    @Query("DELETE FROM gemini_summaries")
    suspend fun deleteAllGeminiSummariesForWipe()

    @Query("DELETE FROM workout_ai_summaries")
    suspend fun deleteAllWorkoutAiSummariesForWipe()

    @Query("DELETE FROM user_profile")
    suspend fun deleteAllProfilesForWipe()

    /**
     * Wipes every user-data table in one transaction, exercises untouched.
     *
     * The delete queries above live on the owning DAOs; they are repeated here because a Room
     * transaction can only be driven from one DAO, and "delete all data" must not half-complete.
     */
    @androidx.room.Transaction
    suspend fun deleteAllUserTables() {
        deleteAllSets()
        deleteAllSessions()
        deleteAllSavedRoutinesForWipe()
        deleteAllScheduleDaySlotsForWipe()
        deleteAllSchedulesForWipe()
        deleteAllScheduleDaysForWipe()
        deleteAllWeightLogsForWipe()
        deleteAllChatMessagesForWipe()
        deleteAllChatSessionsForWipe()
        deleteAllGeminiSummariesForWipe()
        deleteAllWorkoutAiSummariesForWipe()
        deleteAllProfilesForWipe()
    }

    @Query("SELECT * FROM logged_sets WHERE sessionId = :sessionId ORDER BY id ASC")
    fun getSetsForSession(sessionId: Long): Flow<List<LoggedSet>>

    @Query("SELECT * FROM logged_sets WHERE exerciseName = :exerciseName ORDER BY timestamp ASC")
    fun getSetsForExercise(exerciseName: String): Flow<List<LoggedSet>>

    /** Session membership for the History exercise filter; no set payload is needed there. */
    @Query("SELECT DISTINCT sessionId FROM logged_sets WHERE exerciseName = :exerciseName")
    fun getSessionIdsForExercise(exerciseName: String): Flow<List<Long>>

    @Query("SELECT * FROM logged_sets WHERE exerciseName = :exerciseName ORDER BY timestamp ASC, id ASC")
    suspend fun getSetsForExerciseList(exerciseName: String): List<LoggedSet>

    /**
     * One page of history by distinct local calendar day. Each page returns every set of the
     * selected days, ordered chronologically, instead of loading the entire exercise history.
     */
    @Query(
        """
        SELECT * FROM logged_sets
        WHERE exerciseName = :exerciseName
          AND date(timestamp / 1000, 'unixepoch', 'localtime') IN (
              SELECT date(timestamp / 1000, 'unixepoch', 'localtime')
              FROM logged_sets
              WHERE exerciseName = :exerciseName
              GROUP BY date(timestamp / 1000, 'unixepoch', 'localtime')
              ORDER BY date(timestamp / 1000, 'unixepoch', 'localtime') ASC
              LIMIT :limitDays OFFSET :offsetDays
          )
        ORDER BY timestamp ASC, id ASC
        """
    )
    suspend fun getSetsForExerciseHistoryPage(
        exerciseName: String,
        limitDays: Int,
        offsetDays: Int
    ): List<LoggedSet>

    @Query(
        """
        SELECT COUNT(DISTINCT date(timestamp / 1000, 'unixepoch', 'localtime'))
        FROM logged_sets WHERE exerciseName = :exerciseName
        """
    )
    suspend fun countExerciseHistoryDays(exerciseName: String): Int

    @Query("SELECT * FROM logged_sets ORDER BY timestamp DESC")
    fun getAllCompletedSets(): Flow<List<LoggedSet>>

    @Query("SELECT DISTINCT exerciseName FROM logged_sets ORDER BY exerciseName ASC")
    fun getDistinctLoggedExerciseNames(): Flow<List<String>>

    @Query("SELECT DISTINCT addedWeight FROM logged_sets WHERE exerciseName = :exerciseName ORDER BY addedWeight ASC")
    fun getHistoricalAddedWeights(exerciseName: String): Flow<List<Double>>

    @Query("UPDATE logged_sets SET exerciseType = (SELECT exerciseType FROM exercises WHERE exercises.name = logged_sets.exerciseName) WHERE EXISTS (SELECT 1 FROM exercises WHERE exercises.name = logged_sets.exerciseName)")
    suspend fun syncLoggedSetExerciseTypes()

    /**
     * Fills every body weight snapshot that is still missing.
     *
     * This runs on every database open, not only inside migration 10 -> 11, because a build that
     * reached schema 11 without the backfill would otherwise keep its zero rows forever. The value
     * is the latest weigh-in at or before the workout's end; if there is none, the earliest weigh-in;
     * then the profile weight handed in by the caller (the live DataStore value); then the profile
     * stored in Room. Rows with no source at all keep their missing (<= 0) snapshot
     * instead of an invented value. It only touches rows that are
     * still <= 0, so a snapshot that was already written is never rewritten.
     *
     * @return the number of repaired rows.
     */
    @Query(
        """
        UPDATE logged_sets
        SET bodyWeightKg = COALESCE(
            (
                SELECT w.weightKg
                FROM body_weight_logs w
                WHERE w.weightKg > 0
                  AND w.timestamp <= COALESCE(
                      (SELECT s.endTime FROM workout_sessions s
                       WHERE s.id = logged_sets.sessionId),
                      logged_sets.timestamp
                  )
                ORDER BY w.timestamp DESC, w.id DESC
                LIMIT 1
            ),
            (
                SELECT w.weightKg
                FROM body_weight_logs w
                WHERE w.weightKg > 0
                ORDER BY w.timestamp ASC, w.id ASC
                LIMIT 1
            ),
            NULLIF(:profileWeightKg, 0),
            (
                SELECT p.currentWeightKg
                FROM user_profile p
                WHERE p.id = 1 AND p.currentWeightKg > 0
            ),
            bodyWeightKg
        )
        WHERE bodyWeightKg <= 0
        """
    )
    suspend fun repairMissingBodyWeights(profileWeightKg: Double?): Int
}

/**
 * The materialized schedule used by the workout streak.
 *
 * Past rows are immutable history; a routine edit replaces today and the future only. Keeping the
 * rows in Room rather than deriving them from the current routine is what stops a future edit from
 * rewriting last month's adherence.
 */
@Dao
interface ScheduleDao {
    @Query("SELECT * FROM scheduled_workout_days ORDER BY dateStart ASC")
    fun getAllScheduleDays(): Flow<List<ScheduledWorkoutDay>>

    @Query("SELECT * FROM scheduled_workout_days ORDER BY dateStart ASC")
    suspend fun getAllScheduleDaysOnce(): List<ScheduledWorkoutDay>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleDays(days: List<ScheduledWorkoutDay>)

    /** Removes today and every future row before a new active routine is materialized. */
    @Query(
        "DELETE FROM scheduled_workout_days " +
            "WHERE dateKey >= :fromKey OR (dateKey = 0 AND dateStart >= :fromDate)"
    )
    suspend fun deleteScheduleFrom(fromKey: Long, fromDate: Long)

    @Query("DELETE FROM scheduled_workout_days")
    suspend fun deleteAllScheduleDays()

    /**
     * Removes materialized days owned by a deleted schedule. Despite the column name,
     * `scheduled_workout_days.routineId` holds the owning SchedulePlan id (single active
     * schedule materialization in PlanController), so callers pass a schedule id, never a
     * SavedRoutine id.
     */
    @Query("DELETE FROM scheduled_workout_days WHERE routineId = :scheduleId")
    suspend fun deleteScheduleDaysForOwner(scheduleId: Long)

    /**
     * 08-001: future materialized rows of every schedule whose slots referenced a deleted
     * routine. Past rows stay as history; the materializer rebuilds future rows from the
     * surviving slots on the next emission. `routineId` here is a SavedRoutine id.
     */
    @Query(
        "DELETE FROM scheduled_workout_days " +
            "WHERE routineId IN (SELECT scheduleId FROM schedule_days WHERE routineId = :routineId) " +
            "AND dateStart >= :fromDate"
    )
    suspend fun deleteFutureScheduleDaysForRoutine(routineId: Long, fromDate: Long)
}

/**
 * The new weekly Schedule layer. A Schedule owns seven stable weekday slots; each slot references
 * one standalone Routine or is a rest day.
 */
@Dao
interface SchedulePlanDao {
    @Query("SELECT * FROM schedules ORDER BY createdAt DESC")
    fun getAllSchedules(): Flow<List<SchedulePlan>>

    @Query("SELECT * FROM schedules ORDER BY createdAt DESC")
    suspend fun getAllSchedulesOnce(): List<SchedulePlan>

    @Query("SELECT * FROM schedules WHERE id = :id LIMIT 1")
    suspend fun getScheduleById(id: Long): SchedulePlan?

    @Query("SELECT * FROM schedules WHERE legacyRoutineId = :legacyRoutineId LIMIT 1")
    suspend fun getByLegacyRoutineId(legacyRoutineId: Long): SchedulePlan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: SchedulePlan): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<SchedulePlan>)

    @Update
    suspend fun updateSchedule(schedule: SchedulePlan)

    @Delete
    suspend fun deleteSchedule(schedule: SchedulePlan)

    @Query("DELETE FROM schedules")
    suspend fun deleteAllSchedules()

    @Query("SELECT * FROM schedule_days WHERE scheduleId = :scheduleId ORDER BY weekday ASC")
    fun getDaysForSchedule(scheduleId: Long): Flow<List<ScheduleDaySlot>>

    @Query("SELECT * FROM schedule_days WHERE scheduleId = :scheduleId ORDER BY weekday ASC")
    suspend fun getDaysForScheduleOnce(scheduleId: Long): List<ScheduleDaySlot>

    @Query("SELECT * FROM schedule_days ORDER BY scheduleId ASC, weekday ASC")
    fun getAllScheduleSlots(): Flow<List<ScheduleDaySlot>>

    @Query("SELECT * FROM schedule_days ORDER BY scheduleId ASC, weekday ASC")
    suspend fun getAllScheduleSlotsOnce(): List<ScheduleDaySlot>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDay(day: ScheduleDaySlot)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<ScheduleDaySlot>)

    @Query("DELETE FROM schedule_days WHERE scheduleId = :scheduleId")
    suspend fun deleteDaysForSchedule(scheduleId: Long)

    /** Routine deletion turns every future assignment into a rest day. */
    @Query("UPDATE schedule_days SET routineId = NULL WHERE routineId = :routineId")
    suspend fun clearRoutineReferences(routineId: Long)

    @Query("DELETE FROM schedule_days")
    suspend fun deleteAllScheduleSlots()
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileDirect(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(profile: UserProfile)

    @Query("DELETE FROM user_profile")
    suspend fun deleteAllProfiles()
}

@Dao
interface SavedRoutineDao {
    @Query("SELECT * FROM saved_routines ORDER BY createdAt DESC")
    fun getAllRoutines(): Flow<List<SavedRoutine>>

    /** New single-workout routines only; legacy multi-day rows remain hidden for history. */
    @Query("SELECT * FROM saved_routines WHERE modelVersion >= 2 ORDER BY createdAt DESC")
    fun getUserRoutines(): Flow<List<SavedRoutine>>

    @Query("SELECT * FROM saved_routines WHERE modelVersion >= 2 ORDER BY createdAt DESC")
    suspend fun getUserRoutinesOnce(): List<SavedRoutine>

    /** One routine by its stable id, for the read-only routine lookup tool. */
    @Query("SELECT * FROM saved_routines WHERE id = :id LIMIT 1")
    suspend fun getRoutineById(id: Long): SavedRoutine?

    /** All routines in one shot, for the read-only routine lookup tool. */
    @Query("SELECT * FROM saved_routines ORDER BY createdAt DESC")
    suspend fun getAllRoutinesOnce(): List<SavedRoutine>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: SavedRoutine): Long

    /** Restores routines with their original identifiers. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(routines: List<SavedRoutine>)

    @Delete
    suspend fun deleteRoutine(routine: SavedRoutine)

    @Query("DELETE FROM saved_routines")
    suspend fun deleteAllRoutines()

    /**
     * The routines whose days are still the old numbered training days.
     *
     * Empty once the migration has run, which is what makes it cheap to ask on every open.
     */
    @Query("SELECT * FROM saved_routines WHERE scheduleVersion < 1")
    suspend fun getRoutinesNeedingScheduleMigration(): List<SavedRoutine>

    /**
     * Writes the migrated days of a routine back.
     *
     * The name, the description and the goal are not touched: the migration only binds the days.
     */
    @Query(
        "UPDATE saved_routines SET exercisesJson = :exercisesJson, daysPerWeek = :daysPerWeek, " +
            "scheduleVersion = :scheduleVersion WHERE id = :id AND scheduleVersion < 1"
    )
    suspend fun updateRoutineSchedule(
        id: Long,
        exercisesJson: String,
        daysPerWeek: Int,
        scheduleVersion: Int
    )

    /** Legacy multi-day routines awaiting the 4.5 single-workout split. */
    @Query("SELECT * FROM saved_routines WHERE modelVersion = 0")
    suspend fun getRoutinesNeedingModelMigration(): List<SavedRoutine>

    @Query("UPDATE saved_routines SET modelVersion = :modelVersion WHERE id = :id AND modelVersion = 0")
    suspend fun updateRoutineModelVersion(id: Long, modelVersion: Int)

    @Query("DELETE FROM saved_routines WHERE id = :id")
    suspend fun deleteRoutineById(id: Long)
}

@Dao
interface BodyWeightDao {
    @Query("SELECT * FROM body_weight_logs ORDER BY timestamp ASC")
    fun getAllWeightLogs(): Flow<List<BodyWeightLog>>

    /** One consistent weigh-in snapshot for the backup exporter. */
    @Query("SELECT * FROM body_weight_logs ORDER BY id ASC")
    suspend fun getAllWeightLogsOnce(): List<BodyWeightLog>

    @Query("SELECT COUNT(*) FROM body_weight_logs")
    suspend fun weightLogCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLog(log: BodyWeightLog): Long

    /** Restores weigh-ins with their original identifiers. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLogs(logs: List<BodyWeightLog>)

    @Delete
    suspend fun deleteWeightLog(log: BodyWeightLog)

    @Query("DELETE FROM body_weight_logs WHERE id = :id")
    suspend fun deleteWeightLogById(id: Long)

    @Query("DELETE FROM body_weight_logs")
    suspend fun deleteAllWeightLogs()
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions ORDER BY lastUpdatedAt DESC")
    fun getAllSessions(): Flow<List<ChatSession>>

    /** One consistent conversation snapshot for the backup exporter. */
    @Query("SELECT * FROM chat_sessions ORDER BY id ASC")
    suspend fun getAllSessionsOnce(): List<ChatSession>

    /** Every message, in the stable insertion order the archive preserves. */
    @Query("SELECT * FROM chat_messages ORDER BY sessionId ASC, timestamp ASC, id ASC")
    suspend fun getAllMessagesOnce(): List<ChatMessageEntity>

    /** Restores conversations with their original identifiers. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<ChatSession>)

    @Query("SELECT * FROM chat_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): ChatSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSession)

    @Update
    suspend fun updateSession(session: ChatSession)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getMessagesListForSession(sessionId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessageEntity>)

    /** Changes only the approval state of one proposal message. */
    @Query("UPDATE chat_messages SET status = :status WHERE id = :id")
    suspend fun updateMessageStatus(id: String, status: String)

    /**
     * Atomically consumes a proposal card.
     *
     * Returns 1 only for the caller that moved it out of [expectedStatus]; a second approval tap
     * sees 0 and must not apply anything.
     */
    @Query("UPDATE chat_messages SET status = :status WHERE id = :id AND status = :expectedStatus")
    suspend fun updateMessageStatusIf(id: String, status: String, expectedStatus: String): Int

    /** Permission revocation invalidates every still-pending proposal. */
    @Query(
        "UPDATE chat_messages SET status = 'EXPIRED' " +
            "WHERE kind IN ('ROUTINE_PROPOSAL', 'NEW_ROUTINE_PROPOSAL') AND status = 'PENDING'"
    )
    suspend fun expirePendingRoutineProposals()

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: String)

    /**
     * Deletes a conversation and its messages in one transaction.
     *
     * Doing the two deletes separately left orphaned messages if the process died between them;
     * those rows are invisible but still scanned by every session query.
     */
    @androidx.room.Transaction
    suspend fun deleteSessionWithMessages(sessionId: String) {
        deleteMessagesForSession(sessionId)
        deleteSession(sessionId)
    }

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM chat_sessions")
    suspend fun deleteAllSessions()
}

@Dao
interface GeminiSummaryDao {
    @Query("SELECT * FROM gemini_summaries ORDER BY createdAt DESC")
    fun getAllSummaries(): Flow<List<GeminiSummary>>

    /** One consistent summary snapshot for the backup exporter. */
    @Query("SELECT * FROM gemini_summaries ORDER BY id ASC")
    suspend fun getAllSummariesOnce(): List<GeminiSummary>

    @Query("SELECT * FROM gemini_summaries WHERE id = :id LIMIT 1")
    suspend fun getSummaryById(id: Long): GeminiSummary?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummary(summary: GeminiSummary): Long

    /** Restores summaries with their original identifiers. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummaries(summaries: List<GeminiSummary>)

    @Delete
    suspend fun deleteSummary(summary: GeminiSummary)

    @Query("DELETE FROM gemini_summaries")
    suspend fun deleteAllSummaries()
}

@Dao
interface WorkoutAiSummaryDao {
    @Query("SELECT * FROM workout_ai_summaries ORDER BY createdAt DESC")
    fun getAllSummaries(): Flow<List<WorkoutAiSummary>>

    @Query("SELECT * FROM workout_ai_summaries ORDER BY id ASC")
    suspend fun getAllSummariesOnce(): List<WorkoutAiSummary>

    @Query("SELECT * FROM workout_ai_summaries WHERE workoutId = :workoutId LIMIT 1")
    suspend fun getSummaryForWorkout(workoutId: Long): WorkoutAiSummary?

    /** The unique workoutId index makes the insert a safe no-op against an existing summary. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(summary: WorkoutAiSummary): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(summaries: List<WorkoutAiSummary>)

    @Query("DELETE FROM workout_ai_summaries WHERE workoutId = :workoutId")
    suspend fun deleteForWorkout(workoutId: Long)

    @Query("DELETE FROM workout_ai_summaries")
    suspend fun deleteAll()
}

