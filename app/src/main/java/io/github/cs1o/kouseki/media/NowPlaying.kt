package io.github.cs1o.kouseki.media

/** Was gerade läuft. [progress] ist null, wenn der Player keine Länge meldet (z. B. Live-Radio). */
data class NowPlaying(val track: TrackInfo?, val progress: PlaybackProgress?)

/**
 * Abspielposition als Momentaufnahme. Player melden die Position nur bei Änderungen
 * (Play, Pause, Spulen, Titelwechsel); dazwischen wird sie mit [positionAt] hochgerechnet.
 */
data class PlaybackProgress(
    val durationMs: Long,
    val positionMs: Long,
    /** Zeitpunkt der Meldung, gemessen mit SystemClock.elapsedRealtime() */
    val updatedAtMs: Long,
    /** Abspielgeschwindigkeit, 0 = pausiert */
    val speed: Float,
) {
    fun positionAt(nowMs: Long): Long {
        val elapsed = (nowMs - updatedAtMs).coerceAtLeast(0L)
        return (positionMs + (elapsed * speed).toLong()).coerceIn(0L, durationMs)
    }
}

/** 215000 -> "3:35", 3725000 -> "1:02:05" */
fun formatPlaybackTime(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / 1000
    val h = total / 3600
    val m = total / 60 % 60
    val s = (total % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}
