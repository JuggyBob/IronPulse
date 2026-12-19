/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.ProfileMetrics
import com.example.data.model.WeightConversion
import com.example.ui.components.AvatarCropper
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintGreen
import com.example.ui.theme.OnAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.MainViewModel
import com.example.util.ImageCropper
import com.example.util.ProfileMediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.example.ui.components.dialogs.AvatarActionsDialog
import com.example.ui.components.dialogs.AvatarImportFailedDialog
import com.example.ui.components.dialogs.EditProfileDialog

/**
 * The Athlete Profile card that Settings now hosts.
 *
 * The visual card and editing flow are the ones previously on the Profile tab. Profile data,
 * avatars and the editor still go through the same ViewModel methods and preferences.
 */
@Composable
fun AthleteProfileCard(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val weightUnit by viewModel.weightUnit.collectAsStateWithLifecycle()
    val avatarPath by viewModel.profileAvatarPath.collectAsStateWithLifecycle()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAvatarActionsDialog by remember { mutableStateOf(false) }
    var avatarImportFailed by remember { mutableStateOf(false) }
    var pendingAvatarCrop by remember { mutableStateOf<Bitmap?>(null) }
    val context = LocalContext.current
    val avatarScope = rememberCoroutineScope()
    val largeText = LocalDensity.current.fontScale >= 1.5f

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            avatarScope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching { ImageCropper.decode(context, uri) }.getOrNull()
                }
                if (decoded != null) pendingAvatarCrop = decoded else avatarImportFailed = true
            }
        }
    )

    fun acceptCrop(bitmap: Bitmap) {
        avatarScope.launch {
            val localPath = withContext(Dispatchers.IO) {
                runCatching { ProfileMediaStore.write(context, bitmap) }.getOrNull()
            }
            pendingAvatarCrop = null
            if (localPath != null) viewModel.setProfileAvatar(localPath) else avatarImportFailed = true
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_card"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val metricsLine = stringResource(
                R.string.profile_metrics_line,
                ProfileMetrics.fitnessLevelDisplay(context, userProfile.fitnessLevel),
                userProfile.age,
                userProfile.heightCm.toInt()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan.copy(alpha = 0.15f), CircleShape)
                        .border(1.5.dp, ElectricCyan, CircleShape)
                        .clickable {
                            if (avatarPath.isBlank()) {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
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
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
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
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextWhite,
                        maxLines = if (largeText) 2 else 1,
                        overflow = if (largeText) TextOverflow.Clip else TextOverflow.Ellipsis
                    )
                    if (!largeText) {
                        Text(
                            text = metricsLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }
                IconButton(
                    onClick = { showEditProfileDialog = true },
                    modifier = Modifier.size(40.dp).testTag("edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.profile_edit_content_desc),
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (largeText) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = metricsLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (largeText) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileMetricBox(
                        label = stringResource(R.string.profile_metric_current_weight),
                        value = WeightConversion.format(userProfile.currentWeightKg, weightUnit),
                        color = ElectricCyan,
                        modifier = Modifier.fillMaxWidth(),
                        allowFullLabel = true
                    )
                    ProfileMetricBox(
                        label = stringResource(R.string.profile_metric_target_weight),
                        value = WeightConversion.format(userProfile.targetWeightKg, weightUnit),
                        color = MintGreen,
                        modifier = Modifier.fillMaxWidth(),
                        allowFullLabel = true
                    )
                    ProfileMetricBox(
                        label = stringResource(R.string.profile_metric_bmi),
                        value = ProfileMetrics.bmiText(
                            userProfile.currentWeightKg,
                            userProfile.heightCm
                        ),
                        color = GoldenAmber,
                        modifier = Modifier.fillMaxWidth(),
                        allowFullLabel = true
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileMetricBox(
                        label = stringResource(R.string.profile_metric_current_weight),
                        value = WeightConversion.format(userProfile.currentWeightKg, weightUnit),
                        color = ElectricCyan,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    ProfileMetricBox(
                        label = stringResource(R.string.profile_metric_target_weight),
                        value = WeightConversion.format(userProfile.targetWeightKg, weightUnit),
                        color = MintGreen,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    ProfileMetricBox(
                        label = stringResource(R.string.profile_metric_bmi),
                        value = ProfileMetrics.bmiText(
                            userProfile.currentWeightKg,
                            userProfile.heightCm
                        ),
                        color = GoldenAmber,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val diff = userProfile.targetWeightKg - userProfile.currentWeightKg
            val diffText = WeightConversion.format(diff, weightUnit, withUnit = false)
            val deltaText = when {
                diff > 0 -> stringResource(
                    R.string.profile_goal_surplus,
                    diffText,
                    weightUnit.suffix
                )
                diff < 0 -> stringResource(
                    R.string.profile_goal_deficit,
                    diffText,
                    weightUnit.suffix
                )
                else -> stringResource(R.string.profile_goal_maintenance)
            }
            Text(
                text = stringResource(R.string.profile_goal_strategy, deltaText),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = if (diff >= 0) MintGreen else GoldenAmber
            )
        }
    }

    if (showAvatarActionsDialog) {
        AvatarActionsDialog(
            onChangePicture = {
                showAvatarActionsDialog = false
                avatarPicker.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            onRemovePicture = {
                showAvatarActionsDialog = false
                viewModel.clearProfileAvatar()
            },
            onDismiss = { showAvatarActionsDialog = false }
        )
    }

    pendingAvatarCrop?.let { bitmap ->
        AvatarCropper(
            source = bitmap,
            onCrop = { cropped -> acceptCrop(cropped) },
            onCancel = { pendingAvatarCrop = null }
        )
    }

    if (avatarImportFailed) {
        AvatarImportFailedDialog(onDismiss = { avatarImportFailed = false })
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            userProfile = userProfile,
            weightUnit = weightUnit,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                viewModel.updateProfile(updated)
                showEditProfileDialog = false
            }
        )
    }
}

@Composable
private fun ProfileMetricBox(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    allowFullLabel: Boolean = false
) {
    Column(
        modifier = modifier
            .background(DarkSurfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = if (allowFullLabel) Int.MAX_VALUE else 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
internal fun athleteFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DarkSurfaceVariant,
    unfocusedContainerColor = DarkSurfaceVariant,
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = DarkBorder,
    focusedTextColor = TextWhite,
    unfocusedTextColor = TextWhite,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TextMuted
)
