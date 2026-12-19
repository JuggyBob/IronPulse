/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.UserProfile
import com.example.data.model.WeightConversion
import com.example.data.model.WeightUnit
import com.example.ui.components.athleteFieldColors
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OnAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.MainViewModel

@Composable
fun EditProfileDialog(
    userProfile: UserProfile,
    weightUnit: WeightUnit,
    markNameFullAsError: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    var nameInput by remember { mutableStateOf(userProfile.name) }
    var heightInput by remember { mutableStateOf(userProfile.heightCm.toInt().toString()) }
    var currentWeightInput by remember {
        mutableStateOf(
            WeightConversion.format(userProfile.currentWeightKg, weightUnit, withUnit = false)
        )
    }
    var targetWeightInput by remember {
        mutableStateOf(
            WeightConversion.format(userProfile.targetWeightKg, weightUnit, withUnit = false)
        )
    }
    var ageInput by remember { mutableStateOf(userProfile.age.toString()) }
    var levelInput by remember { mutableStateOf(userProfile.fitnessLevel) }

    // 31-002: no silent fallbacks. An unparseable or out-of-range field marks the field
    // in error and disables Save instead of quietly keeping the old value.
    val parsedHeight = heightInput.replace(',', '.').toDoubleOrNull()
    val heightValid = parsedHeight != null && parsedHeight.isFinite() && parsedHeight in 50.0..260.0
    val parsedAge = ageInput.toIntOrNull()
    val ageValid = parsedAge != null && parsedAge in 13..120
    val parsedCurrentKg = WeightConversion.parseToKg(currentWeightInput, weightUnit)
    val currentValid = parsedCurrentKg != null && parsedCurrentKg.isFinite() && parsedCurrentKg in 20.0..500.0
    val parsedTargetKg = WeightConversion.parseToKg(targetWeightInput, weightUnit)
    val targetValid = parsedTargetKg != null && parsedTargetKg.isFinite() && parsedTargetKg in 20.0..500.0
    val formValid = heightValid && ageValid && currentValid && targetValid

    IronPulseDialog(
        title = stringResource(R.string.profile_edit_title),
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.profile_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.profile_save_changes),
            role = IronDialogButtonRole.CONFIRM,
            enabled = formValid,
            onClick = {
                if (formValid) {
                    onSave(
                        userProfile.copy(
                            name = nameInput.trim().take(MainViewModel.MAX_NAME_LENGTH),
                            heightCm = parsedHeight!!,
                            currentWeightKg = parsedCurrentKg!!,
                            targetWeightKg = parsedTargetKg!!,
                            age = parsedAge!!,
                            fitnessLevel = levelInput,
                            preferredUnit = weightUnit.suffix
                        )
                    )
                }
            }
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { input ->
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
                            text = nameInput.length.toString() + "/" + MainViewModel.MAX_NAME_LENGTH,
                            color = TextMuted
                        )
                    },
                    isError = markNameFullAsError && nameInput.length >= MainViewModel.MAX_NAME_LENGTH,
                    colors = athleteFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = heightInput,
                        onValueChange = { heightInput = it },
                        label = { Text(stringResource(R.string.profile_height_label)) },
                        isError = !heightValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = athleteFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ageInput,
                        onValueChange = { ageInput = it },
                        label = { Text(stringResource(R.string.profile_age_label)) },
                        isError = !ageValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = athleteFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentWeightInput,
                        onValueChange = { currentWeightInput = it },
                        label = { Text(stringResource(R.string.profile_current_wt_label)) },
                        isError = !currentValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = athleteFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetWeightInput,
                        onValueChange = { targetWeightInput = it },
                        label = { Text(stringResource(R.string.profile_target_wt_label)) },
                        isError = !targetValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = athleteFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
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
                    storedLevels.forEachIndexed { index, level ->
                        FilterChip(
                            selected = levelInput == level,
                            onClick = { levelInput = level },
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
        }
    )
}
