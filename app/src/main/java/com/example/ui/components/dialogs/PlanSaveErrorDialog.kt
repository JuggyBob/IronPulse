/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.FireRed

@Composable
fun PlanSaveErrorDialog(onDismiss: () -> Unit) {
    IronPulseDialog(
        title = stringResource(R.string.plan_routine_save_failed_title),
        description = stringResource(R.string.plan_routine_save_failed),
        icon = Icons.Default.ErrorOutline,
        iconTint = FireRed,
        onDismiss = onDismiss,
        modifier = Modifier.testTag("plan_routine_save_error_dialog"),
        rightButton = IronDialogButton(
            text = stringResource(R.string.plan_action_close),
            role = IronDialogButtonRole.ACCENT,
            testTag = "plan_routine_save_error_ok",
            onClick = onDismiss
        )
    )
}
