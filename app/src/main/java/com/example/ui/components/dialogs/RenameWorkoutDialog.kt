/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun RenameWorkoutDialog(
    initialValue: String,
    stateKey: Long,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var renameValue by rememberSaveable(stateKey) { mutableStateOf(initialValue) }
    IronPulseDialog(
        title = stringResource(R.string.workout_name_this_workout),
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.workout_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "cancel_rename_workout_button",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.workout_save),
            role = IronDialogButtonRole.CONFIRM,
            testTag = "confirm_rename_workout_button",
            onClick = { onConfirm(renameValue) }
        ),
        content = {
            OutlinedTextField(
                value = renameValue,
                onValueChange = { renameValue = it.take(60) },
                singleLine = true,
                label = { Text(stringResource(R.string.workout_workout_name), color = TextMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = DarkBorder,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    cursorColor = ElectricCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_workout_field")
            )
        }
    )
}
