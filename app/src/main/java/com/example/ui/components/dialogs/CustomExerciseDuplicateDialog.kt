/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.ElectricCyan

@Composable
fun CustomExerciseDuplicateDialog(
    existingName: String,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.routine_custom_duplicate_content_desc),
        description = stringResource(R.string.routine_custom_duplicate_message, existingName) +
            "\n" + stringResource(R.string.routine_custom_duplicate_hint),
        icon = Icons.Default.ContentCopy,
        iconTint = ElectricCyan,
        onDismiss = onDismiss,
        rightButton = IronDialogButton(
            text = stringResource(R.string.plan_action_close),
            role = IronDialogButtonRole.ACCENT,
            onClick = onDismiss
        )
    )
}
