package io.github.cs1o.kouseki.gesture

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.hypot

enum class Gesture { PREVIOUS, NEXT, PLAY_PAUSE, NONE }

/**
 * Erkennt die Steuergesten:
 *  - "<" mit einem Finger  -> PREVIOUS
 *  - ">" mit einem Finger  -> NEXT
 *  - Wisch nach unten mit zwei (oder mehr) Fingern -> PLAY_PAUSE
 *
 * Die Erkennung ist bewusst tolerant, weil sie während der Fahrt "blind" ausgeführt wird.
 * [minSize] ist die Mindestgröße einer Geste in Pixeln.
 */
object GestureRecognizer {

    fun classifyChevron(points: List<Offset>, minSize: Float): Gesture {
        if (points.size < 5) return Gesture.NONE

        val start = points.first()
        val end = points.last()
        val chordX = end.x - start.x
        val chordY = end.y - start.y
        val chordLen = hypot(chordX, chordY)

        // Die beiden Enden eines "<" / ">" liegen übereinander (mehr vertikal als horizontal versetzt).
        if (abs(chordY) < minSize * 0.5f) return Gesture.NONE
        if (abs(chordX) > abs(chordY)) return Gesture.NONE

        // Spitze = Punkt mit größtem Abstand zur Verbindungslinie Start -> Ende.
        var apexIndex = -1
        var apexDist = 0f
        for (i in points.indices) {
            val p = points[i]
            val d = abs(chordX * (p.y - start.y) - chordY * (p.x - start.x)) / chordLen
            if (d > apexDist) {
                apexDist = d
                apexIndex = i
            }
        }
        if (apexIndex < 0) return Gesture.NONE

        // Spitze muss etwa in der Mitte des Strichs liegen – zeitlich und räumlich.
        val indexFraction = apexIndex.toFloat() / (points.size - 1)
        if (indexFraction !in 0.15f..0.85f) return Gesture.NONE

        val apex = points[apexIndex]
        val t = (apex.y - start.y) / chordY
        if (t !in 0.15f..0.85f) return Gesture.NONE

        // Horizontale Tiefe der Spitze relativ zur Verbindungslinie.
        val lineXAtApex = start.x + chordX * t
        val depth = apex.x - lineXAtApex
        if (abs(depth) < minSize * 0.35f) return Gesture.NONE

        return if (depth < 0) Gesture.PREVIOUS else Gesture.NEXT
    }

    /** [strokes] = Start- und Endposition je Finger. */
    fun classifyMultiSwipe(strokes: List<Pair<Offset, Offset>>, minSize: Float): Gesture {
        if (strokes.size < 2) return Gesture.NONE
        val dys = strokes.map { (s, e) -> e.y - s.y }
        val dxs = strokes.map { (s, e) -> e.x - s.x }
        val avgDy = dys.average().toFloat()
        val avgDx = dxs.average().toFloat()

        if (avgDy < minSize) return Gesture.NONE
        if (avgDy < abs(avgDx) * 1.5f) return Gesture.NONE
        if (dys.any { it < minSize * 0.4f }) return Gesture.NONE
        return Gesture.PLAY_PAUSE
    }
}
