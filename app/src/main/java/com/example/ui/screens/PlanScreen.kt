/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.ui.components.ExerciseDetailDialog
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

private data class PlanEditorTarget(val routine: SavedRoutine?)

@Composable
fun PlanScreen(
    viewModel: MainViewModel,
    onLaunchRoutine: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPage by remember { mutableStateOf(0) }
    var editorTarget by remember { mutableStateOf<PlanEditorTarget?>(null) }
    var lastEditorTarget by remember { mutableStateOf<PlanEditorTarget?>(null) }
    var createRoutineForAssignment by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var pendingAssignment by remember { mutableStateOf<Pair<Long, Int>?>(null) }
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
            exit = slideOutHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetX = { it }
            ) + fadeOut(tween(150))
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

        if (routines.isEmpty()) {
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
        modifier = Modifier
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
        allExercises.firstOrNull {
            it.id == item.exerciseId || it.name.equals(item.exerciseName, ignoreCase = true)
        }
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
    val slots by viewModel.scheduleSlots.collectAsStateWithLifecycleCompat()
    val routines by viewModel.savedRoutines.collectAsStateWithLifecycleCompat()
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

        if (schedules.isEmpty()) {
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
                    schedule to slots.firstOrNull {
                        it.scheduleId == schedule.id && it.weekday == weekday
                    }
                }
                ScheduleCard(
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
    schedule: SchedulePlan,
    active: Boolean,
    expanded: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelected: () -> Unit,
    days: List<Pair<SchedulePlan, ScheduleDaySlot?>>,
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
        modifier = Modifier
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
                    days.forEach { (_, slot) ->
                        val routine = slot?.routineId?.let(routineById::get)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkBg, RoundedCornerShape(10.dp))
                                .clickable { onDayClick(slot?.weekday ?: 1) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                Weekday.shortName(slot?.weekday ?: 1),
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
private fun ScheduleInfoDialog(
    existing: SchedulePlan?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var goal by remember { mutableStateOf(existing?.goal ?: PlanGoals.all.first()) }
    var goalOpen by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { visible = true }

    fun closeWithAnimation() {
        if (!visible) return
        visible = false
        scope.launch {
            delay(150)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = { closeWithAnimation() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxDialogHeight = maxHeight * 0.9f
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(180)) +
                    scaleIn(tween(220), initialScale = 0.96f),
                exit = fadeOut(tween(140)) +
                    scaleOut(tween(170), targetScale = 0.97f)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .heightIn(max = maxDialogHeight)
                        .animateContentSize(tween(220))
                        .testTag("schedule_info_dialog"),
                    color = DarkSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, DarkBorder),
                    shadowElevation = 18.dp
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stringResource(
                                        if (existing == null) R.string.plan_create_schedule
                                        else R.string.plan_edit_schedule
                                    ),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                                Text(
                                    stringResource(R.string.plan_schedule_info_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            IconButton(onClick = { closeWithAnimation() }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.plan_action_close),
                                    tint = TextMuted
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(stringResource(R.string.plan_schedule_name_label)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = planFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("schedule_name_input")
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text(stringResource(R.string.plan_description_optional)) },
                                placeholder = { Text(stringResource(R.string.plan_schedule_description_hint)) },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                colors = planFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            val goalLabels = PlanGoals.all.associateWith {
                                PlanGoals.label(context, it)
                            }
                            AnimatedDropdownField(
                                label = stringResource(R.string.plan_goal_strategy_label),
                                value = goalLabels[goal] ?: PlanGoals.label(context, goal),
                                icon = Icons.Default.Flag,
                                accent = ElectricCyan,
                                options = goalLabels.values.toList(),
                                expanded = goalOpen,
                                onExpandedChange = { goalOpen = it },
                                onOptionSelected = { displayed ->
                                    goalLabels.entries
                                        .firstOrNull { it.value == displayed }
                                        ?.key
                                        ?.let { goal = it }
                                    goalOpen = false
                                },
                                fieldTestTag = "schedule_goal_dropdown",
                                optionTestTagPrefix = "schedule_goal_option"
                            )
                            Text(
                                text = PlanGoals.description(context, goal),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                lineHeight = 16.sp,
                                modifier = Modifier
                                    .animateContentSize(tween(180))
                                    .testTag("schedule_goal_description")
                            )
                            Spacer(Modifier.height(2.dp))
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { closeWithAnimation() }) {
                                Text(stringResource(R.string.plan_action_cancel), color = TextMuted)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    if (name.isNotBlank()) {
                                        onSave(name.trim(), description.trim(), goal)
                                    }
                                },
                                enabled = name.isNotBlank(),
                                shape = RoundedCornerShape(11.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = OnAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("schedule_info_save")
                            ) {
                                Text(
                                    stringResource(R.string.plan_action_save),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartScheduleDialog(
    schedule: SchedulePlan,
    assignedDays: List<Pair<Int, SavedRoutine>>,
    onSelect: (Int, SavedRoutine) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column {
                Text(
                    stringResource(R.string.plan_start_a_workout),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    schedule.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            if (assignedDays.isEmpty()) {
                Text(
                    stringResource(R.string.plan_start_schedule_no_days),
                    color = TextMuted
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.plan_start_schedule_choose_day),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    assignedDays.forEach { (weekday, routine) ->
                        val exerciseCount = RoutineParser
                            .parseSingleWorkout(routine.exercisesJson, emptyList())
                            .size
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkBg, RoundedCornerShape(12.dp))
                                .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                                .clickable { onSelect(weekday, routine) }
                                .padding(12.dp)
                                .testTag("plan_start_schedule_day_$weekday"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(ElectricCyan.copy(alpha = 0.13f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    Weekday.shortName(weekday),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    routine.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    pluralStringResource(
                                        R.plurals.plan_start_schedule_exercise_goal,
                                        exerciseCount,
                                        exerciseCount,
                                        PlanGoals.label(context, schedule.goal)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = stringResource(
                                    R.string.plan_start_routine_a11y,
                                    routine.name
                                ),
                                tint = ElectricCyan
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.plan_action_close), color = TextMuted)
            }
        }
    )
}

@Composable
private fun AssignRoutineDialog(
    schedule: SchedulePlan,
    weekday: Int,
    routines: List<SavedRoutine>,
    selectedRoutineId: Long?,
    onSelect: (Long?) -> Unit,
    onCreateRoutine: () -> Unit,
    onOpenRoutines: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                stringResource(
                    R.string.plan_assign_day_title,
                    Weekday.name(weekday),
                    schedule.name
                ),
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (routines.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.plan_assign_no_routines),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onCreateRoutine,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent)
                    ) { Text(stringResource(R.string.plan_create_routine)) }
                    OutlinedButton(onClick = onOpenRoutines, border = BorderStroke(1.dp, ElectricCyan)) {
                        Text(stringResource(R.string.plan_open_routines), color = ElectricCyan)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    routines.forEach { routine ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (routine.id == selectedRoutineId) ElectricCyan.copy(alpha = 0.15f)
                                    else DarkBg,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelect(routine.id) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(routine.name, color = TextWhite, fontWeight = FontWeight.SemiBold)
                                Text(
                                    pluralStringResource(
                                        R.plurals.plan_exercise_count,
                                        RoutineParser.parseSingleWorkout(routine.exercisesJson, emptyList()).size,
                                        RoutineParser.parseSingleWorkout(routine.exercisesJson, emptyList()).size
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            if (routine.id == selectedRoutineId) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = ElectricCyan)
                            }
                        }
                    }
                    TextButton(onClick = { onSelect(null) }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(R.string.plan_assign_clear_day),
                            color = CoralOrange
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.plan_action_close), color = TextMuted)
            }
        }
    )
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(18.dp),
        title = { Text(title, color = TextWhite, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = TextMuted) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    stringResource(R.string.plan_action_delete),
                    color = CoralOrange,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.plan_action_cancel), color = TextMuted) } }
    )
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
    var exerciseShowingDetails by remember { mutableStateOf<Exercise?>(null) }
    var name by remember { mutableStateOf(routine?.name.orEmpty()) }
    var description by remember { mutableStateOf(routine?.description.orEmpty()) }
    var showExerciseSearch by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val standaloneGoal = stringResource(R.string.plan_standalone_workout)
    var expandedExerciseIndex by remember { mutableStateOf<Int?>(null) }
    var supersetDialogIndex by remember { mutableStateOf<Int?>(null) }
    val routineItems = remember(routine?.id) {
        mutableStateOf(
            routine?.let { saved ->
                runCatching { RoutineParser.parseSingleWorkout(saved.exercisesJson, allExercises) }
                    .getOrElse { emptyList() }
            }.orEmpty()
        )
    }

    androidx.compose.runtime.LaunchedEffect(routine?.id, allExercises.size) {
        if (routine != null && allExercises.isNotEmpty() && routineItems.value.isEmpty()) {
            routineItems.value = runCatching {
                RoutineParser.parseSingleWorkout(routine.exercisesJson, allExercises)
            }.getOrElse { emptyList() }
        }
    }

    val normalizedItems = routineItems.value.map { item ->
        val fields = allExercises.firstOrNull {
            it.id == item.exerciseId || it.name.equals(item.exerciseName, ignoreCase = true)
        }?.exerciseFields
        val sanitized = if (fields == null) item else item.sanitizedFor(fields)
        sanitized.copy(
            weekday = 0,
            dayTitle = "",
            dayNote = "",
            prescription = RoutineParser.buildPrescription(sanitized)
        )
    }
    val canSave = name.isNotBlank() && normalizedItems.isNotEmpty() && !saving

    fun requestRoutineSuperset(index: Int) {
        val items = routineItems.value
        if (items.size <= 1 || index !in items.indices) return
        val linked = !items[index].supersetGroupId.isNullOrBlank()
        // One valid neighbour at either end: link immediately. A linked pair still opens the
        // dialog so the athlete can unlink it.
        if (!linked && index == 0) {
            routineItems.value = SupersetRules.link(items, index, 1)
            return
        }
        if (!linked && index == items.lastIndex) {
            routineItems.value = SupersetRules.link(items, index, -1)
            return
        }
        supersetDialogIndex = index
    }

    fun saveRoutine() {
        if (!canSave) return
        saving = true
        if (routine == null) {
            viewModel.saveCustomRoutine(
                name = name,
                description = description,
                daysPerWeek = 1,
                goal = standaloneGoal,
                exercises = normalizedItems,
                onSaved = {
                    saving = false
                    onSaved()
                }
            )
        } else {
            viewModel.saveEditedRoutine(
                routine.copy(
                    name = name.trim(),
                    description = description.trim(),
                    exercisesJson = RoutineParser.serializeExercises(normalizedItems),
                    daysPerWeek = 1,
                    modelVersion = 2,
                    scheduleVersion = 1
                ),
                onSaved = {
                    saving = false
                    onSaved()
                }
            )
        }
    }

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
                            if (routine == null) R.string.plan_create_new_routine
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
                    enabled = canSave,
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
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = OnAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            stringResource(
                                if (routine == null) R.string.plan_action_save
                                else R.string.plan_action_update
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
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
                            onValueChange = { name = it },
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
                            onValueChange = { description = it },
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

            itemsIndexed(routineItems.value) { index, item ->
                SelectedRoutineExerciseRow(
                    index = index,
                    item = item,
                    unit = unit,
                    expanded = expandedExerciseIndex == index,
                    supportedFields = allExercises.firstOrNull {
                        it.id == item.exerciseId ||
                            it.name.equals(item.exerciseName, ignoreCase = true)
                    }?.exerciseFields ?: com.example.data.model.ExerciseFieldCatalog.defaultsForType(item.exerciseType),
                    canMoveUp = index > 0,
                    canMoveDown = index < routineItems.value.lastIndex,
                    onMoveUp = {
                        val moved = SupersetRules.moveBlock(routineItems.value, index, index - 1)
                        if (moved != routineItems.value) {
                            routineItems.value = moved
                            expandedExerciseIndex = (index - 1).coerceAtLeast(0)
                        }
                    },
                    onMoveDown = {
                        val moved = SupersetRules.moveBlock(routineItems.value, index, index + 1)
                        if (moved != routineItems.value) {
                            routineItems.value = moved
                            expandedExerciseIndex = (index + 1).coerceAtMost(moved.lastIndex)
                        }
                    },
                    onToggleExpanded = {
                        expandedExerciseIndex = if (expandedExerciseIndex == index) null else index
                    },
                    onShowDetails = {
                        allExercises.firstOrNull {
                            it.id == item.exerciseId ||
                                it.name.equals(item.exerciseName, ignoreCase = true)
                        }?.let { exerciseShowingDetails = it }
                    },
                    onUpdate = { updated ->
                        routineItems.value = routineItems.value.toMutableList().also {
                            it[index] = updated
                        }
                    },
                    onDelete = {
                        routineItems.value = routineItems.value.toMutableList().also {
                            it.removeAt(index)
                        }
                        expandedExerciseIndex = null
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

    if (showExerciseSearch) {
        PlanExerciseSearchDialog(
            allExercises = allExercises,
            alreadyAddedIds = routineItems.value.map { it.exerciseId }.toSet(),
            unitSuffix = unit.suffix,
            onAdd = { exercise ->
                if (routineItems.value.none { it.exerciseId == exercise.id }) {
                    routineItems.value = routineItems.value + defaultRoutineItemFor(
                        exercise,
                        weekday = 0,
                        defaultRestSeconds = exerciseDefaultRests[exercise.id] ?: 0
                    )
                }
            },
            onDismiss = { showExerciseSearch = false }
        )
    }

    supersetDialogIndex?.let { index ->
        SupersetEditorDialog(
            items = routineItems.value,
            index = index,
            onLink = { direction ->
                routineItems.value = SupersetRules.link(routineItems.value, index, direction)
                supersetDialogIndex = null
            },
            onUnlink = {
                routineItems.value = SupersetRules.unlink(routineItems.value, index)
                supersetDialogIndex = null
            },
            onDismiss = { supersetDialogIndex = null }
        )
    }

    // Same read-only sheet as the Create/Edit Routine page: no pen and no live Add Set.
    exerciseShowingDetails?.let { detailExercise ->
        ExerciseDetailDialog(
            exercise = detailExercise,
            unit = unit.suffix,
            onAddSet = null,
            onDismiss = { exerciseShowingDetails = null },
            autoplayDemos = autoplayExerciseDemos,
            onEdit = null
        )
    }
}

@Composable
private fun SupersetEditorDialog(
    items: List<RoutineExerciseItem>,
    index: Int,
    onLink: (Int) -> Unit,
    onUnlink: () -> Unit,
    onDismiss: () -> Unit
) {
    val linked = !items.getOrNull(index)?.supersetGroupId.isNullOrBlank()
    val canPrevious = SupersetRules.canLink(items, index, -1)
    val canNext = SupersetRules.canLink(items, index, 1)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = DarkSurface,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.plan_superset_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Text(
                            text = stringResource(R.string.plan_superset_explanation),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.plan_superset_close_a11y),
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (canPrevious && canNext) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SupersetEditorAction(
                            stringResource(R.string.plan_superset_link_previous),
                            modifier = Modifier.weight(1f)
                        ) { onLink(-1) }
                        SupersetEditorAction(
                            stringResource(R.string.plan_superset_link_following),
                            modifier = Modifier.weight(1f)
                        ) { onLink(1) }
                    }
                } else {
                    if (canPrevious) {
                        SupersetEditorAction(
                            stringResource(R.string.plan_superset_link_previous),
                            Modifier.fillMaxWidth()
                        ) { onLink(-1) }
                    }
                    if (canNext) {
                        SupersetEditorAction(
                            stringResource(R.string.plan_superset_link_following),
                            Modifier.fillMaxWidth()
                        ) { onLink(1) }
                    }
                }
                if (linked) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SupersetEditorAction(
                        stringResource(R.string.plan_superset_unlink),
                        Modifier.fillMaxWidth(),
                        CoralOrange,
                        onUnlink
                    )
                }
            }
        }
    }
}

@Composable
private fun SupersetEditorAction(
    label: String,
    modifier: Modifier = Modifier,
    color: Color = ElectricCyan,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Box(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun planFieldColors() = OutlinedTextFieldDefaults.colors(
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
