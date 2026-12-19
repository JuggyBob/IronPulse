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
fun DeleteWorkoutSessionDialog(
    sessionTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronConfirmDialog(
        title = stringResource(R.string.history_delete_workout_session),
        description = stringResource(R.string.history_delete_confirm, sessionTitle),
        confirmText = stringResource(R.string.history_delete),
        confirmRole = IronDialogButtonRole.DESTRUCTIVE,
        onConfirm = onConfirm,
        cancelText = stringResource(R.string.history_cancel),
        onCancel = onDismiss,
        icon = Icons.Default.Warning,
        iconTint = FireRed
    )
}
