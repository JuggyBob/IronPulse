package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.UpdateState
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.OnAccent

/**
 * The update dialog: check, download, install.
 *
 * Every state the check can be in has its own face, so the athlete always knows what is happening
 * and what can be done next. Nothing is downloaded until the athlete asks for it.
 */
@Composable
fun UpdateDialog(
    state: UpdateState,
    installedVersion: String,
    releasesPageUrl: String,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        modifier = Modifier.testTag("update_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NewReleases,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.update_check_for_updates),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (state) {
                    is UpdateState.Idle -> {
                        Text(
                            text = stringResource(R.string.update_idle_description, installedVersion),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        UpdateButton(
                            text = stringResource(R.string.update_check_now),
                            onClick = onCheck,
                            testTag = "update_check_button"
                        )
                    }

                    is UpdateState.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = ElectricCyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.update_checking),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextWhite
                            )
                        }
                    }

                    is UpdateState.UpToDate -> {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MintGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.update_up_to_date, installedVersion),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                                state.release?.let { release ->
                                    Text(
                                        text = stringResource(R.string.update_newest_release, release.name),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }

                    is UpdateState.Available -> {
                        Text(
                            text = stringResource(R.string.update_version_available, state.release.versionText),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = GoldenAmber
                        )
                        Text(
                            text = stringResource(R.string.update_available_detail, installedVersion),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        if (state.asset == null) {
                            Text(
                                text = stringResource(R.string.update_no_asset),
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldenAmber
                            )
                            UpdateButton(
                                text = stringResource(R.string.update_open_release_page),
                                onClick = { onOpenReleasePage(state.release.htmlUrl) },
                                testTag = "update_release_page_button"
                            )
                        } else {
                            UpdateButton(
                                text = stringResource(R.string.update_download_update),
                                onClick = onDownload,
                                testTag = "update_download_button"
                            )
                        }
                    }

                    is UpdateState.Downloading -> {
                        Text(
                            text = stringResource(R.string.update_downloading, state.asset.name),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextWhite
                        )
                        val percent = if (state.totalBytes > 0L) {
                            ((state.bytesRead * 100L) / state.totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        LinearProgressIndicator(
                            progress = { percent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_download_progress"),
                            color = ElectricCyan,
                            trackColor = DarkSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                R.string.update_download_progress,
                                percent,
                                state.totalBytes / 1024 / 1024
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    is UpdateState.ReadyToInstall -> {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MintGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.update_ready_to_install),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                                Text(
                                    text = stringResource(R.string.update_confirm_install),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                        UpdateButton(
                            text = stringResource(R.string.update_install_update),
                            onClick = onInstall,
                            testTag = "update_install_button"
                        )
                    }

                    is UpdateState.Failed -> {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = FireRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextWhite
                            )
                        }
                        if (state.canRetry) {
                            UpdateButton(
                                text = stringResource(R.string.update_try_again),
                                onClick = onCheck,
                                testTag = "update_retry_button"
                            )
                        }
                        UpdateButton(
                            text = stringResource(R.string.update_open_release_page),
                            onClick = { onOpenReleasePage(releasesPageUrl) },
                            testTag = "update_release_page_button",
                            outlined = true
                        )
                    }

                    is UpdateState.Cancelled -> {
                        Text(
                            text = stringResource(R.string.update_cancelled),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        UpdateButton(
                            text = stringResource(R.string.update_check_again),
                            onClick = onCheck,
                            testTag = "update_check_button"
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("update_close_button")) {
                Text(stringResource(R.string.update_close), color = ElectricCyan)
            }
        }
    )
}

/**
 * The main action of the update dialog.
 */
@Composable
private fun UpdateButton(
    text: String,
    onClick: () -> Unit,
    testTag: String,
    outlined: Boolean = false
) {
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.Default.OpenInNew,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = ElectricCyan
            )
        }
    } else {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = null,
                tint = OnAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = OnAccent
            )
        }
    }
}
