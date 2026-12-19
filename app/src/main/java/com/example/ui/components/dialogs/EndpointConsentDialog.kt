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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun EndpointConsentDialog(
    endpointUrl: String,
    isHttps: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.settings_endpoint_warning_title),
        icon = Icons.Default.Warning,
        iconTint = GoldenAmber,
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.settings_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "cancel_custom_endpoint",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.settings_endpoint_understand),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "confirm_custom_endpoint",
            onClick = onConfirm
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_endpoint_send_data_to),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Text(
                    text = endpointUrl,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan
                )
                Text(
                    text = stringResource(R.string.settings_endpoint_consent_items),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextWhite,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                if (!isHttps) {
                    Text(
                        text = stringResource(R.string.settings_endpoint_http_warning),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldenAmber,
                        lineHeight = 15.sp
                    )
                }
                Text(
                    text = stringResource(R.string.settings_endpoint_trust_warning),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldenAmber
                )
            }
        }
    )
}
