/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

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
import com.example.ui.components.dialogs.IronPulseDialog
import com.example.ui.components.dialogs.IronDialogButton
import com.example.ui.components.dialogs.IronDialogButtonRole
import com.example.ui.components.dialogs.IronDialogButtonView
import com.example.ui.screens.planFieldColors

@Composable
fun ScheduleInfoDialog(
    existing: SchedulePlan?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    // 25-003: typed schedule fields survive process death/recreation while the dialog is open.
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var description by rememberSaveable(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var goal by rememberSaveable(existing?.id) { mutableStateOf(existing?.goal ?: PlanGoals.all.first()) }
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IronDialogButtonView(
                                button = IronDialogButton(
                                    text = stringResource(R.string.plan_action_cancel),
                                    role = IronDialogButtonRole.NEUTRAL,
                                    onClick = { closeWithAnimation() }
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IronDialogButtonView(
                                button = IronDialogButton(
                                    text = stringResource(R.string.plan_action_save),
                                    role = IronDialogButtonRole.CONFIRM,
                                    testTag = "schedule_info_save",
                                    enabled = name.isNotBlank(),
                                    onClick = {
                                        if (name.isNotBlank()) {
                                            onSave(name.trim(), description.trim(), goal)
                                        }
                                    }
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
