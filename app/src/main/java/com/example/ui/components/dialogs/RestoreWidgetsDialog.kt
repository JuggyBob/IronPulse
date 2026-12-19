/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.FireRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun RestoreWidgetsDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.settings_restore_widgets_dialog_title),
        icon = Icons.Default.Warning,
        iconTint = FireRed,
        onDismiss = onDismiss,
        modifier = Modifier.testTag("restore_widgets_dialog"),
        leftButton = IronDialogButton(
            text = stringResource(R.string.settings_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "cancel_restore_widgets",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.settings_restore_defaults),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "confirm_restore_widgets",
            onClick = onConfirm
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_restore_widgets_dialog_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.settings_restore_widgets_dialog_items),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    lineHeight = 18.sp
                )
                Text(
                    text = stringResource(R.string.settings_restore_widgets_dialog_untouched),
                    style = MaterialTheme.typography.bodySmall,
                    color = MintGreen
                )
                Text(
                    text = stringResource(R.string.settings_cannot_be_undone),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = FireRed
                )
            }
        }
    )
}
