package io.github.cs1o.kouseki.gesture

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/** Reine Rechnung für den Schweif: aus Berührungspunkten wird ein Band, das zum Finger hin breiter wird. */
object TrailShape {

    private const val MAX_POINTS = 140
    private const val CAP_STEPS = 10

    /** Gleichmäßig verteilte, geglättete Punkte. Anfang und Ende bleiben genau, wo der Finger war. */
    fun smooth(points: List<Offset>, spacing: Float): List<Offset> {
        if (points.size < 2) return points
        val even = resample(points, spacing)
        if (even.size < 3) return even
        var current = even
        repeat(8) {
            val previous = current
            current = List(previous.size) { i ->
                if (i == 0 || i == previous.lastIndex) previous[i]
                else (previous[i - 1] + previous[i] * 2f + previous[i + 1]) / 4f
            }
        }
        return current
    }

    private fun resample(points: List<Offset>, spacing: Float): List<Offset> {
        val lengths = FloatArray(points.size)
        for (i in 1 until points.size) lengths[i] = lengths[i - 1] + (points[i] - points[i - 1]).getDistance()
        val total = lengths.last()
        if (total <= 0f) return listOf(points.first())
        val steps = (total / spacing).toInt().coerceIn(1, MAX_POINTS)
        var j = 0
        return List(steps + 1) { k ->
            if (k == steps) return@List points.last()
            val distance = total * k / steps
            while (j < points.size - 2 && lengths[j + 1] < distance) j++
            val part = lengths[j + 1] - lengths[j]
            val f = if (part > 0f) (distance - lengths[j]) / part else 0f
            points[j] + (points[j + 1] - points[j]) * f
        }
    }

    /** Halbe Breite an der Stelle [t] (0 = Anfang, 1 = Finger) als Anteil der vollen Breite, wie im Logo. */
    fun taper(t: Float): Float = 0.10f + 0.90f * t.coerceIn(0f, 1f).pow(0.8f)

    /** Umriss des Bands: die eine Seite entlang, im Halbkreis um den Finger, die andere zurück. */
    fun outline(center: List<Offset>, halfWidth: Float): List<Offset> {
        if (center.size < 2) return emptyList()
        val left = ArrayList<Offset>(center.size)
        val right = ArrayList<Offset>(center.size)
        for (i in center.indices) {
            val direction = center[minOf(i + 1, center.lastIndex)] - center[maxOf(i - 1, 0)]
            val length = hypot(direction.x, direction.y)
            // Kehrt der Finger genau um, gibt es keine Richtung: Punkt auslassen.
            if (length < 0.01f) continue
            val normal = Offset(-direction.y / length, direction.x / length)
            val w = halfWidth * taper(i / center.lastIndex.toFloat())
            left += center[i] + normal * w
            right += center[i] - normal * w
        }
        if (left.isEmpty()) return emptyList()
        val head = center.last()
        val radius = left.last() - head
        val cap = List(CAP_STEPS - 1) { i ->
            val angle = -PI.toFloat() * (i + 1) / CAP_STEPS
            val (s, c) = sin(angle) to cos(angle)
            head + Offset(radius.x * c - radius.y * s, radius.x * s + radius.y * c)
        }
        return left + cap + right.asReversed()
    }
}
