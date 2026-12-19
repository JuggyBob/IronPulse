package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.util.Locale

/**
 * How an exercise is logged, which decides which inputs a set shows.
 *
 * CARDIO exists because running and the other machine based movements cannot be expressed by the
 * other three. They have no meaningful "load" and no rep count either: the athlete records a
 * duration and a distance. Showing them a weight and a rep box produced "Bench" style logging for
 * "Run", which is why the dataset's own `cardio` body part needed its own type rather than being
 * forced into Bodyweight.
 */
object ExerciseType {
    const val STANDARD_WEIGHT = "STANDARD_WEIGHT"
    const val ADDED_WEIGHT = "ADDED_WEIGHT"
    const val PURE_BODYWEIGHT = "PURE_BODYWEIGHT"

    /** Distance based work: running, cycling, rowing, elliptical, stair machines. */
    const val CARDIO = "CARDIO"

    val ALL = listOf(STANDARD_WEIGHT, ADDED_WEIGHT, PURE_BODYWEIGHT, CARDIO)

    /**
     * The types whose load is (partly) the athlete's own body weight.
     *
     * Kept here rather than repeated as `type == ADDED_WEIGHT || type == PURE_BODYWEIGHT` at every
     * screen. A zero-load set of one of these types is bodyweight work; a zero-load
     * [STANDARD_WEIGHT] set is an empty bar and must never be given the athlete's weight.
     */
    val BODYWEIGHT = setOf(ADDED_WEIGHT, PURE_BODYWEIGHT)

    /** Whether [type] is one of the bodyweight types. */
    fun isBodyweight(type: String?): Boolean =
        type != null && BODYWEIGHT.any { it.equals(type.trim(), ignoreCase = true) }

    /** The types that record a distance alongside the time. */
    val DISTANCE_BASED = setOf(CARDIO)

    /**
     * Equipment the dataset marks for its cardio body part. Machine based movement is the reliable
     * signal, and it matches on the raw dataset spelling rather than the display spelling.
     */
    private val CARDIO_EQUIPMENT = setOf(
        "treadmill", "stepmill machine", "stationary bike", "elliptical machine",
        "skierg machine", "upper body ergometer", "rowing", "tire"
    )

    /**
     * Whether this exercise should be logged as distance work.
     *
     * Both signals are checked because neither is complete on its own: the dataset files
     * "Walking High Knees Lunge" under cardio while still describing it as bodyweight calisthenics,
     * and it files some treadmill work under legs.
     */
    fun isCardio(bodyPart: String, equipment: String, target: String): Boolean {
        if (bodyPart.trim().equals("cardio", ignoreCase = true)) return true
        if (equipment.trim().lowercase(Locale.ROOT) in CARDIO_EQUIPMENT) return true
        return target.trim().equals("cardiovascular system", ignoreCase = true)
    }
}

object MuscleCategory {
    const val CHEST = "Chest"
    const val BACK = "Back"
    const val LEGS = "Legs"
    const val SHOULDERS = "Shoulders"
    const val ARMS = "Arms"
    const val CORE = "Core"
    const val CALISTHENICS = "Calisthenics"

    val ALL = listOf(CHEST, BACK, LEGS, SHOULDERS, ARMS, CORE, CALISTHENICS)
}

@Immutable
@Entity(
    tableName = "exercises",
    indices = [
        Index(value = ["name"]),
        Index(value = ["normalizedName"], unique = true),
        Index(value = ["sourceId"]),
        Index(value = ["sourceIdKey"], unique = true)
    ]
)
data class Exercise(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    /** Muscle group chip this exercise belongs to (Chest, Back, Legs, ...). */
    val category: String,
    /** Body part targeted, using the dataset vocabulary (chest, upper legs, waist, ...). */
    val bodyPart: String = "",
    /** Primary target muscle (e.g. "pectorals", "abs"). */
    val target: String = "",
    /** Synergist muscles, stored as a JSON array string. */
    val secondaryMuscles: String = "[]",
    val exerciseType: String,
    /** Step by step instructions in English, from the dataset. */
    val instructions: String = "",
    /** Legacy free text kept for exercises created before the dataset catalog existed. */
    val description: String = "",
    val equipment: String = "Bodyweight",
    /**
     * Path of the animation GIF inside the exercises dataset (e.g. "videos/0025-....gif").
     * Resolved to a remote URL by the media pipeline; never bundled in the apk.
     */
    @ColumnInfo(defaultValue = "")
    val mediaPath: String = "",
    /**
     * A local content:// uri for an image or video the athlete attached from their own gallery.
     *
     * Empty unless they picked one, and only ever set on exercises they own (see
     * [ExerciseMedia.isUserOwnedMedia]): the shipped library is locked, so a dataset row can never
     * be given someone else's media. Takes precedence over [mediaPath] wherever media is shown.
     */
    @ColumnInfo(defaultValue = "")
    val customMediaUri: String = "",
    /**
     * Whether [customMediaUri] is a video rather than a still image.
     *
     * Stored instead of inferred: a gallery `content://` uri normally has no file extension, so
     * there is nothing to infer from, and guessing wrong means decoding a video as a still and
     * showing an empty frame.
     */
    @ColumnInfo(defaultValue = "0")
    val customMediaIsVideo: Boolean = false,
    /** The dataset record id ("0025") this exercise was imported from, or "" for legacy rows. */
    val sourceId: String = "",
    /**
     * True for exercises the user or the AI created. Both can be edited or deleted; the built-in
     * library is locked and can never be modified. Replaces the old isUserCreated flag.
     */
    val isCustom: Boolean = false,
    /**
     * True for the exercises the AI parser registered on its own (never typed by the user).
     * They are editable/deletable like the user's own exercises, but the UI always labels them
     * as AI generated so the two are never confused.
     */
    val isAiGenerated: Boolean = false,
    /**
     * Explicit supported set-input fields, stored as a compact comma-separated list of stable
     * [ExerciseField] ids. Empty means a legacy/default row, which falls back to [exerciseType].
     * Tags/type never override a non-empty explicit configuration.
     */
    @ColumnInfo(defaultValue = "")
    val supportedFields: String = "",
    /**
     * name.trim().lowercase(Locale.ROOT), the identity the app matches exercises by.
     * Stored so that identity is enforceable by a unique index (08-003) instead of being
     * re-derived (and silently deduplicated) on every database open.
     */
    @ColumnInfo(defaultValue = "")
    val normalizedName: String = name.trim().lowercase(Locale.ROOT),
    /**
     * Partial-unique mirror of [sourceId] (08-004): the non-blank sourceId, or null for the
     * many legacy/custom rows whose sourceId is "". SQLite unique indexes treat NULLs as
     * distinct, so the unique index on this column enforces sourceId uniqueness exactly
     * where a plain unique index on sourceId itself would collide on the shared "" value.
     */
    val sourceIdKey: String? = sourceId.ifBlank { null }
) {
    /** The authoritative ordered fields this exercise can record. */
    val exerciseFields: List<ExerciseField>
        get() = ExerciseFieldCatalog.effectiveFields(this)

    val primaryFields: List<ExerciseField>
        get() = ExerciseFieldCatalog.primaryFields(exerciseFields)

    val detailFields: List<ExerciseField>
        get() = ExerciseFieldCatalog.detailFields(exerciseFields)

    /** Synergist muscles as a list, parsed from the stored JSON array. */
    val secondaryMuscleList: List<String>
        get() = parseMuscleList(secondaryMuscles)

    /**
     * True for the exercises the athlete created themselves.
     *
     * An exercise the AI registered is custom too, so [isCustom] alone would claim it as the
     * athlete's own. The AI flag is the more specific fact about who made it, so it wins.
     */
    val isUserCreated: Boolean
        get() = isCustom && !isAiGenerated

    /** True for the exercises the AI registered on its own. */
    val isAiCreated: Boolean
        get() = isAiGenerated

    companion object {
        /**
         * Parses the stored muscle list without org.json.
         *
         * org.json is stubbed out in JVM unit tests (it ships as part of the Android runtime), so
         * anything that has to be covered by a plain test cannot use it. It is also only ever handed
         * a short array of muscle names, so a small hand written parser is both simpler and testable.
         */
        fun parseMuscleList(raw: String): List<String> {
            val trimmed = raw.trim()
            if (trimmed.length < 2) return emptyList()
            if (!trimmed.startsWith('[') || !trimmed.endsWith(']')) return emptyList()

            val result = mutableListOf<String>()
            val current = StringBuilder()
            var inQuotes = false
            var escaped = false
            var segmentQuoted = false

            fun flushSegment() {
                val segment = current.toString()
                // Quoted segments keep their spaces; unquoted segments are trimmed.
                val value = if (segmentQuoted) segment else segment.trim()
                if (value.isNotEmpty()) result += value
                current.setLength(0)
                segmentQuoted = false
            }

            var index = 1
            val end = trimmed.length - 1
            while (index < end) {
                val char = trimmed[index]
                when {
                    escaped -> {
                        when (char) {
                            'n' -> current.append('\n')
                            't' -> current.append('\t')
                            'r' -> current.append('\r')
                            'b' -> current.append('\b')
                            'f' -> current.append('\u000C')
                            'u' -> {
                                val hex = trimmed.substring(index + 1, (index + 5).coerceAtMost(end))
                                if (hex.length != 4 ||
                                    hex.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }
                                ) {
                                    return emptyList()
                                }
                                current.append(hex.toInt(16).toChar())
                                index += 4
                            }
                            else -> current.append(char)
                        }
                        escaped = false
                    }
                    char == '\\' && inQuotes -> escaped = true
                    char == '"' -> {
                        if (!inQuotes) {
                            if (current.toString().isBlank()) current.setLength(0)
                            segmentQuoted = true
                        }
                        inQuotes = !inQuotes
                    }
                    char == ',' && !inQuotes -> flushSegment()
                    else -> current.append(char)
                }
                index++
            }
            // An unterminated string (or trailing escape) is malformed, not a shorter list.
            if (inQuotes || escaped) return emptyList()
            flushSegment()
            return result
        }
    }
}

@Immutable
@Entity(
    tableName = "workout_sessions",
    indices = [Index(value = ["startTime"])]
)
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long = System.currentTimeMillis(),
    val notes: String = "",
    /**
     * The saved routine this session fulfilled, or 0 for a quick workout.
     *
     * The streak needs an explicit link rather than a title comparison: a routine can be renamed,
     * and two routines can share a day title.
     */
    @ColumnInfo(defaultValue = "0")
    val routineId: Long = 0L,
    /** The weekday of the planned routine day, 1 = Monday ... 7 = Sunday, or 0 when unscheduled. */
    @ColumnInfo(defaultValue = "0")
    val routineWeekday: Int = 0,
    /**
     * The local start-of-day of the planned routine day this session fulfilled, or 0 for a quick
     * workout. This is the date the streak credits, not necessarily the date the athlete pressed
     * start: a scheduled Monday session completed late still belongs to Monday.
     */
    @ColumnInfo(defaultValue = "0")
    val plannedDate: Long = 0L,
    /**
     * The timezone-stable `yyyyMMdd` key of [plannedDate]. New sessions set both; legacy rows can
     * fall back to deriving the key from [plannedDate].
     */
    @ColumnInfo(defaultValue = "0")
    val plannedDateKey: Long = 0L,
    /** The Schedule that supplied this workout, or 0 for a standalone routine/quick workout. */
    @ColumnInfo(defaultValue = "0")
    val scheduleId: Long = 0L,
    /** The Schedule goal strategy captured when the workout started. */
    @ColumnInfo(defaultValue = "")
    val scheduleGoal: String = ""
)

/**
 * One planned day of the athlete's active routine.
 *
 * A row is materialized for every calendar date in the tracking horizon, including rest days
 * (`exerciseCount = 0`). Past rows are never rewritten; when the routine changes, only today and
 * future rows are replaced. That is what lets the streak honour the schedule as it was on each
 * date instead of reinterpreting history through the newest routine.
 */
@Immutable
@Entity(
    tableName = "scheduled_workout_days",
    indices = [Index(value = ["routineId"])]
)
data class ScheduledWorkoutDay(
    /**
     * Local midnight of the planned date, kept for display/order only. Identity is [dateKey]:
     * after a timezone move the same calendar date gets a different epoch, so keying on this
     * value would duplicate the day.
     */
    val dateStart: Long,
    /** Timezone-stable `yyyyMMdd` date key; 0 on rows written before the key existed. */
    @PrimaryKey
    val dateKey: Long = 0L,
    /** Owning SchedulePlan id (single active-schedule materialization), despite the name. */
    val routineId: Long,
    /** 1 = Monday ... 7 = Sunday. */
    val weekday: Int,
    val dayTitle: String = "",
    /** The number of prescribed exercises; 0 is a planned rest day. */
    val exerciseCount: Int = 0,
    val capturedAt: Long = System.currentTimeMillis()
)

/**
 * A weekly training plan.
 *
 * The Schedule owns seven weekday slots and a goal strategy. It never owns exercise prescriptions;
 * each slot points at one [SavedRoutine] identifier, and a null slot is a rest day.
 */
@Immutable
@Entity(
    tableName = "schedules",
    indices = [Index(value = ["createdAt"])]
)
data class SchedulePlan(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val goal: String = "Strength & Muscle Growth",
    val createdAt: Long = System.currentTimeMillis(),
    /** The legacy multi-day routine this Schedule was migrated from, or 0 for a new plan. */
    @ColumnInfo(defaultValue = "0")
    val legacyRoutineId: Long = 0L
)

/**
 * One weekday slot of a [SchedulePlan].
 *
 * `weekday` is the stable ISO identity, 1 = Monday ... 7 = Sunday. It is independent of the
 * user's week-start presentation preference. A null [routineId] is a rest day.
 */
@Immutable
@Entity(
    tableName = "schedule_days",
    primaryKeys = ["scheduleId", "weekday"],
    indices = [Index(value = ["routineId"])]
)
data class ScheduleDaySlot(
    val scheduleId: Long,
    val weekday: Int,
    val routineId: Long? = null
)

/**
 * A session together with its sets, resolved in a single transaction.
 *
 * The activity heat map needs the training time and the lifted volume of every day, so it reads the
 * sets of every session as well instead of querying them one by one.
 */
data class SessionWithSets(
    @Embedded val session: WorkoutSession,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val sets: List<LoggedSet>
)

@Immutable
@Entity(
    tableName = "logged_sets",
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["exerciseId"]),
        Index(value = ["exerciseName"]),
        Index(value = ["timestamp"])
    ]
)
data class LoggedSet(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val exerciseType: String,
    val setNumber: Int,
    val weight: Double = 0.0,
    val addedWeight: Double = 0.0,
    val reps: Int = 0,
    val holdDurationSeconds: Int = 0,
    /**
     * Distance covered in kilometres, for [ExerciseType.CARDIO] sets only.
     *
     * Always stored in km, like every other weight in the app, and converted for display the same way.
     * 0 means "not recorded", which is the right reading for a set that is not distance based.
     */
    @ColumnInfo(defaultValue = "0")
    val distanceKm: Double = 0.0,
    val isCompleted: Boolean = true,
    val timestamp: Long = System.currentTimeMillis(),
    /**
     * The athlete's body weight at the moment this set was logged, in kilograms.
     *
     * Stored rather than looked up because the body weight changes: a set logged last month was
     * done at the body weight of last month, and reading today's number for it would rewrite the
     * history every time the athlete weighs in. The isolated weight tag, the volume maths and the
     * one rep max all read this instead of the current profile weight.
     *
     * 0 means "not recorded". Migration 10 -> 11 fills every row that predates the field with the
     * best historical value available, and finishing a workout stamps the final profile weight on
     * every set it saves, so a stored 0 should only ever be seen on a set that is still in progress.
     */
    @ColumnInfo(defaultValue = "0")
    val bodyWeightKg: Double = 0.0,
    /**
     * Whether this individual set was a warm-up set.
     *
     * This is deliberately a set-level property, never an exercise- or workout-level flag: the
     * athlete may warm up on one set and work on the next. It persists through drafts, history and
     * backups. Missing values from before schema 17 always read as false.
     */
    @ColumnInfo(defaultValue = "0")
    val isWarmup: Boolean = false,
    /**
     * A rest duration chosen for this set, in seconds, or null to inherit the existing default.
     *
     * Null is the important case: it means "use the Routine exercise default or the existing manual
     * timer behaviour", so an old set and a newly added set both keep the old rest semantics. A
     * non-null value applies only to this set and never rewrites the global or exercise default.
     */
    val restSecondsOverride: Int? = null,
    /**
     * Stable identity for this set while it is still in memory.
     *
     * The database id is 0 until a workout is saved, and set numbers are reused by drop sets and
     * rewritten when sets are deleted. The UID is what parent-child links and draft/backup
     * round trips use instead of positions or transient row ids.
     */
    @ColumnInfo(defaultValue = "")
    val setUid: String = "",
    /**
     * The setUid of the main set this row continues, or null for a main set.
     *
     * A drop set is a direct child of exactly one main set. It is never a top-level set with a
     * decorative label, and it is never nested more than one level.
     */
    val parentSetUid: String? = null,
    /** 1-based order among the children of [parentSetUid]; 0 for a main set. */
    @ColumnInfo(defaultValue = "0")
    val dropIndex: Int = 0,
    /**
     * Stable superset pair identity shared by the two exercises performed together.
     *
     * Null means the exercise was not part of a superset. A non-null value must appear on exactly
     * two exercises in the session; historical sessions never guess a value from adjacency.
     */
    val supersetGroupId: String? = null,
    /**
     * Canonical Rating of Perceived Exertion for this set, 6.0 through 10.0.
     *
     * RIR is a presentation of the same value (10 - RPE, with 4+ at RPE 6). Null means the athlete
     * did not record effort; it is never backfilled or inferred from load/reps.
     */
    val effortRpe: Double? = null
) {
    /** Whether this set records a distance rather than a load. */
    val isDistanceBased: Boolean get() =
        ExerciseType.DISTANCE_BASED.any { it.equals(exerciseType.trim(), ignoreCase = true) }

    /** A drop set is any row with an explicit parent reference. */
    val isDropSet: Boolean get() = !parentSetUid.isNullOrBlank()

    companion object {
        fun newUid(): String = java.util.UUID.randomUUID().toString()
    }
}

@Immutable
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey
    val id: Int = 1,
    val name: String = "Athlete",
    val heightCm: Double = 178.0,
    val currentWeightKg: Double = 0.0,
    val targetWeightKg: Double = 78.0,
    val age: Int = 26,
    val preferredUnit: String = "kg",
    val fitnessLevel: String = "Intermediate"
)

@Immutable
@Entity(
    tableName = "saved_routines",
    indices = [Index(value = ["createdAt"])]
)
data class SavedRoutine(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String,
    val daysPerWeek: Int = 3,
    val goal: String = "Hypertrophy & Strength",
    val exercisesJson: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * Whether the days of this routine are real weekdays yet.
     *
     * 0 means the routine still carries the old numbered training days, which are bound to the days
     * of the week the first time the routine is read. 1 means it is already in the seven day
     * format. See [com.example.data.db.RoutineScheduleMigration].
     */
    @ColumnInfo(defaultValue = "0")
    val scheduleVersion: Int = 0,
    /**
     * 0 = legacy multi-day routine awaiting conversion, 1 = legacy routine kept only for history,
     * 2 = the new single-workout Routine format.
     */
    @ColumnInfo(defaultValue = "0")
    val modelVersion: Int = 0
) {
    val isSingleWorkout: Boolean get() = modelVersion >= 2
}

@Immutable
@Entity(
    tableName = "body_weight_logs",
    indices = [Index(value = ["timestamp"])]
)
data class BodyWeightLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val weightKg: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Immutable
@Entity(
    tableName = "chat_sessions",
    indices = [Index(value = ["lastUpdatedAt"])]
)
data class ChatSession(
    @PrimaryKey
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String = "New Chat",
    val createdAt: Long = System.currentTimeMillis(),
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "chat_messages",
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["timestamp"])
    ]
)
data class ChatMessageEntity(
    @PrimaryKey
    val id: String = java.util.UUID.randomUUID().toString(),
    val sessionId: String,
    val sender: String, // "USER" or "AI"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    /** TEXT for an ordinary message, ROUTINE_PROPOSAL for an approval card. */
    @ColumnInfo(defaultValue = "TEXT")
    val kind: String = ChatMessageKind.TEXT,
    /** Structured proposal payload for a ROUTINE_PROPOSAL message; empty for text. */
    @ColumnInfo(defaultValue = "")
    val payloadJson: String = "",
    /** NONE for text, PENDING/APPROVED/REJECTED/EXPIRED for a proposal. */
    @ColumnInfo(defaultValue = "NONE")
    val status: String = ChatMessageStatus.NONE
)

object ChatMessageKind {
    const val TEXT = "TEXT"
    const val ROUTINE_PROPOSAL = "ROUTINE_PROPOSAL"

    /** A complete new routine proposed by the AI Coach, saved only after approval. */
    const val NEW_ROUTINE_PROPOSAL = "NEW_ROUTINE_PROPOSAL"
}

object ChatMessageStatus {
    const val NONE = "NONE"
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val EXPIRED = "EXPIRED"
}

/**
 * An immutable AI comparison generated after a completed workout.
 *
 * The summary belongs to exactly one workout through [workoutId]. The unique index is the
 * immutability guard: a second generation attempt must find this row and must not replace it.
 */
@Immutable
@Entity(
    tableName = "workout_ai_summaries",
    indices = [
        Index(value = ["workoutId"], unique = true),
        Index(value = ["createdAt"])
    ]
)
data class WorkoutAiSummary(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val workoutId: Long,
    val summaryMarkdown: String,
    val provider: String = "",
    val model: String = "",
    /** The previous session used for the comparison, or 0 when none was available. */
    @ColumnInfo(defaultValue = "0")
    val previousWorkoutId: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * A Gemini monthly strength summary generated from the Progress tab.
 * Kept so the athlete can re-read and delete past reports.
 */
@Immutable
@Entity(
    tableName = "gemini_summaries",
    indices = [Index(value = ["createdAt"])]
)
data class GeminiSummary(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val exerciseName: String,
    val report: String,
    val windowDays: Int = 30,
    val daysLogged: Int = 0,
    val setCount: Int = 0,
    val bestOneRm: Double = 0.0,
    val trendPercent: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

