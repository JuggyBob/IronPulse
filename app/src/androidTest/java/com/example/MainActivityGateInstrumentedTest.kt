package com.example

import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.datastore.preferences.core.edit
import com.example.data.db.AppDatabase
import com.example.data.preferences.userDataStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry

/**
 * 02-005: on a fresh install the entry gate must show onboarding, not the main tree
 * (the seeded-true flash of 02-006 would show home_screen first).
 */
@RunWith(AndroidJUnit4::class)
class MainActivityGateInstrumentedTest {

    companion object {
        @org.junit.BeforeClass
        @JvmStatic
        fun resetToFreshInstall() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                context.packageName,
                android.Manifest.permission.POST_NOTIFICATIONS
            )
            kotlinx.coroutines.runBlocking {
                // Close + unlink the shared singleton, delete the database file and clear the
                // store BEFORE the rule launches the activity: earlier classes seeded
                // routines/profiles into this shared install, and hasAnyLoggedData() would
                // otherwise keep the onboarding gate completed forever.
                runCatching { com.example.data.db.AppDatabase.getInstance(context).close() }
                for (owner in listOf(
                    com.example.data.db.AppDatabase::class.java,
                    com.example.data.db.AppDatabase.Companion::class.java
                )) {
                    val field = owner.declaredFields.firstOrNull {
                        it.type == com.example.data.db.AppDatabase::class.java
                    } ?: continue
                    field.isAccessible = true
                    runCatching { field.set(null, null) }
                    runCatching { field.set(com.example.data.db.AppDatabase.Companion, null) }
                }
                context.deleteDatabase("ironpulse_database")
                repeat(10) { attempt ->
                    val cleared = runCatching { context.userDataStore.edit { it.clear() } }.isSuccess
                    if (cleared) return@runBlocking
                    kotlinx.coroutines.delay(300L * (attempt + 1))
                }
            }
        }
    }
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()



    @Test
    fun freshInstallShowsOnboardingGateNotHome() {
        try {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("onboarding_next_button")
                .fetchSemanticsNodes().isNotEmpty()
        }
        } catch (e: Exception) {
            throw AssertionError(
                "tree:\n" + composeRule.onRoot().printToString(),
                e
            )
        }
        composeRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isEmpty()
        )
    }
}
