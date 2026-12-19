/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * The single visual shell every IronPulse popup card is built on: close icon top-right
 * (where the dialog is dismissible), title, optional description, optional rich content,
 * then a left/right pair of filled pastel buttons (full card width between them, well
 * spaced) and an optional full-width third button underneath. Individual dialogs live in
 * their own files in this package and only supply text, buttons and callbacks — behaviour
 * and state stay with the caller, exactly as before the extraction.
 */
enum class IronDialogButtonRole { CONFIRM, DESTRUCTIVE, NEUTRAL, ACCENT }

data class IronDialogButton(
    val text: String,
    val onClick: () -> Unit,
    val role: IronDialogButtonRole = IronDialogButtonRole.NEUTRAL,
    val icon: ImageVector? = null,
    val testTag: String? = null,
    val enabled: Boolean = true
)

private data class IronDialogRoleColors(val container: Color, val outline: Color, val ink: Color)

private fun ironDialogRoleColors(role: IronDialogButtonRole): IronDialogRoleColors = when (role) {
    IronDialogButtonRole.CONFIRM -> IronDialogRoleColors(Color(0xFFA9DFC0), Color(0xFF5FBF8F), Color(0xFF10301F))
    IronDialogButtonRole.DESTRUCTIVE -> IronDialogRoleColors(Color(0xFFF3B1B1), Color(0xFFDE7A7A), Color(0xFF331212))
    IronDialogButtonRole.NEUTRAL -> IronDialogRoleColors(Color(0xFFC2D2DE), Color(0xFF8FA9BC), Color(0xFF18262F))
    IronDialogButtonRole.ACCENT -> IronDialogRoleColors(Color(0xFFA5DCEB), Color(0xFF5FB3CC), Color(0xFF0F2E38))
}

@Composable
fun IronPulseDialog(
    title: String,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleTestTag: String? = null,
    description: String? = null,
    descriptionTestTag: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = ElectricCyan,
    closeContentDescription: String? = null,
    closeTestTag: String? = null,
    showCloseButton: Boolean = onDismiss != null,
    leftButton: IronDialogButton? = null,
    rightButton: IronDialogButton? = null,
    bottomButton: IronDialogButton? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = onDismiss != null,
            dismissOnClickOutside = onDismiss != null
        )
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DarkSurface,
            border = BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(iconTint.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            modifier = if (titleTestTag != null) Modifier.testTag(titleTestTag) else Modifier
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (showCloseButton && onDismiss != null) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .then(if (closeTestTag != null) Modifier.testTag(closeTestTag) else Modifier)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = closeContentDescription,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                if (description != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        modifier = if (descriptionTestTag != null) Modifier.testTag(descriptionTestTag) else Modifier
                    )
                }
                if (content != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    content()
                }
                if (leftButton != null || rightButton != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (leftButton != null) {
                            IronDialogButtonView(button = leftButton, modifier = Modifier.weight(1f))
                        }
                        if (rightButton != null) {
                            IronDialogButtonView(button = rightButton, modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (bottomButton != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    IronDialogButtonView(button = bottomButton, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
internal fun IronDialogButtonView(button: IronDialogButton, modifier: Modifier = Modifier) {
    val colors = ironDialogRoleColors(button.role)
    Button(
        onClick = button.onClick,
        enabled = button.enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, colors.outline),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.container,
            contentColor = colors.ink,
            disabledContainerColor = colors.container.copy(alpha = 0.45f),
            disabledContentColor = colors.ink.copy(alpha = 0.65f)
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier
            .height(48.dp)
            .then(if (button.testTag != null) Modifier.testTag(button.testTag) else Modifier)
    ) {
        if (button.icon != null) {
            Icon(imageVector = button.icon!!, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = button.text,
            fontWeight = FontWeight.Bold,
            // Long labels must stay fully readable in a half-width button instead of
            // ellipsizing ("Continue Wor...", "Save & Compl..."): shrink as they grow.
            fontSize = when {
                button.text.length >= 16 -> 12.sp
                button.text.length >= 13 -> 13.sp
                else -> 15.sp
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Standard two-choice confirmation: optional neutral left button, coloured right button. */
@Composable
fun IronConfirmDialog(
    title: String,
    description: String? = null,
    onConfirm: () -> Unit,
    confirmText: String,
    confirmRole: IronDialogButtonRole = IronDialogButtonRole.CONFIRM,
    confirmTestTag: String? = null,
    cancelText: String? = null,
    onCancel: (() -> Unit)? = null,
    cancelTestTag: String? = null,
    onDismiss: (() -> Unit)? = onCancel,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = ElectricCyan,
    subtitle: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    IronPulseDialog(
        title = title,
        onDismiss = onDismiss,
        modifier = modifier,
        subtitle = subtitle,
        description = description,
        icon = icon,
        iconTint = iconTint,
        leftButton = if (cancelText != null && onCancel != null) {
            IronDialogButton(text = cancelText, role = IronDialogButtonRole.NEUTRAL, testTag = cancelTestTag, onClick = onCancel)
        } else {
            null
        },
        rightButton = IronDialogButton(
            text = confirmText,
            role = confirmRole,
            testTag = confirmTestTag,
            onClick = onConfirm
        ),
        content = content
    )
}

/** Single-message popup with one full-width action button (and the close icon). */
@Composable
fun IronMessageDialog(
    title: String,
    message: String,
    buttonText: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = ElectricCyan,
    buttonRole: IronDialogButtonRole = IronDialogButtonRole.ACCENT,
    buttonTestTag: String? = null,
    descriptionTestTag: String? = null,
    titleTestTag: String? = null
) {
    IronPulseDialog(
        title = title,
        titleTestTag = titleTestTag,
        onDismiss = onDismiss,
        modifier = modifier,
        description = message,
        descriptionTestTag = descriptionTestTag,
        icon = icon,
        iconTint = iconTint,
        rightButton = IronDialogButton(
            text = buttonText,
            role = buttonRole,
            testTag = buttonTestTag,
            onClick = onDismiss
        )
    )
}
