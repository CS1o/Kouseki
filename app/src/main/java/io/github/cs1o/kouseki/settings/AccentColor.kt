package io.github.cs1o.kouseki.settings

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import io.github.cs1o.kouseki.R

/** Farben für Schweif, Balken und Bedienelemente. Alle hell genug für schwarze Schrift darauf. */
enum class AccentColor(val color: Color, @param:StringRes val label: Int) {
    /** Die Farbe des Logos */
    BLUE(Color(0xFF38B6FF), R.string.color_blue),
    TURQUOISE(Color(0xFF2EE6C8), R.string.color_turquoise),
    GREEN(Color(0xFF5BE35B), R.string.color_green),
    YELLOW(Color(0xFFFFD23F), R.string.color_yellow),
    ORANGE(Color(0xFFFF9838), R.string.color_orange),
    RED(Color(0xFFFF5A5A), R.string.color_red),
    PINK(Color(0xFFFF6BC1), R.string.color_pink),
    PURPLE(Color(0xFFB48CFF), R.string.color_purple),
    WHITE(Color(0xFFE6EDF5), R.string.color_white),
}
