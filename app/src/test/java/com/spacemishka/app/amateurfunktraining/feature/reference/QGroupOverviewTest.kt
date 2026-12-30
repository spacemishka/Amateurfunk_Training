package com.spacemishka.app.amateurfunktraining.feature.reference

import com.spacemishka.app.amateurfunktraining.core.model.QGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prüft die kompakte Q-Gruppen-Übersicht (Reihenfolge, Vollständigkeit, Kategorien). */
class QGroupOverviewTest {

    private fun gruppe(code: String, kategorie: String) = QGroup(
        code = code,
        frage = "Frage zu $code",
        antwort = "Antwort zu $code",
        bedeutung = "Bedeutung $code",
        kategorie = kategorie
    )

    @Test
    fun `Kategorien stehen in fachlicher Reihenfolge`() {
        val sections = QGroupOverview.sections(
            listOf(
                gruppe("QRS", "Telegrafie"),
                gruppe("QTH", "Station"),
                gruppe("QRG", "Technik"),
                gruppe("QRM", "Signal"),
                gruppe("QSL", "Betrieb")
            )
        )
        assertEquals(
            listOf("Betrieb", "Station", "Signal", "Technik", "Telegrafie"),
            sections.map { it.kategorie }
        )
    }

    @Test
    fun `innerhalb einer Kategorie wird alphabetisch nach Code sortiert`() {
        val sections = QGroupOverview.sections(
            listOf(
                gruppe("QSY", "Betrieb"),
                gruppe("QRL", "Betrieb"),
                gruppe("QSO", "Betrieb")
            )
        )
        assertEquals(listOf("QRL", "QSO", "QSY"), sections.single().entries.map { it.code })
    }

    @Test
    fun `unbekannte Kategorie haengt hinten an und nichts geht verloren`() {
        val eingabe = listOf(
            gruppe("QXX", "Notfunk"),
            gruppe("QSL", "Betrieb"),
            gruppe("QRG", "Technik")
        )
        val sections = QGroupOverview.sections(eingabe)
        assertEquals(listOf("Betrieb", "Technik", "Notfunk"), sections.map { it.kategorie })
        assertEquals(3, QGroupOverview.count(sections))
        assertEquals(
            eingabe.map { it.code }.sorted(),
            sections.flatMap { s -> s.entries.map { it.code } }.sorted()
        )
    }

    @Test
    fun `leere Eingabe ergibt keine Abschnitte`() {
        assertTrue(QGroupOverview.sections(emptyList()).isEmpty())
        assertEquals(0, QGroupOverview.count(emptyList()))
    }
}
