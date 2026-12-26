package io.github.cs1o.kouseki.system

/**
 * Entscheidet, ob eine Bluetooth-Verbindung verloren ging. Es zählt nur der Wechsel von
 * verbunden zu getrennt: Wer die App ganz ohne Bluetooth öffnet, soll sie benutzen können.
 */
class BluetoothDropDetector {

    enum class Change { CONNECTED, LOST, NONE }

    private var wasConnected = false

    /** Beim Öffnen der App: Der jetzige Zustand ist der neue Ausgangspunkt. */
    fun reset(connected: Boolean) {
        wasConnected = connected
    }

    fun update(connected: Boolean): Change {
        val change = when {
            connected -> Change.CONNECTED
            wasConnected -> Change.LOST
            else -> Change.NONE
        }
        wasConnected = connected
        return change
    }
}
