/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.UpdateState
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.viewmodel.AppUpdateController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 05-013 + 21-003: update controller startup sweep and cancel/dismiss state transitions. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateControllerTest {

    private lateinit var context: Context
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun startupSweepClearsStaleDownloadLeftovers() = runBlocking {
        val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
        File(updatesDir, "stale.apk").writeBytes(byteArrayOf(1, 2, 3))
        File(updatesDir, "interrupted.apk.part").writeBytes(byteArrayOf(4, 5))

        AppUpdateController(
            application = context.applicationContext as android.app.Application,
            preferences = UserPreferencesRepository(context),
            scope = scope
        )

        withTimeout(10_000) {
            var leftovers = updatesDir.listFiles()?.toList().orEmpty()
            while (leftovers.isNotEmpty()) {
                delay(25)
                leftovers = updatesDir.listFiles()?.toList().orEmpty()
            }
        }
        assertTrue(updatesDir.listFiles().isNullOrEmpty())
    }

    @Test
    fun cancelAndDismissDriveExplicitStates() {
        val controller = AppUpdateController(
            application = context.applicationContext as android.app.Application,
            preferences = UserPreferencesRepository(context),
            scope = scope
        )
        controller.checkForUpdates()
        controller.cancelUpdate()
        assertEquals(UpdateState.Cancelled, controller.updateState.value)

        controller.dismissUpdate()
        assertEquals(UpdateState.Idle, controller.updateState.value)
    }
}
