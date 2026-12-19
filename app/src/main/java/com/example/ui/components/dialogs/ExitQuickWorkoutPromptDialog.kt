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
fun ExitQuickWorkoutPromptDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronConfirmDialog(
        title = stringResource(R.string.ai_workout_in_progress_title),
        description = stringResource(R.string.ai_exit_workout_dialog_body),
        confirmText = stringResource(R.string.ai_exit_start_routine),
        confirmRole = IronDialogButtonRole.DESTRUCTIVE,
        onConfirm = onConfirm,
        cancelText = stringResource(R.string.ai_keep_current_workout),
        onCancel = onDismiss,
        icon = Icons.Default.Warning,
        iconTint = FireRed
    )
}
