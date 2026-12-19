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
fun ExitRoutineWorkoutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronConfirmDialog(
        title = stringResource(R.string.routine_workout_exit_dialog_title),
        description = stringResource(R.string.routine_workout_exit_dialog_message),
        confirmText = stringResource(R.string.routine_workout_exit_action),
        confirmRole = IronDialogButtonRole.DESTRUCTIVE,
        confirmTestTag = "confirm_exit_routine_button",
        onConfirm = onConfirm,
        cancelText = stringResource(R.string.routine_workout_continue_button),
        cancelTestTag = "cancel_exit_routine_button",
        onCancel = onDismiss,
        icon = Icons.Default.Warning,
        iconTint = FireRed
    )
}
