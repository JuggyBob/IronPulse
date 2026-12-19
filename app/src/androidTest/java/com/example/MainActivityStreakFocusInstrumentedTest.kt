package com.example

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.model.UserProfile
import com.example.data.preferences.UserPreferencesRepository
import com.example.widget.WidgetNavigation
import kotlinx.coroutines.runBlocking
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 02-005: ACTION_OPEN_STREAK navigates Home and scrolls the streak card into view
 * (the homeStreakFocusRequest effect), even when it starts below the fold.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityStreakFocusInstrumentedTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun seedOnboardingAndWidgetOrder() = runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            // MainActivity requests POST_NOTIFICATIONS at startup; its system dialog would
            // replace the top activity and hide the compose hierarchy from the rule.
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                android.Manifest.permission.POST_NOTIFICATIONS
            )
            val preferences = UserPreferencesRepository(context)
            preferences.clearWorkoutDraft()
            preferences.saveUserProfile(UserProfile(name = "Streak Tester"))
            preferences.setHomeWidgetConfig(
                order = listOf("stats", "heatmap", "recent", "quote", "streak"),
                hiddenIds = setOf("today", "actions", "week", "photo", "goal")
            )
        }
    }

    @get:Rule
    val composeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>(
        ActivityScenarioRule(
            Intent(
                InstrumentationRegistry.getInstrumentation().targetContext,
                MainActivity::class.java
            ).putExtra(WidgetNavigation.EXTRA_ACTION, WidgetNavigation.ACTION_OPEN_STREAK)
        )
    ) { rule ->
        var created: MainActivity? = null
        rule.scenario.onActivity { created = it }
        created!!
    }

    @Test
    fun openStreakIntentScrollsStreakCardIntoView() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("home_widget_streak").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_widget_streak").assertIsDisplayed()
    }
}
