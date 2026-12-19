package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiAccessPolicy
import com.example.data.ai.AiToolCall
import com.example.data.ai.AiToolCatalog
import com.example.data.ai.AiToolDispatcher
import com.example.data.ai.AiToolRegistry
import com.example.data.ai.RepositoryAiDataAccess
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.LoggedSet
import com.example.data.model.WorkoutSession
import com.example.data.repository.FitnessRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The real Room-backed [RepositoryAiDataAccess] behind the AI tools (40-007).
 *
 * The fake-based suites prove dispatcher contracts; these tests prove the shipped data layer
 * itself: SQL window bounds, completed-only filtering, exact-vs-variant history matching and the
 * fuzzy exercise-name fallback. Direct data-access calls use a fixed epoch window so they do
 * not depend on the wall clock; only the dispatcher-level case (whose daysBack window is
 * computed from now by production code) seeds relative to a captured now.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RepositoryAiDataAccessTest {

    private lateinit var db: AppDatabase
    private lateinit var dataAccess: RepositoryAiDataAccess

    // Wed, 01 Jan 2025 00:00:00 GMT.
    private val base = 1_735_689_600_000L
    private val day = 86_400_000L

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.exerciseDao().insert(
            Exercise(
                id = 1,
                name = "Push-up",
                category = "Chest",
                exerciseType = ExerciseType.PURE_BODYWEIGHT,
                equipment = "Bodyweight"
            )
        )
        db.exerciseDao().insert(
            Exercise(
                id = 2,
                name = "Pull-up",
                category = "Back",
                exerciseType = ExerciseType.PURE_BODYWEIGHT,
                equipment = "Pull-up Bar"
            )
        )
        val repository = FitnessRepository(
            exerciseDao = db.exerciseDao(),
            workoutDao = db.workoutDao(),
            userProfileDao = db.userProfileDao(),
            savedRoutineDao = db.savedRoutineDao(),
            scheduleDao = db.scheduleDao(),
            bodyWeightDao = db.bodyWeightDao(),
            chatDao = db.chatDao(),
            geminiSummaryDao = db.geminiSummaryDao(),
            workoutAiSummaryDao = db.workoutAiSummaryDao()
        )
        dataAccess = RepositoryAiDataAccess(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun insertSession(
        title: String,
        startTime: Long,
        vararg sets: Triple<String, Int, Boolean>
    ): Long {
        val sessionId = db.workoutDao().insertSession(
            WorkoutSession(
                title = title,
                startTime = startTime,
                endTime = startTime + 3_600_000L
            )
        )
        db.workoutDao().insertSets(
            sets.mapIndexed { index, (name, reps, completed) ->
                LoggedSet(
                    sessionId = sessionId,
                    exerciseId = 0,
                    exerciseName = name,
                    exerciseType = ExerciseType.PURE_BODYWEIGHT,
                    setNumber = index + 1,
                    reps = reps,
                    isCompleted = completed
                )
            }
        )
        return sessionId
    }

    @Test
    fun `recentWorkouts applies the window bounds and completed-only filter`() = runBlocking {
        insertSession("Before Window", base - day, Triple("Push-up", 12, true))
        val atStart = insertSession(
            "At Window Start",
            base,
            Triple("Push-up", 12, true),
            Triple("Push-up", 99, false)
        )
        insertSession("Incomplete Only", base + day, Triple("Push-up", 12, false))
        insertSession("After Window", base + 10 * day, Triple("Push-up", 12, true))

        val page = dataAccess.recentWorkouts(
            fromMillis = base,
            toMillis = base + 2 * day,
            exerciseName = null,
            limit = 10,
            offset = 0
        )
        assertEquals(1, page.total)
        assertEquals(atStart, page.sessions.single().session.id)

        val byName = dataAccess.recentWorkouts(
            fromMillis = base,
            toMillis = base + 2 * day,
            exerciseName = "Push-up",
            limit = 10,
            offset = 0
        )
        assertEquals(1, byName.total)

        val miss = dataAccess.recentWorkouts(
            fromMillis = base,
            toMillis = base + 2 * day,
            exerciseName = "Pull-up",
            limit = 10,
            offset = 0
        )
        assertEquals(0, miss.total)
        assertTrue(miss.sessions.isEmpty())
    }

    @Test
    fun `exerciseHistory keeps exact matches only and drops incomplete sets`() = runBlocking {
        insertSession(
            "Mixed Session",
            base + day,
            Triple("Push-up", 12, true),
            Triple("Push-up (Wide)", 30, true),
            Triple("Push-up", 99, false),
            Triple("Pull-up", 5, true)
        )

        val history = dataAccess.exerciseHistory(
            exerciseName = "Push-up",
            fromMillis = base - day,
            toMillis = base + 2 * day,
            limit = 10
        )
        assertEquals(1, history.size)
        val sets = history.single().sets
        assertEquals(1, sets.size)
        assertEquals("Push-up", sets.single().exerciseName)
        assertEquals(12, sets.single().reps)
    }

    @Test
    fun `exercise lookup falls back to normalized name matching`() = runBlocking {
        assertEquals(1L, dataAccess.getExerciseByName("push-up")?.id)
        assertEquals(1L, dataAccess.getExerciseByName("Push Up")?.id)
        assertEquals(2L, dataAccess.getExerciseByName("pull up")?.id)
        assertNull(dataAccess.getExerciseByName("No Such Exercise"))
        assertNotNull(db.exerciseDao().getExerciseById(1))
    }

    @Test
    fun `the dispatcher serves recent workouts and history from the real database`() = runBlocking {
        val now = System.currentTimeMillis()
        val recentId = insertSession(
            "Recent Push",
            now - 2 * day,
            Triple("Push-up", 14, true),
            Triple("Push-up", 77, false)
        )
        insertSession("Old Push", now - 60 * day, Triple("Push-up", 8, true))

        val dispatcher = AiToolDispatcher(AiToolRegistry(dataAccess))

        val recent = dispatcher.dispatch(
            AiToolCall("call_recent", AiToolCatalog.SEARCH_RECENT_WORKOUTS, """{"daysBack":30,"limit":5}"""),
            AiAccessPolicy.all
        )
        assertFalse(recent.isError)
        val recentBody = JSONObject(recent.contentJson)
        assertEquals(1, recentBody.getInt("total"))
        val session = recentBody.getJSONArray("sessions").getJSONObject(0)
        assertEquals(recentId, session.getLong("sessionId"))

        val history = dispatcher.dispatch(
            AiToolCall(
                "call_history",
                AiToolCatalog.SEARCH_EXERCISE_HISTORY,
                """{"exerciseName":"Push-up","daysBack":90}"""
            ),
            AiAccessPolicy.all
        )
        assertFalse(history.isError)
        val historyBody = JSONObject(history.contentJson)
        assertEquals(2, historyBody.getInt("count"))
        val recentSets = historyBody.getJSONArray("sessions").getJSONObject(0).getJSONArray("sets")
        // The newest session's incomplete set is filtered out by the real data layer.
        assertEquals(1, recentSets.length())
        assertEquals(14, recentSets.getJSONObject(0).getInt("reps"))
    }
}