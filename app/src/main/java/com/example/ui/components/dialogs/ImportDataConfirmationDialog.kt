/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import com.example.ui.components.ExpressiveProgressBar
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyListState
import com.example.ui.theme.ThemeRuntime
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.backup.BackupOperation
import com.example.data.backup.BackupPreview
import com.example.data.backup.DataTransferState
import com.example.data.backup.UserDataBackupManager
import com.example.data.ai.AiEndpointValidator
import com.example.data.ai.AiModelDescriptor
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiToolMode
import com.example.data.locale.AppLanguage
import com.example.data.model.EffortDisplay
import com.example.data.model.UserProfile
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.components.AccentColorPickerDialog
import com.example.ui.components.OperationStatusCard
import com.example.ui.components.AthleteProfileCard
import com.example.ui.components.CloudBackupPanel
import com.example.ui.components.HomeWidget
import com.example.ui.components.HomeWidgetManagerSheet
import com.example.ui.components.SupportProjectCard
import com.example.ui.components.ProgressionLineChart
import com.example.ui.components.AboutDialog
import com.example.ui.components.UpdateDialog
import com.example.util.ApkInstaller
import com.example.ui.theme.AccentColors
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AppFont
import com.example.ui.theme.rememberFontFamily
import com.example.ui.theme.AppPalettes
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.OnAccent
import com.example.ui.theme.OnDanger
import com.example.util.LauncherIconOption
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.example.ui.components.dialogs.IronPulseDialog
import com.example.ui.components.dialogs.IronDialogButton
import com.example.ui.components.dialogs.IronDialogButtonRole

/**
 * The destructive confirmation for import.
 *
 * It spells out the replacement semantics before the athlete can proceed: this is not a merge, the
 * destination's local credentials and profile picture are kept, and the excluded exercise media
 * will not come back with the backup.
 */
@Composable
fun ImportDataConfirmationDialog(
    preview: BackupPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
        IronPulseDialog(
        title = stringResource(R.string.settings_import_dialog_title),
        icon = Icons.Default.Warning,
        iconTint = FireRed,
        onDismiss = onDismiss,
        modifier = Modifier.testTag("import_confirmation_dialog"),
        leftButton = IronDialogButton(
            text = stringResource(R.string.settings_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            testTag = "cancel_import_data",
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.settings_replace_my_data),
            role = IronDialogButtonRole.DESTRUCTIVE,
            testTag = "confirm_import_data",
            onClick = onConfirm
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_import_dialog_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextWhite
                )
                val workoutCount = preview.sectionCounts["workouts"] ?: 0
                val routineCount = preview.sectionCounts["routines"] ?: 0
                val exerciseCount = preview.sectionCounts["exercises"] ?: 0
                val aiCount = preview.sectionCounts["ai"] ?: 0
                val progressCount = preview.sectionCounts["progress"] ?: 0
                Text(
                    text = stringResource(
                        R.string.settings_import_backup_details,
                        preview.fileName ?: stringResource(R.string.settings_selected_file),
                        formatBackupDate(context, preview.exportedAtEpochMillis),
                        preview.appVersionName,
                        preview.appVersionCode,
                        formatBackupBytes(context, preview.archiveSizeBytes)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    lineHeight = 17.sp
                )
                Text(
                    text = stringResource(
                        R.string.settings_import_contents,
                        pluralStringResource(
                            R.plurals.settings_import_workout_records, workoutCount, workoutCount
                        ),
                        pluralStringResource(
                            R.plurals.settings_import_routine_records, routineCount, routineCount
                        ),
                        pluralStringResource(
                            R.plurals.settings_import_exercise_records, exerciseCount, exerciseCount
                        ),
                        pluralStringResource(
                            R.plurals.settings_import_ai_records, aiCount, aiCount
                        ),
                        pluralStringResource(
                            R.plurals.settings_import_progress_records, progressCount, progressCount
                        )
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MintGreen,
                    lineHeight = 17.sp
                )
                Text(
                    text = stringResource(R.string.settings_import_kept_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    lineHeight = 17.sp
                )
                Text(
                    text = stringResource(R.string.settings_cannot_be_undone),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = FireRed
                )
            }
        },
    )
}

private fun formatBackupBytes(context: Context, bytes: Long): String {
    if (bytes < 1024L) return context.getString(R.string.settings_backup_size_bytes, bytes)
    val kb = bytes / 1024.0
    if (kb < 1024.0) {
        return String.format(Locale.US, context.getString(R.string.settings_backup_size_kb), kb)
    }
    return String.format(Locale.US, context.getString(R.string.settings_backup_size_mb), kb / 1024.0)
}

private fun formatBackupDate(context: Context, epochMillis: Long): String =
    SimpleDateFormat(
        context.getString(R.string.settings_backup_date_pattern),
        Locale.getDefault()
    ).format(Date(epochMillis))

