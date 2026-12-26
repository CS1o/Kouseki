package io.github.cs1o.kouseki.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cs1o.kouseki.R
import io.github.cs1o.kouseki.gesture.Gesture
import io.github.cs1o.kouseki.gesture.mediaGestures
import io.github.cs1o.kouseki.media.MediaControl
import io.github.cs1o.kouseki.media.rememberMediaAccess
import io.github.cs1o.kouseki.media.rememberNowPlaying
import io.github.cs1o.kouseki.settings.AppSettings
import io.github.cs1o.kouseki.settings.SettingsStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Feedback(val icon: ImageVector, @param:StringRes val label: Int)

internal val textShadow = Shadow(Color.Black, Offset(0f, 2f), blurRadius = 8f)

@Composable
fun ControlScreen(
    settings: AppSettings,
    store: SettingsStore,
    media: MediaControl,
    onOpenSettings: () -> Unit,
    onDoubleTap: () -> Unit,
) {
    val view = LocalView.current
    val minSizePx = with(LocalDensity.current) { 90.dp.toPx() }
    val scope = rememberCoroutineScope()
    // Der Gesten-Handler lebt länger als eine Recomposition -> immer aktuelle Einstellungen lesen.
    val currentSettings by rememberUpdatedState(settings)
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)

    // Eine Spur pro Finger (bei Play/Pause also zwei Striche)
    var trails by remember { mutableStateOf(emptyList<List<Offset>>()) }
    val trailAlpha = remember { Animatable(1f) }
    var fadeJob by remember { mutableStateOf<Job?>(null) }

    var feedback by remember { mutableStateOf<Feedback?>(null) }
    var lastFeedback by remember { mutableStateOf<Feedback?>(null) }
    var feedbackKey by remember { mutableIntStateOf(0) }

    val hasMediaAccess = rememberMediaAccess()
    val wantsNowPlaying = settings.showTrackInfo || settings.showProgress
    val nowPlaying = rememberNowPlaying(enabled = wantsNowPlaying, hasAccess = hasMediaAccess)
    val track = nowPlaying?.track.takeIf { settings.showTrackInfo }
    val progress = nowPlaying?.progress.takeIf { settings.showProgress }

    LaunchedEffect(feedbackKey) {
        if (feedback != null) {
            delay(900)
            feedback = null
        }
    }

    fun haptic(success: Boolean) {
        val constant = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                if (success) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT
            else -> HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    fun handle(gesture: Gesture, wasAttempt: Boolean) {
        val fb = when (gesture) {
            Gesture.PREVIOUS -> { media.previous(); Feedback(Icons.Rounded.SkipPrevious, R.string.previous) }
            Gesture.NEXT -> { media.next(); Feedback(Icons.Rounded.SkipNext, R.string.next) }
            Gesture.PLAY_PAUSE -> {
                when (media.playPause()) {
                    false -> Feedback(Icons.Rounded.Pause, R.string.pause)
                    else -> Feedback(Icons.Rounded.PlayArrow, R.string.play)
                }
            }
            Gesture.NONE -> null
        }
        if (fb != null) {
            haptic(true)
            feedback = fb
            lastFeedback = fb
            feedbackKey++
        } else if (wasAttempt) {
            haptic(false)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .mediaGestures(
                minSizePx = minSizePx,
                onTrail = { paths ->
                    fadeJob?.cancel()
                    if (trailAlpha.value != 1f || trailAlpha.isRunning) scope.launch { trailAlpha.snapTo(1f) }
                    trails = paths
                },
                onGesture = { gesture, wasAttempt ->
                    handle(gesture, wasAttempt)
                    fadeJob = scope.launch {
                        trailAlpha.animateTo(0f, tween(350))
                        trails = emptyList()
                    }
                },
                onLongPress = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    currentOnOpenSettings()
                },
                onDoubleTap = { currentOnDoubleTap() },
            ),
    ) {
        AppBackground(settings, store.imageFile)

        // Wischspur
        if (settings.showTrail && trails.any { it.size > 1 }) {
            Canvas(Modifier.fillMaxSize().alpha(trailAlpha.value)) {
                val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                for (trail in trails) {
                    if (trail.size < 2) continue
                    val path = Path().apply {
                        moveTo(trail.first().x, trail.first().y)
                        for (i in 1 until trail.size) lineTo(trail[i].x, trail[i].y)
                    }
                    drawPath(path = path, color = Color(0xFF4FC3F7).copy(alpha = 0.75f), style = stroke)
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
        ) {
            // Aktueller Titel
            track?.let { t ->
                Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 56.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        t.title,
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = textShadow),
                    )
                    if (!t.artist.isNullOrBlank()) {
                        Text(
                            t.artist,
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = textShadow),
                        )
                    }
                }
            }

            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Gesten-Hinweis (Einstellungen sind unsichtbar und öffnen sich per langem Drücken)
                if (settings.showHints) {
                    Text(
                        stringResource(R.string.hint_gestures) +
                            if (wantsNowPlaying && !hasMediaAccess) "\n" + stringResource(R.string.hint_media_access) else "",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        style = TextStyle(shadow = textShadow),
                    )
                }
                progress?.let { PlaybackBar(it) }
            }
        }

        // Großes Bestätigungs-Symbol nach einer erkannten Geste
        AnimatedVisibility(
            visible = feedback != null,
            enter = fadeIn(tween(120)) + scaleIn(tween(160), initialScale = 0.6f),
            exit = fadeOut(tween(300)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            lastFeedback?.let { fb ->
                Column(
                    Modifier
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        .padding(36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(fb.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(140.dp))
                    Text(stringResource(fb.label), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
