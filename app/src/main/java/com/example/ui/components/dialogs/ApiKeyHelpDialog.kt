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
import androidx.compose.material.icons.filled.HelpOutline

@Composable
fun ApiKeyHelpDialog(
    help: AiKeyHelp,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    IronPulseDialog(
        title = stringResource(R.string.settings_api_key_help_title),
        icon = Icons.Default.HelpOutline,
        iconTint = MintGreen,
        onDismiss = onDismiss,
        rightButton = IronDialogButton(
            text = stringResource(R.string.settings_got_it),
            role = IronDialogButtonRole.ACCENT,
            testTag = "close_api_key_help_button",
            onClick = onDismiss
        ),
        content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = help.intro,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    // Step 1 - the link opens in the default browser, never inside the app
                    ApiKeyHelpStep(number = 1, text = help.firstStep)
                    if (help.consoleUrl != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ElectricCyan.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .clickable { onOpenUrl(help.consoleUrl) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("ai_provider_key_link"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = help.consoleName ?: help.consoleUrl,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline
                                ),
                                color = ElectricCyan
                            )
                            Text(
                                text = stringResource(R.string.settings_opens_in_browser),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    help.steps.forEachIndexed { index, step ->
                        ApiKeyHelpStep(number = index + 2, text = step)
                    }

                    if (help.warningTitle != null && help.warningBody != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(GoldenAmber.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .border(1.dp, GoldenAmber.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                                .testTag("api_key_verified_phone_warning"),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = stringResource(R.string.settings_important_content_description),
                                tint = GoldenAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = help.warningTitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = GoldenAmber
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = help.warningBody,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextWhite,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = help.storageNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MintGreen
                    )
                }
            },
        )
}

/**
 * Provider-specific key instructions.
 *
 * The app has one AI layer, but the places that issue keys are genuinely different, so the help
 * dialog follows the active provider instead of pretending every service works like Google.
 */
data class AiKeyHelp(
    val intro: String,
    val firstStep: String,
    val consoleName: String? = null,
    val consoleUrl: String? = null,
    val steps: List<String> = emptyList(),
    val warningTitle: String? = null,
    val warningBody: String? = null,
    val storageNote: String = ""
)


@Composable
internal fun aiKeyHelp(provider: AiProviderId): AiKeyHelp = when (provider) {
    AiProviderId.GOOGLE -> AiKeyHelp(
        intro = stringResource(R.string.settings_key_help_google_intro),
        firstStep = stringResource(R.string.settings_key_help_google_first_step),
        consoleName = stringResource(R.string.settings_key_help_google_console),
        consoleUrl = "https://aistudio.google.com/apikey",
        steps = listOf(
            stringResource(R.string.settings_key_help_google_step1),
            stringResource(R.string.settings_key_help_google_step2),
            stringResource(R.string.settings_key_help_google_step3),
            stringResource(R.string.settings_key_help_google_step4)
        ),
        warningTitle = stringResource(R.string.settings_key_help_google_warning_title),
        warningBody = stringResource(R.string.settings_key_help_google_warning_body),
        storageNote = stringResource(R.string.settings_key_storage_default)
    )

    AiProviderId.OPENAI -> AiKeyHelp(
        intro = stringResource(R.string.settings_key_help_openai_intro),
        firstStep = stringResource(R.string.settings_key_help_openai_first_step),
        consoleName = stringResource(R.string.settings_key_help_openai_console),
        consoleUrl = "https://platform.openai.com/api-keys",
        steps = listOf(
            stringResource(R.string.settings_key_help_openai_step1),
            stringResource(R.string.settings_key_help_openai_step2),
            stringResource(R.string.settings_key_help_openai_step3),
            stringResource(R.string.settings_key_help_openai_step4)
        ),
        storageNote = stringResource(R.string.settings_key_help_openai_storage)
    )

    AiProviderId.ANTHROPIC -> AiKeyHelp(
        intro = stringResource(R.string.settings_key_help_anthropic_intro),
        firstStep = stringResource(R.string.settings_key_help_anthropic_first_step),
        consoleName = stringResource(R.string.settings_key_help_anthropic_console),
        consoleUrl = "https://console.anthropic.com/settings/keys",
        steps = listOf(
            stringResource(R.string.settings_key_help_anthropic_step1),
            stringResource(R.string.settings_key_help_anthropic_step2),
            stringResource(R.string.settings_key_help_anthropic_step3),
            stringResource(R.string.settings_key_help_anthropic_step4)
        ),
        storageNote = stringResource(R.string.settings_key_help_anthropic_storage)
    )

    AiProviderId.OPENROUTER -> AiKeyHelp(
        intro = stringResource(R.string.settings_key_help_openrouter_intro),
        firstStep = stringResource(R.string.settings_key_help_openrouter_first_step),
        consoleName = stringResource(R.string.settings_key_help_openrouter_console),
        consoleUrl = "https://openrouter.ai/keys",
        steps = listOf(
            stringResource(R.string.settings_key_help_openrouter_step1),
            stringResource(R.string.settings_key_help_openrouter_step2),
            stringResource(R.string.settings_key_help_openrouter_step3),
            stringResource(R.string.settings_key_help_openrouter_step4)
        ),
        storageNote = stringResource(R.string.settings_key_help_openrouter_storage)
    )

    AiProviderId.XAI -> AiKeyHelp(
        intro = stringResource(R.string.settings_key_help_xai_intro),
        firstStep = stringResource(R.string.settings_key_help_xai_first_step),
        consoleName = stringResource(R.string.settings_key_help_xai_console),
        consoleUrl = "https://console.x.ai/",
        steps = listOf(
            stringResource(R.string.settings_key_help_xai_step1),
            stringResource(R.string.settings_key_help_xai_step2),
            stringResource(R.string.settings_key_help_xai_step3),
            stringResource(R.string.settings_key_help_xai_step4)
        ),
        storageNote = stringResource(R.string.settings_key_help_xai_storage)
    )

    AiProviderId.CUSTOM_OPENAI -> AiKeyHelp(
        intro = stringResource(R.string.settings_key_help_custom_intro),
        firstStep = stringResource(R.string.settings_key_help_custom_first_step),
        steps = listOf(
            stringResource(R.string.settings_key_help_custom_step1),
            stringResource(R.string.settings_key_help_custom_step2),
            stringResource(R.string.settings_key_help_custom_step3),
            stringResource(R.string.settings_key_help_custom_step4)
        ),
        storageNote = stringResource(R.string.settings_key_help_custom_storage)
    )
}

@Composable
private fun ApiKeyHelpStep(number: Int, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(ElectricCyan.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$number",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ElectricCyan
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextWhite,
            lineHeight = 17.sp
        )
    }
}

