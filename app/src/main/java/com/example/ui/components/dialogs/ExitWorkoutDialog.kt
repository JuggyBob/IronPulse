/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.FireRed

@Composable
fun ExitWorkoutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronConfirmDialog(
        title = stringResource(R.string.workout_exit_workout_question),
        description = stringResource(R.string.workout_exit_confirmation),
        confirmText = stringResource(R.string.workout_exit_workout_confirm),
        confirmRole = IronDialogButtonRole.DESTRUCTIVE,
        confirmTestTag = "confirm_exit_workout_button",
        onConfirm = onConfirm,
        cancelText = stringResource(R.string.workout_continue_workout),
        cancelTestTag = "cancel_exit_workout_button",
        onCancel = onDismiss,
        icon = Icons.Default.Warning,
        iconTint = FireRed
    )
}
