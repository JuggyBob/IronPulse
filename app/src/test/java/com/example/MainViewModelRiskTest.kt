package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiConfigurationRepository
import com.example.data.ai.AiProviderId
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Focused regression coverage for the MainViewModel facade risks (03-010):
 *
 * 1) Benchmark flows are collected eagerly, so a stored pull-up record is visible in
 *    [MainViewModel.benchmarkPullUps] without any subscriber, and a refresh whose pull-up
 *    contender is weaker never lowers the stored record (the push-up contender in the same
 *    refresh is the completion signal: the pull-up step already ran by then).
 * 2) Renaming an exercise onto an existing or reserved name reports
 *    [MainViewModel.LibraryExerciseResult.Failed] instead of crashing on the unique index.
 * 3) Asking AI to create an exercise that already exists resolves to the existing row
 *    (never a phantom id).
 * 4) Delete-all resets in-flight AI state synchronously and cancels the pending job, so a
 *    late completion cannot flip the state back after the wipe.
 *
 * Everything runs in a single test method on purpose, like the other MainViewModel suites:
 * the app database is a process-wide singleton, so building a second view model in the same
 * class would reuse a database file Robolectric has already cleaned up. Delete-all runs last
 * because it wipes the seeded benchmark and API key the earlier steps rely on.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainViewModelRiskTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `benchmarks rename guards insert resolution and delete-all behave`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()

        // Seed a stored pull-up record and a (fake) Google key before the view model exists.
        val preferences = UserPreferencesRepository(context)
        preferences.saveBenchmarkPullUps(20, 0)
        val aiConfiguration = AiConfigurationRepository(context)
        aiConfigSetUp(aiConfiguration)

        val viewModel = MainViewModel(context)
        withTimeout(TIMEOUT_MS) {
            viewModel.allExercises.first { it.size > 100 }
        }

        // 1) Eager collection: the record is visible via .value polling alone (no collector),
        //    which is exactly what the old WhileSubscribed flows never did.
        withTimeout(TIMEOUT_MS) {
            while (viewModel.benchmarkPullUps.value != 20) delay(10)
        }
        assertEquals(20, viewModel.benchmarkPullUps.value)
        withTimeout(TIMEOUT_MS) {
            viewModel.aiConfiguration.first { it.apiKey.isNotBlank() }
        }

        suspend fun logSet(nameFragment: String, reps: Int, title: String): Exercise {
            val exercise = viewModel.allExercises.value.first {
                it.name.contains(nameFragment, ignoreCase = true)
            }
            viewModel.startNewSession(title)
            viewModel.addExerciseToActiveSession(exercise)
            val set = viewModel.activeSets.value.single()
            viewModel.updateActiveSet(0, set.copy(reps = reps, isCompleted = true))
            viewModel.finishAndSaveActiveSession(title)
            withTimeout(TIMEOUT_MS) {
                viewModel.allSessions.first { list -> list.any { it.title == title } }
            }
            return exercise
        }

        val pullExercise = logSet("pull-up", 15, "Benchmark Pull Check")
        logSet("push-up", 9, "Benchmark Push Check")

        // One refresh: the pull-up contender (15) is weaker than the stored 20 and must not
        // lower it; the push-up contender (9) raises its record in the same coroutine, after
        // the pull-up step, so observing 9 proves the pull-up step already ran.
        viewModel.refreshBenchmarkRecords()
        withTimeout(TIMEOUT_MS) {
            viewModel.benchmarkPushUps.first { it == 9 }
        }
        assertEquals(20, viewModel.benchmarkPullUps.value)
        assertEquals(20, preferences.benchmarkPullUpsFlow.first())

        // 2) Rename guards: duplicate and reserved names fail gracefully, data unchanged.
        val alphaId = viewModel.insertCustomExercise(
            Exercise(
                name = "Qzalpha Row",
                category = "Back",
                exerciseType = ExerciseType.PURE_BODYWEIGHT,
                equipment = "Cable",
                description = "alpha"
            )
        )
        assertTrue(alphaId > 0)
        val betaId = viewModel.insertCustomExercise(
            Exercise(
                name = "Qzbeta Row",
                category = "Back",
                exerciseType = ExerciseType.PURE_BODYWEIGHT,
                equipment = "Cable",
                description = "beta"
            )
        )
        assertTrue(betaId > 0)
        val beta = withTimeout(TIMEOUT_MS) {
            viewModel.allExercises
                .map { list -> list.firstOrNull { it.id == betaId } }
                .first { it != null }!!
        }

        viewModel.saveExerciseEdit(beta.copy(name = "Qzalpha Row"))
        val duplicateResult = withTimeout(TIMEOUT_MS) {
            viewModel.libraryExerciseResult.first {
                it is MainViewModel.LibraryExerciseResult.Failed
            }
        }
        assertTrue(duplicateResult is MainViewModel.LibraryExerciseResult.Failed)
        val betaAfterDuplicate = withTimeout(TIMEOUT_MS) {
            viewModel.allExercises
                .map { list -> list.firstOrNull { it.id == betaId } }
                .first { it != null }!!
        }
        assertEquals("Qzbeta Row", betaAfterDuplicate.name)

        viewModel.consumeLibraryExerciseResult()
        viewModel.saveExerciseEdit(beta.copy(name = "user_generated"))
        val reservedResult = withTimeout(TIMEOUT_MS) {
            viewModel.libraryExerciseResult.first {
                it is MainViewModel.LibraryExerciseResult.Failed
            }
        }
        assertTrue(reservedResult is MainViewModel.LibraryExerciseResult.Failed)
        val betaAfterReserved = withTimeout(TIMEOUT_MS) {
            viewModel.allExercises
                .map { list -> list.firstOrNull { it.id == betaId } }
                .first { it != null }!!
        }
        assertEquals("Qzbeta Row", betaAfterReserved.name)

        // 3) AI-creating an existing exercise resolves to the existing catalog row.
        viewModel.createSingleExerciseWithAI(pullExercise.name)
        val created = withTimeout(TIMEOUT_MS) {
            viewModel.aiExerciseCreationState.first {
                it is MainViewModel.AiExerciseCreationState.Created
            }
        }
        val createdExercise = (created as MainViewModel.AiExerciseCreationState.Created).exercise
        assertTrue(createdExercise.id > 0)
        assertEquals(pullExercise.id, createdExercise.id)
        assertEquals(pullExercise.name, createdExercise.name)

        // 4) Delete-all cancels/resets the in-flight AI creation instead of letting its late
        //    completion resurrect state after the wipe.
        viewModel.resetAiExerciseCreationState()
        viewModel.createSingleExerciseWithAI(pullExercise.name)
        assertTrue(
            viewModel.aiExerciseCreationState.value is MainViewModel.AiExerciseCreationState.Working
        )
        viewModel.deleteAllAppData()
        assertEquals(
            MainViewModel.AiExerciseCreationState.Idle,
            viewModel.aiExerciseCreationState.value
        )
        assertFalse(viewModel.isChatLoading.value)
        assertEquals(MainViewModel.MonthlySummaryState.Idle, viewModel.monthlySummaryState.value)
        assertEquals(MainViewModel.WorkoutSummaryState.Idle, viewModel.workoutSummaryState.value)

        withTimeout(TIMEOUT_MS) {
            viewModel.allSessions.first { it.isEmpty() }
        }
        assertEquals(
            MainViewModel.AiExerciseCreationState.Idle,
            viewModel.aiExerciseCreationState.value
        )
    }

    private suspend fun aiConfigSetUp(repository: AiConfigurationRepository) {
        repository.setActiveProvider(AiProviderId.GOOGLE)
        repository.saveApiKey(AiProviderId.GOOGLE, "fake-unit-test-key")
        repository.saveModel(AiProviderId.GOOGLE, "test-model")
    }

    private companion object {
        const val TIMEOUT_MS = 120_000L
    }
}