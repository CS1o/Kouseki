package io.github.cs1o.kouseki.media

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Steuert die gerade aktive Musik-App (Spotify, YouTube Music, lokale Player, Radio-Apps …)
 * über System-Medientasten – genau wie eine Bluetooth-Fernbedienung oder Kopfhörer-Tasten.
 *
 * Benötigt KEINE Berechtigung und keinen Benachrichtigungszugriff.
 */
class MediaControl(context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)

    fun next() = sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)

    fun previous() = sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    /** @return true = spielt jetzt (vermutlich), false = pausiert */
    fun playPause(): Boolean {
        val wasPlaying = audioManager.isMusicActive
        sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        return !wasPlaying
    }

    private fun sendMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }
}
