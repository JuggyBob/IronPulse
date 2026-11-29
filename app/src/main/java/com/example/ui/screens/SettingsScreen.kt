package com.example.ui.screens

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
import com.example.BuildConfig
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

/** The destinations in the reorganised Settings hub. */
private enum class SettingsPage(val titleRes: Int, val subtitleRes: Int, val depth: Int) {
    HUB(R.string.settings_page_hub_title, R.string.settings_page_hub_subtitle, 0),
    APPEARANCE(R.string.settings_page_appearance_title, R.string.settings_page_appearance_subtitle, 1),
    APP_ICON(R.string.settings_page_app_icon_title, R.string.settings_page_app_icon_subtitle, 2),
    USER_PREFERENCES(R.string.settings_page_user_preferences_title, R.string.settings_page_user_preferences_subtitle, 1),
    AI_TOOLS(R.string.settings_page_ai_tools_title, R.string.settings_page_ai_tools_subtitle, 1),
    AI_DATA_ACCESS(R.string.settings_page_ai_data_access_title, R.string.settings_page_ai_data_access_subtitle, 2),
    API_KEY_SETUP(R.string.settings_page_api_key_setup_title, R.string.settings_page_api_key_setup_subtitle, 2),
    DATA(R.string.settings_page_data_title, R.string.settings_page_data_subtitle, 1),
    EXERCISE_DATABASE(R.string.settings_page_exercise_database_title, R.string.settings_page_exercise_database_subtitle, 2),
    DATA_MANAGEMENT(R.string.settings_page_data_management_title, R.string.settings_page_data_management_subtitle, 2),
    ABOUT(R.string.settings_page_about_title, R.string.settings_page_about_subtitle, 1),
    SUPPORT(R.string.settings_page_support_title, R.string.settings_page_support_subtitle, 1)
}

/**
 * Settings page, opened from the gear icon in the top right corner of the profile tab.
 *
 * Everything that configures the app lives here: weight unit, rest timer alerts, the AI provider,
 * model and credentials, supporting the project and the data management actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenWidgetAppearance: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    // Read once at the top: the autosave interval lives in the Preferences card and the update
    // toggle in the IronPulse card, and both have to see the same settings.
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val dataTransferState by viewModel.dataTransferState.collectAsStateWithLifecycle()
    val cloudBackupState by viewModel.cloudBackupState.collectAsStateWithLifecycle()
    val aiWorkoutDataAccess by viewModel.aiWorkoutDataAccess.collectAsStateWithLifecycle()
    val postWorkoutAiSummaries by viewModel.postWorkoutAiSummaries.collectAsStateWithLifecycle()
    // Reactive provider readiness: the warning below the summaries switch disappears as soon as a
    // key or endpoint is saved and returns if it is removed.
    val hasConfiguredAiKey by viewModel.hasConfiguredAiKey.collectAsStateWithLifecycle()
    val savedCustomAccents by viewModel.savedCustomAccents.collectAsStateWithLifecycle()
    val launcherIcon by viewModel.launcherIcon.collectAsStateWithLifecycle()
    val widgetConfig by viewModel.homeWidgetConfig.collectAsStateWithLifecycle()
    val widgetPhotoPath by viewModel.homeWidgetPhotoPath.collectAsStateWithLifecycle()
    val weeklyGoal by viewModel.homeWidgetWeeklyGoal.collectAsStateWithLifecycle()
    val widgetPhotoError by viewModel.widgetPhotoError.collectAsStateWithLifecycle()
    val activeRoutine by viewModel.activeRoutine.collectAsStateWithLifecycle()
    val activeRoutineDays by viewModel.activeRoutineDays.collectAsStateWithLifecycle()
    val fullscreenEnabled by viewModel.fullscreenEnabled.collectAsStateWithLifecycle()
    var showWidgetManager by remember { mutableStateOf(false) }
    val widgetPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.importWidgetPhoto(uri) }

    var settingsPage by remember { mutableStateOf(SettingsPage.HUB) }
    val hubListState = rememberLazyListState()
    val subListState = rememberLazyListState()
    LaunchedEffect(settingsPage) {
        if (settingsPage != SettingsPage.HUB) subListState.scrollToItem(0)
    }
    val goBack: () -> Unit = {
        settingsPage = when (settingsPage) {
            SettingsPage.APP_ICON -> SettingsPage.APPEARANCE
            SettingsPage.AI_DATA_ACCESS, SettingsPage.API_KEY_SETUP -> SettingsPage.AI_TOOLS
            SettingsPage.EXERCISE_DATABASE, SettingsPage.DATA_MANAGEMENT -> SettingsPage.DATA
            SettingsPage.HUB -> {
                onBack()
                SettingsPage.HUB
            }
            else -> SettingsPage.HUB
        }
    }
    BackHandler(enabled = settingsPage != SettingsPage.HUB) { goBack() }

    var showAiAccessInfoDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showRestoreWidgetsDialog by remember { mutableStateOf(false) }
    var showAccentColorPicker by remember { mutableStateOf(false) }
    var widgetsRestored by remember { mutableStateOf(false) }
    var widgetsRestoreFailed by remember { mutableStateOf(false) }
    var launcherIconNotice by remember { mutableStateOf<LauncherIconOption?>(null) }
    var launcherIconNoticeId by remember { mutableStateOf(0) }

    LaunchedEffect(launcherIconNoticeId) {
        if (launcherIconNotice != null) {
            delay(3_200)
            launcherIconNotice = null
        }
    }

    LaunchedEffect(widgetsRestored, widgetsRestoreFailed) {
        if (widgetsRestored || widgetsRestoreFailed) {
            delay(4_000)
            widgetsRestored = false
            widgetsRestoreFailed = false
        }
    }

    // The update checker and the About sheet.
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    // The downloaded update that is waiting to be installed, if there is one.
    var pendingInstall by remember { mutableStateOf<java.io.File?>(null) }
    // Shown when Android will not let the app install a package yet.
    var installPermissionNeeded by remember { mutableStateOf(false) }

    // AI provider, key, endpoint and model configuration
    val activeAiProvider by viewModel.activeAiProvider.collectAsStateWithLifecycle()
    val aiConfiguration by viewModel.aiConfiguration.collectAsStateWithLifecycle()
    val availableModels by viewModel.availableModels.collectAsStateWithLifecycle()
    val isLoadingModels by viewModel.isLoadingModels.collectAsStateWithLifecycle()
    val modelDiscoveryError by viewModel.modelDiscoveryError.collectAsStateWithLifecycle()
    var customApiKeyInput by remember { mutableStateOf("") }
    var customBaseUrlInput by remember { mutableStateOf("") }
    var showApiKeyConfirmedBadge by remember { mutableStateOf(false) }
    var showApiKeyValue by remember { mutableStateOf(false) }

    var showModelConfigDialog by remember { mutableStateOf(false) }
    var showApiKeyHelpDialog by remember { mutableStateOf(false) }
    var showModelsListDropdown by remember { mutableStateOf(false) }
    var modelInputText by remember { mutableStateOf("") }
    var isValidatingModel by remember { mutableStateOf(false) }
    var modelValidationErrorMessage by remember { mutableStateOf<String?>(null) }
    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionTestMessage by remember { mutableStateOf<String?>(null) }
    var connectionTestSucceeded by remember { mutableStateOf(false) }
    var showEndpointConsentDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Switching provider must never leave another provider's key or endpoint in the fields.
    LaunchedEffect(activeAiProvider) {
        customApiKeyInput = ""
        customBaseUrlInput = ""
        modelInputText = ""
        showApiKeyConfirmedBadge = false
        showApiKeyValue = false
        connectionTestMessage = null
        connectionTestSucceeded = false
    }

    LaunchedEffect(aiConfiguration) {
        customApiKeyInput = aiConfiguration.apiKey
        customBaseUrlInput = aiConfiguration.baseUrl
        if (aiConfiguration.apiKey.isBlank()) {
            showApiKeyConfirmedBadge = false
        }
    }

    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    // Storage Access Framework: the athlete chooses where the archive goes and which file to
    // restore. No broad storage permission is requested.
    val exportDataLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.exportUserData(
                uri = uri,
                suggestedName = UserDataBackupManager.suggestedFileName(System.currentTimeMillis())
            )
        }
    }
    val importDataLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.inspectUserDataImport(uri)
        }
    }
    val cloudFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.selectCloudBackupFolder(uri, enableAuto = false)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshCloudBackupStatus()
    }

    LaunchedEffect(dataTransferState) {
        showImportDialog = dataTransferState is DataTransferState.ReadyToImport
    }

    /**
     * The update state and the About information, read from the view model.
     *
     * They are read here rather than inside the dialogs so the Settings screen can show the
     * current version in its own row.
     */
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val aboutState by viewModel.aboutState.collectAsStateWithLifecycle()

    /**
     * Opens the system installer for a downloaded update.
     *
     * The file is shared through the app's own file provider, so it never has to be readable by
     * anything else on the device.
     */
    val launchInstaller: (java.io.File) -> Unit = { file ->
        try {
            context.startActivity(ApkInstaller.installIntent(context, file))
        } catch (_: Exception) {
            // No installer on the device, or it refused the intent. The dialog says so.
            installPermissionNeeded = false
            showUpdateDialog = true
        }
    }

    /**
     * Asks Android for the permission to install a package, and installs as soon as it is given.
     *
     * The permission is re-checked when the athlete comes back, rather than assumed: they can
     * refuse it, and the app has to notice.
     */
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingInstall
        if (file == null) return@rememberLauncherForActivityResult
        if (ApkInstaller.canRequestPackageInstalls(context)) {
            pendingInstall = null
            launchInstaller(file)
        } else {
            installPermissionNeeded = true
        }
    }

    /**
     * Starts the installation of the downloaded update.
     */
    val startInstall: () -> Unit = {
        val ready = updateState as? com.example.data.model.UpdateState.ReadyToInstall
        val file = ready?.file
        if (file != null) {
            if (ApkInstaller.canRequestPackageInstalls(context)) {
                launchInstaller(file)
            } else {
                // Android 8 and later need the permission before an app may install a package.
                pendingInstall = file
                try {
                    permissionLauncher.launch(ApkInstaller.installPermissionIntent(context))
                } catch (_: Exception) {
                    pendingInstall = null
                    installPermissionNeeded = true
                }
            }
        }
    }

    /**
     * Opens [url] with an explicit ACTION_VIEW intent so the link always goes to the device's
     * default browser and never to an in-app browser view.
     */
    val openExternalUrl: (String) -> Unit = { url ->
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addCategory(Intent.CATEGORY_BROWSABLE)
                }
            )
        } catch (_: Exception) {
            try {
                uriHandler.openUri(url)
            } catch (_: Exception) {}
        }
    }


    Box(modifier = modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = settingsPage,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val forward = targetState.depth >= initialState.depth
            (
                slideInHorizontally(animationSpec = tween(220)) { width ->
                    if (forward) width / 6 else -width / 6
                } + fadeIn(tween(180))
                ) togetherWith (
                slideOutHorizontally(animationSpec = tween(220)) { width ->
                    if (forward) -width / 6 else width / 6
                } + fadeOut(tween(160))
                )
        },
        label = "settings_page_transition"
    ) { page ->
    // Appearance rows grow with the accessibility text scale, and so does the bottom dock.
    // A fixed bottom inset leaves the last card (Font/Accent/Liquid Glass/etc.) trapped under
    // the dock at 2.0, so scale only this page's clearance; every other page keeps 120.dp.
    val density = LocalDensity.current
    val settingsBottomPadding = if (page == SettingsPage.APPEARANCE) {
        (120f * density.fontScale.coerceIn(1f, 2.5f)).dp
    } else {
        120.dp
    }
    LazyColumn(
        state = if (page == SettingsPage.HUB) hubListState else subListState,
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = settingsBottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Header with the back button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(ElectricCyan.copy(alpha = 0.12f), CircleShape)
                        .clickable { goBack() }
                        .testTag("settings_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.settings_back),
                        tint = ElectricCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(page.titleRes),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Text(
                        text = stringResource(page.subtitleRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }

        if (page == SettingsPage.HUB) {
            item {
                AthleteProfileCard(viewModel = viewModel)
            }
            item {
                SettingsCategoryHub(
                    onOpen = { settingsPage = it }
                )
            }
        } else if (page == SettingsPage.APPEARANCE) {
            item {
                AppearanceSettingsCard(
                    viewModel = viewModel,
                    appSettings = appSettings,
                    savedCustomAccents = savedCustomAccents,
                    onOpenCustom = { showAccentColorPicker = true }
                )
            }
            item {
                AppIconEntryCard(
                    selected = LauncherIconOption.fromKey(launcherIcon),
                    onOpen = { settingsPage = SettingsPage.APP_ICON }
                )
            }
            item {
                HomeTabWidgetConfigurationCard(
                    onConfigure = { showWidgetManager = true }
                )
            }
        } else if (page == SettingsPage.APP_ICON) {
            item {
                AppIconPickerSection(
                    selectedKey = launcherIcon,
                    onSelect = {
                        viewModel.setLauncherIcon(it.key)
                        launcherIconNotice = it
                        launcherIconNoticeId += 1
                    }
                )
            }
        } else if (page == SettingsPage.USER_PREFERENCES) {
            item {
                UserPreferencesSettingsCard(
                    viewModel = viewModel,
                    appSettings = appSettings
                )
            }
        } else if (page == SettingsPage.AI_TOOLS) {
            item {
                SettingsCategoryHub(
                    onOpen = { settingsPage = it },
                    rows = listOf(
                        SettingsCategory(
                            title = stringResource(R.string.settings_page_ai_data_access_title),
                            subtitle = stringResource(R.string.settings_category_ai_data_access_subtitle),
                            icon = Icons.Default.Key,
                            page = SettingsPage.AI_DATA_ACCESS
                        ),
                        SettingsCategory(
                            title = stringResource(R.string.settings_page_api_key_setup_title),
                            subtitle = stringResource(R.string.settings_category_api_key_setup_subtitle),
                            icon = Icons.Default.Code,
                            page = SettingsPage.API_KEY_SETUP
                        )
                    )
                )
            }
        } else if (page == SettingsPage.DATA) {
            item {
                SettingsCategoryHub(
                    onOpen = { settingsPage = it },
                    rows = listOf(
                        SettingsCategory(
                            title = stringResource(R.string.settings_page_exercise_database_title),
                            subtitle = stringResource(R.string.settings_category_exercise_database_subtitle),
                            icon = Icons.Default.TrendingUp,
                            page = SettingsPage.EXERCISE_DATABASE
                        ),
                        SettingsCategory(
                            title = stringResource(R.string.settings_page_data_management_title),
                            subtitle = stringResource(R.string.settings_category_data_management_subtitle),
                            icon = Icons.Default.FileDownload,
                            page = SettingsPage.DATA_MANAGEMENT
                        )
                    )
                )
            }
        } else if (page == SettingsPage.SUPPORT) {
            item {
                SupportProjectCard()
            }
        }

        // AI data access and automatic summaries.
        if (page == SettingsPage.AI_DATA_ACCESS) item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_data_access_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_page_ai_data_access_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { showAiAccessInfoDialog = true },
                            modifier = Modifier.testTag("settings_ai_data_info_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = stringResource(R.string.settings_ai_data_access_info_content_description),
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_ai_data_access_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    // Permission A: the existing profile/benchmark sharing used by workout
                    // generation and routine parsing. Moving it here must not change its behavior.
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_share_athlete_data_title),
                        subtitle = if (appSettings.shareAthleteDataWithAi) {
                            stringResource(R.string.settings_share_athlete_data_on)
                        } else {
                            stringResource(R.string.settings_share_athlete_data_off)
                        },
                        checked = appSettings.shareAthleteDataWithAi,
                        onCheckedChange = { viewModel.setShareAthleteDataWithAi(it) },
                        tag = "settings_share_athlete_data"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = DarkBorder)
                    Spacer(modifier = Modifier.height(4.dp))
                    // Permission B: AI Coach workout-history tools. It is checked independently from
                    // Permission A in every code path.
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_ai_workout_data_title),
                        subtitle = if (aiWorkoutDataAccess) {
                            stringResource(R.string.settings_ai_workout_data_on)
                        } else {
                            stringResource(R.string.settings_ai_workout_data_off)
                        },
                        checked = aiWorkoutDataAccess,
                        onCheckedChange = { viewModel.setAiWorkoutDataAccess(it) },
                        tag = "settings_ai_workout_data_access"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = DarkBorder)
                    Spacer(modifier = Modifier.height(4.dp))
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_post_workout_summaries_title),
                        subtitle = if (postWorkoutAiSummaries) {
                            stringResource(R.string.settings_post_workout_summaries_on)
                        } else {
                            stringResource(R.string.settings_post_workout_summaries_off)
                        },
                        checked = postWorkoutAiSummaries,
                        onCheckedChange = { viewModel.setPostWorkoutAiSummaries(it) },
                        tag = "settings_post_workout_ai_summaries"
                    )

                    // The switch stays enabled on purpose: an athlete may prepare the setting
                    // before connecting a provider. This card only says the feature cannot run
                    // yet, and takes them straight to the provider/key page.
                    if (!hasConfiguredAiKey) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OperationStatusCard(
                            label = stringResource(R.string.settings_setup_needed_label),
                            title = stringResource(R.string.settings_no_provider_title),
                            detail = stringResource(R.string.settings_no_provider_detail),
                            isError = true,
                            modifier = Modifier.testTag("post_workout_ai_key_warning"),
                            action = {
                                Button(
                                    onClick = { settingsPage = SettingsPage.API_KEY_SETUP },
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .testTag("post_workout_ai_connect_provider"),
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FireRed,
                                        contentColor = TextWhite
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_connect_provider),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        // AI provider settings card
        if (page == SettingsPage.API_KEY_SETUP) item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_settings_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_ai_fitness_coach_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        // "?" opens ONLY the step by step guide on how to obtain an API key
                        IconButton(
                            onClick = { showApiKeyHelpDialog = true },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("api_key_help_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(MintGreen.copy(alpha = 0.15f), CircleShape)
                                    .border(1.dp, MintGreen.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_help_question_mark),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MintGreen
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.settings_ai_provider_description),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiProviderId.entries.forEach { provider ->
                            FilterChip(
                                selected = provider == activeAiProvider,
                                onClick = { viewModel.selectAiProvider(provider) },
                                label = {
                                    Text(provider.displayName, fontSize = 11.sp)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                                    selectedLabelColor = ElectricCyan,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextMuted
                                ),
                                modifier = Modifier.testTag("ai_provider_${provider.storageKey}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_model_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = aiConfiguration.model.ifBlank {
                                    if (activeAiProvider == AiProviderId.GOOGLE) {
                                        stringResource(R.string.settings_default_model_label)
                                    } else {
                                        stringResource(R.string.settings_model_not_selected)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                        }
                        TextButton(
                            onClick = {
                                modelInputText = aiConfiguration.model
                                modelValidationErrorMessage = null
                                showModelsListDropdown = false
                                showModelConfigDialog = true
                                viewModel.loadAvailableModels()
                            },
                            modifier = Modifier.testTag("ai_model_info_button")
                        ) {
                            Text(
                                text = stringResource(R.string.settings_choose_model),
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    val hasBuiltinKey = activeAiProvider == AiProviderId.GOOGLE &&
                        BuildConfig.GEMINI_API_KEY.isNotBlank() &&
                        BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY"
                    val isKeyConfirmed = aiConfiguration.apiKey.isNotBlank() || hasBuiltinKey
                    val statusText = when {
                        activeAiProvider.isCustomEndpoint && aiConfiguration.baseUrl.isBlank() ->
                            stringResource(R.string.settings_status_endpoint_not_configured)
                        activeAiProvider.isCustomEndpoint && !aiConfiguration.isEndpointAcknowledged() ->
                            stringResource(R.string.settings_status_endpoint_needs_confirmation)
                        isKeyConfirmed -> stringResource(R.string.settings_status_api_key_saved)
                        activeAiProvider.isCustomEndpoint ->
                            stringResource(R.string.settings_status_endpoint_ready_no_key)
                        else -> stringResource(R.string.settings_status_not_configured)
                    }
                    val statusColor = when {
                        statusText == stringResource(R.string.settings_status_api_key_saved) -> Color.Green
                        statusText.contains(stringResource(R.string.settings_status_ready_keyword)) -> MintGreen
                        else -> GoldenAmber
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(statusColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isKeyConfirmed) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = statusColor
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customApiKeyInput,
                        onValueChange = {
                            customApiKeyInput = it
                            connectionTestMessage = null
                        },
                        placeholder = {
                            Text(
                                when {
                                    activeAiProvider == AiProviderId.GOOGLE ->
                                        stringResource(R.string.settings_api_key_placeholder_google)
                                    activeAiProvider.isCustomEndpoint ->
                                        stringResource(R.string.settings_api_key_placeholder_custom)
                                    else -> stringResource(R.string.settings_api_key_placeholder)
                                },
                                color = TextMuted
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_api_key_input"),
                        colors = profileFieldColors(),
                        singleLine = true,
                        visualTransformation = if (showApiKeyValue) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(onClick = { showApiKeyValue = !showApiKeyValue }) {
                                Text(
                                    text = stringResource(
                                        if (showApiKeyValue) R.string.settings_hide else R.string.settings_show
                                    ),
                                    color = ElectricCyan,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    )

                    if (activeAiProvider.isCustomEndpoint) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customBaseUrlInput,
                            onValueChange = {
                                customBaseUrlInput = it
                                connectionTestMessage = null
                            },
                            label = { Text(stringResource(R.string.settings_endpoint_base_url_label)) },
                            placeholder = { Text(stringResource(R.string.settings_endpoint_placeholder), color = TextMuted) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_custom_base_url_input"),
                            colors = profileFieldColors(),
                            singleLine = true
                        )

                        val endpointCheck = remember(customBaseUrlInput) {
                            if (customBaseUrlInput.isBlank()) {
                                null
                            } else {
                                AiEndpointValidator.validateCustomBaseUrl(customBaseUrlInput)
                            }
                        }
                        endpointCheck?.exceptionOrNull()?.let { error ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = error.message ?: stringResource(R.string.settings_invalid_endpoint_url),
                                style = MaterialTheme.typography.labelSmall,
                                color = FireRed,
                                lineHeight = 15.sp,
                                modifier = Modifier.testTag("ai_custom_endpoint_error")
                            )
                        }
                        val endpoint = endpointCheck?.getOrNull()
                        if (endpoint != null && !endpoint.isHttps) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.settings_plain_http_warning),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldenAmber,
                                lineHeight = 15.sp,
                                modifier = Modifier.testTag("ai_custom_http_warning")
                            )
                        }
                        val acknowledged = endpoint != null &&
                            endpoint.baseUrl == aiConfiguration.acknowledgedEndpoint &&
                            endpoint.baseUrl == AiEndpointValidator.endpointIdentity(aiConfiguration.baseUrl)
                        if (endpoint != null && !acknowledged) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(GoldenAmber.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                                    .border(1.dp, GoldenAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_privacy_confirmation_required),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = GoldenAmber
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.settings_endpoint_privacy_detail),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextWhite,
                                        lineHeight = 15.sp
                                    )
                                    TextButton(
                                        onClick = { showEndpointConsentDialog = true },
                                        modifier = Modifier.testTag("ai_custom_endpoint_warning")
                                    ) {
                                        Text(
                                            stringResource(R.string.settings_review_warning),
                                            color = GoldenAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                viewModel.saveAiBaseUrl(customBaseUrlInput, acknowledge = false)
                                connectionTestSucceeded = false
                                connectionTestMessage =
                                    context.getString(R.string.settings_endpoint_saved_confirm_privacy)
                            },
                            enabled = endpoint != null,
                            modifier = Modifier.testTag("save_ai_endpoint_button")
                        ) {
                            Text(
                                stringResource(R.string.settings_save_endpoint),
                                color = ElectricCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveAiApiKey(customApiKeyInput)
                                showApiKeyConfirmedBadge = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("save_api_key_button")
                        ) {
                            Text(
                                stringResource(R.string.settings_save_api_key),
                                color = OnAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    isTestingConnection = true
                                    connectionTestMessage = null
                                    val result = viewModel.saveAndTestAiConnection(
                                        apiKey = customApiKeyInput,
                                        baseUrl = if (activeAiProvider.isCustomEndpoint) customBaseUrlInput else null,
                                        acknowledgeEndpoint = activeAiProvider.isCustomEndpoint &&
                                            aiConfiguration.isEndpointAcknowledged()
                                    )
                                    isTestingConnection = false
                                    connectionTestSucceeded = result.isSuccess
                                    connectionTestMessage = result.fold(
                                        onSuccess = {
                                            context.getString(
                                                R.string.settings_connection_success,
                                                activeAiProvider.displayName,
                                                aiConfiguration.model.ifBlank {
                                                    context.getString(R.string.settings_the_selected_model)
                                                }
                                            )
                                        },
                                        onFailure = {
                                            it.message ?: context.getString(R.string.settings_connection_test_failed)
                                        }
                                    )
                                }
                            },
                            enabled = !isTestingConnection,
                            modifier = Modifier.testTag("test_ai_connection_button")
                        ) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(
                                    color = ElectricCyan,
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.settings_testing),
                                    color = ElectricCyan,
                                    fontSize = 12.sp
                                )
                            } else {
                                Text(
                                    stringResource(R.string.settings_save_and_test),
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = connectionTestMessage != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .background(
                                    (if (connectionTestSucceeded) MintGreen else FireRed).copy(alpha = 0.12f),
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    (if (connectionTestSucceeded) MintGreen else FireRed).copy(alpha = 0.6f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(10.dp)
                                .testTag("ai_connection_test_result")
                        ) {
                            Text(
                                text = connectionTestMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextWhite,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showApiKeyConfirmedBadge || isKeyConfirmed,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            modifier = Modifier.padding(top = 8.dp),
                            color = Color.Green.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.Green.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("api_key_confirmed_badge"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.settings_confirmed_content_description),
                                    tint = Color.Green,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.settings_api_key_saved_badge),
                                    color = Color.Green,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // The app itself: the version that is running, the update checker and the release notes.
        if (page == SettingsPage.ABOUT) item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_ironpulse),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_version, aboutState.installedVersion),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // About and what's new.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAboutDialog = true
                                viewModel.loadAboutInfo()
                            }
                            .padding(vertical = 10.dp)
                            .testTag("about_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NewReleases,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_about_ironpulse),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextWhite
                            )
                            Text(
                                text = stringResource(R.string.settings_about_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    androidx.compose.material3.HorizontalDivider(color = DarkBorder)
                    Spacer(modifier = Modifier.height(2.dp))

                    // Check for updates.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showUpdateDialog = true
                                viewModel.checkForUpdates()
                            }
                            .padding(vertical = 10.dp)
                            .testTag("check_for_updates_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdateAlt,
                            contentDescription = null,
                            tint = MintGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_check_for_updates),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextWhite
                            )
                            Text(
                                text = updateStatusText(context, updateState, aboutState),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }


                    // The startup half of the update checker. The manual entry above always works;
                    // this decides whether opening the app is enough to hear about a release.
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_auto_check_updates_title),
                        subtitle = if (appSettings.autoCheckUpdatesOnStart) {
                            stringResource(R.string.settings_auto_check_updates_on)
                        } else {
                            stringResource(R.string.settings_auto_check_updates_off)
                        },
                        checked = appSettings.autoCheckUpdatesOnStart,
                        onCheckedChange = { viewModel.setAutoCheckUpdatesOnStart(it) },
                        tag = "settings_auto_check_updates"
                    )



                }
            }
        }

        // Revert the exercise catalog Card
        if (page == SettingsPage.EXERCISE_DATABASE) item {
            RevertCatalogCard(
                onRevert = { keepUser, keepAi -> viewModel.revertCatalogToDatabase(keepUser, keepAi) }
            )
        }

        // Home widget layout. This is configuration, not user data: resetting it restores the
        // stock dashboard and leaves every workout, weigh-in, routine and profile row alone.
        if (page == SettingsPage.APPEARANCE) item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_widgets_settings_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_home_widgets_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_home_widgets_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = { showRestoreWidgetsDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldenAmber),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            GoldenAmber.copy(alpha = 0.65f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_default_widgets_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            tint = GoldenAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_restore_default_widgets),
                            color = GoldenAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (widgetsRestored) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.settings_widgets_restored),
                            style = MaterialTheme.typography.bodySmall,
                            color = MintGreen,
                            modifier = Modifier.testTag("widgets_restored_message")
                        )
                    }

                    if (widgetsRestoreFailed) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.settings_widgets_restore_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = FireRed,
                            modifier = Modifier.testTag("widgets_restore_failed_message")
                        )
                    }
                }
            }
        }

        // Native launcher widgets have their own independent appearance settings.
        if (page == SettingsPage.APPEARANCE) item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("android_widgets_settings_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_android_widgets_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_android_widgets_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenWidgetAppearance,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_android_widget_appearance"),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                    ) {
                        Text(
                            stringResource(R.string.settings_widget_appearance),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Data Management: portable backup/restore plus the destructive reset.
        if (page == SettingsPage.DATA_MANAGEMENT) item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("data_management_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                val transfer = dataTransferState
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_page_data_management_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_data_management_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val busy = transfer is DataTransferState.Running ||
                            transfer is DataTransferState.ReadyToImport
                        OutlinedButton(
                            onClick = {
                                exportDataLauncher.launch(
                                    UserDataBackupManager.suggestedFileName(System.currentTimeMillis())
                                )
                            },
                            enabled = !busy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_user_data_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_export), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                // Show every file. Providers disagree about the MIME type of an
                                // `.ironpulse` archive, which made valid backups unselectable.
                                importDataLauncher.launch(arrayOf("*/*"))
                            },
                            enabled = !busy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_user_data_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MintGreen.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MintGreen)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_import), fontWeight = FontWeight.Bold)
                        }
                    }

                    when (transfer) {
                        is DataTransferState.Running -> {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (transfer.operation == BackupOperation.EXPORT) {
                                        stringResource(R.string.settings_exporting_data)
                                    } else {
                                        stringResource(R.string.settings_restoring_backup)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = transfer.progress.phase.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            LinearProgressIndicator(
                                progress = { transfer.progress.fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .testTag("data_transfer_progress"),
                                color = if (transfer.operation == BackupOperation.EXPORT) ElectricCyan else MintGreen,
                                trackColor = DarkSurfaceVariant
                            )
                            if (transfer.operation == BackupOperation.EXPORT) {
                                TextButton(
                                    onClick = { viewModel.cancelDataTransfer() },
                                    modifier = Modifier.testTag("cancel_data_transfer_button")
                                ) {
                                    Text(stringResource(R.string.settings_cancel), color = TextMuted)
                                }
                            }
                        }

                        is DataTransferState.ReadyToImport -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.settings_backup_ready),
                                style = MaterialTheme.typography.bodySmall,
                                color = MintGreen
                            )
                            TextButton(
                                onClick = { showImportDialog = true },
                                modifier = Modifier.testTag("review_backup_button")
                            ) {
                                Text(
                                    stringResource(R.string.settings_review_backup),
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        is DataTransferState.Success -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            OperationStatusCard(
                                label = if (transfer.operation == BackupOperation.EXPORT) {
                                    stringResource(R.string.settings_export_complete)
                                } else {
                                    stringResource(R.string.settings_import_complete)
                                },
                                title = transfer.title,
                                detail = transfer.detail,
                                onDismiss = { viewModel.dismissDataTransferMessage() },
                                dismissTestTag = "dismiss_data_transfer_button",
                                modifier = Modifier.testTag("data_transfer_success")
                            )
                        }

                        is DataTransferState.Error -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            OperationStatusCard(
                                label = stringResource(R.string.settings_backup_not_completed),
                                title = stringResource(R.string.settings_nothing_replaced),
                                detail = buildString {
                                    append(transfer.message)
                                    if (transfer.destinationPreserved) {
                                        append(" ")
                                        append(stringResource(R.string.settings_existing_data_not_replaced))
                                    }
                                },
                                isError = true,
                                onDismiss = { viewModel.dismissDataTransferMessage() },
                                dismissTestTag = "dismiss_data_transfer_button",
                                modifier = Modifier.testTag("data_transfer_error")
                            )
                        }

                        is DataTransferState.Cancelled -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            OperationStatusCard(
                                label = stringResource(R.string.settings_backup_cancelled),
                                title = stringResource(R.string.settings_no_changes_made),
                                detail = transfer.message,
                                neutral = true,
                                onDismiss = { viewModel.dismissDataTransferMessage() },
                                dismissTestTag = "dismiss_data_transfer_button",
                                modifier = Modifier.testTag("data_transfer_cancelled")
                            )
                        }

                        DataTransferState.Idle -> Unit
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.settings_backup_privacy_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextDim,
                        lineHeight = 16.sp
                    )

                }
            }
        }

        if (page == SettingsPage.DATA_MANAGEMENT) item {
            CloudBackupPanel(
                state = cloudBackupState,
                onChooseFolder = { cloudFolderLauncher.launch(null) },
                onChangeFolder = { cloudFolderLauncher.launch(null) },
                onDisconnect = { viewModel.disconnectCloudBackup() },
                onToggleAuto = { viewModel.setCloudBackupAutoEnabled(it) },
                onBackupNow = { viewModel.backupNow() },
                onDismissMessage = { viewModel.dismissCloudBackupMessage() }
            )
        }

        // The destructive reset stays last, after both the portable backup and the cloud backup.
        if (page == SettingsPage.DATA_MANAGEMENT) item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_data_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = FireRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_delete_app_data),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_delete_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.settings_delete_kept_library),
                        style = MaterialTheme.typography.bodySmall,
                        color = MintGreen
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showClearDataDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = FireRed.copy(alpha = 0.15f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, FireRed.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_all_data_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = FireRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.settings_delete_app_data),
                            color = FireRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
    }

        AnimatedVisibility(
            visible = launcherIconNotice != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 100.dp)
                .testTag("app_icon_bottom_notice"),
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(220)
            ) + fadeIn(tween(160)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(180)
            ) + fadeOut(tween(140))
        ) {
            OperationStatusCard(
                label = stringResource(R.string.settings_app_icon_notice_label),
                title = stringResource(
                    R.string.settings_app_icon_selected,
                    launcherIconNotice?.label ?: ""
                ),
                detail = stringResource(R.string.settings_app_icon_updated),
                onDismiss = { launcherIconNotice = null }
            )
        }
    }

    if (showAiAccessInfoDialog) {
        AiWorkoutAccessInfoDialog(onDismiss = { showAiAccessInfoDialog = false })
    }

    val pendingPreview = (dataTransferState as? DataTransferState.ReadyToImport)?.preview
    if (showImportDialog && pendingPreview != null) {
        ImportDataConfirmationDialog(
            preview = pendingPreview,
            onConfirm = {
                showImportDialog = false
                viewModel.confirmUserDataImport()
            },
            onDismiss = {
                showImportDialog = false
                viewModel.cancelPendingUserDataImport()
            }
        )
    }

    // The update checker.
    if (showUpdateDialog) {
        UpdateDialog(
            state = updateState,
            installedVersion = aboutState.installedVersion,
            releasesPageUrl = viewModel.releasesPageUrl(),
            onCheck = { viewModel.checkForUpdates() },
            onDownload = { viewModel.downloadUpdate() },
            onInstall = { startInstall() },
            onOpenReleasePage = { url -> openExternalUrl(url) },
            onDismiss = {
                showUpdateDialog = false
                viewModel.dismissUpdate()
            }
        )
    }

    // The About sheet, with the release notes of the official releases.
    if (showAboutDialog) {
        AboutDialog(
            state = aboutState,
            onDismiss = { showAboutDialog = false },
            onOpenReleasePage = { url -> openExternalUrl(url) },
            onCheckForUpdates = {
                showAboutDialog = false
                showUpdateDialog = true
                viewModel.checkForUpdates()
            }
        )
    }

    // Android will not install a package until the person allows this app to do so.
    if (installPermissionNeeded) {
        AlertDialog(
            onDismissRequest = { installPermissionNeeded = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = stringResource(R.string.settings_allow_installation_title),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_allow_installation_body),
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        installPermissionNeeded = false
                        try {
                            permissionLauncher.launch(ApkInstaller.installPermissionIntent(context))
                        } catch (_: Exception) {
                            // The settings screen is not there either, so there is nothing to do.
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        stringResource(R.string.settings_open_settings),
                        color = OnAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { installPermissionNeeded = false }) {
                    Text(stringResource(R.string.settings_not_now), color = TextMuted)
                }
            }
        )
    }

    // Restore Default Home Widgets confirmation.
    if (showRestoreWidgetsDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreWidgetsDialog = false },
            containerColor = DarkSurface,
            modifier = Modifier.testTag("restore_widgets_dialog"),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = FireRed,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_restore_widgets_dialog_title),
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.settings_restore_widgets_dialog_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.settings_restore_widgets_dialog_items),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = stringResource(R.string.settings_restore_widgets_dialog_untouched),
                        style = MaterialTheme.typography.bodySmall,
                        color = MintGreen
                    )
                    Text(
                        text = stringResource(R.string.settings_cannot_be_undone),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = FireRed
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreWidgetsDialog = false
                        widgetsRestoreFailed = false
                        viewModel.restoreDefaultHomeWidgets { success ->
                            widgetsRestored = success
                            widgetsRestoreFailed = !success
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FireRed, contentColor = OnDanger),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_restore_widgets")
                ) {
                    Text(
                        stringResource(R.string.settings_restore_defaults),
                        color = OnDanger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestoreWidgetsDialog = false },
                    modifier = Modifier.testTag("cancel_restore_widgets")
                ) {
                    Text(stringResource(R.string.settings_cancel), color = TextMuted)
                }
            }
        )
    }

    // Delete All App Data Confirmation Dialog
    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            containerColor = DarkSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = FireRed,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.settings_delete_all_dialog_title),
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.settings_delete_all_dialog_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.settings_delete_all_dialog_items),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            lineHeight = 18.sp
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_delete_all_dialog_kept),
                        style = MaterialTheme.typography.bodySmall,
                        color = MintGreen
                    )
                    Text(
                        text = stringResource(R.string.settings_cannot_be_undone),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = FireRed
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllAppData()
                        showClearDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FireRed, contentColor = OnDanger),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        stringResource(R.string.settings_delete_app_data),
                        color = OnDanger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text(stringResource(R.string.settings_cancel), color = TextMuted)
                }
            }
        )
    }
    // Provider-aware guide: each service issues keys in its own console, and a custom endpoint
    // may not need a key at all.
    if (showApiKeyHelpDialog) {
        val help = aiKeyHelp(activeAiProvider)
        AlertDialog(
            onDismissRequest = { showApiKeyHelpDialog = false },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(MintGreen.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.settings_help_question_mark),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MintGreen
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.settings_api_key_help_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                }
            },
            text = {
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
                                .clickable { openExternalUrl(help.consoleUrl) }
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
            confirmButton = {
                TextButton(
                    onClick = { showApiKeyHelpDialog = false },
                    modifier = Modifier.testTag("close_api_key_help_button")
                ) {
                    Text(
                        stringResource(R.string.settings_got_it),
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = null
        )
    }

    if (showModelConfigDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isValidatingModel) {
                    showModelConfigDialog = false
                    modelValidationErrorMessage = null
                }
            },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(ElectricCyan.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.settings_model_settings_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(
                            R.string.settings_provider_model_note,
                            activeAiProvider.displayName
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceVariant, RoundedCornerShape(8.dp))
                            .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text(
                                text = if (activeAiProvider == AiProviderId.GOOGLE) {
                                    stringResource(R.string.settings_default_model_description)
                                } else {
                                    stringResource(
                                        R.string.settings_live_catalog,
                                        activeAiProvider.displayName
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (activeAiProvider == AiProviderId.GOOGLE) {
                                    stringResource(R.string.settings_leave_blank_default_model)
                                } else {
                                    stringResource(R.string.settings_model_refresh_note)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextWhite,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GoldenAmber.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                            .border(1.dp, GoldenAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = stringResource(R.string.settings_model_warning_content_description),
                                tint = GoldenAmber,
                                modifier = Modifier
                                    .size(18.dp)
                                    .padding(top = 1.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_model_compatibility_title),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GoldenAmber
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_model_compatibility_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextWhite,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = modelInputText,
                        onValueChange = {
                            modelInputText = it
                            modelValidationErrorMessage = null
                        },
                        label = { Text(stringResource(R.string.settings_model_id_label)) },
                        placeholder = {
                            Text(
                                stringResource(
                                    if (activeAiProvider == AiProviderId.GOOGLE) {
                                        R.string.settings_default_model_id
                                    } else {
                                        R.string.settings_model_id_placeholder
                                    }
                                ),
                                color = TextMuted
                            )
                        },
                        singleLine = true,
                        colors = profileFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_model_name_input"),
                        shape = RoundedCornerShape(10.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    showModelsListDropdown = !showModelsListDropdown
                                    if (showModelsListDropdown) {
                                        viewModel.loadAvailableModels()
                                    }
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("show_available_models_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(ElectricCyan.copy(alpha = 0.15f), CircleShape)
                                        .border(1.dp, ElectricCyan.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = stringResource(R.string.settings_show_available_models_content_description),
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    )

                    AnimatedVisibility(
                        visible = showModelsListDropdown,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .testTag("available_models_popup_card"),
                            colors = CardDefaults.cardColors(containerColor = DarkBg),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.settings_available_models_header,
                                            availableModels.size
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ElectricCyan,
                                        fontSize = 11.sp
                                    )
                                    if (isLoadingModels) {
                                        CircularProgressIndicator(
                                            color = ElectricCyan,
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.5.dp
                                        )
                                    } else {
                                        TextButton(
                                            onClick = { viewModel.loadAvailableModels() },
                                            modifier = Modifier.testTag("refresh_models_button")
                                        ) {
                                            Text(
                                                stringResource(R.string.settings_refresh),
                                                color = ElectricCyan,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }

                                modelDiscoveryError?.let { message ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(FireRed.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                            .padding(8.dp)
                                            .testTag("model_discovery_error")
                                    ) {
                                        Text(
                                            text = message,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextWhite,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                if (!isLoadingModels && availableModels.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.settings_no_models_returned),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        fontSize = 10.5.sp,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }

                                HorizontalDivider(color = DarkBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))

                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(availableModels, key = { it.id }) { model ->
                                        val isSelected = modelInputText.trim().equals(model.id, ignoreCase = true)
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    modelInputText = model.id
                                                    showModelsListDropdown = false
                                                    modelValidationErrorMessage = null
                                                }
                                                .testTag("select_model_${model.id}"),
                                            color = if (isSelected) ElectricCyan.copy(alpha = 0.15f) else DarkSurfaceVariant,
                                            shape = RoundedCornerShape(8.dp),
                                            border = if (isSelected) {
                                                androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan)
                                            } else {
                                                null
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = model.displayName,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = TextWhite,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = model.id,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (model.isLive) ElectricCyan else TextMuted,
                                                        fontSize = 10.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(6.dp))

                                                Column(horizontalAlignment = Alignment.End) {
                                                    val toolLabel = when (model.capabilities.nativeToolCalling) {
                                                        com.example.data.ai.AiCapability.SUPPORTED ->
                                                            stringResource(R.string.settings_tool_native)
                                                        com.example.data.ai.AiCapability.UNSUPPORTED ->
                                                            stringResource(R.string.settings_tool_text)
                                                        com.example.data.ai.AiCapability.UNKNOWN ->
                                                            stringResource(R.string.settings_tool_unknown)
                                                    }
                                                    val toolColor = when (model.capabilities.nativeToolCalling) {
                                                        com.example.data.ai.AiCapability.SUPPORTED -> MintGreen
                                                        com.example.data.ai.AiCapability.UNSUPPORTED -> GoldenAmber
                                                        com.example.data.ai.AiCapability.UNKNOWN -> TextMuted
                                                    }
                                                    Text(
                                                        text = toolLabel,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = toolColor
                                                    )
                                                    Text(
                                                        text = stringResource(
                                                            if (model.isLive) R.string.settings_model_live
                                                            else R.string.settings_model_known
                                                        ),
                                                        fontSize = 9.sp,
                                                        color = if (model.isLive) MintGreen else TextMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_tool_calling),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiToolMode.entries.forEach { mode ->
                            FilterChip(
                                selected = aiConfiguration.toolMode == mode,
                                onClick = { viewModel.saveAiToolMode(mode) },
                                label = {
                                    Text(
                                        stringResource(
                                            when (mode) {
                                                AiToolMode.AUTO -> R.string.settings_tool_mode_auto
                                                AiToolMode.NATIVE -> R.string.settings_tool_mode_native
                                                AiToolMode.COMPATIBILITY -> R.string.settings_tool_mode_compatibility
                                            }
                                        ),
                                        fontSize = 10.5.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                                    selectedLabelColor = ElectricCyan,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextMuted
                                ),
                                modifier = Modifier.testTag("ai_tool_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = stringResource(
                            when (aiConfiguration.toolMode) {
                                AiToolMode.AUTO -> R.string.settings_tool_mode_auto_desc
                                AiToolMode.NATIVE -> R.string.settings_tool_mode_native_desc
                                AiToolMode.COMPATIBILITY -> R.string.settings_tool_mode_compatibility_desc
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        lineHeight = 15.sp
                    )

                    if (modelValidationErrorMessage != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(FireRed.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                .border(1.dp, FireRed, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                                .testTag("ai_model_validation_error")
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = stringResource(R.string.settings_error_content_description),
                                    tint = FireRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = modelValidationErrorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextWhite,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    if (isValidatingModel) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ElectricCyan,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.settings_testing_with_provider,
                                    activeAiProvider.displayName
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            showModelConfigDialog = false
                            modelValidationErrorMessage = null
                        },
                        enabled = !isValidatingModel,
                        modifier = Modifier.testTag("cancel_model_button")
                    ) {
                        Text(
                            stringResource(R.string.settings_cancel),
                            color = TextMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                coroutineScope.launch {
                                    isValidatingModel = true
                                    modelValidationErrorMessage = null
                                    val result = viewModel.validateAndSaveAiModel(modelInputText)
                                    isValidatingModel = false
                                    if (result.isSuccess) {
                                        showModelConfigDialog = false
                                        modelValidationErrorMessage = null
                                    } else {
                                        modelValidationErrorMessage = result.exceptionOrNull()?.message
                                            ?: context.getString(R.string.settings_model_verify_failed)
                                    }
                                }
                            },
                            enabled = !isValidatingModel,
                            modifier = Modifier.testTag("test_model_button")
                        ) {
                            Text(
                                stringResource(R.string.settings_test_and_save),
                                color = ElectricCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.saveAiModel(modelInputText)
                                showModelConfigDialog = false
                                modelValidationErrorMessage = null
                            },
                            enabled = !isValidatingModel &&
                                (modelInputText.isNotBlank() || activeAiProvider == AiProviderId.GOOGLE),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("save_model_button")
                        ) {
                            Text(
                                stringResource(R.string.settings_save_model),
                                color = OnAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            dismissButton = null
        )
    }

    if (showEndpointConsentDialog) {
        val endpoint = AiEndpointValidator.validateCustomBaseUrl(customBaseUrlInput).getOrNull()
        AlertDialog(
            onDismissRequest = { showEndpointConsentDialog = false },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = stringResource(R.string.settings_endpoint_warning_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_endpoint_send_data_to),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Text(
                        text = endpoint?.baseUrl ?: customBaseUrlInput,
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
                    if (endpoint != null && !endpoint.isHttps) {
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
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveAiBaseUrl(customBaseUrlInput, acknowledge = true)
                        showEndpointConsentDialog = false
                        connectionTestSucceeded = false
                        connectionTestMessage =
                            context.getString(R.string.settings_endpoint_confirmed_message)
                    },
                    modifier = Modifier.testTag("confirm_custom_endpoint")
                ) {
                    Text(
                        stringResource(R.string.settings_endpoint_understand),
                        color = GoldenAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEndpointConsentDialog = false },
                    modifier = Modifier.testTag("cancel_custom_endpoint")
                ) {
                    Text(stringResource(R.string.settings_cancel), color = TextMuted)
                }
            }
        )
    }

    if (showWidgetManager) {
        var orderedWidgets by remember(widgetConfig) {
            mutableStateOf(HomeWidget.resolve(widgetConfig.order, widgetConfig.hiddenIds))
        }
        var hiddenWidgetIds by remember(widgetConfig) {
            mutableStateOf(widgetConfig.hiddenIds ?: HomeWidget.defaultHiddenIds)
        }
        HomeWidgetManagerSheet(
            enabled = orderedWidgets,
            hasWeekRoutine = activeRoutine != null && activeRoutineDays.isNotEmpty(),
            photoPath = widgetPhotoPath,
            weeklyGoal = weeklyGoal,
            photoError = widgetPhotoError,
            onDismiss = {
                showWidgetManager = false
                viewModel.clearWidgetPhotoError()
            },
            onAdd = { widget ->
                val next = HomeWidget.add(orderedWidgets, widget)
                if (next != orderedWidgets) {
                    val nextHidden = hiddenWidgetIds - widget.id
                    orderedWidgets = next
                    hiddenWidgetIds = nextHidden
                    viewModel.setHomeWidgetConfig(next.map { it.id }, nextHidden)
                }
            },
            onRemove = { widget ->
                val next = HomeWidget.remove(orderedWidgets, widget)
                if (next != orderedWidgets) {
                    val nextHidden = hiddenWidgetIds + widget.id
                    orderedWidgets = next
                    hiddenWidgetIds = nextHidden
                    viewModel.setHomeWidgetConfig(next.map { it.id }, nextHidden)
                }
            },
            onMove = { widget, offset ->
                val next = HomeWidget.move(orderedWidgets, widget, offset)
                if (next != orderedWidgets) {
                    orderedWidgets = next
                    viewModel.setHomeWidgetOrder(next.map { it.id })
                }
            },
            onChoosePhoto = {
                widgetPhotoPicker.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            onRemovePhoto = { viewModel.clearWidgetPhoto() },
            onGoalChange = { viewModel.setHomeWidgetWeeklyGoal(it) },
            fullscreenEnabled = fullscreenEnabled
        )
    }

    if (showAccentColorPicker) {
        AccentColorPickerDialog(
            initialColor = AccentColors.parseHex(appSettings.accentColorHex)
                ?: AppPalettes.forMode(appSettings.themeMode).accentPrimary,
            onDismiss = { showAccentColorPicker = false },
            onApply = { color ->
                val hex = AccentColors.toHex(color)
                viewModel.saveCustomAccent(hex)
                viewModel.setAccentColor(hex)
                showAccentColorPicker = false
            }
        )
    }
}

@Composable
private fun AppIconEntryCard(
    selected: LauncherIconOption,
    onOpen: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("open_app_icon_picker"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(selected.previewRes),
                contentDescription = selected.label,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(15.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_page_app_icon_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
                Text(
                    text = stringResource(R.string.settings_app_icon_tap_to_choose, selected.label),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = ElectricCyan
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppIconPickerSection(
    selectedKey: String,
    onSelect: (LauncherIconOption) -> Unit
) {
    val selected = LauncherIconOption.fromKey(selectedKey)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_icon_picker"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.settings_choose_launcher_icon),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TextWhite
        )
        Text(
            stringResource(R.string.settings_launcher_icon_description),
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            lineHeight = 18.sp
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LauncherIconOption.all.forEach { option ->
                val isSelected = option == selected
                val selectionScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.04f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "app_icon_selection_scale_${option.key}"
                )
                val cardColor by animateColorAsState(
                    targetValue = if (isSelected) ElectricCyan.copy(alpha = 0.10f) else DarkSurface,
                    animationSpec = tween(220),
                    label = "app_icon_card_color_${option.key}"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) ElectricCyan else DarkBorder,
                    animationSpec = tween(220),
                    label = "app_icon_border_color_${option.key}"
                )
                val borderWidth by animateDpAsState(
                    targetValue = if (isSelected) 1.5.dp else 1.dp,
                    animationSpec = tween(220),
                    label = "app_icon_border_width_${option.key}"
                )
                Surface(
                    modifier = Modifier
                        .width(164.dp)
                        .scale(selectionScale)
                        .clickable { onSelect(option) }
                        .testTag("app_icon_option_${option.key}"),
                    color = cardColor,
                    shape = RoundedCornerShape(15.dp),
                    border = androidx.compose.foundation.BorderStroke(borderWidth, borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(option.previewRes),
                            contentDescription = option.label,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            option.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) ElectricCyan else TextWhite,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            option.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = scaleIn(initialScale = 0.4f) + fadeIn(tween(160)),
                                exit = fadeOut(tween(100))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                            }
                            Text(
                                stringResource(
                                    if (isSelected) R.string.settings_selected else R.string.settings_tap_to_use
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) ElectricCyan else TextMuted
                            )
                        }
                    }
                }
            }
        }
        Text(
            stringResource(R.string.settings_launcher_icon_footnote),
            style = MaterialTheme.typography.labelSmall,
            color = TextDim
        )
    }
}

@Composable
private fun HomeTabWidgetConfigurationCard(onConfigure: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_tab_widget_configuration_card"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Widgets,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_home_tab_widgets_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_home_tab_widgets_description),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onConfigure,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("configure_home_tab_widgets"),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
            ) {
                Text(
                    stringResource(R.string.settings_configure_home_widgets),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val page: SettingsPage
)

@Composable
private fun SettingsCategoryHub(
    onOpen: (SettingsPage) -> Unit,
    rows: List<SettingsCategory> = listOf(
        SettingsCategory(
            title = stringResource(R.string.settings_page_appearance_title),
            subtitle = stringResource(R.string.settings_category_appearance_subtitle),
            icon = Icons.Default.Palette,
            page = SettingsPage.APPEARANCE
        ),
        SettingsCategory(
            title = stringResource(R.string.settings_page_user_preferences_title),
            subtitle = stringResource(R.string.settings_category_user_preferences_subtitle),
            icon = Icons.Default.Tune,
            page = SettingsPage.USER_PREFERENCES
        ),
        SettingsCategory(
            title = stringResource(R.string.settings_page_ai_tools_title),
            subtitle = stringResource(R.string.settings_category_ai_tools_subtitle),
            icon = Icons.Default.Code,
            page = SettingsPage.AI_TOOLS
        ),
        SettingsCategory(
            title = stringResource(R.string.settings_page_data_title),
            subtitle = stringResource(R.string.settings_category_data_subtitle),
            icon = Icons.Default.FileDownload,
            page = SettingsPage.DATA
        ),
        SettingsCategory(
            title = stringResource(R.string.settings_page_about_title),
            subtitle = stringResource(R.string.settings_page_about_subtitle),
            icon = Icons.Default.Info,
            page = SettingsPage.ABOUT
        ),
        SettingsCategory(
            title = stringResource(R.string.settings_page_support_title),
            subtitle = stringResource(R.string.settings_category_support_subtitle),
            icon = Icons.Default.Subscriptions,
            page = SettingsPage.SUPPORT
        )
    )
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_category_hub"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column {
            rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(row.page) }
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                        .testTag(
                            "settings_category_${row.title.lowercase(Locale.US).replace(" ", "_")}"
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(ElectricCyan.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = row.icon,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(13.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = TextWhite
                        )
                        Text(
                            text = row.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (index != rows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 67.dp),
                        color = DarkBorder
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceSettingsCard(
    viewModel: MainViewModel,
    appSettings: UserPreferencesRepository.AppSettings,
    savedCustomAccents: List<String>,
    onOpenCustom: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appearance_settings_card"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_look_and_feel_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            ThemeSelector(
                selected = appSettings.themeMode,
                onSelect = { viewModel.setThemeMode(it) }
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(12.dp))

            val selectedFont by viewModel.appFont.collectAsStateWithLifecycle()
            FontSelector(
                selected = selectedFont,
                onSelect = { viewModel.setFont(it) }
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(12.dp))

            AccentColorSelector(
                selectedHex = appSettings.accentColorHex,
                defaultColor = AppPalettes.forMode(appSettings.themeMode).accentPrimary,
                onSelectPreset = { preset ->
                    viewModel.setAccentColor(if (preset.isDefault) null else preset.hex)
                },
                onOpenCustom = onOpenCustom
            )

            if (savedCustomAccents.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_saved_custom_colors),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(7.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    savedCustomAccents.forEach { hex ->
                        val color = AccentColors.parseHex(hex) ?: ElectricCyan
                        val selected = AccentColors.normalizeHex(appSettings.accentColorHex) == hex
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.setAccentColor(hex) }
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) TextWhite else DarkBorder,
                                    shape = CircleShape
                                )
                                .padding(3.dp)
                                .testTag("saved_accent_${hex.removePrefix("#").lowercase(Locale.US)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.fillMaxSize().background(color, CircleShape))
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.settings_selected_saved_accent_content_description),
                                    tint = AccentColors.contrastTextColor(color),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_tap_saved_color),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(2.dp))

            SettingSwitchRow(
                title = stringResource(R.string.settings_liquid_glass_title),
                subtitle = if (appSettings.liquidGlassEnabled) {
                    stringResource(R.string.settings_liquid_glass_on)
                } else {
                    stringResource(R.string.settings_liquid_glass_off)
                },
                checked = appSettings.liquidGlassEnabled,
                onCheckedChange = { viewModel.setLiquidGlassEnabled(it) },
                tag = "settings_liquid_glass"
            )

            SettingSwitchRow(
                title = stringResource(R.string.settings_fullscreen_title),
                subtitle = stringResource(R.string.settings_fullscreen_subtitle),
                checked = appSettings.fullscreenEnabled,
                onCheckedChange = { viewModel.setFullscreenEnabled(it) },
                tag = "settings_fullscreen_mode"
            )

            SettingSwitchRow(
                title = stringResource(R.string.settings_material_expressive_title),
                subtitle = if (appSettings.materialExpressive3) {
                    stringResource(R.string.settings_material_expressive_on)
                } else {
                    stringResource(R.string.settings_material_expressive_off)
                },
                checked = appSettings.materialExpressive3,
                onCheckedChange = { viewModel.setMaterialExpressive3(it) },
                tag = "settings_material_expressive_3"
            )

            if (appSettings.materialExpressive3) {
                Spacer(modifier = Modifier.height(6.dp))
                MaterialExpressivePreview()
            }
        }
    }
}

@Composable
private fun MaterialExpressivePreview() {
    val transition = rememberInfiniteTransition(label = "material_expressive_preview")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "material_expressive_phase"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBg, RoundedCornerShape(10.dp))
            .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.settings_countdown_lines),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextMuted
        )
        Canvas(modifier = Modifier.fillMaxWidth().height(22.dp)) {
            repeat(3) { index ->
                var x = 0f
                val base = size.height * (0.22f + index * 0.28f)
                while (x <= size.width) {
                    val y = base + sin(
                        (x / size.width * 2.4f * PI.toFloat()) +
                            phase * 2f * PI.toFloat() + index
                    ) * 3.5f
                    drawCircle(
                        color = ElectricCyan.copy(alpha = 0.45f + index * 0.18f),
                        radius = 1.5f,
                        center = Offset(x, y)
                    )
                    x += 4f
                }
            }
        }
        Text(
            stringResource(R.string.settings_set_progress_snake),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextMuted
        )
        Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
            val baseY = size.height / 2f
            var x = 0f
            while (x <= size.width) {
                val y = baseY + sin(
                    (x / size.width * 5f * PI.toFloat()) +
                        phase * 2f * PI.toFloat()
                ) * (size.height * 0.38f)
                drawCircle(color = ElectricCyan, radius = 2.2f, center = Offset(x, y))
                x += 5f
            }
        }
    }
}

/**
 * Language row inside User Preferences.
 *
 * The native name and flag stay identical in every language on purpose. Selecting an entry
 * persists the canonical tag through [MainViewModel.setLanguage], which applies it immediately;
 * the row reads its state from the same preference so a platform-side change is reflected too.
 */
@Composable
internal fun LanguageSettingsRow(
    selectedTag: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLanguageDialog by remember { mutableStateOf(false) }
    val currentLanguage = AppLanguage.fromTag(selectedTag)

    Text(
        text = stringResource(R.string.language_settings_title),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = TextWhite
    )
    Text(
        text = stringResource(R.string.language_settings_subtitle),
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted
    )
    Spacer(modifier = Modifier.height(8.dp))
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { showLanguageDialog = true }
            .testTag("settings_language_selector"),
        color = DarkBg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = currentLanguage.flagEmoji, fontSize = 18.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = currentLanguage.nativeName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Text(
                        text = stringResource(R.string.language_settings_current, currentLanguage.tag),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = ElectricCyan
            )
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.language_settings_dialog_title),
                    color = TextWhite
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppLanguage.entries.forEach { language ->
                        val isSelected = language.tag == currentLanguage.tag
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) ElectricCyan.copy(alpha = 0.15f) else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    onSelect(language.tag)
                                    showLanguageDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                                .testTag("settings_language_${language.tag}")
                                .semantics { selected = isSelected },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = language.flagEmoji, fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = language.nativeName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) ElectricCyan else TextWhite,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.language_settings_dialog_selected),
                                    tint = ElectricCyan
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(R.string.language_settings_dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun UserPreferencesSettingsCard(
    viewModel: MainViewModel,
    appSettings: UserPreferencesRepository.AppSettings
) {
    val autoplayExerciseDemos by viewModel.autoplayExerciseDemos.collectAsStateWithLifecycle()
    val largeText = LocalDensity.current.fontScale >= 1.5f
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_preferences_card"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_training_preferences_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            // Language comes first: it changes the wording of every setting below it.
            LanguageSettingsRow(
                selectedTag = appSettings.languageTag,
                onSelect = { tag -> viewModel.setLanguage(tag) }
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.settings_weight_unit_title),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextWhite
            )
            Text(
                text = stringResource(R.string.settings_weight_unit_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("kg", "lb").forEach { option ->
                    val isSelected = appSettings.unit.equals(option, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (isSelected) ElectricCyan else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { viewModel.setWeightUnit(option) }
                            .padding(vertical = 10.dp)
                            .testTag("settings_unit_$option"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(
                                if (option == "kg") R.string.settings_unit_kg else R.string.settings_unit_lb
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isSelected) OnAccent else TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.settings_week_start_title),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextWhite
            )
            Text(
                text = stringResource(R.string.settings_week_start_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(true to R.string.settings_monday, false to R.string.settings_sunday)
                    .forEach { (option, labelRes) ->
                        val isSelected = appSettings.weekStartsOnMonday == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (isSelected) ElectricCyan else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.setWeekStartsOnMonday(option) }
                                .padding(vertical = 10.dp)
                                .testTag("settings_week_start_${if (option) "monday" else "sunday"}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) OnAccent else TextMuted
                            )
                        }
                    }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.settings_effort_display_title),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextWhite
            )
            Text(
                text = stringResource(R.string.settings_effort_display_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (largeText) {
                // At large font scales the two full labels cannot share a row without being
                // sliced mid-word (e.g. "Wiederho / lungen"), so stack them full width in the
                // same container. minLines keeps both boxes the same height.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkBg, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(EffortDisplay.RIR to "RIR", EffortDisplay.RPE to "RPE").forEach { (option, label) ->
                        val isSelected = appSettings.effortDisplay == option
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) ElectricCyan else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.setEffortDisplay(option) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("settings_effort_display_${label.lowercase(Locale.US)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(
                                    if (option == EffortDisplay.RIR) {
                                        R.string.settings_effort_rir
                                    } else {
                                        R.string.settings_effort_rpe
                                    }
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) OnAccent else TextMuted,
                                textAlign = TextAlign.Center,
                                minLines = 3,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The row takes the height of its tallest option, so both buttons grow
                        // together when a localized label wraps (e.g. at font scale 2.0).
                        .height(IntrinsicSize.Min)
                        .background(DarkBg, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(EffortDisplay.RIR to "RIR", EffortDisplay.RPE to "RPE").forEach { (option, label) ->
                        val isSelected = appSettings.effortDisplay == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                // Fill the row's intrinsic height so the selected/unselected
                                // backgrounds are exactly the same height on both sides.
                                .fillMaxHeight()
                                .background(
                                    if (isSelected) ElectricCyan else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.setEffortDisplay(option) }
                                // Horizontal padding leaves room for wrapped text; vertical
                                // padding keeps the label clear of the top/bottom edges.
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("settings_effort_display_${label.lowercase(Locale.US)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(
                                    if (option == EffortDisplay.RIR) {
                                        R.string.settings_effort_rir
                                    } else {
                                        R.string.settings_effort_rpe
                                    }
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) OnAccent else TextMuted,
                                // Center within the box's content area; allow up to five
                                // wrapped lines and ellipsize rather than clip at huge scales.
                                textAlign = TextAlign.Center,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.settings_autosave_title),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextWhite
            )
            Text(
                text = stringResource(R.string.settings_autosave_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                UserPreferencesRepository.AUTO_SAVE_INTERVAL_OPTIONS.forEach { seconds ->
                    val isSelected = appSettings.autoSaveIntervalSeconds == seconds
                    val label = if (seconds < 60) {
                        stringResource(R.string.settings_autosave_seconds, seconds)
                    } else {
                        stringResource(R.string.settings_autosave_minutes, seconds / 60)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (isSelected) ElectricCyan else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { viewModel.setAutoSaveIntervalSeconds(seconds) }
                            .padding(vertical = 10.dp)
                            .testTag("settings_autosave_${seconds}s"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isSelected) OnAccent else TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(2.dp))

            SettingSwitchRow(
                title = stringResource(R.string.settings_rest_vibration_title),
                subtitle = stringResource(R.string.settings_rest_vibration_subtitle),
                checked = appSettings.restTimerVibration,
                onCheckedChange = { viewModel.setRestTimerVibration(it) },
                tag = "settings_rest_timer_vibration"
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_rest_sound_title),
                subtitle = stringResource(R.string.settings_rest_sound_subtitle),
                checked = appSettings.restTimerSound,
                onCheckedChange = { viewModel.setRestTimerSound(it) },
                tag = "settings_rest_timer_sound"
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_autoplay_title),
                subtitle = if (autoplayExerciseDemos) {
                    stringResource(R.string.settings_autoplay_on)
                } else {
                    stringResource(R.string.settings_autoplay_off)
                },
                checked = autoplayExerciseDemos,
                onCheckedChange = { viewModel.setAutoplayExerciseDemos(it) },
                tag = "settings_autoplay_exercise_demos"
            )
        }
    }
}

/**
 * The line under the "Check for updates" row.
 *
 * It says what is known without making a second request: the version that is running, and what the
 * last check found.
 */
private fun updateStatusText(
    context: Context,
    updateState: com.example.data.model.UpdateState,
    aboutState: com.example.data.model.AboutState
): String = when {
    updateState is com.example.data.model.UpdateState.Checking ->
        context.getString(R.string.settings_update_checking)
    updateState is com.example.data.model.UpdateState.Available ->
        context.getString(R.string.settings_update_version_available, updateState.release.versionText)
    updateState is com.example.data.model.UpdateState.UpToDate ->
        context.getString(R.string.settings_update_latest_version, aboutState.installedVersion)
    updateState is com.example.data.model.UpdateState.Failed -> updateState.message
    aboutState.hasUpdate ->
        context.getString(R.string.settings_update_version_available, aboutState.latestVersion)
    aboutState.latestVersion != null ->
        context.getString(R.string.settings_update_latest_version, aboutState.installedVersion)
    else -> context.getString(R.string.settings_update_installed_version, aboutState.installedVersion)
}

/**
 * One numbered line of the "How to get an API key" guide.
 */
/**
 * Provider-specific key instructions.
 *
 * The app has one AI layer, but the places that issue keys are genuinely different, so the help
 * dialog follows the active provider instead of pretending every service works like Google.
 */
private data class AiKeyHelp(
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
private fun aiKeyHelp(provider: AiProviderId): AiKeyHelp = when (provider) {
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

/**
 * The theme picker.
 *
 * A plain menu rather than a set of preview cards: the whole app behind it changes the moment an
 * item is chosen, so the page itself is the preview. The selected row carries a check and an accent
 * label, and every item has its own test tag for the UI tests.
 */
@Composable
private fun ThemeSelector(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_theme_title),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextWhite
        )
        Text(
            text = stringResource(R.string.settings_theme_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkBg)
                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("settings_theme_selector"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selected.displayName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Text(
                        text = stringResource(selected.descriptionRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = stringResource(R.string.settings_choose_theme_content_description),
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(DarkSurface)
                    .testTag("settings_theme_menu")
            ) {
                ThemeMode.values().forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = mode.displayName,
                                    color = if (mode == selected) ElectricCyan else TextWhite,
                                    fontWeight = if (mode == selected) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                                Text(
                                    text = stringResource(mode.descriptionRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect(mode)
                        },
                        trailingIcon = {
                            if (mode == selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = ElectricCyan
                                )
                            }
                        },
                        modifier = Modifier.testTag("settings_theme_item_${mode.storageKey}")
                    )
                }
            }
        }
    }
}

/**
 * The app font row inside Appearance.
 *
 * A scrollable dialog instead of a dropdown: eleven families, each with a live typeface preview,
 * would overflow a menu. Rows have no fixed height, the list has a max height, and Cancel sits
 * outside the list, so a 2.0 system text scale cannot clip a row or hide the button.
 */
@Composable
private fun FontSelector(
    selected: AppFont,
    onSelect: (AppFont) -> Unit
) {
    var showFontDialog by remember { mutableStateOf(false) }
    val defaultName = stringResource(R.string.settings_font_default_name)
    val currentName = selected.displayName ?: defaultName

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_font_title),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextWhite
        )
        Text(
            text = stringResource(R.string.settings_font_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { showFontDialog = true }
                .testTag("settings_font_selector"),
            color = DarkBg,
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Text(
                        text = stringResource(R.string.settings_font_current, currentName),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = stringResource(R.string.settings_font_choose_content_description),
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showFontDialog) {
        // Keep the dialog inside the screen at any accessibility text scale. The title, the preview
        // label and the Cancel button all grow with fontScale, so the list budget must shrink with
        // it; capping against the screen height also protects short devices at scale 1.0.
        val density = LocalDensity.current
        val maxListHeight = minOf(
            440f / density.fontScale.coerceAtLeast(1f),
            LocalConfiguration.current.screenHeightDp * 0.5f
        ).dp
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.settings_font_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite
                )
            },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.settings_font_preview_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxListHeight),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(items = AppFont.entries, key = { it.storageKey }) { font ->
                            FontChoiceRow(
                                font = font,
                                isSelected = font == selected,
                                onSelect = {
                                    onSelect(font)
                                    showFontDialog = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontDialog = false }) {
                    Text(stringResource(R.string.settings_font_dialog_cancel))
                }
            }
        )
    }
}

/** One selectable family: the brand name, a sample in that face, and a check when selected. */
@Composable
private fun FontChoiceRow(
    font: AppFont,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val name = font.displayName ?: stringResource(R.string.settings_font_default_name)
    val previewFamily = font.rememberFontFamily()
    val baseNameStyle = MaterialTheme.typography.bodyMedium.copy(
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
    )
    val nameStyle = if (previewFamily != null) baseNameStyle.copy(fontFamily = previewFamily) else baseNameStyle
    val basePreviewStyle = MaterialTheme.typography.bodySmall
    val previewStyle = if (previewFamily != null) {
        basePreviewStyle.copy(fontFamily = previewFamily)
    } else {
        basePreviewStyle
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isSelected) ElectricCyan.copy(alpha = 0.15f) else Color.Transparent,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("settings_font_${font.storageKey}")
            .semantics { selected = isSelected },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = nameStyle, color = if (isSelected) ElectricCyan else TextWhite)
            Text(
                text = stringResource(R.string.settings_font_preview_sample),
                style = previewStyle,
                color = TextMuted
            )
        }
        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.settings_font_dialog_selected),
                tint = ElectricCyan,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * The accent section inside Preferences.
 *
 * Presets are a compact four-column swatch grid. A custom colour owns the row below, which also
 * acts as the entry point to the custom picker. The current selection is spelled out as well as
 * carrying a check mark, so colour is never the only selection indicator.
 */
@Composable
private fun AccentColorSelector(
    selectedHex: String,
    defaultColor: Color,
    onSelectPreset: (AccentPreset) -> Unit,
    onOpenCustom: () -> Unit
) {
    val normalized = AccentColors.normalizeHex(selectedHex)
    val selectedPreset = AccentColors.presets.firstOrNull { preset ->
        if (preset.isDefault) normalized == null else preset.hex == normalized
    }
    val customSelected = AccentColors.isCustom(selectedHex)
    val currentColor = AccentColors.parseHex(selectedHex) ?: defaultColor
    val selectionLabel = when {
        selectedPreset != null -> selectedPreset.displayName
        customSelected -> stringResource(R.string.settings_custom_accent_label, normalized.orEmpty())
        else -> stringResource(R.string.settings_ironpulse_blue)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_accent_section")
    ) {
        Text(
            text = stringResource(R.string.settings_accent_color_title),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextWhite
        )
        Text(
            text = stringResource(R.string.settings_accent_color_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(10.dp))

        AccentColors.presets.chunked(4).forEachIndexed { rowIndex, row ->
            if (rowIndex > 0) Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { preset ->
                    val swatchColor = if (preset.isDefault) {
                        defaultColor
                    } else {
                        AccentColors.parseHex(preset.hex) ?: defaultColor
                    }
                    AccentSwatch(
                        preset = preset,
                        color = swatchColor,
                        selected = selectedPreset == preset,
                        onClick = { onSelectPreset(preset) }
                    )
                }
                repeat(4 - row.size) {
                    Spacer(modifier = Modifier.size(44.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))
        Text(
            text = stringResource(R.string.settings_selected_accent, selectionLabel),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = ElectricCyan
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DarkBg)
                .border(
                    width = 1.dp,
                    color = if (customSelected) ElectricCyan else DarkBorder,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { onOpenCustom() }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("accent_custom_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(currentColor)
                    .border(
                        width = 1.dp,
                        color = TextWhite.copy(alpha = 0.28f),
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_custom_color_title),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextWhite
                )
                Text(
                    text = if (customSelected) {
                        stringResource(R.string.settings_using_color, normalized.orEmpty())
                    } else {
                        stringResource(R.string.settings_pick_color_hint)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            if (customSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.settings_custom_accent_selected_content_description),
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AccentSwatch(
    preset: AccentPreset,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val swatchDescription = stringResource(
        R.string.settings_accent_swatch_content_description,
        preset.displayName
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .semantics { contentDescription = swatchDescription }
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) TextWhite else DarkBorder,
                shape = CircleShape
            )
            .padding(3.dp)
            .testTag(
                "accent_preset_${preset.displayName.lowercase(Locale.US).replace(" ", "_")}"
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color, CircleShape)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = AccentColors.contrastTextColor(color),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * One labelled on/off row of the preferences card.
 */
@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnAccent,
                checkedTrackColor = ElectricCyan,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = DarkSurfaceVariant,
                uncheckedBorderColor = DarkBorder
            )
        )
    }
}

/**
 * "Revert to original database".
 *
 * The escape hatch for the low level editor. Once an athlete can edit the shipped library, they can
 * get it wrong, and they need a way back that does not cost them the exercises they created.
 *
 * The two switches default to keeping both, which makes the plain action "restore the library" rather
 * than "delete my work". Turning them off is the extra step, and the dialog restates the counts before
 * anything is removed.
 */
@Composable
private fun RevertCatalogCard(
    onRevert: (keepUserCreated: Boolean, keepAiCreated: Boolean) -> Unit
) {
    var keepUserCreated by remember { mutableStateOf(true) }
    var keepAiCreated by remember { mutableStateOf(true) }
    var showConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("revert_catalog_card"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = null,
                    tint = GoldenAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_revert_catalog_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_revert_catalog_description),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.settings_keep_after_reverting),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(6.dp))

            SettingSwitchRow(
                title = stringResource(R.string.settings_keep_my_exercises_title),
                subtitle = stringResource(R.string.settings_keep_my_exercises_subtitle),
                checked = keepUserCreated,
                onCheckedChange = { keepUserCreated = it },
                tag = "revert_keep_user_created"
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_keep_ai_exercises_title),
                subtitle = stringResource(R.string.settings_keep_ai_exercises_subtitle),
                checked = keepAiCreated,
                onCheckedChange = { keepAiCreated = it },
                tag = "revert_keep_ai_created"
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (keepUserCreated && keepAiCreated) {
                    stringResource(R.string.settings_revert_both_kept)
                } else {
                    stringResource(R.string.settings_revert_delete_warning)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (keepUserCreated && keepAiCreated) MintGreen else FireRed
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { showConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = GoldenAmber.copy(alpha = 0.15f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldenAmber.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("revert_catalog_button")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = null,
                    tint = GoldenAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.settings_revert_catalog_title),
                    color = GoldenAmber,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = FireRed,
                    modifier = Modifier.size(26.dp)
                )
            },
            title = {
                Text(
                    stringResource(R.string.settings_revert_dialog_title),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_revert_dialog_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextWhite
                    )
                    BulletLine(
                        stringResource(R.string.settings_revert_dialog_untouched),
                        MintGreen
                    )
                    BulletLine(
                        stringResource(
                            if (keepUserCreated) {
                                R.string.settings_custom_exercises_kept
                            } else {
                                R.string.settings_custom_exercises_deleted
                            }
                        ),
                        if (keepUserCreated) MintGreen else FireRed
                    )
                    BulletLine(
                        stringResource(
                            if (keepAiCreated) {
                                R.string.settings_ai_exercises_kept
                            } else {
                                R.string.settings_ai_exercises_deleted
                            }
                        ),
                        if (keepAiCreated) MintGreen else FireRed
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirm = false
                        onRevert(keepUserCreated, keepAiCreated)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenAmber, contentColor = OnAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_revert_catalog_button")
                ) {
                    Text(stringResource(R.string.settings_revert), color = OnAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirm = false },
                    modifier = Modifier.testTag("cancel_revert_catalog_button")
                ) {
                    Text(stringResource(R.string.settings_cancel), color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun AiWorkoutAccessInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag("ai_workout_access_info_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_ai_coach_access_title),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_athlete_data_section),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = GoldenAmber
                )
                BulletLine(stringResource(R.string.settings_athlete_data_bullet1), TextMuted)
                BulletLine(stringResource(R.string.settings_athlete_data_bullet2), TextMuted)
                BulletLine(stringResource(R.string.settings_athlete_data_bullet3), TextMuted)
                BulletLine(stringResource(R.string.settings_athlete_data_bullet4), TextMuted)

                Text(
                    text = stringResource(R.string.settings_coach_can_retrieve_section),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MintGreen
                )
                BulletLine(stringResource(R.string.settings_coach_retrieve_bullet1), TextMuted)
                BulletLine(stringResource(R.string.settings_coach_retrieve_bullet2), TextMuted)
                BulletLine(stringResource(R.string.settings_coach_retrieve_bullet3), TextMuted)
                BulletLine(stringResource(R.string.settings_coach_retrieve_bullet4), TextMuted)
                BulletLine(stringResource(R.string.settings_coach_retrieve_bullet5), TextMuted)

                Text(
                    text = stringResource(R.string.settings_coach_cannot_section),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = FireRed
                )
                BulletLine(stringResource(R.string.settings_coach_cannot_bullet1), TextMuted)
                BulletLine(stringResource(R.string.settings_coach_cannot_bullet2), TextMuted)
                BulletLine(stringResource(R.string.settings_coach_cannot_bullet3), TextMuted)

                Text(
                    text = stringResource(R.string.settings_permitted_changes_section),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = GoldenAmber
                )
                BulletLine(stringResource(R.string.settings_permitted_changes_bullet1), TextMuted)
                BulletLine(stringResource(R.string.settings_permitted_changes_bullet2), TextMuted)
                BulletLine(stringResource(R.string.settings_permitted_changes_bullet3), TextMuted)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_ai_workout_access_info")
            ) {
                Text(stringResource(R.string.settings_got_it), color = ElectricCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * The destructive confirmation for import.
 *
 * It spells out the replacement semantics before the athlete can proceed: this is not a merge, the
 * destination's local credentials and profile picture are kept, and the excluded exercise media
 * will not come back with the backup.
 */
@Composable
internal fun ImportDataConfirmationDialog(
    preview: BackupPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        modifier = Modifier.testTag("import_confirmation_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = FireRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.settings_import_dialog_title),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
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
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = FireRed, contentColor = OnDanger),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_import_data")
            ) {
                Text(stringResource(R.string.settings_replace_my_data), color = OnDanger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_import_data")
            ) {
                Text(stringResource(R.string.settings_cancel), color = TextMuted)
            }
        }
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

@Composable
private fun BulletLine(text: String, color: Color) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(5.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
    }
}
