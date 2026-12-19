/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.activity.compose.BackHandler
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardOptions
import com.example.R
import com.example.data.localization.localized
import com.example.data.model.Exercise
import com.example.data.model.PlanGoals
import com.example.data.model.EffortDisplay
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.SupersetRules
import com.example.data.model.RoutineParser
import com.example.data.model.sanitizedFor
import com.example.data.model.SavedRoutine
import com.example.data.model.ScheduleDaySlot
import com.example.data.model.SchedulePlan
import com.example.data.model.ScheduleTemplate
import com.example.data.model.ScheduleTemplates
import com.example.data.model.Weekday
import com.example.data.model.WeightUnit
import com.example.ui.components.AnimatedDropdownField
import com.example.ui.components.CustomExerciseDialog
import com.example.ui.components.dialogs.ExerciseDetailDialog
import com.example.ui.components.ExerciseEditorDialog
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintGreen
import com.example.ui.theme.OnAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.example.ui.components.dialogs.AssignRoutineDialog
import com.example.ui.components.dialogs.ConfirmDeleteDialog
import com.example.ui.components.dialogs.CustomExerciseDuplicateDialog
import com.example.ui.components.dialogs.CustomExerciseErrorDialog
import com.example.ui.components.dialogs.PlanSaveErrorDialog
import com.example.ui.components.dialogs.PlanUnsavedChangesDialog
import com.example.ui.components.dialogs.ScheduleInfoDialog
import com.example.ui.components.dialogs.StartScheduleDialog
import com.example.ui.components.dialogs.SupersetEditorDialog

private data class PlanEditorTarget(val routine: SavedRoutine?)

// Saveable (25-003): the editor target must survive process death, so the routine is
// flattened field-by-field like the start-day picker's saver, plus a marker for a
// brand-new routine (target present, routine null) versus no editor at all.
private const val PLAN_EDITOR_NEW_MARKER = "plan-editor:new"
private const val PLAN_EDITOR_EXISTING_MARKER = "plan-editor:existing"

private val planSavedRoutineSaver = listSaver<SavedRoutine?, Any>(
    save = { routine ->
        if (routine == null) {
            emptyList()
        } else {
            listOf<Any>(
                routine.id, routine.name, routine.description, routine.daysPerWeek,
                routine.goal, routine.exercisesJson, routine.createdAt,
                routine.scheduleVersion, routine.modelVersion
            )
        }
    },
    restore = { saved ->
        if (saved.isEmpty()) {
            null
        } else {
            SavedRoutine(
                id = saved[0] as Long,
                name = saved[1] as String,
                description = saved[2] as String,
                daysPerWeek = saved[3] as Int,
                goal = saved[4] as String,
                exercisesJson = saved[5] as String,
                createdAt = saved[6] as Long,
                scheduleVersion = saved[7] as Int,
                modelVersion = saved[8] as Int
            )
        }
    }
)

private val planEditorTargetSaver = listSaver<PlanEditorTarget?, Any>(
    save = { target ->
        when {
            target == null -> emptyList()
            target.routine == null -> listOf<Any>(PLAN_EDITOR_NEW_MARKER)
            else -> listOf<Any>(
                PLAN_EDITOR_EXISTING_MARKER,
                target.routine.id, target.routine.name, target.routine.description,
                target.routine.daysPerWeek, target.routine.goal, target.routine.exercisesJson,
                target.routine.createdAt, target.routine.scheduleVersion, target.routine.modelVersion
            )
        }
    },
    restore = { saved ->
        when {
            saved.isEmpty() -> null
            saved[0] == PLAN_EDITOR_NEW_MARKER -> PlanEditorTarget(routine = null)
            else -> PlanEditorTarget(
                routine = SavedRoutine(
                    id = saved[1] as Long,
                    name = saved[2] as String,
                    description = saved[3] as String,
                    daysPerWeek = saved[4] as Int,
                    goal = saved[5] as String,
                    exercisesJson = saved[6] as String,
                    createdAt = saved[7] as Long,
                    scheduleVersion = saved[8] as Int,
                    modelVersion = saved[9] as Int
                )
            )
        }
    }
)

private val planAssignmentSaver = listSaver<Pair<Long, Int>?, Any>(
    save = { pair ->
        if (pair == null) emptyList() else listOf<Any>(pair.first, pair.second)
    },
    restore = { saved ->
        if (saved.isEmpty()) null else (saved[0] as Long) to (saved[1] as Int)
    }
)

/** Whole routine-items list as one serialized chunk (25-003), so superset pairs survive restore. */
private val routineItemsSaver = listSaver<List<RoutineExerciseItem>, Any>(
    save = { items ->
        listOf<Any>(
            runCatching { RoutineParser.serializeExercises(items) }.getOrDefault("[]")
        )
    },
    restore = { saved ->
        runCatching {
            RoutineParser.parseSingleWorkout(saved.firstOrNull() as? String ?: "[]", emptyList())
        }.getOrDefault(emptyList())
    }
)

/** Id-first lookup (25-007): a name-first match opens the wrong row for duplicate catalog names. */
private fun exerciseForItem(allExercises: List<Exercise>, item: RoutineExerciseItem): Exercise? =
    allExercises.firstOrNull { item.exerciseId > 0L && it.id == item.exerciseId }
        ?: allExercises.firstOrNull { it.name.equals(item.exerciseName, ignoreCase = true) }

@Composable
fun PlanScreen(
    viewModel: MainViewModel,
    onLaunchRoutine: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPage by rememberSaveable { mutableStateOf(0) }
    var editorTarget by rememberSaveable(stateSaver = planEditorTargetSaver) { mutableStateOf<PlanEditorTarget?>(null) }
    var lastEditorTarget by remember { mutableStateOf<PlanEditorTarget?>(null) }
    var createRoutineForAssignment by rememberSaveable(stateSaver = planAssignmentSaver) { mutableStateOf<Pair<Long, Int>?>(null) }
    var pendingAssignment by rememberSaveable(stateSaver = planAssignmentSaver) { mutableStateOf<Pair<Long, Int>?>(null) }
    val pages = listOf(
        stringResource(R.string.plan_tab_schedules),
        stringResource(R.string.plan_tab_routines)
    )
    // Stable, non-localizable tag parts: testTags must not change with the selected language.
    val pageTags = listOf("schedules", "routines")
    val routinesListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val schedulesListState = androidx.compose.foundation.lazy.rememberLazyListState()

    androidx.compose.runtime.LaunchedEffect(editorTarget) {
        if (editorTarget != null) lastEditorTarget = editorTarget
    }

    Box(modifier = modifier.fillMaxSize().background(DarkBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            PlanSelector(
                pages = pages,
                pageTags = pageTags,
                selected = selectedPage,
                onSelected = { selectedPage = it }
            )
            when (selectedPage) {
                0 -> SchedulesPage(
                    viewModel = viewModel,
                    onOpenRoutines = { selectedPage = 1 },
                    onCreateRoutineForAssignment = { scheduleId, weekday ->
                        createRoutineForAssignment = scheduleId to weekday
                        editorTarget = PlanEditorTarget(routine = null)
                    },
                    pendingAssignment = pendingAssignment,
                    onConsumePendingAssignment = { pendingAssignment = null },
                    listState = schedulesListState
                )
                else -> RoutinesPage(
                    viewModel = viewModel,
                    onCreate = { editorTarget = PlanEditorTarget(routine = null) },
                    onEdit = { editorTarget = PlanEditorTarget(routine = it) },
                    onLaunchRoutine = onLaunchRoutine,
                    listState = routinesListState
                )
            }
        }

        AnimatedVisibility(
            visible = editorTarget != null,
            enter = slideInHorizontally(
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                initialOffsetX = { it }
            ) + fadeIn(tween(180)),
            exit = fadeOut(tween(260)) +
                slideOutHorizontally(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    targetOffsetX = { it / 8 }
                )
        ) {
            val target = editorTarget ?: lastEditorTarget
            if (target != null) {
                RoutineEditorScreen(
                    viewModel = viewModel,
                    routine = target.routine,
                    onDismiss = {
                        editorTarget = null
                        createRoutineForAssignment = null
                    },
                    onSaved = {
                        val assignment = createRoutineForAssignment
                        editorTarget = null
                        createRoutineForAssignment = null
                        if (assignment != null) {
                            pendingAssignment = assignment
                            selectedPage = 0
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun PlanSelector(
    pages: List<String>,
    pageTags: List<String>,
    selected: Int,
    onSelected: (Int) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurface)
            .border(1.dp, DarkBorder, RoundedCornerShape(0.dp))
            .testTag("plan_selector")
    ) {
        val tabWidth = maxWidth / pages.size
        val underlineWidth = tabWidth * 0.55f
        val underlineOffset by animateDpAsState(
            targetValue = tabWidth * selected.toFloat() + (tabWidth - underlineWidth) / 2,
            animationSpec = tween(300, easing = FastOutSlowInEasing),
            label = "plan_selector_offset"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            pages.forEachIndexed { index, page ->
                val active = selected == index
                val titleColor by animateColorAsState(
                    targetValue = if (active) ElectricCyan else TextMuted,
                    animationSpec = tween(220),
                    label = "plan_page_title_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelected(index) }
                        .padding(vertical = 12.dp, horizontal = 4.dp)
                        .testTag("plan_page_${pageTags[index]}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = page,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = titleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = underlineOffset)
                .width(underlineWidth)
                .height(3.dp)
                .background(
                    ElectricCyan,
                    RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                )
                .testTag("plan_selector_indicator")
        )
    }
}

@Composable
private fun RoutinesPage(
    viewModel: MainViewModel,
    onCreate: () -> Unit,
    onEdit: (SavedRoutine) -> Unit,
    onLaunchRoutine: () -> Unit,
    listState: LazyListState
) {
    val routines by viewModel.savedRoutines.collectAsStateWithLifecycleCompat()
    val routinesReady by viewModel.routinesReady.collectAsStateWithLifecycleCompat()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycleCompat()
    var deleteTarget by remember { mutableStateOf<SavedRoutine?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedRoutineIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var batchDeleteOpen by remember { mutableStateOf(false) }
    val expanded = remember { mutableStateMapOf<Long, Boolean>() }
    val largeFont = LocalDensity.current.fontScale >= 1.5f

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            // Large fonts squeeze the heading into a narrow column next to the select/add
            // controls; give the heading full-width lines and move the controls below it.
            val titleAndIntro: @Composable () -> Unit = {
                Text(
                    if (selectionMode) stringResource(R.string.plan_routines_select)
                    else stringResource(R.string.plan_routines_my_count, routines.size),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
                Text(
                    if (selectionMode) stringResource(R.string.plan_routines_tap_to_select)
                    else stringResource(R.string.plan_routines_one_workout),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectionMode && selectedRoutineIds.isNotEmpty()) ElectricCyan else TextMuted
                )
            }
            val selectButton: @Composable () -> Unit = {
                if (routines.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            selectionMode = !selectionMode
                            selectedRoutineIds = emptySet()
                        },
                        modifier = Modifier.testTag("plan_select_routines")
                    ) {
                        Text(
                            if (selectionMode) stringResource(R.string.plan_action_cancel)
                            else stringResource(R.string.plan_action_select),
                            color = if (selectionMode) TextMuted else ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            val addButton: @Composable () -> Unit = {
                if (!selectionMode) {
                    IconButton(
                        onClick = onCreate,
                        modifier = Modifier
                            .background(ElectricCyan.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .size(44.dp)
                            .testTag("plan_create_routine")
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.plan_create_routine),
                            tint = ElectricCyan
                        )
                    }
                }
            }
            if (largeFont) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    titleAndIntro()
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        selectButton()
                        addButton()
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        titleAndIntro()
                    }
                    selectButton()
                    addButton()
                }
            }
        }

        if (selectionMode) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface, RoundedCornerShape(14.dp))
                        .border(
                            1.dp,
                            if (selectedRoutineIds.isEmpty()) DarkBorder else ElectricCyan.copy(alpha = 0.7f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        pluralStringResource(
                            R.plurals.plan_selected_count,
                            selectedRoutineIds.size,
                            selectedRoutineIds.size
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedRoutineIds.isEmpty()) TextMuted else TextWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { batchDeleteOpen = true },
                        enabled = selectedRoutineIds.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralOrange,
                            contentColor = OnAccent,
                            disabledContainerColor = DarkSurfaceVariant,
                            disabledContentColor = TextMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("plan_delete_selected_routines")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.plan_action_delete), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (!routinesReady) {
            item(key = "routines_loading") {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MintGreen)
                }
            }
        } else if (routines.isEmpty()) {
            item {
                EmptyPlanCard(
                    title = stringResource(R.string.plan_routines_empty_title),
                    body = stringResource(R.string.plan_routines_empty_body),
                    action = stringResource(R.string.plan_create_routine),
                    onAction = onCreate
                )
            }
        } else {
            items(routines, key = { it.id }) { routine ->
                val isExpanded = expanded[routine.id] == true
                RoutineCard(
                    modifier = Modifier.animateItem(),
                    routine = routine,
                    exercises = RoutineParser.parseSingleWorkout(routine.exercisesJson, allExercises),
                    allExercises = allExercises,
                    expanded = isExpanded,
                    selectionMode = selectionMode,
                    selected = routine.id in selectedRoutineIds,
                    onToggleSelected = {
                        selectedRoutineIds = if (routine.id in selectedRoutineIds) {
                            selectedRoutineIds - routine.id
                        } else {
                            selectedRoutineIds + routine.id
                        }
                    },
                    onToggle = { expanded[routine.id] = !isExpanded },
                    onEdit = { onEdit(routine) },
                    onCopy = { viewModel.duplicateRoutine(routine) },
                    onExport = {
                        viewModel.openExport(
                            com.example.data.export.ExportTarget.Routine(routine.id)
                        )
                    },
                    onDelete = { deleteTarget = routine },
                    onStart = {
                        viewModel.startRoutineWorkout(routine)
                        onLaunchRoutine()
                    }
                )
            }
        }
    }

    deleteTarget?.let { routine ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.plan_routines_delete_title),
            message = stringResource(
                R.string.plan_routines_delete_message,
                routine.name
            ),
            onConfirm = {
                viewModel.deleteRoutine(routine)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    if (batchDeleteOpen) {
        val selected = routines.filter { it.id in selectedRoutineIds }
        val bullets = ArrayList<String>()
        for (routine in selected) {
            bullets.add(stringResource(R.string.plan_list_bullet, routine.name))
        }
        ConfirmDeleteDialog(
            title = pluralStringResource(
                R.plurals.plan_routines_delete_multiple_title,
                selected.size,
                selected.size
            ),
            message = buildString {
                append(bullets.joinToString("\n"))
                append(stringResource(R.string.plan_routines_batch_delete_message))
            },
            onConfirm = {
                viewModel.deleteRoutines(selected) {
                    selectedRoutineIds = emptySet()
                    selectionMode = false
                }
                batchDeleteOpen = false
            },
            onDismiss = { batchDeleteOpen = false }
        )
    }
}

@Composable
private fun RoutineCard(
    modifier: Modifier = Modifier,
    routine: SavedRoutine,
    exercises: List<RoutineExerciseItem>,
    allExercises: List<Exercise>,
    expanded: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelected: () -> Unit,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onStart: () -> Unit
) {
    val arrow by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "routine_arrow"
    )
    // At large font scales the Start label shares a row with four fixed-width icon buttons and
    // gets ellipsized to "Sta...". Give it a full-width row and move the icon actions below.
    val largeFont = LocalDensity.current.fontScale >= 1.5f
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(tween(220))
            .clickable(enabled = selectionMode) { onToggleSelected() }
            .testTag("plan_routine_card_${routine.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) ElectricCyan.copy(alpha = 0.10f) else DarkSurface
        ),
        border = BorderStroke(1.dp, if (selected) ElectricCyan else DarkBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelected() }
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        routine.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        pluralStringResource(
                            R.plurals.plan_routine_exercise_count,
                            exercises.size,
                            exercises.size
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
                if (!selectionMode) {
                    IconButton(onClick = onToggle) {
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(
                                if (expanded) R.string.plan_action_collapse else R.string.plan_action_expand
                            ),
                            tint = ElectricCyan,
                            modifier = Modifier.rotate(arrow)
                        )
                    }
                }
            }
            if (routine.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    routine.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    // Keep the collapsed/expanded affordance but show more of the meta text at
                    // large font scales, where two lines cut off mid-word ("... 4 tra...").
                    maxLines = if (expanded) 8 else 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedVisibility(
                visible = expanded && !selectionMode,
                enter = expandVertically(tween(240), Alignment.Top) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(200), Alignment.Top) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(8.dp))
                    if (exercises.isEmpty()) {
                        Text(
                            stringResource(R.string.plan_routine_no_exercises),
                            color = TextMuted
                        )
                    } else {
                        exercises.forEachIndexed { index, item ->
                            ExerciseLine(index + 1, item, allExercises)
                        }
                    }
                }
            }
            if (!selectionMode) {
                Spacer(Modifier.height(10.dp))
                // Shared content keeps the compact and stacked layouts identical apart from
                // how the primary action and icon actions are arranged.
                val startButton: @Composable (Modifier) -> Unit = { buttonModifier ->
                    Button(
                        onClick = onStart,
                        modifier = buttonModifier.height(46.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnAccent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.plan_action_start),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val iconActions: @Composable () -> Unit = {
                    IconButton(
                        onClick = onExport,
                        modifier = Modifier
                            .size(46.dp)
                            .background(DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .testTag("plan_export_routine_${routine.id}")
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = stringResource(R.string.plan_routine_export_a11y),
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .size(46.dp)
                            .background(DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .testTag("plan_copy_routine_${routine.id}")
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.plan_routine_copy_a11y),
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(46.dp)
                            .background(DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .testTag("plan_edit_routine_${routine.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(R.string.plan_routine_edit_a11y),
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(46.dp)
                            .background(CoralOrange.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .testTag("plan_delete_routine_${routine.id}")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.plan_routine_delete_a11y),
                            tint = CoralOrange
                        )
                    }
                }
                if (largeFont) {
                    // Primary action owns a full-width row; icon actions move to the row below
                    // so the Start label no longer competes with four fixed-width buttons.
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        startButton(Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            iconActions()
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        startButton(Modifier.weight(1f))
                        iconActions()
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseLine(
    index: Int,
    item: RoutineExerciseItem,
    allExercises: List<Exercise>
) {
    // The routine row keeps the canonical snapshot for logic; only the visible name is localized.
    val exercise = remember(item.exerciseId, item.exerciseName, allExercises) {
        exerciseForItem(allExercises, item)
    }
    val displayName = if (exercise != null) exercise.localized().name else item.exerciseName
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBg, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$index.",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
            modifier = Modifier.width(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                displayName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextWhite
            )
            Text(
                text = when {
                    item.targetHoldSeconds > 0 && item.restSeconds > 0 -> stringResource(
                        R.string.plan_routine_exercise_line_hold_rest,
                        item.targetSets,
                        item.targetHoldSeconds,
                        item.restSeconds
                    )
                    item.targetHoldSeconds > 0 -> stringResource(
                        R.string.plan_routine_exercise_line_hold,
                        item.targetSets,
                        item.targetHoldSeconds
                    )
                    item.restSeconds > 0 -> stringResource(
                        R.string.plan_routine_exercise_line_reps_rest,
                        item.targetSets,
                        item.targetReps,
                        item.restSeconds
                    )
                    else -> stringResource(
                        R.string.plan_routine_exercise_line_reps,
                        item.targetSets,
                        item.targetReps
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        if (item.targetAddedWeightKg > 0 || item.targetWeight > 0) {
            val load = if (item.targetAddedWeightKg > 0) {
                stringResource(R.string.plan_exercise_added_weight, item.targetAddedWeightKg)
            } else {
                stringResource(R.string.plan_exercise_weight, item.targetWeight)
            }
            Text(load, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
        }
    }
}

@Composable
private fun SchedulesPage(
    viewModel: MainViewModel,
    onOpenRoutines: () -> Unit,
    onCreateRoutineForAssignment: (Long, Int) -> Unit,
    pendingAssignment: Pair<Long, Int>?,
    onConsumePendingAssignment: () -> Unit,
    listState: LazyListState
) {
    val schedules by viewModel.schedules.collectAsStateWithLifecycleCompat()
    val schedulesReady by viewModel.schedulesReady.collectAsStateWithLifecycleCompat()
    val scheduleSlotsReady by viewModel.scheduleSlotsReady.collectAsStateWithLifecycleCompat()
    val slots by viewModel.scheduleSlots.collectAsStateWithLifecycleCompat()
    val routines by viewModel.savedRoutines.collectAsStateWithLifecycleCompat()
    val routinesReady by viewModel.routinesReady.collectAsStateWithLifecycleCompat()
    val activeId by viewModel.activeRoutineId.collectAsStateWithLifecycleCompat()
    val weekStartsOnMonday by viewModel.weekStartFlow.collectAsStateWithLifecycleCompat()
    var createDialog by remember { mutableStateOf(false) }
    var editSchedule by remember { mutableStateOf<SchedulePlan?>(null) }
    var deleteSchedule by remember { mutableStateOf<SchedulePlan?>(null) }
    var assignment by remember { mutableStateOf<Pair<SchedulePlan, Int>?>(null) }
    var startScheduleForDialog by remember { mutableStateOf<SchedulePlan?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedScheduleIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var batchDeleteOpen by remember { mutableStateOf(false) }
    var starterExpanded by rememberSaveable { mutableStateOf(false) }
    var copyingTemplateId by remember { mutableStateOf<String?>(null) }
    var copiedTemplateId by remember { mutableStateOf<String?>(null) }
    var starterError by remember { mutableStateOf<String?>(null) }
    val copyFeedbackScope = androidx.compose.runtime.rememberCoroutineScope()
    val expanded = remember { mutableStateMapOf<Long, Boolean>() }
    val largeFont = LocalDensity.current.fontScale >= 1.5f
    val routineById = remember(routines) { routines.associateBy { it.id } }
    val weekdayOrder = remember(weekStartsOnMonday) { Weekday.ordered(weekStartsOnMonday) }

    androidx.compose.runtime.LaunchedEffect(pendingAssignment, schedules) {
        val pending = pendingAssignment ?: return@LaunchedEffect
        schedules.firstOrNull { it.id == pending.first }?.let { schedule ->
            assignment = schedule to pending.second
            onConsumePendingAssignment()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            // Same large-font treatment as the routines header: full-width heading lines with
            // the select/add controls in a separate row below instead of a squeezed side column.
            val titleAndIntro: @Composable () -> Unit = {
                Text(
                    if (selectionMode) stringResource(R.string.plan_schedules_select)
                    else stringResource(R.string.plan_schedules_my_count, schedules.size),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
                Text(
                    if (selectionMode) stringResource(R.string.plan_schedules_tap_to_select)
                    else stringResource(R.string.plan_schedules_one_routine),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectionMode && selectedScheduleIds.isNotEmpty()) ElectricCyan else TextMuted
                )
            }
            val selectButton: @Composable () -> Unit = {
                if (schedules.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            selectionMode = !selectionMode
                            selectedScheduleIds = emptySet()
                        },
                        modifier = Modifier.testTag("plan_select_schedules")
                    ) {
                        Text(
                            if (selectionMode) stringResource(R.string.plan_action_cancel)
                            else stringResource(R.string.plan_action_select),
                            color = if (selectionMode) TextMuted else ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            val addButton: @Composable () -> Unit = {
                if (!selectionMode) {
                    IconButton(
                        onClick = { createDialog = true },
                        modifier = Modifier
                            .background(ElectricCyan.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .size(44.dp)
                            .testTag("plan_create_schedule")
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.plan_create_schedule),
                            tint = ElectricCyan
                        )
                    }
                }
            }
            if (largeFont) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    titleAndIntro()
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        selectButton()
                        addButton()
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        titleAndIntro()
                    }
                    selectButton()
                    addButton()
                }
            }
        }

        if (selectionMode) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface, RoundedCornerShape(14.dp))
                        .border(
                            1.dp,
                            if (selectedScheduleIds.isEmpty()) DarkBorder else ElectricCyan.copy(alpha = 0.7f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        pluralStringResource(
                            R.plurals.plan_selected_count,
                            selectedScheduleIds.size,
                            selectedScheduleIds.size
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedScheduleIds.isEmpty()) TextMuted else TextWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { batchDeleteOpen = true },
                        enabled = selectedScheduleIds.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralOrange,
                            contentColor = OnAccent,
                            disabledContainerColor = DarkSurfaceVariant,
                            disabledContentColor = TextMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("plan_delete_selected_schedules")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.plan_action_delete), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (!(schedulesReady && scheduleSlotsReady && routinesReady)) {
            item(key = "schedules_loading") {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MintGreen)
                }
            }
        } else if (schedules.isEmpty()) {
            item {
                EmptyPlanCard(
                    title = stringResource(R.string.plan_schedules_empty_title),
                    body = stringResource(R.string.plan_schedules_empty_body),
                    action = stringResource(R.string.plan_create_schedule),
                    onAction = { createDialog = true }
                )
            }
        } else {
            items(schedules, key = { it.id }) { schedule ->
                val isExpanded = expanded[schedule.id] == true
                val days = weekdayOrder.map { weekday ->
                    weekday to slots.firstOrNull {
                        it.scheduleId == schedule.id && it.weekday == weekday
                    }
                }
                ScheduleCard(
                    modifier = Modifier.animateItem(),
                    schedule = schedule,
                    active = schedule.id == activeId,
                    expanded = isExpanded,
                    selectionMode = selectionMode,
                    selected = schedule.id in selectedScheduleIds,
                    onToggleSelected = {
                        selectedScheduleIds = if (schedule.id in selectedScheduleIds) {
                            selectedScheduleIds - schedule.id
                        } else {
                            selectedScheduleIds + schedule.id
                        }
                    },
                    days = days,
                    routineById = routineById,
                    onToggle = { expanded[schedule.id] = !isExpanded },
                    onActivate = { viewModel.setActiveSchedule(schedule.id) },
                    onStartSchedule = { startScheduleForDialog = schedule },
                    onEdit = { editSchedule = schedule },
                    onExport = {
                        viewModel.openExport(
                            com.example.data.export.ExportTarget.Schedule(schedule.id)
                        )
                    },
                    onDelete = { deleteSchedule = schedule },
                    onCopy = { viewModel.duplicateSchedule(schedule.id) },
                    onDayClick = { weekday -> assignment = schedule to weekday }
                )
            }
        }

        if (!selectionMode) {
            item {
                Spacer(Modifier.height(6.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_starter_header"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, DarkBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { starterExpanded = !starterExpanded }
                            .testTag("plan_starter_toggle"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(ElectricCyan.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.FitnessCenter,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.plan_starter_schedules_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite
                            )
                            Text(
                                stringResource(
                                    R.string.plan_starter_ready_made_count,
                                    ScheduleTemplates.all.size
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(
                                if (starterExpanded) R.string.plan_starters_collapse_a11y
                                else R.string.plan_starters_expand_a11y
                            ),
                            tint = ElectricCyan,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(if (starterExpanded) 180f else 0f)
                        )
                    }
                    AnimatedVisibility(
                        visible = starterExpanded,
                        enter = expandVertically(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                stringResource(R.string.plan_starters_copy_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            ScheduleTemplates.all.forEach { template ->
                                TemplateCard(
                                    template = template,
                                    copying = copyingTemplateId == template.id,
                                    copied = copiedTemplateId == template.id,
                                    copyEnabled = copyingTemplateId == null,
                                    onCopy = {
                                        if (copyingTemplateId == null) {
                                            copyingTemplateId = template.id
                                            starterError = null
                                            viewModel.copyScheduleTemplate(
                                                template = template,
                                                onCopied = {
                                                    copyingTemplateId = null
                                                    copiedTemplateId = template.id
                                                    copyFeedbackScope.launch {
                                                        delay(1500)
                                                        if (copiedTemplateId == template.id) {
                                                            copiedTemplateId = null
                                                        }
                                                    }
                                                },
                                                onFailed = { message ->
                                                    copyingTemplateId = null
                                                    starterError = message
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                            if (starterError != null) {
                                Text(
                                    text = starterError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoralOrange
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (createDialog) {
        ScheduleInfoDialog(
            existing = null,
            onDismiss = { createDialog = false },
            onSave = { name, description, goal ->
                viewModel.createSchedule(name, description, goal)
                createDialog = false
            }
        )
    }
    editSchedule?.let { schedule ->
        ScheduleInfoDialog(
            existing = schedule,
            onDismiss = { editSchedule = null },
            onSave = { name, description, goal ->
                viewModel.updateSchedule(schedule.copy(name = name, description = description, goal = goal))
                editSchedule = null
            }
        )
    }
    deleteSchedule?.let { schedule ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.plan_schedule_delete_title),
            message = stringResource(
                R.string.plan_schedule_delete_message,
                schedule.name
            ),
            onConfirm = {
                viewModel.deleteSchedule(schedule.id)
                deleteSchedule = null
            },
            onDismiss = { deleteSchedule = null }
        )
    }

    startScheduleForDialog?.let { schedule ->
        val assignedDays = weekdayOrder.mapNotNull { weekday ->
            val routineId = slots.firstOrNull {
                it.scheduleId == schedule.id && it.weekday == weekday
            }?.routineId ?: return@mapNotNull null
            val routine = routineById[routineId] ?: return@mapNotNull null
            weekday to routine
        }
        StartScheduleDialog(
            schedule = schedule,
            assignedDays = assignedDays,
            onSelect = { weekday, routine ->
                viewModel.startScheduledWorkout(
                    routine = routine,
                    schedule = schedule,
                    weekday = weekday,
                    plannedDate = 0L
                )
                startScheduleForDialog = null
            },
            onDismiss = { startScheduleForDialog = null }
        )
    }

    if (batchDeleteOpen) {
        val selected = schedules.filter { it.id in selectedScheduleIds }
        val bullets = ArrayList<String>()
        for (schedule in selected) {
            bullets.add(stringResource(R.string.plan_list_bullet, schedule.name))
        }
        ConfirmDeleteDialog(
            title = pluralStringResource(
                R.plurals.plan_schedules_delete_multiple_title,
                selected.size,
                selected.size
            ),
            message = buildString {
                append(bullets.joinToString("\n"))
                append(stringResource(R.string.plan_schedules_batch_delete_message))
                if (selected.any { it.id == activeId }) {
                    append(stringResource(R.string.plan_schedules_batch_delete_active_note))
                }
            },
            onConfirm = {
                viewModel.deleteSchedules(selected.map { it.id }) {
                    selectedScheduleIds = emptySet()
                    selectionMode = false
                }
                batchDeleteOpen = false
            },
            onDismiss = { batchDeleteOpen = false }
        )
    }
    assignment?.let { (schedule, weekday) ->
        AssignRoutineDialog(
            schedule = schedule,
            weekday = weekday,
            routines = routines,
            selectedRoutineId = slots.firstOrNull {
                it.scheduleId == schedule.id && it.weekday == weekday
            }?.routineId,
            onSelect = { routineId ->
                viewModel.setScheduleDay(schedule.id, weekday, routineId)
                assignment = null
            },
            onCreateRoutine = {
                assignment = null
                onCreateRoutineForAssignment(schedule.id, weekday)
            },
            onOpenRoutines = {
                assignment = null
                onOpenRoutines()
            },
            onDismiss = { assignment = null }
        )
    }
}

@Composable
private fun ScheduleCard(
    modifier: Modifier = Modifier,
    schedule: SchedulePlan,
    active: Boolean,
    expanded: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelected: () -> Unit,
    days: List<Pair<Int, ScheduleDaySlot?>>,
    routineById: Map<Long, SavedRoutine>,
    onToggle: () -> Unit,
    onActivate: () -> Unit,
    onStartSchedule: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onDayClick: (Int) -> Unit
) {
    val context = LocalContext.current
    val arrow by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "schedule_arrow"
    )
    // Large fonts make the two half-width action buttons grow tall and risk clipping their
    // labels; stack them full-width at that scale. Also used to keep the title/badge apart.
    val largeFont = LocalDensity.current.fontScale >= 1.5f
    val trainingDays = days.count { (_, slot) ->
        slot?.routineId?.let(routineById::get) != null
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(tween(230))
            .clickable(enabled = selectionMode) { onToggleSelected() }
            .testTag("plan_schedule_card_${schedule.id}"),
        colors = CardDefaults.cardColors(
            containerColor = when {
                selected -> ElectricCyan.copy(alpha = 0.10f)
                active -> ElectricCyan.copy(alpha = 0.07f)
                else -> DarkSurface
            }
        ),
        border = BorderStroke(1.dp, if (selected || active) ElectricCyan else DarkBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelected() }
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            schedule.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = if (largeFont) 4 else 2,
                            overflow = TextOverflow.Ellipsis,
                            // A weighted title wraps instead of squeezing the active badge.
                            modifier = Modifier.weight(1f)
                        )
                        if (active) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.plan_schedule_active_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OnAccent,
                                modifier = Modifier
                                    .background(ElectricCyan, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        pluralStringResource(
                            R.plurals.plan_schedule_training_days_goal,
                            trainingDays,
                            trainingDays,
                            PlanGoals.label(context, schedule.goal)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
                if (!selectionMode) {
                    IconButton(onClick = onToggle) {
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(
                                if (expanded) R.string.plan_action_collapse else R.string.plan_action_expand
                            ),
                            tint = ElectricCyan,
                            modifier = Modifier.rotate(arrow)
                        )
                    }
                }
            }
            if (schedule.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    schedule.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    // More lines keep the meta text readable at large font scales; the header
                    // arrow still toggles the expanded state.
                    maxLines = if (expanded) 8 else 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedVisibility(
                visible = expanded && !selectionMode,
                enter = expandVertically(tween(250), Alignment.Top) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(210), Alignment.Top) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Spacer(Modifier.height(8.dp))
                    days.forEach { (weekday, slot) ->
                        val routine = slot?.routineId?.let(routineById::get)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkBg, RoundedCornerShape(10.dp))
                                .clickable { onDayClick(weekday) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                Weekday.shortName(weekday),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextMuted,
                                modifier = Modifier.width(48.dp)
                            )
                            Text(
                                routine?.name ?: stringResource(R.string.plan_rest_day),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (routine == null) TextMuted else TextWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (routine == null) stringResource(R.string.plan_schedule_rest_label)
                                else pluralStringResource(
                                    R.plurals.plan_ex_count,
                                    RoutineParser.parseSingleWorkout(routine.exercisesJson, emptyList()).size,
                                    RoutineParser.parseSingleWorkout(routine.exercisesJson, emptyList()).size
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (routine == null) TextMuted else ElectricCyan
                            )
                        }
                    }
                }
            }
            if (trainingDays == 0 && !selectionMode) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.plan_schedule_no_workouts),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            if (!selectionMode) {
                Spacer(Modifier.height(10.dp))
                // Shared button bodies keep the compact and stacked layouts in sync.
                val startWorkoutButton: @Composable (Modifier) -> Unit = { buttonModifier ->
                    Button(
                        onClick = onStartSchedule,
                        enabled = trainingDays > 0,
                        modifier = buttonModifier.testTag("plan_start_schedule_${schedule.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnAccent,
                            disabledContainerColor = DarkSurfaceVariant,
                            disabledContentColor = TextMuted
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            stringResource(R.string.plan_start_workout),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                val setActiveButton: @Composable (Modifier) -> Unit = { buttonModifier ->
                    OutlinedButton(
                        onClick = onActivate,
                        modifier = buttonModifier,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ElectricCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            stringResource(R.string.plan_schedule_set_active),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (largeFont) {
                    // Same treatment as routine cards: each primary action gets a full-width row.
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        startWorkoutButton(Modifier.fillMaxWidth())
                        if (!active) {
                            setActiveButton(Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        startWorkoutButton(Modifier.weight(1f))
                        if (!active) {
                            setActiveButton(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onExport,
                        modifier = Modifier
                            .background(DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .testTag("plan_export_schedule_${schedule.id}")
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = stringResource(R.string.plan_schedule_export_a11y),
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .background(DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .testTag("plan_copy_schedule_${schedule.id}")
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.plan_schedule_copy_a11y),
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .background(DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .testTag("plan_edit_schedule_${schedule.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(R.string.plan_schedule_edit_a11y),
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .background(CoralOrange.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .testTag("plan_delete_schedule_${schedule.id}")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.plan_schedule_delete_a11y),
                            tint = CoralOrange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: ScheduleTemplate,
    copying: Boolean,
    copied: Boolean,
    copyEnabled: Boolean,
    onCopy: () -> Unit
) {
    val context = LocalContext.current
    val copyScale by animateFloatAsState(
        targetValue = if (copied) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "template_copy_pop_${template.id}"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(
            1.dp,
            if (copied) MintGreen.copy(alpha = 0.7f) else DarkBorder
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = ElectricCyan)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(template.name, color = TextWhite, fontWeight = FontWeight.Bold)
                Text(
                    pluralStringResource(
                        R.plurals.plan_template_days_goal,
                        template.trainingDays,
                        template.trainingDays,
                        PlanGoals.label(context, template.goal)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    template.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onCopy,
                enabled = copyEnabled && !copying,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = copyScale
                        scaleY = copyScale
                    }
                    .background(
                        if (copied) MintGreen.copy(alpha = 0.16f) else Color.Transparent,
                        RoundedCornerShape(10.dp)
                    )
                    .testTag("plan_copy_template_${template.id}")
            ) {
                when {
                    copying -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = ElectricCyan,
                        strokeWidth = 2.dp
                    )
                    copied -> Icon(
                        Icons.Default.Check,
                        contentDescription = stringResource(R.string.plan_template_copied_a11y),
                        tint = MintGreen
                    )
                    else -> Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.plan_template_copy_a11y),
                        tint = if (copyEnabled) ElectricCyan else TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPlanCard(title: String, body: String, action: String, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextWhite)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = TextMuted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(action, fontWeight = FontWeight.Bold)
            }
        }
    }
}









@Composable
private fun RoutineEditorScreen(
    viewModel: MainViewModel,
    routine: SavedRoutine?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycleCompat()
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val unit by viewModel.weightUnit.collectAsStateWithLifecycleCompat()
    val effortDisplay by viewModel.appSettings
        .map { it.effortDisplay }
        .collectAsState(initial = EffortDisplay.RIR)
    val exerciseDefaultRests by viewModel.exerciseDefaultRests.collectAsStateWithLifecycleCompat()
    val autoplayExerciseDemos by viewModel.autoplayExerciseDemos.collectAsStateWithLifecycleCompat()
    val aiCreationState by viewModel.aiExerciseCreationState.collectAsStateWithLifecycleCompat()
    val libraryExerciseResult by viewModel.libraryExerciseResult.collectAsStateWithLifecycleCompat()
    val customExerciseResult by viewModel.customExerciseResult.collectAsStateWithLifecycleCompat()
    val editorScope = rememberCoroutineScope()
    var exerciseShowingDetails by remember { mutableStateOf<Exercise?>(null) }
    // The full exercise editor, opened from the card's Configure action or the detail sheet's pen.
    var exerciseBeingEditedFull by remember { mutableStateOf<Exercise?>(null) }
    // Draft fields are saveable keyed by routine id (25-003): process death restores the draft
    // instead of silently dropping it, and the delayed reset on close clears discarded work.
    var name by rememberSaveable(routine?.id) { mutableStateOf(routine?.name.orEmpty()) }
    var description by rememberSaveable(routine?.id) { mutableStateOf(routine?.description.orEmpty()) }
    var showExerciseSearch by rememberSaveable(routine?.id) { mutableStateOf(false) }
    var showCreateMissingExercise by rememberSaveable(routine?.id) { mutableStateOf(false) }
    var missingExerciseName by rememberSaveable(routine?.id) { mutableStateOf("") }
    // True only while the AI request started from this editor's picker is in flight. The AI state
    // lives in the view model, so without this a result requested from another screen could be
    // appended to a routine the athlete never searched from.
    var aiRequestFromThisEditor by rememberSaveable(routine?.id) { mutableStateOf(false) }
    var aiRequestedName by rememberSaveable(routine?.id) { mutableStateOf("") }
    var aiErrorFromThisEditor by remember { mutableStateOf(false) }
    var customRequestFromThisEditor by rememberSaveable(routine?.id) { mutableStateOf(false) }
    var customDuplicateExercise by remember { mutableStateOf<Exercise?>(null) }
    var customExerciseErrorMessage by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    // True from the first edit until the next successful save. Only used to guard the X: a clean
    // editor closes immediately, a dirty one asks.
    var hasUnsavedChanges by rememberSaveable(routine?.id) { mutableStateOf(false) }
    // Bumped by every edit (25-005) so a save finishing after a further edit stays dirty.
    var editRevision by remember(routine?.id) { mutableIntStateOf(0) }
    // True after the first catalog-backed parse for this routine (25-002). Once set, the editor
    // never refills items from the stored routine again, so an emptied routine stays empty.
    var editorLoadedForRoutine by rememberSaveable(routine?.id) { mutableStateOf(routine == null) }

    fun markDirty() {
        hasUnsavedChanges = true
        editRevision++
        editorLoadedForRoutine = true
    }

    var showUnsavedDialog by remember { mutableStateOf(false) }
    var savedFlash by remember { mutableStateOf(false) }
    // The row that was actually written. A new routine has no id until its first save; keeping the
    // saved snapshot locally means a second save updates it instead of creating a duplicate.
    var persistedRoutine by rememberSaveable(routine?.id, stateSaver = planSavedRoutineSaver) {
        mutableStateOf(routine)
    }
    val standaloneGoal = stringResource(R.string.plan_standalone_workout)
    var expandedExerciseIndex by rememberSaveable(routine?.id) { mutableStateOf<Int?>(null) }
    var supersetDialogIndex by rememberSaveable(routine?.id) { mutableStateOf<Int?>(null) }
    // Saveable as one serialized chunk (25-003): the whole list in a single string, so a
    // restored superset pair survives parseSingleWorkout's normalization intact.
    val routineItems = rememberSaveable(routine?.id, stateSaver = routineItemsSaver) {
        mutableStateOf(
            routine?.let { saved ->
                runCatching { RoutineParser.parseSingleWorkout(saved.exercisesJson, allExercises) }
                    .getOrElse { emptyList() }
            }.orEmpty()
        )
    }

    androidx.compose.runtime.LaunchedEffect(routine?.id, allExercises.size) {
        if (routine != null && !editorLoadedForRoutine && allExercises.isNotEmpty()) {
            editorLoadedForRoutine = true
            if (routineItems.value.isEmpty()) {
                routineItems.value = runCatching {
                    RoutineParser.parseSingleWorkout(routine.exercisesJson, allExercises)
                }.getOrElse { emptyList() }
            }
        }
    }

    val normalizedItems = routineItems.value.map { item ->
        val fields = exerciseForItem(allExercises, item)?.exerciseFields
        val sanitized = if (fields == null) item else item.sanitizedFor(fields)
        sanitized.copy(
            weekday = 0,
            dayTitle = "",
            dayNote = ""
        )
    }
    val canSave = name.isNotBlank() && normalizedItems.isNotEmpty() && !saving

    // Stable per-occurrence keys (25-008): distinct exercises key by id, legacy duplicates
    // (same id, different targets) by id plus their occurrence ordinal in the current list.
    fun routineItemKeys(items: List<RoutineExerciseItem>): List<String> {
        val occurrences = mutableMapOf<String, Int>()
        return items.map { item ->
            val base = if (item.exerciseId > 0L) "id:${item.exerciseId}"
                else "name:${item.exerciseName.lowercase()}"
            val occurrence = occurrences[base] ?: 0
            occurrences[base] = occurrence + 1
            "$base#$occurrence"
        }
    }

    // Computed (not remembered) so the keys always match the items list in the same
    // composition; a remembered copy can lag one frame behind an add and crash the
    // LazyList key provider with an out-of-bounds index.
    val itemKeys = routineItemKeys(routineItems.value)

    // Clears the saveable draft after a close so reopening cannot resurrect discarded work
    // (25-003). The delay lands inside the 220ms exit animation, before disposal saves state,
    // so the slide-out still shows the draft the athlete just closed.
    fun scheduleDraftReset(
        resetName: String,
        resetDescription: String,
        resetItems: List<RoutineExerciseItem>,
        resetPersisted: SavedRoutine?
    ) {
        editorScope.launch {
            delay(180)
            name = resetName
            description = resetDescription
            routineItems.value = resetItems
            persistedRoutine = resetPersisted
            hasUnsavedChanges = false
            expandedExerciseIndex = null
            supersetDialogIndex = null
            showExerciseSearch = false
            showCreateMissingExercise = false
            missingExerciseName = ""
            aiRequestFromThisEditor = false
            aiRequestedName = ""
            aiErrorFromThisEditor = false
            customRequestFromThisEditor = false
            customDuplicateExercise = null
            customExerciseErrorMessage = null
        }
    }

    fun requestRoutineSuperset(index: Int) {
        val items = routineItems.value
        if (items.size <= 1 || index !in items.indices) return
        val linked = !items[index].supersetGroupId.isNullOrBlank()
        // One valid neighbour at either end: link immediately. A linked pair still opens the
        // dialog so the athlete can unlink it.
        if (!linked && index == 0) {
            routineItems.value = SupersetRules.link(items, index, 1)
            markDirty()
            return
        }
        if (!linked && index == items.lastIndex) {
            routineItems.value = SupersetRules.link(items, index, -1)
            markDirty()
            return
        }
        supersetDialogIndex = index
    }

    fun saveRoutine(closeAfterSave: Boolean = false) {
        if (!canSave) return
        val revisionAtSave = editRevision
        saving = true
        saveError = false
        // The create path truncates to 120 chars in the repository; applying the same limit here
        // keeps the editor snapshot identical to the stored row on every later save (25-011).
        val targetName = name.trim().take(120)
        val targetDescription = description.trim()
        val savedItems = normalizedItems
        val json = RoutineParser.serializeExercises(savedItems)
        val complete: () -> Unit = {
            saving = false
            // Only an unchanged snapshot is clean: edits made during the flight stay dirty
            // instead of being silently marked saved (25-005).
            if (editRevision == revisionAtSave) {
                hasUnsavedChanges = false
                name = targetName
                description = targetDescription
                routineItems.value = savedItems
                savedFlash = true
                if (closeAfterSave) {
                    if (routine == null) {
                        scheduleDraftReset("", "", emptyList(), null)
                    }
                    onSaved()
                }
            } else {
                hasUnsavedChanges = true
            }
        }
        val base = persistedRoutine
        if (base == null) {
            viewModel.saveCustomRoutine(
                name = targetName,
                description = targetDescription,
                daysPerWeek = 1,
                goal = standaloneGoal,
                exercises = savedItems,
                onSaved = { id ->
                    persistedRoutine = SavedRoutine(
                        id = id,
                        name = targetName,
                        description = targetDescription,
                        daysPerWeek = 1,
                        goal = standaloneGoal,
                        exercisesJson = json,
                        scheduleVersion = 1,
                        modelVersion = 2
                    )
                    complete()
                },
                onFailure = {
                    saving = false
                    hasUnsavedChanges = true
                    saveError = true
                }
            )
        } else {
            // Second and later saves go to the same row. Saving a newly created routine with
            // saveCustomRoutine again would silently create a duplicate. The persisted snapshot
            // is only committed in the success callback, never before the write (25-004).
            val updated = base.copy(
                name = targetName,
                description = targetDescription,
                exercisesJson = json,
                daysPerWeek = 1,
                modelVersion = 2,
                scheduleVersion = 1
            )
            viewModel.saveEditedRoutine(updated, onSaved = {
                persistedRoutine = updated
                complete()
            }, onFailure = {
                saving = false
                hasUnsavedChanges = true
                saveError = true
            })
        }
    }

    // The X and the system back button leave through the same gate. A routine that has already
    // been written keeps its assignment; one that was never written is simply dropped.
    fun finishClose() {
        val persisted = persistedRoutine
        if (routine == null) {
            scheduleDraftReset("", "", emptyList(), null)
        } else {
            scheduleDraftReset(
                resetName = persisted?.name.orEmpty(),
                resetDescription = persisted?.description.orEmpty(),
                resetItems = persisted?.let { saved ->
                    runCatching {
                        RoutineParser.parseSingleWorkout(saved.exercisesJson, allExercises)
                    }.getOrDefault(emptyList())
                }.orEmpty(),
                resetPersisted = persisted
            )
        }
        if (persisted != null) onSaved() else onDismiss()
    }

    fun requestClose() {
        // A save in flight must finish first: closing now would discard on screen while the
        // write still commits underneath (25-005).
        if (saving) return
        if (hasUnsavedChanges) showUnsavedDialog = true else finishClose()
    }

    // The checkmark is a confirmation, not a mode: it returns to Save/Update after a moment.
    LaunchedEffect(savedFlash) {
        if (savedFlash) {
            delay(2200)
            savedFlash = false
        }
    }

    // The AI finished (or failed): consume every terminal state here (25-010). A result this
    // editor did not ask for is reset instead of leaking into the next search; a failure this
    // editor did ask for stays in the view model so the picker can show it until dismissed.
    // A created exercise is also scoped by the requested name, not just this editor session.
    LaunchedEffect(aiCreationState) {
        when (val state = aiCreationState) {
            is MainViewModel.AiExerciseCreationState.Created -> {
                if (!aiRequestFromThisEditor) {
                    viewModel.resetAiExerciseCreationState()
                    return@LaunchedEffect
                }
                val requestedName = aiRequestedName
                aiRequestFromThisEditor = false
                aiRequestedName = ""
                aiErrorFromThisEditor = false
                viewModel.resetAiExerciseCreationState()
                if (requestedName.isNotBlank() &&
                    !state.exercise.name.equals(requestedName.trim(), ignoreCase = true)
                ) {
                    return@LaunchedEffect
                }
                if (routineItems.value.none { it.exerciseId == state.exercise.id }) {
                    routineItems.value = routineItems.value + defaultRoutineItemFor(
                        state.exercise,
                        weekday = 0,
                        defaultRestSeconds = exerciseDefaultRests[state.exercise.id] ?: 0
                    )
                    markDirty()
                }
            }
            is MainViewModel.AiExerciseCreationState.Failed -> {
                if (aiRequestFromThisEditor) {
                    aiRequestFromThisEditor = false
                    aiRequestedName = ""
                    aiErrorFromThisEditor = true
                } else {
                    aiErrorFromThisEditor = false
                    viewModel.resetAiExerciseCreationState()
                }
            }
            else -> Unit
        }
    }

    BackHandler { requestClose() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        // At large font scales the title used to be ellipsized to "Rou..." while the save
        // button competed for the same row. Let the title wrap over two full-width lines and
        // move save to a full-width line of its own below.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            val titleColumn: @Composable (Modifier) -> Unit = { titleModifier ->
                Column(
                    modifier = titleModifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(
                            // Follows the persisted row, not the editor's entry point: after the
                            // first save this is an edit, and the title should say so.
                            if (persistedRoutine == null) R.string.plan_create_new_routine
                            else R.string.plan_edit_routine
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        maxLines = if (largeText) 2 else 1,
                        overflow = if (largeText) TextOverflow.Visible else TextOverflow.Ellipsis
                    )
                    Text(
                        pluralStringResource(
                            R.plurals.plan_routine_exercises_added,
                            routineItems.value.size,
                            routineItems.value.size
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (routineItems.value.isEmpty()) TextMuted else MintGreen
                    )
                }
            }
            val saveButton: @Composable (Modifier) -> Unit = { buttonModifier ->
                Button(
                    onClick = { saveRoutine() },
                    // Visual state ignores the in-flight flag: the button stays accent-toned
                    // while saving instead of flashing grey for a frame (saveRoutine still
                    // guards on canSave, which excludes an in-flight save).
                    enabled = name.isNotBlank() && normalizedItems.isNotEmpty(),
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OnAccent,
                        disabledContainerColor = DarkSurfaceVariant,
                        disabledContentColor = TextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = buttonModifier.testTag("plan_routine_save")
                ) {
                    // The spinner/check/label swap pops (scale + fade) and animates the button
                    // size, so the weighted title beside it glides instead of jumping sideways
                    // when Update is tapped.
                    AnimatedContent(
                        targetState = when {
                            saving -> 0
                            savedFlash -> 1
                            else -> 2
                        },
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
                        label = "plan_routine_save_pop"
                    ) { saveState ->
                        when (saveState) {
                            0 -> CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = OnAccent,
                                strokeWidth = 2.dp
                            )
                            1 -> Row(verticalAlignment = Alignment.CenterVertically) {
                                // Stay on the editor and confirm the write instead of navigating
                                // back to Plan: the athlete can keep editing, and only the X leaves.
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = OnAccent,
                                    modifier = Modifier
                                        .size(17.dp)
                                        .testTag("plan_routine_saved_confirmation")
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    stringResource(R.string.plan_action_saved),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OnAccent
                                )
                            }
                            else -> Text(
                                stringResource(
                                    if (persistedRoutine == null) R.string.plan_action_save
                                    else R.string.plan_action_update
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { requestClose() },
                    modifier = Modifier.testTag("plan_routine_close")
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.plan_routine_back_a11y),
                        tint = ElectricCyan
                    )
                }
                titleColumn(Modifier.weight(1f))
                if (!largeText) {
                    saveButton(Modifier)
                }
            }
            if (largeText) {
                Spacer(Modifier.height(8.dp))
                saveButton(Modifier.fillMaxWidth())
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, DarkBorder),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            stringResource(R.string.plan_routine_details_header),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                markDirty()
                            },
                            label = { Text(stringResource(R.string.plan_routine_name_label)) },
                            placeholder = { Text(stringResource(R.string.plan_routine_name_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = planFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("routine_name_input")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it
                                markDirty()
                            },
                            label = { Text(stringResource(R.string.plan_description_optional)) },
                            placeholder = { Text(stringResource(R.string.plan_routine_description_hint)) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            colors = planFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                // The heading and note used to share a narrow column with the add button and
                // wrapped every few characters. At large fonts they own full-width lines and
                // the button moves below them.
                val sectionTexts: @Composable (Modifier) -> Unit = { textModifier ->
                    Text(
                        stringResource(
                            R.string.plan_routine_exercises_header,
                            routineItems.value.size
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan,
                        modifier = textModifier
                    )
                    Text(
                        stringResource(R.string.plan_routine_set_defaults_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = textModifier
                    )
                }
                val addExerciseButton: @Composable (Modifier) -> Unit = { buttonModifier ->
                    OutlinedButton(
                        onClick = { showExerciseSearch = true },
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = buttonModifier.testTag("plan_add_exercises")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            stringResource(R.string.plan_add_exercise),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                if (largeText) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        sectionTexts(Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        addExerciseButton(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            sectionTexts(Modifier)
                        }
                        addExerciseButton(Modifier)
                    }
                }
            }

            if (routineItems.value.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, DarkBorder),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(ElectricCyan.copy(alpha = 0.10f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                stringResource(R.string.plan_routine_no_exercises_added),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                stringResource(R.string.plan_routine_search_catalog_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = { showExerciseSearch = true },
                                shape = RoundedCornerShape(11.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = OnAccent
                                )
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.plan_search_exercises),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            itemsIndexed(routineItems.value, key = { index, item ->
                itemKeys.getOrElse(index) { "item#$index:${item.exerciseId}" }
            }) { index, item ->
                SelectedRoutineExerciseRow(
                    index = index,
                    item = item,
                    unit = unit,
                    expanded = expandedExerciseIndex == index,
                    supportedFields = exerciseForItem(allExercises, item)?.exerciseFields
                        ?: com.example.data.model.ExerciseFieldCatalog.defaultsForType(item.exerciseType),
                    canMoveUp = index > 0,
                    canMoveDown = index < routineItems.value.lastIndex,
                    onMoveUp = {
                        // Follow the exercise that was open, not the slot. The old code moved the
                        // expanded index to the destination unconditionally, which opened the
                        // added-weight panel on reorder without a tap.
                        val expandedItem = expandedExerciseIndex?.let { routineItems.value.getOrNull(it) }
                        val moved = SupersetRules.moveBlock(routineItems.value, index, index - 1)
                        if (moved != routineItems.value) {
                            routineItems.value = moved
                            expandedExerciseIndex = expandedItem?.let { target ->
                                moved.indexOfFirst { it === target }.takeIf { it >= 0 }
                                    ?: moved.indexOfFirst { it == target }.takeIf { it >= 0 }
                            }
                            markDirty()
                        }
                    },
                    onMoveDown = {
                        val expandedItem = expandedExerciseIndex?.let { routineItems.value.getOrNull(it) }
                        val moved = SupersetRules.moveBlock(routineItems.value, index, index + 1)
                        if (moved != routineItems.value) {
                            routineItems.value = moved
                            expandedExerciseIndex = expandedItem?.let { target ->
                                moved.indexOfFirst { it === target }.takeIf { it >= 0 }
                                    ?: moved.indexOfFirst { it == target }.takeIf { it >= 0 }
                            }
                            markDirty()
                        }
                    },
                    onToggleExpanded = {
                        expandedExerciseIndex = if (expandedExerciseIndex == index) null else index
                    },
                    onShowDetails = {
                        exerciseForItem(allExercises, item)?.let { exerciseShowingDetails = it }
                    },
                    onUpdate = { updated ->
                        // Address the row by its stable key, not the captured index: a deferred
                        // update (drop-set removal) can land after a reorder (25-008).
                        val capturedKey = itemKeys.getOrNull(index)
                        val targetIndex = if (capturedKey == null) -1 else routineItemKeys(routineItems.value)
                            .indexOfFirst { it == capturedKey }
                        if (targetIndex >= 0) {
                            routineItems.value = routineItems.value.toMutableList().also {
                                it[targetIndex] = updated
                            }
                            markDirty()
                        }
                    },
                    onDelete = {
                        // Normalize after removal (25-001): deleting one superset member would
                        // otherwise orphan the survivor's group id.
                        val remaining = routineItems.value.toMutableList().apply {
                            if (index in indices) removeAt(index)
                        }
                        routineItems.value = SupersetRules.normalize(remaining)
                        expandedExerciseIndex = when {
                            expandedExerciseIndex == index -> null
                            (expandedExerciseIndex ?: -1) > index -> expandedExerciseIndex!! - 1
                            else -> expandedExerciseIndex
                        }
                        supersetDialogIndex = when {
                            supersetDialogIndex == index -> null
                            (supersetDialogIndex ?: -1) > index -> supersetDialogIndex!! - 1
                            else -> supersetDialogIndex
                        }
                        markDirty()
                    },
                    isSuperset = !item.supersetGroupId.isNullOrBlank(),
                    showSupersetAction = routineItems.value.size > 1,
                    onSuperset = { requestRoutineSuperset(index) },
                    effortDisplay = effortDisplay,
                    allExercises = allExercises
                )
            }
        }
    }

    if (saveError) {
        PlanSaveErrorDialog(onDismiss = { saveError = false })
    }

    if (showUnsavedDialog) {
        PlanUnsavedChangesDialog(
            canSave = canSave,
            saving = saving,
            onSave = {
                showUnsavedDialog = false
                saveRoutine(closeAfterSave = true)
            },
            onDiscard = {
                showUnsavedDialog = false
                finishClose()
            },
            onDismiss = { showUnsavedDialog = false }
        )
    }
    // Consume every terminal custom-exercise result (25-010): a success this editor asked for
    // is added even if its dialog was cancelled meanwhile, duplicate/error outcomes are shown
    // instead of leaving the dialog silently open, and results from other screens are dropped
    // rather than leaking into this routine or the next visit to this dialog.
    LaunchedEffect(customExerciseResult) {
        val result = customExerciseResult ?: return@LaunchedEffect
        when (result) {
            is MainViewModel.CustomExerciseResult.Success -> {
                if (customRequestFromThisEditor) {
                    customRequestFromThisEditor = false
                    if (routineItems.value.none { it.exerciseId == result.exercise.id }) {
                        routineItems.value = routineItems.value + defaultRoutineItemFor(
                            result.exercise,
                            weekday = 0,
                            defaultRestSeconds = exerciseDefaultRests[result.exercise.id] ?: 0
                        )
                        markDirty()
                    }
                    showCreateMissingExercise = false
                }
                viewModel.consumeCustomExerciseResult()
            }
            is MainViewModel.CustomExerciseResult.Duplicate -> {
                if (customRequestFromThisEditor) {
                    customRequestFromThisEditor = false
                    customDuplicateExercise = result.existing
                }
                viewModel.consumeCustomExerciseResult()
            }
            is MainViewModel.CustomExerciseResult.Error -> {
                if (customRequestFromThisEditor) {
                    customRequestFromThisEditor = false
                    customExerciseErrorMessage = result.message
                }
                viewModel.consumeCustomExerciseResult()
            }
        }
    }

    customDuplicateExercise?.let { existing ->
        CustomExerciseDuplicateDialog(
            existingName = existing.name,
            onDismiss = { customDuplicateExercise = null }
        )
    }

    customExerciseErrorMessage?.let { message ->
        CustomExerciseErrorDialog(
            message = message,
            onDismiss = { customExerciseErrorMessage = null }
        )
    }

    if (showExerciseSearch) {
        PlanExerciseSearchDialog(
            allExercises = allExercises,
            alreadyAddedIds = routineItems.value.map { it.exerciseId }.toSet(),
            unitSuffix = unit.suffix,
            isCatalogReady = allExercises.isNotEmpty(),
            isAiWorking = aiCreationState is MainViewModel.AiExerciseCreationState.Working,
            aiErrorMessage = if (aiErrorFromThisEditor) {
                (aiCreationState as? MainViewModel.AiExerciseCreationState.Failed)?.message
            } else {
                null
            },
            onAskAi = { requestedName ->
                aiRequestFromThisEditor = true
                aiRequestedName = requestedName
                aiErrorFromThisEditor = false
                viewModel.resetAiExerciseCreationState()
                viewModel.createSingleExerciseWithAI(requestedName)
            },
            onCreateMissing = { requestedName ->
                missingExerciseName = requestedName
                showCreateMissingExercise = true
            },
            onClearAiError = {
                aiErrorFromThisEditor = false
                if (aiCreationState is MainViewModel.AiExerciseCreationState.Failed) {
                    viewModel.resetAiExerciseCreationState()
                }
            },
            onAdd = { exercise ->
                if (routineItems.value.none { it.exerciseId == exercise.id }) {
                    routineItems.value = routineItems.value + defaultRoutineItemFor(
                        exercise,
                        weekday = 0,
                        defaultRestSeconds = exerciseDefaultRests[exercise.id] ?: 0
                    )
                    markDirty()
                }
            },
            onDismiss = {
                showExerciseSearch = false
                if (aiErrorFromThisEditor) {
                    aiErrorFromThisEditor = false
                    viewModel.resetAiExerciseCreationState()
                }
            }
        )
    }

    if (showCreateMissingExercise) {
        CustomExerciseDialog(
            existingExercise = null,
            prefillName = missingExerciseName,
            findSimilar = { viewModel.findSimilarExercise(it) },
            onSave = { createdName, category, equipment, exerciseType, description, supportedFields ->
                customRequestFromThisEditor = true
                customDuplicateExercise = null
                customExerciseErrorMessage = null
                viewModel.createCustomExercise(
                    createdName,
                    category,
                    equipment,
                    exerciseType,
                    description,
                    supportedFields
                )
            },
            onDismiss = { showCreateMissingExercise = false }
        )
    }

    supersetDialogIndex?.let { index ->
        SupersetEditorDialog(
            items = routineItems.value,
            index = index,
            onLink = { direction ->
                routineItems.value = SupersetRules.link(routineItems.value, index, direction)
                supersetDialogIndex = null
                markDirty()
            },
            onUnlink = {
                routineItems.value = SupersetRules.unlink(routineItems.value, index)
                supersetDialogIndex = null
                markDirty()
            },
            onDismiss = { supersetDialogIndex = null }
        )
    }

    // Exercise detail: no live Add Set (this is a routine, not a running workout), but the pen
    // opens the full editor so a custom exercise's supported fields can be fixed in place. The
    // sheet reads the live row so the edit is visible as soon as it lands.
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
}





@Composable
internal fun planFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DarkBg,
    unfocusedContainerColor = DarkBg,
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = DarkBorder,
    focusedTextColor = TextWhite,
    unfocusedTextColor = TextWhite,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TextMuted
)

@Composable
private fun <T> kotlinx.coroutines.flow.StateFlow<T>.collectAsStateWithLifecycleCompat(): androidx.compose.runtime.State<T> =
    collectAsState()
