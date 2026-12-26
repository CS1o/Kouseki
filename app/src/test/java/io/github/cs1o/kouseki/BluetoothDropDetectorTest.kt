package io.github.cs1o.kouseki

import io.github.cs1o.kouseki.system.BluetoothDropDetector
import io.github.cs1o.kouseki.system.BluetoothDropDetector.Change
import org.junit.Assert.assertEquals
import org.junit.Test

class BluetoothDropDetectorTest {

    private val detector = BluetoothDropDetector()

    @Test fun openedWithoutBluetoothStaysOpen() {
        detector.reset(connected = false)
        assertEquals(Change.NONE, detector.update(connected = false))
    }

    @Test fun disconnectIsReportedOnce() {
        detector.reset(connected = true)
        assertEquals(Change.LOST, detector.update(connected = false))
        assertEquals(Change.NONE, detector.update(connected = false))
    }

    @Test fun connectingAfterOpeningCounts() {
        detector.reset(connected = false)
        assertEquals(Change.CONNECTED, detector.update(connected = true))
        assertEquals(Change.LOST, detector.update(connected = false))
    }

    @Test fun reopeningAfterDisconnectStaysOpen() {
        detector.reset(connected = true)
        detector.reset(connected = false)
        assertEquals(Change.NONE, detector.update(connected = false))
    }
}
