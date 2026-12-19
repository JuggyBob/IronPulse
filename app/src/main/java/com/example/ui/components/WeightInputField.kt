package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.data.model.WeightConversion
import com.example.data.model.WeightUnit
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.OnAccent

/**
 * Weight input that speaks the athlete's unit.
 *
 * The value shown and typed is pounds or kilograms, whatever the athlete chose; what leaves this
 * field is always the stored kilograms. The text is kept locally so a number can be typed freely
 * ("2" on the way to "225") without the field reformatting itself mid keystroke.
 *
 * A number typed with an explicit unit ("225 lb") is honoured, so a weight copied from a program
 * written in the other system is never silently stored wrong.
 */
@Composable
fun WeightInputField(
    label: String,
    kgValue: Double,
    unit: WeightUnit,
    onKgChanged: (Double) -> Unit,
    modifier: Modifier = Modifier,
    labelColor: Color = TextMuted,
    placeholder: String = "0",
    testTag: String? = null,
    allowEmptyAsZero: Boolean = true
) {
    var text by remember(unit) {
        mutableStateOf(formatWeightText(kgValue, unit, allowEmptyAsZero))
    }
    // The kg last sent to (or synced from) the parent. A parent update echoing our own
    // onKgChanged must not reformat the text mid-typing; only a genuinely external change
    // (another control, a different loaded value) resyncs the field.
    var lastSyncedKg by remember(unit) { mutableStateOf(kgValue) }
    LaunchedEffect(kgValue, unit) {
        if (kgValue != lastSyncedKg) {
            lastSyncedKg = kgValue
            text = formatWeightText(kgValue, unit, allowEmptyAsZero)
        }
    }
    // Unparseable, non-finite or out-of-range text previously left the old parent value in place
    // with no signal that the visible text and the stored value disagreed.
    val parsedText = WeightConversion.parseToKg(text, unit)
    val inputInvalid = text.isNotBlank() && !isAcceptedWeight(parsedText)

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = labelColor
        )
        OutlinedTextField(
            value = text,
            onValueChange = { newValue ->
                text = newValue
                val parsed = WeightConversion.parseToKg(newValue, unit)
                if (parsed != null && isAcceptedWeight(parsed)) {
                    lastSyncedKg = parsed
                    onKgChanged(parsed)
                } else if (newValue.isBlank() && allowEmptyAsZero) {
                    lastSyncedKg = 0.0
                    onKgChanged(0.0)
                }
            },
            isError = inputInvalid,
            placeholder = { Text(placeholder, color = TextMuted) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkBg,
                unfocusedContainerColor = DarkBg,
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}

private fun formatWeightText(kgValue: Double, unit: WeightUnit, allowEmptyAsZero: Boolean): String =
    if (kgValue == 0.0 && allowEmptyAsZero) {
        ""
    } else {
        WeightConversion.format(kgValue, unit, decimals = 1, withUnit = false)
    }

/** parseToKg accepts pasted "NaN"/"Infinity" (NaN <= 0 is false), so finiteness and a sane cap
 * (the routine weight cap) are enforced here before anything reaches the parent. */
private fun isAcceptedWeight(kg: Double?): Boolean =
    kg != null && kg.isFinite() && kg <= MAX_INPUT_WEIGHT_KG

private const val MAX_INPUT_WEIGHT_KG = 1000.0
