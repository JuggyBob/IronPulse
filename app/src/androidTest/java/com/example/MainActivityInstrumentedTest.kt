package com.example

import androidx.compose.ui.test.printToString
import android.content.Intent
import kotlinx.coroutines.withContext
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.widget.WidgetNavigation
import org.junit.Rule
import org.junit.Test
import org.junit.BeforeClass
import org.junit.runner.RunWith

/**
 * 02-005: entry-point smoke coverage - MainActivity launches (and recreates) from a
 * widget intent without crashing, on a fresh install state.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityInstrumentedTest {

    @get:Rule
    val composeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>(
        ActivityScenarioRule(
            Intent(
                InstrumentationRegistry.getInstrumentation().targetContext,
                MainActivity::class.java
            ).putExtra(WidgetNavigation.EXTRA_ACTION, WidgetNavigation.ACTION_START_TODAY)
        )
    ) { rule ->
        var created: MainActivity? = null
        rule.scenario.onActivity { created = it }
        created!!
    }

    companion object {
        /**
         * 02-005: the widget path only matters past the onboarding gate, so complete
         * onboarding in the store before the rule launches the activity.
         */
        @BeforeClass
        @JvmStatic
        fun completeOnboarding() {
            kotlinx.coroutines.runBlocking { withContext(kotlinx.coroutines.NonCancellable) {
                val context = InstrumentationRegistry.getInstrumentation().targetContext
            // MainActivity requests POST_NOTIFICATIONS at startup; its system dialog would
            // replace the top activity and hide the compose hierarchy from the rule.
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                android.Manifest.permission.POST_NOTIFICATIONS
            )
                // Clear any draft a previous class seeded: the START_TODAY guard reads it.
                com.example.data.preferences.UserPreferencesRepository(context).clearWorkoutDraft()
                com.example.data.preferences.UserPreferencesRepository(context).saveUserProfile(
                    com.example.data.model.UserProfile(name = "Widget Tester")
                )
                // Seed today's routine so ACTION_START_TODAY has a schedule day to start.
                val db = com.example.data.db.AppDatabase.getInstance(context)
                val exerciseId = db.exerciseDao().getExerciseByName("Today Press")?.id
                    ?: db.exerciseDao().insert(
                        com.example.data.model.Exercise(
                            name = "Today Press",
                            category = "Chest",
                            exerciseType = com.example.data.model.ExerciseType.STANDARD_WEIGHT,
                            equipment = "Barbell"
                        )
                    )
                val todayIso = com.example.data.model.LocalDateKey.isoDayOfWeek(
                    com.example.data.model.LocalDateKey.keyOf(System.currentTimeMillis())
                )
                val routineId = db.savedRoutineDao().insertRoutine(
                    com.example.data.model.SavedRoutine(
                        name = "Widget Today Routine",
                        description = "",
                        modelVersion = 2,
                        exercisesJson = com.example.data.model.RoutineParser.serializeExercises(
                            listOf(
                                com.example.data.model.RoutineExerciseItem(
                                    exerciseId = exerciseId,
                                    exerciseName = "Today Press",
                                    exerciseType = com.example.data.model.ExerciseType.STANDARD_WEIGHT,
                                    targetSets = 1,
                                    targetReps = 10,
                                    weekday = todayIso,
                                    dayTitle = "Today"
                                )
                            )
                        )
                    )
                )
                val scheduleId = db.schedulePlanDao().insertSchedule(
                    com.example.data.model.SchedulePlan(name = "Widget Schedule")
                )
                db.schedulePlanDao().insertDays(
                    listOf(
                        com.example.data.model.ScheduleDaySlot(
                            scheduleId = scheduleId,
                            weekday = todayIso,
                            routineId = routineId
                        )
                    )
                )
                com.example.data.preferences.UserPreferencesRepository(context)
                    .setActiveScheduleId(scheduleId)
            }
        }
        }
    }

    @Test
    fun startTodayWidgetIntentLandsOnLogScreen() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }
        val replay = Intent(
            InstrumentationRegistry.getInstrumentation().targetContext,
            MainActivity::class.java
        ).putExtra(WidgetNavigation.EXTRA_ACTION, WidgetNavigation.ACTION_START_TODAY)
        MainActivity::class.java
            .getDeclaredMethod("onNewIntent", Intent::class.java)
            .apply { isAccessible = true }
            .invoke(composeRule.activity, replay)
        // A started routine workout replaces Home in the NavHost (and shows the seeded
        // exercise): home_screen disappearing is the observable that START_TODAY acted.
        var leftHome = false
        repeat(15) {
            try {
                composeRule.waitUntil(timeoutMillis = 2_000) {
                    composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isEmpty()
                }
                leftHome = true
                return@repeat
            } catch (e: Throwable) {
                Thread.sleep(300)
            }
        }
        org.junit.Assert.assertTrue(
            "START_TODAY must leave Home for the workout screen",
            leftHome
        )
    }
    @Test
    fun dockTabsNavigateAndRestore() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("bottom_navigation_bar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_log_workout").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("exercise_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_log_workout").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("exercise_search_input").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun mainActivityLaunchesFromWidgetIntentAndSurvivesRecreation() {
        composeRule.onRoot().assertExists()
        composeRule.activityRule.scenario.recreate()
        composeRule.onRoot().assertExists()
    }
    @Test
    fun dockHistoryBranchReturnsToProgressRoot() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("bottom_navigation_bar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_progress").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("workout_history_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("workout_history_button").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("workout_history_screen").fetchSemanticsNodes().isNotEmpty()
        }
        // History-route branch: tapping Progress pops back to the Progress root.
        composeRule.onNodeWithTag("nav_progress").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("workout_history_screen").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag("workout_history_button").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun startTodayWithPendingDraftDoesNotStartANewWorkout() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = com.example.data.db.AppDatabase.getInstance(context)
        val exerciseId = kotlinx.coroutines.runBlocking {
            database.exerciseDao().getExerciseByName("Guard Press")?.id
                ?: database.exerciseDao().insert(
                    com.example.data.model.Exercise(
                        name = "Guard Press",
                        category = "Chest",
                        exerciseType = com.example.data.model.ExerciseType.STANDARD_WEIGHT,
                        equipment = "Barbell"
                    )
                )
        }
        // Place a pending draft in this activity's ViewModel (the slot the START_TODAY
        // guard reads), then replay the widget intent as a tap on a running app would.
        val activity = composeRule.activity
        val storeField = androidx.lifecycle.ViewModelStore::class.java
            .declaredFields.first { java.util.Map::class.java.isAssignableFrom(it.type) }
            .apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val viewModels = (storeField.get(activity.viewModelStore) as Map<String, Any>).values
        val viewModel = viewModels.first { it.javaClass.name.endsWith("MainViewModel") }
        val draftField = viewModel.javaClass.getDeclaredField("_pendingWorkoutDraft")
        draftField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val pendingDraft = draftField.get(viewModel) as kotlinx.coroutines.flow.MutableStateFlow<com.example.data.model.WorkoutDraft?>
        val now = System.currentTimeMillis()
        pendingDraft.value = com.example.data.model.WorkoutDraft(
            kind = com.example.data.model.WorkoutDraft.KIND_QUICK,
            title = "Draft Day",
            startTime = now,
            exerciseIds = listOf(exerciseId),
            sets = listOf(
                com.example.data.model.LoggedSet(
                    sessionId = 0L,
                    exerciseId = exerciseId,
                    exerciseName = "Guard Press",
                    exerciseType = com.example.data.model.ExerciseType.STANDARD_WEIGHT,
                    setNumber = 1,
                    timestamp = now,
                    isCompleted = false
                )
            )
        )
        val replay = Intent(context, MainActivity::class.java)
            .putExtra(WidgetNavigation.EXTRA_ACTION, WidgetNavigation.ACTION_START_TODAY)
        MainActivity::class.java
            .getDeclaredMethod("onNewIntent", Intent::class.java)
            .apply { isAccessible = true }
            .invoke(activity, replay)
        composeRule.onNodeWithTag("nav_log_workout").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("exercise_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("exercise_search_input").assertIsDisplayed()
        // start_workout_button only renders while activeSession == null: its presence on
        // the Log screen proves the widget replay did NOT start a replacement session.
        composeRule.onNodeWithTag("start_workout_button").assertIsDisplayed()
    }

}
