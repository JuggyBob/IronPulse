package com.example.data.export

import com.example.R
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import coil.request.ImageRequest
import com.example.data.DisplayText
import com.example.data.db.AppDatabase
import com.example.data.locale.AppLanguage
import com.example.data.model.EffortDisplay
import com.example.data.model.EffortScale
import com.example.data.model.Exercise
import com.example.data.model.ExerciseDisplay
import com.example.data.model.ExerciseInstructions
import com.example.data.model.ExerciseMedia
import com.example.data.model.LoggedSet
import com.example.data.model.PlanGoals
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.RoutineParser
import com.example.data.model.SupersetRules
import com.example.data.model.WeightConversion
import com.example.data.model.WeightUnit
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitnessRepository
import com.example.data.repository.PlanRepository
import com.example.util.IronPulseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ExportState {
    data object Idle : ExportState
    data class Choosing(val target: ExportTarget) : ExportState
    data class Building(val target: ExportTarget, val format: ExportFormat) : ExportState
    data class Ready(
        val target: ExportTarget,
        val format: ExportFormat,
        val document: ExportDocument,
        val bytes: ByteArray,
        val pdfPages: List<Bitmap> = emptyList(),
        val pdfFile: File? = null,
        val suggestedName: String
    ) : ExportState
    data class Error(val message: String) : ExportState
}

/**
 * Display-only text for one export, resolved once for the whole document build.
 *
 * The map is keyed by the canonical exercise name because routine JSON and workout history store
 * names, not ids. Both the catalog and the translation rows are read only; nothing is written back
 * to the database and any name without a catalog row keeps its original snapshot text.
 */
private class ExportLocalization(
    val displayLocale: Locale,
    val exercises: List<Exercise>,
    private val displays: Map<String, ExerciseDisplay>
) {
    /** Catalog lookup for name-only callers; tolerant of case and edge-spacing differences. */
    private val byName: Map<String, Exercise> =
        exercises.associateBy { it.name.trim().lowercase(Locale.US) }

    /** Localized name for a catalog row already resolved by id or name. */
    fun exerciseName(exercise: Exercise): String =
        displays[exercise.name]?.name?.takeIf { it.isNotBlank() } ?: exercise.name

    /**
     * Localized name for a stored snapshot. Resolves the catalog row case-insensitively first,
     * then the exact canonical map, and finally keeps the original snapshot string.
     */
    fun exerciseName(canonical: String): String =
        byName[canonical.trim().lowercase(Locale.US)]?.let { exerciseName(it) }
            ?: displays[canonical]?.name?.takeIf { it.isNotBlank() }
            ?: canonical

    /** Localized coaching steps; the legacy description is used only when the text is blank. */
    fun instructions(exercise: Exercise): List<String> {
        val text = displays[exercise.name]?.instructions?.takeIf { it.isNotBlank() }
            ?: exercise.instructions
        return ExerciseInstructions.steps(text.ifBlank { exercise.description })
    }

    /** Human-readable date in the app's selected language. */
    fun date(millis: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, displayLocale)
            .format(Date(millis))

    companion object {
        suspend fun resolve(context: Context, repository: FitnessRepository): ExportLocalization {
            val tag = AppLanguage.fromTag(
                runCatching { UserPreferencesRepository(context).languageTagFlow.first() }
                    .getOrDefault(AppLanguage.DEFAULT_TAG)
            ).tag.ifBlank { AppLanguage.DEFAULT_TAG }
            val translations = AppDatabase.getInstance(context)
                .exerciseTranslationDao()
                .observeTranslations(tag)
                .first()
                .associateBy { it.sourceId }
            val exercises = repository.getAllExercisesOnce()
            val displays = exercises.associate { exercise ->
                exercise.name to ExerciseDisplay.from(exercise, translations[exercise.sourceId], tag)
            }
            return ExportLocalization(AppLanguage.fromTag(tag).displayLocale, exercises, displays)
        }
    }
}

/**
 * Builds one immutable document and projects it into the selected format. The preview and the
 * saved file always come from this same object.
 */
class ExportController(
    private val context: Context,
    private val repository: FitnessRepository,
    private val planRepository: PlanRepository,
    private val scope: CoroutineScope,
    private val weightUnitProvider: () -> WeightUnit,
    private val effortDisplayProvider: () -> EffortDisplay
) {
    private val strings: DisplayText = DisplayText.from(context)
    private val _state = MutableStateFlow<ExportState>(ExportState.Idle)
    val state: StateFlow<ExportState> = _state.asStateFlow()
    private var buildJob: kotlinx.coroutines.Job? = null
    private var pdfTemp: File? = null

    fun open(target: ExportTarget) {
        buildJob?.cancel()
        buildJob = null
        cleanupTemp()
        _state.value = ExportState.Choosing(target)
    }

    fun close() {
        buildJob?.cancel()
        buildJob = null
        cleanupTemp()
        _state.value = ExportState.Idle
    }

    fun build(target: ExportTarget, format: ExportFormat) {
        buildJob?.cancel()
        cleanupTemp()
        _state.value = ExportState.Building(target, format)
        buildJob = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // One snapshot per export: prefs, catalog and translations are each read once,
                    // then every builder formats text from the same in-memory map.
                    val localization = ExportLocalization.resolve(context, repository)
                    val document = when (target) {
                        is ExportTarget.Routine -> routineDocument(target.id, localization)
                        is ExportTarget.Schedule -> scheduleDocument(target.id, localization)
                        is ExportTarget.Workout -> workoutDocument(target.id, localization)
                        is ExportTarget.ExerciseHistory -> exerciseHistoryDocument(target.exerciseName, localization)
                    }
                    currentCoroutineContext().ensureActive()
                    val suggested = suggestedName(target, format)
                    when (format) {
                        ExportFormat.CSV -> {
                            val bytes = CsvWriter.write(document).toByteArray(Charsets.UTF_8)
                            _state.value = ExportState.Ready(target, format, document, bytes, suggestedName = suggested)
                        }
                        ExportFormat.XLSX -> {
                            val bytes = java.io.ByteArrayOutputStream().use { out ->
                                XlsxWriter.write(document, out, strings)
                                out.toByteArray()
                            }
                            _state.value = ExportState.Ready(target, format, document, bytes, suggestedName = suggested)
                        }
                        ExportFormat.PDF -> {
                            val bytes = java.io.ByteArrayOutputStream().use { out ->
                                PdfWriter.write(document, out, strings)
                                out.toByteArray()
                            }
                            val temp = File(context.cacheDir, "ironpulse-export-${System.currentTimeMillis()}.pdf")
                            FileOutputStream(temp).use { it.write(bytes) }
                            pdfTemp = temp
                            currentCoroutineContext().ensureActive()
                            _state.value = ExportState.Ready(
                                target = target,
                                format = format,
                                document = document,
                                bytes = bytes,
                                pdfPages = renderPdf(temp),
                                pdfFile = temp,
                                suggestedName = suggested
                            )
                        }
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = ExportState.Error(error.message ?: strings(R.string.export_data_error_prepare_failed))
            }
        }
    }

    fun save(uri: Uri) {
        val ready = _state.value as? ExportState.Ready ?: return
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                        out.write(ready.bytes)
                        out.flush()
                    } ?: error(strings(R.string.export_data_error_provider_open_failed))
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = ExportState.Error(error.message ?: strings(R.string.export_data_error_save_failed))
            }
        }
    }

    private suspend fun routineDocument(
        id: Long,
        localization: ExportLocalization
    ): ExportDocument {
        val routine = planRepository.getRoutine(id) ?: error(strings(R.string.export_data_error_routine_missing))
        val exercises = localization.exercises
        val items = RoutineParser.parseSingleWorkout(routine.exercisesJson, exercises)
        val byId = exercises.associateBy { it.id }
        val byName = exercises.associateBy { it.name.trim().lowercase(Locale.US) }
        // Routine items can carry a snapshot name that differs slightly from the catalog name.
        // Prefer the row already resolved by id/name so its translation is used.
        fun displayName(item: RoutineExerciseItem): String {
            val resolved = byId[item.exerciseId] ?: byName[item.exerciseName.trim().lowercase(Locale.US)]
            return resolved?.let { localization.exerciseName(it) }
                ?: localization.exerciseName(item.exerciseName)
        }
        val unit = weightUnitProvider()
        val effortDisplay = effortDisplayProvider()
        val partner = supersetPartners(items)
        val rows = items.map { item ->
            val exercise = byId[item.exerciseId] ?: byName[item.exerciseName.trim().lowercase(Locale.US)]
            listOf(
                displayName(item),
                item.targetSets.toString(),
                targetReps(item),
                targetLoad(item, unit),
                item.restSeconds.takeIf { it > 0 }?.let { strings(R.string.export_data_seconds_suffix, it) }.orEmpty(),
                targetEffort(item, effortDisplay, exercise),
                partner[item.supersetGroupId]
                    ?.firstOrNull { it.exerciseName != item.exerciseName }
                    ?.let { displayName(it) }
                    .orEmpty()
            )
        }
        val table = ExportTable(
            name = strings(R.string.export_data_table_routine),
            columns = listOf(strings(R.string.export_data_col_exercise), strings(R.string.export_data_col_sets), strings(R.string.export_data_col_reps), strings(R.string.export_data_col_load), strings(R.string.export_data_col_rest), strings(R.string.export_data_col_target_effort), strings(R.string.export_data_col_superset)),
            rows = rows
        )
        val supersetGroups = items
            .filter { !it.supersetGroupId.isNullOrBlank() }
            .groupBy { it.supersetGroupId!! }
        val blocks = items.map { item ->
            val exercise = byId[item.exerciseId]
                ?: byName[item.exerciseName.trim().lowercase(Locale.US)]
            val instructions = exercise?.let(localization::instructions).orEmpty()
            val group = item.supersetGroupId?.let { supersetGroups[it].orEmpty() }.orEmpty()
            val position = group.indexOfFirst {
                it.exerciseId == item.exerciseId && it.exerciseName == item.exerciseName
            }
            val supersetLabel = if (group.size == 2 && position >= 0) {
                val label = if (position == 0) "A1" else "A2"
                val partnerName = group.firstOrNull {
                    !(it.exerciseId == item.exerciseId && it.exerciseName == item.exerciseName)
                }?.let { displayName(it) }
                strings(R.string.export_data_superset_label, label) + (partnerName?.let { strings(R.string.export_data_superset_paired, it) } ?: "")
            } else {
                null
            }
            ExportExerciseBlock(
                name = displayName(item),
                image = exercise?.let { loadImage(it) },
                instructions = instructions,
                sets = routineSetBullets(item, unit, effortDisplay, exercise),
                supersetLabel = supersetLabel,
                supersetGroupId = item.supersetGroupId?.takeIf { it.isNotBlank() }
            )
        }
        val goal = localizedGoal(routine.goal)
        val sections = mutableListOf<ExportSection>()
        sections.add(ExportSection.Paragraph(strings(R.string.export_data_goal, goal)))
        if (routine.description.isNotBlank()) sections.add(ExportSection.Paragraph(routine.description))
        sections.add(ExportSection.Heading(strings(R.string.export_data_heading_exercises)))
        if (blocks.isNotEmpty()) sections.add(ExportSection.ExerciseBlocks(blocks))
        return ExportDocument(
            title = routine.name,
            subtitle = strings(R.string.export_data_subtitle_saved_routine, goal),
            sections = sections,
            tables = listOf(table)
        )
    }

    private suspend fun scheduleDocument(
        id: Long,
        localization: ExportLocalization
    ): ExportDocument {
        val schedule = planRepository.getSchedule(id) ?: error(strings(R.string.export_data_error_schedule_missing))
        val slots = planRepository.getDaysOnce(id).associateBy { it.weekday }
        val routines = planRepository.getAllRoutinesOnce().associateBy { it.id }
        val exercises = localization.exercises
        val byId = exercises.associateBy { it.id }
        val byName = exercises.associateBy { it.name.trim().lowercase(Locale.US) }
        // As with routines, prefer the catalog row already resolved by id/name over the snapshot.
        fun displayName(item: RoutineExerciseItem): String {
            val resolved = byId[item.exerciseId] ?: byName[item.exerciseName.trim().lowercase(Locale.US)]
            return resolved?.let { localization.exerciseName(it) }
                ?: localization.exerciseName(item.exerciseName)
        }
        val unit = weightUnitProvider()
        val display = effortDisplayProvider()
        val rows = mutableListOf<List<String?>>()
        val goal = localizedGoal(schedule.goal)
        val sections = mutableListOf<ExportSection>()
        sections.add(ExportSection.Paragraph(strings(R.string.export_data_goal, goal)))
        if (schedule.description.isNotBlank()) sections.add(ExportSection.Paragraph(schedule.description))
        for (weekday in 1..7) {
            val slot = slots[weekday]
            val routine = slot?.routineId?.let { routines[it] }
            val day = weekdayName(weekday)
            sections.add(ExportSection.Heading(day))
            if (routine == null) {
                sections.add(ExportSection.Paragraph(strings(R.string.export_data_rest_day)))
                rows.add(listOf(day, strings(R.string.export_data_rest_day), "", "", "", "", "", "", ""))
                continue
            }
            sections.add(ExportSection.Paragraph(routine.name))
            val items = RoutineParser.parseSingleWorkout(routine.exercisesJson, exercises)
            val partner = supersetPartners(items)
            items.forEach { item ->
                val exercise = byId[item.exerciseId] ?: byName[item.exerciseName.trim().lowercase(Locale.US)]
                rows.add(
                    listOf(
                        day,
                        routine.name,
                        displayName(item),
                        item.targetSets.toString(),
                        targetReps(item),
                        targetLoad(item, unit),
                        item.restSeconds.takeIf { it > 0 }?.let { strings(R.string.export_data_seconds_suffix, it) }.orEmpty(),
                        targetEffort(item, display, exercise),
                        partner[item.supersetGroupId]
                            ?.firstOrNull { it.exerciseName != item.exerciseName }
                            ?.let { displayName(it) }
                            .orEmpty()
                    )
                )
            }
            sections.add(ExportSection.Bullets(items.map { displayName(it) }))
        }
        val table = ExportTable(
            name = strings(R.string.export_data_table_schedule),
            columns = listOf(strings(R.string.export_data_col_day), strings(R.string.export_data_col_routine), strings(R.string.export_data_col_exercise), strings(R.string.export_data_col_sets), strings(R.string.export_data_col_reps), strings(R.string.export_data_col_load), strings(R.string.export_data_col_rest), strings(R.string.export_data_col_target_effort), strings(R.string.export_data_col_superset)),
            rows = rows
        )
        sections.add(ExportSection.TableSection(table))
        return ExportDocument(
            title = schedule.name,
            subtitle = strings(R.string.export_data_subtitle_weekly_schedule, goal),
            sections = sections,
            tables = listOf(table)
        )
    }

    private suspend fun workoutDocument(
        id: Long,
        localization: ExportLocalization
    ): ExportDocument {
        val session = repository.getSessionWithSetsOnce(id) ?: error(strings(R.string.export_data_error_workout_missing))
        val unit = weightUnitProvider()
        val display = effortDisplayProvider()
        // Grouping and sorting stay on the canonical snapshot name; only the rendered text changes.
        val byExercise = session.sets.groupBy { it.exerciseName }
        val rows = session.sets.sortedWith(compareBy({ it.exerciseName }, { it.setNumber }, { it.dropIndex }))
            .map { set -> workoutRow(session.session.startTime, set, unit, display, localization) }
        val table = ExportTable(
            name = strings(R.string.export_data_table_workout),
            columns = listOf(strings(R.string.export_data_col_date), strings(R.string.export_data_col_exercise), strings(R.string.export_data_col_set), strings(R.string.export_data_col_type), strings(R.string.export_data_col_reps), strings(R.string.export_data_col_load), strings(R.string.export_data_col_rest), strings(R.string.export_data_col_actual_effort), strings(R.string.export_data_col_superset)),
            rows = rows
        )
        val sections = mutableListOf<ExportSection>()
        sections.add(ExportSection.Paragraph(strings(R.string.export_data_date_label, localization.date(session.session.startTime))))
        if (session.session.notes.isNotBlank()) {
            sections.add(ExportSection.Paragraph(strings(R.string.export_data_notes_label, session.session.notes)))
        }
        sections.add(ExportSection.Heading(strings(R.string.export_data_heading_exercises)))
        byExercise.forEach { (name, sets) ->
            sections.add(ExportSection.Heading(localization.exerciseName(name)))
            sections.add(ExportSection.Bullets(sets.sortedBy { it.setNumber }.map { set ->
                buildString {
                    append(strings(R.string.export_data_set_number, set.setNumber))
                    if (set.isDropSet) append(strings(R.string.export_data_drop_number, set.dropIndex))
                    if (set.isWarmup) append(strings(R.string.export_data_warmup_suffix))
                    append(": ${workoutMetricsLine(set, unit)}")
                    set.effortRpe?.let { append(" • ${EffortScale.display(it, display, set.reps > 0)}") }
                }
            }))
        }
        sections.add(ExportSection.TableSection(table))
        return ExportDocument(
            title = session.session.title,
            subtitle = strings(R.string.export_data_subtitle_completed_workout, localization.date(session.session.startTime)),
            sections = sections,
            tables = listOf(table)
        )
    }

    private suspend fun exerciseHistoryDocument(
        name: String,
        localization: ExportLocalization
    ): ExportDocument {
        val sets = repository.getSetsForExerciseList(name)
        val displayName = localization.exerciseName(name)
        val unit = weightUnitProvider()
        val display = effortDisplayProvider()
        val rows = mutableListOf<List<String?>>()
        sets.groupBy { it.sessionId }.toSortedMap(compareByDescending { it }).forEach { (sessionId, sessionSets) ->
            val session = repository.getSessionById(sessionId)
            sessionSets.sortedWith(compareBy({ it.setNumber }, { it.dropIndex })).forEach { set ->
                rows.add(
                    listOf(
                        localization.date(session?.startTime ?: set.timestamp),
                        session?.title.orEmpty(),
                        if (set.isDropSet) "D${set.dropIndex}" else strings(R.string.export_data_set_number, set.setNumber),
                        if (set.isWarmup) strings(R.string.export_data_type_warmup) else if (set.isDropSet) strings(R.string.export_data_type_drop) else strings(R.string.export_data_type_main),
                        set.reps.toString(),
                        workoutMetricsLine(set, unit),
                        set.distanceKm.takeIf { it > 0 }?.let { strings(R.string.export_data_distance_km, it) }.orEmpty(),
                        set.effortRpe?.let { EffortScale.display(it, display, set.reps > 0) }.orEmpty(),
                        set.supersetGroupId?.takeIf { it.isNotBlank() }?.let { "A1·A2" }.orEmpty()
                    )
                )
            }
        }
        // XLSX serializes tables, not the document title. Name the sheet after the exercise so the
        // workbook identifies which history it contains; XlsxWriter trims it to Excel's 31-char limit.
        val table = ExportTable(
            name = displayName.ifBlank { strings(R.string.export_data_exercise_history) },
            columns = listOf(strings(R.string.export_data_col_date), strings(R.string.export_data_col_session), strings(R.string.export_data_col_set), strings(R.string.export_data_col_type), strings(R.string.export_data_col_reps), strings(R.string.export_data_col_load), strings(R.string.export_data_col_distance), strings(R.string.export_data_col_actual_effort), strings(R.string.export_data_col_superset)),
            rows = rows
        )
        return ExportDocument(
            title = displayName,
            subtitle = strings(R.string.export_data_exercise_history),
            sections = listOf(
                ExportSection.Heading(displayName),
                ExportSection.Paragraph(strings(R.string.export_data_history_summary, sets.size, sets.map { it.sessionId }.distinct().size)),
                ExportSection.TableSection(table)
            ),
            tables = listOf(table)
        )
    }

    private fun workoutRow(
        sessionStart: Long,
        set: LoggedSet,
        unit: WeightUnit,
        display: EffortDisplay,
        localization: ExportLocalization
    ): List<String?> = listOf(
        localization.date(sessionStart),
        localization.exerciseName(set.exerciseName),
        if (set.isDropSet) "D${set.dropIndex}" else set.setNumber.toString(),
        if (set.isWarmup) strings(R.string.export_data_type_warmup) else if (set.isDropSet) strings(R.string.export_data_type_drop) else strings(R.string.export_data_type_main),
        set.reps.toString(),
        workoutMetricsLine(set, unit),
        set.restSecondsOverride?.let { strings(R.string.export_data_seconds_suffix, it) }.orEmpty(),
        set.effortRpe?.let { EffortScale.display(it, display, set.reps > 0) }.orEmpty(),
        set.supersetGroupId?.takeIf { it.isNotBlank() }?.let { "A1·A2" }.orEmpty()
    )

    private suspend fun loadImage(exercise: Exercise): ExportImage? {
        val model = ExerciseMedia.thumbnailModel(
            localUri = exercise.customMediaUri,
            localIsVideo = exercise.customMediaIsVideo,
            mediaPath = exercise.mediaPath
        ) ?: return null
        val result = withTimeoutOrNull(5_000L) {
            IronPulseApp.stillFrames(context).execute(
                ImageRequest.Builder(context)
                    .data(model)
                    .allowHardware(false)
                    .build()
            )
        } ?: return null
        val bitmap = (result as? coil.request.SuccessResult)?.drawable
            ?.let { it as? BitmapDrawable }
            ?.bitmap
            ?: return null
        return ExportImage(
            bitmap = bitmap,
            attribution = if (exercise.isCustom) null else ExerciseMedia.ATTRIBUTION
        )
    }

    private fun renderPdf(file: File): List<Bitmap> {
        val pages = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                // Preview only a bounded subset at native resolution. The saved PDF still contains
                // every page; retaining 2x bitmaps for a long schedule can consume hundreds of MB.
                val previewPages = minOf(renderer.pageCount, 8)
                for (index in 0 until previewPages) {
                    renderer.openPage(index).use { page ->
                        val bitmap = Bitmap.createBitmap(
                            page.width,
                            page.height,
                            Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(
                            bitmap,
                            null,
                            null,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                        )
                        pages.add(bitmap)
                    }
                }
            }
        }
        return pages
    }

    private fun cleanupTemp() {
        pdfTemp?.delete()
        pdfTemp = null
    }

    private fun suggestedName(target: ExportTarget, format: ExportFormat): String {
        val label = when (target) {
            is ExportTarget.Routine -> "Routine_${target.id}"
            is ExportTarget.Schedule -> "Schedule_${target.id}"
            is ExportTarget.Workout -> "Workout_${target.id}"
            is ExportTarget.ExerciseHistory -> target.exerciseName.replace(Regex("[^A-Za-z0-9_-]+"), "_")
        }
        return "IronPulse_${label}_${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}.${format.extension}"
    }

    /** Canonical goal -> app-language label; custom goals keep their authored text. */
    private fun localizedGoal(goal: String): String =
        PlanGoals.labelResId(goal)?.let { strings(it) } ?: goal

    private fun weekdayName(day: Int): String = when (day) {
        1 -> strings(R.string.export_data_weekday_monday)
        2 -> strings(R.string.export_data_weekday_tuesday)
        3 -> strings(R.string.export_data_weekday_wednesday)
        4 -> strings(R.string.export_data_weekday_thursday)
        5 -> strings(R.string.export_data_weekday_friday)
        6 -> strings(R.string.export_data_weekday_saturday)
        else -> strings(R.string.export_data_weekday_sunday)
    }

    private fun targetReps(item: RoutineExerciseItem): String = when {
        item.targetHoldSeconds > 0 -> strings(R.string.export_data_seconds_suffix, item.targetHoldSeconds)
        else -> item.targetReps.toString()
    }

    private fun targetLoad(item: RoutineExerciseItem, unit: WeightUnit): String {
        val weight = when {
            item.targetAddedWeightKg > 0 -> WeightConversion.fromKg(item.targetAddedWeightKg, unit)
            item.targetWeight > 0 -> WeightConversion.fromKg(item.targetWeight, unit)
            else -> return ""
        }
        return strings(R.string.export_data_load_with_unit, weight, unit.suffix)
    }

    private fun targetEffort(
        item: RoutineExerciseItem,
        display: EffortDisplay,
        exercise: Exercise?
    ): String {
        if (item.targetEffortRpe == null) return strings(R.string.exercise_effort_none)
        val repBased = exercise?.let { EffortScale.supportsRir(it) }
            ?: (item.targetReps > 0)
        return EffortScale.labelForTarget(item.targetEffortRpe, display, repBased)
    }

    private fun routineSetBullets(
        item: RoutineExerciseItem,
        unit: WeightUnit,
        display: EffortDisplay,
        exercise: Exercise?
    ): List<ExportSetBullet> {
        val result = mutableListOf<ExportSetBullet>()
        // "None" was previously filtered by its canonical text; test the source value instead so
        // the localized empty label cannot leak into the set bullets.
        val effort = targetEffort(item, display, exercise)
            .takeIf { item.targetEffortRpe != null && it.isNotBlank() }
        for (setNumber in 1..item.targetSets) {
            val measures = buildList {
                if (item.targetReps > 0) add(strings(R.string.export_data_reps_count, item.targetReps))
                if (item.targetHoldSeconds > 0) add(strings(R.string.export_data_seconds_suffix, item.targetHoldSeconds))
                if (item.targetDistanceKm > 0) {
                    add(strings(R.string.export_data_distance_km, item.targetDistanceKm))
                }
                targetLoad(item, unit).takeIf { it.isNotBlank() }?.let(::add)
            }.joinToString(" · ")
            result += ExportSetBullet(
                text = strings(R.string.export_data_set_bullet, setNumber) + measures.ifBlank { strings(R.string.export_data_no_target) } +
                    (effort?.let { " · $it" } ?: ""),
                isDrop = false
            )
            item.dropSets
                .filter { it.mainSetIndex == setNumber }
                .sortedBy { it.dropIndex }
                .forEach { drop ->
                    result += ExportSetBullet(
                        text = strings(R.string.export_data_drop_bullet, drop.dropIndex) + dropSummary(drop, unit),
                        isDrop = true
                    )
                }
        }
        return result
    }

    private fun dropSummary(drop: com.example.data.model.RoutineDropSet, unit: WeightUnit): String {
        val parts = buildList {
            if (drop.targetReps > 0) add(strings(R.string.export_data_reps_count, drop.targetReps))
            if (drop.targetHoldSeconds > 0) add(strings(R.string.export_data_seconds_suffix, drop.targetHoldSeconds))
            if (drop.targetDistanceKm > 0) {
                add(strings(R.string.export_data_distance_km, drop.targetDistanceKm))
            }
            val loadKg = when {
                drop.targetAddedWeightKg > 0 -> drop.targetAddedWeightKg
                drop.targetWeight > 0 -> drop.targetWeight
                else -> 0.0
            }
            if (loadKg > 0) {
                add(strings(R.string.export_data_load_with_unit, WeightConversion.fromKg(loadKg, unit), unit.suffix))
            }
        }
        return parts.joinToString(" · ").ifBlank { strings(R.string.export_data_no_target) }
    }

    private fun supersetPartners(items: List<RoutineExerciseItem>): Map<String, List<RoutineExerciseItem>> =
        items.filter { !it.supersetGroupId.isNullOrBlank() }
            .groupBy { it.supersetGroupId!! }

    /** Formatting helper kept local so CSV/PDF/XLSX share exactly the same load text. */
    private fun workoutMetricsLine(set: LoggedSet, unit: WeightUnit): String {
        val weight = when {
            set.addedWeight > 0 -> set.addedWeight
            set.weight > 0 -> set.weight
            else -> return if (set.reps > 0) strings(R.string.export_data_reps_count, set.reps) else ""
        }
        return strings(R.string.export_data_load_with_unit, WeightConversion.fromKg(weight, unit), unit.suffix)
    }
}
