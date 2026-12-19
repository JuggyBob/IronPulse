/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * New standalone code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.widget

import android.content.Context
import androidx.room.withTransaction
import com.example.R
import com.example.data.db.AppDatabase
import com.example.data.model.ActivityHeatmap
import com.example.data.model.AndroidWidgetThemes
import com.example.data.model.HomeDashboard
import com.example.data.model.LocalDateKey
import com.example.data.model.ProfileMetrics
import com.example.data.model.RoutineParser
import com.example.data.model.SessionWithSets
import com.example.data.model.Weekday
import com.example.data.model.WeightConversion
import com.example.data.model.WeightUnit
import com.example.data.model.WorkoutStreak
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import java.util.Locale

data class WidgetStreakData(
    val current: Int,
    val best: Int,
    val alive: Boolean
)

data class WidgetWeeklyDay(
    val label: String,
    val completed: Boolean,
    val isToday: Boolean
)

data class WidgetWeeklyData(
    val days: List<WidgetWeeklyDay>,
    val workoutDay: Boolean,
    val workoutName: String
)

data class WidgetProfileData(
    val name: String,
    val weight: String,
    val height: String,
    val bmi: String,
    val hasProfile: Boolean
)

data class WidgetSnapshot(
    val streak: WidgetStreakData,
    val weekly: WidgetWeeklyData,
    val profile: WidgetProfileData,
    val themes: AndroidWidgetThemes
)

/**
 * One read of the app's real persisted state for all three launcher widgets.
 *
 * The streak uses [WorkoutStreak.calculate], the same function as the in-app streak, and the seven
 * days use [ActivityHeatmap.startOfDay], the same local calendar boundary as Progress and Home.
 */
object WorkoutWidgetDataSource {

    suspend fun load(context: Context): WidgetSnapshot = load(
        context = context,
        db = AppDatabase.getInstance(context),
        prefs = UserPreferencesRepository(context)
    )

    /**
     * Testable core. Production supplies the app singleton and preference repository; tests can
     * supply an in-memory database without touching the process-wide app database. [context] is
     * used only to resolve localized widget strings, so a language change re-renders correct text.
     */
    internal suspend fun load(
        context: Context,
        db: AppDatabase,
        prefs: UserPreferencesRepository,
        now: Long = System.currentTimeMillis()
    ): WidgetSnapshot {
        val localizedContext = WidgetLocaleFormatting.localizedContext(context)
        val locale = WidgetLocaleFormatting.currentLocale(localizedContext)
        val settings = prefs.appSettingsFlow.first()
        val themes = prefs.androidWidgetThemesFlow.first()
        val activeScheduleId = prefs.activeScheduleIdFlow.first()

        val room = db.withTransaction {
            WidgetRoomData(
                schedule = db.scheduleDao().getAllScheduleDaysOnce(),
                sessions = db.workoutDao().getAllSessionsWithSetsOnce(),
                routines = db.savedRoutineDao().getAllRoutinesOnce(),
                exercises = db.exerciseDao().getAllExercisesList(),
                roomProfile = db.userProfileDao().getProfileDirect(),
                schedules = db.schedulePlanDao().getAllSchedulesOnce(),
                slots = db.schedulePlanDao().getAllScheduleSlotsOnce()
            )
        }
        val streak = WorkoutStreak.calculate(
            schedule = room.schedule,
            sessions = room.sessions,
            today = now,
            weekStartsOnMonday = settings.weekStartsOnMonday
        )

        val todayKey = LocalDateKey.keyOf(now)
        val todayWeekday = LocalDateKey.isoDayOfWeek(todayKey)
        val activeSchedule = room.schedules.firstOrNull { it.id == activeScheduleId }
        val todaySlot = if (activeSchedule == null) {
            null
        } else {
            room.slots.firstOrNull {
                it.scheduleId == activeSchedule.id && it.weekday == todayWeekday
            }
        }
        val todayRoutine = todaySlot?.routineId?.let { id ->
            room.routines.firstOrNull { it.id == id && it.modelVersion >= 2 }
        }
        val todayItems = todayRoutine?.let {
            runCatching { RoutineParser.parseSingleWorkout(it.exercisesJson, room.exercises) }
                .getOrElse { emptyList() }
        }.orEmpty()
        var workoutDay = todayItems.isNotEmpty()
        var workoutName = if (workoutDay) {
            todayRoutine?.name?.takeIf { it.isNotBlank() }
                ?: WidgetLocaleFormatting.localizedWeekday(todayWeekday, locale)
        } else {
            ""
        }
        // A slot that points at a missing, legacy-version or unparseable routine must not be
        // reported as a planned rest day; fall through to the legacy resolution instead. A
        // schedule with no slot for today is a genuine rest day and stays one.
        if (!workoutDay && (activeSchedule == null || todaySlot != null)) {
            val legacyRow = room.schedule.firstOrNull { day ->
                (day.dateKey.takeIf { it > 0L } ?: LocalDateKey.keyOf(day.dateStart)) == todayKey
            }
            if (legacyRow != null) {
                workoutDay = legacyRow.exerciseCount > 0
                workoutName = if (workoutDay) {
                    legacyRow.dayTitle.ifBlank { WidgetLocaleFormatting.localizedWeekday(legacyRow.weekday, locale) }
                } else {
                    ""
                }
            } else {
                val legacyActiveId = prefs.activeRoutineIdFlow.first()
                val legacyRoutine = room.routines.firstOrNull {
                    it.id == legacyActiveId && it.modelVersion < 2
                }
                if (legacyRoutine != null) {
                    val legacyDay = runCatching {
                        RoutineParser.parseWeek(
                            legacyRoutine.exercisesJson,
                            room.exercises,
                            settings.weekStartsOnMonday
                        ).firstOrNull { it.weekday == todayWeekday }
                    }.getOrNull()
                    workoutDay = legacyDay != null && legacyDay.exercises.isNotEmpty()
                    workoutName = if (workoutDay) {
                        legacyDay?.dayTitle?.ifBlank { legacyRoutine.name }
                            ?.takeIf { it.isNotBlank() }
                            ?: WidgetLocaleFormatting.localizedWeekday(todayWeekday, locale)
                    } else {
                        ""
                    }
                }
            }
        }

        val week = HomeDashboard.rollingWindow(now)
        // One pass over the sessions instead of a full scan per week day.
        val completedDays = HashSet<Long>()
        for (wrapper in room.sessions) {
            if (wrapper.sets.any { it.isCompleted }) {
                completedDays += ActivityHeatmap.startOfDay(wrapper.session.startTime)
            }
        }
        val todayStart = ActivityHeatmap.startOfDay(now)
        val weeklyDays = week.map { dayStart ->
            WidgetWeeklyDay(
                label = dayLabel(dayStart, locale),
                completed = dayStart in completedDays,
                isToday = dayStart == todayStart
            )
        }

        // Match MainViewModel.userProfile exactly: the DataStore copy is live, but its weight can
        // be 0 on an upgraded install, so the Room row supplies that one missing number.
        val prefProfile = prefs.userProfileFlow.first()
        val roomProfile = room.roomProfile
        val profile = when {
            prefProfile != null -> prefProfile.copy(
                currentWeightKg = prefProfile.currentWeightKg.takeIf { it > 0.0 }
                    ?: roomProfile?.currentWeightKg?.takeIf { it > 0.0 }
                    ?: 0.0
            )
            roomProfile != null -> roomProfile
            else -> null
        }
        val unit = WeightUnit.fromLabel(profile?.preferredUnit)
        val weightKg = profile?.currentWeightKg?.takeIf { it > 0.0 }
        val heightCm = profile?.heightCm?.takeIf { it > 0.0 }
        val profileData = WidgetProfileData(
            name = profile?.name?.takeIf { it.isNotBlank() }
                ?: localizedContext.getString(
                    if (profile != null) R.string.widget_profile_name_fallback
                    else R.string.widget_profile_missing
                ),
            weight = if (weightKg != null && weightKg > 0.0) {
                WeightConversion.format(weightKg, unit)
            } else {
                localizedContext.getString(R.string.widget_value_unavailable)
            },
            height = if (heightCm != null && heightCm > 0.0) {
                localizedContext.getString(R.string.widget_profile_height_value, heightCm.roundToInt())
            } else {
                localizedContext.getString(R.string.widget_value_unavailable)
            },
            bmi = ProfileMetrics.bmiText(weightKg ?: 0.0, heightCm ?: 0.0),
            hasProfile = profile != null
        )

        return WidgetSnapshot(
            streak = WidgetStreakData(
                current = streak.currentStreak,
                best = streak.bestStreak,
                alive = streak.isAlive
            ),
            weekly = WidgetWeeklyData(
                days = weeklyDays,
                workoutDay = workoutDay,
                workoutName = workoutName
            ),
            profile = profileData,
            themes = themes
        )
    }

    private fun dayLabel(dayStart: Long, locale: Locale): String =
        WidgetLocaleFormatting.localizedWeekday(Weekday.of(dayStart), locale)

    private data class WidgetRoomData(
        val schedule: List<com.example.data.model.ScheduledWorkoutDay>,
        val sessions: List<SessionWithSets>,
        val routines: List<com.example.data.model.SavedRoutine>,
        val exercises: List<com.example.data.model.Exercise>,
        val roomProfile: com.example.data.model.UserProfile?,
        val schedules: List<com.example.data.model.SchedulePlan>,
        val slots: List<com.example.data.model.ScheduleDaySlot>
    )
}
