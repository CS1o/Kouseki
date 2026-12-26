package de.swipedrive

import de.swipedrive.system.BluetoothDropDetector
import de.swipedrive.system.BluetoothDropDetector.Change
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
