package com.example.ui.screens
import com.example.ui.components.ExpressiveProgressBar
import com.example.ui.components.AnimatedCounterText

import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material3.AlertDialog
import com.example.util.ExerciseMediaStore
import com.example.R
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.data.model.DistanceFormat
import com.example.data.model.ExerciseMedia
import androidx.compose.material.icons.filled.ExpandLess
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.ExerciseGifThumbnail
import com.example.ui.components.ExerciseGif
import androidx.compose.ui.draw.clip
import com.example.ui.components.dialogs.DeleteCustomExerciseDialog
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EffortDisplay
import com.example.data.localization.localized
import com.example.data.model.Exercise
import com.example.data.model.ExerciseFieldCatalog
import com.example.data.model.ExerciseSchema
import com.example.data.model.ExerciseType
import com.example.data.model.LoggedSet
import com.example.data.model.WeightUnit
import com.example.data.model.WorkoutMetrics
import com.example.data.model.MuscleCategory
import com.example.data.model.ReservedExerciseNames
import com.example.ui.components.DayDropdown
import com.example.ui.components.LocalBottomDockState
import com.example.ui.components.LocalLiquidGlassEnabled
import com.example.ui.components.liquidGlass
import com.example.ui.components.dialogs.MuscleSelectorDialog
import com.example.ui.components.WorkoutTimerBadge
import com.example.ui.components.dialogs.ExerciseDetailDialog
import com.example.ui.components.ExerciseEditorDialog
import com.example.ui.components.CustomExerciseDialog
import com.example.ui.components.dialogs.DeleteCustomExerciseDialog
import com.example.ui.components.WeightInputField
import com.example.ui.components.RestTimerDialog
import com.example.ui.components.RestTimerDockedButton
import com.example.ui.theme.AiBlue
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
import com.example.ui.theme.OnAccent
import com.example.ui.theme.OnDanger
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.components.dialogs.RenameWorkoutDialog
import com.example.ui.components.dialogs.ExitWorkoutDialog
import com.example.ui.components.dialogs.ExitRoutinePromptDialog
import com.example.ui.components.dialogs.FinishWorkoutDialog
import com.example.ui.components.dialogs.WorkoutMediaImportFailedDialog
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

enum class QuickWorkoutTrayState {
    MINIMIZED,
    PARTIAL,
    EXPANDED
}

private const val EXERCISE_PAGE_SIZE = 30

/** Canonical value stored by the "All" chip; its visible label is localized separately. */
private const val ALL_CATEGORY_KEY = "All"

/** How long the "Added to workout" banner stays visible before it slides back out. */
private const val ADDED_BANNER_DURATION_MS = 1500L

private val ExerciseCardShape = RoundedCornerShape(14.dp)
private val ExerciseCardBorder get() = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
private val ExerciseBadgeShape = RoundedCornerShape(8.dp)
private val ExerciseButtonShape = RoundedCornerShape(10.dp)
private val ExerciseButtonBorder get() = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan)
private val ExerciseButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)

private val StandardWtBadgeBg get() = ElectricCyan.copy(alpha = 0.18f)
private val AddedWtBadgeBg get() = CoralOrange.copy(alpha = 0.18f)
private val BodyweightBadgeBg get() = MintGreen.copy(alpha = 0.18f)
private val CardioBadgeBg get() = GoldenAmber.copy(alpha = 0.18f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogWorkoutScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedMusclePart by viewModel.selectedMusclePart.collectAsStateWithLifecycle()
    val filteredExercises by viewModel.filteredExercises.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val activeSets by viewModel.activeSets.collectAsStateWithLifecycle()
    val activeSessionExercises by viewModel.activeSessionExercises.collectAsStateWithLifecycle()
    val activeRoutineWorkout by viewModel.activeRoutineWorkout.collectAsStateWithLifecycle()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val weightUnit by viewModel.weightUnit.collectAsStateWithLifecycle()
    val effortDisplay by viewModel.appSettings
        .map { it.effortDisplay }
        .collectAsStateWithLifecycle(initialValue = EffortDisplay.RIR)
    val exerciseDefaultRests by viewModel.exerciseDefaultRests.collectAsStateWithLifecycle()
    val customExerciseResult by viewModel.customExerciseResult.collectAsStateWithLifecycle()
    val libraryExerciseResult by viewModel.libraryExerciseResult.collectAsStateWithLifecycle()
    // When the workout in progress was last written to disk, for the "auto saved" indicator.
    val lastAutoSaveAt by viewModel.lastAutoSaveAt.collectAsStateWithLifecycle()
    val glassEnabled = LocalLiquidGlassEnabled.current
    val bottomActionShape = RoundedCornerShape(12.dp)
    // The dock is an overlay. The quick-workout tray must sit above it, except while the
    // keyboard is open: then the root's imePadding lifts the page and the dock is hidden.
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val dockState = LocalBottomDockState.current
    val dockClearance = if (keyboardOpen || !dockState.visible) 0.dp else dockState.topInset

    var showCustomExerciseDialog by remember { mutableStateOf(false) }
    var exerciseBeingEdited by remember { mutableStateOf<Exercise?>(null) }
    var exercisePendingDeletion by remember { mutableStateOf<Exercise?>(null) }
    var prefillCustomExerciseName by remember { mutableStateOf("") }

    // Tapping an exercise card opens its full information popup
    var exerciseShowingDetails by remember { mutableStateOf<Exercise?>(null) }
    // The square button floating over the category chips opens the body part picker
    var showMuscleSelector by rememberSaveable { mutableStateOf(false) }

    // Whether exercise animations play by themselves (settings page toggle).
    val autoplayDemos by viewModel.autoplayExerciseDemos.collectAsStateWithLifecycle()
    val materialExpressive3 by viewModel.appSettings
        .map { it.materialExpressive3 }
        .collectAsStateWithLifecycle(initialValue = false)
    // The exercise whose media slot is being filled from the gallery picker.
    var pendingMediaExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
    // The exercise open in the low level editor, reached from the pen on the detail dialog.
    var exerciseBeingEditedFull by remember { mutableStateOf<Exercise?>(null) }
    // Set when the athlete asked for media while creating a new exercise, which has no id yet.
    var pendingMediaAfterCreate by rememberSaveable { mutableStateOf(false) }
    var mediaImportFailed by rememberSaveable { mutableStateOf(false) }
    // Set by the create onSave immediately before its onAttachMedia call; gates the pending-media
    // request on the same validity as Save so an invalid attempt cannot close/lose the form (28-002).
    var createSaveCanAttachMedia by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Resolved in composition so non-composable callbacks can use the default session name.
    val quickWorkoutLabel = stringResource(R.string.workout_quick_workout_name)
    val coroutineScope = rememberCoroutineScope()

    // PickVisualMedia is the modern picker: it needs no storage permission at all.
    //
    // What it hands back is a content uri owned by the system photo picker, and that grant expires
    // the moment the picker is gone: reading it later fails with "does not have permission to
    // access picker uri", which is exactly what used to happen and why attached media showed as
    // "Could not load animation". The bytes are therefore copied into this app's own files right
    // here, while the result is still warm, and only the path we own is persisted.
    //
    // The video flag is read from the mime type rather than the extension, since the uri usually
    // has none.
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val targetId = pendingMediaExerciseId
            pendingMediaExerciseId = null
            if (uri == null || targetId == null) return@rememberLauncherForActivityResult
            val appContext = context.applicationContext
            // Copy off the main thread (28-003): the copy can stream up to 64 MB and must not
            // block the UI. Launched immediately, while the picker grant is still warm.
            coroutineScope.launch(Dispatchers.IO) {
                val mimeType = appContext.contentResolver.getType(uri)
                val isVideo = mimeType?.startsWith("video/") == true
                val localPath = ExerciseMediaStore.import(appContext, targetId, uri, mimeType)
                withContext(Dispatchers.Main) {
                    if (localPath != null) {
                        viewModel.attachExerciseMedia(targetId, "file://$localPath", isVideo)
                    } else {
                        mediaImportFailed = true
                    }
                }
            }
        }
    )

    // "user_generated" is a flag that lists only the exercises created by the user
    val isUserGeneratedSearch = remember(searchQuery) {
        searchQuery.trim().equals(viewModel.userGeneratedFlag, ignoreCase = true)
    }

    // "ai_generated" is a flag that lists only the exercises the AI registered
    val isAiGeneratedSearch = remember(searchQuery) {
        searchQuery.trim().equals(viewModel.aiGeneratedFlag, ignoreCase = true)
    }

    var trayState by rememberSaveable { mutableStateOf(QuickWorkoutTrayState.PARTIAL) }
    var showExitWorkoutDialog by rememberSaveable { mutableStateOf(false) }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    var showRenameWorkoutDialog by rememberSaveable { mutableStateOf(false) }
    var showRestTimerDialog by rememberSaveable { mutableStateOf(false) }
    var finishNotes by rememberSaveable { mutableStateOf("") }
    // In-flight guard for the finish save (28-001); cleared when the controller clears the session.
    var isFinishingWorkout by rememberSaveable { mutableStateOf(false) }
    val quickFinishFailed by viewModel.quickFinishFailed.collectAsStateWithLifecycle()
    LaunchedEffect(quickFinishFailed) {
        if (quickFinishFailed) isFinishingWorkout = false
    }
    var showExitRoutinePrompt by rememberSaveable { mutableStateOf(false) }
    var pendingQuickWorkoutAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var autoCollapseJob by remember { mutableStateOf<Job?>(null) }
    var targetScrollExerciseId by remember { mutableLongStateOf(-1L) }
    var quickWorkoutSelectedExerciseId by rememberSaveable(activeSession?.startTime ?: 0L) {
        mutableLongStateOf(0L)
    }

    // "Exercise added" slide-in banner. It owns a dedicated job so the tray's own
    // autoCollapseJob?.cancel() calls can never leave the banner stuck on screen.
    var addedExerciseName by remember { mutableStateOf<String?>(null) }
    var addedBannerJob by remember { mutableStateOf<Job?>(null) }

    val safeStartQuickWorkout: () -> Unit = {
        autoCollapseJob?.cancel()
        if (activeRoutineWorkout != null) {
            pendingQuickWorkoutAction = {
                viewModel.startNewSession(quickWorkoutLabel)
                trayState = QuickWorkoutTrayState.PARTIAL
            }
            showExitRoutinePrompt = true
        } else {
            viewModel.startNewSession(quickWorkoutLabel)
            trayState = QuickWorkoutTrayState.PARTIAL
        }
    }

    val safeAddExercise: (Exercise) -> Unit = { exercise ->
        // Central handler so both entry points (normal add & "exit routine first") behave the same
        fun performAdd() {
            viewModel.addExerciseToActiveSession(exercise)
            targetScrollExerciseId = exercise.id

            // The old pop-up (tray sliding up and back down on its own) is gone: adding an exercise
            // no longer moves the bottom tray at all, only the green banner animates in and out.
            addedExerciseName = exercise.name
            addedBannerJob?.cancel()
            addedBannerJob = coroutineScope.launch {
                delay(ADDED_BANNER_DURATION_MS)
                addedExerciseName = null
            }
        }

        if (activeRoutineWorkout != null) {
            pendingQuickWorkoutAction = { performAdd() }
            showExitRoutinePrompt = true
        } else {
            performAdd()
        }
    }

    BackHandler(enabled = activeSession != null && trayState == QuickWorkoutTrayState.EXPANDED) {
        autoCollapseJob?.cancel()
        trayState = QuickWorkoutTrayState.PARTIAL
    }

    // One-shot focus (28-006): once the session ends or the tray minimises (disposing the
    // interface), a stale target must not re-focus the last added exercise on remount.
    LaunchedEffect(activeSession, trayState) {
        if (activeSession == null || trayState == QuickWorkoutTrayState.MINIMIZED) {
            targetScrollExerciseId = -1L
        }
    }

    // Finish completion (28-001): the controller clears the live session when the save lands, so
    // that is the signal to close the dialog and drop the guard/notes. Until then the dialog and
    // its disabled controls keep edits and repeat taps away from the in-flight snapshot.
    LaunchedEffect(activeSession, isFinishingWorkout) {
        if (isFinishingWorkout && activeSession == null) {
            isFinishingWorkout = false
            showFinishDialog = false
            finishNotes = ""
        }
    }

    val allCategoryLabel = stringResource(R.string.workout_all_category)
    // Canonical values drive selection and filtering; labels are display-only.
    val categories = remember(allCategoryLabel, context) {
        listOf(ALL_CATEGORY_KEY to allCategoryLabel) +
            MuscleCategory.ALL.map { it to ExerciseSchema.muscleCategoryLabel(context, it) }
    }

    // Progressive loading / Pagination state
    val listState = rememberLazyListState()
    var displayedCount by rememberSaveable { mutableIntStateOf(EXERCISE_PAGE_SIZE) }
    // Previous filters, saveable so recreation can tell "restored" from "genuinely changed" (28-005).
    var previousSearchQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var previousSelectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var previousSelectedMusclePart by rememberSaveable { mutableStateOf<String?>(null) }

    // Reset pagination window and scroll to top only when a filter genuinely changes, not on the
    // first run after recreation (which would discard the restored window and scroll position).
    LaunchedEffect(searchQuery, selectedCategory, selectedMusclePart) {
        val filtersChanged = previousSearchQuery != null &&
            (previousSearchQuery != searchQuery ||
                previousSelectedCategory != selectedCategory ||
                previousSelectedMusclePart != selectedMusclePart?.name)
        previousSearchQuery = searchQuery
        previousSelectedCategory = selectedCategory
        previousSelectedMusclePart = selectedMusclePart?.name
        if (filtersChanged) {
            displayedCount = EXERCISE_PAGE_SIZE
            if (listState.firstVisibleItemIndex > 0) {
                listState.scrollToItem(0)
            }
        }
    }

    val displayedExercises = remember(filteredExercises, displayedCount) {
        if (filteredExercises.size <= displayedCount) {
            filteredExercises
        } else {
            filteredExercises.take(displayedCount)
        }
    }

    // High performance derived state for end-of-list pagination detection
    val shouldLoadMore by remember(displayedExercises.size, filteredExercises.size) {
        derivedStateOf {
            if (displayedExercises.size >= filteredExercises.size) {
                false
            } else {
                val layoutInfo = listState.layoutInfo
                val totalItemsCount = layoutInfo.totalItemsCount
                val lastVisibleItemIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                totalItemsCount > 0 && lastVisibleItemIndex >= totalItemsCount - 5
            }
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && displayedCount < filteredExercises.size) {
            displayedCount = (displayedCount + EXERCISE_PAGE_SIZE).coerceAtMost(filteredExercises.size)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(DarkBg)) {
        val fullHeight = maxHeight
        val partialHeight = (maxHeight * 0.36f).coerceIn(260.dp, 340.dp)
        val minimizedHeight = 56.dp

        val targetTrayHeight = when (trayState) {
            QuickWorkoutTrayState.EXPANDED -> fullHeight
            QuickWorkoutTrayState.PARTIAL -> partialHeight
            QuickWorkoutTrayState.MINIMIZED -> minimizedHeight
        }

        val animatedTrayHeight by animateDpAsState(
            targetValue = targetTrayHeight,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "quick_workout_tray_height"
        )

        val listBottomPadding = when {
            activeSession == null -> 112.dp
            trayState == QuickWorkoutTrayState.MINIMIZED -> 140.dp
            trayState == QuickWorkoutTrayState.PARTIAL -> partialHeight + 100.dp
            else -> 112.dp
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // The title column shrinks first so the action row on the right keeps its natural width
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.workout_exercises_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.workout_exercise_count,
                                filteredExercises.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isUserGeneratedSearch -> MintGreen
                                isAiGeneratedSearch -> AiBlue
                                selectedMusclePart != null -> ElectricCyan
                                else -> TextMuted
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.wrapContentWidth()
                    ) {
                        // The body part picker sits right next to the "+", on the same baseline and
                        // the same size: as a floating square over the chips it read as a stray
                        // sticker rather than a control.
                        IconButton(
                            onClick = { showMuscleSelector = true },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("open_muscle_selector_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessibilityNew,
                                contentDescription = stringResource(R.string.workout_choose_body_part_a11y),
                                tint = if (selectedMusclePart != null) ElectricCyan else ElectricCyan.copy(alpha = 0.7f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                viewModel.consumeCustomExerciseResult()
                                exerciseBeingEdited = null
                                prefillCustomExerciseName = ""
                                showCustomExerciseDialog = true
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("add_custom_exercise_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.workout_add_custom_exercise_a11y),
                                tint = MintGreen
                            )
                        }

                        if (activeSession == null) {
                            Button(
                                onClick = safeStartQuickWorkout,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("start_workout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = OnAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.workout_start),
                                    fontWeight = FontWeight.Bold,
                                    color = OnAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Autocomplete Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.searchQuery.value = it },
                    placeholder = {
                        Text(
                            stringResource(R.string.workout_search_exercise_hint),
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.workout_search_a11y),
                            tint = ElectricCyan
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.workout_clear_a11y),
                                    tint = TextMuted
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exercise_search_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurfaceVariant,
                        unfocusedContainerColor = DarkSurfaceVariant,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    singleLine = true
                )

                // "Your exercise does not exist, let's create it!" shortcut
                if (searchQuery.isNotBlank() && !isUserGeneratedSearch && filteredExercises.isEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurface, RoundedCornerShape(10.dp))
                            .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("exercise_not_found_hint"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            // Trailing space moved here: AAPT trims resource whitespace.
                            text = stringResource(R.string.workout_exercise_missing_prefix) + " ",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextWhite
                        )
                        Text(
                            text = stringResource(R.string.workout_create_it),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan,
                            modifier = Modifier
                                .clickable {
                                    viewModel.consumeCustomExerciseResult()
                                    exerciseBeingEdited = null
                                    prefillCustomExerciseName = searchQuery.trim()
                                    showCustomExerciseDialog = true
                                }
                                .testTag("create_missing_exercise_link")
                        )
                    }
                }

                // "user_generated" flag banner
                if (isUserGeneratedSearch) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MintGreen.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .border(1.dp, MintGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("user_generated_filter_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MintGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (filteredExercises.isEmpty()) {
                                    stringResource(R.string.workout_no_custom_exercises)
                                } else {
                                    pluralStringResource(
                                        R.plurals.workout_custom_exercise_banner,
                                        filteredExercises.size,
                                        filteredExercises.size
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MintGreen
                            )
                        }
                        IconButton(
                            onClick = { viewModel.searchQuery.value = "" },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.workout_clear_user_filter_a11y),
                                tint = MintGreen,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // "ai_generated" flag banner: same layout as the user one, light blue instead of green
                if (isAiGeneratedSearch) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AiBlue.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .border(1.dp, AiBlue.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("ai_generated_filter_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AiBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (filteredExercises.isEmpty()) {
                                    stringResource(R.string.workout_no_ai_exercises)
                                } else {
                                    pluralStringResource(
                                        R.plurals.workout_ai_exercise_banner,
                                        filteredExercises.size,
                                        filteredExercises.size
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AiBlue
                            )
                        }
                        IconButton(
                            onClick = { viewModel.searchQuery.value = "" },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.workout_clear_ai_filter_a11y),
                                tint = AiBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Muscle Category Chips
                LazyRow(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 4.dp)
                ) {
                    items(categories, key = { it.first }, contentType = { "category_chip" }) { (canonical, label) ->
                        val isSelected = selectedCategory == canonical
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.selectCategory(canonical) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = OnAccent,
                                containerColor = DarkSurfaceVariant,
                                labelColor = TextWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = DarkBorder,
                                selectedBorderColor = ElectricCyan
                            )
                        )
                    }
                }

                // Active body part filter, only visible when one is picked
                if (selectedMusclePart != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ElectricCyan.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                            .testTag("active_muscle_filter_banner"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessibilityNew,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.workout_training_muscle,
                                selectedMusclePart?.label.orEmpty()
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { viewModel.setSelectedMusclePart(null) },
                            modifier = Modifier.testTag("clear_muscle_filter_button")
                        ) {
                            Text(
                                text = stringResource(R.string.workout_clear),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }

            // Exercise List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = listBottomPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = displayedExercises,
                    key = { it.id },
                    contentType = { "exercise_card" }
                ) { exercise ->
                    // Both the user's own exercises and the AI generated ones can be edited/deleted,
                    // but not mid-workout: same gate as the detail dialog's full editor (28-012).
                    val isEditable = (exercise.isCustom || exercise.isAiGenerated) && activeSession == null
                    ExerciseCard(
                        exercise = exercise,
                        unit = weightUnit.suffix,
                        onClick = { exerciseShowingDetails = exercise },
                        onAddToWorkout = {
                            safeAddExercise(exercise)
                        },
                        onEdit = if (isEditable) {
                            {
                                viewModel.consumeCustomExerciseResult()
                                exerciseBeingEdited = exercise
                                showCustomExerciseDialog = true
                            }
                        } else {
                            null
                        },
                        onDelete = if (isEditable) {
                            { exercisePendingDeletion = exercise }
                        } else {
                            null
                        }
                    )
                }

                if (displayedExercises.size < filteredExercises.size) {
                    item(key = "load_more_exercises_indicator", contentType = "loading_indicator") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = ElectricCyan,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = stringResource(R.string.workout_loading_more),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }

                // The build stamp, once the athlete has scrolled to the very end of the catalog.
                item(key = "app_version_footer", contentType = "footer") {
                    AppVersionFooter()
                }
            }
        }

        // Quick Workout Resizable Tray (mimicking Routine Workout UI)
        if (activeSession != null) {
            val workout = activeSession!!

            val timerPaused by viewModel.quickTimerPaused.collectAsStateWithLifecycle()
            val timerAccumulatedMillis by viewModel.quickTimerAccumulatedMillis.collectAsStateWithLifecycle()
            val timerSegmentStartMillis by viewModel.quickTimerSegmentStartMillis.collectAsStateWithLifecycle()
            val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
            val currentAppSettings by rememberUpdatedState(appSettings)
            var elapsedTimeSeconds by remember(workout.startTime) {
                val segmentStart = timerSegmentStartMillis.takeIf { it > 0L } ?: workout.startTime
                mutableLongStateOf(
                    if (timerPaused) timerAccumulatedMillis / 1000
                    else (timerAccumulatedMillis +
                        (System.currentTimeMillis() - segmentStart).coerceAtLeast(0L)) / 1000
                )
            }
            LaunchedEffect(workout.startTime, timerPaused, timerSegmentStartMillis, timerAccumulatedMillis) {
                while (true) {
                    val segmentStart = timerSegmentStartMillis.takeIf { it > 0L } ?: workout.startTime
                    val now = System.currentTimeMillis()
                    elapsedTimeSeconds = if (timerPaused) {
                        timerAccumulatedMillis / 1000
                    } else {
                        (timerAccumulatedMillis + (now - segmentStart).coerceAtLeast(0L)) / 1000
                    }
                    delay(1000)
                }
            }

            // Persist timer pause/resume promptly, like the routine screen's workout-change flush.
            LaunchedEffect(timerPaused, timerAccumulatedMillis, timerSegmentStartMillis) {
                delay(800)
                viewModel.saveActiveWorkoutDraftNow()
            }

            // Inactivity auto-pause (optional, Settings): any pointer activity in the tray counts.
            var lastInteractionMillis by remember(workout.startTime) {
                mutableLongStateOf(System.currentTimeMillis())
            }
            LaunchedEffect(workout.startTime, appSettings.autoPauseWorkoutInactivityEnabled,
                appSettings.workoutInactivityTimeoutSeconds, timerPaused) {
                if (appSettings.autoPauseWorkoutInactivityEnabled && !timerPaused) {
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
            val minutes = elapsedTimeSeconds / 60
            val seconds = elapsedTimeSeconds % 60
            val timerFormatted = "%02d:%02d".format(minutes, seconds)

            val exercisesInSession = remember(activeSessionExercises, activeSets, allExercises) {
                if (activeSessionExercises.isNotEmpty()) {
                    activeSessionExercises
                } else {
                    activeSets.mapNotNull { set -> allExercises.find { it.id == set.exerciseId } }.distinctBy { it.id }
                }
            }
            val totalSetsCount = activeSets.size
            val completedSetsCount = activeSets.count { it.isCompleted }
            val progressFraction = if (totalSetsCount > 0) completedSetsCount.toFloat() / totalSetsCount.toFloat() else 0f

            var trayPresented by remember(workout.startTime) { mutableStateOf(false) }
            LaunchedEffect(workout.startTime) { trayPresented = true }

            AnimatedVisibility(
                visible = trayPresented,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = dockClearance),
                enter = slideInVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    initialOffsetY = { it }
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    targetOffsetY = { it }
                ) + fadeOut(tween(140))
            ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedTrayHeight)
                    .testTag("quick_workout_tray")
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                lastInteractionMillis = System.currentTimeMillis()
                            }
                        }
                    },
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = if (trayState == QuickWorkoutTrayState.EXPANDED) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.8f))
            ) {
                if (trayState == QuickWorkoutTrayState.MINIMIZED) {
                    // ONE SINGLE BOX FOR HIDDEN/MINIMIZED MODE:
                    // Only shows a timer and the sets done of the workout. No multiple boxes, no broken second line!
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                autoCollapseJob?.cancel()
                                trayState = QuickWorkoutTrayState.PARTIAL
                            }
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Live Timer with pulsing green dot
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(if (timerPaused) GoldenAmber else MintGreen, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = timerFormatted,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (timerPaused) GoldenAmber else MintGreen,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        // Center: Sets done
                        AnimatedCounterText(
                            text = stringResource(
                                R.string.workout_sets_done_minimized,
                                completedSetsCount,
                                totalSetsCount
                            ),
                            expressive = materialExpressive3,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextWhite
                        )

                        // Right: Expand arrow up
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.workout_expand_workout_a11y),
                            tint = ElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    // PARTIAL or EXPANDED STATE
                    // Lifts with the keyboard, so a set row that is far down the list is not covered
                    // by it. The tray is where the weight and rep fields live, so this is the screen
                    // where the keyboard covers the field being typed into.
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                    ) {
                        // 1. Resizing & Control Header Bar (Unified into a single 48dp bar - NO CIRCLES)
                        Surface(
                            color = DarkSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .draggable(
                                    orientation = Orientation.Vertical,
                                    state = rememberDraggableState { delta ->
                                        if (delta < -16) {
                                            autoCollapseJob?.cancel()
                                            if (trayState == QuickWorkoutTrayState.MINIMIZED) {
                                                trayState = QuickWorkoutTrayState.PARTIAL
                                            } else if (trayState == QuickWorkoutTrayState.PARTIAL) {
                                                trayState = QuickWorkoutTrayState.EXPANDED
                                            }
                                        } else if (delta > 16) {
                                            autoCollapseJob?.cancel()
                                            if (trayState == QuickWorkoutTrayState.EXPANDED) {
                                                trayState = QuickWorkoutTrayState.PARTIAL
                                            } else if (trayState == QuickWorkoutTrayState.PARTIAL) {
                                                trayState = QuickWorkoutTrayState.MINIMIZED
                                            }
                                        }
                                    }
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp)
                            ) {
                                // Left: Exit Button + "Quick Workout" Title
                                Row(
                                    modifier = Modifier.align(Alignment.CenterStart),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { showExitWorkoutDialog = true },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("exit_quick_workout_top_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.workout_exit_workout_a11y),
                                            tint = FireRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    // The title is the name of the session that ends up in the
                                    // history, so tapping it renames the workout.
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showRenameWorkoutDialog = true }
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                            .widthIn(max = 170.dp)
                                            .testTag("quick_workout_title")
                                    ) {
                                        Text(
                                            text = activeSession?.title?.ifBlank { quickWorkoutLabel } ?: quickWorkoutLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false
                                        )
                                    }
                                }

                                // Center: Perfectly Centered Drag Handle Bar + Centered Timer directly below it
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .clickable {
                                            autoCollapseJob?.cancel()
                                            trayState = if (trayState == QuickWorkoutTrayState.PARTIAL) {
                                                QuickWorkoutTrayState.EXPANDED
                                            } else {
                                                QuickWorkoutTrayState.PARTIAL
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    // Centered Drag Handle Pill
                                    Box(
                                        modifier = Modifier
                                            .width(36.dp)
                                            .height(4.dp)
                                            .background(TextMuted.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    // The timer and the auto save cloud share one badge. The cloud
                                    // is inside the timer box, which is where the athlete already
                                    // looks to check that the session is running.
                                    WorkoutTimerBadge(
                                        timerText = timerFormatted,
                                        lastAutoSaveAt = lastAutoSaveAt,
                                        timerColor = MintGreen,
                                        isPaused = timerPaused,
                                        onClick = { viewModel.toggleActiveWorkoutTimer() }
                                    )
                                }

                                // Right: 3 Mode Buttons (NO CIRCLES!)
                                Row(
                                    modifier = Modifier.align(Alignment.CenterEnd),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    // Hide Button
                                    IconButton(
                                        onClick = {
                                            autoCollapseJob?.cancel()
                                            trayState = QuickWorkoutTrayState.MINIMIZED
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("tray_mode_minimize")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.workout_hide_workout_a11y),
                                            tint = if (trayState == QuickWorkoutTrayState.MINIMIZED) ElectricCyan else TextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    // Half screen (1/3rd) Button
                                    IconButton(
                                        onClick = {
                                            autoCollapseJob?.cancel()
                                            trayState = QuickWorkoutTrayState.PARTIAL
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("tray_mode_partial")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Splitscreen,
                                            contentDescription = stringResource(R.string.workout_half_screen_a11y),
                                            tint = if (trayState == QuickWorkoutTrayState.PARTIAL) ElectricCyan else TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Full screen Button
                                    IconButton(
                                        onClick = {
                                            autoCollapseJob?.cancel()
                                            trayState = QuickWorkoutTrayState.EXPANDED
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("tray_mode_expand")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fullscreen,
                                            contentDescription = stringResource(R.string.workout_full_screen_a11y),
                                            tint = if (trayState == QuickWorkoutTrayState.EXPANDED) ElectricCyan else TextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Linear Progress Indicator
                        ExpressiveProgressBar(
                            progress = progressFraction,
                            expressive = materialExpressive3,
                            color = MintGreen,
                            trackColor = DarkSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                            height = 2.5.dp
                        )

                        // 27-012: flush the draft shortly after the last edit (and on pause) for the
                        // quick host too, mirroring RoutineWorkoutScreen; writes are serialized
                        // and generation-guarded in MainViewModel.
                        LaunchedEffect(activeSets, activeSessionExercises) {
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

                        ActiveWorkoutInterface(
                            exercises = exercisesInSession,
                            sets = activeSets,
                            unit = weightUnit,
                            workoutKey = workout.startTime,
                            focusExerciseId = if (targetScrollExerciseId > 0L) {
                                targetScrollExerciseId
                            } else {
                                0L
                            },
                            materialExpressive3 = materialExpressive3,
                            bottomPadding = 8.dp,
                            compact = true,
                            allExercises = allExercises,
                            selectedExerciseId = quickWorkoutSelectedExerciseId.takeIf { it != 0L },
                            onSelectedExerciseChange = { selectedId ->
                                quickWorkoutSelectedExerciseId = selectedId
                                // The interface has applied this selection, so the one-shot focus
                                // request is consumed and must not fire again on remount (28-006).
                                if (selectedId == targetScrollExerciseId) {
                                    targetScrollExerciseId = -1L
                                }
                            },
                            onAddSet = { viewModel.addSetToActiveSession(it) },
                            onAddDropSet = { viewModel.addDropSetToActiveSession(it) },
                            onToggleSetComplete = { setToUpdate, completed ->
                                autoCollapseJob?.cancel()
                                val applied = viewModel.toggleActiveSetCompletion(setToUpdate, completed)
                                val liveSet = activeSets.firstOrNull {
                                    setToUpdate.setUid.isNotBlank() && it.setUid == setToUpdate.setUid
                                } ?: activeSets.firstOrNull {
                                    setToUpdate.id != 0L && it.id == setToUpdate.id
                                } ?: setToUpdate
                                val parent = setToUpdate.parentSetUid?.let { uid ->
                                    activeSets.firstOrNull { it.setUid == uid }
                                }
                                val branchAlreadyCompleted = parent?.isCompleted == true
                                val anyOtherIncomplete = activeSets.any {
                                    !it.isCompleted && it.setUid != setToUpdate.setUid
                                }
                                if (applied && !liveSet.isCompleted && completed && !liveSet.isWarmup &&
                                    !branchAlreadyCompleted && anyOtherIncomplete
                                ) {
                                    val rest = WorkoutMetrics.effectiveRestSeconds(liveSet, 0)
                                    if (rest > 0) {
                                        viewModel.startRestTimer(rest, liveSet.exerciseName)
                                    }
                                }
                            },
                            onUpdateSet = { _, updatedSet ->
                                autoCollapseJob?.cancel()
                                viewModel.updateActiveSet(updatedSet)
                            },
                            onDeleteSet = { viewModel.deleteActiveSet(it) },
                            onRestoreSets = { viewModel.restoreActiveSets(it) },
                            onAddExercise = { exercise ->
                                viewModel.addExerciseToActiveSession(exercise)
                                targetScrollExerciseId = exercise.id
                            },
                            onRemoveExercise = { viewModel.removeExerciseFromActiveSession(it) },
                            onRestoreExercise = { viewModel.restoreExerciseToActiveSession(it) },
                            onMoveExercise = { from, to -> viewModel.moveActiveExercise(from, to) },
                            effortDisplay = effortDisplay,
                            onLinkSuperset = { id, direction -> viewModel.linkActiveSuperset(id, direction) },
                            onUnlinkSuperset = { id -> viewModel.unlinkActiveSuperset(id) },
                            onShowDetails = { exerciseShowingDetails = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )

                        // Small button on the lower left (right on top of the number of sets completed)
                        RestTimerDockedButton(
                            viewModel = viewModel,
                            onOpenDialog = { showRestTimerDialog = true },
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        // Bottom Floating Action Bar
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .then(
                                    if (glassEnabled) {
                                        Modifier.liquidGlass(
                                            shape = bottomActionShape,
                                            enabled = true,
                                            tint = MintGreen,
                                            cornerRadius = 12.dp,
                                            elevation = 12.dp,
                                            // Match the Routine action bar: a single translucent
                                            // glass tone, not the old top-lit white gradient.
                                            uniformSurface = true
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            color = if (glassEnabled) Color.Transparent else DarkSurfaceVariant,
                            shape = bottomActionShape,
                            border = if (glassEnabled) {
                                null
                            } else {
                                androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                            },
                            shadowElevation = if (glassEnabled) 0.dp else 6.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    AnimatedCounterText(
                                        text = stringResource(
                                            R.string.workout_sets_completed,
                                            completedSetsCount,
                                            totalSetsCount
                                        ),
                                        expressive = materialExpressive3,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (completedSetsCount == totalSetsCount && totalSetsCount > 0) MintGreen else TextWhite
                                    )
                                    Text(
                                        text = stringResource(R.string.workout_elapsed, timerFormatted),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MintGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { showExitWorkoutDialog = true },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FireRed),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, FireRed.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("exit_quick_workout_btn")
                                    ) {
                                        Text(
                                            stringResource(R.string.workout_exit),
                                            color = FireRed,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Button(
                                        onClick = { showFinishDialog = true },
                                        enabled = !isFinishingWorkout,
                                        colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("finish_quick_workout_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = OnAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            stringResource(R.string.workout_finish),
                                            color = OnAccent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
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

        // "Exercise added" banner: anchored right above the workout tray, so it can never cover
        // the tray itself, the docked rest timer button or the "x / y sets completed" counter.
        AnimatedVisibility(
            visible = addedExerciseName != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = animatedTrayHeight + 10.dp),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface, RoundedCornerShape(12.dp))
                    .border(1.dp, MintGreen.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("exercise_added_banner"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(MintGreen.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MintGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.workout_added_to_workout),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MintGreen
                    )
                    Text(
                        text = addedExerciseName.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Rename Workout Dialog
    if (showRenameWorkoutDialog) {
        RenameWorkoutDialog(
            initialValue = activeSession?.title ?: quickWorkoutLabel,
            stateKey = activeSession?.startTime ?: 0L,
            onConfirm = { renamed ->
                showRenameWorkoutDialog = false
                viewModel.renameActiveWorkout(renamed)
            },
            onDismiss = { showRenameWorkoutDialog = false }
        )
    }

    // Exit Workout Dialog (same layout as the saved routine workout exit dialog)
    if (showExitWorkoutDialog) {
        ExitWorkoutDialog(
            onConfirm = {
                showExitWorkoutDialog = false
                viewModel.discardActiveSession()
            },
            onDismiss = { showExitWorkoutDialog = false }
        )
    }

    // Exit Routine Conflict Dialog
    if (showExitRoutinePrompt) {
        ExitRoutinePromptDialog(
            onConfirm = {
                showExitRoutinePrompt = false
                viewModel.stopRoutineWorkout()
                pendingQuickWorkoutAction?.invoke()
                pendingQuickWorkoutAction = null
            },
            onDismiss = {
                showExitRoutinePrompt = false
                pendingQuickWorkoutAction = null
            }
        )
    }

    // Finish Workout Dialog
    if (showFinishDialog) {
        FinishWorkoutDialog(
            completedCount = activeSets.count { it.isCompleted },
            totalCount = activeSets.size,
            notes = finishNotes,
            onNotesChange = { finishNotes = it },
            isFinishing = isFinishingWorkout,
            onConfirm = {
                // Guarded and kept open until the save clears the session (28-001); with
                // nothing ticked there is nothing to save, so the button stays off (28-007).
                if (!isFinishingWorkout) {
                    isFinishingWorkout = true
                    viewModel.finishAndSaveActiveSession(finishNotes)
                }
            },
            onDismiss = { showFinishDialog = false }
        )
    }

    // Rest Timer Pop-up Dialog
    if (showRestTimerDialog) {
        RestTimerDialog(
            viewModel = viewModel,
            onDismiss = { showRestTimerDialog = false }
        )
    }

    // Full exercise information: fields to log, tags, the animation and the body parts it trains
    exerciseShowingDetails?.let { detailExercise ->
        // Read the row back from the live list rather than holding the snapshot that opened the
        // dialog.
        //
        // Media used to be attached, the database updated, and the dialog kept rendering the object
        // it was opened with, so the new photo or video only appeared after the athlete closed the
        // details and reopened them. Looking the id up in the observable list means every write the
        // dialog triggers is visible immediately, because the next emission carries the new row.
        val liveDetail = allExercises.firstOrNull { it.id == detailExercise.id } ?: detailExercise
        ExerciseDetailDialog(
            exercise = liveDetail,
            unit = weightUnit.suffix,
            onAddSet = {
                exerciseShowingDetails = null
                safeAddExercise(detailExercise)
            },
            onDismiss = { exerciseShowingDetails = null },
            autoplayDemos = autoplayDemos,
            onAttachMedia = if (ExerciseMedia.isUserOwnedMedia(liveDetail.isCustom)) {
                {
                    pendingMediaExerciseId = liveDetail.id
                    mediaPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                }
            } else {
                null
            },
            onRemoveMedia = if (ExerciseMedia.isUserOwnedMedia(liveDetail.isCustom)) {
                { viewModel.clearExerciseMedia(liveDetail.id) }
            } else {
                null
            },
            // The pen opens the low level editor. Offered on every exercise, library rows included:
            // the shipped catalog is not always right and the editor asks before writing anything.
            //
            // Not offered while a workout is running. The athlete is mid set, the logging screen is
            // showing them the very fields this edit would change, and editing an exercise's type or
            // muscles underneath an in-progress session is exactly the kind of thing that should wait
            // until they have finished lifting.
            //
            // The detail dialog also stays open behind the editor. It used to be dismissed, so after
            // saving an edit the athlete was left on the list and had to open the details again to
            // see what they had just changed. Leaving it open, and reading the live row, means the
            // edit is confirmed the moment the editor closes.
            onEdit = if (activeSession == null) {
                {
                    exerciseBeingEditedFull = liveDetail
                }
            } else {
                null
            },
            defaultRestSeconds = exerciseDefaultRests[liveDetail.id] ?: 0,
            onDefaultRestChange = { seconds ->
                viewModel.setExerciseDefaultRest(liveDetail.id, seconds)
            }
        )
    }

    // The low level editor, reached from the pen above. It covers every field that decides what the
    // logging screen asks for, so a wrong exercise type or muscle group can be fixed completely
    // rather than half way.
    exerciseBeingEditedFull?.let { edited ->
        val canOwnMedia = ExerciseMedia.isUserOwnedMedia(edited.isCustom)
        ExerciseEditorDialog(
            exercise = edited,
            // One save path for every exercise. The view model picks the guarded or unguarded write
            // depending on who owns the row, and both write every field the editor exposes.
            onSave = { updated -> viewModel.saveExerciseEdit(updated) },
            onDismiss = { exerciseBeingEditedFull = null },
            findSimilar = viewModel::findSimilarExercise,
            saveResult = libraryExerciseResult,
            onConsumeSaveResult = { viewModel.consumeLibraryExerciseResult() },
            onAttachMedia = if (canOwnMedia) {
                {
                    pendingMediaExerciseId = edited.id
                    mediaPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                }
            } else {
                null
            },
            onRemoveMedia = if (canOwnMedia) {
                { viewModel.clearExerciseMedia(edited.id) }
            } else {
                null
            }
        )
    }

    // Searchable body part picker, opened from the button floating over the category chips
    if (showMuscleSelector) {
        MuscleSelectorDialog(
            selected = selectedMusclePart,
            onSelect = { part ->
                viewModel.setSelectedMusclePart(part)
                showMuscleSelector = false
            },
            onDismiss = { showMuscleSelector = false }
        )
    }

    // Create / Edit Custom Exercise Dialog
    if (showCustomExerciseDialog) {
        val editing = exerciseBeingEdited
        CustomExerciseDialog(
            existingExercise = editing,
            prefillName = if (editing == null) prefillCustomExerciseName else "",
            findSimilar = { candidateName -> viewModel.findSimilarExercise(candidateName, editing?.id ?: 0L) },
            onSave = { name, category, equipment, type, description, supportedFields ->
                if (editing == null) {
                    // The dialog calls onSave immediately before onAttachMedia for a new
                    // exercise, so record whether that attempt may attach media (28-002).
                    val cleanName = name.trim()
                    createSaveCanAttachMedia = cleanName.length >= 2 &&
                        category.isNotBlank() && equipment.isNotBlank() &&
                        !ReservedExerciseNames.isReserved(cleanName) &&
                        viewModel.findSimilarExercise(cleanName) == null
                    viewModel.createCustomExercise(
                        name, category, equipment, type, description, supportedFields
                    )
                } else {
                    viewModel.updateCustomExercise(
                        editing.id, name, category, equipment, type, description, supportedFields
                    )
                }
            },
            onDismiss = {
                showCustomExerciseDialog = false
                exerciseBeingEdited = null
                prefillCustomExerciseName = ""
                pendingMediaAfterCreate = false
            },
            // Media is attached here, where the picker already exists for the detail dialog, so the
            // creation and edit flows share one picker instead of racing each other for a result.
            // Null for anything the athlete does not own: the library rows are not theirs to change.
            //
            // A new exercise has no id until it is saved, so its picker waits for the save result
            // rather than opening now and dropping the chosen uri.
            onAttachMedia = when {
                !(editing == null || ExerciseMedia.isUserOwnedMedia(editing.isCustom)) -> null
                editing == null -> {
                    {
                        // Keep the dialog and its fields open until a Success result arrives;
                        // closing here loses the whole form on a duplicate/reserved save (28-002).
                        if (createSaveCanAttachMedia) {
                            pendingMediaAfterCreate = true
                        } else {
                            pendingMediaAfterCreate = false
                        }
                    }
                }
                else -> {
                    {
                        pendingMediaExerciseId = editing.id
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                }
            },
            onRemoveMedia = if (editing != null && ExerciseMedia.isUserOwnedMedia(editing.isCustom)) {
                { viewModel.clearExerciseMedia(editing.id) }
            } else {
                null
            },
            hasAttachedMedia = editing != null && editing.customMediaUri.isNotBlank()
        )
    }

    // One effect for both concerns, in the order they have to happen.
    //
    // This used to be two effects reading the same customExerciseResult. The close effect consumed
    // the result as soon as it was set, so by the time the media effect ran its when saw null and it
    // reset its own flag without ever launching the picker. The athlete pressed "Add", the dialog
    // closed, and nothing else happened, which is exactly the reported behaviour.
    //
    // Closing first, then launching the picker for a brand new exercise, whose id only exists now.
    LaunchedEffect(customExerciseResult) {
        when (val result = customExerciseResult) {
            is MainViewModel.CustomExerciseResult.Success -> {
                showCustomExerciseDialog = false
                exerciseBeingEdited = null
                prefillCustomExerciseName = ""
                // A media request made while creating has no exercise to attach to until this
                // moment, so the picker goes now and remembers the new id.
                if (pendingMediaAfterCreate) {
                    pendingMediaAfterCreate = false
                    pendingMediaExerciseId = result.exercise.id
                    mediaPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                }
                // Consumed last: the launch above still needs this result's id.
                viewModel.consumeCustomExerciseResult()
            }
            is MainViewModel.CustomExerciseResult.Duplicate -> {
                // Nothing was stored, so there is nothing to attach to. The dialog stays open
                // with its fields intact (its inline warning shows why) instead of closing (28-002).
                pendingMediaAfterCreate = false
                viewModel.consumeCustomExerciseResult()
            }
            is MainViewModel.CustomExerciseResult.Error -> {
                pendingMediaAfterCreate = false
                viewModel.consumeCustomExerciseResult()
            }
            null -> Unit
        }
    }

    // Delete confirmation for one of the user's own exercises
    exercisePendingDeletion?.let { exerciseToDelete ->
        DeleteCustomExerciseDialog(
            exercise = exerciseToDelete,
            onConfirm = {
                viewModel.deleteCustomExercise(exerciseToDelete)
                exercisePendingDeletion = null
            },
            onDismiss = { exercisePendingDeletion = null }
        )
    }

    // The picker handed back something that could not be copied into the app's storage, so nothing
    // was attached. Said out loud rather than failing quietly: a blank media box with no
    // explanation is indistinguishable from the media silently disappearing, which is the bug this
    // whole flow exists to fix.
    if (mediaImportFailed) {
        WorkoutMediaImportFailedDialog(onDismiss = { mediaImportFailed = false })
    }
}

@Composable
fun ExerciseCard(
    exercise: Exercise,
    unit: String,
    onClick: (() -> Unit)? = null,
    onAddToWorkout: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    // Display-only translation: the canonical exercise row (name, sourceId, fields) stays untouched.
    val display = exercise.localized()
    val addedWtCaliLabel = stringResource(R.string.workout_badge_added_wt_cali)
    val bodyweightLabel = stringResource(R.string.workout_badge_bodyweight)
    val cardioLabel = stringResource(R.string.workout_badge_cardio)
    val standardWtLabel = stringResource(R.string.workout_badge_standard_wt)
    val (badgeBg, badgeText, badgeColor) = remember(
        exercise.exerciseType,
        addedWtCaliLabel,
        bodyweightLabel,
        cardioLabel,
        standardWtLabel
    ) {
        when (exercise.exerciseType) {
            ExerciseType.ADDED_WEIGHT -> Triple(AddedWtBadgeBg, addedWtCaliLabel, CoralOrange)
            ExerciseType.PURE_BODYWEIGHT -> Triple(BodyweightBadgeBg, bodyweightLabel, MintGreen)
            ExerciseType.CARDIO -> Triple(CardioBadgeBg, cardioLabel, GoldenAmber)
            else -> Triple(StandardWtBadgeBg, standardWtLabel, ElectricCyan)
        }
    }

    val fieldsSetsPrefix = stringResource(R.string.workout_fields_sets_prefix)
    val fieldsSummary = remember(
        exercise.supportedFields,
        exercise.exerciseType,
        unit,
        fieldsSetsPrefix,
        context
    ) {
        val suffix = WeightUnit.fromLabel(unit)
        fieldsSetsPrefix + "  " + exercise.exerciseFields.joinToString("  ") {
            ExerciseFieldCatalog.shortLabel(context, it, suffix)
        }
    }

    // A still frame of the movement, streamed on demand. There is deliberately no "Play" row under
    // it: the whole card opens the detail dialog, which is where the animation belongs. A label
    // between them only pushed the rest of the card down for something the athlete already knows.
    val hasMedia =
        ExerciseMedia.resolve(exercise.customMediaUri, exercise.customMediaIsVideo, exercise.mediaPath) !=
            ExerciseMedia.Source.NONE

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .testTag("exercise_card_${exercise.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = ExerciseCardShape,
        border = ExerciseCardBorder
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Only ever drawn for exercises that actually have media, so rows never get a
                // placeholder hole where an animation could be.
                if (hasMedia) {
                    ExerciseGifThumbnail(
                        localUri = exercise.customMediaUri,
                        localIsVideo = exercise.customMediaIsVideo,
                        mediaPath = exercise.mediaPath
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    // Tapping the name opens the same dialog the Exercises tab uses, so the detail is
                    // one tap away from inside a workout rather than only from the catalog list.
                    Text(
                        text = display.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .then(
                                if (onClick != null) {
                                    Modifier.clickable(onClick = onClick)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(vertical = 2.dp)
                            .testTag("exercise_card_name_${exercise.id}")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.workout_equipment_category,
                            display.equipment,
                            display.category
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .background(badgeBg, ExerciseBadgeShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor
                    )
                }

            }

            // Ownership marker: only the exercises the user created or the AI registered can be
            // edited / deleted. User created = green, AI generated = light blue.
            //
            // An AI registered exercise is custom too, so isCustom alone would label it as the
            // user's own. The AI flag has to win: it is the more specific fact about who made it.
            val isUserOwned = exercise.isUserCreated
            val isAiOwned = exercise.isAiCreated
            if (isUserOwned || isAiOwned) {
                val markerColor = if (isUserOwned) MintGreen else AiBlue
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(markerColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .testTag(
                            if (isUserOwned) {
                                "user_created_marker_${exercise.id}"
                            } else {
                                "ai_generated_marker_${exercise.id}"
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isUserOwned) Icons.Default.Person else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = markerColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isUserOwned) R.string.workout_created_by_you
                                else R.string.workout_ai_generated
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = markerColor
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        onEdit?.let { editAction ->
                            IconButton(
                                onClick = editAction,
                                modifier = Modifier
                                    .size(26.dp)
                                    .testTag("edit_custom_exercise_${exercise.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.workout_edit_exercise_a11y),
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        onDelete?.let { deleteAction ->
                            IconButton(
                                onClick = deleteAction,
                                modifier = Modifier
                                    .size(26.dp)
                                    .testTag("delete_custom_exercise_${exercise.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.workout_delete_exercise_a11y),
                                    tint = FireRed.copy(alpha = 0.85f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            val inlineGuidance = display.instructions.ifBlank { exercise.description }
            if (inlineGuidance.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = inlineGuidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fieldsSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    softWrap = true,
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = onAddToWorkout,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                    border = ExerciseButtonBorder,
                    shape = ExerciseButtonShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .widthIn(min = 112.dp)
                        .heightIn(min = 44.dp)
                        .testTag("exercise_add_set_${exercise.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.workout_add_set),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
