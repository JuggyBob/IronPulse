/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.FireRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun FinishRoutineWorkoutDialog(
    completedSetsCount: Int,
    totalSetsCount: Int,
    timerFormatted: String,
    notes: String,
    onNotesChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.routine_workout_complete_dialog_title),
        icon = Icons.Default.CheckCircle,
        iconTint = MintGreen,
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.routine_cancel_button),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "cancel_finish_routine_button",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.routine_workout_save_complete_button),
            role = IronDialogButtonRole.CONFIRM,
            testTag = "confirm_finish_routine_button",
            enabled = completedSetsCount > 0,
            onClick = onConfirm
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(
                        R.string.routine_workout_finish_message,
                        completedSetsCount, totalSetsCount, timerFormatted
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                if (completedSetsCount == 0) {
                    Text(
                        text = stringResource(R.string.routine_workout_no_sets_ticked),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = FireRed
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.routine_workout_notes_label)) },
                    placeholder = { Text(stringResource(R.string.routine_workout_notes_placeholder)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = MintGreen,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkBg,
                        unfocusedContainerColor = DarkBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_finish_notes_input")
                )
            }
        }
    )
}
