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
fun SettingsInstallPermissionDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    IronConfirmDialog(
        title = stringResource(R.string.settings_allow_installation_title),
        description = stringResource(R.string.settings_allow_installation_body),
        confirmText = stringResource(R.string.settings_open_settings),
        confirmRole = IronDialogButtonRole.CONFIRM,
        onConfirm = onOpenSettings,
        cancelText = stringResource(R.string.settings_not_now),
        onCancel = onDismiss
    )
}
