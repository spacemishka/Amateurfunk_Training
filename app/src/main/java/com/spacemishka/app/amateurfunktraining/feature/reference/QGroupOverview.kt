package com.spacemishka.app.amateurfunktraining.feature.reference

import com.spacemishka.app.amateurfunktraining.core.model.QGroup

/** Ein Abschnitt der Q-Gruppen-Übersicht: eine Kategorie mit ihren Q-Gruppen. */
data class QGroupSection(
    val kategorie: String,
    val entries: List<QGroup>
)

/**
 * Baut die kompakte Übersicht über alle Q-Gruppen: nach Kategorie gruppiert, innerhalb der
 * Kategorie alphabetisch nach Q-Code. Eigene Funktion statt Inline-Logik im Composable, damit
 * Reihenfolge und Vollständigkeit testbar sind (die Übersicht darf keine Gruppe verlieren).
 */
object QGroupOverview {

    /** Fachlich sinnvolle Reihenfolge der Kategorien; unbekannte Kategorien hängen hinten an. */
    private val REIHENFOLGE = listOf("Betrieb", "Station", "Signal", "Technik", "Telegrafie")

    fun sections(qGroups: List<QGroup>): List<QGroupSection> {
        val nachKategorie = qGroups.groupBy { it.kategorie }
        val bekannt = REIHENFOLGE.filter { nachKategorie.containsKey(it) }
        val weitere = nachKategorie.keys.filterNot { it in REIHENFOLGE }.sorted()
        return (bekannt + weitere).map { kategorie ->
            QGroupSection(
                kategorie = kategorie,
                entries = nachKategorie.getValue(kategorie).sortedBy { it.code }
            )
        }
    }

    /** Anzahl aller Gruppen in der Übersicht (für die Kopfzeile „alle N Q-Gruppen"). */
    fun count(sections: List<QGroupSection>): Int = sections.sumOf { it.entries.size }
}
