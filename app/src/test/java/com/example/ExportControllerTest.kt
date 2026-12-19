/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.export.ExportController
import com.example.data.export.ExportFormat
import com.example.data.export.ExportState
import com.example.data.export.ExportTarget
import com.example.data.model.EffortDisplay
import com.example.data.model.ExerciseType
import com.example.data.model.LoggedSet
import com.example.data.model.WeightUnit
import com.example.data.model.WorkoutSession
import com.example.data.repository.FitnessRepository
import com.example.data.repository.PlanRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

/** 20-008: ExportController build + save flow for CSV/XLSX under Robolectric. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExportControllerTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: FitnessRepository
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FitnessRepository(
            exerciseDao = db.exerciseDao(),
            workoutDao = db.workoutDao(),
            userProfileDao = db.userProfileDao(),
            savedRoutineDao = db.savedRoutineDao(),
            scheduleDao = db.scheduleDao(),
            bodyWeightDao = db.bodyWeightDao(),
            chatDao = db.chatDao(),
            geminiSummaryDao = db.geminiSummaryDao()
        )
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun controller() = ExportController(
        context = context,
        repository = repository,
        planRepository = PlanRepository(db),
        scope = scope,
        weightUnitProvider = { WeightUnit.KG },
        effortDisplayProvider = { EffortDisplay.RIR }
    )

    private suspend fun seedSession(): Long {
        val exerciseId = db.exerciseDao().insert(
            com.example.data.model.Exercise(
                name = "Export Press",
                category = "Chest",
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "Barbell"
            )
        )
        return repository.insertSessionWithSets(
            WorkoutSession(title = "Export Day", startTime = 1_700_000_000_000L, endTime = 1_700_000_060_000L),
            listOf(
                LoggedSet(
                    sessionId = 0L,
                    exerciseId = exerciseId,
                    exerciseName = "Export Press",
                    exerciseType = ExerciseType.STANDARD_WEIGHT,
                    setNumber = 1,
                    weight = 60.0,
                    reps = 8,
                    timestamp = 1_700_000_010_000L,
                    isCompleted = true
                )
            )
        )
    }

    @Test
    fun csvBuildAndSaveWritesTheDocument() = runBlocking {
        val sessionId = seedSession()
        val controller = controller()
        controller.open(ExportTarget.Workout(sessionId))
        controller.build(ExportTarget.Workout(sessionId), ExportFormat.CSV)

        val ready = withTimeout(15_000) {
            controller.state.first { it is ExportState.Ready }
        } as ExportState.Ready
        val csvText = ready.bytes.toString(Charsets.UTF_8)
        assertTrue(csvText.contains("Export Press"))

        val uri = Uri.parse("content://test/export.csv")
        val streamed = ByteArrayOutputStream()
        shadowOf(context.contentResolver).registerOutputStream(uri, streamed)
        controller.save(uri)
        withTimeout(15_000) {
            controller.state.first { state -> state is ExportState.Ready && state.saved }
        }
        assertEquals(csvText, streamed.toString("UTF-8"))
        controller.close()
    }

    @Test
    fun xlsxBuildProducesAZipDocument() = runBlocking {
        val sessionId = seedSession()
        val controller = controller()
        controller.open(ExportTarget.Workout(sessionId))
        controller.build(ExportTarget.Workout(sessionId), ExportFormat.XLSX)

        val ready = withTimeout(15_000) {
            controller.state.first { it is ExportState.Ready }
        } as ExportState.Ready
        assertTrue(ready.bytes.isNotEmpty())
        assertEquals(0x50.toByte(), ready.bytes[0])
        assertEquals(0x4B.toByte(), ready.bytes[1])
        controller.close()
    }
}
