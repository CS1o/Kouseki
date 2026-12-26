package io.github.cs1o.kouseki

import io.github.cs1o.kouseki.media.PlaybackProgress
import io.github.cs1o.kouseki.media.formatPlaybackTime
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackProgressTest {

    private val playing = PlaybackProgress(durationMs = 200_000, positionMs = 30_000, updatedAtMs = 1_000, speed = 1f)

    @Test fun advancesWhilePlaying() = assertEquals(35_000L, playing.positionAt(6_000))

    @Test fun respectsSpeed() = assertEquals(40_000L, playing.copy(speed = 2f).positionAt(6_000))

    @Test fun standsStillWhilePaused() = assertEquals(30_000L, playing.copy(speed = 0f).positionAt(60_000))

    @Test fun neverExceedsDuration() = assertEquals(200_000L, playing.positionAt(10_000_000))

    @Test fun ignoresClockBeforeUpdate() = assertEquals(30_000L, playing.positionAt(0))

    @Test fun formatsTimes() {
        assertEquals("0:00", formatPlaybackTime(0))
        assertEquals("0:09", formatPlaybackTime(9_999))
        assertEquals("3:35", formatPlaybackTime(215_000))
        assertEquals("1:02:05", formatPlaybackTime(3_725_000))
        assertEquals("0:00", formatPlaybackTime(-5))
    }
}
