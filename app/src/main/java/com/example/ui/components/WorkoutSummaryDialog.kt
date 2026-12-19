/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * New standalone code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.OnAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.components.dialogs.IronPulseDialog
import com.example.ui.components.dialogs.IronDialogButton
import com.example.ui.components.dialogs.IronDialogButtonRole

/**
 * The post-workout comparison popup.
 *
 * It is intentionally read-only after success: the persisted markdown is passed in exactly as it
 * was stored, and no AI request is made by opening it.
 */
@Composable
fun WorkoutSummaryDialog(
    workoutTitle: String,
    workoutDate: String,
    markdown: String?,
    loading: Boolean,
    error: String?,
    onRetry: (() -> Unit)?,
    onDismiss: () -> Unit
) {
        IronPulseDialog(
        title = stringResource(R.string.summary_title),
        subtitle = stringResource(R.string.summary_title_subtitle, workoutTitle, workoutDate),
        icon = Icons.Default.AutoAwesome,
        iconTint = ElectricCyan,
        onDismiss = onDismiss,
        closeContentDescription = stringResource(R.string.summary_close_a11y),
        closeTestTag = "close_workout_summary",
        modifier = Modifier.testTag("workout_summary_dialog"),
        leftButton = if (error != null) IronDialogButton(
            text = stringResource(R.string.summary_close),
            role = IronDialogButtonRole.NEUTRAL,
            onClick = onDismiss
        ) else null,
        rightButton = if (error != null && onRetry != null) IronDialogButton(
            text = stringResource(R.string.summary_try_again),
            role = IronDialogButtonRole.CONFIRM,
            testTag = "retry_workout_summary",
            onClick = onRetry
        ) else IronDialogButton(
            text = stringResource(R.string.summary_close),
            role = IronDialogButtonRole.ACCENT,
            testTag = "dismiss_workout_summary",
            onClick = onDismiss
        ),
        content = {
            when {
                loading -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = ElectricCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.size(12.dp))
                    Text(
                        stringResource(R.string.summary_comparing),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                error != null -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = FireRed)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            stringResource(R.string.summary_generation_failed),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = FireRed
                        )
                    }
                    Text(error, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Text(
                        stringResource(R.string.summary_saved_without_ai),
                        style = MaterialTheme.typography.labelSmall,
                        color = MintGreen
                    )
                }

                markdown != null -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    MarkdownView(
                        markdown = markdown,
                        modifier = Modifier.fillMaxWidth(),
                        baseTextColor = TextWhite
                    )
                }

                else -> Text(
                    stringResource(R.string.summary_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        },
    )
}
