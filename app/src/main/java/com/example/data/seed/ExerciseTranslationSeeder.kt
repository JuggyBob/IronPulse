/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.seed

import android.content.Context
import com.example.data.dao.ExerciseTranslationDao
import com.example.data.model.ExerciseTranslation
import com.squareup.moshi.JsonReader
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Buffer

/**
 * Imports bundled per-locale exercise translations into the additive `exercise_translations` table.
 *
 * This is deliberately independent of [DatasetSeeder]: it needs no hook there, never opens the
 * canonical `exercises` table and never reads or writes `DATASET_VERSION`. Reseeding the English
 * catalog can therefore not erase translated display text, and refreshing a translation can not
 * rewrite a catalog row, a logged-set snapshot or an AI matching key.
 *
 * ## Asset shape
 *
 * One merged file per locale at `assets/exercise-translations/<locale>.json`:
 *
 * ```json
 * {
 *   "schema": "ironpulse.exercise-translations/v1",
 *   "locale": "de",
 *   "translation_version": 1,
 *   "records": [
 *     {
 *       "id": "0001",
 *       "name": "...", "category": "...", "equipment": "...", "target": "...",
 *       "secondaryMuscles": ["...", "..."], "instructions": "...",
 *       "untranslated": []
 *     }
 *   ]
 * }
 * ```
 *
 * `id` is the dataset `sourceId`; the other fields are display-only text. The production pipeline
 * produces one file per locale *per batch* and merges them into the single file above; the reader
 * below intentionally ignores the extra batch metadata (`batch_id`, `source_file`,
 * `source_sha256`, `record_count`) so either shape is accepted while the merge is in flight.
 * Missing, null, blank or explicitly `untranslated` fields stay empty in the row and fall back to
 * English field by field in [com.example.data.model.ExerciseDisplay]. Only a record without a
 * usable `id` is skipped, because it can not be keyed safely.
 */
object ExerciseTranslationSeeder {

    const val SCHEMA = "ironpulse.exercise-translations/v1"
    const val ASSET_DIRECTORY = "exercise-translations"

    /** Passed as `version` to [seedFromStream] to use the file's own `translation_version`. */
    const val USE_FILE_VERSION = -1

    /** Result of one import attempt; callers can log it but do not have to handle a failure. */
    sealed interface ImportResult {
        data class Imported(
            val locale: String,
            val version: Int,
            val imported: Int,
            val skipped: Int
        ) : ImportResult

        /**
         * No rows were written because the requested version is already stored.
         *
         * [version] reports the version already held by [TranslationVersionStore], which can be
         * higher than the incoming file's version.
         */
        data class Skipped(val locale: String, val version: Int) : ImportResult

        /** No asset ships for this locale yet — English fallback remains in effect. */
        data class Missing(val locale: String, val path: String) : ImportResult

        /** Bad schema, wrong locale or malformed JSON; no row was written. */
        data class Invalid(val locale: String, val reason: String) : ImportResult
    }

    /**
     * The smallest possible version gate: one integer per locale, kept in its own preference file.
     *
     * It must not share a file with the language selector or the dataset seeder: a translation
     * refresh changes neither the chosen language nor the English catalog version.
     */
    interface TranslationVersionStore {
        fun versionFor(locale: String): Int
        fun record(locale: String, version: Int)
    }

    class SharedPreferencesTranslationVersionStore(context: Context) : TranslationVersionStore {
        private val prefs = context.applicationContext.getSharedPreferences(
            "ironpulse_exercise_translations",
            Context.MODE_PRIVATE
        )

        override fun versionFor(locale: String): Int =
            prefs.getInt("translation_version.$locale", 0)

        override fun record(locale: String, version: Int) {
            // 13-010: commit so the gate survives process death between import and flush.
            prefs.edit().putInt("translation_version.$locale", version).commit()
        }
    }

    /** Asset location for a locale qualifier such as `de` or `zh-CN`. */
    fun assetPath(locale: String): String = "$ASSET_DIRECTORY/$locale.json"

    /**
     * Opens the bundled locale asset and imports it once, gated by the persisted translation
     * version. A missing file is a normal state during translation production, not an error.
     */
    suspend fun seed(context: Context, dao: ExerciseTranslationDao, locale: String): ImportResult =
        withContext(Dispatchers.IO) {
            val normalized = locale.trim()
            if (normalized.isEmpty()) {
                return@withContext ImportResult.Invalid(locale, "Empty locale")
            }
            val path = assetPath(normalized)
            val stream = try {
                context.assets.open(path)
            } catch (e: IOException) {
                return@withContext ImportResult.Missing(normalized, path)
            }
            stream.use {
                seedFromStream(
                    locale = normalized,
                    inputStream = it,
                    dao = dao,
                    version = USE_FILE_VERSION,
                    store = SharedPreferencesTranslationVersionStore(context)
                )
            }
        }

    /**
     * Testable import path: no shipped asset and no Android asset manager are needed.
     *
     * [version] is stamped on every imported row and compared against [store] when one is given.
     * The optional [store] is what makes the version gate testable with a plain in-memory fake;
     * [seed] always supplies the SharedPreferences store. Passing [USE_FILE_VERSION] reads the
     * version from the JSON header instead.
     *
     * The import replaces only the requested locale: rows for that locale are removed and the
     * parsed records are upserted in their place. Other locales and the canonical table are never
     * touched. Between the delete and the upsert a crash can at worst leave this one locale empty,
     * which degrades to English rather than showing another language's text.
     */
    suspend fun seedFromStream(
        locale: String,
        inputStream: InputStream,
        dao: ExerciseTranslationDao,
        version: Int,
        store: TranslationVersionStore? = null
    ): ImportResult = withContext(Dispatchers.IO) {
        val normalized = locale.trim()
        if (normalized.isEmpty()) {
            return@withContext ImportResult.Invalid(locale, "Empty locale")
        }
        if (version != USE_FILE_VERSION && store != null &&
            store.versionFor(normalized) >= version
        ) {
            return@withContext ImportResult.Skipped(normalized, store.versionFor(normalized))
        }

        val parsed = try {
            parse(normalized, inputStream)
        } catch (e: Exception) {
            return@withContext ImportResult.Invalid(
                normalized,
                e.message?.takeIf { it.isNotBlank() } ?: "Malformed translation file"
            )
        }

        val effectiveVersion = if (version == USE_FILE_VERSION) parsed.version else version
        if (effectiveVersion <= 0) {
            return@withContext ImportResult.Invalid(normalized, "Missing translation_version")
        }
        if (store != null && store.versionFor(normalized) >= effectiveVersion) {
            return@withContext ImportResult.Skipped(normalized, store.versionFor(normalized))
        }

        // 13-009: never wipe a locale for a file with no usable records (or one that
        // lost most of its declared records): refuse without deleting or stamping.
        if (parsed.records.isEmpty()) {
            return@withContext ImportResult.Invalid(
                normalized,
                "Translation file contains no usable records; refusing to replace the locale"
            )
        }
        if (parsed.recordCount > 0 && parsed.records.size * 2 < parsed.recordCount) {
            return@withContext ImportResult.Invalid(
                normalized,
                "Translation file truncated: " + parsed.records.size +
                    " usable of " + parsed.recordCount + " declared records"
            )
        }

        // 13-010: serialize imports and re-check the gate inside the lock, so a stale
        // concurrent import cannot delete fresh rows or downgrade the recorded version.
        importMutex.withLock {
            if (store != null && store.versionFor(normalized) >= effectiveVersion) {
                return@withLock ImportResult.Skipped(normalized, store.versionFor(normalized))
            }
            dao.replaceTranslationsForLocale(normalized, parsed.records)
            store?.record(normalized, effectiveVersion)
            ImportResult.Imported(normalized, effectiveVersion, parsed.records.size, parsed.skipped)
        }
    }

    private val importMutex = Mutex()

    private data class ParsedFile(
        val version: Int,
        val records: List<ExerciseTranslation>,
        val skipped: Int,
        val recordCount: Int = 0
    )

    /** A record with no version stamp yet: JSON key order is not significant. */
    private data class RawRecord(
        val id: String,
        val name: String,
        val category: String,
        val equipment: String,
        val target: String,
        val secondaryMuscles: String,
        val instructions: String
    )

    /**
     * Moshi's streaming reader is used on purpose: `org.json` is a stub in JVM unit tests, while
     * this reader works identically on the device and under Robolectric.
     */
    private fun parse(locale: String, inputStream: InputStream): ParsedFile {
        val raw = inputStream.use { it.readBytes() }
        val rawRecords = ArrayList<RawRecord>()
        var version = 0
        var fileLocale: String? = null
        var skipped = 0
        var recordCount = 0

        JsonReader.of(Buffer().write(raw)).use { reader ->
            if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
                throw IllegalArgumentException("Translation file is not a JSON object")
            }
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "schema" -> {
                        if (reader.nextNullableString() != SCHEMA) {
                            throw IllegalArgumentException("Unsupported translation schema")
                        }
                    }

                    "locale" -> fileLocale = reader.nextNullableString()
                    "translation_version" -> version = reader.nextInt()
                    "records" -> {
                        if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
                            throw IllegalArgumentException("records must be a JSON array")
                        }
                        reader.beginArray()
                        while (reader.hasNext()) {
                            val record = readRecord(reader)
                            if (record == null) skipped++ else rawRecords += record
                        }
                        reader.endArray()
                    }

                    // 13-009: the declared count is the truncation tripwire for the import.
                    "record_count" -> recordCount = reader.nextInt()
                    // Merge-time metadata: meaningful to the pipeline, irrelevant at runtime.
                    "batch_id", "source_file", "source_sha256" -> reader.skipValue()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            if (reader.peek() != JsonReader.Token.END_DOCUMENT) {
                throw IllegalArgumentException("Trailing data after translation file")
            }
        }

        if (!fileLocale.isNullOrBlank() && !fileLocale.equals(locale, ignoreCase = true)) {
            throw IllegalArgumentException("Translation file locale $fileLocale does not match $locale")
        }
        val records = rawRecords.map {
            ExerciseTranslation(
                sourceId = it.id,
                locale = locale,
                name = it.name,
                category = it.category,
                equipment = it.equipment,
                target = it.target,
                secondaryMuscles = it.secondaryMuscles,
                instructions = it.instructions,
                translationVersion = version
            )
        }
        return ParsedFile(version, records, skipped, recordCount)
    }

    private fun readRecord(reader: JsonReader): RawRecord? {
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
            reader.skipValue()
            return null
        }

        var id: String? = null
        var name: String? = null
        var category: String? = null
        var equipment: String? = null
        var target: String? = null
        var instructions: String? = null
        var secondary: List<String>? = null
        var untranslated = emptySet<String>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextNullableString()?.trim()
                "name" -> name = reader.nextNullableString()
                "category" -> category = reader.nextNullableString()
                "equipment" -> equipment = reader.nextNullableString()
                "target" -> target = reader.nextNullableString()
                "instructions" -> instructions = reader.nextNullableString()
                "secondaryMuscles" -> secondary = readStringArray(reader)
                "untranslated" -> untranslated = readStringArray(reader)?.toSet().orEmpty()
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        // Without a dataset id there is no safe key: writing it would invent a translation row
        // that can never join an exercise.
        if (id.isNullOrBlank()) return null

        fun translated(raw: String?, field: String): String =
            if (field in untranslated) "" else raw?.trim().orEmpty()

        val muscles = secondary
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        return RawRecord(
            id = id,
            name = translated(name, "name"),
            category = translated(category, "category"),
            equipment = translated(equipment, "equipment"),
            target = translated(target, "target"),
            secondaryMuscles = if ("secondaryMuscles" in untranslated || muscles.isEmpty()) {
                "[]"
            } else {
                muscles.toJsonArray()
            },
            instructions = translated(instructions, "instructions")
        )
    }

    private fun readStringArray(reader: JsonReader): List<String>? {
        when (reader.peek()) {
            JsonReader.Token.BEGIN_ARRAY -> {
                val values = ArrayList<String>()
                reader.beginArray()
                while (reader.hasNext()) {
                    reader.nextNullableString()?.let { values += it }
                }
                reader.endArray()
                return values
            }

            JsonReader.Token.NULL -> {
                reader.nextNull<Any>()
                return null
            }

            else -> {
                reader.skipValue()
                return null
            }
        }
    }

    /** Moshi has no nullable-string convenience on JsonReader; null is a valid translation value. */
    private fun JsonReader.nextNullableString(): String? =
        if (peek() == JsonReader.Token.NULL) {
            nextNull<Any>()
            null
        } else {
            nextString()
        }

    /** Same JSON array shape as `Exercise.secondaryMuscles`, without `org.json`. */
    private fun List<String>.toJsonArray(): String = buildString {
        append('[')
        // Qualified: buildString's receiver is a CharSequence, whose own forEachIndexed would
        // otherwise iterate this builder's characters instead of the muscle names.
        this@toJsonArray.forEachIndexed { index, value ->
            if (index > 0) append(',')
            appendJsonString(value)
        }
        append(']')
    }

    private fun StringBuilder.appendJsonString(value: String) {
        append('"')
        for (char in value) {
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (char < ' ') {
                    append("\\u")
                    append(char.code.toString(16).padStart(4, '0'))
                } else {
                    append(char)
                }
            }
        }
        append('"')
    }
}
