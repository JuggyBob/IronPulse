package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.MuscleCategory
import com.example.data.seed.DatasetSeeder
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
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
 * F6a additions for 13-012: the shipped asset invariants the catalog suite missed,
 * by-sourceId rename refresh (13-004) and legacy AI-row protection (13-005).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatasetSeederFixTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seed() =
        DatasetSeeder.seedFresh(ApplicationProvider.getApplicationContext<Context>(), db.exerciseDao())

    @Test
    fun shippedAssetHasNoNormalizedNameOrSourceIdDuplicates() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val array = JSONArray(
            context.assets.open("exercises.json").use { it.readBytes().decodeToString() }
        )
        val names = mutableListOf<String>()
        val sourceIds = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val record = array.optJSONObject(i) ?: continue
            val name = record.optString("name").trim().lowercase()
            if (name.isNotEmpty()) names.add(name)
            val id = record.optString("id").trim()
            if (id.isNotEmpty()) sourceIds.add(id)
        }
        assertTrue("expected the full shipped catalog", names.size > 1000)
        val duplicateNames = names.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertEquals(
            "no two shipped records may share a normalized name: " + duplicateNames,
            names.size, names.distinct().size
        )
        assertEquals(
            "no two shipped records may share a sourceId",
            sourceIds.size, sourceIds.distinct().size
        )
    }

    @Test
    fun renamedLibraryRowIsRefreshedBySourceIdInPlace() = runBlocking {
        seed()
        val dao = db.exerciseDao()
        val bench = dao.getAllExercisesList().first { it.name == "Barbell Bench Press" }
        assertTrue(bench.sourceId.isNotBlank())

        // The athlete renamed the library row; the sourceId still identifies it.
        val updated = dao.updateLibraryExercise(
            id = bench.id,
            name = "Renamed Bench ZZ",
            category = bench.category,
            exerciseType = bench.exerciseType,
            equipment = bench.equipment,
            description = bench.description,
            instructions = bench.instructions,
            bodyPart = bench.bodyPart,
            target = bench.target,
            secondaryMuscles = bench.secondaryMuscles,
            supportedFields = bench.supportedFields
        )
        assertEquals(1, updated)

        seed()

        val all = dao.getAllExercisesList()
        val refreshed = all.first { it.id == bench.id }
        assertEquals("Barbell Bench Press", refreshed.name)
        assertTrue(refreshed.mediaPath.endsWith(".gif"))
        assertFalse(all.any { it.name == "Renamed Bench ZZ" })
    }

    @Test
    fun legacyAiRegisteredRowSurvivesReseedUntouched() = runBlocking {
        val dao = db.exerciseDao()
        // Legacy shape: AI-registered but isCustom was never set (13-005).
        dao.insert(
            Exercise(
                name = "Barbell Bench Press",
                category = MuscleCategory.CHEST,
                exerciseType = ExerciseType.PURE_BODYWEIGHT,
                equipment = "AI registered bar",
                description = "Registered by AI before the flag existed",
                isCustom = false,
                isAiGenerated = true
            )
        )

        seed()

        val matches = dao.getAllExercisesList().filter { it.name == "Barbell Bench Press" }
        assertEquals(1, matches.size)
        val row = matches.single()
        assertTrue(row.isAiGenerated)
        assertFalse(row.isCustom)
        assertEquals("AI registered bar", row.equipment)
        assertEquals(ExerciseType.PURE_BODYWEIGHT, row.exerciseType)
        assertEquals("Registered by AI before the flag existed", row.description)
    }
}
