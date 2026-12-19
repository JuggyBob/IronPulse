package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.seed.LibraryEditTracker
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The startup backfill that flags exercises an older AI parse stored before the ownership
 * flags existed (39-005).
 *
 * This calls the real [MainViewModel.backfillAiGeneratedExercises] against the app database
 * singleton the view model itself uses. The previous version of this test re-implemented the
 * filter inline in the test, so a production change to the predicate (for example dropping
 * the edited-library exemption) left the suite green.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackfillAiGeneratedExercisesTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the production backfill flags only the unowned non-library row`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getInstance(context)
        val viewModel = MainViewModel(context)

        withTimeout(TIMEOUT_MS) {
            viewModel.allExercises.first { it.size > 100 }
        }
        val libraryRow = viewModel.allExercises.value.first { it.name == "Barbell Bench Press" }
        assertFalse(libraryRow.isCustom)
        assertFalse(libraryRow.isAiGenerated)

        // Inserted first, so it is ahead of the legacy row in the candidate order the
        // backfill walks; when the legacy row is observed flagged, this row has been judged.
        val editedId = db.exerciseDao().insert(
            Exercise(
                name = "Backfill Probe Edited",
                category = "Legs",
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "Barbell"
            )
        )
        LibraryEditTracker.recordEdit(context, editedId)

        val legacyId = db.exerciseDao().insert(
            Exercise(
                name = "Backfill Probe Legacy",
                category = "Legs",
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "Barbell"
            )
        )

        viewModel.createCustomExercise(
            name = "Backfill Probe User",
            category = "Back",
            equipment = "Kettlebell",
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            description = "Typed by the user."
        )
        withTimeout(TIMEOUT_MS) {
            viewModel.allExercises.first { list -> list.any { it.name == "Backfill Probe User" } }
        }

        viewModel.backfillAiGeneratedExercises()

        withTimeout(TIMEOUT_MS) {
            viewModel.allExercises.first { list ->
                list.any { it.id == legacyId && it.isAiGenerated }
            }
        }

        val byId = viewModel.allExercises.value.associateBy { it.id }
        val edited = byId[editedId]
        assertNotNull(edited)
        assertFalse("an edited library row is exempt from the backfill", edited!!.isAiGenerated)

        val legacy = byId[legacyId]
        assertNotNull(legacy)
        assertTrue("the older AI parse row must be flagged", legacy!!.isAiGenerated)
        assertFalse("a backfilled row stays non-custom", legacy.isCustom)

        val user = viewModel.allExercises.value.first { it.name == "Backfill Probe User" }
        assertTrue(user.isCustom)
        assertFalse("the user's own exercise must not be re-flagged", user.isAiGenerated)

        val libraryAfter = byId[libraryRow.id]
        assertNotNull(libraryAfter)
        assertFalse("the shipped library must stay locked", libraryAfter!!.isAiGenerated)
        assertFalse(libraryAfter.isCustom)

        // A second run (the next app start) changes nothing.
        viewModel.backfillAiGeneratedExercises()
        withTimeout(TIMEOUT_MS) {
            viewModel.allExercises.first { list ->
                list.any { it.id == legacyId && it.isAiGenerated }
            }
        }
        val afterSecond = viewModel.allExercises.value.associateBy { it.id }
        assertFalse(afterSecond[editedId]!!.isAiGenerated)
        assertFalse(afterSecond[libraryRow.id]!!.isAiGenerated)
        assertTrue(afterSecond[legacyId]!!.isAiGenerated)
    }

    private companion object {
        const val TIMEOUT_MS = 30_000L
    }
}