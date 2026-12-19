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
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.FireRed

@Composable
fun MediaImportFailedDialog(onDismiss: () -> Unit) {
    IronPulseDialog(
        title = stringResource(R.string.routine_media_import_failed_title),
        titleTestTag = "routine_media_import_failed_title",
        description = stringResource(R.string.routine_media_import_failed_message),
        icon = Icons.Default.ErrorOutline,
        iconTint = FireRed,
        onDismiss = onDismiss,
        rightButton = IronDialogButton(
            text = stringResource(R.string.routine_ok_button),
            role = IronDialogButtonRole.ACCENT,
            testTag = "routine_media_import_failed_dismiss",
            onClick = onDismiss
        )
    )
}
