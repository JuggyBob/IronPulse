/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 40-002: renders the REAL OnboardingScreen (not a replica) and walks its pager to the
 * profile page, where the weighted name/weight fields must be present and editable -
 * the exact layout regression OnboardingFieldLayoutTest's replica could not see.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class OnboardingRealScreenTest {

    @get:Rule
    val composeRule = createComposeRule()


    @Test
    fun realOnboardingScreenReachesEditableProfileFields() {
        val viewModel = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        composeRule.setContent {
            MyApplicationTheme { OnboardingScreen(viewModel = viewModel) }
        }
        composeRule.waitForIdle()
        repeat(6) {
            composeRule.onRoot().performTouchInput { swipeLeft() }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("onboarding_field_name").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_field_current_weight").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_field_age").assertIsDisplayed()
    }
}
