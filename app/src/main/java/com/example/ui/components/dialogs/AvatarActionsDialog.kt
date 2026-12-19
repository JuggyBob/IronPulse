/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R

@Composable
fun AvatarActionsDialog(
    onChangePicture: () -> Unit,
    onRemovePicture: () -> Unit,
    onDismiss: () -> Unit,
    changeTestTag: String? = null,
    removeTestTag: String? = null
) {
    IronPulseDialog(
        title = stringResource(R.string.profile_picture),
        description = stringResource(R.string.profile_avatar_dialog_body),
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.profile_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.profile_change_picture),
            role = IronDialogButtonRole.ACCENT,
            testTag = changeTestTag,
            onClick = onChangePicture
        ),
        bottomButton = IronDialogButton(
            text = stringResource(R.string.profile_remove),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = removeTestTag,
            onClick = onRemovePicture
        )
    )
}
