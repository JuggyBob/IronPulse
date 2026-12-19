/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BodyWeightLog
import com.example.data.model.WeightConversion
import com.example.ui.components.ProgressionLineChart
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.OnDanger
import com.example.ui.theme.OnAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.MainViewModel
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.components.dialogs.WeighInLogDialog
import com.example.ui.components.dialogs.DeleteWeighInDialog

/**
 * The Body Weight Timeline and Weigh-in Logs moved from Profile to Progress.
 *
 * They read the same ViewModel flows and use the same WeighInLogsPanel, storage and conversions as
 * before. Only their location changed.
 */
@Composable
fun BodyWeightProgressSection(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val weightUnit by viewModel.weightUnit.collectAsStateWithLifecycle()
    val weightLogs by viewModel.weightLogs.collectAsStateWithLifecycle()
    val chartPointsKg by viewModel.bodyWeightChartPoints.collectAsStateWithLifecycle()

    var showLogDialog by remember { mutableStateOf(false) }
    var weighInsExpanded by remember { mutableStateOf(false) }
    var weightInputError by remember { mutableStateOf<String?>(null) }
    var weighInToDelete by remember { mutableStateOf<BodyWeightLog?>(null) }
    val invalidWeightMessage = stringResource(R.string.home_invalid_weight)
    var newWeightInput by remember { mutableStateOf("") }
    var weightNoteInput by remember { mutableStateOf("") }
    val sortedLogs = remember(weightLogs) { weightLogs.sortedByDescending { it.timestamp } }
    // Keyed on the current default locale so an app language change rebuilds the formatter.
    val dateFormat = remember(Locale.getDefault()) {
        (DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()) as SimpleDateFormat)
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().testTag("body_weight_timeline_card"),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.history_body_weight_timeline),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.history_target_reference_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            newWeightInput = WeightConversion.format(
                                userProfile.currentWeightKg,
                                weightUnit,
                                withUnit = false
                            )
                            weightNoteInput = MainViewModel.WEIGH_IN_NOTE_MORNING
                            weightInputError = null
                            showLogDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintGreen,
                            contentColor = OnAccent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("log_weight_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.history_log_today),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                ProgressionLineChart(
                    points = remember(chartPointsKg, weightUnit) {
                        chartPointsKg.map { point ->
                            point.copy(value = WeightConversion.fromKg(point.value, weightUnit))
                        }
                    },
                    yAxisUnit = weightUnit.suffix,
                    lineColor = MintGreen,
                    referenceLineValue = WeightConversion.fromKg(userProfile.targetWeightKg, weightUnit),
                    referenceLineLabel = stringResource(
                        R.string.history_target_reference_label,
                        WeightConversion.format(userProfile.targetWeightKg, weightUnit)
                    )
                )
            }
        }

        // The timeline card and the logs belong together: the old 16dp gap plus the 48dp header
        // row left a wide empty band between the two cards.
        Spacer(modifier = Modifier.height(10.dp))
        if (weightLogs.isEmpty()) {
            Text(
                text = stringResource(R.string.history_no_weigh_ins_hint),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                modifier = Modifier.testTag("weigh_in_logs_empty")
            )
        } else {
            Column(modifier = Modifier.fillMaxWidth().testTag("weigh_in_logs_section")) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 32.dp)
                        .testTag("weigh_in_logs_header"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.history_weigh_in_logs_header, weightLogs.size),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        modifier = Modifier.weight(1f)
                    )
                    // Only the expanded state has an action. The row reserves the same 48dp
                    // height in both states, so swapping the action in cannot push the panel
                    // down; the collapsed card already provides its own View all button.
                    if (weighInsExpanded) {
                        Text(
                            text = stringResource(R.string.history_hide_all),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { weighInsExpanded = false }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("collapse_weigh_in_logs")
                        )
                    }
                }
                // The header-to-panel gap is explicit so it cannot change when the panel swaps
                // between the compact summary and the expanded log. The collapsed reference is
                // the only spacing used here.
                Spacer(modifier = Modifier.height(8.dp))
                WeighInLogsPanel(
                    expanded = weighInsExpanded,
                    logs = sortedLogs,
                    weightUnit = weightUnit,
                    dateFormat = dateFormat,
                    onShowAll = { weighInsExpanded = true },
                    onDelete = { weighInToDelete = it }
                )
            }
        }
    }

    if (showLogDialog) {
        WeighInLogDialog(
            weightInput = newWeightInput,
            onWeightChange = { input ->
                newWeightInput = input
                weightInputError = null
            },
            noteInput = weightNoteInput,
            onNoteChange = { weightNoteInput = it },
            weightError = weightInputError,
            onSaveClick = {
                val parsed = WeightConversion.parseToKg(newWeightInput, weightUnit)
                // 30-003: finite, sane body-weight range only. A typo such as "8200" or
                // "1e999" (Infinity) must never overwrite the profile weight; keep the
                // dialog open with an error instead of saving or silently closing.
                if (parsed != null && parsed.isFinite() && parsed <= 500.0) {
                    viewModel.addWeightLog(parsed, weightNoteInput)
                    showLogDialog = false
                } else {
                    weightInputError = invalidWeightMessage
                }
            },
            onDismiss = { showLogDialog = false }
        )
    }

    // 30-004: deleting a weigh-in asks first, like the set deletions on the Progress tab.
    weighInToDelete?.let { logToDelete ->
        DeleteWeighInDialog(
            message = dateFormat.format(Date(logToDelete.timestamp)) + " • " +
                WeightConversion.format(logToDelete.weightKg, weightUnit),
            onConfirm = {
                weighInToDelete = null
                viewModel.deleteWeightLog(logToDelete)
            },
            onDismiss = { weighInToDelete = null }
        )
    }
}

@Composable
internal fun weightFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DarkSurfaceVariant,
    unfocusedContainerColor = DarkSurfaceVariant,
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = DarkBorder,
    focusedTextColor = TextWhite,
    unfocusedTextColor = TextWhite
)
