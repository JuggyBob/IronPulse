/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.RoutineDay
import com.example.data.model.RoutineParser
import com.example.data.model.Weekday
import com.example.ui.components.localizedDayLabel
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintGreen
import com.example.ui.theme.OnAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun SelectRoutineDayDialog(
    routineName: String,
    days: List<RoutineDay>,
    onSelectDay: (RoutineDay) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    IronPulseDialog(
        title = stringResource(R.string.routine_select_training_day_title),
        subtitle = routineName,
        icon = Icons.Default.FitnessCenter,
        iconTint = ElectricCyan,
        onDismiss = onDismiss,
        modifier = Modifier.testTag("select_routine_day_dialog"),
        leftButton = IronDialogButton(
            text = stringResource(R.string.routine_cancel_button),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "dismiss_select_day_button",
            onClick = onDismiss
        ),
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = pluralStringResource(
                        R.plurals.routine_select_training_day_message, days.size, days.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(14.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(days, key = { it.weekday }) { day ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectDay(day) }
                                .testTag("select_day_item_" + day.weekday),
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DarkBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .background(DarkBg, CircleShape)
                                                .border(1.dp, ElectricCyan, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = Weekday.initial(context, day.weekday),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ElectricCyan
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = localizedDayLabel(context, day),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = TextWhite
                                            )
                                            Text(
                                                text = pluralStringResource(
                                                    R.plurals.routine_prescribed_exercises,
                                                    day.exercises.size, day.exercises.size
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MintGreen
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onSelectDay(day) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = OnAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.routine_start_button),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = OnAccent
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = day.exercises.joinToString("  \u2022  ") { item ->
                                        val preset = RoutineParser.shortPrescription(item.prescription, item.equipment)
                                            .ifBlank { item.targetSets.toString() + "x" + item.targetReps }
                                        item.exerciseName + " (" + preset + ")"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                    color = TextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}
