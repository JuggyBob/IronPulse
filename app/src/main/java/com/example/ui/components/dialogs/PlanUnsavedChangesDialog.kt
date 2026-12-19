/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R

@Composable
fun PlanUnsavedChangesDialog(
    canSave: Boolean,
    saving: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.plan_routine_unsaved_title),
        description = stringResource(R.string.plan_routine_unsaved_message),
        onDismiss = onDismiss,
        closeContentDescription = stringResource(R.string.plan_routine_keep_editing),
        closeTestTag = "plan_routine_keep_editing",
        modifier = Modifier.testTag("plan_routine_unsaved_dialog"),
        leftButton = IronDialogButton(
            text = stringResource(R.string.plan_routine_save_changes),
            role = IronDialogButtonRole.CONFIRM,
            testTag = "plan_routine_save_unsaved",
            enabled = canSave,
            onClick = onSave
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.plan_routine_discard_changes),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "plan_routine_discard_unsaved",
            enabled = !saving,
            onClick = onDiscard
        )
    )
}
