/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.FireRed
import com.example.ui.theme.TextWhite
import androidx.compose.foundation.layout.Box

@Composable
fun LibraryEditWarningDialog(
    exerciseName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.routine_library_edit_title),
        icon = Icons.Default.Warning,
        iconTint = FireRed,
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.routine_library_edit_dismiss),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "cancel_library_edit_button",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.routine_library_edit_confirm),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "confirm_library_edit_button",
            onClick = onConfirm
        ),
        content = {
            Column {
                Text(
                    text = stringResource(R.string.routine_library_edit_message, exerciseName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(10.dp))
                LibraryEditBulletRow(stringResource(R.string.routine_library_edit_bullet_overwrite))
                LibraryEditBulletRow(stringResource(R.string.routine_library_edit_bullet_logging))
                LibraryEditBulletRow(stringResource(R.string.routine_library_edit_bullet_history))
                LibraryEditBulletRow(stringResource(R.string.routine_library_edit_bullet_revert))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.routine_library_edit_warning),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = FireRed
                )
            }
        }
    )
}

@Composable
private fun LibraryEditBulletRow(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(FireRed)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextWhite.copy(alpha = 0.9f),
            modifier = Modifier.weight(1f)
        )
    }
}
