package io.github.cs1o.kouseki

import androidx.compose.ui.geometry.Offset
import io.github.cs1o.kouseki.gesture.Gesture
import io.github.cs1o.kouseki.gesture.GestureRecognizer
import org.junit.Assert.assertEquals
import org.junit.Test

class GestureRecognizerTest {

    private val min = 200f

    /** Erzeugt einen Strich durch die angegebenen Eckpunkte mit Zwischenpunkten. */
    private fun stroke(corners: List<Offset>, steps: Int = 20): List<Offset> {
        val out = mutableListOf(corners.first())
        for (i in 1 until corners.size) {
            val a = corners[i - 1]
            val b = corners[i]
            for (s in 1..steps) {
                val f = s / steps.toFloat()
                out += Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
            }
        }
        return out
    }

    @Test fun lessThanIsPrevious() {
        val p = stroke(listOf(Offset(500f, 100f), Offset(250f, 300f), Offset(500f, 500f)))
        assertEquals(Gesture.PREVIOUS, GestureRecognizer.classifyChevron(p, min))
    }

    @Test fun lessThanDrawnUpwardsIsPrevious() {
        val p = stroke(listOf(Offset(500f, 500f), Offset(250f, 300f), Offset(500f, 100f)))
        assertEquals(Gesture.PREVIOUS, GestureRecognizer.classifyChevron(p, min))
    }

    @Test fun greaterThanIsNext() {
        val p = stroke(listOf(Offset(200f, 100f), Offset(450f, 300f), Offset(200f, 500f)))
        assertEquals(Gesture.NEXT, GestureRecognizer.classifyChevron(p, min))
    }

    @Test fun horizontalSwipeIsNone() {
        val p = stroke(listOf(Offset(100f, 300f), Offset(600f, 300f)))
        assertEquals(Gesture.NONE, GestureRecognizer.classifyChevron(p, min))
    }

    @Test fun verticalLineIsNone() {
        val p = stroke(listOf(Offset(300f, 100f), Offset(300f, 600f)))
        assertEquals(Gesture.NONE, GestureRecognizer.classifyChevron(p, min))
    }

    @Test fun tinyChevronIsNone() {
        val p = stroke(listOf(Offset(50f, 0f), Offset(20f, 30f), Offset(50f, 60f)))
        assertEquals(Gesture.NONE, GestureRecognizer.classifyChevron(p, min))
    }

    @Test fun twoFingerDownIsPlayPause() {
        val s = listOf(
            Offset(200f, 100f) to Offset(210f, 450f),
            Offset(350f, 120f) to Offset(345f, 470f),
        )
        assertEquals(Gesture.PLAY_PAUSE, GestureRecognizer.classifyMultiSwipe(s, min))
    }

    @Test fun twoFingerUpIsNone() {
        val s = listOf(
            Offset(200f, 450f) to Offset(210f, 100f),
            Offset(350f, 470f) to Offset(345f, 120f),
        )
        assertEquals(Gesture.NONE, GestureRecognizer.classifyMultiSwipe(s, min))
    }

    @Test fun twoFingerSidewaysIsNone() {
        val s = listOf(
            Offset(100f, 100f) to Offset(500f, 300f),
            Offset(100f, 200f) to Offset(500f, 400f),
        )
        assertEquals(Gesture.NONE, GestureRecognizer.classifyMultiSwipe(s, min))
    }
}
