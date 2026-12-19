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
fun DiscardChangesConfirmationDialog(
    confirmTestTag: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronConfirmDialog(
        title = stringResource(R.string.plan_routine_unsaved_title),
        description = stringResource(R.string.settings_cannot_be_undone),
        confirmText = stringResource(R.string.plan_routine_discard_changes),
        confirmRole = IronDialogButtonRole.DESTRUCTIVE,
        confirmTestTag = confirmTestTag,
        onConfirm = onConfirm,
        cancelText = stringResource(R.string.routine_cancel_button),
        onCancel = onDismiss,
        icon = Icons.Default.Warning,
        iconTint = FireRed
    )
}
