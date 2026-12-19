package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Per-step migrations (10 -> 11, 11 -> 12, 12 -> 13) run directly against a hand-built
 * predecessor schema (39-013).
 *
 * The previous versions of these tests created the CURRENT schema, dropped selected objects,
 * stamped an old user_version and reopened through Room, so every step ran against a hybrid
 * schema no shipped build ever had: tables and columns added by later migrations were still
 * present. Here each migration is invoked on its own against the minimal predecessor shape it
 * actually reads and writes, following the WarmupMigrationTest / DropSetMigrationTest pattern.
 * The full-chain upgrade (v3 and v6 to current) stays in DatabaseUpgradePathTest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IsolatedMigrationStepsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "isolated_migration_steps.db"
    private val helpers = mutableListOf<SupportSQLiteOpenHelper>()

    @After
    fun tearDown() {
        helpers.forEach { runCatching { it.close() } }
        helpers.clear()
        context.deleteDatabase(dbName)
    }

    private fun predecessorDb(version: Int, body: (SupportSQLiteDatabase) -> Unit): SupportSQLiteDatabase {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: SupportSQLiteDatabase) = body(db)
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helpers += helper
        return helper.writableDatabase
    }

    private fun SupportSQLiteDatabase.rows(sql: String): List<List<Any?>> {
        val result = mutableListOf<List<Any?>>()
        query(sql, emptyArray()).use { cursor ->
            while (cursor.moveToNext()) {
                result += (0 until cursor.columnCount).map { index ->
                    when (cursor.getType(index)) {
                        android.database.Cursor.FIELD_TYPE_NULL -> null
                        android.database.Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index)
                        android.database.Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                        else -> cursor.getString(index)
                    }
                }
            }
        }
        return result
    }

    @Test
    fun `migration 10 to 11 stamps the latest weigh-in at or before the session end`() {
        val db = predecessorDb(10) { db ->
            db.execSQL("CREATE TABLE workout_sessions (id INTEGER PRIMARY KEY, endTime INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE body_weight_logs (id INTEGER PRIMARY KEY, weightKg REAL NOT NULL, timestamp INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE user_profile (id INTEGER PRIMARY KEY, currentWeightKg REAL NOT NULL)")
            db.execSQL(
                "CREATE TABLE logged_sets (id INTEGER PRIMARY KEY, sessionId INTEGER NOT NULL, " +
                    "timestamp INTEGER NOT NULL, bodyWeightKg REAL NOT NULL, weight REAL NOT NULL, reps INTEGER NOT NULL)"
            )
            db.execSQL("INSERT INTO workout_sessions VALUES (1, 2000)")
            db.execSQL("INSERT INTO body_weight_logs VALUES (1, 81.5, 900), (2, 84.0, 2500)")
            db.execSQL("INSERT INTO user_profile VALUES (1, 79.0)")
            // Set 1 predates any snapshot; set 2 already carries one and must not be rewritten.
            db.execSQL("INSERT INTO logged_sets VALUES (1, 1, 1500, 0.0, 0.0, 10)")
            db.execSQL("INSERT INTO logged_sets VALUES (2, 1, 1600, 70.0, 60.0, 8)")
        }
        try {
            AppDatabase.MIGRATION_10_11.migrate(db)
            val rows = db.rows("SELECT id, bodyWeightKg, weight, reps FROM logged_sets ORDER BY id")
            assertEquals(listOf(1L, 81.5, 0.0, 10L), rows[0])
            assertEquals(listOf(2L, 70.0, 60.0, 8L), rows[1])
            val indexes = db.rows("SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_body_weight_logs_timestamp'")
            assertEquals(1, indexes.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 10 to 11 falls back to the earliest weigh-in, then the profile row`() {
        val db = predecessorDb(10) { db ->
            db.execSQL("CREATE TABLE workout_sessions (id INTEGER PRIMARY KEY, endTime INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE body_weight_logs (id INTEGER PRIMARY KEY, weightKg REAL NOT NULL, timestamp INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE user_profile (id INTEGER PRIMARY KEY, currentWeightKg REAL NOT NULL)")
            db.execSQL(
                "CREATE TABLE logged_sets (id INTEGER PRIMARY KEY, sessionId INTEGER NOT NULL, " +
                    "timestamp INTEGER NOT NULL, bodyWeightKg REAL NOT NULL)"
            )
            db.execSQL("INSERT INTO workout_sessions VALUES (1, 2000), (2, 3000)")
            db.execSQL("INSERT INTO body_weight_logs VALUES (1, 84.0, 2500)")
            db.execSQL("INSERT INTO user_profile VALUES (1, 79.0)")
            db.execSQL("INSERT INTO logged_sets VALUES (1, 1, 1500, 0.0)")
            db.execSQL("INSERT INTO logged_sets VALUES (2, 99, 1500, 0.0)")
        }
        try {
            AppDatabase.MIGRATION_10_11.migrate(db)
            val rows = db.rows("SELECT id, bodyWeightKg FROM logged_sets ORDER BY id")
            // Session 1 ended before the only weigh-in: the earliest weigh-in is the fallback.
            assertEquals(listOf(1L, 84.0), rows[0])
            // Session 99 does not exist: the end time falls back to the set timestamp, still
            // before the weigh-in, so the earliest weigh-in applies again rather than the profile.
            assertEquals(listOf(2L, 84.0), rows[1])
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 11 to 12 creates every hot query index on the predecessor tables`() {
        val db = predecessorDb(11) { db ->
            db.execSQL("CREATE TABLE workout_sessions (id INTEGER PRIMARY KEY, startTime INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE logged_sets (id INTEGER PRIMARY KEY, sessionId INTEGER NOT NULL, exerciseName TEXT NOT NULL, timestamp INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE saved_routines (id INTEGER PRIMARY KEY, createdAt INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE body_weight_logs (id INTEGER PRIMARY KEY, timestamp INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE chat_sessions (id TEXT PRIMARY KEY, lastUpdatedAt INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE chat_messages (id TEXT PRIMARY KEY, sessionId TEXT NOT NULL, timestamp INTEGER NOT NULL)")
            db.execSQL("INSERT INTO workout_sessions VALUES (1, 1000)")
            db.execSQL("INSERT INTO logged_sets VALUES (1, 1, 'Pull-up', 1500)")
        }
        try {
            AppDatabase.MIGRATION_11_12.migrate(db)
            val expected = listOf(
                "index_workout_sessions_startTime",
                "index_logged_sets_sessionId",
                "index_logged_sets_exerciseName",
                "index_logged_sets_timestamp",
                "index_saved_routines_createdAt",
                "index_body_weight_logs_timestamp",
                "index_chat_sessions_lastUpdatedAt",
                "index_chat_messages_sessionId",
                "index_chat_messages_timestamp"
            )
            val indexes = db.rows("SELECT name FROM sqlite_master WHERE type = 'index'")
                .map { it.single() as String }.toSet()
            expected.forEach { index ->
                assertTrue("migration 11 -> 12 must create $index", index in indexes)
            }
            val columns = db.rows("PRAGMA index_info(`index_logged_sets_sessionId`)").map { it[2] as String }
            assertEquals(listOf("sessionId"), columns)
            // Existing rows survive untouched.
            assertEquals(listOf(listOf(1L, "Pull-up")), db.rows("SELECT id, exerciseName FROM logged_sets"))
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 12 to 13 adds the schedule link columns and table to a v12 session table`() {
        val db = predecessorDb(12) { db ->
            db.execSQL(
                "CREATE TABLE workout_sessions (id INTEGER PRIMARY KEY, title TEXT NOT NULL, " +
                    "startTime INTEGER NOT NULL, endTime INTEGER NOT NULL, notes TEXT NOT NULL)"
            )
            db.execSQL("INSERT INTO workout_sessions VALUES (1, 'Legacy', 1000, 2000, '')")
        }
        try {
            AppDatabase.MIGRATION_12_13.migrate(db)
            val columns = db.rows("PRAGMA table_info(`workout_sessions`)").map { it[1] as String }
            assertTrue("routineId" in columns)
            assertTrue("routineWeekday" in columns)
            assertTrue("plannedDate" in columns)
            // dateKey arrives in 13 -> 14, so a true v12 -> v13 step must NOT have it yet.
            assertTrue("plannedDateKey belongs to 13 -> 14, not this step", "plannedDateKey" !in columns)

            val scheduleColumns = db.rows("PRAGMA table_info(`scheduled_workout_days`)").map { it[1] as String }
            assertEquals(
                listOf("dateStart", "routineId", "weekday", "dayTitle", "exerciseCount", "capturedAt"),
                scheduleColumns
            )

            val legacy = db.rows("SELECT routineId, routineWeekday, plannedDate FROM workout_sessions WHERE id = 1").single()
            assertEquals(listOf(0L, 0L, 0L), legacy)
        } finally {
            db.close()
        }
    }
}