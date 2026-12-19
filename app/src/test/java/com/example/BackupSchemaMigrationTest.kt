/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import com.example.data.backup.ArchivePayload
import com.example.data.backup.BackupErrorCode
import com.example.data.backup.BackupException
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManifest
import com.example.data.backup.BackupMapper
import com.example.data.backup.BackupSchemaMigration
import com.example.data.backup.BackupSchemaMigrations
import com.example.data.backup.JsonNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupSchemaMigrationTest {

    private class AddField(
        override val fromVersion: Int,
        override val toVersion: Int,
        private val field: String,
        private val value: String
    ) : BackupSchemaMigration {
        override fun migrate(sections: MutableMap<String, JsonNode.Obj>) {
            sections.getValue("profile")[field] = JsonNode.Str(value)
        }
    }

    @Test
    fun `migrations run in contiguous order and preserve existing fields`() {
        val sections = mutableMapOf<String, JsonNode.Obj>(
            "profile" to JsonNode.Obj(
                linkedMapOf(
                    "name" to JsonNode.Str("Athlete"),
                    "weight" to JsonNode.Num("81.25"),
                    "timestamp" to JsonNode.Num("1760000000000")
                )
            )
        )
        val migrations = listOf(
            AddField(1, 2, "first", "one"),
            AddField(2, 3, "second", "two")
        )

        BackupSchemaMigrations.migrate(sections, fromVersion = 1, toVersion = 3, migrations = migrations)

        val profile = sections.getValue("profile")
        assertEquals("Athlete", (profile["name"] as JsonNode.Str).value)
        assertEquals("81.25", (profile["weight"] as JsonNode.Num).literal)
        assertEquals("1760000000000", (profile["timestamp"] as JsonNode.Num).literal)
        assertEquals("one", (profile["first"] as JsonNode.Str).value)
        assertEquals("two", (profile["second"] as JsonNode.Str).value)
    }

    @Test
    fun `a missing migration step is rejected instead of guessed`() {
        val sections = mutableMapOf<String, JsonNode.Obj>("profile" to JsonNode.Obj())
        try {
            BackupSchemaMigrations.migrate(
                sections,
                fromVersion = 1,
                toVersion = 3,
                migrations = listOf(AddField(1, 2, "first", "one"))
            )
            fail("expected an unsupported-schema failure")
        } catch (e: BackupException) {
            assertEquals(BackupErrorCode.UNSUPPORTED_SCHEMA, e.code)
        }
    }

    @Test
    fun `migration refuses to go backwards or start below the supported version`() {
        val sections = mutableMapOf<String, JsonNode.Obj>("profile" to JsonNode.Obj())
        try {
            BackupSchemaMigrations.migrate(sections, fromVersion = 2, toVersion = 1, migrations = emptyList())
            fail("expected a failure")
        } catch (e: BackupException) {
            assertEquals(BackupErrorCode.UNSUPPORTED_SCHEMA, e.code)
        }
        try {
            BackupSchemaMigrations.migrate(sections, fromVersion = 0, toVersion = 1, migrations = emptyList())
            fail("expected a failure")
        } catch (e: BackupException) {
            assertEquals(BackupErrorCode.UNSUPPORTED_SCHEMA, e.code)
        }
    }

    @Test
    fun `json tree keeps numeric literals exactly`() {
        val source = """{"weight":81.250,"timestamp":1760000000000,"nested":{"distance":1.2300}}"""
        val node = JsonNode.parse(source.toByteArray())
        assertTrue(node is JsonNode.Obj)
        val rendered = node.render()
        assertTrue(rendered.contains("81.250"))
        assertTrue(rendered.contains("1760000000000"))
        assertTrue(rendered.contains("1.2300"))
    }

    @Test
    fun `the production migration chain is contiguous from v1 to the current schema`() {
        val all = BackupSchemaMigrations.all
        val current = BackupFormat.CURRENT_DATA_SCHEMA_VERSION
        assertEquals(current - 1, all.size)
        assertEquals((1 until current).toList(), all.map { it.fromVersion }.sorted())
        all.forEach { step ->
            assertEquals("step ${step.fromVersion} must advance by one", step.fromVersion + 1, step.toVersion)
        }
        assertEquals(1, all.minOf { it.fromVersion })
        assertEquals(current, all.maxOf { it.toVersion })
    }

    private fun v1Sections(): MutableMap<String, JsonNode.Obj> = mutableMapOf(
        BackupFormat.SECTION_PROFILE to JsonNode.Obj(
            linkedMapOf(
                "name" to JsonNode.Str("Athlete"),
                "weight" to JsonNode.Num("81.25")
            )
        ),
        BackupFormat.SECTION_PREFERENCES to JsonNode.Obj(
            linkedMapOf("unit" to JsonNode.Str("kg"))
        ),
        BackupFormat.SECTION_DASHBOARD to JsonNode.Obj(linkedMapOf(
            "weeklyGoal" to JsonNode.Num("5")
        )),
        BackupFormat.SECTION_EXERCISES to JsonNode.Obj(
            linkedMapOf(
                "exercises" to JsonNode.Arr(
                    mutableListOf(
                        JsonNode.Obj(
                            linkedMapOf(
                                "id" to JsonNode.Num("9001"),
                                "name" to JsonNode.Str("Probe Press"),
                                "category" to JsonNode.Str("Chest"),
                                "bodyPart" to JsonNode.Str("Chest"),
                                "target" to JsonNode.Str("Pectorals"),
                                "secondaryMuscles" to JsonNode.Str("[]"),
                                "exerciseType" to JsonNode.Str("STANDARD_WEIGHT"),
                                "instructions" to JsonNode.Str("Press."),
                                "description" to JsonNode.Str(""),
                                "equipment" to JsonNode.Str("Barbell"),
                                "mediaPath" to JsonNode.Str(""),
                                "sourceId" to JsonNode.Str("9001"),
                                "isCustom" to JsonNode.Bool(false),
                                "isAiGenerated" to JsonNode.Bool(false)
                            )
                        )
                    )
                )
            )
        ),
        BackupFormat.SECTION_WORKOUTS to JsonNode.Obj(
            linkedMapOf(
                "sessions" to JsonNode.Arr(),
                "sets" to JsonNode.Arr(
                    mutableListOf(
                        JsonNode.Obj(
                            linkedMapOf(
                                "id" to JsonNode.Num("100"),
                                "sessionId" to JsonNode.Num("10"),
                                "exerciseId" to JsonNode.Num("9001"),
                                "exerciseName" to JsonNode.Str("Probe Press"),
                                "exerciseType" to JsonNode.Str("STANDARD_WEIGHT"),
                                "setNumber" to JsonNode.Num("1"),
                                "weight" to JsonNode.Num("82.5"),
                                "addedWeight" to JsonNode.Num("2.5"),
                                "reps" to JsonNode.Num("5"),
                                "holdDurationSeconds" to JsonNode.Num("0"),
                                "distanceKm" to JsonNode.Num("0.0"),
                                "isCompleted" to JsonNode.Bool(true),
                                "timestamp" to JsonNode.Num("1759000000000"),
                                "bodyWeightKg" to JsonNode.Num("81.25")
                            )
                        )
                    )
                )
            )
        ),
        BackupFormat.SECTION_ROUTINES to JsonNode.Obj(
            linkedMapOf("routines" to JsonNode.Arr())
        ),
        BackupFormat.SECTION_PROGRESS to JsonNode.Obj(
            linkedMapOf("bodyWeightLogs" to JsonNode.Arr())
        ),
        BackupFormat.SECTION_AI to JsonNode.Obj(
            linkedMapOf("chatSessions" to JsonNode.Arr())
        )
    )

    @Test
    fun `a field rich v1 sections map migrates through the full production chain to v7`() {
        val sections = v1Sections()
        BackupSchemaMigrations.migrate(sections, fromVersion = 1)

        // Pre-existing values are preserved byte-for-byte, never reinterpreted.
        val profile = sections.getValue(BackupFormat.SECTION_PROFILE)
        assertEquals("Athlete", (profile["name"] as JsonNode.Str).value)
        assertEquals("81.25", (profile["weight"] as JsonNode.Num).literal)

        // v1 -> v2 defaults.
        val preferences = sections.getValue(BackupFormat.SECTION_PREFERENCES)
        val widgetThemes = preferences["widgetThemes"] as JsonNode.Obj
        assertEquals("ironpulse", (widgetThemes["streak"] as JsonNode.Str).value)
        assertEquals("ironpulse", (widgetThemes["weekly"] as JsonNode.Str).value)
        assertEquals("ironpulse", (widgetThemes["profile"] as JsonNode.Str).value)
        assertEquals(false, (preferences["aiWorkoutDataAccess"] as JsonNode.Bool).value)
        assertEquals(false, (preferences["postWorkoutAiSummaries"] as JsonNode.Bool).value)
        val ai = sections.getValue(BackupFormat.SECTION_AI)
        assertTrue((ai["workoutSummaries"] as JsonNode.Arr).values.isEmpty())

        // V6 -> v7 effort display default, applied last in the chain.
        assertEquals("RIR", (preferences["effortDisplay"] as JsonNode.Str).value)

        // v2 -> v3 schedule layer.
        val routines = sections.getValue(BackupFormat.SECTION_ROUTINES)
        assertTrue((routines["schedules"] as JsonNode.Arr).values.isEmpty())
        assertTrue((routines["scheduleSlots"] as JsonNode.Arr).values.isEmpty())

        // v3 -> v4, v4 -> v5 and v6 -> v7 set defaults, composed on the same set.
        val sets = (sections.getValue(BackupFormat.SECTION_WORKOUTS)["sets"] as JsonNode.Arr).values
        val set = sets.single() as JsonNode.Obj
        assertEquals(false, (set["isWarmup"] as JsonNode.Bool).value)
        assertEquals(JsonNode.Null, set["restSecondsOverride"])
        assertEquals("legacy-100", (set["setUid"] as JsonNode.Str).value)
        assertEquals(JsonNode.Null, set["parentSetUid"])
        assertEquals("0", (set["dropIndex"] as JsonNode.Num).literal)
        assertEquals(JsonNode.Null, set["supersetGroupId"])
        assertEquals(JsonNode.Null, set["effortRpe"])
        assertEquals("82.5", (set["weight"] as JsonNode.Num).literal)
        assertEquals("2.5", (set["addedWeight"] as JsonNode.Num).literal)

        // v5 -> v6 field list default.
        val exercises = (sections.getValue(BackupFormat.SECTION_EXERCISES)["exercises"] as JsonNode.Arr).values
        val exercise = exercises.single() as JsonNode.Obj
        assertEquals("", (exercise["supportedFields"] as JsonNode.Str).value)
        assertEquals("Probe Press", (exercise["name"] as JsonNode.Str).value)
    }

    @Test
    fun `every supported starting version migrates to the current schema`() {
        for (start in 1 until BackupFormat.CURRENT_DATA_SCHEMA_VERSION) {
            val sections = v1Sections()
            BackupSchemaMigrations.migrate(sections, fromVersion = start)
        }
        // Migrating from the current version is a no-op that returns the same sections.
        val current = v1Sections()
        assertTrue(BackupSchemaMigrations.migrate(current, fromVersion = BackupFormat.CURRENT_DATA_SCHEMA_VERSION) === current)
    }

    @Test
    fun `the migrated v1 sections import through the production mapper`() {
        val sections = v1Sections()
        BackupSchemaMigrations.migrate(sections, fromVersion = 1)
        val payload = ArchivePayload(
            manifest = BackupManifest(
                appVersionName = "9.9.9",
                appVersionCode = 99,
                exportedAt = "2025-10-09T00:00:00.000Z",
                exportedAtEpochMillis = 1760000000000L
            ),
            sections = sections.mapValues { (_, node) -> node.render().toByteArray(Charsets.UTF_8) },
            files = emptyMap()
        )

        val snapshot = BackupMapper.fromPayload(payload)
        val set = snapshot.sets.single()
        assertEquals("legacy-100", set.setUid)
        assertEquals(82.5, set.weight, 0.001)
        assertEquals(2.5, set.addedWeight, 0.001)
        assertEquals(false, set.isWarmup)
        assertEquals(null, set.effortRpe)
        assertEquals("RIR", snapshot.preferences.effortDisplay)
        assertEquals("ironpulse", snapshot.preferences.widgetThemes?.streak)
        assertEquals("", snapshot.exercises.single().supportedFields)
        assertEquals("Probe Press", snapshot.exercises.single().name)
        assertTrue(snapshot.workoutSummaries.isEmpty())
    }
}
