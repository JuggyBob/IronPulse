package com.example.data.db

import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.BodyWeightDao
import com.example.data.dao.ChatDao
import com.example.data.dao.ExerciseDao
import com.example.data.dao.ExerciseTranslationDao
import com.example.data.dao.GeminiSummaryDao
import com.example.data.dao.SavedRoutineDao
import com.example.data.dao.ScheduleDao
import com.example.data.dao.SchedulePlanDao
import com.example.data.dao.UserProfileDao
import com.example.data.dao.WorkoutAiSummaryDao
import com.example.data.dao.WorkoutDao
import com.example.data.model.BodyWeightLog
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ChatSession
import com.example.data.model.Exercise
import com.example.data.model.ExerciseTranslation
import com.example.data.model.ExerciseType
import com.example.data.model.GeminiSummary
import com.example.data.model.LocalDateKey
import com.example.data.model.LoggedSet
import com.example.data.model.SavedRoutine
import com.example.data.model.ScheduleDaySlot
import com.example.data.model.SchedulePlan
import com.example.data.model.ScheduledWorkoutDay
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutAiSummary
import com.example.data.model.WorkoutSession
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.seed.DatasetSeeder
import com.example.util.PerfTrace
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        Exercise::class,
        ExerciseTranslation::class,
        WorkoutSession::class,
        LoggedSet::class,
        UserProfile::class,
        SavedRoutine::class,
        BodyWeightLog::class,
        ChatSession::class,
        ChatMessageEntity::class,
        GeminiSummary::class,
        ScheduledWorkoutDay::class,
        WorkoutAiSummary::class,
        SchedulePlan::class,
        ScheduleDaySlot::class
    ],
    version = 25,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun exerciseTranslationDao(): ExerciseTranslationDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun savedRoutineDao(): SavedRoutineDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun schedulePlanDao(): SchedulePlanDao
    abstract fun bodyWeightDao(): BodyWeightDao
    abstract fun chatDao(): ChatDao
    abstract fun geminiSummaryDao(): GeminiSummaryDao
    abstract fun workoutAiSummaryDao(): WorkoutAiSummaryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Completes when the open-time seed/migration pass finishes (06-006). */
        val initializationComplete = CompletableDeferred<Unit>()

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_sessions` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `lastUpdatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_messages` (
                        `id` TEXT NOT NULL,
                        `sessionId` TEXT NOT NULL,
                        `sender` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Repoint logged sets at the surviving row first, so deleting a duplicate never
                // strands history on a deleted exercise id.
                val hasLoggedSets = db.query(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'logged_sets'",
                    emptyArray()
                ).use { it.moveToFirst() && it.getInt(0) > 0 }
                if (hasLoggedSets) {
                    db.execSQL(
                        """
                        UPDATE `logged_sets` SET `exerciseId` = (
                            SELECT MIN(e2.`id`) FROM `exercises` e2
                            JOIN `exercises` e1 ON e1.`id` = `logged_sets`.`exerciseId`
                            WHERE LOWER(TRIM(e2.`name`)) = LOWER(TRIM(e1.`name`))
                        ) WHERE `exerciseId` IN (SELECT `id` FROM `exercises`)
                        """.trimIndent()
                    )
                }
                // Deduplicate any existing exercise rows by lowercased name before creating unique index
                db.execSQL("DELETE FROM exercises WHERE id NOT IN (SELECT MIN(id) FROM exercises GROUP BY LOWER(TRIM(name)))")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_name` ON `exercises` (`name`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Flags exercises created by the user so they can be edited/deleted,
                // while built-in and AI generated exercises stay locked.
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `isUserCreated` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `gemini_summaries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `exerciseName` TEXT NOT NULL,
                        `report` TEXT NOT NULL,
                        `windowDays` INTEGER NOT NULL,
                        `daysLogged` INTEGER NOT NULL,
                        `setCount` INTEGER NOT NULL,
                        `bestOneRm` REAL NOT NULL,
                        `trendPercent` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gemini_summaries_createdAt` ON `gemini_summaries` (`createdAt`)")
            }
        }

        /**
         * Separates the exercises the AI parser registered on its own from the built-in library,
         * so they can be found with the "ai_generated" search flag and be edited or deleted too.
         *
         * Existing rows keep 0 (= built-in library), which is exactly what they are: every row that
         * existed before this version was either the built-in library or something the user typed.
         * Rows created by an older AI parse are re-flagged by MainViewModel.backfillAiGeneratedExercises.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `isAiGenerated` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Brings the exercise table to the dataset schema: body part, target, secondary muscles,
         * instructions, media path and the dataset record id, plus the isCustom flag that replaces
         * isUserCreated.
         *
         * The table is rebuilt rather than altered because the old isUserCreated column has to go,
         * and SQLite's ADD COLUMN always forces a DEFAULT that Room then rejects as a schema
         * mismatch (it expects no column default, exactly like a freshly created table).
         * The rebuild keeps every row id, so already logged sets are never orphaned, and copies
         * isUserCreated over into isCustom so exercises the user created stay editable.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exercises_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `bodyPart` TEXT NOT NULL,
                        `target` TEXT NOT NULL,
                        `secondaryMuscles` TEXT NOT NULL,
                        `exerciseType` TEXT NOT NULL,
                        `instructions` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `equipment` TEXT NOT NULL,
                        -- Declared with a default on purpose: the entity annotates this column
                        -- @ColumnInfo(defaultValue = ""), and Room compares column defaults when it
                        -- validates a migrated schema. Without the matching DEFAULT here, every
                        -- upgrade would be rejected as "migration didn't properly handle".
                        `mediaPath` TEXT NOT NULL DEFAULT '',
                        `sourceId` TEXT NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `isAiGenerated` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `exercises_new` (
                        `id`, `name`, `category`, `bodyPart`, `target`, `secondaryMuscles`,
                        `exerciseType`, `instructions`, `description`, `equipment`, `mediaPath`,
                        `sourceId`, `isCustom`, `isAiGenerated`
                    )
                    SELECT
                        `id`, `name`, `category`, '', '', '[]',
                        `exerciseType`, `description`, `description`, `equipment`, '', '',
                        `isUserCreated`, `isAiGenerated`
                    FROM `exercises`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `exercises`")
                db.execSQL("ALTER TABLE `exercises_new` RENAME TO `exercises`")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_name` ON `exercises` (`name`)")
            }
        }

        /**
         * Adds the local media slot for exercises the athlete owns: the picked uri, and whether it is
         * a video.
         *
         * The video flag is stored rather than inferred from the uri because a content:// uri from the
         * gallery picker usually has no file extension to infer from, and guessing wrong would try to
         * decode a video as a still image and show nothing.
         *
         * A plain ADD COLUMN works here only because the entity declares the same defaults: Room
         * compares column defaults during validation, so each column has to agree with both the
         * entity and the SQL. Row ids are untouched, which matters because logged sets point at them.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `exercises` ADD COLUMN `customMediaUri` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE `exercises` ADD COLUMN `customMediaIsVideo` INTEGER NOT NULL DEFAULT 0"
                )
                // Distance for cardio sets. Existing rows default to 0, which reads as "not
                // recorded" rather than a bogus zero distance, so no old set is invalidated.
                db.execSQL(
                    "ALTER TABLE `logged_sets` ADD COLUMN `distanceKm` REAL NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * Records the body weight that applied when each set was logged.
         *
         * Without it a bodyweight set has no weight of its own: the app reads the athlete's current
         * weight, so weighing in today rewrote what last month's pull-ups weighed. The snapshot
         * is what makes the isolated weight tag stable.
         *
         * Existing rows default to 0, which reads as "not recorded". Migration 10 -> 11 then fills
         * them with the best historical value available, so they never read the profile weight
         * again.
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `logged_sets` ADD COLUMN `bodyWeightKg` REAL NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * Marks the routines that still carry the old numbered training days.
         *
         * A routine used to be a list of abstract days, "Day 1", "Day 2", "Day 3", which said
         * nothing about the days of the week. The schedule is now a week of seven weekday slots, and
         * the old days have to be bound to real weekdays.
         *
         * That binding is done by the app rather than by SQL, because the days live inside a JSON
         * column and the work is a transformation of that JSON. The column added here is the flag
         * that says a routine has not been through it yet: 0 means "still the old format", 1 means
         * "the days are real weekdays now". A routine is only touched once, so the migration is safe
         * to run again after an interruption.
         */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `saved_routines` ADD COLUMN `scheduleVersion` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * Freezes the body weight of every set that was logged before snapshots existed.
         *
         * The reported bug was exactly this: changing the profile weight rewrote the body weight,
         * the volume and the "isolated weight" tag of every older workout, while the newest one
         * looked right. The cause was that rows written before the column existed carried 0, which
         * the UI resolved through the *current* profile weight. A workout has to keep the weight it
         * was done at forever, so 0 can no longer be left for the reader to guess.
         *
         * The value written is the latest weigh-in at or before that workout finished. If the
         * athlete has no weigh-in that old, the earliest one they do have is the closest record to
         * the session; the profile weight is the last resort. When even the profile is empty the
         * row keeps 0 (not recorded) instead of an invented weight, so a later weigh-in can still
         * fill it. This is a one time best effort for history that never stored the number, not a
         * recomputation: once written, the row is stable.
         */
        val MIGRATION_10_11 = object : Migration(10, 11) {            override fun migrate(db: SupportSQLiteDatabase) {
                // The correlated subqueries below scan body_weight_logs per set; create the
                // timestamp index here instead of waiting for 11->12 to add it.
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_weight_logs_timestamp` ON `body_weight_logs` (`timestamp`)")
                db.execSQL(
                    """
                    UPDATE `logged_sets`
                    SET `bodyWeightKg` = COALESCE(
                        (
                            SELECT w.`weightKg`
                            FROM `body_weight_logs` w
                            WHERE w.`weightKg` > 0
                              AND w.`timestamp` <= COALESCE(
                                  (SELECT s.`endTime` FROM `workout_sessions` s
                                   WHERE s.`id` = `logged_sets`.`sessionId`),
                                  `logged_sets`.`timestamp`
                              )
                            ORDER BY w.`timestamp` DESC, w.`id` DESC
                            LIMIT 1
                        ),
                        (
                            SELECT w.`weightKg`
                            FROM `body_weight_logs` w
                            WHERE w.`weightKg` > 0
                            ORDER BY w.`timestamp` ASC, w.`id` ASC
                            LIMIT 1
                        ),
                        (
                            SELECT p.`currentWeightKg`
                            FROM `user_profile` p
                            WHERE p.`id` = 1 AND p.`currentWeightKg` > 0
                        ),
                        `bodyWeightKg`
                    )
                    WHERE `bodyWeightKg` <= 0
                    """.trimIndent()
                )
            }
        }

        /**
         * Adds the indexes every hot query already needed.
         *
         * None of these is a new feature; each one is a table scan the app was paying for:
         *  - logged_sets.sessionId: every session-with-sets read and every session delete.
         *  - logged_sets.exerciseName / timestamp: Progress history and the monthly analyzer.
         *  - workout_sessions.startTime: the history list is ordered by it.
         *  - chat_messages.sessionId: opening a coach conversation.
         *  - saved_routines.createdAt / body_weight_logs.timestamp: routine list and weigh-in repair.
         *
         * No table is rebuilt and no row is rewritten, so the upgrade is fast and cannot lose data.
         */
        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_startTime` ON `workout_sessions` (`startTime`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_logged_sets_sessionId` ON `logged_sets` (`sessionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_logged_sets_exerciseName` ON `logged_sets` (`exerciseName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_logged_sets_timestamp` ON `logged_sets` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_routines_createdAt` ON `saved_routines` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_weight_logs_timestamp` ON `body_weight_logs` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_sessions_lastUpdatedAt` ON `chat_sessions` (`lastUpdatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_sessionId` ON `chat_messages` (`sessionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_timestamp` ON `chat_messages` (`timestamp`)")
            }
        }

        /**
         * Links sessions to the routine day they fulfilled and records the materialized schedule.
         *
         * Existing sessions keep 0 in the new columns, which is the honest answer: the app never
         * recorded which routine day they belonged to, and guessing from a title would invent
         * adherence. The schedule table starts empty; the current routine is materialized from today
         * when the app opens, so history before this update is treated as untracked rather than
         * retroactively missed.
         */
        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // The migration is idempotent because upgrade tests stamp a current-schema
                // database back to 12 and then replay the full chain. In the real path the columns
                // never exist yet; checking still makes a partially applied migration recoverable.
                fun hasSessionColumn(column: String): Boolean {
                    db.query("PRAGMA table_info(`workout_sessions`)", emptyArray()).use { cursor ->
                        while (cursor.moveToNext()) {
                            if (cursor.getString(1) == column) return true
                        }
                    }
                    return false
                }

                if (!hasSessionColumn("routineId")) {
                    db.execSQL(
                        "ALTER TABLE `workout_sessions` ADD COLUMN `routineId` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                if (!hasSessionColumn("routineWeekday")) {
                    db.execSQL(
                        "ALTER TABLE `workout_sessions` ADD COLUMN `routineWeekday` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                if (!hasSessionColumn("plannedDate")) {
                    db.execSQL(
                        "ALTER TABLE `workout_sessions` ADD COLUMN `plannedDate` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheduled_workout_days` (
                        `dateStart` INTEGER NOT NULL,
                        `routineId` INTEGER NOT NULL,
                        `weekday` INTEGER NOT NULL,
                        `dayTitle` TEXT NOT NULL,
                        `exerciseCount` INTEGER NOT NULL,
                        `capturedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`dateStart`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_scheduled_workout_days_routineId` " +
                        "ON `scheduled_workout_days` (`routineId`)"
                )
            }
        }

        /**
         * Adds the timezone-stable date keys alongside the original local-midnight epochs.
         *
         * Existing rows keep 0 in the key columns; the streak calculator falls back to deriving a
         * key from the epoch. New rows write both. That is enough to keep a schedule stable when
         * the device timezone changes, without rewriting any completed session or past plan day.
         */
        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                fun hasColumn(table: String, column: String): Boolean {
                    db.query("PRAGMA table_info(`$table`)", emptyArray()).use { cursor ->
                        while (cursor.moveToNext()) {
                            if (cursor.getString(1) == column) return true
                        }
                    }
                    return false
                }

                if (!hasColumn("scheduled_workout_days", "dateKey")) {
                    db.execSQL(
                        "ALTER TABLE `scheduled_workout_days` ADD COLUMN `dateKey` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                if (!hasColumn("workout_sessions", "plannedDateKey")) {
                    db.execSQL(
                        "ALTER TABLE `workout_sessions` ADD COLUMN `plannedDateKey` INTEGER NOT NULL DEFAULT 0"
                    )
                }
            }
        }

        /**
         * Adds persistent post-workout AI summaries and the structured chat-message metadata used
         * by routine approval cards. Existing text messages keep TEXT/NONE defaults.
         */
        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                fun hasColumn(table: String, column: String): Boolean {
                    db.query("PRAGMA table_info(`$table`)", emptyArray()).use { cursor ->
                        while (cursor.moveToNext()) {
                            if (cursor.getString(1) == column) return true
                        }
                    }
                    return false
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_ai_summaries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workoutId` INTEGER NOT NULL,
                        `summaryMarkdown` TEXT NOT NULL,
                        `provider` TEXT NOT NULL,
                        `model` TEXT NOT NULL,
                        `previousWorkoutId` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_workout_ai_summaries_workoutId` " +
                        "ON `workout_ai_summaries` (`workoutId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_workout_ai_summaries_createdAt` " +
                        "ON `workout_ai_summaries` (`createdAt`)"
                )
                if (!hasColumn("chat_messages", "kind")) {
                    db.execSQL(
                        "ALTER TABLE `chat_messages` ADD COLUMN `kind` TEXT NOT NULL DEFAULT 'TEXT'"
                    )
                }
                if (!hasColumn("chat_messages", "payloadJson")) {
                    db.execSQL(
                        "ALTER TABLE `chat_messages` ADD COLUMN `payloadJson` TEXT NOT NULL DEFAULT ''"
                    )
                }
                if (!hasColumn("chat_messages", "status")) {
                    db.execSQL(
                        "ALTER TABLE `chat_messages` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'NONE'"
                    )
                }
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }

            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, "saved_routines", "modelVersion")) {
                    db.execSQL(
                        "ALTER TABLE `saved_routines` ADD COLUMN `modelVersion` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                if (!hasColumn(db, "workout_sessions", "scheduleId")) {
                    db.execSQL(
                        "ALTER TABLE `workout_sessions` ADD COLUMN `scheduleId` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                if (!hasColumn(db, "workout_sessions", "scheduleGoal")) {
                    db.execSQL(
                        "ALTER TABLE `workout_sessions` ADD COLUMN `scheduleGoal` TEXT NOT NULL DEFAULT ''"
                    )
                }
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `schedules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `goal` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `legacyRoutineId` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_schedules_createdAt` ON `schedules` (`createdAt`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `schedule_days` (
                        `scheduleId` INTEGER NOT NULL,
                        `weekday` INTEGER NOT NULL,
                        `routineId` INTEGER,
                        PRIMARY KEY(`scheduleId`, `weekday`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_schedule_days_routineId` " +
                        "ON `schedule_days` (`routineId`)"
                )
            }
        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }

            override fun migrate(db: SupportSQLiteDatabase) {
                // New nullable columns are the whole migration. Existing sets stay ungrouped and
                // have no effort value: neither relationship nor effort can be inferred from old
                // load, reps or adjacency.
                if (!hasColumn(db, "logged_sets", "supersetGroupId")) {
                    db.execSQL("ALTER TABLE `logged_sets` ADD COLUMN `supersetGroupId` TEXT")
                }
                if (!hasColumn(db, "logged_sets", "effortRpe")) {
                    db.execSQL("ALTER TABLE `logged_sets` ADD COLUMN `effortRpe` REAL")
                }
            }
        }

        /**
         * Adds the optional per-locale display text for the built-in exercise catalog.
         *
         * The migration is deliberately purely additive: a new table and one index,
         * nothing is rebuilt, altered or rewritten. `exercises` keeps every row id and
         * every canonical value, so logged sets, routine snapshots, backups and the AI
         * matching vocabularies stay byte-identical. The translations start empty and
         * are imported per locale by the separate translation importer.
         *
         * Column order, types and the index name match what Room generates from
         * [ExerciseTranslation] on a fresh install. No @ColumnInfo defaults are used on
         * the entity, so no DEFAULT clauses belong here either.
         */
        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exercise_translations` (
                        `sourceId` TEXT NOT NULL,
                        `locale` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `equipment` TEXT NOT NULL,
                        `target` TEXT NOT NULL,
                        `secondaryMuscles` TEXT NOT NULL,
                        `instructions` TEXT NOT NULL,
                        `translationVersion` INTEGER NOT NULL,
                        PRIMARY KEY(`sourceId`, `locale`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_exercise_translations_locale` " +
                        "ON `exercise_translations` (`locale`)"
                )
            }
        }

        /**
         * Moves [ScheduledWorkoutDay]'s primary key from the local-midnight epoch to the
         * timezone-stable date key, and adds the lookup indexes the entities now declare.
         *
         * The schedule table is rebuilt because a primary key cannot be altered in place.
         * Rows whose key was never written (0) are backfilled from their epoch, and where a
         * timezone move left two rows for one calendar date only the most recently captured
         * row survives.
         */
        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                fun hasTable(table: String): Boolean = db.query(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = ?",
                    arrayOf(table)
                ).use { it.moveToFirst() && it.getInt(0) > 0 }

                class DayRow(
                    val dateStart: Long,
                    val dateKey: Long,
                    val routineId: Long,
                    val weekday: Int,
                    val dayTitle: String,
                    val exerciseCount: Int,
                    val capturedAt: Long
                )

                val hasScheduleDays = hasTable("scheduled_workout_days")
                val rowsByKey = linkedMapOf<Long, DayRow>()
                if (hasScheduleDays) {
                    db.query(
                        "SELECT `dateStart`, `dateKey`, `routineId`, `weekday`, `dayTitle`, " +
                            "`exerciseCount`, `capturedAt` FROM `scheduled_workout_days` " +
                            "ORDER BY `capturedAt` ASC, `dateStart` ASC",
                        emptyArray()
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            val dateStart = cursor.getLong(0)
                            val storedKey = cursor.getLong(1)
                            val dateKey = storedKey.takeIf { it != 0L }
                                ?: LocalDateKey.keyOf(dateStart)
                            rowsByKey[dateKey] = DayRow(
                                dateStart = dateStart,
                                dateKey = dateKey,
                                routineId = cursor.getLong(2),
                                weekday = cursor.getInt(3),
                                dayTitle = cursor.getString(4) ?: "",
                                exerciseCount = cursor.getInt(5),
                                capturedAt = cursor.getLong(6)
                            )
                        }
                    }
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheduled_workout_days_new` (
                        `dateStart` INTEGER NOT NULL,
                        `dateKey` INTEGER PRIMARY KEY NOT NULL,
                        `routineId` INTEGER NOT NULL,
                        `weekday` INTEGER NOT NULL,
                        `dayTitle` TEXT NOT NULL,
                        `exerciseCount` INTEGER NOT NULL,
                        `capturedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                if (hasScheduleDays) {
                    rowsByKey.values.forEach { row ->
                        db.execSQL(
                            "INSERT INTO `scheduled_workout_days_new` (`dateStart`, `dateKey`, `routineId`, `weekday`, `dayTitle`, `exerciseCount`, `capturedAt`) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?)",
                            arrayOf<Any>(
                                row.dateStart, row.dateKey, row.routineId, row.weekday,
                                row.dayTitle, row.exerciseCount, row.capturedAt
                            )
                        )
                    }
                    db.execSQL("DROP TABLE `scheduled_workout_days`")
                }
                db.execSQL("ALTER TABLE `scheduled_workout_days_new` RENAME TO `scheduled_workout_days`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_scheduled_workout_days_routineId` " +
                        "ON `scheduled_workout_days` (`routineId`)"
                )
                if (hasTable("exercises")) {
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_exercises_sourceId` ON `exercises` (`sourceId`)"
                    )
                }
                if (hasTable("logged_sets")) {
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_logged_sets_exerciseId` ON `logged_sets` (`exerciseId`)"
                    )
                }
            }
        }

        val MIGRATION_24_25 = object : Migration(24, 25) {
            private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }

            private fun hasTable(db: SupportSQLiteDatabase, table: String): Boolean = db.query(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = ?",
                arrayOf(table)
            ).use { it.moveToFirst() && it.getInt(0) > 0 }

            override fun migrate(db: SupportSQLiteDatabase) {
                if (hasTable(db, "exercises")) {
                    // 08-004: derived partial-unique key for sourceId (see Entities).
                    if (!hasColumn(db, "exercises", "sourceIdKey")) {
                        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `sourceIdKey` TEXT")
                    }
                    val rows = mutableListOf<Pair<Long, String>>()
                    db.query(
                        "SELECT `id`, `sourceId` FROM `exercises` WHERE `sourceId` <> '' ORDER BY `id` ASC",
                        emptyArray()
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            rows += cursor.getLong(0) to (cursor.getString(1) ?: "")
                        }
                    }
                    val hasLoggedSets = hasTable(db, "logged_sets")
                    for ((_, group) in rows.groupBy { it.second }) {
                        val survivorId = group.first().first
                        for ((duplicateId, _) in group.drop(1)) {
                            if (hasLoggedSets) {
                                db.execSQL(
                                    "UPDATE `logged_sets` SET `exerciseId` = ? WHERE `exerciseId` = ?",
                                    arrayOf<Any>(survivorId, duplicateId)
                                )
                            }
                            db.execSQL("DELETE FROM `exercises` WHERE `id` = ?", arrayOf<Any>(duplicateId))
                        }
                    }
                    db.execSQL("UPDATE `exercises` SET `sourceIdKey` = `sourceId` WHERE `sourceId` <> ''")
                    // 08-006: sanitize closed vocabularies before adding DB CHECK constraints
                    // via the table rebuild below. Unknown legacy values fold to the defaults
                    // the writers already use; valid rows are untouched.
                    db.execSQL(
                        "UPDATE `exercises` SET `exerciseType` = 'STANDARD_WEIGHT' " +
                            "WHERE `exerciseType` NOT IN ('STANDARD_WEIGHT', 'ADDED_WEIGHT', 'PURE_BODYWEIGHT', 'CARDIO')"
                    )
                    db.execSQL(
                        "UPDATE `exercises` SET `category` = 'Calisthenics' " +
                            "WHERE `category` NOT IN ('Chest', 'Back', 'Legs', 'Arms', 'Shoulders', 'Core', 'Calisthenics')"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `exercises_new` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                            "`category` TEXT NOT NULL CHECK(`category` IN ('Chest', 'Back', 'Legs', 'Arms', 'Shoulders', 'Core', 'Calisthenics')), " +
                            "`bodyPart` TEXT NOT NULL, `target` TEXT NOT NULL, `secondaryMuscles` TEXT NOT NULL, " +
                            "`exerciseType` TEXT NOT NULL CHECK(`exerciseType` IN ('STANDARD_WEIGHT', 'ADDED_WEIGHT', 'PURE_BODYWEIGHT', 'CARDIO')), " +
                            "`instructions` TEXT NOT NULL, `description` TEXT NOT NULL, `equipment` TEXT NOT NULL, " +
                            "`mediaPath` TEXT NOT NULL DEFAULT '', `customMediaUri` TEXT NOT NULL DEFAULT '', " +
                            "`customMediaIsVideo` INTEGER NOT NULL DEFAULT 0, `sourceId` TEXT NOT NULL, " +
                            "`isCustom` INTEGER NOT NULL, `isAiGenerated` INTEGER NOT NULL, " +
                            "`supportedFields` TEXT NOT NULL DEFAULT '', `normalizedName` TEXT NOT NULL DEFAULT '', " +
                            "`sourceIdKey` TEXT)"
                    )
                    db.execSQL(
                        "INSERT INTO `exercises_new` " +
                            "(`id`, `name`, `category`, `bodyPart`, `target`, `secondaryMuscles`, `exerciseType`, " +
                            "`instructions`, `description`, `equipment`, `mediaPath`, `customMediaUri`, `customMediaIsVideo`, " +
                            "`sourceId`, `isCustom`, `isAiGenerated`, `supportedFields`, `normalizedName`, `sourceIdKey`) " +
                            "SELECT `id`, `name`, `category`, `bodyPart`, `target`, `secondaryMuscles`, `exerciseType`, " +
                            "`instructions`, `description`, `equipment`, `mediaPath`, `customMediaUri`, `customMediaIsVideo`, " +
                            "`sourceId`, `isCustom`, `isAiGenerated`, `supportedFields`, `normalizedName`, `sourceIdKey` FROM `exercises`"
                    )
                    db.execSQL("DROP TABLE `exercises`")
                    db.execSQL("ALTER TABLE `exercises_new` RENAME TO `exercises`")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercises_name` ON `exercises` (`name`)")
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_normalizedName` ON `exercises` (`normalizedName`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercises_sourceId` ON `exercises` (`sourceId`)")
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_sourceIdKey` ON `exercises` (`sourceIdKey`)")
                }
                if (hasTable(db, "user_profile")) {
                    db.execSQL("UPDATE `user_profile` SET `preferredUnit` = 'kg' WHERE `preferredUnit` NOT IN ('kg', 'lb')")
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `user_profile_new` (" +
                            "`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `heightCm` REAL NOT NULL, " +
                            "`currentWeightKg` REAL NOT NULL, `targetWeightKg` REAL NOT NULL, `age` INTEGER NOT NULL, " +
                            "`preferredUnit` TEXT NOT NULL CHECK(`preferredUnit` IN ('kg', 'lb')), " +
                            "`fitnessLevel` TEXT NOT NULL, PRIMARY KEY(`id`))"
                    )
                    db.execSQL(
                        "INSERT INTO `user_profile_new` " +
                            "(`id`, `name`, `heightCm`, `currentWeightKg`, `targetWeightKg`, `age`, `preferredUnit`, `fitnessLevel`) " +
                            "SELECT `id`, `name`, `heightCm`, `currentWeightKg`, `targetWeightKg`, `age`, `preferredUnit`, `fitnessLevel` " +
                            "FROM `user_profile`"
                    )
                    db.execSQL("DROP TABLE `user_profile`")
                    db.execSQL("ALTER TABLE `user_profile_new` RENAME TO `user_profile`")
                }
                if (hasTable(db, "chat_messages")) {
                    db.execSQL("UPDATE `chat_messages` SET `kind` = 'TEXT' WHERE `kind` NOT IN ('TEXT', 'ROUTINE_PROPOSAL', 'NEW_ROUTINE_PROPOSAL')")
                    db.execSQL("UPDATE `chat_messages` SET `status` = 'NONE' WHERE `status` NOT IN ('NONE', 'PENDING', 'APPROVED', 'REJECTED', 'EXPIRED')")
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `chat_messages_new` (" +
                            "`id` TEXT NOT NULL, `sessionId` TEXT NOT NULL, `sender` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                            "`timestamp` INTEGER NOT NULL, " +
                            "`kind` TEXT NOT NULL DEFAULT 'TEXT' CHECK(`kind` IN ('TEXT', 'ROUTINE_PROPOSAL', 'NEW_ROUTINE_PROPOSAL')), " +
                            "`payloadJson` TEXT NOT NULL DEFAULT '', " +
                            "`status` TEXT NOT NULL DEFAULT 'NONE' CHECK(`status` NOT IN ('', 'X') AND `status` IN ('NONE', 'PENDING', 'APPROVED', 'REJECTED', 'EXPIRED')), " +
                            "PRIMARY KEY(`id`))"
                    )
                    db.execSQL(
                        "INSERT INTO `chat_messages_new` " +
                            "(`id`, `sessionId`, `sender`, `text`, `timestamp`, `kind`, `payloadJson`, `status`) " +
                            "SELECT `id`, `sessionId`, `sender`, `text`, `timestamp`, `kind`, `payloadJson`, `status` FROM `chat_messages`"
                    )
                    db.execSQL("DROP TABLE `chat_messages`")
                    db.execSQL("ALTER TABLE `chat_messages_new` RENAME TO `chat_messages`")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_sessionId` ON `chat_messages` (`sessionId`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_timestamp` ON `chat_messages` (`timestamp`)")
                }
                if (hasTable(db, "scheduled_workout_days")) {
                    db.execSQL("UPDATE `scheduled_workout_days` SET `weekday` = CASE WHEN `weekday` < 1 THEN 1 WHEN `weekday` > 7 THEN 7 ELSE `weekday` END")
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `scheduled_workout_days_new` (" +
                            "`dateStart` INTEGER NOT NULL, `dateKey` INTEGER NOT NULL, `routineId` INTEGER NOT NULL, " +
                            "`weekday` INTEGER NOT NULL CHECK(`weekday` BETWEEN 1 AND 7), `dayTitle` TEXT NOT NULL, " +
                            "`exerciseCount` INTEGER NOT NULL, `capturedAt` INTEGER NOT NULL, PRIMARY KEY(`dateKey`))"
                    )
                    db.execSQL(
                        "INSERT INTO `scheduled_workout_days_new` " +
                            "(`dateStart`, `dateKey`, `routineId`, `weekday`, `dayTitle`, `exerciseCount`, `capturedAt`) " +
                            "SELECT `dateStart`, `dateKey`, `routineId`, `weekday`, `dayTitle`, `exerciseCount`, `capturedAt` " +
                            "FROM `scheduled_workout_days`"
                    )
                    db.execSQL("DROP TABLE `scheduled_workout_days`")
                    db.execSQL("ALTER TABLE `scheduled_workout_days_new` RENAME TO `scheduled_workout_days`")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_scheduled_workout_days_routineId` ON `scheduled_workout_days` (`routineId`)")
                }
            }
        }

        val MIGRATION_23_24 = object : Migration(23, 24) {
            private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }

            private fun hasTable(db: SupportSQLiteDatabase, table: String): Boolean = db.query(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = ?",
                arrayOf(table)
            ).use { it.moveToFirst() && it.getInt(0) > 0 }

            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasTable(db, "user_profile")) return
                if (hasColumn(db, "user_profile", "customApiKey")) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `legacy_api_key_stash` (`key` TEXT NOT NULL)")
                    db.execSQL("DELETE FROM `legacy_api_key_stash`")
                    db.execSQL(
                        "INSERT INTO `legacy_api_key_stash` (`key`) " +
                            "SELECT `customApiKey` FROM `user_profile` WHERE `customApiKey` <> ''"
                    )
                }
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_profile_new` (" +
                        "`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `heightCm` REAL NOT NULL, " +
                        "`currentWeightKg` REAL NOT NULL, `targetWeightKg` REAL NOT NULL, " +
                        "`age` INTEGER NOT NULL, `preferredUnit` TEXT NOT NULL, `fitnessLevel` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO `user_profile_new` " +
                        "(`id`, `name`, `heightCm`, `currentWeightKg`, `targetWeightKg`, `age`, `preferredUnit`, `fitnessLevel`) " +
                        "SELECT `id`, `name`, `heightCm`, `currentWeightKg`, `targetWeightKg`, `age`, `preferredUnit`, `fitnessLevel` " +
                        "FROM `user_profile`"
                )
                db.execSQL("DROP TABLE `user_profile`")
                db.execSQL("ALTER TABLE `user_profile_new` RENAME TO `user_profile`")
            }
        }

        val MIGRATION_22_23 = object : Migration(22, 23) {
            private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }

            private fun hasTable(db: SupportSQLiteDatabase, table: String): Boolean = db.query(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = ?",
                arrayOf(table)
            ).use { it.moveToFirst() && it.getInt(0) > 0 }

            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasTable(db, "exercises")) return
                if (!hasColumn(db, "exercises", "normalizedName")) {
                    db.execSQL("ALTER TABLE `exercises` ADD COLUMN `normalizedName` TEXT NOT NULL DEFAULT ''")
                }
                val rows = mutableListOf<Pair<Long, String>>()
                db.query("SELECT `id`, `name` FROM `exercises` ORDER BY `id` ASC", emptyArray()).use { cursor ->
                    while (cursor.moveToNext()) {
                        rows += cursor.getLong(0) to (cursor.getString(1) ?: "")
                    }
                }
                val hasLoggedSets = hasTable(db, "logged_sets")
                for ((normalized, group) in rows.groupBy { it.second.trim().lowercase(Locale.ROOT) }) {
                    val survivorId = group.first().first
                    for ((duplicateId, _) in group.drop(1)) {
                        if (hasLoggedSets) {
                            db.execSQL("UPDATE `logged_sets` SET `exerciseId` = ? WHERE `exerciseId` = ?", arrayOf<Any>(survivorId, duplicateId))
                        }
                        db.execSQL("DELETE FROM `exercises` WHERE `id` = ?", arrayOf<Any>(duplicateId))
                    }
                    db.execSQL("UPDATE `exercises` SET `normalizedName` = ? WHERE `id` = ?", arrayOf<Any>(normalized, survivorId))
                }
                db.execSQL("DROP INDEX IF EXISTS `index_exercises_name`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercises_name` ON `exercises` (`name`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_normalizedName` ON `exercises` (`normalizedName`)")
            }
        }
        val MIGRATION_18_19 = object : Migration(18, 19) {
            private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }

            override fun migrate(db: SupportSQLiteDatabase) {
                // Existing exercises keep their behaviour through the type fallback until the
                // dataset reseed writes an explicit field list. Custom and edited rows stay empty,
                // which is a deliberate legacy-safe state rather than a guessed configuration.
                if (!hasColumn(db, "exercises", "supportedFields")) {
                    db.execSQL(
                        "ALTER TABLE `exercises` ADD COLUMN `supportedFields` TEXT NOT NULL DEFAULT ''"
                    )
                }
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }

            override fun migrate(db: SupportSQLiteDatabase) {
                // Every existing set was a top-level working or warm-up set. A null parent is the
                // explicit non-drop state: no row is guessed into a drop set from its position,
                // its load or its number. The legacy UID is deterministic so a draft or an old
                // backup can still be matched to the same row.
                if (!hasColumn(db, "logged_sets", "setUid")) {
                    db.execSQL(
                        "ALTER TABLE `logged_sets` ADD COLUMN `setUid` TEXT NOT NULL DEFAULT ''"
                    )
                }
                if (!hasColumn(db, "logged_sets", "parentSetUid")) {
                    db.execSQL(
                        "ALTER TABLE `logged_sets` ADD COLUMN `parentSetUid` TEXT"
                    )
                }
                if (!hasColumn(db, "logged_sets", "dropIndex")) {
                    db.execSQL(
                        "ALTER TABLE `logged_sets` ADD COLUMN `dropIndex` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                db.execSQL(
                    "UPDATE `logged_sets` SET `setUid` = 'legacy-' || `id` " +
                        "WHERE `setUid` IS NULL OR `setUid` = ''"
                )
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }

            override fun migrate(db: SupportSQLiteDatabase) {
                // Every existing set was a normal working set before warm-ups existed. The default
                // is the whole migration: no row can be guessed into a warm-up from its position or
                // load, and no value or timestamp is rewritten.
                if (!hasColumn(db, "logged_sets", "isWarmup")) {
                    db.execSQL(
                        "ALTER TABLE `logged_sets` ADD COLUMN `isWarmup` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                // Null means "inherit the existing rest default". A nullable column lets a set
                // distinguish an explicit 0 (no timer) from never having chosen a value.
                if (!hasColumn(db, "logged_sets", "restSecondsOverride")) {
                    db.execSQL(
                        "ALTER TABLE `logged_sets` ADD COLUMN `restSecondsOverride` INTEGER"
                    )
                }
            }
        }

        /**
         * Waits for the production open-time pass, but only when this process uses the
         * production singleton. Callers built on a hand-made database (tests) have no
         * open-time pass to wait for and must not block on a signal that will never fire.
         */
        suspend fun awaitInitialization() {
            if (INSTANCE == null) return
            initializationComplete.await()
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ironpulse_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24,
                        MIGRATION_24_25
                    )
                    .addCallback(DatabasePrepopulationCallback(context))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

        /**
         * The callback the app installs, exposed so a test can open the database exactly the way the
         * app does. A test that builds its own builder skips the reseed, which is where the upgrade
         * path is actually decided.
         */
        fun prepopulationCallback(context: Context): RoomDatabase.Callback =
            DatabasePrepopulationCallback(context)

    private class DatabasePrepopulationCallback(
        private val context: Context
    ) : RoomDatabase.Callback() {
        private val dbInitMutex = Mutex()
        private val callbackScope = CoroutineScope(
            SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, throwable ->
                Log.e("AppDatabase", "Database open work failed", throwable)
            }
        )
        @Volatile
        private var freshlyCreated = false

        /**
         * 08-006 (fresh installs): Room cannot declare CHECK constraints in @Entity, so
         * fresh databases get BEFORE INSERT/UPDATE triggers enforcing the same closed
         * vocabularies MIGRATION_24_25 adds as CHECKs on upgraded installs. Triggers are
         * invisible to Room's TableInfo validation. Writers already sanitize to these sets.
         */
        private fun installVocabularyTriggers(db: SupportSQLiteDatabase) {
            fun trigger(name: String, event: String, table: String, column: String, condition: String) {
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS `$name` BEFORE $event ON `$table` " +
                        "BEGIN SELECT RAISE(ABORT, 'invalid $table.$column') WHERE $condition; END"
                )
            }
            val categories = "('Chest', 'Back', 'Legs', 'Arms', 'Shoulders', 'Core', 'Calisthenics')"
            val types = "('STANDARD_WEIGHT', 'ADDED_WEIGHT', 'PURE_BODYWEIGHT', 'CARDIO')"
            trigger("trg_exercises_category_bi", "INSERT", "exercises", "category", "NEW.category NOT IN $categories")
            trigger("trg_exercises_category_bu", "UPDATE OF category", "exercises", "category", "NEW.category NOT IN $categories")
            trigger("trg_exercises_type_bi", "INSERT", "exercises", "exerciseType", "NEW.exerciseType NOT IN $types")
            trigger("trg_exercises_type_bu", "UPDATE OF exerciseType", "exercises", "exerciseType", "NEW.exerciseType NOT IN $types")
            trigger("trg_profile_unit_bi", "INSERT", "user_profile", "preferredUnit", "NEW.preferredUnit NOT IN ('kg', 'lb')")
            trigger("trg_profile_unit_bu", "UPDATE OF preferredUnit", "user_profile", "preferredUnit", "NEW.preferredUnit NOT IN ('kg', 'lb')")
            trigger("trg_chat_kind_bi", "INSERT", "chat_messages", "kind", "NEW.kind NOT IN ('TEXT', 'ROUTINE_PROPOSAL', 'NEW_ROUTINE_PROPOSAL')")
            trigger("trg_chat_kind_bu", "UPDATE OF kind", "chat_messages", "kind", "NEW.kind NOT IN ('TEXT', 'ROUTINE_PROPOSAL', 'NEW_ROUTINE_PROPOSAL')")
            trigger("trg_chat_status_bi", "INSERT", "chat_messages", "status", "NEW.status NOT IN ('NONE', 'PENDING', 'APPROVED', 'REJECTED', 'EXPIRED')")
            trigger("trg_chat_status_bu", "UPDATE OF status", "chat_messages", "status", "NEW.status NOT IN ('NONE', 'PENDING', 'APPROVED', 'REJECTED', 'EXPIRED')")
            trigger("trg_sched_weekday_bi", "INSERT", "scheduled_workout_days", "weekday", "NEW.weekday NOT BETWEEN 1 AND 7")
            trigger("trg_sched_weekday_bu", "UPDATE OF weekday", "scheduled_workout_days", "weekday", "NEW.weekday NOT BETWEEN 1 AND 7")
        }

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            freshlyCreated = true
            installVocabularyTriggers(db)
            callbackScope.launch {
                dbInitMutex.withLock {
                    val database = getInstance(context)

                    // 1. Seed the exercise catalog from the bundled dataset asset
                    DatasetSeeder.seedFresh(context, database.exerciseDao())
                    initializationComplete.complete(Unit)

                    // 2. No mock athlete data.
                    //
                    // There is deliberately no default profile, no sample weigh-ins, no demo sessions
                    // and no starter routines here. This app is a workout logger: an invented athlete
                    // ("Alex Stone") with invented history is indistinguishable from real data once it
                    // reaches the Progress tab, and an athlete who starts with someone else's history
                    // cannot tell their own numbers from it.
                    //
                    // The profile is created by the first run onboarding instead (see OnboardingScreen),
                    // and the routine templates live in PredefinedRoutines, offered as a choice the
                    // athlete makes rather than history that silently appears in their account.
                }
            }
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            installVocabularyTriggers(db)
            callbackScope.launch {
                dbInitMutex.withLock {
                    val database = getInstance(context)
                    val exerciseDao = database.exerciseDao()
                    val openStart = PerfTrace.start()
                    var phaseStart = openStart

                    // 1. Remove duplicate exercises if any exist in the local SQLite table
                    exerciseDao.deduplicateByName()
                    PerfTrace.mark("db.dedupe1", phaseStart)
                    phaseStart = PerfTrace.start()

                    // If database was just created in onCreate in this process, exercises are already fully populated
                    if (!freshlyCreated) {
                        // 2. Upsert the dataset catalog: new exercises are inserted, existing non
                        //    custom ones are refreshed in place (same row id), and custom exercises
                        //    are never touched.
                        DatasetSeeder.seed(context, exerciseDao)
                    }
                    PerfTrace.mark("db.datasetSeed", phaseStart)
                    phaseStart = PerfTrace.start()

                    // 3. Always ensure deduplicated again
                    exerciseDao.deduplicateByName()
                    PerfTrace.mark("db.dedupe2", phaseStart)
                    phaseStart = PerfTrace.start()

                    // 4. Correct custom exercises the editor saved with its old default.
                    //
                    //    The custom-exercise form defaults the equipment to "Bodyweight" and the
                    //    type to "Standard weight". The result was a bodyweight movement that asked
                    //    for a barbell load, logged 0 kg, and could never show the athlete's body
                    //    weight: the "everything reads 0KG" report on upgraded installs. Only rows
                    //    the athlete owns, whose equipment says Bodyweight, and whose entire history
                    //    has no external load are retagged. A custom row that has ever carried weight
                    //    is left exactly as it is.
                    exerciseDao.retagCustomBodyweightExercises()
                    PerfTrace.mark("db.retagBodyweight", phaseStart)
                    phaseStart = PerfTrace.start()

                    // 5. Logged sets keep the type they were recorded under. The catalog can be
                    //    reclassified (and its supported fields edited) without rewriting what the
                    //    athlete actually did; the field-driven UI reads the current configuration
                    //    from the exercise, not a historical set snapshot.

                    // 6. Fill any body weight snapshot that is still 0.
                    //
                    //    This belongs here rather than only in MIGRATION_10_11 because an installed
                    //    2.1.0 build may already be on schema 11 with zero rows, and then the
                    //    migration never runs again. The repair is idempotent: it only touches rows
                    //    that are still <= 0, so a snapshot that was already written is never
                    //    rewritten.
                    val liveProfileWeightKg = runCatching {
                        UserPreferencesRepository(context).storedProfileWeightKg()
                    }.getOrNull()
                    val profileWeightKg = liveProfileWeightKg
                        ?: database.userProfileDao().getProfileDirect()
                            ?.currentWeightKg
                            ?.takeIf { it > 0.0 }
                    database.workoutDao().repairMissingBodyWeights(profileWeightKg)
                    PerfTrace.mark("db.repairBodyWeights", phaseStart)
                    phaseStart = PerfTrace.start()

                    // 7. Bind the routines that were saved before the seven day model existed to
                    //    real weekdays.
                    //
                    //    The work is a transformation of the JSON the days live in, so it cannot be
                    //    done in SQL. It runs here, once, and every routine it has already done
                    //    carries a flag that keeps it from being looked at again.
                    migrateRoutineSchedules(database)
                    PerfTrace.mark("db.routineSchedules", phaseStart)
                    phaseStart = PerfTrace.start()

                    // 8. Split the 4.4 multi-day routines into standalone Routines and Schedules.
                    //    Legacy rows stay behind with modelVersion = 1 so old workout links remain
                    //    readable, while the new UI only sees modelVersion >= 2.
                    RoutineModelMigration.migrate(database)
                    PerfTrace.mark("db.routineModel", phaseStart)
                    PerfTrace.mark("db.open.total", openStart)
                    initializationComplete.complete(Unit)
                }
            }
        }
    }
}

/**
 * Binds the old numbered training days of the saved routines to real weekdays.
 *
 * Each routine is written on its own, so a run that is interrupted halfway leaves the routines
 * that are not done yet to be migrated the next time the app opens.
 */
private suspend fun migrateRoutineSchedules(database: AppDatabase) {
    val routineDao = database.savedRoutineDao()
    val outdated = routineDao.getRoutinesNeedingScheduleMigration()
    for (routine in outdated) {
        runCatching {
            val migrated = RoutineScheduleMigration.migrate(routine)
            if (migrated == null) {
                Log.w("AppDatabase", "Routine ${routine.id} could not be parsed; left for a later retry")
                return@runCatching
            }
            val current = routineDao.getRoutineById(routine.id) ?: return@runCatching
            if (current.scheduleVersion >= RoutineScheduleMigration.SCHEDULE_VERSION ||
                current.exercisesJson != routine.exercisesJson
            ) {
                return@runCatching
            }
            routineDao.updateRoutineSchedule(
                id = migrated.id,
                exercisesJson = migrated.exercisesJson,
                daysPerWeek = migrated.daysPerWeek,
                scheduleVersion = migrated.scheduleVersion
            )
        }.onFailure { throwable ->
            Log.e("AppDatabase", "Failed to migrate routine ${routine.id} to the seven day model", throwable)
        }
    }
}
