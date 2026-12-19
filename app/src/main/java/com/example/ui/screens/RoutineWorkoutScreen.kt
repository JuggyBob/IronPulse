package com.example.ui.screens
import com.example.ui.components.ExpressiveProgressBar
import com.example.ui.components.AnimatedCounterText

import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ActiveRoutineWorkoutState
import com.example.data.model.EffortDisplay
import com.example.data.model.Exercise
import com.example.data.model.DistanceFormat
import com.example.data.model.ExerciseType
import com.example.data.model.WeightUnit
import com.example.data.model.WeightConversion
import com.example.data.model.LoggedSet
import com.example.data.model.RoutineParser
import com.example.data.model.WorkoutMetrics
import com.example.ui.components.RestTimerDockedButton
import com.example.ui.components.RestTimerDialog
import com.example.ui.components.LocalLiquidGlassEnabled
import com.example.ui.components.liquidGlass
import com.example.ui.components.liquidGlassBackdrop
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
import com.example.ui.theme.OnDanger
import com.example.ui.components.dialogs.ExerciseDetailDialog
import com.example.ui.components.ExerciseEditorDialog
import com.example.ui.components.WorkoutTimerBadge
import kotlinx.coroutines.flow.map
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import com.example.ui.components.dialogs.ExitRoutineWorkoutDialog
import com.example.ui.components.dialogs.FinishRoutineWorkoutDialog
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

@Composable
fun RoutineWorkoutScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    /*
     * The workout state to draw, when the screen is being animated out.
     *
     * The view model has already cleared the active workout by then, and without a snapshot the
     * exiting screen would flash its "no active workout" placeholder while it slides away.
     */
    workoutSnapshot: ActiveRoutineWorkoutState? = null
) {
    val context = LocalContext.current
    val droppedDuplicateExercise by viewModel.droppedDuplicateExercise.collectAsStateWithLifecycle()
    val duplicateWarningText = stringResource(R.string.workout_duplicate_prescription_warning, droppedDuplicateExercise.orEmpty())
    LaunchedEffect(droppedDuplicateExercise) {
        if (droppedDuplicateExercise != null) {
            Toast.makeText(context, duplicateWarningText, Toast.LENGTH_LONG).show()
            viewModel.consumeDroppedDuplicateExercise()
        }
    }

    val liveWorkout by viewModel.activeRoutineWorkout.collectAsStateWithLifecycle()
    // 27-003: live state wins; the snapshot is only the exit-animation fallback once live is cleared.
    val activeWorkout = liveWorkout ?: workoutSnapshot
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    // Weights live in kilograms; this is the unit the athlete reads and types in
    val weightUnit by viewModel.weightUnit.collectAsStateWithLifecycle()
    val effortDisplay by viewModel.appSettings
        .map { it.effortDisplay }
        .collectAsStateWithLifecycle(initialValue = EffortDisplay.RIR)
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val exerciseDefaultRests by viewModel.exerciseDefaultRests.collectAsStateWithLifecycle()
    val unit = weightUnit.suffix
    // Follows the "Autoplay exercise demos" setting, so the animation a routine workout shows behaves
    // like the one in the catalog instead of always looping.
    val autoplayExerciseDemos by viewModel.appSettings
        .map { it.autoplayExerciseDemos }
        .collectAsStateWithLifecycle(initialValue = true)
    val materialExpressive3 by viewModel.appSettings
        .map { it.materialExpressive3 }
        .collectAsStateWithLifecycle(initialValue = false)
    // When the workout in progress was last written to disk, for the "auto saved" indicator.
    val lastAutoSaveAt by viewModel.lastAutoSaveAt.collectAsStateWithLifecycle()
    val glassEnabled = LocalLiquidGlassEnabled.current
    val actionBarShape = RoundedCornerShape(16.dp)

    if (activeWorkout == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(DarkBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.routine_workout_none_active),
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    val workout = activeWorkout!!
    var showExitDialog by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showRestTimerDialog by rememberSaveable { mutableStateOf(false) }
    var finishNotes by remember { mutableStateOf("") }
    // The exercise the athlete tapped the name of. Same dialog as the Exercises tab, opened without
    // leaving the workout: the timer keeps running and the set numbering stays where it was.
    var exerciseShowingDetails by remember { mutableStateOf<Exercise?>(null) }
    var actionBarBounds by remember { mutableStateOf<Rect?>(null) }

    BackHandler {
        showExitDialog = true
    }

    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val currentAppSettings by rememberUpdatedState(appSettings)

    // Live elapsed session timer, pausable via the badge. Elapsed excludes paused spans:
    // banked accumulated millis plus the current running segment.
    var elapsedTimeSeconds by remember(workout.startTime) {
        val segmentStart = workout.timerSegmentStartMillis.takeIf { it > 0L } ?: workout.startTime
        mutableLongStateOf(
            if (workout.timerPaused) workout.timerAccumulatedMillis / 1000
            else (workout.timerAccumulatedMillis +
                (System.currentTimeMillis() - segmentStart).coerceAtLeast(0L)) / 1000
        )
    }

    LaunchedEffect(workout.startTime, workout.timerPaused, workout.timerSegmentStartMillis, workout.timerAccumulatedMillis) {
        while (true) {
            val segmentStart = workout.timerSegmentStartMillis.takeIf { it > 0L } ?: workout.startTime
            val now = System.currentTimeMillis()
            elapsedTimeSeconds = if (workout.timerPaused) {
                workout.timerAccumulatedMillis / 1000
            } else {
                (workout.timerAccumulatedMillis + (now - segmentStart).coerceAtLeast(0L)) / 1000
            }
            delay(1000)
        }
    }

    // Inactivity auto-pause (optional, Settings): any pointer activity on this screen counts.
    var lastInteractionMillis by remember(workout.startTime) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(workout.startTime, appSettings.autoPauseWorkoutInactivityEnabled,
        appSettings.workoutInactivityTimeoutSeconds, workout.timerPaused) {
        if (appSettings.autoPauseWorkoutInactivityEnabled && !workout.timerPaused) {
            while (true) {
                delay(5000)
                if (System.currentTimeMillis() - lastInteractionMillis >
                    appSettings.workoutInactivityTimeoutSeconds * 1000L) {
                    viewModel.pauseActiveWorkoutTimer()
                    break
                }
            }
        }
    }

    // 27-012: flush the draft shortly after the last edit (and on pause) instead of
    // waiting for the periodic autosave tick, so a kill cannot lose or resurrect changes.
    LaunchedEffect(workout) {
        delay(1_500)
        viewModel.saveActiveWorkoutDraftNow()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                if (currentAppSettings.autoPauseWorkoutOnClose) {
                    viewModel.pauseActiveWorkoutTimer()
                }
                lifecycleOwner.lifecycleScope.launch { viewModel.saveActiveWorkoutDraftNow() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val minutes = elapsedTimeSeconds / 60
    val seconds = elapsedTimeSeconds % 60
    val timerFormatted = "%02d:%02d".format(minutes, seconds)

    val totalSetsCount = workout.sets.size
    val completedSetsCount = workout.sets.count { it.isCompleted }
    val progressFraction = if (totalSetsCount > 0) completedSetsCount.toFloat() / totalSetsCount.toFloat() else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastInteractionMillis = System.currentTimeMillis()
                    }
                }
            }
    ) {
        // The whole screen lifts with the keyboard.
        //
        // This is a list of weight and rep fields, and the set the athlete is editing is often the
        // last one on screen. Without this, the keyboard rose over the bottom of the list and covered
        // the very field they had just tapped, so they were typing blind. Resizing the root rather
        // than each row is what makes the list reflow and scroll to reveal the focused field, and it
        // keeps the top bar visible so exiting the workout stays possible mid edit.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .liquidGlassBackdrop(
                    enabled = glassEnabled,
                    bounds = actionBarBounds,
                    cornerRadius = 16.dp,
                    blurRadius = 30.dp,
                    scrimAlpha = 0.28f
                )
        ) {
            // === TOP BAR ===
            Surface(
                color = DarkSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Exit / Stop Button
                        IconButton(
                            onClick = { showExitDialog = true },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("exit_routine_workout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.routine_workout_exit_action),
                                tint = FireRed
                            )
                        }

                        // Title & Subtitle
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = workout.routineName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.routine_workout_exercises_in_progress,
                                    workout.exercises.size, workout.exercises.size
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 2
                            )
                        }

                        // Live timer badge with the auto save cloud inside it, on the left of the
                        // time. The cloud says the session is written down, and pops a check when
                        // a save lands.
                        WorkoutTimerBadge(
                            timerText = timerFormatted,
                            lastAutoSaveAt = lastAutoSaveAt,
                            timerColor = MintGreen,
                            isPaused = workout.timerPaused,
                            onClick = { viewModel.toggleActiveWorkoutTimer() }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Progress Bar
                    ExpressiveProgressBar(
                        progress = progressFraction,
                        expressive = materialExpressive3,
                        color = MintGreen,
                        trackColor = DarkSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        height = 4.dp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (workout.dayNote.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .background(DarkBg, RoundedCornerShape(10.dp))
                            .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = workout.dayNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                ActiveWorkoutInterface(
                    exercises = workout.exercises,
                    sets = workout.sets,
                    unit = weightUnit,
                    workoutKey = workout.startTime,
                    routineItems = workout.routineItems,
                    allExercises = allExercises,
                    materialExpressive3 = materialExpressive3,
                    bottomPadding = 112.dp,
                    onAddSet = { viewModel.addSetToRoutineWorkout(it) },
                    onAddDropSet = { viewModel.addDropSetToRoutineWorkout(it) },
                    onToggleSetComplete = { setToUpdate, completed ->
                        // Mirror the controller's sameSet matching so the rest timer below only
                        // runs for a set that still exists in the live workout (27-011).
                        fun sameSet(a: LoggedSet, b: LoggedSet): Boolean =
                            (b.setUid.isNotBlank() && a.setUid == b.setUid) ||
                                (b.id != 0L && a.id == b.id) ||
                                (a.exerciseId == b.exerciseId &&
                                    a.setNumber == b.setNumber &&
                                    a.parentSetUid == b.parentSetUid &&
                                    a.dropIndex == b.dropIndex)
                        val liveSet = workout.sets.firstOrNull { sameSet(it, setToUpdate) }
                        if (liveSet != null) {
                            val applied = viewModel.toggleRoutineWorkoutSetCompletion(setToUpdate, completed)
                            val parent = setToUpdate.parentSetUid?.let { uid ->
                                workout.sets.firstOrNull { it.setUid == uid }
                            }
                            val branchAlreadyCompleted = parent?.isCompleted == true
                            val anyOtherIncomplete = workout.sets.any {
                                !it.isCompleted && !sameSet(it, setToUpdate)
                            }
                            if (applied && !liveSet.isCompleted && completed && !liveSet.isWarmup &&
                                !branchAlreadyCompleted && anyOtherIncomplete
                            ) {
                                val index = workout.exercises.indexOfFirst {
                                    it.id == liveSet.exerciseId
                                }
                                val item = workout.routineItems.getOrNull(index)
                                val rest = WorkoutMetrics.effectiveRestSeconds(
                                    liveSet,
                                    item?.restSeconds ?: 0
                                )
                                if (rest > 0) {
                                    viewModel.startRestTimer(rest, liveSet.exerciseName)
                                }
                            }
                        }
                    },
                    onUpdateSet = { setToUpdate, updatedSet ->
                        viewModel.updateRoutineWorkoutSet(setToUpdate, updatedSet)
                    },
                    onDeleteSet = { viewModel.deleteRoutineWorkoutSet(it) },
                    onRestoreSets = { viewModel.restoreRoutineWorkoutSets(it) },
                    onAddExercise = { viewModel.addExerciseToRoutineWorkout(it) },
                    onRemoveExercise = { viewModel.removeExerciseFromRoutineWorkout(it) },
                    onRestoreExercise = { viewModel.restoreExerciseToRoutineWorkout(it) },
                    onMoveExercise = { from, to -> viewModel.moveRoutineExercise(from, to) },
                    effortDisplay = effortDisplay,
                    onLinkSuperset = { id, direction -> viewModel.linkRoutineSuperset(id, direction) },
                    onUnlinkSuperset = { id -> viewModel.unlinkRoutineSuperset(id) },
                    onShowDetails = { exerciseShowingDetails = it },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // === FLOATING BOTTOM ACTION BAR WITH REST TIMER ===
        // The active workout is rendered instead of the main navigation host, so there is no
        // floating dock to clear here. The action bar belongs at the bottom edge, as it was before
        // the navigation clearance was added for the tab screens.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            // Small button on the lower left (right on top of the number of sets completed)
            RestTimerDockedButton(
                viewModel = viewModel,
                onOpenDialog = { showRestTimerDialog = true },
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                    .onGloballyPositioned { actionBarBounds = it.boundsInRoot() }
                    .then(
                        if (glassEnabled) {
                            Modifier.liquidGlass(
                                shape = actionBarShape,
                                enabled = true,
                                tint = ElectricCyan,
                                cornerRadius = 16.dp,
                                elevation = 14.dp,
                                // The set list behind this bar is blurred by liquidGlassBackdrop.
                                // A lighter body lets that real blur show instead of painting the
                                // old top-lit white gradient over it.
                                backdropBlurred = true
                            )
                        } else {
                            Modifier
                        }
                    ),
                shape = actionBarShape,
                color = if (glassEnabled) Color.Transparent else DarkSurface,
                border = if (glassEnabled) {
                    null
                } else {
                    androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                },
                shadowElevation = if (glassEnabled) 0.dp else 8.dp
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    // 27-015: at large font scales the counts plus both buttons no longer fit
                    // on one row, so stack the buttons under the counts instead of clipping
                    // the Finish button off the right edge. Unchanged at normal scales.
                    val stackBar = LocalDensity.current.fontScale > 1.25f || maxWidth < 300.dp
                    val counts: @Composable (Modifier) -> Unit = { countsModifier ->
                        Column(modifier = countsModifier) {
                            AnimatedCounterText(
                                text = stringResource(
                                    R.string.routine_workout_sets_completed,
                                    completedSetsCount, totalSetsCount
                                ),
                                expressive = materialExpressive3,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (completedSetsCount == totalSetsCount && totalSetsCount > 0) MintGreen else TextWhite
                            )
                            Text(
                                text = stringResource(R.string.routine_workout_elapsed, timerFormatted),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                    val buttons: @Composable () -> Unit = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Stop / Exit Button
                        OutlinedButton(
                            onClick = { showExitDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FireRed),
                            border = androidx.compose.foundation.BorderStroke(1.dp, FireRed.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("routine_exit_bottom_button")
                        ) {
                            Text(
                                text = stringResource(R.string.routine_workout_exit_button),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        // Finish Button
                        Button(
                            onClick = { showFinishDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("routine_finish_bottom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = OnAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.routine_workout_finish_button),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnAccent
                            )
                        }
                        }
                    }
                    if (stackBar) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            counts(Modifier.fillMaxWidth())
                            buttons()
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            counts(Modifier.weight(1f))
                            buttons()
                        }
                    }
                }
            }
        }
    }

    // === REST TIMER DIALOG ===
    if (showRestTimerDialog) {
        RestTimerDialog(
            viewModel = viewModel,
            onDismiss = { showRestTimerDialog = false }
        )
    }

    // === EXERCISE DETAIL DIALOG ===
    // The same dialog the Exercises tab opens, reused rather than rebuilt. It is what the athlete
    // sees when they tap an exercise name, and it has to be the same component or the two views of
    // one exercise drift apart the first time either changes.
    //
    // Media is attached from the Exercises tab only: the picker lives there with the edit flow, and
    // two pickers competing for one content uri is how a workout ends up with the wrong video.
    exerciseShowingDetails?.let { detailExercise ->
        ExerciseDetailDialog(
            exercise = detailExercise,
            unit = unit,
            onAddSet = {
                exerciseShowingDetails = null
                viewModel.addSetToRoutineWorkout(detailExercise)
            },
            onDismiss = { exerciseShowingDetails = null },
            autoplayDemos = autoplayExerciseDemos,
            // No pen while a workout is running: an exercise's fields are not something to change
            // mid set. See the comment on the editor below.
            onEdit = null,
            defaultRestSeconds = exerciseDefaultRests[detailExercise.id] ?: 0,
            onDefaultRestChange = { seconds ->
                viewModel.setExerciseDefaultRest(detailExercise.id, seconds)
            }
        )
    }

    // === EXIT CONFIRMATION DIALOG ===
    if (showExitDialog) {
        ExitRoutineWorkoutDialog(
            onConfirm = {
                showExitDialog = false
                viewModel.stopRoutineWorkout()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    // === FINISH WORKOUT DIALOG ===
    if (showFinishDialog) {
        FinishRoutineWorkoutDialog(
            completedSetsCount = completedSetsCount,
            totalSetsCount = totalSetsCount,
            timerFormatted = timerFormatted,
            notes = finishNotes,
            onNotesChange = { finishNotes = it },
            onConfirm = {
                showFinishDialog = false
                viewModel.finishRoutineWorkout(finishNotes)
            },
            onDismiss = { showFinishDialog = false }
        )
    }
}
