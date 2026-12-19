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
import com.example.ui.theme.FireRed
import com.example.ui.theme.TextMuted

@Composable
fun DeleteSetConfirmationDialog(
    historyLine: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.progress_cd_delete_set),
        icon = Icons.Default.Warning,
        iconTint = FireRed,
        onDismiss = onDismiss,
        modifier = Modifier.testTag("confirm_delete_set_dialog"),
        leftButton = IronDialogButton(
            text = stringResource(R.string.history_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.history_delete),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "confirm_delete_set_button",
            onClick = onConfirm
        ),
        content = {
            Column {
                Text(
                    text = historyLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.settings_cannot_be_undone),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = FireRed
                )
            }
        }
    )
}
