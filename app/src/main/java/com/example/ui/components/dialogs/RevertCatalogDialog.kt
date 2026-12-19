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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.screens.BulletLine
import com.example.ui.theme.FireRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextWhite

@Composable
fun RevertCatalogDialog(
    keepUserCreated: Boolean,
    keepAiCreated: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.settings_revert_dialog_title),
        icon = Icons.Default.Warning,
        iconTint = FireRed,
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.settings_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "cancel_revert_catalog_button",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.settings_revert),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "confirm_revert_catalog_button",
            onClick = onConfirm
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_revert_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextWhite
                )
                BulletLine(
                    stringResource(R.string.settings_revert_dialog_untouched),
                    MintGreen
                )
                BulletLine(
                    stringResource(
                        if (keepUserCreated) {
                            R.string.settings_custom_exercises_kept
                        } else {
                            R.string.settings_custom_exercises_deleted
                        }
                    ),
                    if (keepUserCreated) MintGreen else FireRed
                )
                BulletLine(
                    stringResource(
                        if (keepAiCreated) {
                            R.string.settings_ai_exercises_kept
                        } else {
                            R.string.settings_ai_exercises_deleted
                        }
                    ),
                    if (keepAiCreated) MintGreen else FireRed
                )
            }
        }
    )
}
