package io.github.cs1o.kouseki.gesture

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.max

private const val MAX_TRAIL_POINTS = 1000

/** Bewusst länger als der System-Standard (~500 ms), damit es beim Fahren nicht versehentlich auslöst. */
private const val LONG_PRESS_MS = 800L

/** Ein "Tipp" darf höchstens so lange dauern. */
private const val TAP_MAX_MS = 250L

/**
 * Verfolgt Touch-Eingaben auf der ganzen Fläche und meldet:
 *  - [onTrail]: aktuelle Spuren, eine Liste von Punkten pro Finger
 *  - [onGesture]: erkannte Geste nach dem Loslassen, plus ob die Bewegung groß genug war,
 *    um als (gescheiterter) Gestenversuch zu gelten
 *  - [onLongPress]: ein Finger wurde [LONG_PRESS_MS] lang ruhig gehalten
 *  - [onDoubleTap]: zwei kurze Tipps kurz hintereinander an ungefähr derselben Stelle
 */
fun Modifier.mediaGestures(
    minSizePx: Float,
    onTrail: (List<List<Offset>>) -> Unit,
    onGesture: (gesture: Gesture, wasAttempt: Boolean) -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
): Modifier = pointerInput(minSizePx) {
    // Zustand über einzelne Berührungen hinweg (für den Doppeltipp)
    var lastTapUptime = -1L
    var lastTapPos = Offset.Zero

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val paths = LinkedHashMap<PointerId, ArrayList<Offset>>()
        paths[down.id] = arrayListOf(down.position)
        val starts = HashMap<PointerId, Offset>().apply { put(down.id, down.position) }
        val lasts = HashMap<PointerId, Offset>().apply { put(down.id, down.position) }
        var maxPointers = 1
        var movedBeyondSlop = false
        var longPressed = false
        val longPressDeadline = down.uptimeMillis + LONG_PRESS_MS
        var lastUptime = down.uptimeMillis

        fun emitTrails() = onTrail(paths.values.map { it.toList() })
        emitTrails()

        while (true) {
            val canStillLongPress = !longPressed && !movedBeyondSlop && maxPointers == 1
            val event: PointerEvent? = if (canStillLongPress) {
                withTimeoutOrNull(max(1L, longPressDeadline - lastUptime)) { awaitPointerEvent() }
            } else {
                awaitPointerEvent()
            }

            if (event == null) {
                // Finger lange genug ruhig gehalten -> Einstellungen öffnen, Rest der Berührung ignorieren
                longPressed = true
                onTrail(emptyList())
                onLongPress()
                continue
            }

            var changed = false
            for (c in event.changes) {
                if (c.pressed && c.id !in starts) {
                    starts[c.id] = c.position
                    paths[c.id] = arrayListOf(c.position)
                    changed = true
                }
                if (c.id in starts) {
                    lasts[c.id] = c.position
                    val path = paths.getValue(c.id)
                    if (path.size < MAX_TRAIL_POINTS && (c.position - path.last()).getDistance() >= 2f) {
                        path.add(c.position)
                        changed = true
                    }
                    if ((c.position - starts.getValue(c.id)).getDistance() > viewConfiguration.touchSlop) {
                        movedBeyondSlop = true
                    }
                }
                lastUptime = max(lastUptime, c.uptimeMillis)
                c.consume()
            }
            maxPointers = max(maxPointers, event.changes.count { it.pressed })

            if (!longPressed && changed) emitTrails()

            if (event.changes.none { it.pressed }) break
        }

        if (longPressed) {
            lastTapUptime = -1L
            return@awaitEachGesture
        }

        // Kurzer, ruhiger Ein-Finger-Tipp -> evtl. zweiter Tipp eines Doppeltipps
        val isTap = maxPointers == 1 && !movedBeyondSlop && lastUptime - down.uptimeMillis <= TAP_MAX_MS
        if (isTap) {
            val isSecondTap = lastTapUptime >= 0 &&
                down.uptimeMillis - lastTapUptime <= viewConfiguration.doubleTapTimeoutMillis &&
                (down.position - lastTapPos).getDistance() <= viewConfiguration.touchSlop * 4
            if (isSecondTap) {
                lastTapUptime = -1L
                onTrail(emptyList())
                onDoubleTap()
            } else {
                lastTapUptime = lastUptime
                lastTapPos = down.position
            }
            onGesture(Gesture.NONE, false)
            return@awaitEachGesture
        }
        lastTapUptime = -1L

        val gesture = if (maxPointers >= 2) {
            GestureRecognizer.classifyMultiSwipe(
                starts.keys.map { id -> starts.getValue(id) to lasts.getValue(id) },
                minSizePx,
            )
        } else {
            GestureRecognizer.classifyChevron(paths.getValue(down.id), minSizePx)
        }

        val wasAttempt = if (maxPointers >= 2) {
            starts.keys.any { (lasts.getValue(it) - starts.getValue(it)).getDistance() > minSizePx * 0.5f }
        } else {
            val p = paths.getValue(down.id)
            val spanX = p.maxOf { it.x } - p.minOf { it.x }
            val spanY = p.maxOf { it.y } - p.minOf { it.y }
            max(spanX, spanY) > minSizePx * 0.8f
        }
        onGesture(gesture, wasAttempt)
    }
}
