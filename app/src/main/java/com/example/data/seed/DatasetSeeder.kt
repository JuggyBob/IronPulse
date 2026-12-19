package com.example.data.seed

import android.content.Context
import android.util.Log
import com.example.data.dao.DatasetExerciseUpdate
import com.example.data.dao.ExerciseDao
import com.example.data.model.Exercise
import com.example.data.model.ExerciseField
import com.example.data.model.ExerciseFieldCatalog
import com.example.data.model.ExerciseSchema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * One record of the bundled `exercises.json` asset, which is a trimmed export of the
 * hasaneyldrm/exercises-dataset (English instructions only, IronPulse category names).
 */
data class DatasetExercise(
    val id: String,
    val name: String,
    val category: String,
    val bodyPart: String,
    val equipment: String,
    val target: String,
    val secondaryMuscles: List<String>,
    val instructions: String,
    val gifUrl: String,
    val exerciseType: String,
    val supportedFields: String
) {
    fun toExercise(): Exercise = Exercise(
        name = name,
        category = category,
        bodyPart = bodyPart,
        target = target,
        secondaryMuscles = secondaryMuscles.toJsonArray(),
        exerciseType = exerciseType,
        instructions = instructions,
        equipment = equipment,
        mediaPath = gifUrl,
        sourceId = id,
        supportedFields = supportedFields
    )

    fun toUpdate(rowId: Long) = DatasetExerciseUpdate(
        id = rowId,
        name = name,
        category = category,
        bodyPart = bodyPart,
        target = target,
        secondaryMuscles = secondaryMuscles.toJsonArray(),
        exerciseType = exerciseType,
        instructions = instructions,
        equipment = equipment,
        mediaPath = gifUrl,
        sourceId = id,
        supportedFields = supportedFields
    )
}

fun List<String>.toJsonArray(): String {
    val arr = JSONArray()
    forEach { arr.put(it) }
    return arr.toString()
}

/**
 * Reads the bundled dataset asset and upserts it into the `exercises` table.
 *
 * The upsert is deliberately conservative:
 * - An existing non custom exercise with the same name (or dataset id) is updated in place,
 *   so its row id never changes and logged sets keep pointing at it.
 * - A custom exercise (created by the user or the AI) is never touched, even when the dataset
 *   contains an exercise with the same name.
 * - Dataset exercises whose name is taken by a custom exercise are skipped, so the user's
 *   version always wins and no duplicate name is ever created.
 *
 * The whole reseed is applied in a single transaction, so the exercise list never renders a
 * partially seeded catalog.
 */
object DatasetSeeder {

    /**
     * Bump to force a reseed when the bundled asset changes.
     *
     * Version 3 added the CARDIO type: the previous build logged running and the machine based
     * movements as barbell work, so every installed app has rows with the wrong type that only a
     * refresh can correct.
     *
     * Version 4 canonicalises body parts and target muscles. The asset's lower case `"pectorals"`
     * and its `"abs"` / `"delts"` / `"quads"` synonyms did not match the Title Case vocabulary the
     * editor offers, which is why the exercise page showed a lower case first muscle that the
     * dropdown could not reproduce. The rows already on disk need the same correction, so the
     * reseed has to run once more.
     */
    const val DATASET_VERSION = 5

    private const val PREFS = "ironpulse_dataset"
    private const val KEY_VERSION = "dataset_version"
    private const val TAG = "DatasetSeeder"

    /** Reseeds only when the bundled asset version changed. */
    suspend fun seed(context: Context, dao: ExerciseDao) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_VERSION, 0) >= DATASET_VERSION) return@withContext
        // 13-006: stamp the version only when the whole plan applied; a dropped row must
        // be retried on the next launch instead of being frozen until the next bump.
        if (apply(context, dao)) {
            prefs.edit().putInt(KEY_VERSION, DATASET_VERSION).commit()
        }
    }

    /** Reseeds unconditionally, used when the database is created from scratch. */
    suspend fun seedFresh(context: Context, dao: ExerciseDao) = withContext(Dispatchers.IO) {
        if (apply(context, dao)) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_VERSION, DATASET_VERSION)
                .commit()
        }
    }

    /**
     * Lowercased names of every exercise the dataset ships, used to tell the shipped library apart
     * from rows an older AI parse registered. Cached because the asset is nearly a megabyte.
     */
    suspend fun libraryNames(context: Context): Set<String> = withContext(Dispatchers.IO) {
        cachedNames ?: synchronized(DatasetSeeder) {
            cachedNames ?: parseAsset(context)
                .mapTo(HashSet()) { normalizeName(it.name) }
                .also { cachedNames = it }
        }
    }

    @Volatile
    private var cachedNames: Set<String>? = null

    // 13-006: one reseed at a time; overlapping seed/seedFresh calls must not plan
    // against snapshots that interleave with each other's writes.
    private val seedMutex = Mutex()

    private suspend fun apply(context: Context, dao: ExerciseDao): Boolean = seedMutex.withLock {
        val records = try {
            parseAsset(context)
        } catch (e: Exception) {
            // 13-007: a wholly malformed asset must not crash the caller or stamp the version.
            Log.w(TAG, "dataset asset could not be parsed; seed skipped", e)
            return@withLock false
        }
        if (records.isEmpty()) return@withLock false
        val existing = dao.getAllExercisesList()
        val byName = HashMap<String, Exercise>(existing.size)
        val bySourceId = HashMap<String, Exercise>(existing.size)
        for (row in existing) {
            byName.putIfAbsent(normalizeName(row.name), row)
            if (row.sourceId.isNotEmpty()) bySourceId.putIfAbsent(row.sourceId, row)
        }

        val inserts = ArrayList<Exercise>(records.size)
        val updates = ArrayList<DatasetExerciseUpdate>()
        // Names claimed by an earlier record in this same run. The dataset plus the IronPulse
        // additions can collide once normalised ("Weighted Pull-Up" vs "Weighted Pull-up"), and a
        // collision must drop the later record rather than queue an update against a row id that
        // does not exist yet.
        val claimedNames = HashSet<String>(records.size * 2)
        // 13-004(c): two records sharing a sourceId under different names must not queue
        // two updates for one row; claim sourceIds and matched row ids as well as names.
        val claimedSourceIds = HashSet<String>(records.size)
        val claimedRowIds = HashSet<Long>(records.size)
        // Rows the athlete edited by hand. See LibraryEditTracker: a library row is not frozen, so the
        // reseed must not quietly overwrite work they did to repair a wrong exercise. Only a deliberate
        // revert clears this set.
        val athleteEdited = LibraryEditTracker.editedIds(context)

        for (rec in records) {
            val key = normalizeName(rec.name)
            if (!claimedNames.add(key)) continue
            if (!claimedSourceIds.add(rec.id)) continue

            // 13-004: sourceId is the stable dataset identity, so it wins over the name.
            // The name is only a fallback for legacy rows that carry no sourceId yet.
            val sourceMatch = bySourceId[rec.id]
            val nameMatch = byName[key]
            if (sourceMatch != null && nameMatch != null && sourceMatch.id != nameMatch.id) {
                // The holders disagree (e.g. the library row was renamed, freeing its name
                // for another row): updating either would rewrite the other's sourceId or
                // collide on the unique name, so skip this record rather than corrupt a row.
                claimedRowIds += sourceMatch.id
                claimedRowIds += nameMatch.id
                continue
            }
            if (sourceMatch == null && nameMatch == null) {
                inserts += rec.toExercise()
                continue
            }
            val match = sourceMatch ?: nameMatch!!
            if (!claimedRowIds.add(match.id)) continue
            when {
                // The user owns this row (or the AI registered it): never overwrite it, and let
                // the custom exercise keep the name so the catalog cannot end up with two of them.
                // 13-005: AI rows are protected even when isCustom was never set on them.
                match.isCustom || match.isAiGenerated -> Unit
                // Edited by hand: leave it exactly as the athlete saved it.
                athleteEdited.contains(match.id) -> Unit
                else -> updates += rec.toUpdate(match.id)
            }
        }

        // 13-006: re-read immediately before applying and drop anything that changed
        // since the planning snapshot (edited, became custom/AI, deleted, or a name /
        // sourceId collision appeared). Dropped work marks the run incomplete so the
        // caller does not stamp the version and the next launch re-plans cleanly.
        val freshById = dao.getAllExercisesList().associateBy { it.id }
        val freshEdited = LibraryEditTracker.editedIds(context)
        var complete = true
        val validUpdates = updates.filter { update ->
            val row = freshById[update.id]
            val nameTaken = freshById.values.any {
                it.id != update.id && normalizeName(it.name) == normalizeName(update.name)
            }
            val ok = row != null && !row.isCustom && !row.isAiGenerated &&
                !freshEdited.contains(row.id) && !nameTaken
            if (!ok) complete = false
            ok
        }
        val validInserts = inserts.filter { insert ->
            val ok = freshById.values.none {
                normalizeName(it.name) == normalizeName(insert.name) ||
                    (insert.sourceId.isNotEmpty() && it.sourceId == insert.sourceId)
            }
            if (!ok) complete = false
            ok
        }

        // A reseed that restores a dataset name must carry logged history and routine items to
        // the restored name, exactly like a manual rename (07-003): history is name-keyed in
        // places, so restoring the row alone would split it from its sets.
        for (update in validUpdates) {
            val existingRow = freshById[update.id] ?: continue
            if (existingRow.name != update.name && normalizeName(existingRow.name) != normalizeName(update.name)) {
                dao.renameHistoryAfterExerciseRename(existingRow.name, update.name, update.id)
            }
        }

        dao.applyDatasetPlan(validInserts, validUpdates)
        complete
    }

    /** Case and spacing insensitive name key, matching the unique name index in spirit. */
    private fun normalizeName(name: String): String = name.trim().lowercase()

    private fun parseAsset(context: Context): List<DatasetExercise> {
        val raw = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        // 13-007: isolate malformed records. One bad row (null/non-string element, missing
        // id/name/category) is skipped and logged instead of aborting the whole seed.
        val parsed = ArrayList<DatasetExercise>(arr.length())
        for (i in 0 until arr.length()) {
            val record = try {
                parseRecord(arr.opt(i))
            } catch (e: Exception) {
                Log.w(TAG, "skipping malformed dataset record at index " + i + ": " + e.message)
                null
            }
            if (record != null) parsed += record
        }
        return parsed
    }

    private fun parseRecord(value: Any?): DatasetExercise? {
        val o = value as? JSONObject ?: return null
        val id = o.optString("id").trim()
        val name = o.optString("name").trim()
        val category = o.optString("category")
        if (id.isBlank() || name.isBlank() || category.isBlank()) return null
        val secondary = o.optJSONArray("secondaryMuscles") ?: JSONArray()
        val exerciseType = o.optString("exerciseType", "STANDARD_WEIGHT")
        val rawFields = o.optJSONArray("fields")
        // 13-007: unknown ids are dropped, then the list is validated (mutually exclusive
        // combos and empty lists fall back to the type defaults instead of being stored).
        val fields = if (rawFields == null) {
            ExerciseFieldCatalog.defaultsForType(exerciseType)
        } else {
            (0 until rawFields.length()).mapNotNull { index ->
                ExerciseField.fromId(rawFields.optString(index, ""))
            }
        }
        val safeFields = ExerciseFieldCatalog.safeExplicit(fields, exerciseType)
        return DatasetExercise(
            id = id,
            name = name,
            category = category,
            // The asset speaks the dataset's lower case keys. Fold them into the one display
            // vocabulary here, so every row written to the library is a value the editor's
            // dropdown can show and the detail page can label properly.
            bodyPart = ExerciseSchema.canonicalBodyPart(o.optString("bodyPart", "")),
            equipment = o.optString("equipment", "Bodyweight"),
            target = ExerciseSchema.canonicalTarget(o.optString("target", "")),
            secondaryMuscles = (0 until secondary.length())
                .mapNotNull { secondary.optString(it).trim().takeIf { muscle -> muscle.isNotEmpty() } }
                .map { ExerciseSchema.canonicalTarget(it) },
            instructions = o.optString("instructions", ""),
            gifUrl = o.optString("gifUrl", ""),
            exerciseType = exerciseType,
            supportedFields = ExerciseFieldCatalog.serialize(safeFields)
        )
    }
}
