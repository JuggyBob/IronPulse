package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseTranslation
import com.example.data.model.ExerciseType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The additive exercise-translation layer: the 20 -> 21 migration and the translation DAO.
 *
 * The migration test follows the same pattern as the other isolated migration tests in this
 * suite: open a current-schema database, remove the new object, stamp the previous version
 * back on the file, and let Room replay only the step under test. This catches a schema that
 * disagrees with the entity, which a fresh-install test can never see.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExerciseTranslationTest {

    private companion object {
        const val DB_NAME = "exercise_translation_test.db"
    }

    private lateinit var context: Context
    private val opened = mutableListOf<AppDatabase>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DB_NAME)
    }

    @After
    fun tearDown() {
        opened.forEach { it.close() }
        opened.clear()
        context.deleteDatabase(DB_NAME)
    }

    private fun openCurrent(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .build()
            .also { opened += it }

    private fun openWithMigration20to21(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .addMigrations(AppDatabase.MIGRATION_20_21)
            .build()
            .also { opened += it }

    /** Forces Room to create every table, so the file really carries the current schema. */
    private fun createCurrentSchema() {
        val db = openCurrent()
        db.query("PRAGMA user_version", emptyArray()).use { it.moveToFirst() }
        db.close()
    }

    /** Turns a current-schema file into the v20 shape a real install would have had. */
    private fun stampVersion20WithoutTranslations() {
        val file = context.getDatabasePath(DB_NAME)
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { raw ->
            raw.execSQL("DROP TABLE IF EXISTS `exercise_translations`")
            raw.execSQL("PRAGMA user_version = 20")
        }
    }

    @Test
    fun `migration 20 to 21 creates the translation table with its composite key and locale index`() =
        runBlocking {
            createCurrentSchema()
            stampVersion20WithoutTranslations()

            val migrated = openWithMigration20to21()

            val columns = mutableListOf<String>()
            val pkPart = mutableMapOf<String, Int>()
            migrated.query("PRAGMA table_info(`exercise_translations`)", emptyArray()).use { cursor ->
                val nameIx = cursor.getColumnIndex("name")
                val pkIx = cursor.getColumnIndex("pk")
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIx)
                    columns += name
                    pkPart[name] = cursor.getInt(pkIx)
                }
            }
            assertEquals(
                listOf(
                    "sourceId", "locale", "name", "category", "equipment", "target",
                    "secondaryMuscles", "instructions", "translationVersion"
                ),
                columns
            )
            // The composite primary key is (sourceId, locale), in that order.
            assertEquals(1, pkPart["sourceId"])
            assertEquals(2, pkPart["locale"])

            val indexes = mutableSetOf<String>()
            migrated.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'exercise_translations'",
                emptyArray()
            ).use { cursor ->
                while (cursor.moveToNext()) indexes += cursor.getString(0)
            }
            assertTrue("index_exercise_translations_locale" in indexes)

            val indexColumns = mutableListOf<String>()
            migrated.query("PRAGMA index_info(`index_exercise_translations_locale`)", emptyArray())
                .use { cursor ->
                    val nameIx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) indexColumns += cursor.getString(nameIx)
                }
            assertEquals(listOf("locale"), indexColumns)
        }

    @Test
    fun `migration 20 to 21 leaves exercises and their ids untouched`() = runBlocking {
        val created = openCurrent()
        created.exerciseDao().upsertAll(
            listOf(
                Exercise(
                    id = 11L,
                    name = "Bench Press",
                    category = "Chest",
                    exerciseType = ExerciseType.STANDARD_WEIGHT,
                    equipment = "Barbell",
                    sourceId = "0001"
                ),
                Exercise(
                    id = 12L,
                    name = "Squat",
                    category = "Legs",
                    exerciseType = ExerciseType.STANDARD_WEIGHT,
                    equipment = "Barbell",
                    sourceId = "0002"
                )
            )
        )
        created.close()
        stampVersion20WithoutTranslations()

        val migrated = openWithMigration20to21()
        val rows = migrated.exerciseDao().getAllExercisesList().associateBy { it.id }
        assertEquals(2, rows.size)
        assertEquals("Bench Press", rows.getValue(11L).name)
        assertEquals("0001", rows.getValue(11L).sourceId)
        assertEquals(ExerciseType.STANDARD_WEIGHT, rows.getValue(11L).exerciseType)
        assertEquals("Squat", rows.getValue(12L).name)
        assertEquals("0002", rows.getValue(12L).sourceId)
    }

    @Test
    fun `translations can be upserted observed read counted and deleted per locale`() = runBlocking {
        val dao = openCurrent().exerciseTranslationDao()
        val german = ExerciseTranslation(
            sourceId = "0001",
            locale = "de",
            name = "Bankdrücken",
            category = "Brust",
            equipment = "Langhantel",
            target = "Brustmuskeln",
            secondaryMuscles = "[\"Trizeps\",\"Schultern\"]",
            instructions = "Lege dich auf die Bank.",
            translationVersion = 1
        )
        val french = german.copy(
            sourceId = "0002",
            locale = "fr",
            name = "Développé couché",
            translationVersion = 2
        )

        dao.upsertTranslations(listOf(german, french))

        assertEquals(1, dao.countTranslationsForLocale("de"))
        assertEquals(1, dao.countTranslationsForLocale("fr"))
        assertEquals(0, dao.countTranslationsForLocale("it"))

        assertEquals(german, dao.getTranslation("0001", "de"))
        assertEquals(french, dao.getTranslation("0002", "fr"))
        assertNull(dao.getTranslation("0001", "it"))
        assertNull(dao.getTranslation("9999", "de"))

        assertEquals(listOf(german), dao.observeTranslations("de").first())
        assertEquals(listOf(french), dao.observeTranslations("fr").first())
        assertEquals(emptyList<ExerciseTranslation>(), dao.observeTranslations("it").first())

        dao.deleteTranslationsForLocale("de")
        assertEquals(0, dao.countTranslationsForLocale("de"))
        assertEquals(1, dao.countTranslationsForLocale("fr"))
        assertNull(dao.getTranslation("0001", "de"))
        assertEquals(french, dao.getTranslation("0002", "fr"))
    }

    @Test
    fun `upserting the same sourceId and locale replaces instead of duplicating`() = runBlocking {
        val dao = openCurrent().exerciseTranslationDao()
        val original = ExerciseTranslation(
            sourceId = "0001",
            locale = "de",
            name = "Bankdrücken",
            category = "Brust",
            equipment = "Langhantel",
            target = "Brustmuskeln",
            secondaryMuscles = "[]",
            instructions = "Alte Anleitung.",
            translationVersion = 1
        )
        dao.upsertTranslations(
            listOf(original, original.copy(locale = "fr", name = "Développé couché"))
        )

        val replacement = original.copy(
            name = "Bankdrücken (breit)",
            instructions = "Neue Anleitung.",
            translationVersion = 2
        )
        dao.upsertTranslations(listOf(replacement))

        assertEquals(1, dao.countTranslationsForLocale("de"))
        assertEquals(1, dao.countTranslationsForLocale("fr"))
        assertEquals(replacement, dao.getTranslation("0001", "de"))
        assertEquals("Développé couché", dao.getTranslation("0001", "fr")!!.name)
    }

    @Test
    fun `secondaryMuscles round trips as a JSON array string`() = runBlocking {
        val dao = openCurrent().exerciseTranslationDao()
        val json = "[\"Hüftbeuger\",\"Unterer Rücken\"]"
        dao.upsertTranslations(
            listOf(
                ExerciseTranslation(
                    sourceId = "0001",
                    locale = "de",
                    name = "Bauchbeuge",
                    category = "Rumpf",
                    equipment = "Bodyweight",
                    target = "Bauch",
                    secondaryMuscles = json,
                    instructions = "Anleitung.",
                    translationVersion = 3
                )
            )
        )

        val stored = dao.getTranslation("0001", "de")!!
        assertEquals(json, stored.secondaryMuscles)
        assertEquals(
            listOf("Hüftbeuger", "Unterer Rücken"),
            Exercise.parseMuscleList(stored.secondaryMuscles)
        )
    }
}
