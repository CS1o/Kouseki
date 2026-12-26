package io.github.cs1o.kouseki.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect

data class TrackInfo(val title: String, val artist: String?)

/**
 * Titelanzeige OHNE Medienzugriff (Rückfallebene zu [rememberNowPlaying]).
 *
 * Viele Player verschicken bei jedem Titelwechsel einen öffentlichen System-Broadcast
 * (ursprünglich für Scrobbler wie Last.fm gedacht). Diesen hören wir mit, solange die App
 * sichtbar ist. Es werden keine Benachrichtigungen gelesen und keine fremden APIs genutzt.
 *
 * Einschränkung: Nur Player, die solche Broadcasts senden, liefern einen Titel.
 * Spotify sendet sie erst, wenn in Spotify unter Einstellungen „Device Broadcast Status“
 * (Geräte-Broadcast-Status) aktiviert ist.
 */
object TrackBroadcasts {

    private val ACTIONS = listOf(
        // AOSP-Standard, von vielen lokalen Playern genutzt
        "com.android.music.metachanged",
        "com.android.music.playstatechanged",
        // Spotify (nur mit "Device Broadcast Status")
        "com.spotify.music.metadatachanged",
        // Hersteller-Player
        "com.sec.android.app.music.metachanged",
        "com.samsung.sec.android.MusicPlayer.metachanged",
        "com.miui.player.metachanged",
        "com.htc.music.metachanged",
        "com.sonyericsson.music.metachanged",
        "com.lge.music.metachanged",
        "com.oppo.music.service.meta_changed",
        // weitere verbreitete Player
        "com.amazon.mp3.metachanged",
        "com.andrew.apollo.metachanged",
        "org.lineageos.eleven.metachanged",
        "com.maxmpz.audioplayer.TRACK_CHANGED", // Poweramp
        "fm.last.android.metachanged",
    )

    fun filter() = IntentFilter().apply { ACTIONS.forEach(::addAction) }

    /** Liest Titel/Interpret aus den üblichen Extras; Texte werden gekürzt (fremde Eingabe). */
    fun parse(intent: Intent): TrackInfo? {
        val extras: Bundle = intent.extras ?: return null
        // Poweramp legt die Daten in ein Unter-Bundle "track"
        @Suppress("DEPRECATION")
        val source = (extras.get("track") as? Bundle) ?: extras
        val title = source.anyString("track", "title", "TITLE") ?: return null
        val artist = source.anyString("artist", "ARTIST")
        return TrackInfo(title.cleanTrackText(), artist?.cleanTrackText())
    }

    @Suppress("DEPRECATION")
    private fun Bundle.anyString(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { (get(it) as? CharSequence)?.toString()?.takeIf(String::isNotBlank) }
}

/** Titel und Interpret stammen aus fremden Apps und werden deshalb gekürzt. */
internal fun String.cleanTrackText() = trim().take(200)

/**
 * Liefert den zuletzt gemeldeten Titel, solange die App sichtbar ist.
 *
 * Beim Verlassen wird er verworfen: Im Hintergrund kommen Titelwechsel nicht zuverlässig an,
 * nach der Rückkehr stünde sonst ein veralteter Titel da.
 */
@Composable
fun rememberBroadcastTrack(enabled: Boolean): TrackInfo? {
    val context = LocalContext.current
    var track by remember { mutableStateOf<TrackInfo?>(null) }

    LifecycleStartEffect(context, enabled) {
        track = null
        if (!enabled) return@LifecycleStartEffect onStopOrDispose { }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                // Manche Player hinterlassen "klebende" Broadcasts mit einem alten Titel.
                if (isInitialStickyBroadcast) return
                TrackBroadcasts.parse(intent)?.let { track = it }
            }
        }
        // EXPORTED ist nötig, weil die Broadcasts von anderen Apps kommen. Der Receiver
        // zeigt die Daten nur an – er löst keine Aktionen aus.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, TrackBroadcasts.filter(), Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, TrackBroadcasts.filter())
        }
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    return track
}
