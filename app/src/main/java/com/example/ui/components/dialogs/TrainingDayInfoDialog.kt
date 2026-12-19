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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun TrainingDayInfoDialog(onDismiss: () -> Unit) {
    IronPulseDialog(
        title = stringResource(R.string.home_training_days),
        onDismiss = onDismiss,
        rightButton = IronDialogButton(
            text = stringResource(R.string.home_got_it),
            role = IronDialogButtonRole.ACCENT,
            onClick = onDismiss
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.home_training_day_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextWhite
                )
                Text(
                    text = stringResource(R.string.home_training_day_rule_duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Text(
                    text = stringResource(R.string.home_training_day_rule_sets),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Text(
                    text = stringResource(R.string.home_training_day_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    )
}
