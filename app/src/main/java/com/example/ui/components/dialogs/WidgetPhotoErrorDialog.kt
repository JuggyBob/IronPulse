/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.FireRed

@Composable
fun WidgetPhotoErrorDialog(
    message: String,
    onDismiss: () -> Unit
) {
    IronMessageDialog(
        title = stringResource(R.string.home_photo_not_saved),
        message = message,
        buttonText = stringResource(R.string.home_ok),
        onDismiss = onDismiss,
        modifier = Modifier.testTag("widget_photo_error_dialog"),
        icon = Icons.Default.ErrorOutline,
        iconTint = FireRed
    )
}
