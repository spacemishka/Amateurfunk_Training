package com.spacemishka.app.amateurfunktraining.feature.practice.components

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Grenzen der Vollbild-Vergrößerung: kein Zoom unter 1x, kein Rand beim Ziehen. */
class ImageZoomTest {

    @Test
    fun `Zoom bleibt zwischen 1x und 6x`() {
        assertEquals(ImageZoom.MIN_SCALE, ImageZoom.clampScale(0.2f))
        assertEquals(ImageZoom.MAX_SCALE, ImageZoom.clampScale(40f))
        assertEquals(3f, ImageZoom.clampScale(3f))
    }

    @Test
    fun `in der Grunddarstellung wird nicht verschoben`() {
        assertEquals(Offset.Zero, ImageZoom.clampOffset(Offset(120f, -80f), 1f, 1000f, 2000f))
    }

    @Test
    fun `Verschiebung ist auf den halben Ueberstand begrenzt`() {
        // 2x Zoom auf 1000x2000: Ueberstand 1000x2000 -> hoechstens 500x1000 je Richtung
        assertEquals(Offset(500f, -1000f), ImageZoom.clampOffset(Offset(900f, -4000f), 2f, 1000f, 2000f))
        assertEquals(Offset(-250f, 400f), ImageZoom.clampOffset(Offset(-250f, 400f), 2f, 1000f, 2000f))
    }

    @Test
    fun `Doppeltipp zoomt aus der Grunddarstellung und wieder zurueck`() {
        assertEquals(ImageZoom.DOUBLE_TAP_SCALE, ImageZoom.nextScale(1f), 0.001f)
        assertEquals(ImageZoom.MIN_SCALE, ImageZoom.nextScale(ImageZoom.DOUBLE_TAP_SCALE), 0.001f)
        assertTrue(ImageZoom.DOUBLE_TAP_SCALE > ImageZoom.MIN_SCALE)
    }
}
