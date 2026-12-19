/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import com.example.data.backup.ArchivePayload
import com.example.data.backup.BackupArchiveReader
import com.example.data.backup.BackupErrorCode
import com.example.data.backup.BackupException
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManifest
import com.example.data.backup.BackupMapper
import com.example.data.backup.BackupSectionEntry
import com.example.data.backup.UserDataBackupManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Current-schema (v7) golden backup fixture (39-003).
 *
 * The hand-written section JSON lives in `src/test/resources/backups/v7-golden/` and is never
 * produced by BackupMapper.toSections, so a symmetric mapper bug (for example swapping weight
 * and addedWeight in both directions, which the self-referential round-trip tests cannot see)
 * fails here: the wire field names and values below are the contract, not the mapper.
 *
 * Never edit these JSON files to make a failure pass; regenerate them deliberately with a
 * reviewed change, exactly as for the v1 golden.
 */
class BackupGoldenFixtureTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun goldenSection(name: String): ByteArray {
        val stream = javaClass.getResourceAsStream("/backups/v7-golden/$name.json")
            ?: error("missing golden section $name")
        return stream.use { it.readBytes() }
    }

    private fun writeGoldenArchive(target: File): File {
        val sections = LinkedHashMap<String, ByteArray>()
        for ((name, _) in BackupFormat.REQUIRED_SECTIONS) {
            sections[name] = goldenSection(name)
        }
        val manifestSections = LinkedHashMap<String, BackupSectionEntry>()
        for ((name, path) in BackupFormat.REQUIRED_SECTIONS) {
            manifestSections[name] = BackupSectionEntry(path, true, 1)
        }
        val manifest = BackupManifest(
            appVersionName = "9.9.9",
            appVersionCode = 99,
            exportedAt = UserDataBackupManager.isoUtc(BackupTestFixtures.EXPORT_EPOCH),
            exportedAtEpochMillis = BackupTestFixtures.EXPORT_EPOCH,
            sections = manifestSections,
            files = emptyList()
        )
        BackupArchiveReader.writeToFile(target, ArchivePayload(manifest, sections, emptyMap()))
        return target
    }

    @Test
    fun `the v7 golden archive imports with the exact field values on the wire`() {
        val file = writeGoldenArchive(temp.newFile("v7-golden.ironpulse"))

        val payload = BackupArchiveReader(file).read()
        assertEquals(BackupFormat.CURRENT_DATA_SCHEMA_VERSION, payload.manifest.dataSchemaVersion)

        // Raw wire anchors, independent of the mapper: field names land where the format puts them.
        val workoutsJson = payload.sections.getValue(BackupFormat.SECTION_WORKOUTS).toString(Charsets.UTF_8)
        assertTrue(workoutsJson.contains("\"weight\":82.5"))
        assertTrue(workoutsJson.contains("\"addedWeight\":2.5"))
        assertTrue(workoutsJson.contains("\"startTime\":1759000000000"))
        assertTrue(workoutsJson.contains("\"endTime\":1759003600000"))
        assertTrue(workoutsJson.indexOf("\"weight\":82.5") < workoutsJson.indexOf("\"addedWeight\":2.5"))

        val restored = BackupMapper.fromPayload(payload)

        assertEquals("Golden Athlete", restored.roomProfile?.name)
        assertEquals(81.25, restored.roomProfile!!.currentWeightKg, 0.001)
        assertEquals("RIR", restored.preferences.effortDisplay)
        assertEquals("ironpulse", restored.preferences.widgetThemes?.streak)
        assertEquals(50L, restored.preferences.activeScheduleId)
        assertEquals(setOf(9001L), restored.editedLibraryExerciseIds)

        val sled = restored.exercises.single { it.id == 1002L }
        assertEquals("Golden Sled Push", sled.name)
        assertEquals("CARDIO", sled.exerciseType)
        assertTrue(sled.isAiGenerated)
        assertEquals("timeSeconds,distanceKm", sled.supportedFields)

        val session = restored.sessions.single()
        assertEquals("Golden Upper A", session.title)
        assertEquals(1759000000000L, session.startTime)
        assertEquals(1759003600000L, session.endTime)
        assertEquals(50L, session.scheduleId)

        val mainSet = restored.sets.single { it.id == 100L }
        assertEquals(82.5, mainSet.weight, 0.001)
        assertEquals(2.5, mainSet.addedWeight, 0.001)
        assertEquals(5, mainSet.reps)
        assertEquals(7, mainSet.holdDurationSeconds)
        assertEquals(1.25, mainSet.distanceKm, 0.001)
        assertEquals(81.25, mainSet.bodyWeightKg, 0.001)
        assertTrue(mainSet.isWarmup)
        assertEquals(90, mainSet.restSecondsOverride)
        assertEquals("golden-set-100", mainSet.setUid)
        assertNull(mainSet.parentSetUid)
        assertEquals("golden-pair", mainSet.supersetGroupId)
        assertEquals(8.5, mainSet.effortRpe!!, 0.001)

        val dropSet = restored.sets.single { it.id == 101L }
        assertEquals(57.5, dropSet.weight, 0.001)
        assertEquals(0.0, dropSet.addedWeight, 0.001)
        assertEquals("golden-set-100", dropSet.parentSetUid)
        assertEquals(1, dropSet.dropIndex)
        assertNull(dropSet.supersetGroupId)
        assertNull(dropSet.effortRpe)

        assertEquals(81.25, restored.bodyWeightLogs.single().weightKg, 0.001)
        assertEquals("Golden question", restored.chatMessages.single().text)
        assertEquals(102.5, restored.geminiSummaries.single().bestOneRm, 0.001)
        assertEquals("Golden Split", restored.routines.single().name)
        assertEquals("Golden Weekly Plan", restored.schedules.single().name)
        assertEquals(2, restored.scheduleSlots.size)
    }

    @Test
    fun `tampering with a golden section value is rejected by its checksum`() {
        val file = writeGoldenArchive(temp.newFile("v7-golden-tamper.ironpulse"))
        val tampered = temp.newFile("v7-golden-tampered.ironpulse")
        val original = file.readBytes()
        // Rewrite the workouts entry with a different weight but the golden checksums.
        ZipInputStream(original.inputStream()).use { input ->
            ZipOutputStream(tampered.outputStream()).use { output ->
                var entry = input.nextEntry
                while (entry != null) {
                    output.putNextEntry(ZipEntry(entry.name))
                    val bytes = input.readBytes()
                    if (entry.name == BackupFormat.REQUIRED_SECTIONS.getValue(BackupFormat.SECTION_WORKOUTS)) {
                        output.write(bytes.toString(Charsets.UTF_8).replace("82.5", "99.9").toByteArray(Charsets.UTF_8))
                    } else {
                        output.write(bytes)
                    }
                    output.closeEntry()
                    entry = input.nextEntry
                }
            }
        }
        try {
            BackupArchiveReader(tampered).read()
            fail("expected a checksum rejection for the tampered golden archive")
        } catch (e: BackupException) {
            assertEquals(BackupErrorCode.CHECKSUM_MISMATCH, e.code)
        }
    }
}