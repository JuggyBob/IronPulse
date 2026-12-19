package com.example.ui.components

import java.util.Locale
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.localization.localized
import com.example.data.model.Exercise
import com.example.data.model.ExerciseSchema
import com.example.data.model.ExerciseField
import com.example.data.model.ExerciseFieldCatalog
import com.example.data.model.ExerciseType
import com.example.data.model.ReservedExerciseNames
import com.example.ui.viewmodel.MainViewModel
import com.example.data.seed.toJsonArray
import com.example.ui.components.AnimatedDropdownField
import com.example.data.model.MuscleCategory
import com.example.data.model.MusclePart
import com.example.data.model.MusclePartResolver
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
import kotlinx.coroutines.delay
import com.example.ui.components.dialogs.LibraryEditWarningDialog
import com.example.ui.components.dialogs.RemoveMediaConfirmationDialog
import com.example.ui.components.dialogs.DiscardChangesConfirmationDialog
import com.example.ui.components.dialogs.IronPulseDialog
import com.example.ui.components.dialogs.IronDialogButton
import com.example.ui.components.dialogs.IronDialogButtonRole

/**
 * The low level editor for a single exercise.
 *
 * Reached from the pen on the exercise information page, and deliberately buried there rather than
 * offered in a list: this is repair work, not routine maintenance, and a pen in the detail view keeps
 * it out of the way until someone goes looking for it.
 *
 * It edits every field that decides what the app asks for when logging, and that is the point. The
 * reported problem was an "explosive pull-up" typed as bodyweight, which made the app ask for hold
 * seconds instead of weight and reps. That is one wrong `exerciseType`, and it cannot be fixed by a
 * partial editor: the type, the muscle group, the target muscle and the equipment all have to be
 * settable together, or the athlete can only correct half of a wrong row.
 *
 * The same editor is used for the library, for the athlete's own exercises and for the ones the AI
 * registered. There is no separate "edit yours" screen any more, which is what made the three drift.
 *
 * @param onSave called with the fully edited exercise. Saving is the caller's job because it knows
 *   which of the two write paths to take.
 * @param onAttachMedia opens the gallery picker, or null when this exercise cannot own media.
 * @param onRemoveMedia clears an attached photo or video, or null when there is nothing to clear.
 */
@Composable
fun ExerciseEditorDialog(
    exercise: Exercise,
    onSave: (Exercise) -> Unit,
    onDismiss: () -> Unit,
    onAttachMedia: (() -> Unit)? = null,
    onRemoveMedia: (() -> Unit)? = null,
    /** Duplicate check supplied by the caller (the ViewModel finder), excluding this row. */
    findSimilar: ((name: String, excludeId: Long) -> Exercise?)? = null,
    /** Async result of the last save request, so "Saved" is only shown once the write landed. */
    saveResult: MainViewModel.LibraryExerciseResult? = null,
    onConsumeSaveResult: () -> Unit = {}
) {
    // Saveable and keyed by exercise id: rotation/process death keeps the typed form, and a
    // swapped exercise argument can never present the previous row's values (32-005).
    var name by rememberSaveable(exercise.id) { mutableStateOf(exercise.name) }
    var category by rememberSaveable(exercise.id) { mutableStateOf(exercise.category) }
    var type by rememberSaveable(exercise.id) { mutableStateOf(exercise.exerciseType) }
    var supportedFields by rememberSaveable(exercise.id, stateSaver = exerciseFieldListSaver()) {
        mutableStateOf(sanitizedExerciseFields(exercise.exerciseFields))
    }
    // A non-empty stored configuration is an explicit athlete/library choice. Until they touch a
    // field chip, changing the type only changes the suggestion.
    var fieldsCustomized by rememberSaveable(exercise.id) { mutableStateOf(exercise.supportedFields.isNotBlank()) }
    var equipment by rememberSaveable(exercise.id) { mutableStateOf(canonicalEquipment(exercise.equipment)) }
    // Old library rows can still carry the dataset's lower case spelling until the reseed touches
    // them; canonicalising here means the dropdown shows the selected option even for those rows.
    var bodyPart by rememberSaveable(exercise.id) { mutableStateOf(ExerciseSchema.canonicalBodyPart(exercise.bodyPart)) }
    var target by rememberSaveable(exercise.id) { mutableStateOf(ExerciseSchema.canonicalTarget(exercise.target)) }
    var secondary by rememberSaveable(
        exercise.id,
        stateSaver = androidx.compose.runtime.saveable.listSaver<List<String>, String>(
            save = { muscles -> muscles },
            restore = { muscles -> muscles.toList() }
        )
    ) { mutableStateOf(exercise.secondaryMuscleList) }
    var secondaryInput by rememberSaveable(exercise.id) { mutableStateOf(exercise.secondaryMuscleList.joinToString(", ")) }
    var guidance by rememberSaveable(exercise.id) {
        mutableStateOf(exercise.instructions.ifBlank { exercise.description })
    }

    // The library row that was edited, so the warning can name what is about to change.
    val isLibrary = !exercise.isCustom && !exercise.isAiGenerated
    // Only the warning's name is translated. The editable fields below stay canonical so saving
    // never writes a localized label back into the exercises table.
    val displayName = exercise.localized().name
    // Menu state for the four dropdowns, kept beside the values they drive so the pairing is
    // obvious when reading the editor.
    var categoryMenuExpanded by remember(exercise.id) { mutableStateOf(false) }
    var equipmentMenuExpanded by remember(exercise.id) { mutableStateOf(false) }
    var bodyPartMenuExpanded by remember(exercise.id) { mutableStateOf(false) }
    var targetMenuExpanded by remember(exercise.id) { mutableStateOf(false) }


    var confirmLibraryEdit by remember(exercise.id) { mutableStateOf(false) }
    var showRemoveMediaConfirmation by remember(exercise.id) { mutableStateOf(false) }
    var showDiscardConfirmation by remember(exercise.id) { mutableStateOf(false) }

    // Shown only when the async write reports Saved; the dialog stays open and says so, instead
    // of vanishing the instant the athlete presses Save. Never set optimistically on tap.
    var showSaved by remember(exercise.id) { mutableStateOf(false) }
    var saveError by remember(exercise.id) { mutableStateOf<String?>(null) }
    var lastSavedSignature by remember(exercise.id) { mutableStateOf<String?>(null) }

    // A confirmation belongs to the version that was saved. As soon as any field changes it is
    // stale, so it goes away instead of claiming the edited form is already on disk. The timeout
    // is the second half of the same rule: the Save button always comes back, even when the
    // athlete only reads what they saved.
    val formSignature = listOf(
        name,
        category,
        type,
        supportedFields,
        equipment,
        bodyPart,
        target,
        secondaryInput,
        guidance
    ).joinToString("\u0000")
    LaunchedEffect(formSignature) {
        if (showSaved) showSaved = false
        saveError = null
    }
    LaunchedEffect(showSaved) {
        if (showSaved) {
            delay(2400)
            showSaved = false
        }
    }
    LaunchedEffect(saveResult) {
        when (val result = saveResult) {
            is MainViewModel.LibraryExerciseResult.Saved -> {
                showSaved = true
                saveError = null
                lastSavedSignature = formSignature
                onConsumeSaveResult()
            }
            is MainViewModel.LibraryExerciseResult.Failed -> {
                saveError = result.reason
                onConsumeSaveResult()
            }
            null -> Unit
        }
    }

    // Same reserved/duplicate gate as the create dialog (32-002): a colliding or reserved rename
    // must not reach the unique-index write at all.
    val isReservedName = name.isNotBlank() && ReservedExerciseNames.isReserved(name)
    val duplicate = remember(name, findSimilar) {
        if (findSimilar == null || name.isBlank()) null else findSimilar(name.trim(), exercise.id)
    }
    val canSaveExercise = name.trim().length >= 2 && !isReservedName && duplicate == null

    // Discard guard (32-006): unsaved edits ask first; a form that was just saved does not.
    val initialSignature = remember(exercise.id) { formSignature }
    val isDirty = formSignature != initialSignature && formSignature != lastSavedSignature
    fun requestDismiss() {
        if (isDirty) showDiscardConfirmation = true else onDismiss()
    }

    IronPulseDialog(
        title = stringResource(R.string.routine_editor_title),
        subtitle = if (isLibrary) {
            stringResource(R.string.routine_editor_library_subtitle)
        } else {
            stringResource(R.string.routine_editor_saved_subtitle)
        },
        icon = Icons.Default.Edit,
        iconTint = ElectricCyan,
        onDismiss = { requestDismiss() },
        leftButton = IronDialogButton(
            text = stringResource(
                if (showSaved) R.string.routine_close_button else R.string.routine_cancel_button
            ),
            role = IronDialogButtonRole.NEUTRAL,
            onClick = { requestDismiss() }
        ),
        rightButton = if (showSaved) null else IronDialogButton(
            text = stringResource(R.string.routine_save_button),
            role = if (isLibrary) IronDialogButtonRole.DESTRUCTIVE else IronDialogButtonRole.CONFIRM,
            testTag = "exercise_editor_save_button",
            enabled = canSaveExercise,
            onClick = {
                // Editing the shipped library is a deliberate act, so it asks first. Everything
                // else saves straight away: the athlete owns those rows already.
                if (isLibrary) {
                    confirmLibraryEdit = true
                } else {
                    onSave(buildEditedExercise(
                        exercise, name, category, type, equipment, bodyPart, target,
                        secondary, guidance, supportedFields
                    ))
                }
            }
        ),
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                saveError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelSmall,
                        color = FireRed,
                        modifier = Modifier.testTag("exercise_editor_save_error")
                    )
                }

                // ---------------- Name ----------------
                EditorField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.routine_editor_name_label),
                    testTag = "exercise_editor_name"
                )

                if (isReservedName) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FireRed.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .border(1.dp, FireRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                            .testTag("exercise_editor_reserved_name_warning"),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = stringResource(R.string.routine_custom_reserved_name_content_desc),
                            tint = FireRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = ReservedExerciseNames.explanation(name),
                            style = MaterialTheme.typography.bodySmall,
                            color = FireRed
                        )
                    }
                }
                if (duplicate != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FireRed.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .border(1.dp, FireRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                            .testTag("exercise_editor_duplicate_warning"),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = stringResource(R.string.routine_custom_duplicate_content_desc),
                            tint = FireRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.routine_custom_duplicate_message,
                                duplicate.localized().name
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = FireRed
                        )
                    }
                }

                // ---------------- Muscle group tag ----------------
                // A dropdown, like the one on the create and edit screens. The athlete already
                // knows this control; a chip grid here meant two different ways to pick one value.
                AnimatedDropdownField(
                    label = stringResource(R.string.routine_editor_muscle_group_label),
                    value = category,
                    icon = Icons.Default.FitnessCenter,
                    accent = VioletPurple,
                    options = MuscleCategory.ALL,
                    expanded = categoryMenuExpanded,
                    onExpandedChange = { categoryMenuExpanded = it },
                    onOptionSelected = { category = it },
                    fieldTestTag = "exercise_editor_category_dropdown",
                    optionTestTagPrefix = "exercise_editor_category_option"
                )

                // ---------------- Exercise type ----------------
                // The whole reason this screen exists: the type decides which fields the logging
                // screen offers, and a wrong one is what made a run ask for barbell weight.
                EditorSectionLabel(stringResource(R.string.routine_editor_exercise_type_section))
                EditorSectionHint(stringResource(R.string.routine_editor_exercise_type_hint))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExerciseType.ALL.forEach { option ->
                        val isSelected = type == option
                        val accent = when (option) {
                            ExerciseType.ADDED_WEIGHT -> CoralOrange
                            ExerciseType.PURE_BODYWEIGHT -> MintGreen
                            ExerciseType.CARDIO -> GoldenAmber
                            else -> ElectricCyan
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) accent.copy(alpha = 0.15f) else DarkBg,
                                    RoundedCornerShape(10.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) accent else DarkBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    type = option
                                    if (!fieldsCustomized) {
                                        supportedFields = suggestedFields(option)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("exercise_editor_type_$option"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exerciseTypeLabel(option),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (isSelected) accent else TextWhite
                                )
                                Text(
                                    text = exerciseTypeFieldSummary(option),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                ExerciseFieldSelector(
                    selected = supportedFields,
                    onToggle = { field ->
                        fieldsCustomized = true
                        val currentFields = sanitizedExerciseFields(supportedFields)
                        supportedFields = if (field in currentFields) {
                            if (currentFields.size > 1) currentFields - field else currentFields
                        } else {
                            currentFields + field
                        }
                    },
                    onUseTypeDefaults = {
                        fieldsCustomized = false
                        supportedFields = suggestedFields(type)
                    }
                )

                // ---------------- Equipment ----------------
                // A dropdown, matching the create screen. Free text made it far too easy to type a
                // near duplicate of an existing equipment tag, which then split the equipment filter.
                AnimatedDropdownField(
                    label = stringResource(R.string.routine_editor_equipment_label),
                    value = equipment,
                    icon = Icons.Default.Build,
                    accent = GoldenAmber,
                    options = COMMON_EQUIPMENT,
                    expanded = equipmentMenuExpanded,
                    onExpandedChange = { equipmentMenuExpanded = it },
                    onOptionSelected = { equipment = it },
                    fieldTestTag = "exercise_editor_equipment_dropdown",
                    optionTestTagPrefix = "exercise_editor_equipment_option"
                )

                // ---------------- Body part ----------------
                // The dataset's own body part vocabulary, offered as a dropdown for the same reason
                // as the muscle group: it is a closed set, and a closed set belongs in a picker.
                AnimatedDropdownField(
                    label = stringResource(R.string.routine_editor_body_part_label),
                    value = bodyPart,
                    icon = Icons.Default.AccessibilityNew,
                    accent = GoldenAmber,
                    options = ExerciseSchema.BODY_PART_OPTIONS,
                    expanded = bodyPartMenuExpanded,
                    onExpandedChange = { bodyPartMenuExpanded = it },
                    onOptionSelected = { bodyPart = it },
                    fieldTestTag = "exercise_editor_body_part_dropdown",
                    optionTestTagPrefix = "exercise_editor_body_part_option"
                )

                // ---------------- Target muscle ----------------
                // The dataset's muscle vocabulary. It is a closed list in the asset, so a picker is
                // both more accurate and faster than typing the same muscle three different ways.
                AnimatedDropdownField(
                    label = stringResource(R.string.routine_editor_target_label),
                    value = target,
                    icon = Icons.Default.Search,
                    accent = CoralOrange,
                    options = ExerciseSchema.TARGET_MUSCLES,
                    expanded = targetMenuExpanded,
                    onExpandedChange = { targetMenuExpanded = it },
                    onOptionSelected = { target = it },
                    fieldTestTag = "exercise_editor_target_dropdown",
                    optionTestTagPrefix = "exercise_editor_target_option"
                )

                // ---------------- Secondary muscles ----------------
                EditorSectionLabel(stringResource(R.string.routine_editor_secondary_section))
                EditorField(
                    value = secondaryInput,
                    onValueChange = { input ->
                        secondaryInput = input
                        secondary = input.split(',', '\n')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinct()
                    },
                    label = stringResource(R.string.routine_editor_secondary_label),
                    placeholder = stringResource(R.string.routine_editor_secondary_placeholder),
                    testTag = "exercise_editor_secondary"
                )

                // ---------------- Instructions ----------------
                EditorSectionLabel(stringResource(R.string.routine_editor_instructions_section))
                EditorField(
                    value = guidance,
                    onValueChange = { guidance = it },
                    label = stringResource(R.string.routine_editor_instructions_label),
                    minLines = 3,
                    singleLine = false,
                    placeholder = stringResource(R.string.routine_editor_instructions_placeholder),
                    testTag = "exercise_editor_instructions"
                )

                // ---------------- Media ----------------
                if (onAttachMedia != null) {
                    EditorSectionLabel(stringResource(R.string.routine_editor_media_section))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkBg, RoundedCornerShape(10.dp))
                            .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            tint = if (exercise.customMediaUri.isNotBlank()) ElectricCyan else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (exercise.customMediaUri.isBlank()) {
                                stringResource(R.string.routine_editor_media_empty)
                            } else {
                                stringResource(R.string.routine_editor_media_attached)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onAttachMedia,
                            modifier = Modifier.testTag("exercise_editor_attach_media")
                        ) {
                            Text(
                                text = stringResource(
                                    if (exercise.customMediaUri.isBlank()) R.string.routine_media_add_button
                                    else R.string.routine_media_replace_button
                                ),
                                color = ElectricCyan
                            )
                        }
                        if (onRemoveMedia != null && exercise.customMediaUri.isNotBlank()) {
                            TextButton(
                                onClick = { showRemoveMediaConfirmation = true },
                                modifier = Modifier.testTag("exercise_editor_remove_media")
                            ) {
                                Text(stringResource(R.string.routine_media_remove_button), color = FireRed)
                            }
                        }
                    }
                }

                // ---------------- Dataset keys (read only) ----------------
                // Shown so the low level editing is complete without being dangerous: these two tie the
                // row to the dataset record, and editing them would break the next catalog reseed.
                if (exercise.sourceId.isNotBlank() || exercise.mediaPath.isNotBlank()) {
                    EditorSectionLabel(stringResource(R.string.routine_editor_dataset_keys_section))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReadOnlyKeyRow(
                            stringResource(R.string.routine_editor_dataset_record_label),
                            exercise.sourceId.ifBlank { stringResource(R.string.routine_editor_none_value) }
                        )
                        ReadOnlyKeyRow(
                            stringResource(R.string.routine_editor_animation_file_label),
                            exercise.mediaPath.ifBlank { stringResource(R.string.routine_editor_none_value) }
                        )
                    }
                }
            }
            if (showSaved) {
                SaveConfirmation(modifier = Modifier.testTag("exercise_editor_saved_confirmation"))
            }
        }
    )

    if (confirmLibraryEdit) {
        LibraryEditWarningDialog(
            exerciseName = displayName,
            onConfirm = {
                confirmLibraryEdit = false
                onSave(
                    buildEditedExercise(
                        exercise, name, category, type, equipment, bodyPart, target,
                        secondary, guidance, supportedFields
                    )
                )
            },
            onDismiss = { confirmLibraryEdit = false }
        )
    }

    // Removing attached media deletes the underlying file at once, so it asks first instead of
    // firing from a single tap next to edits the athlete may still cancel.
    if (showRemoveMediaConfirmation) {
        RemoveMediaConfirmationDialog(
            titleText = stringResource(R.string.routine_media_remove_button),
            confirmTestTag = "exercise_editor_confirm_remove_media_button",
            onConfirm = {
                showRemoveMediaConfirmation = false
                onRemoveMedia?.invoke()
            },
            onDismiss = { showRemoveMediaConfirmation = false }
        )
    }

    if (showDiscardConfirmation) {
        DiscardChangesConfirmationDialog(
            confirmTestTag = "exercise_editor_discard_confirm_button",
            onConfirm = {
                showDiscardConfirmation = false
                onDismiss()
            },
            onDismiss = { showDiscardConfirmation = false }
        )
    }
}

/**
 * The confirmation that the exercise was saved.
 *
 * A circle springs in and the checkmark lands in it a moment later, so the athlete sees the change
 * land rather than being told it did. The dialog stays open underneath it: the fields they typed
 * are still there, and closing is their call.
 */
@Composable
private fun SaveConfirmation(modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val circleScale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.25f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "saved_circle_scale"
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 200, delayMillis = 130),
        label = "saved_check_alpha"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = circleScale
                    scaleY = circleScale
                }
                .background(MintGreen, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = OnAccent,
                modifier = Modifier
                    .size(15.dp)
                    .alpha(checkAlpha)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.routine_editor_saved_label),
            color = MintGreen,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * The confirmation before a library row is written.
 *
 * Red, and specific about what changes, because the athlete is about to overwrite data that shipped
 * with the app. Naming the fields they have changed rather than a generic warning means they can catch
 * a wrong tap before it lands, and the revert in Settings is the way back if they miss it.
 */


/** Builds the exercise to save, carrying over every field the editor does not expose. */
private fun buildEditedExercise(
    original: Exercise,
    name: String,
    category: String,
    type: String,
    equipment: String,
    bodyPart: String,
    target: String,
    secondary: List<String>,
    guidance: String,
    supportedFields: List<ExerciseField>
): Exercise = original.copy(
    name = name.trim(),
    normalizedName = name.trim().lowercase(Locale.ROOT),
    category = category,
    exerciseType = type,
    supportedFields = ExerciseFieldCatalog.serialize(
        ExerciseFieldCatalog.safeExplicit(sanitizedExerciseFields(supportedFields), type)
    ),
    equipment = equipment.trim().ifBlank { "Bodyweight" },
    bodyPart = bodyPart.trim(),
    target = target.trim(),
    secondaryMuscles = secondary.toJsonArray(),
    // The dataset rows carry their coaching text in `instructions`; the user's own rows only ever had
    // the free text `description` box. Writing both keeps whichever one a reader prefers populated,
    // so the detail page shows the same text whichever field it looks at first.
    instructions = guidance.trim(),
    description = guidance.trim()
)

/** The human label for an exercise type, shared with the detail page. */
@Composable
internal fun exerciseTypeLabel(type: String): String = when (type) {
    ExerciseType.ADDED_WEIGHT -> stringResource(R.string.routine_editor_type_added_weight)
    ExerciseType.PURE_BODYWEIGHT -> stringResource(R.string.routine_editor_type_bodyweight)
    ExerciseType.CARDIO -> stringResource(R.string.routine_editor_type_cardio)
    else -> stringResource(R.string.routine_editor_type_standard_weight)
}

/** What this type logs, so the consequence of the choice is visible before saving. */
@Composable
private fun exerciseTypeFieldSummary(type: String): String = when (type) {
    ExerciseType.ADDED_WEIGHT -> stringResource(R.string.routine_editor_type_defaults_added_weight)
    ExerciseType.PURE_BODYWEIGHT -> stringResource(R.string.routine_editor_type_defaults_reps_hold)
    ExerciseType.CARDIO -> stringResource(R.string.routine_editor_type_defaults_time_distance)
    else -> stringResource(R.string.routine_editor_type_defaults_weight_reps)
}

@Composable
private fun EditorSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = TextMuted
    )
}

@Composable
private fun EditorSectionHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = ElectricCyan
    )
}

@Composable
private fun EditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String,
    placeholder: String = "",
    minLines: Int = 1,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isBlank()) {
            null
        } else {
            { Text(placeholder, color = TextMuted, style = MaterialTheme.typography.bodySmall) }
        },
        minLines = minLines,
        maxLines = maxOf(minLines, 6),
        singleLine = singleLine,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = DarkBorder,
            focusedLabelColor = ElectricCyan,
            unfocusedLabelColor = TextMuted,
            cursorColor = ElectricCyan,
            focusedContainerColor = DarkBg,
            unfocusedContainerColor = DarkBg,
            focusedTextColor = TextWhite,
            unfocusedTextColor = TextWhite
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}


@Composable
private fun ReadOnlyKeyRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DarkBg)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = TextWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BulletRow(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(FireRed)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextWhite.copy(alpha = 0.9f),
            modifier = Modifier.weight(1f)
        )
    }
}

// Equipment options come from COMMON_EQUIPMENT in CustomExerciseComponents.kt, the single list
// both editors share (32-013).
