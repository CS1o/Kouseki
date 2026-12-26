package io.github.cs1o.kouseki.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import io.github.cs1o.kouseki.settings.AppSettings

/** Kurze Aussetzer der Verbindung sollen die App nicht schließen. */
private const val GRACE_VISIBLE_MS = 5000L

/**
 * Im Hintergrund kürzer, aber nicht 0: Friert Android die App ein, kommt die Meldung erst beim
 * nächsten Öffnen an. onStart bricht das Schließen dann rechtzeitig ab.
 */
private const val GRACE_BACKGROUND_MS = 1500L

/**
 * Schließt die App je nach Einstellung, wenn
 *  - das Handy gesperrt wird bzw. der Bildschirm ausgeht
 *  - die Bluetooth-Audioverbindung (Autoradio, Lautsprecher, Kopfhörer) abbricht
 *
 * Bluetooth wird über die Audio-Ausgänge des Systems beobachtet. Das braucht keine Berechtigung,
 * und Uhren oder andere Geräte ohne Musikwiedergabe stören nicht.
 */
class AutoCloser(
    private val activity: ComponentActivity,
    private val settings: () -> AppSettings,
) : DefaultLifecycleObserver {

    private val audioManager = activity.getSystemService(AudioManager::class.java)
    private val powerManager = activity.getSystemService(PowerManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val bluetooth = BluetoothDropDetector()
    private var visible = false
    private var closePending = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Ist der Bildschirm längst wieder an, kam die Meldung verspätet an -> ignorieren.
            if (settings().closeOnLock && !powerManager.isInteractive) close()
        }
    }

    private val audioDevices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = onDevicesChanged()
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = onDevicesChanged()
    }

    private val closeAfterDrop = Runnable {
        closePending = false
        if (settings().closeOnBluetoothLost && !isBluetoothAudioConnected()) close()
    }

    override fun onCreate(owner: LifecycleOwner) {
        ContextCompat.registerReceiver(
            activity, screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        audioManager.registerAudioDeviceCallback(audioDevices, handler)
    }

    override fun onStart(owner: LifecycleOwner) {
        visible = true
        cancelPendingClose()
        bluetooth.reset(isBluetoothAudioConnected())
    }

    override fun onStop(owner: LifecycleOwner) {
        visible = false
        if (closePending) scheduleClose()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        cancelPendingClose()
        audioManager.unregisterAudioDeviceCallback(audioDevices)
        activity.unregisterReceiver(screenReceiver)
    }

    private fun onDevicesChanged() {
        when (bluetooth.update(isBluetoothAudioConnected())) {
            BluetoothDropDetector.Change.CONNECTED -> cancelPendingClose()
            BluetoothDropDetector.Change.LOST -> scheduleClose()
            BluetoothDropDetector.Change.NONE -> Unit
        }
    }

    private fun scheduleClose() {
        cancelPendingClose()
        closePending = true
        handler.postDelayed(closeAfterDrop, if (visible) GRACE_VISIBLE_MS else GRACE_BACKGROUND_MS)
    }

    private fun cancelPendingClose() {
        closePending = false
        handler.removeCallbacks(closeAfterDrop)
    }

    private fun isBluetoothAudioConnected(): Boolean =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
            // Die BLE-Typen gibt es erst ab Android 12/13; ältere Versionen melden sie einfach nie.
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }

    /** Beendet die App und entfernt sie aus der Übersicht. Die Musik selbst läuft weiter. */
    private fun close() {
        if (!activity.isFinishing) activity.finishAndRemoveTask()
    }
}
