package com.spacemishka.app.amateurfunktraining.feature.practice.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionImageLayoutTest {

    @Test
    fun `breite Skizze wird nicht als hoch eingestuft`() {
        // NI102: 273x103 Verhaeltnis 0,38
        assertFalse(QuestionImageLayout.isTallImage(273, 103))
    }

    @Test
    fun `vier Schaltungen untereinander sind eine hohe Grafik`() {
        // NI103: 530x1311 Verhaeltnis 2,47 - darf nicht auf 260 dp gestaucht werden
        assertTrue(QuestionImageLayout.isTallImage(530, 1311))
    }

    @Test
    fun `quadratische Grafik bleibt in der Standarddarstellung`() {
        assertFalse(QuestionImageLayout.isTallImage(500, 500))
    }

    @Test
    fun `Schwelle liegt bei 1,20`() {
        assertFalse(QuestionImageLayout.isTallImage(100, 120))
        assertTrue(QuestionImageLayout.isTallImage(100, 121))
    }

    @Test
    fun `Kabeldaempfungsdiagramm laeuft ueber die volle Breite`() {
        // 958x1258 = 1.31: unter der alten Schwelle 1.35 gestaucht und damit unlesbar
        assertTrue(QuestionImageLayout.isTallImage(958, 1258))
    }

    @Test
    fun `ungueltige Groessen werden nicht als hoch behandelt`() {
        assertFalse(QuestionImageLayout.isTallImage(0, 0))
        assertFalse(QuestionImageLayout.isTallImage(-5, 500))
    }
}
