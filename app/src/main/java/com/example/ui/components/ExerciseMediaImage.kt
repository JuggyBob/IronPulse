package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import com.example.R
import com.example.data.model.ExerciseMedia
import com.example.util.IronPulseApp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * Builds the video player for a picked exercise video.
 *
 * Separate from [ExerciseGif] so the @UnstableApi opt-in covers exactly the two Media3
 * members that need it (controllerAutoShow and setShutterBackgroundColor) rather than the
 * whole screen. A @OptIn on the composable would not reach inside the AndroidView factory
 * lambda, so the usage lives here instead.
 */
// @OptIn satisfies the Kotlin compiler, which treats @UnstableApi as a hard error.
// @Suppress satisfies lint, whose UnsafeOptInUsageError check does not recognise the
// @OptIn on this declaration and would report the same usage twice.
@OptIn(androidx.media3.common.util.UnstableApi::class)
@Suppress("UnsafeOptInUsageError")
private fun makeVideoPlayerView(context: Context, uri: String, onError: () -> Unit): PlayerView {
    val player = ExoPlayer.Builder(context).build().apply {
        setMediaItem(MediaItem.fromUri(uri))
        repeatMode = ExoPlayer.REPEAT_MODE_ONE
        playWhenReady = true
        addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) { onError() }
        })
        prepare()
    }
    return PlayerView(context).apply {
        this.player = player
        useController = true
        // The app draws its own controls and chrome around this block.
        controllerAutoShow = false
        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
    }
}

/**
 * The animation for an exercise.
 *
 * Three sources, in order of preference (see [ExerciseMedia.resolve]):
 *  - a video the athlete picked from their own gallery, which is the exact variation they perform,
 *  - a still image they picked,
 *  - the dataset GIF, streamed and cached (see [com.example.util.IronPulseApp]).
 *
 * Nothing is bundled in the apk.
 *
 * @param autoplay when false the media stays on a play affordance until tapped, which is what the
 * "Autoplay exercise demos" setting drives. Dataset GIFs can be paused by Coil alone; a picked video
 * has to be stopped and rebuilt, because ExoPlayer does not idle mid playback on its own.
 */
@Composable
fun ExerciseGif(
    localUri: String,
    localIsVideo: Boolean,
    mediaPath: String,
    autoplay: Boolean,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    showAttribution: Boolean = true,
    cornerRadius: Int = 12
) {
    val source = ExerciseMedia.resolve(localUri, localIsVideo, mediaPath)
    // Keyed by autoplay as well as source: when a covering editor has taken over (the detail
    // dialog passes autoplay = false then), playback must stop instead of continuing behind it.
    var started by remember(source, autoplay) { mutableStateOf(autoplay) }
    val videoUri = localUri.trim()
    var videoError by remember(videoUri) { mutableStateOf(false) }
    var videoRetry by remember(videoUri) { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(Color.Black.copy(alpha = 0.25f))
            .testTag("exercise_gif"),
        contentAlignment = Alignment.Center
    ) {
        val model = ExerciseMedia.model(localUri, localIsVideo, mediaPath)

        when {
            model == null -> ExerciseGifPlaceholder(modifier = Modifier.fillMaxSize())

            // A picked video has to be played by a real video player: Coil will decode its first
            // frame but has no way to advance through it.
            source == ExerciseMedia.Source.LOCAL_VIDEO && started -> {
                if (videoError) {
                    // A broken or deleted file used to leave a dead black box with no way back;
                    // tapping retries the player for the current uri.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                videoError = false
                                videoRetry++
                            }
                            .testTag("exercise_local_video_error"),
                        contentAlignment = Alignment.Center
                    ) {
                        ExerciseGifUnavailable(modifier = Modifier.fillMaxSize())
                    }
                } else {
                // Keyed by uri so replacing the attachment rebuilds the player with the new
                // MediaItem instead of leaving the old video playing. No update block forces
                // playWhenReady, so a pause made with the player controls survives recomposition.
                key(videoUri, videoRetry) {
                AndroidView(
                    factory = { context -> makeVideoPlayerView(context, videoUri) { videoError = true } },
                    onRelease = { view ->
                        // Released with the composable, otherwise the decoder keeps the file handle
                        // and the audio focus after the dialog is dismissed.
                        view.player?.release()
                        view.player = null
                    },
                    modifier = Modifier.fillMaxSize().testTag("exercise_local_video")
                )
                }
                }
            }

            source == ExerciseMedia.Source.LOCAL_VIDEO -> PlayOverlay(
                label = stringResource(R.string.common_play_your_video),
                modifier = Modifier.clickableSurface { started = true }
            )

            started -> {
                // Coil renders animated GIFs and WebP through the decoder registered in
                // IronPulseApp; without it these would show a single still frame.
                SubcomposeAsyncImage(
                    model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                        .data(model)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build(),
                    contentDescription = stringResource(R.string.common_exercise_animation_desc),
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize(),
                    filterQuality = FilterQuality.Low,
                    loading = { ExerciseGifLoading(modifier = Modifier.fillMaxSize()) },
                    error = { ExerciseGifUnavailable(modifier = Modifier.fillMaxSize()) }
                )
            }

            else -> PlayOverlay(
                label = stringResource(R.string.common_play),
                modifier = Modifier.clickableSurface { started = true }
            )
        }

        if (showAttribution && ExerciseMedia.needsAttribution(localUri, localIsVideo, mediaPath)) {
            // The credit sits on a full width scrim rather than floating over the animation: the
            // dataset's frames are mostly light, so bare light text disappears into them.
            Text(
                text = ExerciseMedia.ATTRIBUTION,
                style = MaterialTheme.typography.labelSmall,
                color = TextWhite,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("exercise_gif_attribution")
            )
        }
    }
}

/**
 * The tap target that starts a paused demo. It covers the whole media block rather than being a small
 * button, because the whole point is "tap the animation to make it move".
 */
@Composable
private fun PlayOverlay(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.PlayCircleFilled,
                contentDescription = null,
                tint = TextWhite.copy(alpha = 0.92f),
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextWhite,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

private fun Modifier.clickableSurface(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

/**
 * A compact media slot for an exercise list row.
 *
 * Square by default so rows stay uniform whether or not an exercise has media, and it takes the
 * caller's size when one is given. It deliberately carries no attribution and no play affordance:
 * a 56dp row has no room for either, and the row's own tap opens the detail, which does have both.
 */
@Composable
fun ExerciseGifThumbnail(
    localUri: String,
    localIsVideo: Boolean,
    mediaPath: String,
    modifier: Modifier = Modifier
) {
    val source = ExerciseMedia.resolve(localUri, localIsVideo, mediaPath)
    val thumbnail = ExerciseMedia.thumbnailModel(localUri, localIsVideo, mediaPath)

    Box(
        modifier = modifier
            .size(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ElectricCyan.copy(alpha = 0.05f))
            .testTag("exercise_gif_thumbnail"),
        contentAlignment = Alignment.Center
    ) {
        if (thumbnail != null) {
            // The list uses the dataset's static JPG, not the animation. Downloading a 124 KB GIF
            // to paint a 56dp row made the first scroll after a fresh install wait on hundreds of
            // image requests; the matching 180x180 JPG is about 8.8 KB. The animated GIF remains
            // the detail-view media.
            SubcomposeAsyncImage(
                model = thumbnail,
                imageLoader = IronPulseApp.stillFrames(LocalContext.current.applicationContext),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                filterQuality = FilterQuality.Low,
                loading = { ExerciseGifLoading(modifier = Modifier.fillMaxSize(), pulse = false) },
                error = { ExerciseGifThumbnailError(modifier = Modifier.fillMaxSize()) }
            )
        }

        if (source == ExerciseMedia.Source.LOCAL_VIDEO) {
            // The one badge this block has room for: a video cannot be previewed as a still frame.
            Icon(
                imageVector = Icons.Default.PlayCircle,
                contentDescription = null,
                tint = TextWhite,
                modifier = Modifier
                    .size(22.dp)
                    .align(Alignment.Center)
            )
        } else if (thumbnail == null) {
            // Never fetch anything: the path is blank, so there is no request to make.
            ExerciseGifLoading(modifier = Modifier.fillMaxSize(), pulse = false)
        }
    }
}

/**
 * Shown for exercises with no media at all: the user's own exercises with nothing attached, and the
 * curated weighted-calisthenics additions the dataset does not cover.
 */
@Composable
private fun ExerciseGifPlaceholder(modifier: Modifier = Modifier) {
    val pulse = pulseAlpha()

    Box(
        modifier = modifier.background(ElectricCyan.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = ElectricCyan.copy(alpha = pulse),
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = stringResource(R.string.common_no_animation),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * While media downloads. A static shimmer rather than a spinner, because the block is already
 * sized: the point is only to say something is arriving, not to imply progress.
 */
@Composable
private fun ExerciseGifLoading(
    modifier: Modifier = Modifier,
    pulse: Boolean = true
) {
    val pulseValue = if (pulse) pulseAlpha() else 0.6f
    Box(
        modifier = modifier.background(ElectricCyan.copy(alpha = 0.04f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = stringResource(R.string.common_loading_animation),
            tint = ElectricCyan.copy(alpha = pulseValue * 0.6f),
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Failed thumbnail: distinct from the loading state, without text that cannot fit a 56dp row. */
@Composable
private fun ExerciseGifThumbnailError(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(ElectricCyan.copy(alpha = 0.05f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.CloudOff,
            contentDescription = stringResource(R.string.common_could_not_load_animation),
            tint = TextMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

/** Shown when a media download failed, so the athlete is told rather than left with a blank block. */
@Composable
private fun ExerciseGifUnavailable(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(ElectricCyan.copy(alpha = 0.05f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = stringResource(R.string.common_could_not_load_animation),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** Shared slow pulse for the placeholder and loading states. */
@Composable
private fun pulseAlpha(min: Float = 0.45f, max: Float = 0.8f): Float {
    val transition = rememberInfiniteTransition(label = "mediaPulse")
    val value by transition.animateFloat(
        initialValue = min,
        targetValue = max,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mediaAlpha"
    )
    return value
}
