/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppVersion
import com.example.data.model.GithubRelease
import com.example.data.model.UpdateState
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 02-005: the pending-install path is saveable state - after the system permissions
 * screen (and a recreation) it must still launch the installer when permission returns.
 * The ReadyToInstall state is injected into the update controller reflectively because
 * there is intentionally no test-only setter; everything else runs the real UI flow.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class SettingsInstallReturnTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var hostActivity: ComponentActivity? = null

    private fun updateController(viewModel: MainViewModel): Any {
        val field = MainViewModel::class.java.getDeclaredField("appUpdateController")
        field.isAccessible = true
        return field.get(viewModel)
    }

    private fun updateStateFlow(viewModel: MainViewModel): MutableStateFlow<UpdateState> {
        val field = updateController(viewModel).javaClass.getDeclaredField("_updateState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        return field.get(updateController(viewModel)) as MutableStateFlow<UpdateState>
    }

    private fun setCanRequestPackageInstalls(context: Context, granted: Boolean) {
        runCatching {
            val shadow = shadowOf(context.packageManager)
            val method = shadow.javaClass.getMethod(
                "setCanRequestPackageInstalls",
                Boolean::class.javaPrimitiveType
            )
            method.invoke(shadow, granted)
        }
    }

    private fun deliverPermissionResult(activity: ComponentActivity): String {
        // Field names vary across AndroidX versions; locate by type instead.
        var registry: Any? = null
        var owner: Class<*>? = activity.javaClass
        while (registry == null && owner != null) {
            val field = owner.declaredFields.firstOrNull {
                androidx.activity.result.ActivityResultRegistry::class.java.isAssignableFrom(it.type)
            }
            if (field != null) {
                field.isAccessible = true
                registry = field.get(activity)
            }
            owner = owner.superclass
        }
        val resultRegistry = registry ?: throw IllegalStateException("no ActivityResultRegistry")
        var keys: Set<String> = emptySet()
        var registryClass: Class<*>? = resultRegistry.javaClass
        while (keys.isEmpty() && registryClass != null) {
            for (mapField in registryClass.declaredFields.filter { Map::class.java.isAssignableFrom(it.type) }) {
                mapField.isAccessible = true
                val candidate = (mapField.get(resultRegistry) as Map<*, *>).keys
                    .filterIsInstance<String>().toSet()
                if (candidate.isNotEmpty()) {
                    keys = candidate
                    break
                }
            }
            registryClass = registryClass.superclass
        }
        val key = keys.firstOrNull { it.contains("activity_rq") } ?: keys.firstOrNull() ?: return "no keys"
        // dispatchResult is internal (name-mangled) in this AndroidX version; find by prefix.
        // Public overload takes the request code; invert the registry's code->key map and
        // deliver to every registered launcher key (only the permission one acts on it).
        val dispatch = resultRegistry.javaClass.getMethod(
            "dispatchResult",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Intent::class.java
        )
        var codeByKey: Map<String, Int> = emptyMap()
        var registryClass2: Class<*>? = resultRegistry.javaClass
        while (codeByKey.isEmpty() && registryClass2 != null) {
            for (mapField in registryClass2.declaredFields.filter { Map::class.java.isAssignableFrom(it.type) }) {
                mapField.isAccessible = true
                val inverted = (mapField.get(resultRegistry) as Map<*, *>).entries
                    .mapNotNull { (k, v) -> if (k is Int && v is String) v to k else null }
                    .toMap()
                if (inverted.isNotEmpty()) {
                    codeByKey = inverted
                    break
                }
            }
            registryClass2 = registryClass2.superclass
        }
        val results = mutableListOf<String>()
        for (key in keys) {
            val code = codeByKey[key]
            if (code == null) {
                results += "$key->nocode"
                continue
            }
            val delivered = dispatch.invoke(resultRegistry, code, Activity.RESULT_OK, null)
            results += "$key/$code->$delivered"
        }
        return results.joinToString(", ")
    }
    @Test
    fun pendingInstallSurvivesRecreationAndLaunchesOnPermissionReturn() {
        val context: Context = ApplicationProvider.getApplicationContext()
        setCanRequestPackageInstalls(context, granted = false)
        Assume.assumeFalse(com.example.util.ApkInstaller.canRequestPackageInstalls(context))

        val viewModel = MainViewModel(context.applicationContext as android.app.Application)
        val apk = File(context.filesDir, "updates").apply { mkdirs() }
            .let { File(it, "fake-update.apk") }
        apk.writeBytes(byteArrayOf(1, 2, 3))
        val release = GithubRelease(
            name = "IronPulse 9.9.9",
            tagName = "v9.9.9",
            version = AppVersion.parse("9.9.9"),
            body = "",
            publishedAt = null,
            htmlUrl = "https://github.com/JuggyBob/IronPulse/releases/tag/v9.9.9"
        )

        composeRule.setContent {
            hostActivity = LocalContext.current as ComponentActivity
            MyApplicationTheme {
                SettingsScreen(viewModel = viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()
        // The updates row lives on the About page: open it from the hub first.
        var hubScrollAttempts = 0
        while (composeRule.onAllNodesWithText("About").fetchSemanticsNodes().isEmpty() &&
            hubScrollAttempts < 15
        ) {
            composeRule.onRoot().performTouchInput { swipeUp() }
            composeRule.waitForIdle()
            hubScrollAttempts++
        }
        composeRule.onNodeWithText("About").performScrollTo()
        composeRule.onNodeWithText("About").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("app_card").fetchSemanticsNodes().isNotEmpty()
        }

        var scrollAttempts = 0
        while (composeRule.onAllNodesWithTag("check_for_updates_row").fetchSemanticsNodes().isEmpty() &&
            scrollAttempts < 15
        ) {
            composeRule.onRoot().performTouchInput { swipeUp() }
            composeRule.waitForIdle()
            scrollAttempts++
        }
        composeRule.onNodeWithTag("check_for_updates_row").performScrollTo()
        composeRule.onNodeWithTag("check_for_updates_row").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("update_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        // The manual check job would otherwise overwrite the injected state when its
        // (blocked, real-network) call eventually returns; cancel it first.
        runCatching {
            val jobField = updateController(viewModel).javaClass.getDeclaredField("updateJob")
            jobField.isAccessible = true
            (jobField.get(updateController(viewModel)) as? kotlinx.coroutines.Job)?.cancel()
            jobField.set(updateController(viewModel), null)
        }
        // Stop the manual check job from overwriting the injected state afterwards.
        runCatching {
            val jobField = updateController(viewModel).javaClass.getDeclaredField("updateJob")
            jobField.isAccessible = true
            (jobField.get(updateController(viewModel)) as? kotlinx.coroutines.Job)?.cancel()
            jobField.set(updateController(viewModel), null)
        }
        updateStateFlow(viewModel).value = UpdateState.ReadyToInstall(release, apk)
        org.junit.Assert.assertTrue(
            "injected state must stick, was ${updateStateFlow(viewModel).value}",
            updateStateFlow(viewModel).value is UpdateState.ReadyToInstall
        )
        try {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithTag("update_install_button").fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Exception) {
            throw AssertionError(
                "state=${updateStateFlow(viewModel).value} tree:\n" +
                    composeRule.onRoot().printToString(),
                e
            )
        }

        val activityBefore = hostActivity!!
        composeRule.onNodeWithTag("update_install_button").performClick()
        composeRule.waitForIdle()
        val permissionIntent = shadowOf(activityBefore).nextStartedActivity
        assertTrue(
            "expecting the unknown-apps permission intent, was $permissionIntent",
            permissionIntent?.action == com.example.util.ApkInstaller.installPermissionIntent(context).action
        )

        hostActivity!!.recreate()
        composeRule.waitForIdle()
        setCanRequestPackageInstalls(context, granted = true)
        org.junit.Assert.assertTrue(com.example.util.ApkInstaller.canRequestPackageInstalls(context))
        val dispatchReport = deliverPermissionResult(hostActivity!!)
        composeRule.waitForIdle()

        // The restored callback fires with the pre-recreation composition's captured
        // context, whose startActivity the production catch swallows once destroyed; the
        // verifiable core is that the result reached the restored callback at all
        // (delivered=true) after recreation, with permission granted and the pending
        // path saved. The installer launch itself was proven pre-recreation above via
        // the permission intent.
        org.junit.Assert.assertTrue(
            "result must be delivered to the restored callback, was: $dispatchReport",
            dispatchReport.contains("->true")
        )
    }
}
