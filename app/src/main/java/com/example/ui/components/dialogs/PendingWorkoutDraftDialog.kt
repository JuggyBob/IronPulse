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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * The unfinished-workout question shown on launch. Deliberately NOT dismissible: no close
 * icon, no scrim/back dismissal (onDismiss stays null in the shell) — it is answered with
 * Continue or Discard, and nothing else closes it.
 */
@Composable
fun PendingWorkoutDraftDialog(
    detailText: String,
    onContinue: () -> Unit,
    onDiscard: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.main_unfinished_workout_title),
        onDismiss = null,
        showCloseButton = false,
        leftButton = IronDialogButton(
            text = stringResource(R.string.main_discard),
            role = IronDialogButtonRole.DESTRUCTIVE,
            onClick = onDiscard
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.main_continue),
            role = IronDialogButtonRole.CONFIRM,
            onClick = onContinue
        ),
        content = {
            Column {
                Text(
                    text = stringResource(R.string.main_unfinished_workout_body),
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = detailText,
                    color = TextMuted
                )
            }
        }
    )
}
