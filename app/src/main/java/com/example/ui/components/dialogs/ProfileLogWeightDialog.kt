/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.screens.profileFieldColors
import com.example.ui.theme.TextMuted

@Composable
fun ProfileLogWeightDialog(
    weightInput: String,
    onWeightChange: (String) -> Unit,
    noteInput: String,
    onNoteChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.profile_log_weight_title),
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.profile_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.profile_save_weigh_in),
            role = IronDialogButtonRole.CONFIRM,
            onClick = onSaveClick
        ),
        content = {
            Column {
                Text(
                    stringResource(R.string.profile_enter_weigh_in),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = onWeightChange,
                    placeholder = {
                        Text(stringResource(R.string.profile_weight_example), color = TextMuted)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = profileFieldColors(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = onNoteChange,
                    placeholder = {
                        Text(stringResource(R.string.profile_weight_note_example), color = TextMuted)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = profileFieldColors(),
                    singleLine = true
                )
            }
        }
    )
}
