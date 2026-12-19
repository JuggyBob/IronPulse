/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun FinishWorkoutDialog(
    completedCount: Int,
    totalCount: Int,
    notes: String,
    onNotesChange: (String) -> Unit,
    isFinishing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.workout_complete_workout),
        icon = Icons.Default.CheckCircle,
        iconTint = MintGreen,
        // Kept open while the save runs (28-001): no close icon, back or scrim dismissal.
        onDismiss = if (isFinishing) null else onDismiss,
        showCloseButton = !isFinishing,
        leftButton = IronDialogButton(
            text = stringResource(R.string.workout_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            enabled = !isFinishing,
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.workout_save_to_history),
            role = IronDialogButtonRole.CONFIRM,
            testTag = "save_workout_to_history_button",
            enabled = completedCount > 0 && !isFinishing,
            onClick = onConfirm
        ),
        content = {
            Column {
                Text(
                    text = stringResource(R.string.workout_finish_confirmation, completedCount, totalCount),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (completedCount == 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.workout_no_sets_ticked),
                        color = FireRed,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    enabled = !isFinishing,
                    placeholder = {
                        Text(stringResource(R.string.workout_finish_notes_hint), color = TextMuted)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workout_finish_notes_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurfaceVariant,
                        unfocusedContainerColor = DarkSurfaceVariant,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    )
                )
            }
        }
    )
}
