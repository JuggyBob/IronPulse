package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * F6a addition for 40-009: opening the database through the exact production
 * builder and prepopulation callback a fresh install uses must seed the
 * exercise catalog and nothing else - no mock athlete, no demo history.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FreshInstallDatabaseTest {

    @Test
    fun freshInstallSeedsCatalogOnlyThroughProductionBuilder() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // The production singleton survives across test classes in the same Robolectric
        // sandbox; reset it so this test really observes a fresh install.
        val instanceField = AppDatabase::class.java.getDeclaredField("INSTANCE")
        instanceField.isAccessible = true
        (instanceField.get(null) as? AppDatabase)?.close()
        instanceField.set(null, null)
        context.deleteDatabase("ironpulse_database")

        val db = AppDatabase.getInstance(context)
        try {
            // The onCreate callback seeds asynchronously on IO; poll the real
            // catalog instead of sleeping a fixed (flaky) duration.
            var seeded = false
            var attempts = 0
            while (!seeded && attempts < 300) {
                if (db.exerciseDao().getAllExercisesList().isNotEmpty()) {
                    seeded = true
                } else {
                    Thread.sleep(100L)
                    attempts++
                }
            }
            assertTrue("fresh install must seed the exercise catalog", seeded)
            assertTrue(
                "catalog must be the full shipped dataset",
                db.exerciseDao().getAllExercisesList().size > 1000
            )

            assertNull(
                "no default athlete profile may be invented",
                db.userProfileDao().getProfileDirect()
            )
            assertTrue(
                "no demo workout sessions may exist",
                db.workoutDao().getAllSessionsWithSetsOnce().isEmpty()
            )
            assertTrue(
                "no starter routines may be persisted as user data",
                db.savedRoutineDao().getAllRoutinesOnce().isEmpty()
            )
            assertTrue(
                "no sample weigh-ins may exist",
                db.bodyWeightDao().getAllWeightLogsOnce().isEmpty()
            )
            assertTrue(
                "no schedule days may be materialized",
                db.scheduleDao().getAllScheduleDaysOnce().isEmpty()
            )
            // 08-006: fresh installs carry vocabulary triggers (Room cannot declare CHECKs).
            val triggerCount = db.openHelper.readableDatabase.query(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'trigger' AND name LIKE 'trg_%'"
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
            assertTrue("vocabulary triggers must exist on fresh install, was $triggerCount", triggerCount >= 10)
            runCatching {
                db.exerciseDao().insert(
                    Exercise(
                        name = "Bogus Category Exercise",
                        category = "Bogus",
                        exerciseType = "STANDARD_WEIGHT"
                    )
                )
            }
            assertNull(
                "out-of-vocabulary category must be rejected by trigger",
                db.exerciseDao().getExerciseByName("Bogus Category Exercise")
            )
        } finally {
            db.close()
            instanceField.set(null, null)
        }
    }
}
