package com.example

import com.example.data.model.AiRoutineSchedule
import com.example.data.model.LocalDateKey
import com.example.data.model.PlanGoals
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.RoutineSchedule
import com.example.data.model.ScheduleTemplates
import com.example.data.model.ScheduledWorkout
import com.example.data.model.Weekday
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

/**
 * Pins the schedule-template invariants, numeric-day handling and LocalDateKey
 * validity rules from F2 (10-014). Timezone is pinned so midnight-derived keys
 * cannot flake on a host-zone boundary.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScheduleAndDateKeyTest {

    private lateinit var originalZone: TimeZone

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    @Test
    fun everyScheduleTemplateUsesDistinctWeekdays() {
        assertTrue(ScheduleTemplates.all.isNotEmpty())
        val ids = ScheduleTemplates.all.map { it.id }
        assertEquals("template ids must be unique", ids.size, ids.distinct().size)
        for (template in ScheduleTemplates.all) {
            val weekdays = template.days.map { it.weekday }
            assertEquals(
                "template " + template.id + " must not stack two sessions on one weekday",
                weekdays.size, weekdays.distinct().size
            )
            assertTrue(
                "template " + template.id + " weekdays must be real weekdays",
                weekdays.all { it in 1..Weekday.COUNT }
            )
            assertEquals(template.days.count { it.exercises.isNotEmpty() }, template.trainingDays)
            for (day in template.days) {
                for (exercise in day.exercises) {
                    assertTrue(exercise.name.isNotBlank())
                    assertTrue(exercise.sets >= 1)
                    assertTrue(exercise.reps >= 0)
                }
            }
        }
    }

    @Test
    fun everyTemplateGoalIsACanonicalPlanGoal() {
        for (template in ScheduleTemplates.all) {
            assertTrue(
                "goal of " + template.id + " must be canonical: " + template.goal,
                template.goal in PlanGoals.all
            )
        }
    }

    @Test
    fun planGoalResourceIdsResolveForCanonicalAndAliasGoalsOnly() {
        for (goal in PlanGoals.all) {
            assertNotNull("label for " + goal, PlanGoals.labelResId(goal))
            assertNotNull("description for " + goal, PlanGoals.descriptionResId(goal))
        }
        assertNotNull(PlanGoals.labelResId("Strength"))
        assertNull(PlanGoals.labelResId("No Such Goal"))
        assertNull(PlanGoals.descriptionResId("No Such Goal"))
    }

    @Test
    fun numericDayStringIsAPositionNotAWeekday() {
        // 10-008: {"day":"3"} is the third position in the routine, so it stays
        // unassigned here and the schedule lays it out from the week start.
        assertEquals(0, AiRoutineSchedule.weekdayNamedIn(JSONObject("""{"day":"3"}""")))
        assertEquals(0, AiRoutineSchedule.weekdayNamedIn(JSONObject("""{"day":3}""")))
        assertEquals(3, AiRoutineSchedule.weekdayNamedIn(JSONObject("""{"day":"Wednesday"}""")))
        assertEquals(5, AiRoutineSchedule.weekdayNamedIn(JSONObject("""{"weekday":"Friday"}""")))
        assertEquals(3, AiRoutineSchedule.weekdayNamedIn(JSONObject("""{"weekday":"3"}""")))
        assertEquals(0, AiRoutineSchedule.weekdayNamedIn(JSONObject("""{"sets":3}""")))
    }

    @Test
    fun weekdayForSlotWrapsOverflowDeterministically() {
        assertEquals(Weekday.MONDAY, RoutineSchedule.weekdayForSlot(1, true))
        assertEquals(Weekday.SUNDAY, RoutineSchedule.weekdayForSlot(7, true))
        // Slot 8 wraps within the week instead of overflowing or hanging.
        assertEquals(Weekday.MONDAY, RoutineSchedule.weekdayForSlot(8, true))
        assertEquals(Weekday.SUNDAY, RoutineSchedule.weekdayForSlot(1, false))
        assertEquals(Weekday.MONDAY, RoutineSchedule.weekdayForSlot(0, true))
        assertEquals(Weekday.MONDAY, RoutineSchedule.weekdayForSlot(-5, true))
        val huge = RoutineSchedule.weekdayForSlot(Int.MAX_VALUE, true)
        assertTrue(huge in 1..Weekday.COUNT)
        assertEquals(Weekday.MONDAY, huge)
    }

    @Test
    fun buildDaysJoinsOverflowSlotOntoLastFreeWeekday() {
        val workouts = (1..8).map { slot ->
            ScheduledWorkout(
                item = RoutineExerciseItem(
                    exerciseName = "Exercise " + slot, weekday = 0
                ),
                weekday = 0,
                slot = slot
            )
        }
        val days = RoutineSchedule.buildDays(workouts, weekStartsOnMonday = true)
        assertEquals(7, days.size)
        assertEquals(8, days.sumOf { it.exercises.size })
        val sunday = days.first { it.weekday == Weekday.SUNDAY }
        assertEquals("the overflow slot joins the last day instead of being dropped", 2, sunday.exercises.size)
    }

    @Test
    fun localDateKeyRejectsImpossibleDates() {
        assertEquals(20260131L, LocalDateKey.keyOf(2026, 1, 31))
        assertEquals(20240229L, LocalDateKey.keyOf(2024, 2, 29))
        assertEquals(0L, LocalDateKey.keyOf(2026, 2, 29))
        assertEquals(0L, LocalDateKey.keyOf(2026, 4, 31))
        assertEquals(0L, LocalDateKey.keyOf(2026, 13, 1))
        assertEquals(0L, LocalDateKey.keyOf(2026, 1, 0))
        assertEquals(0L, LocalDateKey.keyOf(0L))
        assertEquals(0L, LocalDateKey.keyOf(-1L))
    }

    @Test
    fun localDateKeyInvalidKeysHaveNoTimestampAndDoNotAdvance() {
        assertEquals(0L, LocalDateKey.timestampOf(0L))
        assertEquals(0L, LocalDateKey.timestampOf(20260230L))
        assertEquals(0L, LocalDateKey.timestampOf(20261301L))
        assertEquals(0L, LocalDateKey.plusDays(20260230L, 1))
        assertEquals(0, LocalDateKey.isoDayOfWeek(20260230L))
        assertEquals(0L, LocalDateKey.startOfWeekKey(0L, true))
    }

    @Test
    fun localDateKeyArithmeticStaysOnRealDates() {
        assertEquals(20260201L, LocalDateKey.plusDays(20260131L, 1))
        assertEquals(20260131L, LocalDateKey.plusDays(20260201L, -1))
        assertEquals(20240229L, LocalDateKey.plusDays(20240228L, 1))
        // 31 January 2026 was a Saturday (ISO 6).
        assertEquals(6, LocalDateKey.isoDayOfWeek(20260131L))
        assertEquals(20260126L, LocalDateKey.startOfWeekKey(20260131L, true))
        assertEquals(20260125L, LocalDateKey.startOfWeekKey(20260131L, false))
        val stamped = LocalDateKey.timestampOf(20260131L)
        assertTrue(stamped > 0L)
        assertEquals(20260131L, LocalDateKey.keyOf(stamped))
    }
}
