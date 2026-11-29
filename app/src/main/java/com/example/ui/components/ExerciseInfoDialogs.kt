package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.localization.localized
import com.example.data.model.Exercise
import com.example.data.model.ExerciseInstructions
import com.example.data.model.ExerciseSchema
import com.example.data.model.ExerciseType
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

/**
 * Searchable muscle picker.
 *
 * Opens from the square button that sits on top of the muscle category chips. The body map is
 * interactive here: tapping a muscle highlights it and filters the exercise list underneath.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MuscleSelectorDialog(
    selected: MusclePart?,
    onSelect: (MusclePart?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) {
            MusclePart.selectable
        } else {
            MusclePart.selectable.filter { part ->
                part.label.lowercase().contains(q) || part.searchTerms.any { it.contains(q) }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 24.dp)
                .heightIn(max = 640.dp)
                .testTag("muscle_selector_dialog"),
            color = DarkSurface,
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.exercise_detail_choose_body_part),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.exercise_detail_muscle_filter_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(12.dp))

                MuscleBodyMap(
                    highlighted = selected,
                    onSelect = { part -> onSelect(if (part == selected) null else part) }
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            stringResource(R.string.exercise_detail_search_muscle_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkBg,
                        unfocusedContainerColor = DarkBg,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("muscle_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.exercise_detail_no_muscle_match, query),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filtered.forEach { part ->
                            val isSelected = part == selected
                            Row(
                                modifier = Modifier
                                    .background(
                                        if (isSelected) ElectricCyan else DarkSurfaceVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) ElectricCyan else DarkBorder,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSelect(if (isSelected) null else part) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("muscle_part_chip_${part.name}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = OnAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = part.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) OnAccent else TextWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { onSelect(null) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MintGreen),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MintGreen),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("muscle_picker_clear_button")
                    ) {
                        Text(
                            text = stringResource(R.string.exercise_detail_clear),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MintGreen
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("muscle_picker_done_button")
                    ) {
                        Text(
                            text = stringResource(R.string.exercise_detail_done),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = OnAccent
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full information of a single exercise.
 *
 * The body illustration here is read-only on purpose: it is tied to the muscle group this exercise
 * trains, not to a filter, so tapping it does nothing.
 */
@Composable
fun ExerciseDetailDialog(
    exercise: Exercise,
    unit: String,
    /**
     * Null makes this a read-only detail sheet: the routine editor opens it to inspect an exercise,
     * where adding a live set is not what the button would mean.
     */
    onAddSet: (() -> Unit)?,
    /** Null falls back to the localized "Add Set" label. */
    addLabel: String? = null,
    onDismiss: () -> Unit,
    /** Drives the "Autoplay exercise demos" setting. See [ExerciseGif]. */
    autoplayDemos: Boolean = true,
    /**
     * Offered only on exercises the athlete owns, since the shipped library is locked. Opens the
     * gallery picker so they can attach a photo or video of their own variation.
     */
    onAttachMedia: (() -> Unit)? = null,
    /** Clears an attached photo or video. Same ownership restriction as [onAttachMedia]. */
    onRemoveMedia: (() -> Unit)? = null,
    /**
     * Opens the low level editor for this exercise.
     *
     * Non-null for every exercise, library rows included. The shipped catalog is not always right,
     * and an athlete who can see the mistake has to be able to fix it; the editor itself shows the
     * warning before anything is written. See [ExerciseEditorDialog].
     */
    onEdit: (() -> Unit)? = null,
    /** The exercise's saved default rest, shown under Targets when [onDefaultRestChange] exists. */
    defaultRestSeconds: Int = 0,
    /** Persists a new default rest for this exercise, in seconds; 0 turns it off. */
    onDefaultRestChange: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    // Display-only translation. The canonical exercise still drives the body map, ownership and
    // every callback; only the text shown below comes from the resolved display record.
    val display = exercise.localized()
    val muscle = remember(exercise.id, exercise.category, exercise.equipment, exercise.name) {
        MusclePartResolver.resolve(exercise)
    }
    val fields = remember(exercise.supportedFields, exercise.exerciseType, context) {
        MusclePartResolver.trackedFields(context, exercise)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(max = 640.dp)
                .testTag("exercise_detail_dialog"),
            color = DarkSurface,
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // ---------------- Header ----------------
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = display.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(
                                R.string.exercise_detail_equipment_category,
                                display.equipment,
                                display.category
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(DarkSurfaceVariant, CircleShape)
                            .clickable { onDismiss() }
                            .testTag("close_exercise_detail_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✕",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextMuted
                        )
                    }

                    // The pen opens the low level editor. Same icon everywhere, so the route to it is
                    // discoverable from the exercise itself rather than only from a search result.
                    if (onEdit != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    if (exercise.isCustom || exercise.isAiGenerated) {
                                        ElectricCyan.copy(alpha = 0.15f)
                                    } else {
                                        // Tinted for a library row on purpose: it is about to write
                                        // data that shipped with the app, and the affordance should
                                        // say so before the athlete taps it.
                                        FireRed.copy(alpha = 0.15f)
                                    },
                                    CircleShape
                                )
                                .clickable { onEdit() }
                                .testTag("edit_exercise_detail_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.exercise_detail_edit_exercise_a11y),
                                tint = if (exercise.isCustom || exercise.isAiGenerated) {
                                    ElectricCyan
                                } else {
                                    FireRed
                                },
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // ---------------- Tags ----------------
                Spacer(modifier = Modifier.height(10.dp))
                TagFlow {
                    DetailTag(
                        text = when (exercise.exerciseType) {
                            ExerciseType.ADDED_WEIGHT -> stringResource(R.string.exercise_detail_added_weight)
                            ExerciseType.PURE_BODYWEIGHT -> stringResource(R.string.exercise_detail_bodyweight)
                            ExerciseType.CARDIO -> stringResource(R.string.exercise_detail_cardio)
                            else -> stringResource(R.string.exercise_detail_standard_weight)
                        },
                        color = when (exercise.exerciseType) {
                            ExerciseType.ADDED_WEIGHT -> CoralOrange
                            ExerciseType.PURE_BODYWEIGHT -> MintGreen
                            ExerciseType.CARDIO -> GoldenAmber
                            else -> ElectricCyan
                        }
                    )
                    DetailTag(text = display.category, color = VioletPurple)
                    DetailTag(text = display.equipment, color = GoldenAmber)
                    // An AI registered exercise is custom as well, so the AI flag has to be tested
                    // first: it is the more specific fact about who made it.
                    if (exercise.isAiCreated) {
                        DetailTag(text = stringResource(R.string.exercise_detail_ai_generated), color = AiBlue)
                    } else if (exercise.isUserCreated) {
                        DetailTag(text = stringResource(R.string.exercise_detail_created_by_you), color = MintGreen)
                    }
                    // Only when it says something the category does not already say
                    if (muscle != null && !muscle.label.equals(exercise.category, ignoreCase = true)) {
                        DetailTag(text = muscle.label, color = ElectricCyan)
                    }
                }

                // ---------------- Fields to log ----------------
                Spacer(modifier = Modifier.height(14.dp))
                SectionTitle(stringResource(R.string.exercise_detail_fields_you_log))
                Spacer(modifier = Modifier.height(6.dp))
                TagFlow {
                    fields.forEach { field ->
                        Row(
                            modifier = Modifier
                                .background(DarkBg, RoundedCornerShape(8.dp))
                                .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = field,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextWhite
                            )
                        }
                    }
                }

                // ---------------- Media ----------------
                // A video or photo the athlete attached wins over the dataset animation, and nothing
                // is bundled in the apk. Only their own exercises can have media attached at all.
                Spacer(modifier = Modifier.height(12.dp))
                ExerciseGif(
                    localUri = exercise.customMediaUri,
                    localIsVideo = exercise.customMediaIsVideo,
                    mediaPath = exercise.mediaPath,
                    autoplay = autoplayDemos,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    showAttribution = true,
                    cornerRadius = 14
                )

                // Media the athlete added themselves. Only ever offered on their own exercises.
                if (onAttachMedia != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("exercise_media_actions")
                    ) {
                        FilledTonalButton(
                            onClick = onAttachMedia,
                            modifier = Modifier.testTag("exercise_attach_media_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (exercise.customMediaUri.isBlank()) {
                                    stringResource(R.string.exercise_detail_add_own_media)
                                } else {
                                    stringResource(R.string.exercise_detail_replace_media)
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        if (onRemoveMedia != null && exercise.customMediaUri.isNotBlank()) {
                            TextButton(
                                onClick = onRemoveMedia,
                                modifier = Modifier.testTag("exercise_remove_media_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.exercise_detail_remove_media),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FireRed
                                )
                            }
                        }
                    }
                }

                // ---------------- Instructions ----------------
                // Dataset exercises carry their real coaching text in `instructions`; the user's
                // own exercises only ever had the free text `description` box. The dataset writes
                // one paragraph per exercise, so it is split into steps here instead of being
                // shown as a wall of text.
                val guidance = display.instructions.ifBlank { exercise.description }
                val steps = remember(guidance) { ExerciseInstructions.steps(guidance) }
                if (steps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SectionTitle(stringResource(R.string.exercise_detail_instructions_title))
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        steps.forEach { step ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan,
                                    modifier = Modifier.width(14.dp)
                                )
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextWhite,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // ---------------- Target muscles ----------------
                // The dataset's primary target and its synergist list, shown as the existing tags.
                val secondary = display.secondaryMuscles
                if (display.target.isNotBlank() || secondary.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SectionTitle(stringResource(R.string.exercise_detail_targets_title))
                    Spacer(modifier = Modifier.height(6.dp))
                    TagFlow {
                        (listOf(display.target) + secondary)
                            .map { ExerciseSchema.canonicalTarget(it) }
                            .filter { it.isNotBlank() }
                            .distinctBy { it.lowercase() }
                            .forEach { muscleName ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ElectricCyan.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = muscleName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                    }
                }

                // ---------------- Default rest ----------------
                if (onDefaultRestChange != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    DefaultRestSection(
                        seconds = defaultRestSeconds,
                        onChange = onDefaultRestChange
                    )
                }

                // ---------------- Body ----------------
                Spacer(modifier = Modifier.height(14.dp))
                SectionTitle(stringResource(R.string.exercise_detail_body_parts_trained))
                Spacer(modifier = Modifier.height(6.dp))
                MuscleBodyMap(highlighted = muscle, onSelect = null, maxFigureHeight = 230.dp)

                // ---------------- Add set ----------------
                // Read-only views (the routine editor) pass null and keep the sheet purely
                // informational; there is no live workout to add a set to there.
                if (onAddSet != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onAddSet,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintGreen,
                            contentColor = OnAccent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("exercise_detail_add_set_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = OnAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = addLabel ?: stringResource(R.string.exercise_detail_add_set),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = OnAccent
                        )
                    }
                }
            }
        }
    }
}

/**
 * The per-exercise rest default, kept next to the exercise's targets rather than in a separate
 * overflow menu. It belongs to the exercise, not to a routine entry.
 */
@Composable
private fun DefaultRestSection(
    seconds: Int,
    onChange: (Int) -> Unit
) {
    SectionTitle(stringResource(R.string.exercise_detail_default_rest))
    Spacer(modifier = Modifier.height(6.dp))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exercise_default_rest_section"),
        color = DarkBg,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(MintGreen.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MintGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (seconds > 0) {
                            stringResource(R.string.exercise_detail_rest_seconds_after_each_set, seconds)
                        } else {
                            stringResource(R.string.exercise_detail_no_automatic_rest)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.exercise_detail_rest_explanation),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            // One row, scrollable horizontally. Wrapping 180s onto a second row left an empty
            // band above the stepper and made the card unnecessarily tall.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0, 30, 60, 90, 120, 180).forEach { preset ->
                    FilterChip(
                        selected = seconds == preset,
                        onClick = { onChange(preset) },
                        label = {
                            Text(
                                if (preset == 0) {
                                    stringResource(R.string.exercise_detail_off)
                                } else {
                                    stringResource(R.string.exercise_detail_seconds_short, preset)
                                }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintGreen.copy(alpha = 0.16f),
                            selectedLabelColor = MintGreen
                        ),
                        modifier = Modifier.testTag("exercise_default_rest_preset_$preset")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.exercise_detail_rest_step_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier
                        .background(DarkSurface, RoundedCornerShape(8.dp))
                        .border(1.dp, DarkBorder, RoundedCornerShape(8.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onChange((seconds - 15).coerceAtLeast(0)) },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("exercise_default_rest_decrease")
                    ) {
                        Text("-", color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (seconds > 0) {
                            stringResource(R.string.exercise_detail_seconds_short, seconds)
                        } else {
                            stringResource(R.string.exercise_detail_off)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (seconds > 0) MintGreen else TextMuted,
                        modifier = Modifier
                            .width(58.dp)
                            .testTag("exercise_default_rest_value"),
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = { onChange((seconds + 15).coerceAtMost(3600)) },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("exercise_default_rest_increase")
                    ) {
                        Text("+", color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagFlow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = { content() }
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = TextMuted
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailTag(text: String, color: Color) {
    Row(
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
