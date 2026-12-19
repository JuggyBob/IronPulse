package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.FireRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.components.dialogs.IronMessageDialog

/**
 * Single dialog used by every Gemini powered feature (AI coach chat, routine generator,
 * AI parser, custom routine prompt and the Progress tab monthly summary) when the AI cannot be
 * reached: missing API key, rejected key, rate limit or network error.
 *
 * The app never falls back to mocked AI content, so this is the only feedback the user gets.
 */
@Composable
fun AiUnavailableDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    IronMessageDialog(
        title = title,
        message = message,
        buttonText = stringResource(R.string.ai_error_dialog_confirm),
        buttonTestTag = "close_ai_unavailable_button",
        onDismiss = onDismiss,
        icon = Icons.Default.ErrorOutline,
        iconTint = FireRed,
        modifier = Modifier.testTag("ai_unavailable_dialog"),
        descriptionTestTag = "ai_unavailable_message"
    )
}
