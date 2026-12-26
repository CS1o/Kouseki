package io.github.cs1o.kouseki.media

import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOf

/**
 * Laufender Titel samt Position.
 *
 * Mit Medienzugriff ([hasAccess]) wird der Player direkt gefragt: sofort beim Öffnen und bei jeder
 * Rückkehr in die App. Ohne Zugriff bleibt nur das Mithören von Broadcasts, dann ist der Titel
 * erst ab dem nächsten Titelwechsel bekannt und eine Position gibt es nicht.
 */
@Composable
fun rememberNowPlaying(enabled: Boolean, hasAccess: Boolean): NowPlaying? {
    val context = LocalContext.current
    val sessions = remember(context, enabled, hasAccess) {
        if (enabled && hasAccess) nowPlayingFlow(context.applicationContext) else flowOf(null)
    }
    // Sammelt nur, solange die App sichtbar ist, und fragt danach neu ab.
    val fromSession by sessions.collectAsStateWithLifecycle(initialValue = null)
    val fromBroadcast = rememberBroadcastTrack(enabled = enabled && !hasAccess)

    return if (hasAccess) fromSession else fromBroadcast?.let { NowPlaying(it, progress = null) }
}

/** Meldet sofort den aktuellen Stand und danach jede Änderung. Muss im Main-Thread gesammelt werden. */
private fun nowPlayingFlow(context: Context): Flow<NowPlaying?> = callbackFlow {
    val manager = context.getSystemService(MediaSessionManager::class.java)
    val component = MediaAccess.component(context)
    val handler = Handler(Looper.getMainLooper())
    var controllers = emptyList<MediaController>()

    fun publish() {
        trySend(controllers.mostRelevant()?.toNowPlaying())
    }

    val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
    }

    fun watch(active: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(callback) }
        controllers = active
        controllers.forEach { it.registerCallback(callback, handler) }
        publish()
    }

    val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { watch(it.orEmpty()) }

    try {
        manager.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
        watch(manager.getActiveSessions(component))
    } catch (_: SecurityException) {
        // Zugriff wurde gerade entzogen
        trySend(null)
    }

    awaitClose {
        manager.removeOnActiveSessionsChangedListener(sessionsListener)
        controllers.forEach { it.unregisterCallback(callback) }
    }
}.conflate()

/** Der spielende Player, sonst der zuletzt aktive (das System sortiert die Liste nach Priorität). */
private fun List<MediaController>.mostRelevant(): MediaController? =
    firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        ?: firstOrNull { it.metadata?.toTrackInfo() != null }

private fun MediaController.toNowPlaying(): NowPlaying {
    val metadata = metadata
    return NowPlaying(metadata?.toTrackInfo(), progressOf(metadata, playbackState))
}

private fun MediaMetadata.toTrackInfo(): TrackInfo? {
    val title = text(MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: return null
    val artist = text(
        MediaMetadata.METADATA_KEY_ARTIST,
        MediaMetadata.METADATA_KEY_ALBUM_ARTIST,
        MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,
    )
    return TrackInfo(title, artist)
}

private fun MediaMetadata.text(vararg keys: String): String? =
    keys.firstNotNullOfOrNull { getText(it)?.toString()?.cleanTrackText()?.takeIf(String::isNotBlank) }

private fun progressOf(metadata: MediaMetadata?, state: PlaybackState?): PlaybackProgress? {
    val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    if (duration <= 0L || state == null || state.position < 0L) return null
    return PlaybackProgress(
        durationMs = duration,
        positionMs = state.position,
        updatedAtMs = state.lastPositionUpdateTime,
        speed = if (state.state == PlaybackState.STATE_PLAYING) state.playbackSpeed else 0f,
    )
}
