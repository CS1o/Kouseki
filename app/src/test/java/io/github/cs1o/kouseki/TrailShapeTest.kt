package io.github.cs1o.kouseki

import androidx.compose.ui.geometry.Offset
import io.github.cs1o.kouseki.gesture.TrailShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrailShapeTest {

    private val line = List(21) { Offset(100f, it * 20f) }

    @Test fun keepsStartAndFinger() {
        val smooth = TrailShape.smooth(line, spacing = 10f)
        assertEquals(line.first(), smooth.first())
        assertEquals(line.last(), smooth.last())
    }

    @Test fun limitsThePoints() {
        val long = List(1000) { Offset(it * 5f, if (it % 2 == 0) 0f else 40f) }
        assertTrue(TrailShape.smooth(long, spacing = 1f).size <= 141)
    }

    @Test fun growsTowardsTheFinger() {
        val center = TrailShape.smooth(line, spacing = 10f)
        val outline = TrailShape.outline(center, halfWidth = 10f)
        val startWidth = (outline.first() - outline.last()).getDistance()
        val headWidth = (outline[center.lastIndex] - outline[outline.size - center.size]).getDistance()
        assertEquals(2f, startWidth, 0.01f)
        assertEquals(20f, headWidth, 0.01f)
    }

    @Test fun endsRoundAroundTheFinger() {
        val center = TrailShape.smooth(line, spacing = 10f)
        val outline = TrailShape.outline(center, halfWidth = 10f)
        val cap = outline.subList(center.size, outline.size - center.size)
        assertTrue(cap.all { it.y > center.last().y })
        assertTrue(cap.all { kotlin.math.abs((it - center.last()).getDistance() - 10f) < 0.01f })
    }

    @Test fun survivesRepeatedPoints() {
        val same = List(5) { Offset(10f, 10f) }
        assertTrue(TrailShape.outline(TrailShape.smooth(same, spacing = 5f), halfWidth = 10f).isEmpty())
    }

    @Test fun survivesTurningBack() {
        val back = line + line.asReversed()
        val outline = TrailShape.outline(TrailShape.smooth(back, spacing = 10f), halfWidth = 10f)
        assertTrue(outline.all { it.x.isFinite() && it.y.isFinite() })
    }
}
