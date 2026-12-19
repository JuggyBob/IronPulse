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
fun RemoveMediaConfirmationDialog(
    titleText: String,
    confirmTestTag: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronConfirmDialog(
        title = titleText,
        description = stringResource(R.string.settings_cannot_be_undone),
        confirmText = titleText,
        confirmRole = IronDialogButtonRole.DESTRUCTIVE,
        confirmTestTag = confirmTestTag,
        onConfirm = onConfirm,
        cancelText = stringResource(R.string.routine_cancel_button),
        onCancel = onDismiss,
        icon = Icons.Default.Warning,
        iconTint = FireRed
    )
}
