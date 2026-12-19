package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CustomRoutinePromptState
import com.example.data.model.RoutineParser
import com.example.data.model.SavedRoutine
import com.example.ui.components.RoutineExerciseListDisplay
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.ThemeRuntime
import com.example.ui.theme.OnAccent
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.components.dialogs.SelectRoutineDayDialog

private data class PromptRoutineExample(
    val title: String,
    val prompt: String
)

/** Lets the start-day picker survive recreation instead of silently vanishing on rotation. */
private val promptSavedRoutineSaver = listSaver<SavedRoutine?, Any>(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromptWorkoutRoutineDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onNavigateToSavedRoutines: () -> Unit,
    onStartWorkoutDirectly: () -> Unit
) {
    val promptState by viewModel.customRoutinePromptState.collectAsStateWithLifecycle()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    var routineNameInput by rememberSaveable { mutableStateOf("") }
    var promptTextInput by rememberSaveable { mutableStateOf("") }
    var showDayPickerForRoutine by rememberSaveable(stateSaver = promptSavedRoutineSaver) {
        mutableStateOf<SavedRoutine?>(null)
    }
    // Inputs as they were when the last generation was started, and whether its save is
    // already running: isSaved only flips after the IO transaction lands, so without this a
    // second tap (or Save then Start) inside that window enqueues a duplicate routine.
    var promptAtGeneration by rememberSaveable { mutableStateOf("") }
    var nameAtGeneration by rememberSaveable { mutableStateOf("") }
    var promptSaveInFlight by remember { mutableStateOf(false) }

    // Abandoning an unsaved generation clears it, so reopening the dialog cannot resurrect a
    // routine the athlete walked away from as if it were current.
    fun dismissPromptDialog() {
        val success = promptState as? CustomRoutinePromptState.Success
        if (success != null && !success.isSaved) viewModel.resetCustomRoutinePromptState()
        onDismiss()
    }

    // Edits made while generation was Loading must not leave a Success card describing the
    // old inputs once it lands; any later divergence from the generated-for inputs clears it.
    LaunchedEffect(promptState, promptTextInput, routineNameInput) {
        if (promptState is CustomRoutinePromptState.Success &&
            (promptTextInput != promptAtGeneration || routineNameInput != nameAtGeneration)
        ) {
            viewModel.resetCustomRoutinePromptState()
        }
    }

    val examplePrompts = listOf(
        PromptRoutineExample(
            title = stringResource(R.string.plan_example_upper_lower_title),
            prompt = stringResource(R.string.plan_example_upper_lower_prompt)
        ),
        PromptRoutineExample(
            title = stringResource(R.string.plan_example_full_body_title),
            prompt = stringResource(R.string.plan_example_full_body_prompt)
        ),
        PromptRoutineExample(
            title = stringResource(R.string.plan_example_calisthenics_title),
            prompt = stringResource(R.string.plan_example_calisthenics_prompt)
        )
    )

    Dialog(
        onDismissRequest = { dismissPromptDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ThemeRuntime.palette.scrim.copy(alpha = 0.7f))
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.92f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, DarkBorder, RoundedCornerShape(20.dp))
                    .testTag("prompt_routine_dialog_surface"),
                color = DarkSurface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Top Bar Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceVariant)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(ElectricCyan.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoFixHigh,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.plan_prompt_routine_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                                Text(
                                    text = stringResource(R.string.plan_prompt_routine_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = { dismissPromptDialog() },
                            modifier = Modifier.testTag("close_prompt_routine_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.plan_action_close),
                                tint = TextMuted
                            )
                        }
                    }

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Instruction / Info Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkBg),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(R.string.plan_prompt_coach_hint),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.plan_prompt_coach_description),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    lineHeight = 18.sp
                                )
                            }
                        }

                        // Quick Example Chips
                        Column {
                            Text(
                                text = stringResource(R.string.plan_tap_to_try_examples),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                examplePrompts.forEach { example ->
                                    Box(
                                        modifier = Modifier
                                            .background(DarkSurfaceVariant, RoundedCornerShape(8.dp))
                                            .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
                                            .clickable {
                                                promptTextInput = example.prompt
                                                routineNameInput = example.title
                                                viewModel.resetCustomRoutinePromptState()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = example.title,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = ElectricCyan,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Routine Name (Optional)
                        OutlinedTextField(
                            value = routineNameInput,
                            onValueChange = {
                                routineNameInput = it
                                if (promptState is CustomRoutinePromptState.Success ||
                                    promptState is CustomRoutinePromptState.Error
                                ) {
                                    viewModel.resetCustomRoutinePromptState()
                                }
                            },
                            label = { Text(stringResource(R.string.plan_routine_name_optional)) },
                            placeholder = { Text(stringResource(R.string.plan_prompt_name_hint)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedLabelColor = ElectricCyan,
                                unfocusedLabelColor = TextMuted,
                                focusedContainerColor = DarkBg,
                                unfocusedContainerColor = DarkBg
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prompt_routine_name_input")
                        )

                        // User Prompt Text Field
                        Column {
                            Text(
                                text = stringResource(R.string.plan_prompt_request_label),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = promptTextInput,
                                onValueChange = {
                                    promptTextInput = it
                                    if (promptState is CustomRoutinePromptState.Success ||
                                        promptState is CustomRoutinePromptState.Error
                                    ) {
                                        viewModel.resetCustomRoutinePromptState()
                                    }
                                },
                                placeholder = {
                                    Text(
                                        stringResource(R.string.plan_prompt_request_hint),
                                        color = TextMuted.copy(alpha = 0.6f),
                                        fontSize = 13.sp
                                    )
                                },
                                minLines = 4,
                                maxLines = 8,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedContainerColor = DarkBg,
                                    unfocusedContainerColor = DarkBg
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("prompt_routine_text_input")
                            )
                        }

                        // Error Banner (when prompt is gibberish or too vague)
                        AnimatedVisibility(
                            visible = promptState is CustomRoutinePromptState.Error,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            val errorState = promptState as? CustomRoutinePromptState.Error
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("prompt_routine_error_banner"),
                                colors = CardDefaults.cardColors(containerColor = FireRed.copy(alpha = 0.12f)),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, FireRed)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = stringResource(R.string.plan_error_a11y),
                                        tint = FireRed,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.plan_prompt_error_title),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = FireRed
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = errorState?.reason
                                                ?: stringResource(R.string.plan_prompt_error_default),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextWhite,
                                            lineHeight = 18.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(R.string.plan_prompt_error_tip),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }
                        }

                        // Success Card & Formatted Workout
                        AnimatedVisibility(
                            visible = promptState is CustomRoutinePromptState.Success,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            val successState = promptState as? CustomRoutinePromptState.Success
                            if (successState != null) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("prompt_routine_success_card"),
                                    colors = CardDefaults.cardColors(containerColor = DarkBg),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MintGreen)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f, fill = false),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MintGreen,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.plan_prompt_success_title),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MintGreen,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            // Save Action Button
                                            Button(
                                                onClick = {
                                                    if (!promptSaveInFlight) {
                                                        promptSaveInFlight = true
                                                        viewModel.saveCustomPromptRoutine(successState.routine) {
                                                            promptSaveInFlight = false
                                                        }
                                                    }
                                                },
                                                enabled = !successState.isSaved && !promptSaveInFlight,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (successState.isSaved) DarkSurfaceVariant else MintGreen,
                                                    contentColor = if (successState.isSaved) MintGreen else OnAccent,
                                                    disabledContainerColor = DarkSurfaceVariant,
                                                    disabledContentColor = MintGreen
                                                ),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("save_prompt_routine_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (successState.isSaved) Icons.Default.BookmarkAdded else Icons.Default.Bookmark,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(
                                                        if (successState.isSaved) R.string.plan_action_saved else R.string.plan_action_save
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.plan_prompt_success_summary,
                                                successState.routine.daysPerWeek,
                                                successState.routine.name,
                                                successState.exerciseCount,
                                                successState.routine.daysPerWeek
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextWhite
                                        )

                                        if (successState.isSaved) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(MintGreen.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                                    .border(1.dp, MintGreen.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.BookmarkAdded,
                                                        contentDescription = null,
                                                        tint = MintGreen,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = stringResource(R.string.plan_prompt_saved_note),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MintGreen
                                                    )
                                                }
                                            }
                                        }

                                        // Dynamic exercises created badge
                                        if (successState.newExercisesCreated.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(ElectricCyan.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                                    .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                    .padding(10.dp)
                                            ) {
                                                Column {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Default.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = ElectricCyan,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = pluralStringResource(
                                                                R.plurals.plan_added_new_exercises,
                                                                successState.newExercisesCreated.size,
                                                                successState.newExercisesCreated.size
                                                            ),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = ElectricCyan
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    successState.newExercisesCreated.forEach { ex ->
                                                        Text(
                                                            text = stringResource(
                                                                R.string.plan_new_exercise_bullet,
                                                                ex.name,
                                                                ex.category,
                                                                ex.equipment
                                                            ),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextWhite
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))
                                        val parsedDays = remember(successState.routine.exercisesJson, allExercises) {
                                            RoutineParser.parseDays(successState.routine.exercisesJson, allExercises)
                                        }
                                        var isPreviewExpanded by remember { mutableStateOf(true) }

                                        RoutineExerciseListDisplay(
                                            routine = successState.routine,
                                            allExercises = allExercises,
                                            isExpanded = isPreviewExpanded,
                                            onToggleExpand = { isPreviewExpanded = !isPreviewExpanded }
                                        )

                                        Spacer(modifier = Modifier.height(16.dp))

                                        // Start Workout Button (1-click launchable)
                                        Button(
                                            onClick = {
                                                if (promptSaveInFlight) {
                                                    // A save is already running; starting from it
                                                    // here would enqueue a second routine.
                                                } else if (!successState.isSaved) {
                                                    promptSaveInFlight = true
                                                    viewModel.saveCustomPromptRoutine(
                                                        successState.routine,
                                                        onSaved = { savedId ->
                                                            promptSaveInFlight = false
                                                            val savedRoutine = successState.routine.copy(id = savedId)
                                                            if (parsedDays.size > 1) {
                                                                showDayPickerForRoutine = savedRoutine
                                                            } else {
                                                                viewModel.startRoutineWorkout(savedRoutine)
                                                                onStartWorkoutDirectly()
                                                            }
                                                        },
                                                        onFailed = { promptSaveInFlight = false }
                                                    )
                                                } else {
                                                    if (parsedDays.size > 1) {
                                                        showDayPickerForRoutine = successState.routine
                                                    } else {
                                                        viewModel.startRoutineWorkout(successState.routine)
                                                        onStartWorkoutDirectly()
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .testTag("start_prompt_routine_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = OnAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.plan_start_workout_now),
                                                color = OnAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        if (successState.isSaved) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            OutlinedButton(
                                                onClick = onNavigateToSavedRoutines,
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(44.dp)
                                                    .testTag("view_saved_routines_from_prompt_button")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.plan_go_to_saved_routines),
                                                    color = ElectricCyan,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    // Footer Bottom Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceVariant)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { dismissPromptDialog() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text(stringResource(R.string.plan_action_cancel), color = TextMuted)
                        }

                        Button(
                            onClick = {
                                promptAtGeneration = promptTextInput
                                nameAtGeneration = routineNameInput
                                viewModel.generateRoutineFromCustomPrompt(
                                    userPrompt = promptTextInput,
                                    customName = routineNameInput
                                )
                            },
                            enabled = promptTextInput.isNotBlank() && promptState !is CustomRoutinePromptState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(2f)
                                .height(46.dp)
                                .testTag("generate_prompt_routine_button")
                        ) {
                            if (promptState is CustomRoutinePromptState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = OnAccent,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    stringResource(R.string.plan_generating_routine),
                                    color = OnAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = OnAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    stringResource(R.string.plan_generate_routine),
                                    color = OnAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showDayPickerForRoutine != null) {
            val pickerDays = remember(showDayPickerForRoutine, allExercises) {
                RoutineParser.parseDays(showDayPickerForRoutine!!.exercisesJson, allExercises)
            }
            SelectRoutineDayDialog(
                routineName = showDayPickerForRoutine!!.name,
                days = pickerDays,
                onSelectDay = { day ->
                    val r = showDayPickerForRoutine!!
                    viewModel.startRoutineWorkout(r, targetWeekday = day.weekday)
                    showDayPickerForRoutine = null
                    onStartWorkoutDirectly()
                },
                onDismiss = { showDayPickerForRoutine = null }
            )
        }
    }
}
