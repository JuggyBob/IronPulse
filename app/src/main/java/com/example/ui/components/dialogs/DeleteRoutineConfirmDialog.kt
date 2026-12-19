/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SavedRoutine
import com.example.ui.theme.FireRed
import com.example.ui.theme.TextMuted

@Composable
fun DeleteRoutineConfirmDialog(
    routine: SavedRoutine,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.ai_delete_routine_title),
        icon = Icons.Default.Warning,
        iconTint = FireRed,
        onDismiss = onDismiss,
        modifier = Modifier.testTag("delete_routine_confirm_dialog"),
        leftButton = IronDialogButton(
            text = stringResource(R.string.ai_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "cancel_delete_routine_button",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.ai_delete),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "confirm_delete_routine_button",
            onClick = onConfirm
        ),
        content = {
            Column {
                Text(
                    text = stringResource(R.string.ai_delete_routine_body, routine.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.ai_delete_routine_irreversible),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = FireRed
                )
            }
        }
    )
}
