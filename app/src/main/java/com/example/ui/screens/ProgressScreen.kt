package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.expandVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.R
import com.example.data.localization.localized
import com.example.data.model.Exercise
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.DropSetBranchConnector
import com.example.ui.components.orderedSetRows
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.WeightUnit
import com.example.data.model.WeightConversion
import com.example.data.model.BodyWeightTimeline
import com.example.data.model.ExerciseType
import com.example.data.model.WorkoutMetrics
import com.example.data.model.GeminiSummary
import com.example.data.model.LoggedSet
import com.example.data.model.LoggedSetNumbering
import com.example.data.model.MonthlyExerciseAnalyzer
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.example.data.model.MusclePart
import com.example.data.model.MusclePartResolver
import com.example.data.model.describeCardioSet
import com.example.data.model.describeLoggedSetEffort
import com.example.ui.components.ActivityHeatmapCard
import com.example.ui.components.AiUnavailableDialog
import com.example.ui.components.MarkdownView
import com.example.ui.components.MuscleBodyMap
import com.example.ui.components.WarmupBadge
import com.example.ui.components.ProgressionLineChart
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
import com.example.ui.theme.VioletPurple
import com.example.ui.theme.ThemeRuntime
import com.example.ui.theme.OnAccent
import com.example.data.model.EffortDisplay
import com.example.data.model.EffortScale
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ProgressMetric
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The unit label for whichever progress metric is selected.
 *
 * One-rep-max and total volume are kilogram values, so they follow the athlete's unit. Max reps is a
 * count and has no mass unit at all, so it says "reps".
 */
/** Display-only name for a logged exercise identifier, which stays canonical in history. */
@Composable
private fun localizedExerciseName(name: String, allExercises: List<Exercise>): String {
    val exercise = remember(name, allExercises) {
        allExercises.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
    return if (exercise != null) exercise.localized().name else name
}

@Composable
private fun progressUnitLabel(metric: ProgressMetric, unit: String): String {
    val repsLabel = stringResource(R.string.progress_unit_reps)
    return when (metric) {
        ProgressMetric.MAX_REPS -> repsLabel
        ProgressMetric.TOTAL_VOLUME -> stringResource(R.string.progress_unit_total_volume, unit)
        else -> unit
    }
}


private fun formatWeightDisplay(weight: Double): String {
    return if (weight % 1.0 == 0.0) {
        weight.toInt().toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", weight)
    }
}

@Composable
fun ProgressScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onOpenWorkoutHistory: () -> Unit = {}
) {
    val distinctExercises by viewModel.distinctLoggedExercises.collectAsStateWithLifecycle()
    val selectedExercise by viewModel.selectedExerciseForProgress.collectAsStateWithLifecycle()
    val selectedMetric by viewModel.selectedMetric.collectAsStateWithLifecycle()
    val availableAddedWeights by viewModel.availableAddedWeights.collectAsStateWithLifecycle()
    val selectedAddedWeightFilter by viewModel.selectedAddedWeightFilter.collectAsStateWithLifecycle()
    val chartPointsKg by viewModel.progressChartPoints.collectAsStateWithLifecycle()
    val exerciseHistorySets by viewModel.exerciseHistorySets.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val monthlySummaryState by viewModel.monthlySummaryState.collectAsStateWithLifecycle()
    val savedSummaries by viewModel.savedSummaries.collectAsStateWithLifecycle()
    val isSavedSummariesOpen by viewModel.isSavedSummariesOpen.collectAsStateWithLifecycle()
    val openedSavedSummary by viewModel.openedSavedSummary.collectAsStateWithLifecycle()
    val aiErrorDialog by viewModel.aiErrorDialog.collectAsStateWithLifecycle()
    val activityDays by viewModel.activityDays.collectAsStateWithLifecycle()

    // Weights are stored in kilograms; this is the unit the athlete reads
    val weightUnit by viewModel.weightUnit.collectAsStateWithLifecycle()
    val effortDisplay by viewModel.appSettings
        .map { it.effortDisplay }
        .collectAsStateWithLifecycle(initialValue = EffortDisplay.RIR)
    val unit = weightUnit.suffix
    // Converted once, so the chart, the peak and the latest value all speak the athlete's unit
    val chartPoints = remember(chartPointsKg, weightUnit) {
        chartPointsKg.map { point -> point.copy(value = WeightConversion.fromKg(point.value, weightUnit)) }
    }

    var isExerciseSelectorExpanded by remember { mutableStateOf(false) }
    var exerciseSearchQuery by remember { mutableStateOf("") }
    var showExerciseProgression by remember { mutableStateOf(false) }
    var historyExpanded by remember { mutableStateOf(false) }
    var historySets by remember(selectedExercise) { mutableStateOf<List<LoggedSet>>(emptyList()) }
    var historyLoaded by remember(selectedExercise) { mutableStateOf(false) }
    var historyLoading by remember(selectedExercise) { mutableStateOf(false) }
    var loadedHistoryDays by remember(selectedExercise) { mutableIntStateOf(0) }
    var totalHistoryDays by remember(selectedExercise) { mutableIntStateOf(0) }
    var historyHasMore by remember(selectedExercise) { mutableStateOf(false) }
    val historyScope = rememberCoroutineScope()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()

    // Pagination belongs to one exercise. Changing it clears the loaded page immediately.
    LaunchedEffect(selectedExercise) {
        historyExpanded = false
    }
    LaunchedEffect(selectedExercise, historyExpanded) {
        if (historyExpanded && !historyLoaded && !historyLoading && selectedExercise.isNotBlank()) {
            historyLoading = true
            val page = viewModel.loadExerciseHistoryPage(selectedExercise, offsetDays = 0)
            historySets = page.sets
            loadedHistoryDays = page.loadedDays
            totalHistoryDays = page.totalDays
            historyHasMore = page.hasMore
            historyLoaded = true
            historyLoading = false
        }
    }

    val selectedExerciseEntity = remember(allExercises, selectedExercise) {
        allExercises.firstOrNull { it.name.equals(selectedExercise, ignoreCase = true) }
    }
    // Display-only: the selection key and every history query still use the canonical name.
    val selectedExerciseDisplayName = if (selectedExerciseEntity != null) {
        selectedExerciseEntity.localized().name
    } else {
        selectedExercise
    }
    val primaryMuscle = remember(selectedExerciseEntity) {
        selectedExerciseEntity?.let { MusclePartResolver.resolve(it) }
    }
    val secondaryMuscles = remember(selectedExerciseEntity) {
        selectedExerciseEntity?.let { MusclePartResolver.resolveSecondary(it) }.orEmpty()
    }

    // A summary belongs to the exercise it was generated for: drop it when the selection changes
    LaunchedEffect(selectedExercise) {
        if (monthlySummaryState !is MainViewModel.MonthlySummaryState.Idle) {
            viewModel.dismissMonthlySummary()
        }
    }

    val matchingCompletedExercises = remember(distinctExercises, exerciseSearchQuery) {
        if (exerciseSearchQuery.isBlank()) {
            distinctExercises
        } else {
            distinctExercises.filter { it.contains(exerciseSearchQuery, ignoreCase = true) }
        }
    }

    val hasAddedWeight = remember(exerciseHistorySets) {
        exerciseHistorySets.any { it.addedWeight > 0.0 }
    }

    // Keyed on the current default locale so an app language change rebuilds the formatter.
    val historyDateFormat = remember(Locale.getDefault()) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    }
    val pagedHistorySets = remember(historySets, selectedAddedWeightFilter, userProfile.currentWeightKg) {
        selectedAddedWeightFilter?.let { tag ->
            historySets.filter { set ->
                BodyWeightTimeline.matchesIsolatedWeight(
                    set = set,
                    tag = tag,
                    bodyWeightKg = BodyWeightTimeline.bodyWeightForSet(set, userProfile.currentWeightKg)
                )
            }
        } ?: historySets
    }
    val groupedHistory = remember(pagedHistorySets) {
        pagedHistorySets
            .sortedWith(compareBy({ it.timestamp }, { it.id }))
            .groupBy { historyDateFormat.format(Date(it.timestamp)) }
    }
    val groupedDates = remember(groupedHistory) { groupedHistory.keys.toList() }

    // Position of every set inside its own training day, derived from the complete (unfiltered)
    // history. This keeps the numbering continuous (1, 2, 3...) after a set was deleted, while
    // still showing the real set number when a weight filter hides part of the day.
    val setPositionById = remember(exerciseHistorySets) {
        // The day card can hold several sessions; number the main sets continuously across the
        // day so two workouts do not both show "Set 1". Session ordering is handled below.
        LoggedSetNumbering.mainSetPositionsBySetId(exerciseHistorySets)
    }

    val progressListState = rememberLazyListState()
    var mainScrollPosition by remember { mutableStateOf(0 to 0) }
    LaunchedEffect(showExerciseProgression) {
        if (showExerciseProgression) {
            mainScrollPosition = progressListState.firstVisibleItemIndex to
                progressListState.firstVisibleItemScrollOffset
            progressListState.scrollToItem(0)
        } else {
            progressListState.scrollToItem(
                mainScrollPosition.first,
                mainScrollPosition.second
            )
        }
    }

    LazyColumn(
        state = progressListState,
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header, with the workout history entry point: the log of past sessions is a record of
        // training, so it belongs next to the analytics rather than next to the "+" of a new one.
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showExerciseProgression) {
                        IconButton(
                            onClick = { showExerciseProgression = false },
                            modifier = Modifier.size(40.dp).testTag("progression_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = stringResource(R.string.progress_cd_back_to_progress),
                                tint = ElectricCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (showExerciseProgression) {
                                stringResource(R.string.progress_title_exercise_progression)
                            } else {
                                stringResource(R.string.progress_title_analytics_progress)
                            },
                            style = if (showExerciseProgression) {
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            } else {
                                MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                            },
                            color = TextWhite,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (showExerciseProgression) {
                                stringResource(R.string.progress_subtitle_exercise_progression)
                            } else {
                                stringResource(R.string.progress_subtitle_analytics_progress)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (showExerciseProgression && selectedExercise.isNotBlank()) {
                        IconButton(
                            onClick = {
                                viewModel.openExport(
                                    com.example.data.export.ExportTarget.ExerciseHistory(
                                        selectedExercise
                                    )
                                )
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("export_exercise_history")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.progress_cd_export_exercise_history),
                                tint = ElectricCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    IconButton(
                        onClick = onOpenWorkoutHistory,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("workout_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = stringResource(R.string.progress_cd_workout_history),
                            tint = ElectricCyan
                        )
                    }
                }
            }
        }

        if (!showExerciseProgression) {
            // Activity heat map: one year of training, one square per day
            item {
                ActivityHeatmapCard(days = activityDays)
            }
            item {
                BodyWeightProgressSection(viewModel = viewModel)
            }
            item {
                Button(
                    onClick = { showExerciseProgression = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("exercise_progression_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OnAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.ShowChart,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.progress_title_exercise_progression),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        if (showExerciseProgression) {
        // Exercise Selector Dropdown Card (Searchable within completed exercises)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exercise_selector_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.progress_select_exercise_header),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextMuted
                        )
                        if (distinctExercises.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.progress_completed_count, distinctExercises.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MintGreen
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    // Dropdown Trigger Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                if (isExerciseSelectorExpanded) ElectricCyan else ElectricCyan.copy(alpha = 0.5f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                isExerciseSelectorExpanded = !isExerciseSelectorExpanded
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("exercise_dropdown_trigger"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = when {
                                    distinctExercises.isEmpty() -> stringResource(R.string.progress_no_exercises_logged)
                                    selectedExercise.isNotBlank() -> selectedExerciseDisplayName
                                    else -> stringResource(R.string.progress_select_completed_exercise)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (isExerciseSelectorExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                            contentDescription = if (isExerciseSelectorExpanded) {
                                stringResource(R.string.progress_cd_close_menu)
                            } else {
                                stringResource(R.string.progress_cd_open_menu)
                            },
                            tint = if (isExerciseSelectorExpanded) ElectricCyan else TextMuted
                        )
                    }

                    // Searchable Dropdown suggestions (Filters ONLY completed exercises)
                    AnimatedVisibility(
                        visible = isExerciseSelectorExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .background(DarkBg, RoundedCornerShape(10.dp))
                                .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = exerciseSearchQuery,
                                onValueChange = { exerciseSearchQuery = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(
                                            R.string.progress_search_placeholder,
                                            distinctExercises.size
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = stringResource(R.string.progress_cd_search),
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (exerciseSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { exerciseSearchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.progress_cd_clear_search),
                                                tint = TextMuted,
                                                modifier = Modifier.size(16.dp)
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
                                    focusedContainerColor = DarkSurface,
                                    unfocusedContainerColor = DarkSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("progress_exercise_search_input")
                            )

                            if (distinctExercises.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.progress_no_completed_exercises_yet),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            } else if (matchingCompletedExercises.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.progress_no_matching_exercise,
                                            exerciseSearchQuery
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    matchingCompletedExercises.forEach { exName ->
                                        val isSelected = exName == selectedExercise
                                        val displayName = localizedExerciseName(exName, allExercises)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSelected) ElectricCyan.copy(alpha = 0.15f)
                                                    else DarkSurface
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) ElectricCyan else DarkBorder,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    viewModel.selectedExerciseForProgress.value = exName
                                                    viewModel.selectedAddedWeightFilter.value = null
                                                    isExerciseSelectorExpanded = false
                                                    exerciseSearchQuery = ""
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                                .testTag("select_progress_exercise_$exName"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = displayName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isSelected) ElectricCyan else TextWhite,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = stringResource(R.string.progress_cd_selected),
                                                    tint = ElectricCyan,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // The selected exercise's body map sits between the selector and the AI summary card.
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("selected_exercise_muscle_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.progress_muscles_trained_header),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (selectedExerciseEntity == null) {
                        Text(
                            text = stringResource(R.string.progress_select_exercise_anatomy),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        MuscleBodyMap(
                            highlighted = primaryMuscle,
                            activeParts = setOfNotNull(primaryMuscle),
                            pendingParts = secondaryMuscles,
                            onSelect = null,
                            maxFigureHeight = 250.dp
                        )
                    }
                }
            }
        }

        // Gemini monthly summary for the currently selected exercise
        item {
            val hasSelection = selectedExercise.isNotBlank()
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_monthly_summary_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(ElectricCyan, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.progress_ai_monthly_summary_header),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.progress_last_n_days,
                                MonthlyExerciseAnalyzer.WINDOW_DAYS
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (hasSelection) {
                            stringResource(
                                R.string.progress_summary_cta_with_selection,
                                MonthlyExerciseAnalyzer.WINDOW_DAYS,
                                selectedExercise
                            )
                        } else {
                            stringResource(R.string.progress_summary_cta_no_selection)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.requestMonthlySummary() },
                            enabled = hasSelection,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = OnAccent,
                                disabledContainerColor = DarkSurfaceVariant,
                                disabledContentColor = TextMuted
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .testTag("gemini_monthly_summary_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (hasSelection) OnAccent else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.progress_ai_monthly_summary),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (hasSelection) OnAccent else TextMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Saved summaries history
                        IconButton(
                            onClick = { viewModel.openSavedSummaries() },
                            modifier = Modifier
                                .size(46.dp)
                                .background(ElectricCyan.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .testTag("saved_summaries_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = stringResource(R.string.progress_cd_saved_monthly_summaries),
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Weight Isolation Filter (Works for Added-Weight Calisthenics, Dumbbells/Barbells, and Bodyweight)
        if (exerciseHistorySets.isNotEmpty() && availableAddedWeights.isNotEmpty()) {
            item {
                val activeAccent = if (hasAddedWeight) CoralOrange else ElectricCyan
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("isolated_weight_card"),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, activeAccent.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(activeAccent, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (hasAddedWeight) {
                                        stringResource(R.string.progress_isolated_added_weight_header)
                                    } else {
                                        stringResource(R.string.progress_isolated_weight_header)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = activeAccent
                                )
                            }
                            Text(
                                text = if (hasAddedWeight) {
                                    stringResource(R.string.progress_isolates_weighted_curve)
                                } else {
                                    stringResource(R.string.progress_isolates_logged_weight)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Hoisted out of the LazyRow: LazyListScope is not a composable scope
                        val displayWeights = remember(availableAddedWeights, weightUnit) {
                            availableAddedWeights.map { WeightConversion.fromKg(it, weightUnit) }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // "All Weights" tag
                            item {
                                val isAllSelected = selectedAddedWeightFilter == null
                                FilterChip(
                                    selected = isAllSelected,
                                    onClick = { viewModel.selectedAddedWeightFilter.value = null },
                                    label = {
                                        Text(
                                            stringResource(R.string.progress_all_weights),
                                            fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = activeAccent,
                                        selectedLabelColor = OnAccent,
                                        containerColor = DarkSurfaceVariant,
                                        labelColor = TextWhite
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isAllSelected,
                                        borderColor = DarkBorder,
                                        selectedBorderColor = activeAccent
                                    ),
                                    modifier = Modifier.testTag("weight_filter_all")
                                )
                            }

                            items(
                                items = displayWeights,
                                key = { it },
                                contentType = { "weight_filter_chip" }
                            ) { weightVal ->
                                val selectedFilterKg = selectedAddedWeightFilter
                                val isSelected = selectedFilterKg != null &&
                                    WeightConversion.fromKg(selectedFilterKg, weightUnit) == weightVal
                                val formattedNum = formatWeightDisplay(weightVal)

                                // What the value stands for is derived from the logged sets, so a mixed
                                // "+0 / +20 kg" exercise labels every chip correctly.
                                val label = when {
                                    weightVal > 0.0 &&
                                        exerciseHistorySets.any {
                                            WeightConversion.fromKg(it.addedWeight, weightUnit) == weightVal
                                        } -> {
                                        stringResource(
                                            R.string.progress_weight_filter_added,
                                            formattedNum,
                                            unit
                                        )
                                    }
                                    weightVal > 0.0 &&
                                        exerciseHistorySets.any {
                                            WeightConversion.fromKg(it.weight, weightUnit) == weightVal
                                        } -> {
                                        stringResource(
                                            R.string.progress_weight_filter_logged,
                                            formattedNum,
                                            unit
                                        )
                                    }
                                    // Otherwise it is the body weight the athlete had that day
                                    else -> {
                                        stringResource(
                                            R.string.progress_weight_filter_bodyweight,
                                            formattedNum,
                                            unit
                                        )
                                    }
                                }

                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.selectedAddedWeightFilter.value = WeightConversion.toKg(weightVal, weightUnit) },
                                    label = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = activeAccent,
                                        selectedLabelColor = OnAccent,
                                        containerColor = DarkSurfaceVariant,
                                        labelColor = TextWhite
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = DarkBorder,
                                        selectedBorderColor = activeAccent
                                    ),
                                    modifier = Modifier.testTag("weight_filter_$weightVal")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Metric Selector Tabs (Max Reps / 1RM / Total Volume)
        item {
            val metrics = listOf(
                ProgressMetric.ESTIMATED_1RM,
                ProgressMetric.MAX_REPS,
                ProgressMetric.TOTAL_VOLUME
            )
            val selectedIndex = metrics.indexOf(selectedMetric).coerceAtLeast(0)

            TabRow(
                selectedTabIndex = selectedIndex,
                containerColor = DarkSurface,
                contentColor = ElectricCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                        color = ElectricCyan,
                        height = 3.dp
                    )
                },
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                metrics.forEachIndexed { index, metric ->
                    Tab(
                        selected = selectedIndex == index,
                        onClick = { viewModel.selectedMetric.value = metric },
                        text = {
                            Text(
                                text = metric.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selectedIndex == index) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (selectedIndex == index) ElectricCyan else TextMuted
                            )
                        }
                    )
                }
            }
        }

        // Interactive Canvas Line Chart
        item {
            // The axis label has to describe what is being plotted, not the athlete's weight unit.
            //
            // This passed `unit` unconditionally, so the Max Reps graph drew a "kg" axis over a rep
            // count. One-rep-max and total volume are genuinely kilogram values; max reps is not.
            ProgressionLineChart(
                points = chartPoints,
                yAxisUnit = progressUnitLabel(selectedMetric, unit),
                lineColor = when (selectedMetric) {
                    ProgressMetric.ESTIMATED_1RM -> ElectricCyan
                    ProgressMetric.MAX_REPS -> MintGreen
                    ProgressMetric.TOTAL_VOLUME -> VioletPurple
                }
            )
        }

        // Summary Stats Highlights
        if (chartPoints.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val peakValue = chartPoints.maxOfOrNull { it.value } ?: 0.0
                    val latestValue = chartPoints.lastOrNull()?.value ?: 0.0
                    val totalSets = exerciseHistorySets.size

                    val peakStr = if (selectedMetric == ProgressMetric.MAX_REPS) {
                        stringResource(R.string.progress_reps_value, peakValue.toInt())
                    } else {
                        stringResource(
                            R.string.progress_value_with_unit,
                            formatWeightDisplay(peakValue),
                            progressUnitLabel(selectedMetric, unit)
                        )
                    }

                    val latestStr = if (selectedMetric == ProgressMetric.MAX_REPS) {
                        stringResource(R.string.progress_reps_value, latestValue.toInt())
                    } else {
                        stringResource(
                            R.string.progress_value_with_unit,
                            formatWeightDisplay(latestValue),
                            progressUnitLabel(selectedMetric, unit)
                        )
                    }

                    StatBox(
                        title = stringResource(R.string.progress_stat_all_time_best),
                        value = peakStr,
                        icon = Icons.Default.TrendingUp,
                        color = GoldenAmber,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        title = stringResource(R.string.progress_stat_latest),
                        value = latestStr,
                        icon = Icons.Default.Speed,
                        color = MintGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        title = stringResource(R.string.progress_stat_sets_logged),
                        value = "$totalSets",
                        icon = Icons.Default.Layers,
                        color = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Chronological Log History: collapsed by default, five distinct days per page.
        item {
            val arrowRotation by animateFloatAsState(
                targetValue = if (historyExpanded) 180f else 0f,
                animationSpec = tween(220),
                label = "session_history_arrow"
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { historyExpanded = !historyExpanded }
                    .testTag("session_history_toggle"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.progress_session_history_header),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Text(
                            text = when {
                                historyLoading -> stringResource(R.string.progress_loading_history)
                                historyLoaded -> pluralStringResource(
                                    R.plurals.progress_logged_days,
                                    totalHistoryDays,
                                    totalHistoryDays
                                )
                                else -> stringResource(R.string.progress_tap_to_expand)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = if (historyExpanded) {
                            stringResource(R.string.progress_cd_collapse)
                        } else {
                            stringResource(R.string.progress_cd_expand)
                        },
                        tint = ElectricCyan,
                        modifier = Modifier.rotate(arrowRotation)
                    )
                }
            }
        }

        item(key = "session_history_content") {
            AnimatedVisibility(
                visible = historyExpanded,
                enter = expandVertically(tween(260), Alignment.Top) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(220), Alignment.Top) + fadeOut(tween(150))
            ) {
                Column(modifier = Modifier.animateContentSize(tween(220)), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when {
                        selectedExercise.isBlank() -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    stringResource(R.string.progress_no_exercises_history_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        historyLoading && !historyLoaded -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = ElectricCyan)
                            }
                        }
                        historyLoaded && totalHistoryDays == 0 -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (distinctExercises.isEmpty()) {
                                        stringResource(R.string.progress_no_exercises_history_hint)
                                    } else {
                                        stringResource(R.string.progress_no_history_sets)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        historyLoaded && groupedDates.isEmpty() -> {
                            Text(
                                stringResource(R.string.progress_no_sets_match_filter),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        else -> {
                            groupedDates.forEach { dateStr ->
                                SessionHistoryDayCard(
                                    dateStr = dateStr,
                                    setsOnDate = groupedHistory[dateStr].orEmpty(),
                                    setPositionById = setPositionById,
                                    userProfile = userProfile,
                                    weightUnit = weightUnit,
                                    effortDisplay = effortDisplay,
                                    onExportSession = { sessionId ->
                                        viewModel.openExport(
                                            com.example.data.export.ExportTarget.Workout(sessionId)
                                        )
                                    },
                                    onDeleteSets = { sets ->
                                        viewModel.deleteSets(sets)
                                        historyLoaded = false
                                        historySets = emptyList()
                                        historyExpanded = false
                                    },
                                    onDeleteSet = { set ->
                                        viewModel.deleteLoggedSet(set)
                                        historyLoaded = false
                                        historySets = emptyList()
                                        historyExpanded = false
                                    }
                                )
                            }
                            if (historyHasMore) {
                                OutlinedButton(
                                    onClick = {
                                        if (historyLoading) return@OutlinedButton
                                        historyLoading = true
                                        historyScope.launch {
                                            val page = viewModel.loadExerciseHistoryPage(
                                                selectedExercise,
                                                offsetDays = loadedHistoryDays
                                            )
                                            historySets = (historySets + page.sets)
                                                .distinctBy { it.id }
                                            loadedHistoryDays += page.loadedDays
                                            totalHistoryDays = page.totalDays
                                            historyHasMore = page.hasMore
                                            historyLoading = false
                                        }
                                    },
                                    enabled = !historyLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("session_history_load_more"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                                ) {
                                    if (historyLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = ElectricCyan
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        if (historyLoading) {
                                            stringResource(R.string.progress_loading)
                                        } else {
                                            stringResource(R.string.progress_load_more)
                                        },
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

        // The build stamp, at the very bottom of the analytics.
        item(key = "app_version_footer", contentType = "footer") {
            AppVersionFooter()
        }
    }

    // Gemini monthly summary dialog (loading / error / formatted AI report)
    when (val summaryState = monthlySummaryState) {
        is MainViewModel.MonthlySummaryState.Loading -> GeminiSummaryLoadingDialog(
            exerciseName = summaryState.exerciseName,
            onDismiss = { viewModel.dismissMonthlySummary() }
        )

        is MainViewModel.MonthlySummaryState.Success -> GeminiSummaryDialog(
            exerciseName = summaryState.exerciseName,
            windowLabel = summaryState.windowLabel,
            markdown = summaryState.markdown,
            onDismiss = { viewModel.dismissMonthlySummary() }
        )

        is MainViewModel.MonthlySummaryState.Error -> AiUnavailableDialog(
            title = stringResource(R.string.progress_summary_unavailable),
            message = summaryState.message,
            onDismiss = { viewModel.dismissMonthlySummary() }
        )

        MainViewModel.MonthlySummaryState.Idle -> Unit
    }

    // Saved summaries popup (list -> detail)
    if (isSavedSummariesOpen) {
        SavedSummariesDialog(
            summaries = savedSummaries,
            weightUnit = weightUnit,
            onOpenSummary = { viewModel.openSavedSummary(it) },
            onDeleteSummary = { viewModel.deleteSavedSummary(it) },
            onDismiss = { viewModel.closeSavedSummaries() }
        )
    }
    openedSavedSummary?.let { summary ->
        GeminiSummaryDialog(
            exerciseName = summary.exerciseName,
            windowLabel = stringResource(
                R.string.progress_generated_window,
                formatSummaryDate(summary.createdAt),
                summary.windowDays
            ),
            markdown = summary.report,
            onDismiss = { viewModel.closeOpenedSavedSummary() }
        )
    }

    // Shared "AI unavailable" dialog (missing key, rate limit, network)
    aiErrorDialog?.let { errorState ->
        AiUnavailableDialog(
            title = errorState.title,
            message = errorState.message,
            onDismiss = { viewModel.dismissAiError() }
        )
    }
}

/**
 * Formats a saved-summary timestamp for display. A function rather than a top-level
 * [SimpleDateFormat] constant so the current default locale is read every time; a cached instance
 * would keep the locale that was active when the class was first loaded after a language change.
 */
private fun formatSummaryDate(epochMillis: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochMillis))

/**
 * Shown while Gemini is analysing the monthly data of the selected exercise.
 */
@Composable
private fun GeminiSummaryLoadingDialog(
    exerciseName: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(ElectricCyan.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.progress_ai_monthly_summary),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = ElectricCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = stringResource(
                        R.string.progress_analysing_summary,
                        MonthlyExerciseAnalyzer.WINDOW_DAYS,
                        exerciseName
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_monthly_summary_button")
            ) {
                Text(stringResource(R.string.progress_cancel), color = TextMuted)
            }
        },
        dismissButton = null
    )
}

/**
 * Renders Gemini's markdown report with the app's markdown renderer.
 */
@Composable
private fun GeminiSummaryDialog(
    exerciseName: String,
    windowLabel: String,
    markdown: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag("gemini_summary_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(ElectricCyan.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = exerciseName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.progress_ai_analysis, windowLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("close_monthly_summary_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.progress_cd_close_summary),
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("gemini_summary_content")
            ) {
                MarkdownView(markdown = markdown)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("done_monthly_summary_button")
            ) {
                Text(stringResource(R.string.progress_done), color = ElectricCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = null
    )
}

/**
 * Lists every Gemini monthly summary generated so far. Tapping one opens its full report,
 * every entry can be deleted individually.
 */
@Composable
private fun SavedSummariesDialog(
    summaries: List<GeminiSummary>,
    weightUnit: WeightUnit,
    onOpenSummary: (GeminiSummary) -> Unit,
    onDeleteSummary: (GeminiSummary) -> Unit,
    onDismiss: () -> Unit
) {
    val savedSummariesUnit = weightUnit
    Dialog(
        onDismissRequest = onDismiss,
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
                    .fillMaxHeight(0.85f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, DarkBorder, RoundedCornerShape(20.dp))
                    .testTag("saved_summaries_dialog"),
                color = DarkSurface,
                tonalElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {

                    // ---------------- Top Bar Header ----------------
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceVariant)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(ElectricCyan.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = stringResource(R.string.progress_saved_monthly_summaries),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.progress_coach_reports_stored,
                                        summaries.size,
                                        summaries.size
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_saved_summaries_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.progress_cd_close_summaries),
                                tint = TextMuted
                            )
                        }
                    }

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    // ---------------- Scrollable Body ----------------
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // What this feature does
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkBg),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(R.string.progress_what_is_monthly_summary),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(
                                        R.string.progress_what_is_summary_body,
                                        MonthlyExerciseAnalyzer.WINDOW_DAYS
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    lineHeight = 18.sp
                                )
                            }
                        }

                        if (summaries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.progress_no_saved_summaries),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextWhite
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.progress_pick_exercise_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.progress_tap_report_header),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextMuted
                            )

                            summaries.forEach { summary ->
                                val trendColor = when {
                                    summary.trendPercent > 2.0 -> MintGreen
                                    summary.trendPercent < -2.0 -> FireRed
                                    else -> TextMuted
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DarkBg, RoundedCornerShape(12.dp))
                                        .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                                        .clickable { onOpenSummary(summary) }
                                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                                        .testTag("saved_summary_item_${summary.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = summary.exerciseName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.progress_summary_meta,
                                                summary.daysLogged,
                                                formatSummaryDate(summary.createdAt),
                                                summary.setCount,
                                                summary.daysLogged
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.progress_summary_trend,
                                                formatWeightDisplay(
                                                    WeightConversion.fromKg(summary.bestOneRm, savedSummariesUnit)
                                                ),
                                                savedSummariesUnit.suffix,
                                                (if (summary.trendPercent >= 0) "+" else "") +
                                                    formatWeightDisplay(summary.trendPercent)
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = trendColor
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSummary(summary) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("delete_saved_summary_${summary.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.progress_cd_delete_summary),
                                            tint = FireRed.copy(alpha = 0.85f),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    // ---------------- Footer ----------------
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceVariant)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("done_saved_summaries_button")
                        ) {
                            Text(
                                text = stringResource(R.string.progress_done),
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun SessionHistoryDayCard(
    dateStr: String,
    setsOnDate: List<LoggedSet>,
    setPositionById: Map<Long, Int>,
    userProfile: com.example.data.model.UserProfile,
    weightUnit: WeightUnit,
    effortDisplay: EffortDisplay = EffortDisplay.RIR,
    onExportSession: (Long) -> Unit = {},
    onDeleteSets: (List<LoggedSet>) -> Unit,
    onDeleteSet: (LoggedSet) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_history_card_${dateStr.replace(" ", "_")}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.progress_sets_count, setsOnDate.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                // 3-dot date action menu
                Box {
                    var showDateMenu by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = { showDateMenu = true },
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("date_menu_${dateStr.replace(" ", "_")}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.progress_cd_session_options),
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showDateMenu,
                        onDismissRequest = { showDateMenu = false },
                        modifier = Modifier.background(DarkSurfaceVariant)
                    ) {
                        setsOnDate.map { it.sessionId }.distinct().forEach { sessionId ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.progress_export_workout),
                                        color = ElectricCyan,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    showDateMenu = false
                                    onExportSession(sessionId)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(R.string.progress_delete_all_sets, setsOnDate.size),
                                    color = FireRed,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                showDateMenu = false
                                onDeleteSets(setsOnDate)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = FireRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // A date can hold more than one workout. Keep each session's main sets and drops
            // together instead of ordering the whole day by set number.
            val orderedRows = setsOnDate
                .groupBy { it.sessionId }
                .values
                .flatMap { sessionSets -> orderedSetRows(sessionSets) }
            orderedRows.forEach { ordered ->
                val content: @Composable () -> Unit = {
                    ProgressRecordedSetRow(
                        set = ordered.set,
                        label = if (ordered.isDrop) {
                            stringResource(R.string.progress_drop_label, ordered.set.dropIndex)
                        } else {
                            stringResource(
                                R.string.progress_set_label,
                                setPositionById[ordered.set.id] ?: ordered.set.setNumber
                            )
                        },
                        isDrop = ordered.isDrop,
                        userProfile = userProfile,
                        weightUnit = weightUnit,
                        effortDisplay = effortDisplay,
                        onDeleteSet = onDeleteSet
                    )
                }
                if (ordered.isDrop) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        // The label column is 48 dp wide; its centre is 24 dp.
                        DropSetBranchConnector(
                            isLastChild = ordered.isLastChild,
                            width = 48.dp,
                            gutter = 24.dp
                        )
                        Box(modifier = Modifier.weight(1f)) { content() }
                    }
                } else {
                    content()
                }
            }
        }
    }
}

/**
 * One recorded set in the per-exercise history.
 *
 * Same values and delete affordance as before; drop sets differ only in their D-number, colour and
 * the branch drawn by the caller. Existing workouts with no drops keep the exact old row shape.
 */
@Composable
private fun ProgressRecordedSetRow(
    set: LoggedSet,
    label: String,
    isDrop: Boolean,
    userProfile: com.example.data.model.UserProfile,
    weightUnit: WeightUnit,
    effortDisplay: EffortDisplay = EffortDisplay.RIR,
    onDeleteSet: (LoggedSet) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (!isDrop && !set.supersetGroupId.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.progress_superset_label),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isDrop) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (isDrop) ElectricCyan else TextMuted,
                modifier = Modifier.width(48.dp)
            )

            if (set.isWarmup) {
                WarmupBadge(compact = true)
                Spacer(modifier = Modifier.width(4.dp))
            }

            val bodyweightAtSet =
                BodyWeightTimeline.bodyWeightForSet(set, userProfile.currentWeightKg)
            val effortSuffix = set.effortRpe?.let { rpe ->
                stringResource(
                    R.string.progress_effort_suffix,
                    EffortScale.display(rpe, effortDisplay, set.reps > 0)
                )
            }.orEmpty()
            val descriptor = WorkoutMetrics.historyLine(set, bodyweightAtSet, weightUnit) + effortSuffix
            Text(
                text = descriptor,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = ElectricCyan,
                maxLines = 2
            )
        }

        IconButton(
            onClick = { onDeleteSet(set) },
            modifier = Modifier
                .size(24.dp)
                .testTag("delete_set_${set.id}")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = if (isDrop) {
                    stringResource(R.string.progress_cd_delete_drop_set)
                } else {
                    stringResource(R.string.progress_cd_delete_set)
                },
                tint = TextMuted.copy(alpha = 0.7f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
fun StatBox(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                color = TextWhite,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
