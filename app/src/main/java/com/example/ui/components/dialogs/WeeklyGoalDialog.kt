/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.WeeklyGoalStepper
import com.example.ui.theme.TextMuted

@Composable
fun WeeklyGoalDialog(
    goal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var draft by remember(goal) { mutableStateOf(goal.coerceIn(1, 7)) }
    IronPulseDialog(
        title = stringResource(R.string.home_goal_dialog_title),
        onDismiss = onDismiss,
        modifier = Modifier.testTag("weekly_goal_dialog"),
        leftButton = IronDialogButton(
            text = stringResource(R.string.home_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "weekly_goal_cancel",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.home_save),
            role = IronDialogButtonRole.CONFIRM,
            testTag = "weekly_goal_save",
            onClick = { onSave(draft) }
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.home_goal_dialog_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                WeeklyGoalStepper(goal = draft, onGoalChange = { draft = it })
                Text(
                    text = stringResource(R.string.home_goal_target_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    )
}
