package com.spacemishka.app.amateurfunktraining.feature.practice.components

import androidx.compose.ui.geometry.Offset

/**
 * Rechenregeln der Bild-Vergrößerung (Vollbild-Ansicht der Fragengrafiken).
 *
 * Eigene Funktion statt Inline-Mathematik im Composable, damit die Grenzen testbar sind:
 * ein Zoom, der das Bild aus dem Rahmen schiebt oder auf 0 schrumpft, wäre ein Sackgassen-Zustand.
 */
object ImageZoom {

    /** Grunddarstellung: das Bild füllt den Rahmen genau aus. */
    const val MIN_SCALE = 1f

    /** Mehr als 6x bringt bei 200-dpi-Grafiken nichts mehr und macht das Ziehen unbrauchbar. */
    const val MAX_SCALE = 6f

    /** Doppeltipp schaltet zwischen Grunddarstellung und dieser Stufe um. */
    const val DOUBLE_TAP_SCALE = 2.5f

    fun clampScale(scale: Float): Float = scale.coerceIn(MIN_SCALE, MAX_SCALE)

    /**
     * Begrenzt die Verschiebung so, dass beim Ziehen kein leerer Rand entsteht:
     * zulässig ist höchstens der halbe Überstand des gezoomten Bildes je Richtung.
     */
    fun clampOffset(offset: Offset, scale: Float, viewportWidth: Float, viewportHeight: Float): Offset {
        if (scale <= MIN_SCALE) return Offset.Zero
        val maxX = (viewportWidth * (scale - 1f)) / 2f
        val maxY = (viewportHeight * (scale - 1f)) / 2f
        return Offset(
            offset.x.coerceIn(-maxX, maxX),
            offset.y.coerceIn(-maxY, maxY)
        )
    }

    /** Doppeltipp: aus der Grunddarstellung heraus zoomen, sonst zurück auf 1x. */
    fun nextScale(current: Float): Float =
        if (current > MIN_SCALE + 0.05f) MIN_SCALE else DOUBLE_TAP_SCALE
}
