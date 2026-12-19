/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Shared Material Expressive 3 treatment for counters and determinate progress bars.
 *
 * Normal mode animates the value (tweened bar / plain text). Expressive mode pops counter
 * text changes with a spring scale+fade and draws the dot-snake bar from the Settings
 * preview, so every counter/bar in the app moves the same way when the athlete enables it.
 */
@Composable
fun AnimatedCounterText(
    text: String,
    expressive: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    if (!expressive) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = style,
            textAlign = textAlign ?: TextAlign.Start,
            maxLines = maxLines,
            overflow = overflow
        )
        return
    }
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        transitionSpec = {
            (scaleIn(
                initialScale = 0.7f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(tween(160))) togetherWith
                (scaleOut(targetScale = 0.7f, animationSpec = tween(120)) + fadeOut(tween(120))) using
                SizeTransform(clip = false)
        },
        label = "expressive_counter_pop"
    ) { value ->
        Text(
            text = value,
            color = color,
            style = style,
            textAlign = textAlign ?: TextAlign.Start,
            maxLines = maxLines,
            overflow = overflow
        )
    }
}

/** Determinate progress bar: tweened Material bar normally, dot-snake when expressive is on. */
@Composable
fun ExpressiveProgressBar(
    progress: Float,
    expressive: Boolean,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "expressive_progress_bar"
    )
    if (!expressive) {
        LinearProgressIndicator(
            progress = { animated },
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(height / 2)),
            color = color,
            trackColor = trackColor
        )
        return
    }
    val transition = rememberInfiniteTransition(label = "expressive_snake")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "expressive_snake_phase"
    )
    val canvasHeight = if (height > 10.dp) height else 10.dp
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(canvasHeight)
    ) {
        val dot = 1.6.dp.toPx()
        val baseY = size.height / 2f
        var x = 0f
        while (x <= size.width) {
            val filled = x <= size.width * animated
            val y = baseY + sin(
                (x / size.width * 5f * PI.toFloat()) + phase * 2f * PI.toFloat()
            ) * (size.height * 0.28f)
            drawCircle(
                color = if (filled) color else trackColor.copy(alpha = 0.65f),
                radius = dot,
                center = androidx.compose.ui.geometry.Offset(x, y)
            )
            x += dot * 2.4f
        }
    }
}
