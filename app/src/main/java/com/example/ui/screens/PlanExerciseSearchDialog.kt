/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.localization.LocalExerciseLocale
import com.example.data.localization.LocalExerciseTranslations
import com.example.data.localization.localized
import com.example.data.model.Exercise
import com.example.data.model.ExerciseDisplay
import com.example.data.model.ExerciseSchema
import com.example.data.model.ExerciseSearch
import com.example.data.model.ReservedExerciseNames
import com.example.ui.components.dialogs.ExerciseDetailDialog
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Dedicated, full-catalog exercise search for the Routine editor.
 *
 * Results are ranked by [ExerciseSearch], never truncated, and virtualised in a lazy list. Category
 * chips narrow the ranked set without changing the relevance order.
 */
@Composable
fun PlanExerciseSearchDialog(
    allExercises: List<Exercise>,
    alreadyAddedIds: Set<Long>,
    unitSuffix: String,
    isCatalogReady: Boolean = true,
    onAdd: (Exercise) -> Unit,
    onDismiss: () -> Unit,
    /** True while the AI is filling in an exercise the search could not find. */
    isAiWorking: Boolean = false,
    /** The last AI refusal, kept on screen so the two shortcuts never fail silently. */
    aiErrorMessage: String? = null,
    onAskAi: (String) -> Unit = {},
    onCreateMissing: (String) -> Unit = {},
    onClearAiError: () -> Unit = {}
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(ALL_CATEGORIES) }
    var visible by remember { mutableStateOf(false) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val allCategoryLabel = stringResource(R.string.plan_search_all_category)

    LaunchedEffect(Unit) { visible = true }

    // Canonical values drive selection and filtering; labels are display-only.
    val categories = remember(allExercises, context, allCategoryLabel) {
        listOf(ALL_CATEGORIES to allCategoryLabel) + allExercises
            .mapNotNull { it.category.trim().takeIf(String::isNotEmpty) }
            .distinct()
            .sorted()
            .map { it to ExerciseSchema.muscleCategoryLabel(context, it) }
    }

    val resultListState = rememberLazyListState()
    LaunchedEffect(query, selectedCategory) {
        resultListState.scrollToItem(0)
    }

    val trimmedQuery = query.trim()
    // "user_generated" and "ai_generated" are flags rather than text: they list the athlete's own
    // rows and the AI-registered rows. The routine picker used to rank them as ordinary words and
    // returned nothing, while the same search worked on the workout page.
    val isUserGeneratedFilter =
        trimmedQuery.equals(ReservedExerciseNames.USER_GENERATED, ignoreCase = true)
    val isAiGeneratedFilter =
        trimmedQuery.equals(ReservedExerciseNames.AI_GENERATED, ignoreCase = true)
    val isMagicTag = isUserGeneratedFilter || isAiGeneratedFilter
    // Localized display text keyed by exercise id (25-009): rows show localized names, so the
    // search must also match them, not only the canonical English name/category/equipment.
    val exerciseTranslations = LocalExerciseTranslations.current
    val exerciseLocale = LocalExerciseLocale.current
    val localizedById = remember(allExercises, exerciseTranslations, exerciseLocale) {
        allExercises.associate { exercise ->
            exercise.id to ExerciseDisplay.from(
                exercise,
                exerciseTranslations[exercise.sourceId],
                exerciseLocale
            )
        }
    }
    val hasLocalizedNames = remember(localizedById) {
        localizedById.values.any { it.isTranslated }
    }
    val results = remember(allExercises, query, selectedCategory, localizedById, hasLocalizedNames) {
        val pool = if (selectedCategory == ALL_CATEGORIES) {
            allExercises
        } else {
            allExercises.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
        when {
            isUserGeneratedFilter -> pool.filter { it.isCustom && !it.isAiGenerated }
            isAiGeneratedFilter -> pool.filter { it.isAiGenerated }
            else -> {
                val canonical = ExerciseSearch.rank(pool, query)
                if (!hasLocalizedNames || query.isBlank()) {
                    canonical
                } else {
                    val localizedCopies = pool.map { exercise ->
                        val display = localizedById[exercise.id]
                        if (display == null || !display.isTranslated) {
                            exercise
                        } else {
                            exercise.copy(
                                name = display.name,
                                category = display.category,
                                equipment = display.equipment
                            )
                        }
                    }
                    val localizedRanked = ExerciseSearch.rank(localizedCopies, query)
                    val normalizedQuery = ExerciseSearch.normalize(query)
                    val exactLocalizedIds = if (normalizedQuery.isEmpty()) {
                        emptyList()
                    } else {
                        localizedRanked
                            .filter { exercise ->
                                ExerciseSearch.normalize(localizedById[exercise.id]?.name.orEmpty()) ==
                                    normalizedQuery
                            }
                            .map { it.id }
                    }
                    val byId = pool.associateBy { it.id }
                    (exactLocalizedIds + canonical.map { it.id } + localizedRanked.map { it.id })
                        .distinct()
                        .mapNotNull { byId[it] }
                }
            }
        }
    }

    val close: () -> Unit = {
        if (visible) {
            visible = false
            scope.launch {
                delay(150)
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(170)) + scaleIn(tween(200), initialScale = 0.96f),
                exit = fadeOut(tween(130)) + scaleOut(tween(150), targetScale = 0.97f)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.92f)
                        .testTag("plan_exercise_search_dialog"),
                    shape = RoundedCornerShape(24.dp),
                    color = DarkSurface,
                    border = BorderStroke(1.dp, DarkBorder),
                    shadowElevation = 18.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(ElectricCyan.copy(alpha = 0.14f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.plan_search_title),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TextWhite
                                )
                                Text(
                                    stringResource(R.string.plan_search_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            IconButton(
                                onClick = close,
                                modifier = Modifier.testTag("plan_exercise_search_close")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.plan_search_close_a11y),
                                    tint = TextMuted
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = query,
                            onValueChange = { next ->
                                query = next
                                if (next.isNotBlank()) onClearAiError()
                            },
                            placeholder = { Text(stringResource(R.string.plan_search_placeholder)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = ElectricCyan
                                )
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = stringResource(R.string.plan_search_clear_a11y),
                                            tint = TextMuted
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = exerciseSearchFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plan_exercise_search_input")
                        )

                        Spacer(Modifier.height(10.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 1.dp)
                        ) {
                            items(categories, key = { it.first }) { (category, label) ->
                                val selected = category == selectedCategory
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategory = category },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = DarkBorder,
                                        selectedBorderColor = ElectricCyan.copy(alpha = 0.7f)
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = DarkBg,
                                        labelColor = TextMuted,
                                        selectedContainerColor = ElectricCyan.copy(alpha = 0.16f),
                                        selectedLabelColor = ElectricCyan
                                    ),
                                    modifier = Modifier.testTag(
                                        "plan_exercise_category_${category.lowercase()}"
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Keep the count on its own full-width line: the tap note must never
                        // steal horizontal space from it, whatever font or locale is active.
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = when {
                                    query.isBlank() && selectedCategory == ALL_CATEGORIES ->
                                        stringResource(R.string.plan_search_all_count, results.size)
                                    query.isBlank() -> stringResource(
                                        R.string.plan_search_category_count,
                                        categories.firstOrNull { it.first == selectedCategory }?.second
                                            ?: selectedCategory,
                                        results.size
                                    )
                                    else -> pluralStringResource(
                                        R.plurals.plan_search_result_count,
                                        results.size,
                                        results.size
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                stringResource(R.string.plan_search_tap_add_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted.copy(alpha = 0.8f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        if (results.isEmpty()) {
                            if (trimmedQuery.isNotBlank() && !isMagicTag && isCatalogReady) {
                                // Nothing in the catalog matches: offer the same two shortcuts
                                // the older routine builder had, right here in the picker.
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    NoExerciseFoundCard(
                                        searchedName = trimmedQuery,
                                        isAiWorking = isAiWorking,
                                        aiErrorMessage = aiErrorMessage,
                                        onAskAi = { onAskAi(trimmedQuery) },
                                        onCreateIt = { onCreateMissing(trimmedQuery) }
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = null,
                                        tint = TextMuted.copy(alpha = 0.55f),
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        stringResource(R.string.plan_search_empty_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = TextWhite
                                    )
                                    Text(
                                        stringResource(R.string.plan_search_empty_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = resultListState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 6.dp)
                            ) {
                                items(results, key = { it.id }) { exercise ->
                                    val added = exercise.id in alreadyAddedIds
                                    ExerciseSearchResultRow(
                                        exercise = exercise,
                                        added = added,
                                        onShowDetails = { detailExercise = exercise },
                                        onAdd = { onAdd(exercise) }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = close,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plan_exercise_search_done"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = OnAccent
                            ),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text(stringResource(R.string.plan_search_done), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    detailExercise?.let { exercise ->
        val alreadyAdded = alreadyAddedIds.contains(exercise.id)
        ExerciseDetailDialog(
            exercise = exercise,
            unit = unitSuffix,
            onAddSet = {
                if (!alreadyAdded) onAdd(exercise)
                detailExercise = null
            },
            addLabel = stringResource(
                if (alreadyAdded) R.string.plan_search_added_to_routine else R.string.plan_search_add_to_routine
            ),
            onDismiss = { detailExercise = null }
        )
    }
}

@Composable
private fun ExerciseSearchResultRow(
    exercise: Exercise,
    added: Boolean,
    onShowDetails: () -> Unit,
    onAdd: () -> Unit
) {
    // Ranking and storage use the canonical row; the result text is display-only.
    val display = exercise.localized()
    val fontScale = LocalDensity.current.fontScale
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_exercise_search_result_${exercise.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (added) DarkBg.copy(alpha = 0.6f) else DarkBg,
        border = BorderStroke(
            1.dp,
            if (added) MintGreen.copy(alpha = 0.35f) else DarkBorder
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // The add-button label grows with the font scale, so the width at which it
            // starts starving the name grows too. Below that width, move the button to
            // its own line so it stays fully visible and the name gets the full row.
            val stackButton = maxWidth < 236.dp * fontScale
            if (stackButton) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExerciseSearchResultIcon(added = added)
                        Spacer(Modifier.width(10.dp))
                        ExerciseSearchResultText(
                            exerciseId = exercise.id,
                            name = display.name,
                            subtitle = display.subtitle,
                            onShowDetails = onShowDetails,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        ExerciseSearchAddButton(
                            exerciseId = exercise.id,
                            added = added,
                            onAdd = onAdd
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExerciseSearchResultIcon(added = added)
                    Spacer(Modifier.width(10.dp))
                    ExerciseSearchResultText(
                        exerciseId = exercise.id,
                        name = display.name,
                        subtitle = display.subtitle,
                        onShowDetails = onShowDetails,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    ExerciseSearchAddButton(
                        exerciseId = exercise.id,
                        added = added,
                        onAdd = onAdd
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseSearchResultIcon(added: Boolean) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(
                if (added) MintGreen.copy(alpha = 0.12f) else ElectricCyan.copy(alpha = 0.10f),
                RoundedCornerShape(11.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.FitnessCenter,
            contentDescription = null,
            tint = if (added) MintGreen else ElectricCyan,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ExerciseSearchResultText(
    exerciseId: Long,
    name: String,
    subtitle: String,
    onShowDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable { onShowDetails() }
            .testTag("plan_exercise_name_$exerciseId")
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextWhite,
            // At 1.5x+ a long catalog name needs four lines; two still ellipsized it at 2x
            // even after the add button had stacked and the name owned the whole row.
            maxLines = if (LocalDensity.current.fontScale >= 1.5f) 4 else 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExerciseSearchAddButton(
    exerciseId: Long,
    added: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onAdd,
        enabled = !added,
        shape = RoundedCornerShape(9.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ElectricCyan,
            contentColor = OnAccent,
            disabledContainerColor = DarkSurfaceVariant,
            disabledContentColor = MintGreen
        ),
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
        modifier = modifier.testTag("plan_exercise_add_$exerciseId")
    ) {
        Icon(
            imageVector = if (added) Icons.Default.Check else Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(
                if (added) R.string.plan_search_added else R.string.plan_search_add
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}

@Composable
private fun exerciseSearchFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DarkBg,
    unfocusedContainerColor = DarkBg,
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = DarkBorder,
    focusedTextColor = TextWhite,
    unfocusedTextColor = TextWhite,
    focusedPlaceholderColor = TextMuted,
    unfocusedPlaceholderColor = TextMuted,
    cursorColor = ElectricCyan
)

private const val ALL_CATEGORIES = "All"
