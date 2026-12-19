package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.MuscleCategory
import com.example.data.model.RoutineParser
import com.example.data.repository.FitnessRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
 * Custom exercises created by the user and exercises registered by the AI parser:
 *  - the user can edit and delete both kinds,
 *  - the built-in IronPulse library can never be modified,
 *  - every exercise survives "Delete App Data",
 *  - a name that is even remotely similar to an existing exercise is rejected.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomExerciseTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: FitnessRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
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
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `a user created exercise is flagged as user owned`() = runBlocking {
        val id = repository.createUserExercise(
            Exercise(
                name = "Z-Bar Curl",
                category = MuscleCategory.ARMS,
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "EZ-Bar",
                description = "Curl on an angled bar."
            )
        )

        assertTrue(id > 0)
        val stored = repository.getUserCreatedExerciseById(id)
        assertNotNull(stored)
        assertEquals("Z-Bar Curl", stored!!.name)
        assertTrue(stored.isCustom)
        assertFalse(stored.isAiGenerated)
        assertEquals(listOf("Z-Bar Curl"), repository.getUserCreatedExercises().first().map { it.name })
        // A user created exercise is never listed as AI generated
        assertTrue(repository.getAiGeneratedExercises().first().isEmpty())
    }

    @Test
    fun `an AI registered exercise is flagged as AI generated and never as user created`() = runBlocking {
        val id = repository.createAiGeneratedExercise(
            Exercise(
                name = "Pelican Curl",
                category = MuscleCategory.ARMS,
                exerciseType = ExerciseType.PURE_BODYWEIGHT,
                equipment = "Rings",
                description = "AI registered exercise"
            )
        )

        assertTrue(id > 0)
        val stored = repository.getEditableExerciseById(id)
        assertNotNull(stored)
        assertEquals("Pelican Curl", stored!!.name)
        assertTrue("an AI exercise is custom, so the dataset seed leaves it alone", stored.isCustom)
        assertTrue(stored.isAiGenerated)
        assertEquals(listOf("Pelican Curl"), repository.getAiGeneratedExercises().first().map { it.name })
        assertTrue(repository.getUserCreatedExercises().first().isEmpty())
    }

    @Test
    fun `the user can edit and delete their own exercise`() = runBlocking {
        val id = repository.createUserExercise(
            Exercise(
                name = "Z-Bar Curl",
                category = MuscleCategory.ARMS,
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "EZ-Bar"
            )
        )

        val updated = repository.getUserCreatedExerciseById(id)!!.copy(
            name = "Angled Bar Curl",
            equipment = "Barbell",
            description = "Updated by the user."
        )
        assertTrue(repository.updateUserExercise(updated))
        assertEquals("Angled Bar Curl", repository.getUserCreatedExerciseById(id)!!.name)

        assertTrue(repository.deleteUserExercise(id))
        assertNull(repository.getUserCreatedExerciseById(id))
        assertTrue(repository.getUserCreatedExercises().first().isEmpty())
    }

    @Test
    fun `the user can edit and delete an AI generated exercise and it stays AI generated`() = runBlocking {
        val id = repository.createAiGeneratedExercise(
            Exercise(
                name = "Pelican Curl",
                category = MuscleCategory.ARMS,
                exerciseType = ExerciseType.PURE_BODYWEIGHT,
                equipment = "Rings",
                description = "AI registered exercise"
            )
        )

        // The ownership flags are not part of the UPDATE statement, so editing cannot clear them
        val edited = repository.getEditableExerciseById(id)!!.copy(
            name = "Pelican Ring Curl",
            equipment = "Rings / Bar",
            description = "Corrected by the user."
        )
        assertTrue(repository.updateUserExercise(edited))
        val stored = repository.getEditableExerciseById(id)!!
        assertEquals("Pelican Ring Curl", stored.name)
        assertEquals("Rings / Bar", stored.equipment)
        assertEquals("Corrected by the user.", stored.description)
        assertTrue(stored.isCustom)
        assertTrue(stored.isAiGenerated)
        assertEquals(listOf("Pelican Ring Curl"), repository.getAiGeneratedExercises().first().map { it.name })

        assertTrue(repository.deleteUserExercise(id))
        assertNull(repository.getEditableExerciseById(id))
        assertTrue(repository.getAiGeneratedExercises().first().isEmpty())
    }

    @Test
    fun `built-in library exercises can never be edited or deleted`() = runBlocking {
        val builtIn = builtInExercise()
        val builtInId = db.exerciseDao().insert(builtIn)

        val stored = db.exerciseDao().getAllExercises().first().first { it.id == builtInId }
        assertFalse(stored.isCustom)
        assertFalse(stored.isAiGenerated)

        // Both update and delete attempts are rejected by the database guards
        assertFalse(repository.updateUserExercise(stored.copy(name = "Hacked Name")))
        assertFalse(repository.deleteUserExercise(builtInId))

        // And nothing changed in the database
        val names = db.exerciseDao().getAllExercises().first().map { it.name }
        assertEquals(listOf(builtIn.name), names)
        // A locked exercise is listed neither as user owned nor as AI generated
        assertTrue(repository.getUserCreatedExercises().first().isEmpty())
        assertTrue(repository.getAiGeneratedExercises().first().isEmpty())
        assertNull(repository.getEditableExerciseById(builtInId))
    }

    // The startup backfill is covered end-to-end against the production
    // MainViewModel.backfillAiGeneratedExercises in BackfillAiGeneratedExercisesTest
    // (39-005). The previous version of this test re-implemented the production
    // filter inline here, so a production predicate change passed undetected.

    @Test
    fun `delete app data keeps every exercise in the database`() = runBlocking {
        repository.createUserExercise(
            Exercise(
                name = "Z-Bar Curl",
                category = MuscleCategory.ARMS,
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "EZ-Bar"
            )
        )
        repository.createAiGeneratedExercise(
            Exercise(
                name = "Pelican Curl",
                category = MuscleCategory.ARMS,
                exerciseType = ExerciseType.PURE_BODYWEIGHT,
                equipment = "Rings"
            )
        )
        db.exerciseDao().insert(builtInExercise())

        repository.clearAllUserData()

        val remaining = db.exerciseDao().getAllExercises().first()
        assertEquals("no exercise may be removed by Delete App Data", 3, remaining.size)
        assertEquals(listOf("Z-Bar Curl"), repository.getUserCreatedExercises().first().map { it.name })
        assertEquals(listOf("Pelican Curl"), repository.getAiGeneratedExercises().first().map { it.name })
        assertTrue(remaining.any { it.name == builtInExercise().name })
    }

    @Test
    fun `a name similar to an existing exercise is rejected`() {
        val library = listOf(
            Exercise(id = 1, name = "Push-up", category = MuscleCategory.CHEST, exerciseType = ExerciseType.ADDED_WEIGHT, equipment = "Bodyweight"),
            Exercise(id = 2, name = "Weighted Pull-up", category = MuscleCategory.BACK, exerciseType = ExerciseType.ADDED_WEIGHT, equipment = "Dip Belt / Pull-up Bar"),
            Exercise(id = 3, name = "Barbell Bench Press", category = MuscleCategory.CHEST, exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
        )

        // Only punctuation / spacing / plural differences
        assertEquals("Push-up", RoutineParser.findMatchingExercise("push up", library)?.name)
        assertEquals("Push-up", RoutineParser.findMatchingExercise("pushups", library)?.name)
        assertEquals("Push-up", RoutineParser.findMatchingExercise("Push Up", library)?.name)
        assertEquals("Push-up", RoutineParser.findMatchingExercise("  push-up  ", library)?.name)
        // A different, more specific exercise already exists
        assertEquals("Weighted Pull-up", RoutineParser.findMatchingExercise("pull up", library)?.name)
        assertEquals("Barbell Bench Press", RoutineParser.findMatchingExercise("barbell bench", library)?.name)
    }

    @Test
    fun `a more specific exercise name is not a duplicate`() {
        val library = listOf(
            Exercise(id = 1, name = "Handstand Push-Up", category = MuscleCategory.SHOULDERS, exerciseType = ExerciseType.PURE_BODYWEIGHT, equipment = "Bodyweight"),
            Exercise(id = 2, name = "Dumbbell Row", category = MuscleCategory.BACK, exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Dumbbell")
        )

        // Adding a qualifier describes a different movement. The parser matcher is generous on
        // purpose; the duplicate check must not borrow that generosity or the athlete cannot store
        // the variation they actually train.
        assertNull(RoutineParser.findDuplicateExercise("Wall Supported Handstand Push-Up", library))
        assertNull(RoutineParser.findDuplicateExercise("Single Arm Dumbbell Row", library))
        assertNull(RoutineParser.findDuplicateExercise("Deficit Handstand Push-Up", library))

        // Equivalent spelling, plurals and word order are still duplicates.
        assertEquals("Handstand Push-Up", RoutineParser.findDuplicateExercise("handstand push up", library)?.name)
        assertEquals("Handstand Push-Up", RoutineParser.findDuplicateExercise("Push-Up Handstand", library)?.name)
        assertEquals("Dumbbell Row", RoutineParser.findDuplicateExercise("dumbbell rows", library)?.name)
    }

    @Test
    fun `a genuinely new exercise name is accepted`() {
        val library = listOf(
            Exercise(id = 1, name = "Push-up", category = MuscleCategory.CHEST, exerciseType = ExerciseType.ADDED_WEIGHT, equipment = "Bodyweight"),
            Exercise(id = 2, name = "Weighted Pull-up", category = MuscleCategory.BACK, exerciseType = ExerciseType.ADDED_WEIGHT, equipment = "Dip Belt / Pull-up Bar")
        )

        assertNull(RoutineParser.findMatchingExercise("Z-Bar Curl", library))
        assertNull(RoutineParser.findMatchingExercise("Jefferson Deadlift", library))
    }

    /** A locked library exercise, standing in for a row imported from the dataset catalog. */
    private fun builtInExercise() = Exercise(
        name = "Barbell Bench Press",
        category = MuscleCategory.CHEST,
        exerciseType = ExerciseType.STANDARD_WEIGHT,
        equipment = "Barbell",
        sourceId = "0025"
    )
}
