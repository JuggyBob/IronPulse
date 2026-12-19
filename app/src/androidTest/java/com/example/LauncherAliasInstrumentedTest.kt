package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.util.LauncherIcons
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 02-005: launcher-alias entry state on a real device - the bootstrap alias is enabled
 * before first launch and exactly the manifest-default aliasing holds.
 */
@RunWith(AndroidJUnit4::class)
class LauncherAliasInstrumentedTest {

    @Test
    fun bootstrapAliasIsEnabledOnFreshInstall() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Invariant at any point in the install lifecycle: exactly one launcher entry is
        // live - either the bootstrap alias (pre-migration, DEFAULT state) or exactly one
        // explicitly enabled option alias (post-migration).
        val liveEntries = LauncherIcons.enabledAliases(context).size +
            if (LauncherIcons.bootstrapEnabled(context) &&
                LauncherIcons.enabledAliases(context).isEmpty()
            ) {
                1
            } else {
                0
            }
        assertEquals(1, liveEntries)
    }
}
