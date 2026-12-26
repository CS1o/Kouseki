package io.github.cs1o.kouseki.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.cs1o.kouseki.media.PlaybackProgress
import io.github.cs1o.kouseki.media.formatPlaybackTime
import kotlinx.coroutines.delay

private const val TICK_MS = 500L

/**
 * Fortschrittsbalken mit gespielter Zeit links und Liedlänge rechts. Reine Anzeige, nicht antippbar.
 * Läuft auch bei Sprachen, die von rechts nach links geschrieben werden, von links nach rechts.
 */
@Composable
fun PlaybackBar(progress: PlaybackProgress, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Bar(progress, modifier) }
}

@Composable
private fun Bar(progress: PlaybackProgress, modifier: Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    // Läuft nur, solange die App sichtbar ist und die Musik spielt.
    LaunchedEffect(progress, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            now = SystemClock.elapsedRealtime()
            while (progress.speed != 0f) {
                delay(TICK_MS)
                now = SystemClock.elapsedRealtime()
            }
        }
    }

    val position = progress.positionAt(now)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(position.toFloat() / progress.durationMs)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TimeText(position)
            TimeText(progress.durationMs)
        }
    }
}

@Composable
private fun TimeText(ms: Long) {
    Text(
        formatPlaybackTime(ms),
        color = Color.White.copy(alpha = 0.85f),
        fontSize = 18.sp,
        style = TextStyle(shadow = textShadow, fontFeatureSettings = "tnum"),
        modifier = Modifier.padding(horizontal = 2.dp),
    )
}
