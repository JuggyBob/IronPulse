package com.example.ui.screens

import android.graphics.Bitmap
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import coil.compose.SubcomposeAsyncImage
import androidx.compose.material3.CircularProgressIndicator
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
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.AvatarCropper
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.BodyWeightLog
import com.example.data.model.ProfileMetrics
import com.example.data.model.WeightUnit
import com.example.data.model.WeightConversion
import com.example.data.model.UserProfile
import com.example.ui.components.ProgressionLineChart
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
import com.example.ui.theme.OnAccent
import com.example.ui.viewmodel.MainViewModel
import com.example.util.ImageCropper
import com.example.util.ProfileMediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.material.icons.filled.Settings

/**
 * Profile tab: the athlete's own metrics, the body weight timeline and the benchmark records.
 *
 * Everything that configures the app (API key, AI model, units, rest timer alerts,
 * data deletion and supporting the project) lives in the settings page behind the gear.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val weightLogs by viewModel.weightLogs.collectAsStateWithLifecycle()

    val sortedWeightLogs = remember(weightLogs) { weightLogs.sortedByDescending { it.timestamp } }
    val bodyWeightChartPoints by viewModel.bodyWeightChartPoints.collectAsStateWithLifecycle()

    // Weights are stored in kilograms; this is the unit the athlete reads and types in
    val weightUnit by viewModel.weightUnit.collectAsStateWithLifecycle()

    // The profile picture, as a path inside the app's own storage.
    val avatarPath by viewModel.profileAvatarPath.collectAsStateWithLifecycle()
    // The dialog that asks whether to change or remove the picture, shown only when there is one.
    var showAvatarActionsDialog by remember { mutableStateOf(false) }
    var avatarImportFailed by remember { mutableStateOf(false) }
    // The picture the athlete picked, waiting to be framed.
    var pendingAvatarCrop by remember { mutableStateOf<Bitmap?>(null) }

    val context = LocalContext.current
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            // The picture is read into memory and framed before anything is stored: the avatar is
            // shown in a circle, so what is kept is the square the athlete chose, not the whole
            // photo. The bytes are copied into the app's own storage afterwards, because the
            // picker's grant is revoked as soon as the picker closes.
            val decoded = ImageCropper.decode(context, uri)
            if (decoded != null) {
                pendingAvatarCrop = decoded
            } else {
                avatarImportFailed = true
            }
        }
    )

    // Takes the framed picture and stores it.
    fun acceptCrop(bitmap: Bitmap) {
        val localPath = ProfileMediaStore.write(context, bitmap)
        pendingAvatarCrop = null
        if (localPath != null) {
            viewModel.setProfileAvatar(localPath)
        } else {
            avatarImportFailed = true
        }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showLogWeightDialog by remember { mutableStateOf(false) }

    // The weigh-in history starts collapsed: a year of logs is a wall of cards.
    var weighInsExpanded by remember { mutableStateOf(false) }

    val weightDatePattern = stringResource(R.string.profile_weight_date_pattern)
    val weightDateFormat = remember(weightDatePattern, Locale.getDefault()) {
        SimpleDateFormat(weightDatePattern, Locale.getDefault())
    }

    // Weigh-in dialog inputs
    var newWeightInput by remember { mutableStateOf("") }
    var weightNoteInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header, with the gear icon that opens the settings page
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_header_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.profile_header_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

            }
        }


        // Profile Summary Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_card"),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // The avatar. Tapping it picks a picture, or asks what to do with the one
                        // that is already there. The copy is kept in the app's own storage, so it
                        // survives both an app restart and the athlete deleting the original from
                        // their gallery.
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan.copy(alpha = 0.15f), CircleShape)
                                .border(1.5.dp, ElectricCyan, CircleShape)
                                .clickable {
                                    if (avatarPath.isBlank()) {
                                        avatarPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        showAvatarActionsDialog = true
                                    }
                                }
                                .testTag("profile_avatar_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarPath.isNotBlank()) {
                                SubcomposeAsyncImage(
                                    model = File(avatarPath),
                                    contentDescription = stringResource(R.string.profile_picture),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userProfile.name.ifBlank {
                                    stringResource(R.string.profile_name_fallback)
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.profile_metrics_line,
                                    ProfileMetrics.fitnessLevelDisplay(context, userProfile.fitnessLevel),
                                    userProfile.age,
                                    userProfile.heightCm.toInt()
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }

                        // Only the pen lives next to the athlete name. The explanation of the
                        // shared data belongs to the benchmark records below, where it is about.
                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.profile_edit_content_desc),
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Grid stats
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileMetricBox(
                            label = stringResource(R.string.profile_metric_current_weight),
                            value = WeightConversion.format(userProfile.currentWeightKg, weightUnit),
                            color = ElectricCyan,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        ProfileMetricBox(
                            label = stringResource(R.string.profile_metric_target_weight),
                            value = WeightConversion.format(userProfile.targetWeightKg, weightUnit),
                            color = MintGreen,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        ProfileMetricBox(
                            label = stringResource(R.string.profile_metric_bmi),
                            value = ProfileMetrics.bmiText(
                                userProfile.currentWeightKg,
                                userProfile.heightCm
                            ),
                            color = GoldenAmber,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Target delta (the difference is converted as well, not just its label)
                    val diff = userProfile.targetWeightKg - userProfile.currentWeightKg
                    val diffText = WeightConversion.format(diff, weightUnit, withUnit = false)
                    val deltaText = if (diff > 0) {
                        stringResource(
                            R.string.profile_goal_surplus,
                            diffText,
                            weightUnit.suffix
                        )
                    } else if (diff < 0) {
                        stringResource(
                            R.string.profile_goal_deficit,
                            diffText,
                            weightUnit.suffix
                        )
                    } else {
                        stringResource(R.string.profile_goal_maintenance)
                    }
                    Text(
                        text = stringResource(R.string.profile_goal_strategy, deltaText),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (diff >= 0) MintGreen else GoldenAmber
                    )
                }
            }
        }

        // The build stamp, at the very bottom of the profile.
        item(key = "app_version_footer", contentType = "footer") {
            AppVersionFooter()
        }
    }

    // What to do with the picture that is already there.
    //
    // The picture used to carry a small cross in its corner, which was too small to see and too
    // easy to miss. Tapping the picture itself is the way in, and it asks what the athlete wants
    // to do rather than guessing.
    if (showAvatarActionsDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarActionsDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    stringResource(R.string.profile_picture),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    stringResource(R.string.profile_avatar_dialog_body),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAvatarActionsDialog = false
                        avatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("change_avatar_button")
                ) {
                    Text(
                        stringResource(R.string.profile_change_picture),
                        color = OnAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showAvatarActionsDialog = false
                            viewModel.clearProfileAvatar()
                        },
                        modifier = Modifier.testTag("remove_avatar_button")
                    ) {
                        Text(stringResource(R.string.profile_remove), color = FireRed)
                    }
                    TextButton(onClick = { showAvatarActionsDialog = false }) {
                        Text(stringResource(R.string.profile_cancel), color = TextMuted)
                    }
                }
            }
        )
    }

    // The picture the athlete picked, waiting to be framed.
    pendingAvatarCrop?.let { bitmap ->
        AvatarCropper(
            source = bitmap,
            onCrop = { cropped -> acceptCrop(cropped) },
            onCancel = { pendingAvatarCrop = null }
        )
    }

    // The picture could not be copied out of the gallery.
    if (avatarImportFailed) {
        AlertDialog(
            onDismissRequest = { avatarImportFailed = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    stringResource(R.string.profile_avatar_import_failed_title),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("avatar_import_failed_title")
                )
            },
            text = {
                Text(
                    stringResource(R.string.profile_avatar_import_failed_body),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { avatarImportFailed = false }) {
                    Text(stringResource(R.string.profile_ok), color = ElectricCyan)
                }
            }
        )
    }

    // Log Today Weight Dialog
    if (showLogWeightDialog) {
        AlertDialog(
            onDismissRequest = { showLogWeightDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    stringResource(R.string.profile_log_weight_title),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        stringResource(R.string.profile_enter_weigh_in),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newWeightInput,
                        onValueChange = { newWeightInput = it },
                        placeholder = {
                            Text(stringResource(R.string.profile_weight_example), color = TextMuted)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        colors = profileFieldColors(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = weightNoteInput,
                        onValueChange = { weightNoteInput = it },
                        placeholder = {
                            Text(stringResource(R.string.profile_weight_note_example), color = TextMuted)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = profileFieldColors(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Typed in the athlete's unit, stored as kilograms
                        val parsed = WeightConversion.parseToKg(newWeightInput, weightUnit)
                        if (parsed != null) {
                            viewModel.addWeightLog(parsed, weightNoteInput)
                        }
                        showLogWeightDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        stringResource(R.string.profile_save_weigh_in),
                        color = OnAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogWeightDialog = false }) {
                    Text(stringResource(R.string.profile_cancel), color = TextMuted)
                }
            }
        )
    }

    // Edit Profile Dialog
    if (showEditProfileDialog) {
        var nameInput by remember { mutableStateOf(userProfile.name) }
        var heightInput by remember { mutableStateOf(userProfile.heightCm.toInt().toString()) }
        var currentWeightInput by remember {
            mutableStateOf(WeightConversion.format(userProfile.currentWeightKg, weightUnit, withUnit = false))
        }
        var targetWeightInput by remember {
            mutableStateOf(WeightConversion.format(userProfile.targetWeightKg, weightUnit, withUnit = false))
        }
        var ageInput by remember { mutableStateOf(userProfile.age.toString()) }
        var levelInput by remember { mutableStateOf(userProfile.fitnessLevel) }
        var unitInput by remember { mutableStateOf(userProfile.preferredUnit) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    stringResource(R.string.profile_edit_title),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { input ->
                            // Hard limit: the athlete name can never exceed 15 characters
                            if (input.length <= MainViewModel.MAX_NAME_LENGTH) nameInput = input
                        },
                        label = {
                            Text(
                                stringResource(
                                    R.string.profile_name_label,
                                    MainViewModel.MAX_NAME_LENGTH
                                )
                            )
                        },
                        supportingText = {
                            Text(
                                text = "${nameInput.length}/${MainViewModel.MAX_NAME_LENGTH}",
                                color = TextMuted
                            )
                        },
                        isError = nameInput.length >= MainViewModel.MAX_NAME_LENGTH,
                        colors = profileFieldColors(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = heightInput,
                            onValueChange = { heightInput = it },
                            label = { Text(stringResource(R.string.profile_height_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = profileFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ageInput,
                            onValueChange = { ageInput = it },
                            label = { Text(stringResource(R.string.profile_age_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = profileFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = currentWeightInput,
                            onValueChange = { currentWeightInput = it },
                            label = { Text(stringResource(R.string.profile_current_wt_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = profileFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetWeightInput,
                            onValueChange = { targetWeightInput = it },
                            label = { Text(stringResource(R.string.profile_target_wt_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = profileFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Fitness level selector chips
                    Text(
                        stringResource(R.string.profile_fitness_level_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Stored values stay in English so saved profiles keep matching; only the
                        // labels the athlete reads are localized.
                        val storedLevels = listOf("Beginner", "Intermediate", "Advanced")
                        val displayedLevels = listOf(
                            stringResource(R.string.profile_fitness_beginner),
                            stringResource(R.string.profile_fitness_intermediate),
                            stringResource(R.string.profile_fitness_advanced)
                        )
                        storedLevels.forEachIndexed { index, lvl ->
                            FilterChip(
                                selected = levelInput == lvl,
                                onClick = { levelInput = lvl },
                                label = { Text(displayedLevels[index], fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = OnAccent,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextWhite
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = heightInput.toDoubleOrNull() ?: userProfile.heightCm
                        // What was typed is in the athlete's unit and is stored as kilograms
                        val cw = WeightConversion.parseToKg(currentWeightInput, weightUnit)
                            ?: userProfile.currentWeightKg
                        val tw = WeightConversion.parseToKg(targetWeightInput, weightUnit)
                            ?: userProfile.targetWeightKg
                        val age = ageInput.toIntOrNull() ?: userProfile.age
                        viewModel.updateProfile(
                            userProfile.copy(
                                name = nameInput.trim().take(MainViewModel.MAX_NAME_LENGTH),
                                heightCm = h,
                                currentWeightKg = cw,
                                targetWeightKg = tw,
                                age = age,
                                fitnessLevel = levelInput,
                                preferredUnit = unitInput
                            )
                        )
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        stringResource(R.string.profile_save_changes),
                        color = OnAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text(stringResource(R.string.profile_cancel), color = TextMuted)
                }
            }
        )
    }
}

/**
 * The weigh-in panel on the profile page.
 *
 * The summary and the full log share one slot in the surrounding LazyColumn. Whichever one is
 * showing animates its height from that slot, so the gap above and below the panel is the same in
 * both states and the page underneath slides as the list opens instead of jumping.
 */
@Composable
internal fun WeighInLogsPanel(
    expanded: Boolean,
    logs: List<BodyWeightLog>,
    weightUnit: WeightUnit,
    dateFormat: SimpleDateFormat,
    onShowAll: () -> Unit,
    onDelete: (BodyWeightLog) -> Unit
) {
    // Identical timing in both directions makes the combined height move monotonically: the
    // summary gives up exactly as much height as the list takes, so the card never bounces.
    val resize = tween<IntSize>(durationMillis = 280, easing = FastOutSlowInEasing)
    Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = !expanded,
            enter = expandVertically(animationSpec = resize, expandFrom = Alignment.Top) +
                fadeIn(tween(durationMillis = 200)),
            exit = shrinkVertically(animationSpec = resize, shrinkTowards = Alignment.Top) +
                fadeOut(tween(durationMillis = 160))
        ) {
            WeighInSummaryCard(count = logs.size, onShowAll = onShowAll)
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = resize, expandFrom = Alignment.Top) +
                fadeIn(tween(durationMillis = 220)),
            exit = shrinkVertically(animationSpec = resize, shrinkTowards = Alignment.Top) +
                fadeOut(tween(durationMillis = 160))
        ) {
            WeighInLogCard(
                logs = logs,
                weightUnit = weightUnit,
                dateFormat = dateFormat,
                onDelete = onDelete
            )
        }
    }
}

/**
 * The collapsed weigh-in panel: the count and the way into the full log.
 */
@Composable
private fun WeighInSummaryCard(count: Int, onShowAll: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weigh_in_logs_summary"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(MintGreen.copy(alpha = 0.15f), CircleShape)
                        .border(1.dp, MintGreen.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "\u2696\uFE0F",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.profile_weigh_in_count,
                        count,
                        count
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.profile_weigh_in_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onShowAll,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnAccent
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("view_all_weigh_in_logs_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    tint = OnAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.profile_view_all),
                    color = OnAccent,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/**
 * Every weigh-in in one card, in the order the profile has always shown them (newest first).
 *
 * Rows are separated by the same hairline the cards use, so the eye reads one list instead of a
 * stack of separate cards and the card grows or shrinks with the number of entries by itself.
 */
@Composable
private fun WeighInLogCard(
    logs: List<BodyWeightLog>,
    weightUnit: WeightUnit,
    dateFormat: SimpleDateFormat,
    onDelete: (BodyWeightLog) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weigh_in_logs_card"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column {
            logs.forEachIndexed { index, log ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        thickness = 1.dp,
                        color = DarkBorder
                    )
                }
                WeighInLogRow(
                    log = log,
                    weightUnit = weightUnit,
                    dateFormat = dateFormat,
                    onDelete = onDelete
                )
            }
        }
    }
}

/**
 * One weigh-in inside [WeighInLogCard].
 *
 * A weight changed in the "Edit Athlete Profile" popup is a profile update, not a morning
 * weigh-in: it is labelled differently so the two are never confused.
 */
@Composable
private fun WeighInLogRow(
    log: BodyWeightLog,
    weightUnit: WeightUnit,
    dateFormat: SimpleDateFormat,
    onDelete: (BodyWeightLog) -> Unit
) {
    val isProfileUpdate = log.note == MainViewModel.WEIGH_IN_NOTE_PROFILE_UPDATE
    val entryColor = if (isProfileUpdate) ElectricCyan else MintGreen
    val entryTypeLabel = when {
        isProfileUpdate -> stringResource(R.string.profile_entry_type_update)
        log.note.isBlank() -> stringResource(R.string.profile_entry_type_weigh_in)
        else -> log.note
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("weigh_in_row_${log.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(entryColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isProfileUpdate) {
                        Icons.Default.Person
                    } else {
                        Icons.Default.MonitorWeight
                    },
                    contentDescription = null,
                    tint = entryColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = WeightConversion.format(log.weightKg, weightUnit),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
                Text(
                    text = entryTypeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = entryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateFormat.format(Date(log.timestamp)),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
            onClick = { onDelete(log) },
            modifier = Modifier
                .size(36.dp)
                .testTag("delete_weigh_in_${log.id}")
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.profile_delete_weigh_in_content_desc),
                tint = FireRed.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ProfileMetricBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}



@Composable
fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DarkSurfaceVariant,
    unfocusedContainerColor = DarkSurfaceVariant,
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = DarkBorder,
    focusedTextColor = TextWhite,
    unfocusedTextColor = TextWhite,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TextMuted
)
