/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.localization.localized
import com.example.data.model.Exercise
import com.example.ui.theme.AiBlue
import com.example.ui.theme.FireRed

@Composable
fun DeleteCustomExerciseDialog(
    exercise: Exercise,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAiExercise = exercise.isAiGenerated
    val displayName = exercise.localized().name
    IronPulseDialog(
        title = stringResource(
            if (isAiExercise) R.string.routine_delete_ai_title
            else R.string.routine_delete_own_title
        ),
        description = stringResource(R.string.routine_delete_message, displayName),
        icon = Icons.Default.Warning,
        iconTint = FireRed,
        onDismiss = onDismiss,
        modifier = Modifier.testTag(
            if (isAiExercise) "delete_ai_generated_exercise_dialog"
            else "delete_user_exercise_dialog"
        ),
        leftButton = IronDialogButton(
            text = stringResource(R.string.routine_cancel_button),
            role = IronDialogButtonRole.NEUTRAL,
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.routine_delete_button),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "confirm_delete_custom_exercise_button",
            onClick = onConfirm
        ),
        content = if (isAiExercise) {
            {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AiBlue.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .border(1.dp, AiBlue.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AiBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.routine_delete_ai_note),
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = AiBlue
                    )
                }
            }
        } else {
            null
        }
    )
}
