/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.ExerciseType
import com.example.data.model.LoggedSet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExerciseHistoryPaginationTest {

    private lateinit var db: AppDatabase
    private lateinit var previousTimeZone: TimeZone

    // The DAO groups days with SQLite localtime, so the default zone is part of the
    // contract under test. Pin UTC and build days with calendar arithmetic on fixed
    // dates (39-011): the previous version used the runner's zone, the wall clock, and
    // fixed 24-hour millisecond steps from "today noon".
    @Before
    fun setUp() {
        previousTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
        TimeZone.setDefault(previousTimeZone)
    }

    private fun dayStart(daysFromMarch2: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.MARCH, 2, 12, 0, 0)
            add(Calendar.DAY_OF_YEAR, daysFromMarch2)
        }.timeInMillis

    private fun dayKey(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return (cal.get(Calendar.YEAR) * 10000L +
            (cal.get(Calendar.MONTH) + 1) * 100L +
            cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `history pages by distinct local day in chronological order`() = runBlocking {
        val sets = buildList {
            repeat(12) { day ->
                repeat(2) { setIndex ->
                    add(
                        LoggedSet(
                            sessionId = 1L,
                            exerciseId = 1L,
                            exerciseName = "Push-Up",
                            exerciseType = ExerciseType.PURE_BODYWEIGHT,
                            setNumber = setIndex + 1,
                            reps = 10,
                            isCompleted = true,
                            timestamp = dayStart(day) + setIndex * 1000L
                        )
                    )
                }
            }
        }
        db.workoutDao().insertSets(sets)

        assertEquals(12, db.workoutDao().countExerciseHistoryDays("Push-Up"))

        val first = db.workoutDao().getSetsForExerciseHistoryPage("Push-Up", 5, 0)
        val second = db.workoutDao().getSetsForExerciseHistoryPage("Push-Up", 5, 5)
        val third = db.workoutDao().getSetsForExerciseHistoryPage("Push-Up", 5, 10)
        assertEquals(10, first.size)
        assertEquals(10, second.size)
        assertEquals(4, third.size)

        // Exact day identity and order per page (39-015). The production DAO pages
        // chronologically oldest-first (ORDER BY date ASC in the page subquery, then
        // timestamp ASC, id ASC), so page 1 is the five oldest days: a direction
        // regression changes which days land on each page while leaving sizes and
        // disjointness untouched, which is all the previous version asserted.
        val expectedDays = (0 until 12).map { dayKey(dayStart(it)) }
        val firstDays = first.map { dayKey(it.timestamp) }.distinct()
        val secondDays = second.map { dayKey(it.timestamp) }.distinct()
        val thirdDays = third.map { dayKey(it.timestamp) }.distinct()
        assertEquals(expectedDays.subList(0, 5), firstDays)
        assertEquals(expectedDays.subList(5, 10), secondDays)
        assertEquals(expectedDays.subList(10, 12), thirdDays)
        assertTrue(firstDays.intersect(secondDays.toSet()).isEmpty())
        assertTrue(secondDays.intersect(thirdDays.toSet()).isEmpty())

        // Within every page, sets are chronological and same-day sets keep set order.
        listOf(first, second, third).forEach { page ->
            page.zipWithNext().forEach { (a, b) ->
                assertTrue("sets must be chronological within a page", a.timestamp <= b.timestamp)
            }
            assertEquals(listOf(1, 2), page.filter { dayKey(it.timestamp) == page.first().let { p -> dayKey(p.timestamp) } }.map { it.setNumber })
        }
    }

    @Test
    fun `same timestamp sets keep id order across a page boundary`() = runBlocking {
        // Two sets share one timestamp on the boundary day. The DAO tie-break is id ASC,
        // so insertion order (the auto-generated ids) decides, never input list position.
        val tie = dayStart(5)
        val firstInserted = db.workoutDao().insertSet(
            LoggedSet(
                sessionId = 1L, exerciseId = 1L, exerciseName = "Push-Up",
                exerciseType = ExerciseType.PURE_BODYWEIGHT, setNumber = 2, reps = 8,
                isCompleted = true, timestamp = tie
            )
        )
        val secondInserted = db.workoutDao().insertSet(
            LoggedSet(
                sessionId = 1L, exerciseId = 1L, exerciseName = "Push-Up",
                exerciseType = ExerciseType.PURE_BODYWEIGHT, setNumber = 1, reps = 10,
                isCompleted = true, timestamp = tie
            )
        )
        val inserted = listOf(firstInserted, secondInserted)
        val page = db.workoutDao().getSetsForExerciseHistoryPage("Push-Up", 5, 0)
        assertEquals(inserted, page.map { it.id })
    }

    @Test
    fun `exercise history filter returns distinct matching session ids`() = runBlocking {
        val base = dayStart(0)
        db.workoutDao().insertSets(
            listOf(
                LoggedSet(
                    sessionId = 10L,
                    exerciseId = 1L,
                    exerciseName = "Push-Up",
                    exerciseType = ExerciseType.PURE_BODYWEIGHT,
                    setNumber = 1,
                    reps = 10,
                    isCompleted = true,
                    timestamp = base
                ),
                LoggedSet(
                    sessionId = 10L,
                    exerciseId = 1L,
                    exerciseName = "Push-Up",
                    exerciseType = ExerciseType.PURE_BODYWEIGHT,
                    setNumber = 2,
                    reps = 8,
                    isCompleted = true,
                    timestamp = base + 1000L
                ),
                LoggedSet(
                    sessionId = 20L,
                    exerciseId = 1L,
                    exerciseName = "Push-Up",
                    exerciseType = ExerciseType.PURE_BODYWEIGHT,
                    setNumber = 1,
                    reps = 12,
                    isCompleted = true,
                    timestamp = base + 2000L
                ),
                LoggedSet(
                    sessionId = 20L,
                    exerciseId = 2L,
                    exerciseName = "Squat",
                    exerciseType = ExerciseType.PURE_BODYWEIGHT,
                    setNumber = 1,
                    reps = 10,
                    isCompleted = true,
                    timestamp = base + 3000L
                )
            )
        )

        assertEquals(
            setOf(10L, 20L),
            db.workoutDao().getSessionIdsForExercise("Push-Up").first().toSet()
        )
        assertTrue(db.workoutDao().getSessionIdsForExercise("Missing").first().isEmpty())
    }
}