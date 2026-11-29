package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.dao.ExerciseTranslationDao
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.seed.ExerciseTranslationSeeder
import java.io.ByteArrayInputStream
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Import behaviour of the exercise-translation seeder.
 *
 * Everything goes through [ExerciseTranslationSeeder.seedFromStream], so the tests need no shipped
 * asset and no change to the production version preferences. The in-memory version store stands in
 * for the SharedPreferences gate; the DAO is a real Room database so the composite key and the
 * locale-scoped delete are exercised as they are in the app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExerciseTranslationSeederTest {

    private companion object {
        const val DB_NAME = "exercise_translation_seeder_test.db"

        const val FIXTURE = """
            {
              "schema": "ironpulse.exercise-translations/v1",
              "locale": "de",
              "translation_version": 1,
              "record_count": 5,
              "records": [
                {
                  "id": "0001",
                  "name": "Bankdrücken",
                  "category": "Brust",
                  "equipment": "Langhantel",
                  "target": "Brustmuskeln",
                  "secondaryMuscles": ["Trizeps", "Schultern"],
                  "instructions": "Lege dich auf die Bank."
                },
                {
                  "id": "0002",
                  "name": "Kniebeuge",
                  "category": "Beine",
                  "equipment": "Langhantel",
                  "target": "Oberschenkel",
                  "secondaryMuscles": [],
                  "instructions": null,
                  "untranslated": ["instructions"]
                },
                {
                  "id": "0003",
                  "name": "Teilweise übersetzt",
                  "category": null,
                  "equipment": "",
                  "target": null,
                  "secondaryMuscles": null,
                  "instructions": null
                },
                { "name": "Keine ID", "category": "Brust" },
                "not an object"
              ]
            }
        """

        const val REVISED_FIXTURE = """
            {
              "schema": "ironpulse.exercise-translations/v1",
              "locale": "de",
              "translation_version": 2,
              "records": [
                {
                  "id": "0001",
                  "name": "Bankdrücken (breit)",
                  "category": "Brust",
                  "equipment": "Langhantel",
                  "target": "Brustmuskeln",
                  "secondaryMuscles": ["Trizeps"],
                  "instructions": "Neue Anleitung."
                }
              ]
            }
        """

        const val FRENCH_FIXTURE = """
            {
              "schema": "ironpulse.exercise-translations/v1",
              "locale": "fr",
              "translation_version": 1,
              "records": [
                {
                  "id": "0001",
                  "name": "Développé couché",
                  "category": "Poitrine",
                  "equipment": "Barre",
                  "target": "Pectoraux",
                  "secondaryMuscles": ["Triceps"],
                  "instructions": "Allongez-vous sur le banc."
                }
              ]
            }
        """
    }

    private class MemoryVersionStore : ExerciseTranslationSeeder.TranslationVersionStore {
        val versions = mutableMapOf<String, Int>()
        override fun versionFor(locale: String): Int = versions[locale] ?: 0
        override fun record(locale: String, version: Int) {
            versions[locale] = version
        }
    }

    private fun stream(json: String) = ByteArrayInputStream(json.toByteArray(Charsets.UTF_8))

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var dao: ExerciseTranslationDao

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DB_NAME)
        database = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .build()
        dao = database.exerciseTranslationDao()
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun `import reads all records skips unusable ones and never touches canonical exercises`() =
        runBlocking {
            database.exerciseDao().insert(
                Exercise(
                    id = 5L,
                    name = "Bench Press",
                    category = "Chest",
                    exerciseType = ExerciseType.STANDARD_WEIGHT,
                    instructions = "Lie on the bench.",
                    equipment = "Barbell",
                    secondaryMuscles = "[\"Triceps\"]",
                    sourceId = "0001"
                )
            )

            val result = ExerciseTranslationSeeder.seedFromStream("de", stream(FIXTURE), dao, 1)

            assertEquals(
                ExerciseTranslationSeeder.ImportResult.Imported(
                    locale = "de", version = 1, imported = 3, skipped = 2
                ),
                result
            )
            assertEquals(3, dao.countTranslationsForLocale("de"))

            val bench = dao.getTranslation("0001", "de")!!
            assertEquals("Bankdrücken", bench.name)
            assertEquals("Brust", bench.category)
            assertEquals("Langhantel", bench.equipment)
            assertEquals("Trizeps", Exercise.parseMuscleList(bench.secondaryMuscles)[0])
            assertEquals("Lege dich auf die Bank.", bench.instructions)
            assertEquals(1, bench.translationVersion)

            // A declared fallback stays blank rather than copying English into the translation row.
            val squat = dao.getTranslation("0002", "de")!!
            assertEquals("Kniebeuge", squat.name)
            assertEquals("", squat.instructions)
            assertEquals("[]", squat.secondaryMuscles)

            val partial = dao.getTranslation("0003", "de")!!
            assertEquals("Teilweise übersetzt", partial.name)
            assertEquals("", partial.category)
            assertEquals("", partial.equipment)
            assertEquals("[]", partial.secondaryMuscles)

            val canonical = database.exerciseDao().getExerciseById(5L)!!
            assertEquals("Bench Press", canonical.name)
            assertEquals("Lie on the bench.", canonical.instructions)
            assertEquals("Barbell", canonical.equipment)
            assertEquals(5L, canonical.id)
        }

    @Test
    fun `re-importing the same locale is idempotent and a higher version replaces its rows`() =
        runBlocking {
            val first = ExerciseTranslationSeeder.seedFromStream("de", stream(FIXTURE), dao, 1)
            assertTrue(first is ExerciseTranslationSeeder.ImportResult.Imported)

            val again = ExerciseTranslationSeeder.seedFromStream("de", stream(FIXTURE), dao, 1)
            assertEquals(3, dao.countTranslationsForLocale("de"))
            assertEquals("Bankdrücken", dao.getTranslation("0001", "de")!!.name)
            assertTrue(again is ExerciseTranslationSeeder.ImportResult.Imported)

            // A replacement is scoped to this locale: stale rows for ids no longer in the file go.
            val revised = ExerciseTranslationSeeder.seedFromStream("de", stream(REVISED_FIXTURE), dao, 2)
            assertEquals(
                ExerciseTranslationSeeder.ImportResult.Imported("de", 2, 1, 0),
                revised
            )
            assertEquals(1, dao.countTranslationsForLocale("de"))
            assertEquals("Bankdrücken (breit)", dao.getTranslation("0001", "de")!!.name)
            assertEquals(2, dao.getTranslation("0001", "de")!!.translationVersion)
        }

    @Test
    fun `version gate skips an already imported locale until the version increases`() = runBlocking {
        val store = MemoryVersionStore()

        ExerciseTranslationSeeder.seedFromStream("de", stream(FIXTURE), dao, 1, store)
        assertEquals(1, store.versionFor("de"))

        // The revised file is never even applied at the same version.
        val skipped = ExerciseTranslationSeeder.seedFromStream("de", stream(REVISED_FIXTURE), dao, 1, store)
        assertEquals(ExerciseTranslationSeeder.ImportResult.Skipped("de", 1), skipped)
        assertEquals("Bankdrücken", dao.getTranslation("0001", "de")!!.name)
        assertEquals(1, store.versionFor("de"))

        val bumped = ExerciseTranslationSeeder.seedFromStream("de", stream(REVISED_FIXTURE), dao, 2, store)
        assertTrue(bumped is ExerciseTranslationSeeder.ImportResult.Imported)
        assertEquals("Bankdrücken (breit)", dao.getTranslation("0001", "de")!!.name)
        assertEquals(2, store.versionFor("de"))

        // A stale file can never roll a locale back.
        assertEquals(
            ExerciseTranslationSeeder.ImportResult.Skipped("de", 2),
            ExerciseTranslationSeeder.seedFromStream("de", stream(FIXTURE), dao, 1, store)
        )
    }

    @Test
    fun `file translation version can drive the gate and locales stay isolated`() = runBlocking {
        val store = MemoryVersionStore()
        val fromFile = ExerciseTranslationSeeder.seedFromStream(
            "de", stream(FIXTURE), dao, ExerciseTranslationSeeder.USE_FILE_VERSION, store
        )
        assertEquals(
            ExerciseTranslationSeeder.ImportResult.Imported("de", 1, 3, 2),
            fromFile
        )

        ExerciseTranslationSeeder.seedFromStream("fr", stream(FRENCH_FIXTURE), dao, 1, store)

        assertEquals(3, dao.countTranslationsForLocale("de"))
        assertEquals(1, dao.countTranslationsForLocale("fr"))
        assertEquals("Bankdrücken", dao.getTranslation("0001", "de")!!.name)
        assertEquals("Développé couché", dao.getTranslation("0001", "fr")!!.name)
        assertEquals(1, store.versionFor("de"))
        assertEquals(1, store.versionFor("fr"))
    }

    @Test
    fun `invalid files are reported without writing anything`() = runBlocking {
        val badSchema = FIXTURE.replace("ironpulse.exercise-translations/v1", "wrong/schema")
        val badLocale = FIXTURE.replace("\"locale\": \"de\"", "\"locale\": \"fr\"")
        val malformed = "{ \"schema\": "

        assertTrue(
            ExerciseTranslationSeeder.seedFromStream("de", stream(badSchema), dao, 1)
                is ExerciseTranslationSeeder.ImportResult.Invalid
        )
        assertTrue(
            ExerciseTranslationSeeder.seedFromStream("de", stream(badLocale), dao, 1)
                is ExerciseTranslationSeeder.ImportResult.Invalid
        )
        assertTrue(
            ExerciseTranslationSeeder.seedFromStream("de", stream(malformed), dao, 1)
                is ExerciseTranslationSeeder.ImportResult.Invalid
        )
        assertEquals(0, dao.countTranslationsForLocale("de"))
    }

    @Test
    fun `asset path uses the per locale merged file name`() {
        assertEquals(
            "exercise-translations/de.json",
            ExerciseTranslationSeeder.assetPath("de")
        )
        assertEquals(
            "exercise-translations/zh-CN.json",
            ExerciseTranslationSeeder.assetPath("zh-CN")
        )
    }
}
