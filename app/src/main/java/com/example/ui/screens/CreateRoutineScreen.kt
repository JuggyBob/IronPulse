package com.example.ui.screens

import com.example.data.model.display
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.example.R
import com.example.data.model.ExerciseMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.localization.LocalExerciseLocale
import com.example.data.localization.LocalExerciseTranslations
import com.example.data.localization.localized
import com.example.data.model.DistanceFormat
import com.example.data.model.Exercise
import com.example.data.model.ExerciseDisplay
import com.example.data.model.EffortDisplay
import com.example.data.model.EffortScale
import com.example.data.model.ExerciseField
import com.example.data.model.ExerciseFieldCatalog
import com.example.data.model.ExerciseFieldValues
import com.example.data.model.ExerciseSearch
import com.example.data.model.ReservedExerciseNames
import com.example.data.model.ExerciseType
import com.example.data.model.RoutineDropSet
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.RoutineMainSetDefault
import com.example.data.model.RoutineDayClamp
import com.example.data.model.RoutineParser
import com.example.data.model.sanitizedFor
import com.example.data.model.SavedRoutine
import com.example.data.model.SupersetRules
import com.example.data.model.WeightConversion
import com.example.data.model.WeightUnit
import com.example.data.model.Weekday
import com.example.ui.components.AiUnavailableDialog
import com.example.ui.components.AnimatedDropdownField
import com.example.ui.components.DayDropdown
import com.example.ui.components.CustomExerciseDialog
import com.example.ui.components.DropSetBranchConnector
import com.example.ui.components.DropSetBranchLeadIn
import com.example.ui.components.DropSetRowVisibility
import com.example.ui.components.dialogs.ExerciseDetailDialog
import com.example.ui.components.ExerciseEditorDialog
import com.example.ui.components.WeightInputField
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.OnAccent
import com.example.ui.viewmodel.MainViewModel
import com.example.util.ExerciseMediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.example.ui.components.dialogs.MediaImportFailedDialog
import com.example.ui.components.dialogs.UnsavedRoutineChangesDialog

/**
 * Training goals offered by the routine builder. The first entry is also the default so the
 * drop down always opens on a selected goal.
 */
@Composable
private fun routineGoalOptions(): List<String> = listOf(
    stringResource(R.string.routine_goal_strength_muscle_growth),
    stringResource(R.string.routine_goal_strength_power),
    stringResource(R.string.routine_goal_hypertrophy_muscle_growth),
    stringResource(R.string.routine_goal_calisthenics_mastery),
    stringResource(R.string.routine_goal_conditioning_fat_loss)
)

@Composable
fun CreateRoutineScreen(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onRoutineSaved: () -> Unit,
    editingRoutine: SavedRoutine? = null,
    modifier: Modifier = Modifier
) {
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val userCreatedExercises by viewModel.userCreatedExercises.collectAsStateWithLifecycle()
    val aiCreationState by viewModel.aiExerciseCreationState.collectAsStateWithLifecycle()
    val libraryExerciseResult by viewModel.libraryExerciseResult.collectAsStateWithLifecycle()
    val aiErrorDialog by viewModel.aiErrorDialog.collectAsStateWithLifecycle()
    val autoplayExerciseDemos by viewModel.autoplayExerciseDemos.collectAsStateWithLifecycle()
    // The read-only exercise sheet opened by tapping an exercise name in the routine list, and
    // the full editor opened by its pen or by the Configure action on a routine card.
    var exerciseShowingDetails by remember { mutableStateOf<Exercise?>(null) }
    var exerciseBeingEditedFull by remember { mutableStateOf<Exercise?>(null) }
    val customExerciseResult by viewModel.customExerciseResult.collectAsStateWithLifecycle()
    // Weights live in kilograms; this is the unit the athlete reads and types in.
    val unit by viewModel.weightUnit.collectAsStateWithLifecycle()
    val exerciseDefaultRests by viewModel.exerciseDefaultRests.collectAsStateWithLifecycle()
    // Where the athlete's week begins. It decides the order the seven days are shown in, and where
    // a sequence of workouts with no weekday of its own starts.
    val weekStartsOnMonday by viewModel.weekStartFlow.collectAsStateWithLifecycle()

    val isEditing = editingRoutine != null
    val goalOptions = routineGoalOptions()
    // At large font scales the fixed-size buttons beside a label squeeze the label into an
    // ellipsis (or wrap it mid-word). Stack those rows instead of sharing one line.
    val largeText = LocalDensity.current.fontScale >= 1.5f

    var routineName by rememberSaveable { mutableStateOf(editingRoutine?.name.orEmpty()) }
    var routineDescription by rememberSaveable { mutableStateOf(editingRoutine?.description.orEmpty()) }
    var selectedGoal by rememberSaveable { mutableStateOf(editingRoutine?.goal ?: goalOptions.first()) }

    // Search query with auto-completion
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // The weekday the athlete is editing, and the one new exercises land on.
    var activeDayForAdding by rememberSaveable { mutableIntStateOf(Weekday.MONDAY) }
    var goalMenuExpanded by remember { mutableStateOf(false) }

    // "The exercise does not exist yet" flow
    var showCustomExerciseDialog by remember { mutableStateOf(false) }
    var prefillCustomExerciseName by remember { mutableStateOf("") }
    var exerciseBeingEdited by remember { mutableStateOf<Exercise?>(null) }

    // Gallery picker state for the exercise created here. The id only exists once the row is saved,
    // so the picker is deferred to the moment the save result arrives.
    var pendingMediaExerciseId by rememberSaveable { mutableStateOf(-1L) }
    var pendingMediaAfterCreate by rememberSaveable { mutableStateOf(false) }
    var mediaImportFailed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val builderScope = rememberCoroutineScope()
    // The name and day an AI exercise request was asked for, captured at tap time: switching
    // day while Gemini runs must not silently retarget the added exercise, and a result that
    // arrives for a request this screen instance never made must not be consumed here.
    var pendingAiExerciseName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingAiWeekday by rememberSaveable { mutableIntStateOf(Weekday.MONDAY) }
    var savingRoutine by remember { mutableStateOf(false) }
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val targetId = pendingMediaExerciseId.takeIf { it > 0 }
            pendingMediaExerciseId = -1L
            if (uri == null || targetId == null) return@rememberLauncherForActivityResult
            // The picker's own uri is only readable while the picker is alive, so the bytes are
            // copied into the app's files here and only our own path is stored.
            // The copy runs on IO: a large picked video blocks the main thread for its full
            // duration, and a type lookup that throws (grant revoked) is a failed import.
            // The video flag comes from the mime type: a content uri from the picker usually has no
            // extension, and guessing wrong would try to play a photo as a video.
            builderScope.launch {
                val (localPath, isVideo) = withContext(Dispatchers.IO) {
                    val mimeType = try {
                        context.contentResolver.getType(uri)
                    } catch (e: Exception) {
                        null
                    }
                    ExerciseMediaStore.import(context, targetId, uri, mimeType) to
                        (mimeType?.startsWith("video/") == true)
                }
                if (localPath != null) {
                    viewModel.attachExerciseMedia(targetId, "file://$localPath", isVideo)
                } else {
                    mediaImportFailed = true
                }
            }
        }
    )
    var aiCreatedBannerName by remember { mutableStateOf<String?>(null) }
    var aiCreatedBannerToken by remember { mutableIntStateOf(0) }

    // The picker's media could not be copied, so nothing was attached. Said out loud rather than
    // failing quietly, because a blank media box with no explanation looks like the feature is
    // broken in a way the athlete cannot tell apart from a pick that did nothing.
    if (mediaImportFailed) {
        MediaImportFailedDialog(onDismiss = { mediaImportFailed = false })
    }

    // Ordered list of routine exercises. Saveable via each item's serialized JSON so rotation
    // or process death restores the builder instead of wiping it; every item carries an
    // explicit weekday in that JSON, so restoration never re-scatters one workout across days.
    val selectedRoutineExercises = rememberSaveable(
        saver = listSaver(
            save = { items -> items.map { RoutineParser.serializeExercises(listOf(it)) } },
            restore = { saved ->
                mutableStateListOf<RoutineExerciseItem>().apply {
                    saved.forEach { encoded ->
                        addAll(
                            RoutineParser.parseExercises(
                                encoded as String,
                                allExercises,
                                weekStartsOnMonday
                            )
                        )
                    }
                }
            }
        )
    ) { mutableStateListOf<RoutineExerciseItem>() }

    // Which exercise has its added weight panel open, if any. Tapping the name of an exercise
    // opens it, and only one is open at a time.
    var expandedAddedWeightIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    // The X (and system back) ask before discarding work. The baseline is the routine as it
    // was when the editor finished seeding, so any later edit — name, exercises, fields — counts
    // as unsaved without instrumenting every mutation site. For a new routine it is the empty
    // builder's initial snapshot, taken now; for an edit it is taken from the routine being
    // edited when seeding completes, never from live fields, so edits made while the catalog
    // was still loading count as unsaved instead of being baked into the baseline. Saveable
    // alongside the builder state it describes, or rotation would recapture edited work as
    // the baseline and silently disarm the discard prompt.
    var baselineSnapshot by rememberSaveable(editingRoutine?.id) {
        mutableStateOf(
            if (isEditing) null else listOf(
                routineName, routineDescription, selectedGoal,
                RoutineParser.serializeExercises(emptyList())
            ).joinToString("\n")
        )
    }

    // Prefill with the exercises of the routine being edited. This waits for the exercise catalog
    // so every item keeps its real database id (otherwise the routine would only keep names).
    var didSeedEditedRoutine by rememberSaveable(editingRoutine?.id) { mutableStateOf(false) }
    LaunchedEffect(editingRoutine?.id, allExercises) {
        val routine = editingRoutine ?: return@LaunchedEffect
        if (didSeedEditedRoutine) return@LaunchedEffect
        val existing = routine.exercisesJson.takeIf { it.isNotBlank() }
        if (existing == null) {
            // A blank-JSON routine is seeded-empty: mark it seeded so it still gets a baseline
            // (and therefore the discard prompt) instead of returning forever.
            didSeedEditedRoutine = true
            if (baselineSnapshot == null) {
                baselineSnapshot = listOf(
                    routine.name, routine.description, routine.goal,
                    RoutineParser.serializeExercises(emptyList())
                ).joinToString("\n")
            }
            return@LaunchedEffect
        }
        if (allExercises.isEmpty()) return@LaunchedEffect
        val parsed = seedItemsForEditing(existing, allExercises, weekStartsOnMonday)
        // Never wipe exercises added before the catalog finished loading: they stay, and the
        // seeded routine goes in ahead of them.
        if (selectedRoutineExercises.isEmpty()) {
            selectedRoutineExercises.addAll(parsed)
        } else {
            selectedRoutineExercises.addAll(0, parsed)
        }
        didSeedEditedRoutine = true
        if (baselineSnapshot == null) {
            baselineSnapshot = listOf(
                routine.name, routine.description, routine.goal,
                RoutineParser.serializeExercises(parsed)
            ).joinToString("\n")
        }
    }

    fun currentSnapshot(): String = listOf(
        routineName,
        routineDescription,
        selectedGoal,
        RoutineParser.serializeExercises(selectedRoutineExercises.toList())
    ).joinToString("\n")
    val hasUnsavedChanges = baselineSnapshot != null && currentSnapshot() != baselineSnapshot
    var showUnsavedDialog by remember { mutableStateOf(false) }
    fun requestClose() {
        if (hasUnsavedChanges) showUnsavedDialog = true else onDismiss()
    }
    BackHandler { requestClose() }

    // Auto-complete suggestions: the SAME character-aware ranking as the "Log workout" search,
    // over the whole catalog (no arbitrary cap), scrolled inside the drop down.
    // 11-002: rank against the localized names the athlete sees, not only canonical English.
    val exerciseTranslations = LocalExerciseTranslations.current
    val exerciseLocale = LocalExerciseLocale.current
    val localizedById = remember(allExercises, exerciseTranslations, exerciseLocale) {
        allExercises.associate { exercise ->
            exercise.id to exercise.display(exerciseTranslations[exercise.sourceId], exerciseLocale)
        }
    }
    val searchResults = remember(searchQuery, allExercises, localizedById) {
        val trimmed = searchQuery.trim()
        when {
            trimmed.isBlank() -> emptyList()
            // Magic keywords are flags, not text: they list user-created or AI-created rows.
            trimmed.equals(ReservedExerciseNames.USER_GENERATED, ignoreCase = true) ->
                allExercises.filter { it.isCustom && !it.isAiGenerated }
            trimmed.equals(ReservedExerciseNames.AI_GENERATED, ignoreCase = true) ->
                allExercises.filter { it.isAiGenerated }
            else -> ExerciseSearch.rank(allExercises, trimmed, localizedById)
        }
    }

    val canSave = routineName.isNotBlank() && selectedRoutineExercises.isNotEmpty()

    // How many exercises each weekday holds, so the planner shows the shape of the week at a
    // glance and a day with nothing in it reads as a rest day.
    val exercisesPerWeekday = remember(selectedRoutineExercises.toList()) {
        selectedRoutineExercises.groupingBy { it.weekday }.eachCount()
    }

    // The days of the week, in the order the athlete's week runs in.
    val weekdayOrder = remember(weekStartsOnMonday) { Weekday.ordered(weekStartsOnMonday) }

    // An exercise must always sit on a day of the week. Only data written before the seven day
    // model existed can break that, and it is repaired here rather than left invisible.
    LaunchedEffect(selectedRoutineExercises.toList()) {
        val clamped = RoutineDayClamp.clampExercises(selectedRoutineExercises.toList())
        clamped.forEachIndexed { index, item ->
            if (selectedRoutineExercises[index] != item) {
                selectedRoutineExercises[index] = item
            }
        }
        activeDayForAdding = RoutineDayClamp.clampDay(activeDayForAdding)
    }

    // The added exercises are shown one day of the week at a time, chosen in the week planner.
    // Each entry keeps its real index in the whole list, so reordering and deleting still address
    // the right element.
    //
    // Deliberately not `remember`ed off the list itself: a SnapshotStateList is mutable in place,
    // so a remembered key list does not change identity when an exercise is added and the view
    // would not recompute. That was the reason an exercise added to the day being viewed only
    // appeared after switching days away and back.
    val visibleRoutineEntries = selectedRoutineExercises
        .mapIndexed { index, item -> index to item }
        .filter { (_, item) -> item.weekday == activeDayForAdding }

    fun persistRoutine(onSaved: () -> Unit = {}) {
        // One save in flight at a time: a second tap while the IO write runs must not enqueue
        // a duplicate routine, and the screen closes only once the write has completed.
        if (!canSave || savingRoutine) return
        savingRoutine = true

        // Last line of defence: never persist an exercise on a day that is not part of the week.
        val sanitized = RoutineDayClamp.clampExercises(selectedRoutineExercises.toList())
            .map { item ->
                val fields = resolveExerciseByIdThenName(
                    allExercises, item.exerciseId, item.exerciseName
                )?.exerciseFields
                if (fields == null) item else item.sanitizedFor(fields)
            }
        // Reorder/delete above can split a persisted superset pair; never write a group that
        // is not exactly two adjacent same-day exercises.
        val clamped = SupersetRules.normalize(sanitized)
        val trainingDays = clamped.map { it.weekday }.distinct().size.coerceAtLeast(1)

        if (isEditing) {
            viewModel.saveEditedRoutine(
                SavedRoutine(
                    id = editingRoutine.id,
                    name = routineName.trim(),
                    description = routineDescription.trim(),
                    daysPerWeek = trainingDays,
                    goal = selectedGoal,
                    exercisesJson = RoutineParser.serializeExercises(clamped),
                    createdAt = editingRoutine.createdAt
                )
            ) {
                savingRoutine = false
                onSaved()
            }
        } else if (trainingDays > 1) {
            // Route multi-day creation through the plan path, so the week built in the planner
            // survives as a Schedule of per-day routines instead of being flattened away.
            viewModel.createPlanFromItems(
                name = routineName,
                description = routineDescription,
                goal = selectedGoal,
                items = clamped
            ) {
                savingRoutine = false
                onSaved()
            }
        } else {
            viewModel.saveCustomRoutine(
                name = routineName,
                description = routineDescription,
                daysPerWeek = trainingDays,
                goal = selectedGoal,
                exercises = clamped,
                onSaved = {
                    savingRoutine = false
                    onSaved()
                }
            )
        }
    }

    if (showUnsavedDialog) {
        UnsavedRoutineChangesDialog(
            canSave = canSave,
            onSave = {
                showUnsavedDialog = false
                persistRoutine { onRoutineSaved() }
            },
            onDiscard = {
                showUnsavedDialog = false
                onDismiss()
            },
            onDismiss = { showUnsavedDialog = false }
        )
    }
    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg),
        color = DarkBg
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        // Green confirmation banner: overlays the top, it never pushes the page down.
        AnimatedVisibility(
            visible = aiCreatedBannerName != null,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .background(DarkSurface, RoundedCornerShape(12.dp))
                    .border(1.dp, MintGreen.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("create_routine_ai_exercise_banner"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MintGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.routine_ai_created_banner_title),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MintGreen
                    )
                    Text(
                        text = localizedExerciseDisplayName(
                            canonicalName = aiCreatedBannerName,
                            allExercises = allExercises
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // === TOP APP BAR ===
            Surface(
                color = DarkSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { requestClose() },
                            modifier = Modifier.testTag("close_create_routine_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.routine_cancel_button),
                                tint = TextMuted
                            )
                        }

                        // The title column is always weighted, so neither the close icon nor the
                        // save button can decide how much of the title is visible.
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(
                                    if (isEditing) R.string.routine_edit_routine_title
                                    else R.string.routine_create_routine_title
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                // No ellipsis: at large scales the title wraps to a second line.
                                maxLines = if (largeText) 2 else Int.MAX_VALUE
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.routine_exercises_added,
                                    selectedRoutineExercises.size, selectedRoutineExercises.size
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedRoutineExercises.isNotEmpty()) MintGreen else TextMuted
                            )
                        }

                        if (!largeText) {
                            RoutineTopBarSaveButton(
                                isEditing = isEditing,
                                canSave = canSave,
                                saving = savingRoutine,
                                onClick = {
                                    persistRoutine { onRoutineSaved() }
                                }
                            )
                        }
                    }

                    // At 1.5x+ the button gets its own full-width line: "Edit Routine" and the
                    // exercise count stay legible instead of becoming "Edit Rou...".
                    if (largeText) {
                        RoutineTopBarSaveButton(
                            isEditing = isEditing,
                            canSave = canSave,
                            saving = savingRoutine,
                            onClick = {
                                persistRoutine { onRoutineSaved() }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // === MAIN SCROLLABLE CONTENT ===
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Routine Information
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(R.string.routine_details_section),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextMuted
                            )

                            OutlinedTextField(
                                value = routineName,
                                onValueChange = { routineName = it },
                                // A 2x floating label that wraps sits on top of the input text,
                                // so keep the label on one line. The field's heightIn below
                                // gives the text room without an unsupported contentPadding.
                                label = {
                                    Text(
                                        text = stringResource(R.string.routine_name_label),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.routine_name_placeholder),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedContainerColor = DarkBg,
                                    unfocusedContainerColor = DarkBg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (largeText) 84.dp else 56.dp)
                                    .testTag("routine_name_input")
                            )

                            // Goal selection: same animated drop down as the "create new exercise" equipment / muscle pickers
                            AnimatedDropdownField(
                                label = stringResource(R.string.routine_goal_label),
                                value = selectedGoal,
                                icon = Icons.Default.Flag,
                                accent = ElectricCyan,
                                options = goalOptions,
                                expanded = goalMenuExpanded,
                                onExpandedChange = { goalMenuExpanded = it },
                                onOptionSelected = { selectedGoal = it },
                                fieldTestTag = "create_routine_goal_dropdown",
                                optionTestTagPrefix = "create_routine_goal_option"
                            )

                            // The week planner: the seven days of the week, always.
                            //
                            // A routine is a week. Every weekday has a slot, a day with nothing in
                            // it is a rest day, and tapping a day is how the athlete moves between
                            // them. The days are shown in the order the athlete's week runs in.
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.routine_week_schedule_section),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ElectricCyan
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    weekdayOrder.forEach { day ->
                                        val count = exercisesPerWeekday[day] ?: 0
                                        val isSelected = day == activeDayForAdding
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .background(
                                                    if (isSelected) ElectricCyan else DarkBg,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) ElectricCyan else DarkBorder,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    activeDayForAdding = day
                                                    expandedAddedWeightIndex = null
                                                }
                                                .padding(vertical = 6.dp)
                                                .testTag("routine_day_chip_$day"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = Weekday.shortName(context, day),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSelected) OnAccent else TextWhite,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = if (count > 0) count.toString() else stringResource(R.string.routine_rest_day_label),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) OnAccent else TextMuted,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.routine_week_schedule_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }

                            // Description
                            OutlinedTextField(
                                value = routineDescription,
                                onValueChange = { routineDescription = it },
                                label = {
                                    Text(
                                        text = stringResource(R.string.routine_description_label),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.routine_description_placeholder),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedContainerColor = DarkBg,
                                    unfocusedContainerColor = DarkBg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("routine_description_input")
                            )
                        }
                    }
                }

                // Section 2: Search & Add Exercises from Database
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Section Title
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.routine_add_exercises_section),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan
                                )
                            }

                            // Dedicated Assign to Day Selector
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DarkBg, RoundedCornerShape(10.dp))
                                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.routine_assign_to_label),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextWhite
                                    )

                                    // The day new exercises land on, and the day the list below
                                    // shows. The week planner above does the same job, but the
                                    // dropdown names the day in full.
                                    DayDropdown(
                                        selectedDay = activeDayForAdding,
                                        onSelect = {
                                            activeDayForAdding = it
                                            expandedAddedWeightIndex = null
                                        },
                                        weekStartsOnMonday = weekStartsOnMonday,
                                        exerciseCount = exercisesPerWeekday
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(stringResource(R.string.routine_search_placeholder), color = TextMuted) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = stringResource(R.string.routine_search_content_desc),
                                        tint = ElectricCyan
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.routine_clear_content_desc),
                                                tint = TextMuted
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedContainerColor = DarkBg,
                                    unfocusedContainerColor = DarkBg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exercise_search_input")
                            )

                            // Instant auto-complete suggestions: scrolls INSIDE the dropdown so the page never scrolls
                            AnimatedVisibility(visible = searchResults.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DarkBg, RoundedCornerShape(10.dp))
                                        .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                                        .padding(8.dp)
                                        .testTag("create_routine_search_dropdown")
                                ) {
                                    Text(
                                        text = stringResource(R.string.routine_search_suggestions_label, searchResults.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 230.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        searchResults.forEach { exercise ->
                                            val isAlreadyAdded = selectedRoutineExercises.any { it.exerciseId == exercise.id }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp)
                                                    .background(DarkSurface, RoundedCornerShape(8.dp))
                                                    .border(1.dp, if (isAlreadyAdded) MintGreen.copy(alpha = 0.5f) else DarkBorder, RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = exercise.localized().name,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = TextWhite,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.routine_exercise_meta, exercise.equipment, exercise.category),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                }

                                                Button(
                                                    onClick = {
                                                        selectedRoutineExercises.add(
                                                            defaultRoutineItemFor(
                                                                exercise,
                                                                activeDayForAdding,
                                                                exerciseDefaultRests[exercise.id] ?: 0
                                                            )
                                                        )
                                                        searchQuery = "" // Clear after adding
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (isAlreadyAdded) DarkSurfaceVariant else ElectricCyan,
                                                        contentColor = if (isAlreadyAdded) MintGreen else OnAccent
                                                    ),
                                                    shape = RoundedCornerShape(6.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.testTag("add_exercise_${exercise.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isAlreadyAdded) Icons.Default.Check else Icons.Default.Add,
                                                        contentDescription = null,
                                                        tint = if (isAlreadyAdded) MintGreen else OnAccent,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = stringResource(
                                                            if (isAlreadyAdded) R.string.routine_add_more_button
                                                            else R.string.routine_add_button
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isAlreadyAdded) MintGreen else OnAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Nothing in the catalog matches: offer to let the AI create it or to
                            // create it manually, right here inside the routine builder.
                            if (searchQuery.isNotBlank() && searchResults.isEmpty()) {
                                NoExerciseFoundCard(
                                    searchedName = searchQuery.trim(),
                                    isAiWorking = aiCreationState is MainViewModel.AiExerciseCreationState.Working,
                                    aiErrorMessage = (aiCreationState as? MainViewModel.AiExerciseCreationState.Failed)?.message,
                                    onAskAi = {
                                        pendingAiExerciseName = searchQuery.trim()
                                        pendingAiWeekday = activeDayForAdding
                                        viewModel.resetAiExerciseCreationState()
                                        viewModel.createSingleExerciseWithAI(searchQuery)
                                    },
                                    onCreateIt = {
                                        viewModel.consumeCustomExerciseResult()
                                        prefillCustomExerciseName = searchQuery.trim()
                                        showCustomExerciseDialog = true
                                    }
                                )
                            }
                        }
                    }
                }

                // Section 3: Selected Exercises in Order
                item {
                    if (largeText) {
                        // The hint used to share this row and broke "EXERCISES" mid-word.
                        // Each text now owns its full-width line.
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.routine_exercises_section,
                                    selectedRoutineExercises.size
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (selectedRoutineExercises.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.routine_reorder_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.routine_exercises_section,
                                    selectedRoutineExercises.size
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite
                            )
                            if (selectedRoutineExercises.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.routine_reorder_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }

                if (selectedRoutineExercises.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.routine_no_exercises_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.routine_no_exercises_message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    // The list shows one training day at a time, picked with the dropdown above:
                    // reordering and deleting then only ever touch the visible day.
                    itemsIndexed(
                        items = visibleRoutineEntries,
                        key = { _, entry -> "${entry.second.exerciseId}_${entry.first}" }
                    ) { visibleIndex, entry ->
                        val index = entry.first
                        val item = entry.second
                        SelectedRoutineExerciseRow(
                            index = visibleIndex,
                            item = item,
                            unit = unit,
                            expanded = expandedAddedWeightIndex == visibleIndex,
                            supportedFields = resolveExerciseByIdThenName(
                                allExercises, item.exerciseId, item.exerciseName
                            )?.exerciseFields ?: ExerciseFieldCatalog.defaultsForType(item.exerciseType),
                            // No superset linking flow exists in this builder yet; a dead paperclip
                            // that does nothing on tap is worse than no button (PlanScreen wires it).
                            showSupersetAction = false,
                            externalScope = builderScope,
                            canMoveUp = visibleIndex > 0,
                            canMoveDown = visibleIndex < visibleRoutineEntries.size - 1,
                            onMoveUp = {
                                // Swap with the previous exercise of the *visible* day, wherever
                                // it sits in the full list; the full-list neighbour may belong to
                                // another day, which left the visible order unchanged.
                                val target = visibleRoutineEntries.getOrNull(visibleIndex - 1)
                                if (target != null) {
                                    val targetIndex = target.first
                                    val temp = selectedRoutineExercises[index]
                                    selectedRoutineExercises[index] = selectedRoutineExercises[targetIndex]
                                    selectedRoutineExercises[targetIndex] = temp
                                    // The open added-weight panel belongs to the exercise, not to
                                    // the slot. Follow the swapped row instead of leaving it on
                                    // whatever moved into the old position.
                                    expandedAddedWeightIndex = when (expandedAddedWeightIndex) {
                                        visibleIndex -> visibleIndex - 1
                                        visibleIndex - 1 -> visibleIndex
                                        else -> expandedAddedWeightIndex
                                    }
                                }
                            },
                            onMoveDown = {
                                val target = visibleRoutineEntries.getOrNull(visibleIndex + 1)
                                if (target != null) {
                                    val targetIndex = target.first
                                    val temp = selectedRoutineExercises[index]
                                    selectedRoutineExercises[index] = selectedRoutineExercises[targetIndex]
                                    selectedRoutineExercises[targetIndex] = temp
                                    expandedAddedWeightIndex = when (expandedAddedWeightIndex) {
                                        visibleIndex -> visibleIndex + 1
                                        visibleIndex + 1 -> visibleIndex
                                        else -> expandedAddedWeightIndex
                                    }
                                }
                            },
                            onToggleExpanded = {
                                // One panel at a time: the athlete is editing one exercise, and
                                // two open panels on a phone screen is one too many.
                                expandedAddedWeightIndex =
                                    if (expandedAddedWeightIndex == visibleIndex) null else visibleIndex
                            },
                            onShowDetails = {
                                resolveExerciseByIdThenName(
                                    allExercises, item.exerciseId, item.exerciseName
                                )?.let { exerciseShowingDetails = it }
                            },
                            onUpdate = { updated ->
                                selectedRoutineExercises[index] = updated
                            },
                            onDelete = {
                                selectedRoutineExercises.removeAt(index)
                                val expanded = expandedAddedWeightIndex
                                expandedAddedWeightIndex = when {
                                    expanded == null || expanded == visibleIndex -> null
                                    expanded > visibleIndex -> expanded - 1
                                    else -> expanded
                                }
                            },
                            allExercises = allExercises
                        )
                    }

                    // A day with nothing on it yet, so the view is never silently blank
                    if (visibleRoutineEntries.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(
                                    R.string.routine_rest_day_hint,
                                    Weekday.name(context, activeDayForAdding)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                // Bottom Save Button
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            persistRoutine { onRoutineSaved() }
                        },
                        enabled = canSave,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintGreen,
                            contentColor = OnAccent,
                            disabledContainerColor = DarkSurfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_routine_bottom_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = if (canSave) OnAccent else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isEditing) R.string.routine_update_workout_routine_button
                                else R.string.routine_save_workout_routine_button
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (canSave) OnAccent else TextMuted
                        )
                    }
                }
            }
        }

            // The AI finished (or failed): show the outcome and add the new exercise straight away.
            LaunchedEffect(aiCreationState) {
            when (val state = aiCreationState) {
                is MainViewModel.AiExerciseCreationState.Created -> {
                    // Only consume a result this screen instance asked for (matching pending
                    // name), on the day captured when it was asked, and only once per exercise:
                    // a stale Created left in the activity-scoped state by a previous visit
                    // must not insert a phantom exercise into this routine.
                    val requestedName = pendingAiExerciseName
                    if (requestedName != null &&
                        state.exercise.name.equals(requestedName, ignoreCase = true)
                    ) {
                        aiCreatedBannerName = state.exercise.name
                        aiCreatedBannerToken++
                        searchQuery = ""
                        if (selectedRoutineExercises.none { it.exerciseId == state.exercise.id }) {
                            selectedRoutineExercises.add(
                                defaultRoutineItemFor(
                                    state.exercise,
                                    pendingAiWeekday,
                                    exerciseDefaultRests[state.exercise.id] ?: 0
                                )
                            )
                        }
                    }
                    pendingAiExerciseName = null
                    viewModel.resetAiExerciseCreationState()
                }
                is MainViewModel.AiExerciseCreationState.Failed -> {
                    viewModel.dismissAiError()
                    // The message stays on screen: it is the athlete's only sign that Gemini refused
                    // and that nothing was added to the routine.
                }
                else -> Unit
            }
        }

        // A different search means the previous refusal no longer applies. Never reset while a
        // request is Working: dropping to Idle would re-enable Ask AI mid-flight and let a
        // second tap launch a duplicate request whose result adds a second copy.
        LaunchedEffect(searchQuery) {
            if (searchQuery.isNotBlank() &&
                aiCreationState is MainViewModel.AiExerciseCreationState.Failed
            ) {
                viewModel.resetAiExerciseCreationState()
            }
        }

        LaunchedEffect(aiCreatedBannerToken) {
            if (aiCreatedBannerName != null) {
                delay(AI_BANNER_DURATION_MS)
                aiCreatedBannerName = null
            }
        }

        // Manual creation of the missing exercise (same dialog as the "Log Workout" page)
        if (showCustomExerciseDialog) {
            // Hoisted out of the argument list: the callbacks below outlive this recomposition, and a
            // delegated var cannot be smart cast inside them.
            val editing = exerciseBeingEdited
            // The gallery picker, so media can be attached while creating the exercise and not only
            // afterwards. Without it this screen could only ever produce exercises with the built-in
            // animation, which is the gap the athlete reported.
            //
            // A new exercise has no id until it is saved, so the picker is launched once the save
            // completes and the new id is remembered for it.
            val canOwnMedia = editing == null || ExerciseMedia.isUserOwnedMedia(editing.isCustom)
            CustomExerciseDialog(
                existingExercise = exerciseBeingEdited,
                prefillName = prefillCustomExerciseName,
                findSimilar = { viewModel.findSimilarExercise(it) },
                onSave = { name, category, equipment, exerciseType, description, supportedFields ->
                    viewModel.createCustomExercise(
                        name, category, equipment, exerciseType, description, supportedFields
                    )
                },
                onDismiss = { showCustomExerciseDialog = false },
                onAttachMedia = if (canOwnMedia) {
                    {
                        showCustomExerciseDialog = false
                        pendingMediaAfterCreate = true
                    }
                } else {
                    null
                },
                onRemoveMedia = if (editing != null && ExerciseMedia.isUserOwnedMedia(editing.isCustom)) {
                    { viewModel.clearExerciseMedia(editing.id) }
                } else {
                    null
                },
                hasAttachedMedia = editing?.customMediaUri?.isNotBlank() == true
            )
        }

        // The gallery picker for the exercise just created here. Registered at this level rather than
        // inside the dialog so the dialog stays a plain form, and launched once the save lands,
        // because attaching needs an id and a brand new exercise only gets one when it is stored.
        LaunchedEffect(pendingMediaAfterCreate, customExerciseResult) {
            if (!pendingMediaAfterCreate) return@LaunchedEffect
            when (customExerciseResult) {
                // Nothing was stored, so there is nothing to attach to. Leave the dialog's saved
                // wording alone rather than silently reopening it.
                is MainViewModel.CustomExerciseResult.Duplicate,
                is MainViewModel.CustomExerciseResult.Error -> pendingMediaAfterCreate = false
                // Null means the exercise insert is still running on IO: keep waiting. Clearing
                // here raced the insert and the picker almost never opened. Success is handled
                // in the consumption effect below, in the same place the result is consumed.
                else -> Unit
            }
        }

        // The new exercise is stored: add it to this routine just like the AI generated one
        LaunchedEffect(customExerciseResult) {
            when (val result = customExerciseResult) {
                is MainViewModel.CustomExerciseResult.Success -> {
                    val exercise = result.exercise
                    if (selectedRoutineExercises.none { it.exerciseId == exercise.id }) {
                        selectedRoutineExercises.add(
                            defaultRoutineItemFor(
                                exercise,
                                activeDayForAdding,
                                exerciseDefaultRests[exercise.id] ?: 0
                            )
                        )
                    }
                    aiCreatedBannerName = exercise.name
                    aiCreatedBannerToken++
                    showCustomExerciseDialog = false
                    searchQuery = ""
                    if (pendingMediaAfterCreate) {
                        pendingMediaExerciseId = exercise.id
                        pendingMediaAfterCreate = false
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                    viewModel.consumeCustomExerciseResult()
                }
                is MainViewModel.CustomExerciseResult.Duplicate -> {
                    showCustomExerciseDialog = false
                    pendingMediaAfterCreate = false
                    searchQuery = result.existing.name
                    viewModel.consumeCustomExerciseResult()
                }
                is MainViewModel.CustomExerciseResult.Error -> {
                    pendingMediaAfterCreate = false
                }
                else -> Unit
            }
        }

        // Exercise detail, opened from a routine exercise name. No Add Set (this is a routine, not
        // a running workout), but the pen opens the full editor so a wrong field configuration can
        // be fixed without leaving the routine. Read the live row back so the detail sheet shows
        // the edit as soon as it lands.
        exerciseShowingDetails?.let { detailExercise ->
            val liveDetail = allExercises.firstOrNull { it.id == detailExercise.id } ?: detailExercise
            ExerciseDetailDialog(
                exercise = liveDetail,
                unit = unit.suffix,
                onAddSet = null,
                onDismiss = { exerciseShowingDetails = null },
                autoplayDemos = autoplayExerciseDemos,
                onEdit = { exerciseBeingEditedFull = liveDetail }
            )
        }

        exerciseBeingEditedFull?.let { edited ->
            LaunchedEffect(edited.id) { viewModel.consumeLibraryExerciseResult() }
            ExerciseEditorDialog(
                exercise = allExercises.firstOrNull { it.id == edited.id } ?: edited,
                onSave = { viewModel.saveExerciseEdit(it) },
                onDismiss = { exerciseBeingEditedFull = null },
                findSimilar = viewModel::findSimilarExercise,
                saveResult = libraryExerciseResult,
                onConsumeSaveResult = { viewModel.consumeLibraryExerciseResult() }
            )
        }

        aiErrorDialog?.let { errorState ->
                AiUnavailableDialog(
                    title = errorState.title,
                    message = errorState.message,
                    onDismiss = { viewModel.dismissAiError() }
                )
            }
        }
    }
}

/** How long the green "exercise ready" banner stays on screen. */
private const val AI_BANNER_DURATION_MS = 2600L

/** The top bar's Update/Save action, shared by the compact and the stacked large-text bar. */
@Composable
private fun RoutineTopBarSaveButton(
    isEditing: Boolean,
    canSave: Boolean,
    saving: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        // Stay accent-toned while saving (persistRoutine guards re-entry);
        // greying out for the save flight read as a flicker.
        enabled = canSave,
        colors = ButtonDefaults.buttonColors(
            containerColor = MintGreen,
            contentColor = OnAccent,
            disabledContainerColor = DarkSurfaceVariant
        ),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = modifier.testTag("save_routine_confirm_button")
    ) {
        // The label/spinner swap pops (scale + fade) and animates the button's size, so the
        // weighted title beside it glides instead of jumping when Update is tapped.
        AnimatedContent(
            targetState = saving,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.6f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                ) + fadeIn(tween(160))) togetherWith
                    (scaleOut(
                        targetScale = 0.6f,
                        animationSpec = tween(120)
                    ) + fadeOut(tween(120))) using SizeTransform(clip = false)
            },
            label = "routine_top_save_pop"
        ) { isSaving ->
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = OnAccent,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = stringResource(
                        if (isEditing) R.string.routine_update_button else R.string.routine_save_button
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (canSave) OnAccent else TextMuted
                )
            }
        }
    }
}
/**
 * Shown when the search finds nothing in the whole catalog.
 *
 * Both actions are highlighted: "Ask AI" lets Gemini fill in every field of the exercise, "Create
 * it" opens the same dialog the "Log Workout" page uses.
 */
@Composable
internal fun NoExerciseFoundCard(
    searchedName: String,
    isAiWorking: Boolean,
    aiErrorMessage: String?,
    onAskAi: () -> Unit,
    onCreateIt: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .background(DarkBg, RoundedCornerShape(12.dp))
            .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 18.dp)
            .testTag("no_exercise_found_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = stringResource(R.string.routine_no_exercise_found_title),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = TextWhite,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.routine_searched_name_missing, searchedName),
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        // Gemini refused: the athlete is told why instead of the link silently doing nothing
        if (aiErrorMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FireRed.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                    .border(1.dp, FireRed.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .testTag("ask_ai_exercise_error"),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = FireRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = aiErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = FireRed,
                    textAlign = TextAlign.Start
                )
            }
        }

        // Ask AI (blue) ... Or ... Create it (blue)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.routine_ask_ai_action),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isAiWorking) TextMuted else ElectricCyan,
                modifier = Modifier
                    .clickable(enabled = !isAiWorking) { onAskAi() }
                    .testTag("ask_ai_for_exercise_link")
            )
            Text(
                text = "  •  ",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
            Text(
                text = stringResource(R.string.routine_create_it_action),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isAiWorking) TextMuted else ElectricCyan,
                modifier = Modifier
                    .clickable(enabled = !isAiWorking) { onCreateIt() }
                    .testTag("create_missing_exercise_link")
            )
        }

        Text(
            text = stringResource(
                if (isAiWorking) R.string.routine_ai_creating_message
                else R.string.routine_ask_ai_hint
            ),
            style = MaterialTheme.typography.labelSmall,
            color = if (isAiWorking) ElectricCyan else TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * A sensible first target for a newly added exercise, using its explicit field configuration.
 *
 * The old fixed "3 x 8" gave a Plank a rep target it cannot record. Hold and timed work start at
 * 30s/10min, and distance work at 1 km, so the routine is editable without a zero staring back.
 */
internal fun defaultRoutineItemFor(
    exercise: Exercise,
    weekday: Int,
    defaultRestSeconds: Int = 0
): RoutineExerciseItem {
    val fields = exercise.exerciseFields
    val hold = when {
        ExerciseField.HOLD_SECONDS in fields -> 30
        ExerciseField.TIME_SECONDS in fields -> 600
        else -> 0
    }
    val item = RoutineExerciseItem(
        exerciseId = exercise.id,
        exerciseName = exercise.name,
        exerciseType = exercise.exerciseType,
        category = exercise.category,
        equipment = exercise.equipment,
        targetSets = 3,
        targetReps = if (ExerciseField.REPS in fields) 8 else 0,
        targetHoldSeconds = hold,
        targetDistanceKm = if (ExerciseField.DISTANCE_KM in fields) 1.0 else 0.0,
        restSeconds = defaultRestSeconds.coerceIn(0, 600),
        weekday = weekday
    )
    return item.copy(prescription = RoutineParser.buildPrescription(item))
}

/**
 * Resolves a routine item against the catalog strictly by id first, falling back to name only
 * when the id is absent or unmatched. An earlier name match must never win over a later exact
 * id match when duplicate names exist in the catalog.
 */
private fun resolveExerciseByIdThenName(
    allExercises: List<Exercise>,
    exerciseId: Long,
    exerciseName: String
): Exercise? =
    allExercises.firstOrNull { exerciseId > 0L && it.id == exerciseId }
        ?: allExercises.firstOrNull { it.name.equals(exerciseName, ignoreCase = true) }

/**
 * Exercises to seed the builder with when editing a stored routine. A standalone routine stores
 * weekday 0 on every item, and the week parser lays unnamed entries out one per weekday, so a
 * single workout would reopen scattered across the week. Only JSON that actually carries
 * weekday metadata (or the days-object form) keeps the week layout; anything else is one
 * workout and seeds onto Monday as a single day.
 */
private fun seedItemsForEditing(
    routineJson: String,
    allExercises: List<Exercise>,
    weekStartsOnMonday: Boolean
): List<RoutineExerciseItem> {
    val parsed = RoutineParser.parseExercises(routineJson, allExercises, weekStartsOnMonday)
    if (parsed.map { it.weekday }.distinct().size <= 1) return parsed
    if (hasExplicitWeekdayMetadata(routineJson)) return parsed
    return parsed.map { item ->
        if (item.weekday == Weekday.MONDAY) item else item.copy(weekday = Weekday.MONDAY)
    }
}

private fun hasExplicitWeekdayMetadata(routineJson: String): Boolean {
    val trimmed = routineJson.trim()
    return try {
        when {
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.has("days") || root.optJSONArray("exercises")?.let { items ->
                    (0 until items.length()).any { index ->
                        (items.optJSONObject(index)?.optInt("weekday", 0) ?: 0) in 1..7
                    }
                } == true
            }
            trimmed.startsWith("[") -> {
                val items = JSONArray(trimmed)
                (0 until items.length()).any { index ->
                    val obj = items.optJSONObject(index) ?: return@any false
                    obj.optInt("weekday", 0) in 1..7 || obj.has("day")
                }
            }
            else -> false
        }
    } catch (e: Exception) {
        false
    }
}

/**
 * Display name for a canonical exercise name held in a routine snapshot or a transient banner.
 * Only the visible text is localized: the snapshot keeps its English name for matching, saving and
 * every callback. Entries whose exercise is no longer in the catalogue keep their stored name.
 */
@Composable
private fun localizedExerciseDisplayName(
    canonicalName: String?,
    allExercises: List<Exercise>,
    exerciseId: Long? = null
): String {
    val fallback = canonicalName.orEmpty()
    val translations = LocalExerciseTranslations.current
    val locale = LocalExerciseLocale.current
    val match = remember(exerciseId, canonicalName, allExercises) {
        if (fallback.isBlank()) {
            null
        } else {
            resolveExerciseByIdThenName(allExercises, exerciseId ?: 0L, fallback)
        }
    }
    return if (match != null) {
        ExerciseDisplay.from(match, translations[match.sourceId], locale).name
    } else {
        fallback
    }
}

@Composable
private fun RoutineExerciseNumberBadge(index: Int) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .background(ElectricCyan.copy(alpha = 0.15f), CircleShape)
            .border(1.dp, ElectricCyan, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "#${index + 1}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = ElectricCyan
        )
    }
}

/** The prescribed load, the defaults toggle and the rest badge, shared by both header layouts. */
@Composable
private fun RoutineExerciseBadges(
    showTune: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    loadBadge: Triple<String, Color, String>?,
    restSeconds: Int,
    index: Int,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (showTune) {
            IconButton(
                onClick = onToggleExpanded,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("routine_exercise_defaults_$index")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = stringResource(
                        if (expanded) R.string.routine_hide_defaults_content_desc
                        else R.string.routine_exercise_defaults_content_desc
                    ),
                    tint = if (expanded) ElectricCyan else TextMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        // The load the athlete prescribed, visible without opening anything.
        loadBadge?.let { (text, color, tag) ->
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                color = color.copy(alpha = 0.15f),
                shape = RoundedCornerShape(4.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, color.copy(alpha = 0.4f)
                )
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                        .testTag(tag)
                )
            }
        }
        // The routine's rest default, when there is one. Small badge rather than a
        // field, so the setting is visible without opening anything.
        if (restSeconds > 0) {
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                color = MintGreen.copy(alpha = 0.15f),
                shape = RoundedCornerShape(4.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, MintGreen.copy(alpha = 0.4f)
                )
            ) {
                Text(
                    text = stringResource(R.string.routine_rest_badge, restSeconds),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MintGreen,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                        .testTag("routine_rest_badge_$index")
                )
            }
        }
    }
}

/**
 * Reorder, superset and delete actions. The exercise-level chevron used to sit here, but it opened
 * a panel at the bottom of the card rather than the main-set fields the athlete expects. The
 * main-set rows below are the single edit path now.
 */
@Composable
private fun RoutineExerciseControls(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    showSupersetAction: Boolean,
    isSuperset: Boolean,
    onSuperset: () -> Unit,
    index: Int,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start
) {
    Row(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowUpward,
                contentDescription = stringResource(R.string.routine_move_up_content_desc),
                tint = if (canMoveUp) ElectricCyan else TextMuted.copy(alpha = 0.3f),
                modifier = Modifier.size(16.dp)
            )
        }

        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowDownward,
                contentDescription = stringResource(R.string.routine_move_down_content_desc),
                tint = if (canMoveDown) ElectricCyan else TextMuted.copy(alpha = 0.3f),
                modifier = Modifier.size(16.dp)
            )
        }

        if (showSupersetAction) {
            val supersetContentDescription = stringResource(
                if (isSuperset) R.string.routine_manage_superset_content_desc
                else R.string.routine_link_superset_content_desc
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSuperset) ElectricCyan.copy(alpha = 0.16f)
                        else DarkSurfaceVariant
                    )
                    .border(
                        1.dp,
                        if (isSuperset) ElectricCyan.copy(alpha = 0.65f) else DarkBorder,
                        CircleShape
                    )
                    .clickable(onClick = onSuperset)
                    .semantics {
                        contentDescription = supersetContentDescription
                    }
                    .testTag("routine_superset_$index"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AttachFile,
                    contentDescription = null,
                    tint = if (isSuperset) ElectricCyan else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.routine_remove_exercise_content_desc),
                tint = FireRed.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun SelectedRoutineExerciseRow(
    index: Int,
    item: RoutineExerciseItem,
    unit: WeightUnit,
    expanded: Boolean,
    supportedFields: List<ExerciseField> = emptyList(),
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleExpanded: () -> Unit,
    /** Opens the same read-only exercise sheet the workout uses. */
    onShowDetails: () -> Unit,
    onUpdate: (RoutineExerciseItem) -> Unit,
    onDelete: () -> Unit,
    isSuperset: Boolean = false,
    showSupersetAction: Boolean = true,
    onSuperset: () -> Unit = {},
    effortDisplay: EffortDisplay = EffortDisplay.RIR,
    /** Catalog used only to resolve the localized display name; the item keeps its canonical name. */
    allExercises: List<Exercise> = emptyList(),
    /**
     * A scope that outlives this row (the builder screen's), so a pending animated drop-set
     * removal still lands after the row scrolls out of the lazy list and is disposed.
     */
    externalScope: CoroutineScope? = null
) {
    val rowScope = rememberCoroutineScope()
    val dropScope = externalScope ?: rowScope
    val fields = supportedFields.ifEmpty {
        ExerciseFieldCatalog.defaultsForType(item.exerciseType)
    }
    val fieldLabelContext = LocalContext.current
    val largeText = LocalDensity.current.fontScale >= 1.5f
    // Display-only: resolve the catalog exercise once by id or case-insensitive name so the
    // equipment/category line reads in the athlete's language. The stored item and every
    // callback keep their canonical values.
    val matchedExercise = remember(item.exerciseId, item.exerciseName, allExercises) {
        resolveExerciseByIdThenName(allExercises, item.exerciseId, item.exerciseName)
    }
    val display = if (matchedExercise != null) matchedExercise.localized() else null
    // The one load value that is always visible. Added weight keeps its + prefix and colour;
    // standard-weight work now shows its working load too, instead of leaving the card silent.
    val loadBadge: Triple<String, Color, String>? = when {
        ExerciseField.ADDED_WEIGHT in fields && item.targetAddedWeightKg > 0.0 ->
            Triple(
                stringResource(R.string.routine_added_weight_badge, formatRoutineWeight(item.targetAddedWeightKg, unit), unit.suffix),
                CoralOrange,
                "routine_added_weight_badge_$index"
            )
        ExerciseField.WEIGHT in fields && item.targetWeight > 0.0 ->
            Triple(
                stringResource(R.string.routine_weight_badge, formatRoutineWeight(item.targetWeight, unit), unit.suffix),
                ElectricCyan,
                "routine_weight_badge_$index"
            )
        else -> null
    }
    Card(
        modifier = Modifier
            .testTag("selected_routine_exercise_$index"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Public 5.2.0 header layout: the name gets its own line so long names wrap instead
            // of ellipsizing beside the badges; number, tune, load and rest badges share one
            // row with the move/superset/delete controls at the end; equipment sits below.
            // Vertical gaps are one even rhythm (6dp in the header, 10dp before the quick row).
            Text(
                text = localizedExerciseDisplayName(
                    canonicalName = item.exerciseName,
                    allExercises = allExercises,
                    exerciseId = item.exerciseId
                ),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = TextWhite,
                // Two lines at 1x, three at 1.5x+: never ellipsize a readable name.
                maxLines = if (largeText) 3 else 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onShowDetails() }
                    .testTag("routine_exercise_name_$index")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoutineExerciseNumberBadge(index = index)
                Spacer(modifier = Modifier.width(6.dp))
                RoutineExerciseBadges(
                    showTune = true,
                    expanded = expanded,
                    onToggleExpanded = onToggleExpanded,
                    loadBadge = loadBadge,
                    restSeconds = item.restSeconds,
                    index = index,
                    modifier = Modifier.weight(1f)
                )
                RoutineExerciseControls(
                    canMoveUp = canMoveUp,
                    canMoveDown = canMoveDown,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    showSupersetAction = showSupersetAction,
                    isSuperset = isSuperset,
                    onSuperset = onSuperset,
                    index = index,
                    onDelete = onDelete,
                    horizontalArrangement = Arrangement.End
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = listOf(
                    display?.equipment ?: item.equipment,
                    display?.category ?: item.category
                ).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Compact target row. It shows Sets plus the exercise's first meaningful field.
            // Every other supported field lives in SET DEFAULTS & DROP SETS below, so a Plank is
            // never offered a Reps control it does not support.
            val quickField = if (ExerciseField.REPS in fields) {
                ExerciseField.REPS
            } else {
                fields.firstOrNull()
            }
            // Writes the exercise-level default only. Explicit per-set defaults and drop sets
            // are deliberate progressions (a pyramid, a drop ladder): sets with an explicit
            // entry keep their own value (per-set values win), sets without one inherit this.
            fun updateQuickField(field: ExerciseField, newValue: Double) {
                val updated = ExerciseFieldValues.write(item, field, newValue)
                onUpdate(updated.copy(prescription = RoutineParser.buildPrescription(updated)))
            }
            @Composable
            fun SetsControl(modifier: Modifier = Modifier) {
                Row(
                    modifier = modifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.routine_sets_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    RoutineCompactStepper(
                        value = item.targetSets.toString(),
                        fieldLabel = stringResource(R.string.routine_sets_label),
                        onMinus = {
                            if (item.targetSets > 1) {
                                val nextSets = item.targetSets - 1
                                val updated = item.copy(
                                    targetSets = nextSets,
                                    dropSets = item.dropSets.filter { it.mainSetIndex <= nextSets },
                                    mainSetDefaults = item.mainSetDefaults.filter {
                                        it.mainSetIndex <= nextSets
                                    }
                                )
                                onUpdate(
                                    updated.copy(
                                        prescription = RoutineParser.buildPrescription(updated)
                                    )
                                )
                            }
                        },
                        onPlus = {
                            if (item.targetSets < 10) {
                                val updated = item.copy(targetSets = item.targetSets + 1)
                                onUpdate(
                                    updated.copy(
                                        prescription = RoutineParser.buildPrescription(updated)
                                    )
                                )
                            }
                        }
                    )
                }
            }

            @Composable
            fun QuickFieldControl(field: ExerciseField, modifier: Modifier = Modifier) {
                val value = ExerciseFieldValues.read(item, field)
                Row(
                    modifier = modifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ExerciseFieldCatalog.shortLabel(fieldLabelContext, field, unit),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        // At 1.5x+ the row is full width, so the long label must not be ellipsized.
                        maxLines = if (largeText) 2 else 1,
                        overflow = if (largeText) TextOverflow.Clip else TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    RoutineCompactStepper(
                        value = routineFieldValueText(value, field, unit),
                        fieldLabel = ExerciseFieldCatalog.shortLabel(fieldLabelContext, field, unit),
                        onMinus = {
                            updateQuickField(
                                field,
                                stepRoutineValue(value, field, -1, unit)
                            )
                        },
                        onPlus = {
                            updateQuickField(
                                field,
                                stepRoutineValue(value, field, 1, unit)
                            )
                        }
                    )
                }
            }

            val quickRowModifier = Modifier
                .fillMaxWidth()
                .background(DarkBg, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
            if (largeText) {
                // Two weight(1f) halves ellipsize "Wiederholungen" at 2x; give each row the full card.
                Column(
                    modifier = quickRowModifier,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SetsControl(modifier = Modifier.fillMaxWidth())
                    quickField?.let { field ->
                        QuickFieldControl(field = field, modifier = Modifier.fillMaxWidth())
                    }
                }
            } else {
                Row(
                    modifier = quickRowModifier,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SetsControl(modifier = Modifier.weight(1f))
                    quickField?.let { field ->
                        QuickFieldControl(field = field, modifier = Modifier.weight(1f))
                    }
                }
            }

            val repBased = ExerciseField.REPS in fields
            // Undo returns to the target that was persisted when this editor row opened. The slot
            // is always measured so the outlined field never shifts when the icon appears.
            val initialEffort = remember(item.exerciseId) { item.targetEffortRpe }
            val effortChanged = item.targetEffortRpe != initialEffort
            @Composable
            fun EffortStepper() {
                Row(
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .background(DarkSurface, RoundedCornerShape(6.dp))
                        .border(1.dp, DarkBorder, RoundedCornerShape(6.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(DarkSurface)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.routine_stepper_decrease, effortDisplay.name)
                            ) {
                                onUpdate(
                                    item.copy(
                                        targetEffortRpe = EffortScale.step(
                                            item.targetEffortRpe,
                                            effortDisplay,
                                            repBased,
                                            -1
                                        )
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "−",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                    }
                    Text(
                        text = EffortScale.labelForTarget(
                            fieldLabelContext,
                            item.targetEffortRpe,
                            effortDisplay,
                            repBased
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (item.targetEffortRpe == null) TextMuted else ElectricCyan,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        // The state token ("None", "8.5 RPE", ...) must not be clipped at 2x.
                        modifier = Modifier
                            .widthIn(min = if (largeText) 72.dp else 48.dp)
                            .padding(horizontal = if (largeText) 4.dp else 0.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(DarkSurface)
                            .clickable {
                                onUpdate(
                                    item.copy(
                                        targetEffortRpe = EffortScale.step(
                                            item.targetEffortRpe,
                                            effortDisplay,
                                            repBased,
                                            1
                                        )
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                    }
                }
            }

            @Composable
            fun EffortUndoSlot() {
                Box(
                    modifier = Modifier.sizeIn(minWidth = 32.dp, minHeight = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (effortChanged) {
                        IconButton(
                            onClick = { onUpdate(item.copy(targetEffortRpe = initialEffort)) },
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("routine_target_effort_undo")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.routine_undo_effort_content_desc),
                                tint = TextMuted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            val effortRowModifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .heightIn(min = 42.dp)
                .background(DarkBg, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
            if (largeText) {
                // "Zielanstrengung" wraps mid-word when it shares the line with the stepper at 2x.
                Column(modifier = effortRowModifier) {
                    Text(
                        text = stringResource(R.string.routine_target_effort_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EffortStepper()
                        EffortUndoSlot()
                    }
                }
            } else {
                Row(
                    modifier = effortRowModifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.routine_target_effort_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    EffortStepper()
                    EffortUndoSlot()
                }
            }

            RoutineDropSetsSection(
                item = item,
                unit = unit,
                fields = fields,
                onUpdate = onUpdate,
                scope = dropScope
            )

            // Exercise defaults for all sets, opened by the tune button in the header: every
            // field that is not already the inline quick field, as compact stepper rows in
            // one uniform style for every exercise, plus rest. These write the exercise-level
            // item only, so explicit per-set values keep winning in the set-defaults panels.
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .background(DarkBg, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    fields.filter { it != quickField }.forEach { field ->
                        RoutineFieldStepper(
                            field = field,
                            value = ExerciseFieldValues.read(item, field),
                            unit = unit,
                            onMinus = {
                                val updated = ExerciseFieldValues.write(
                                    item, field,
                                    stepRoutineValue(ExerciseFieldValues.read(item, field), field, -1, unit)
                                )
                                onUpdate(updated.copy(prescription = RoutineParser.buildPrescription(updated)))
                            },
                            onPlus = {
                                val updated = ExerciseFieldValues.write(
                                    item, field,
                                    stepRoutineValue(ExerciseFieldValues.read(item, field), field, 1, unit)
                                )
                                onUpdate(updated.copy(prescription = RoutineParser.buildPrescription(updated)))
                            }
                        )
                    }
                    RoutineRestStepper(
                        restSeconds = item.restSeconds,
                        onMinus = {
                            onUpdate(
                                item.copy(
                                    restSeconds = if (item.restSeconds <= 0) 0 else {
                                        (item.restSeconds - 15).coerceAtLeast(0)
                                    }
                                )
                            )
                        },
                        onPlus = {
                            onUpdate(
                                item.copy(
                                    restSeconds = (if (item.restSeconds <= 0) 30 else item.restSeconds + 15).coerceAtMost(600)
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
/**
 * Drop-set configuration for one routine exercise.
 *
 * Every main set has its own branch and its own children. The values are copied from the parent
 * when a child is created, never shared, so editing child 2 cannot move child 1 or the parent.
 * Numbers are local to the main set (`mainSetIndex`, `dropIndex`) and are renumbered on removal.
 */
@Composable
private fun RoutineDropSetsSection(
    item: RoutineExerciseItem,
    unit: WeightUnit,
    fields: List<ExerciseField>,
    onUpdate: (RoutineExerciseItem) -> Unit,
    scope: CoroutineScope
) {
    val drops = item.dropSets
    val knownKeys = remember(item.exerciseId) {
        drops.map { "${it.mainSetIndex}:${it.dropIndex}" }.toMutableSet()
    }
    // Latest values for the delayed removal below: reading the parameters captured at tap
    // time would write a stale snapshot back over edits made during the animation.
    val latestItem by rememberUpdatedState(item)
    val latestOnUpdate by rememberUpdatedState(onUpdate)
    var removingKeys by remember(item.exerciseId) { mutableStateOf<Set<String>>(emptySet()) }
    // The section header row above toggles this whole list (all sets at once); each main
    // set row then keeps its own disclosure for its fields panel.
    var expanded by rememberSaveable(item.exerciseId) { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "routine_drop_section_arrow_${item.exerciseId}"
    )
    // Per-set values win: each panel edits defaultForMainSet(index), which returns the
    // explicit per-set default when one is present and the exercise-level target otherwise.
    // Within the dropdown each main set keeps its own disclosure: tapping its row expands
    // its fields panel (the per-set dropdown), exactly as before the tune button existed.
    var expandedMainSet by rememberSaveable(item.exerciseId) { mutableIntStateOf(0) }
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val dropCountText = if (drops.isEmpty()) {
        stringResource(R.string.routine_main_sets_label)
    } else {
        pluralStringResource(R.plurals.routine_drop_set_count, drops.size, drops.size)
    }
    val dropCountColor = if (drops.isEmpty()) TextMuted else ElectricCyan.copy(alpha = 0.85f)

    fun removeDropAnimated(target: RoutineDropSet) {
        val key = "${target.mainSetIndex}:${target.dropIndex}"
        removingKeys = removingKeys + key
        scope.launch {
            delay(190)
            knownKeys.remove(key)
            // Apply against the item as it stands now, not the snapshot captured at tap time,
            // so edits made during the animation survive and a second rapid removal filters
            // the already-updated list instead of resurrecting the first removed drop.
            val remaining = latestItem.dropSets
                .filterNot {
                    it.mainSetIndex == target.mainSetIndex && it.dropIndex == target.dropIndex
                }
                .map { drop ->
                    if (drop.mainSetIndex == target.mainSetIndex && drop.dropIndex > target.dropIndex) {
                        drop.copy(dropIndex = drop.dropIndex - 1)
                    } else {
                        drop
                    }
                }
            latestOnUpdate(latestItem.copy(dropSets = remaining))
            removingKeys = removingKeys - key
        }
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 3.dp)
                .testTag("routine_drop_section_toggle_${item.exerciseId}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (largeText) {
                // Long localized titles (e.g. Italian) need their own line at large text;
                // sharing the row with the count collapsed them into each other.
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.routine_set_defaults_section),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        dropCountText,
                        style = MaterialTheme.typography.labelSmall,
                        color = dropCountColor,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            } else {
                Text(
                    stringResource(R.string.routine_set_defaults_section),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    dropCountText,
                    style = MaterialTheme.typography.labelSmall,
                    color = dropCountColor,
                    maxLines = 2,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = stringResource(
                    if (expanded) R.string.routine_collapse_defaults_content_desc
                    else R.string.routine_expand_defaults_content_desc
                ),
                tint = ElectricCyan,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(arrowRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(280), expandFrom = Alignment.Top) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(120))
        ) {
            Column {
                Spacer(modifier = Modifier.height(4.dp))

                for (mainSetIndex in 1..item.targetSets) {
                    val mainDefault = item.defaultForMainSet(mainSetIndex)
                    val children = drops
                        .filter { it.mainSetIndex == mainSetIndex }
                        .sortedBy { it.dropIndex }
                    val mainExpanded = expandedMainSet == mainSetIndex

                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Continue the branch gutter through the main-set fields panel. The line
                        // starts inside the numbered circle (which paints over it) and runs to the
                        // bottom of the expanded panel, so it still connects to the drop set even
                        // when both disclosures are open.
                        if (children.isNotEmpty()) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawLine(
                                    color = Color(0xFF33556A),
                                    start = Offset(14.dp.toPx(), 20.dp.toPx()),
                                    end = Offset(14.dp.toPx(), size.height),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable {
                                        expandedMainSet = if (mainExpanded) 0 else mainSetIndex
                                    }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // The leading column is exactly the branch gutter width. The
                                // circle is centred in it and the connector draws at its centre,
                                // so the branch grows straight out of the number.
                                Box(
                                    modifier = Modifier.width(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(DarkBg, CircleShape)
                                            .border(1.dp, DarkBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            mainSetIndex.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = TextWhite
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        stringResource(R.string.routine_main_set_label, mainSetIndex),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = TextWhite
                                    )
                                    Text(
                                        routineFieldSummary(mainDefault, fields, unit),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = stringResource(
                                        if (mainExpanded) R.string.routine_collapse_main_set_content_desc
                                        else R.string.routine_edit_main_set_content_desc
                                    ),
                                    tint = if (mainExpanded) ElectricCyan else TextMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .rotate(if (mainExpanded) 180f else 0f)
                                )
                            }

                            AnimatedVisibility(
                                visible = mainExpanded,
                                enter = expandVertically(tween(240)) + fadeIn(tween(140)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(100))
                            ) {
                                RoutineMainSetDefaultsPanel(
                                    mainSet = mainDefault,
                                    fields = fields,
                                    unit = unit,
                                    onUpdate = { updated -> onUpdate(item.withMainSetDefault(updated)) }
                                )
                            }
                        }
                    }

                    if (children.isNotEmpty()) {
                        DropSetBranchLeadIn(
                            width = 28.dp,
                            gutter = 14.dp,
                            modifier = Modifier.height(5.dp)
                        )
                    }
                    children.forEachIndexed { childIndex, drop ->
                        val key = "${drop.mainSetIndex}:${drop.dropIndex}"
                        val animateIn = knownKeys.add(key)
                        key(key) {
                            // The arm must meet the drop-set number, not the middle of the card.
                            // The card reports the vertical centre of its header row, so opening
                            // the dropdown grows the card downwards while the arm stays on D1.
                            var headerAnchorY by remember(key) { mutableFloatStateOf(0f) }
                            // Box overlay instead of IntrinsicSize: the card contains
                            // AnimatedVisibility, which cannot answer intrinsic measurements.
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val gutterX = 14.dp.toPx()
                                    val armEnd = 28.dp.toPx()
                                    val anchorY = if (headerAnchorY > 0f) {
                                        headerAnchorY
                                    } else {
                                        size.height / 2f
                                    }
                                    drawLine(
                                        color = Color(0xFF33556A),
                                        start = Offset(gutterX, 0f),
                                        end = Offset(
                                            gutterX,
                                            if (childIndex == children.lastIndex) anchorY else size.height
                                        ),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                    drawLine(
                                        color = Color(0xFF33556A),
                                        start = Offset(gutterX, anchorY),
                                        end = Offset(armEnd, anchorY),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                }
                                DropSetRowVisibility(
                                    visible = key !in removingKeys,
                                    modifier = Modifier.padding(
                                        start = 28.dp,
                                        bottom = if (childIndex == children.lastIndex) 4.dp else 6.dp
                                    )
                                ) {
                                    RoutineDropSetCard(
                                        drop = drop,
                                        unit = unit,
                                        fields = fields,
                                        animateIn = animateIn,
                                        onUpdate = { updated ->
                                            onUpdate(
                                                item.copy(
                                                    dropSets = drops.map {
                                                        if (it.mainSetIndex == drop.mainSetIndex &&
                                                            it.dropIndex == drop.dropIndex
                                                        ) {
                                                            updated
                                                        } else {
                                                            it
                                                        }
                                                    }
                                                )
                                            )
                                        },
                                        onRemove = { removeDropAnimated(drop) },
                                        modifier = Modifier.fillMaxWidth(),
                                        onHeaderAnchorYChanged = { headerAnchorY = it }
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp, bottom = 5.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val nextIndex = (children.maxOfOrNull { it.dropIndex } ?: 0) + 1
                                onUpdate(
                                    item.copy(
                                        dropSets = drops + RoutineDropSet(
                                            mainSetIndex = mainSetIndex,
                                            dropIndex = nextIndex,
                                            targetReps = mainDefault.targetReps,
                                            targetHoldSeconds = mainDefault.targetHoldSeconds,
                                            targetWeight = mainDefault.targetWeight,
                                            targetAddedWeightKg = mainDefault.targetAddedWeightKg,
                                            targetDistanceKm = mainDefault.targetDistanceKm,
                                            restSeconds = mainDefault.restSeconds
                                        )
                                    )
                                )
                            }
                            .testTag("routine_add_drop_${item.exerciseId}_$mainSetIndex"),
                        color = DarkBg,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            ElectricCyan.copy(alpha = 0.30f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = ElectricCyan.copy(alpha = 0.9f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                stringResource(R.string.routine_add_drop_set_button),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ElectricCyan.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineMainSetDefaultsPanel(
    mainSet: RoutineMainSetDefault,
    fields: List<ExerciseField>,
    unit: WeightUnit,
    onUpdate: (RoutineMainSetDefault) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Both the main-set and drop-set panels start at the branch gutter (28dp) and reach
            // the card's right edge, so their outer widths match exactly.
            .padding(start = 28.dp, bottom = 5.dp)
            .background(DarkBg, RoundedCornerShape(9.dp))
            .border(1.dp, DarkBorder.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        fields.forEach { field ->
            RoutineFieldStepper(
                field = field,
                value = ExerciseFieldValues.read(mainSet, field),
                unit = unit,
                onMinus = {
                    onUpdate(
                        ExerciseFieldValues.write(
                            mainSet,
                            field,
                            stepRoutineValue(ExerciseFieldValues.read(mainSet, field), field, -1, unit)
                        )
                    )
                },
                onPlus = {
                    onUpdate(
                        ExerciseFieldValues.write(
                            mainSet,
                            field,
                            stepRoutineValue(ExerciseFieldValues.read(mainSet, field), field, 1, unit)
                        )
                    )
                }
            )
        }
        RoutineRestStepper(
            restSeconds = mainSet.restSeconds,
            onMinus = {
                onUpdate(
                    mainSet.copy(
                        restSeconds = if (mainSet.restSeconds <= 0) 0 else {
                            (mainSet.restSeconds - 15).coerceAtLeast(0)
                        }
                    )
                )
            },
            onPlus = {
                onUpdate(
                    mainSet.copy(
                        restSeconds = if (mainSet.restSeconds <= 0) 30 else {
                            (mainSet.restSeconds + 15).coerceAtMost(600)
                        }
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RoutineDropSetCard(
    drop: RoutineDropSet,
    unit: WeightUnit,
    fields: List<ExerciseField>,
    animateIn: Boolean,
    onUpdate: (RoutineDropSet) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onHeaderAnchorYChanged: (Float) -> Unit = {}
) {
    // Within the tune dropdown each drop set keeps its own disclosure: tapping its
    // header expands its fields (the per-set dropdown), as before.
    // The card is disposed with its parent exercise when the routine list scrolls it away.
    // Saving the expanded flag keeps the athlete's choice: closing a drop set must stay closed.
    var expanded by rememberSaveable(drop.mainSetIndex, drop.dropIndex) { mutableStateOf(false) }
    val state = remember { MutableTransitionState(!animateIn) }
    LaunchedEffect(animateIn) { if (animateIn) state.targetState = true }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "routine_drop_arrow_${drop.mainSetIndex}_${drop.dropIndex}"
    )
    AnimatedVisibility(
        visibleState = state,
        modifier = modifier,
        enter = expandVertically(tween(280), expandFrom = Alignment.Top) +
            slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(160)),
        exit = shrinkVertically(tween(160)) + fadeOut(tween(100))
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("routine_drop_${drop.mainSetIndex}_${drop.dropIndex}"),
            color = DarkBg,
            shape = RoundedCornerShape(9.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.24f))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { onHeaderAnchorYChanged(it.height / 2f) }
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(ElectricCyan.copy(alpha = 0.12f), CircleShape)
                            .border(1.dp, ElectricCyan.copy(alpha = 0.6f), CircleShape)
                            .clickable { expanded = !expanded },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "D${drop.dropIndex}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp
                            ),
                            color = ElectricCyan
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.routine_drop_set_label, drop.dropIndex),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            routineFieldSummary(drop, fields, unit),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("routine_drop_remove_${drop.mainSetIndex}_${drop.dropIndex}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.routine_remove_drop_set_content_desc),
                            tint = FireRed.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(
                                if (expanded) R.string.routine_collapse_drop_set_content_desc
                                else R.string.routine_expand_drop_set_content_desc
                            ),
                            tint = ElectricCyan,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(arrowRotation)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(tween(220)) + fadeIn(tween(140)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(100))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        HorizontalDivider(color = DarkBorder.copy(alpha = 0.6f))
                        fields.forEach { field ->
                            RoutineFieldStepper(
                                field = field,
                                value = ExerciseFieldValues.read(drop, field),
                                unit = unit,
                                onMinus = {
                                    onUpdate(
                                        ExerciseFieldValues.write(
                                            drop,
                                            field,
                                            stepRoutineValue(
                                                ExerciseFieldValues.read(drop, field),
                                                field,
                                                -1,
                                                unit
                                            )
                                        )
                                    )
                                },
                                onPlus = {
                                    onUpdate(
                                        ExerciseFieldValues.write(
                                            drop,
                                            field,
                                            stepRoutineValue(
                                                ExerciseFieldValues.read(drop, field),
                                                field,
                                                1,
                                                unit
                                            )
                                        )
                                    )
                                }
                            )
                        }
                        RoutineRestStepper(
                            restSeconds = drop.restSeconds,
                            onMinus = {
                                onUpdate(
                                    drop.copy(
                                        restSeconds = if (drop.restSeconds <= 0) 0 else {
                                            (drop.restSeconds - 15).coerceAtLeast(0)
                                        }
                                    )
                                )
                            },
                            onPlus = {
                                onUpdate(
                                    drop.copy(
                                        restSeconds = if (drop.restSeconds <= 0) 30 else {
                                            (drop.restSeconds + 15).coerceAtMost(600)
                                        }
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineFieldStepper(
    field: ExerciseField,
    value: Double,
    unit: WeightUnit,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val fieldLabelContext = LocalContext.current
    RoutineDropStepper(
        label = ExerciseFieldCatalog.shortLabel(fieldLabelContext, field, unit),
        value = routineFieldValueText(value, field, unit),
        onMinus = onMinus,
        onPlus = onPlus,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun routineFieldValueText(value: Double, field: ExerciseField, unit: WeightUnit): String =
    when (field) {
        ExerciseField.REPS -> value.toInt().toString()
        ExerciseField.WEIGHT -> formatRoutineWeight(value, unit)
        ExerciseField.ADDED_WEIGHT -> formatRoutineWeight(value, unit)
        ExerciseField.HOLD_SECONDS -> stringResource(R.string.routine_value_seconds, value.toInt())
        ExerciseField.TIME_SECONDS -> {
            val minutes = value / 60.0
            if (minutes % 1.0 == 0.0) stringResource(R.string.routine_value_minutes, minutes.toInt())
            else stringResource(R.string.routine_value_minutes_decimal, minutes)
        }
        ExerciseField.DISTANCE_KM -> DistanceFormat.format(value, unit) + " " + DistanceFormat.suffixFor(unit)
    }

@Composable
private fun routineFieldSummary(
    mainSet: RoutineMainSetDefault,
    fields: List<ExerciseField>,
    unit: WeightUnit
): String = fields.mapNotNull { field ->
    val value = ExerciseFieldValues.read(mainSet, field)
    if (value <= 0.0) null else routineFieldValueText(value, field, unit)
}.joinToString(" · ").ifBlank { stringResource(R.string.routine_no_defaults) }

@Composable
private fun routineFieldSummary(
    drop: RoutineDropSet,
    fields: List<ExerciseField>,
    unit: WeightUnit
): String = fields.mapNotNull { field ->
    val value = ExerciseFieldValues.read(drop, field)
    if (value <= 0.0) null else routineFieldValueText(value, field, unit)
}.joinToString(" · ").ifBlank { stringResource(R.string.routine_no_defaults) }

private fun stepRoutineValue(
    current: Double,
    field: ExerciseField,
    direction: Int,
    unit: WeightUnit
): Double = when (field) {
    ExerciseField.REPS -> (current + direction).coerceAtLeast(0.0)
    ExerciseField.WEIGHT,
    ExerciseField.ADDED_WEIGHT -> (current + direction * 2.5).coerceAtLeast(0.0)
    ExerciseField.HOLD_SECONDS -> (current + direction * 5.0).coerceAtLeast(0.0)
    ExerciseField.TIME_SECONDS -> (current + direction * 60.0).coerceAtLeast(0.0)
    ExerciseField.DISTANCE_KM -> {
        val step = if (unit == WeightUnit.LB) 0.1 / 0.621371 else 0.1
        (current + direction * step).coerceAtLeast(0.0)
    }
}

@Composable
private fun RoutineCompactStepper(
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    fieldLabel: String? = null
) {
    val decreaseLabel = stringResource(R.string.routine_stepper_decrease, fieldLabel ?: value)
    val increaseLabel = stringResource(R.string.routine_stepper_increase, fieldLabel ?: value)
    Row(
        modifier = Modifier
            .background(DarkSurface, RoundedCornerShape(6.dp))
            .border(1.dp, DarkBorder, RoundedCornerShape(6.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onMinus,
            modifier = Modifier.size(28.dp)
                .semantics { contentDescription = decreaseLabel }
        ) {
            Text("-", color = TextWhite, fontWeight = FontWeight.Bold)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = TextWhite,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 40.dp).padding(horizontal = 4.dp)
        )
        IconButton(
            onClick = onPlus,
            modifier = Modifier.size(28.dp)
                .semantics { contentDescription = increaseLabel }
        ) {
            Text("+", color = TextWhite, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RoutineRestStepper(
    restSeconds: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val restFieldLabel = stringResource(R.string.routine_rest_day_label)
    val restDecreaseLabel = stringResource(R.string.routine_stepper_decrease, restFieldLabel)
    val restIncreaseLabel = stringResource(R.string.routine_stepper_increase, restFieldLabel)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            restFieldLabel,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier
                .background(DarkSurface, RoundedCornerShape(6.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(6.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMinus,
                modifier = Modifier.size(26.dp)
                    .semantics { contentDescription = restDecreaseLabel }
            ) {
                Text("-", color = TextWhite, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier.width(58.dp),
                contentAlignment = Alignment.Center
            ) {
                if (restSeconds > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            restSeconds.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            stringResource(R.string.routine_seconds_unit),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                } else {
                    Text(
                        stringResource(R.string.routine_off_label),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMuted
                    )
                }
            }
            IconButton(
                onClick = onPlus,
                modifier = Modifier.size(26.dp)
                    .semantics { contentDescription = restIncreaseLabel }
            ) {
                Text("+", color = TextWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RoutineDropStepper(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier
                .background(DarkSurface, RoundedCornerShape(6.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(6.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val decreaseLabel = stringResource(R.string.routine_stepper_decrease, label)
            val increaseLabel = stringResource(R.string.routine_stepper_increase, label)
            IconButton(
                onClick = onMinus,
                modifier = Modifier.size(26.dp)
                    .semantics { contentDescription = decreaseLabel }
            ) {
                Text("-", color = TextWhite, fontWeight = FontWeight.Bold)
            }
            Text(
                value,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TextWhite,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(62.dp)
            )
            IconButton(
                onClick = onPlus,
                modifier = Modifier.size(26.dp)
                    .semantics { contentDescription = increaseLabel }
            ) {
                Text("+", color = TextWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Formats a weight for the small badge on a routine row.
 *
 * In the unit the athlete reads, like everywhere else, and without a trailing zero so the badge
 * stays narrow enough for the name next to it.
 */
private fun formatRoutineWeight(kg: Double, unit: WeightUnit): String {
    val value = WeightConversion.fromKg(kg, unit)
    return if (value % 1.0 == 0.0) "${value.toInt()}" else "%.1f".format(value)
}
