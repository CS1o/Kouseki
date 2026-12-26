package io.github.cs1o.kouseki.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.cs1o.kouseki.gesture.TrailShape

/** Schein um den Schweif: Breite im Verhältnis zum Kern und Deckkraft, von außen nach innen. */
private val GLOW = listOf(
    4.0f to 0.03f, 3.5f to 0.03f, 3.0f to 0.04f, 2.6f to 0.05f, 2.2f to 0.06f, 1.85f to 0.08f, 1.55f to 0.11f, 1.3f to 0.16f,
)

/** Zeichnet eine Fingerspur wie im Logo: dünn und farbig am Anfang, breit und fast weiß am Finger. */
fun DrawScope.drawLightTrail(points: List<Offset>, color: Color) {
    if (points.size < 2) return
    val center = TrailShape.smooth(points, spacing = 3.dp.toPx())
    if (center.size < 2) return
    val start = center.first()
    val head = center.last()
    val halfWidth = 7.dp.toPx()

    fun gradient(from: Color, middle: Color, to: Color) = Brush.linearGradient(
        0f to from, 0.35f to middle, 1f to to,
        start = start, end = head,
    )

    val glowEnd = lerp(color, Color.White, 0.35f)
    for ((scale, alpha) in GLOW) {
        drawPath(
            ribbon(center, halfWidth * scale),
            gradient(color.copy(alpha = 0f), color.copy(alpha = alpha), glowEnd.copy(alpha = alpha)),
        )
    }
    // Leuchtpunkt unter dem Finger, hinter dem Kern, damit dieser hell bleibt
    val glowRadius = 32.dp.toPx()
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.9f),
            0.25f to lerp(color, Color.White, 0.6f).copy(alpha = 0.5f),
            1f to color.copy(alpha = 0f),
            center = head,
            radius = glowRadius,
        ),
        radius = glowRadius,
        center = head,
    )

    drawPath(
        ribbon(center, halfWidth),
        gradient(color.copy(alpha = 0.25f), lerp(color, Color.White, 0.15f), Color.White),
    )
    drawCircle(Color.White, radius = halfWidth * 1.18f, center = head)
}

private fun ribbon(center: List<Offset>, halfWidth: Float) = Path().apply {
    val outline = TrailShape.outline(center, halfWidth)
    if (outline.isEmpty()) return@apply
    moveTo(outline[0].x, outline[0].y)
    for (i in 1 until outline.size) lineTo(outline[i].x, outline[i].y)
    close()
}
