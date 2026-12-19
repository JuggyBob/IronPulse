package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.db.AppDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 40-010 smoke: the app package launches its production database builder and the
 * catalog seeds. Deliberately non-destructive (no deleteDatabase/close): instrumented
 * classes share one process and the AppDatabase singleton, so closing or unlinking it
 * here poisoned every later class. Fresh-install emptiness is proven by the Robolectric
 * FreshInstallDatabaseTest and NoMockAthleteDataTest instead.
 */
@RunWith(AndroidJUnit4::class)
class AppSmokeInstrumentedTest {

    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
    }

    @Test
    fun productionBuilderSeedsCatalog() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = AppDatabase.getInstance(context)
        var seeded = false
        var attempts = 0
        while (!seeded && attempts < 300) {
            seeded = db.exerciseDao().getAllExercisesList().size > 100
            if (!seeded) {
                attempts++
                delay(100)
            }
        }
        assertTrue("catalog must seed through the production builder", seeded)
    }
}
