package com.spacemishka.app.amateurfunktraining.core.update

/**
 * Ein Abschnitt des Changelogs: die benutzerrelevanten Neuerungen einer Version.
 *
 * [version] erwartet das Schema "X.Y.Z" ohne "v"-Praefix, damit [WhatsNewManager]
 * sie mit der installierten Version vergleichen kann.
 */
data class ChangelogEntry(
    val version: String,
    val title: String,
    val features: List<String>
)

/**
 * Statische Changelog-Inhalte fuer den "Was ist neu"-Hinweis.
 *
 * Pro oeffentlichem Release ein Eintrag, abgeleitet aus der Release-Historie
 * (Git-Tags) und manuell gepflegt. Neuester Eintrag zuerst.
 *
 * Wartung: Bei jedem neuen Release hier einen Eintrag VORN anhaengen.
 * [WhatsNewManager] zeigt dem Nutzer danach die noch ungesehenen Aenderungen an.
 */
object AppChangelog {

    /** Neuester Eintrag zuerst. */
    val entries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "1.0.18",
            title = "Rechenaufgaben nachschlagen & eindeutige Formeln",
            features = listOf(
                "Neue Karte „Berechnungs-Erklärungen“ auf der Startseite: Sie öffnet die Fragensuche gleich gefiltert auf die 167 Rechenaufgaben. Dort klappst du eine Frage auf und liest die Lösung mit vorgerechneter Rechnung und Fallstricken in Ruhe nach — und startest von dort mit einem Tipp das Quiz. Denselben Filter findest du als Chip „🧮 Rechenaufgaben“ in der normalen Fragensuche.",
                "Formel-Antworten sind jetzt eindeutig: Bei acht Fragen (EB504–EB506, ED101, ED102, NB501–NB503) hatten Bruchstriche und Wurzelzeichen den PDF-Import nicht überstanden — dort steht jetzt „I = √(P / R); U = √(P · R)“ statt „I= P⋅R √ √ P R“.",
                "Zehnerpotenzen stehen jetzt hochgestellt („42 · 10⁻³ A“ statt „42 · 10-3 A“), und die mathematischen Sonderzeichen 𝑅, 𝜆, 𝐼 sind normale Buchstaben mit klarem Index (R1, U_BE, P_EIRP). Solche Fragen sind dadurch auch durchsuchbar.",
                "Fehlende Bauteilwerte ergänzt: Bei ED121 und ED123 fehlten im Fragetext die Angaben für C1, C2 und C3 — im Bild stand nur ein Textfetzen. Die Schaltbilder sind neu gerendert, und die Rechnung bei ED123 nennt jetzt die konkreten Werte.",
                "Erklärungen rechnen zu Ende: Bei den Oszillogramm-Fragen EB409, EB410, EB411 und EI302 steht der Einheitenschritt (1 / 12 µs = 0,0833 MHz = 83,3 kHz), und EK108 erklärt, woher die 30 in s = √(30 · EIRP) / E kommt."
            )
        ),
        ChangelogEntry(
            version = "1.0.17",
            title = "Update-Prüfung ohne Falsch-Alarm",
            features = listOf(
                "Der Hinweis auf eine neue Version erscheint nicht mehr, wenn du bereits die aktuelle Version installiert hast: Die Update-Prüfung prüft ihren Zwischenspeicher jetzt neu, statt einen veralteten Eintrag als frisches Update zu melden.",
                "Der Update-Hinweis bietet jetzt einen direkten APK-Download: Der Knopf lädt die Datei sofort vom Release herunter, ohne Umweg über die Release-Seite.",
                "Der Download liefert immer das passende APK für deine installierte Variante (Standard oder Vollversion). Der Link zur Release-Seite funktioniert wieder; zuvor konnte dort ein 404 erscheinen."
            )
        ),
        ChangelogEntry(
            version = "1.0.16",
            title = "Grafiken zoomen, Q-Gruppen auf einen Blick",
            features = listOf(
                "Grafiken lassen sich jetzt antippen und im Vollbild vergrößern: mit zwei Fingern zoomen, per Doppeltipp zwischen 1-fach und 2,5-fach wechseln, durch Ziehen verschieben. Dichte Diagramme wie das Kabeldämpfungsdiagramm (EG312–EG316) sind damit vollständig lesbar.",
                "Solche dichten Diagramme werden außerdem gleich in der Fragekarte über die volle Breite dargestellt statt auf 260 dp Höhe gestaucht, und das Kabeldämpfungsdiagramm wurde mit vierfacher Auflösung neu aus dem Prüfungs-PDF gerendert.",
                "Im Bereich Q-Codes steht ganz oben eine aufklappbare Übersicht aller 20 Q-Gruppen – Code und Bedeutung, nach Bereichen sortiert (Betrieb, Station, Signal, Technik, Telegrafie).",
                "Die Themenlexikon-Kachel auf der Startseite zeigt jetzt die tatsächliche Kartenzahl aus dem Katalog (81) statt eines fest eingetragenen Werts.",
                "Die Erklärungen zu den Oszilloskop-Fragen EB406 und EB411 erklären nun, wie man das Schirmbild abliest (Teilungen zählen, passende Achse wählen); die Themenkarte „Sinusförmige Signale & Wechselgrößen“ enthält dieselbe Anleitung."
            )
        ),
        ChangelogEntry(
            version = "1.0.15",
            title = "Grafiken vollständig",
            features = listOf(
                "Schaltbilder und Diagramme zeigen jetzt alle Beschriftungen: Anschlussnummern, Achsenwerte, Strompfeile und Bauteilnamen wurden am Bildrand abgeschnitten – zum Beispiel bei NC403, NE208, NB505, EB103 und EB309.",
                "Dafür werden die Grafiken neu aus dem Prüfungs-PDF gerendert; der Bildausschnitt ergibt sich jetzt aus dem tatsächlichen Inhalt statt aus der Zeichnungsliste des PDF, und der Fragetext bleibt außen vor."
            )
        ),
        ChangelogEntry(
            version = "1.0.14",
            title = "Schnellerer Update-Hinweis",
            features = listOf(
                "Der Hinweis auf eine neue Version erscheint jetzt spätestens eine Stunde nach der Veröffentlichung – vorher konnten bis zu 24 Stunden vergehen, weil der Update-Check nur einmal am Tag bei GitHub nachfragte.",
                "Release-APKs werden ab dieser Version mit dem festen Projektschlüssel signiert. Künftige Releases lassen sich damit direkt über die Vorgängerversion installieren; für den Wechsel von 1.0.13 auf 1.0.14 ist einmalig eine Neuinstallation nötig."
            )
        ),
        ChangelogEntry(
            version = "1.0.13",
            title = "Erklärungen für alle 1034 Fragen",
            features = listOf(
                "Alle 1034 Prüfungsfragen haben jetzt eine ausformulierte Erklärung: Rechenweg mit Zahlen, der physikalische oder rechtliche Zusammenhang und die typischen Fallstricke der falschen Antworten.",
                "Rechenaufgaben rechnen Schritt für Schritt vor – Formel, eingesetzte Werte, Ergebnis, dazu eine Gegenprobe.",
                "Bandgrenzen, Bandplan-Frequenzen, Leistungsgrenzen und Bandbreiten nennen ihre Quelle (AFuV Anlage 1, IARU-Region-1-Bandplan) und eine Merkhilfe wie die Wellenlängen-Kontrolle.",
                "Dazu Korrekturen: fehlende Schaltzeichen-Grafik bei NC301 ergänzt, hohe Fragengrafiken vollständig lesbar, passendere Themenkarten für Mobilbetrieb, Personenschutz, Transceiver-Bedienung und Erdung."
            )
        ),
        ChangelogEntry(
            version = "1.0.12",
            title = "Bandnamen & Übungsfortschritt",
            features = listOf(
                "Jeder Eintrag im AFuV-Frequenzplan zeigt jetzt den Bandnamen – zum Beispiel 13 cm für 2320–2450 MHz.",
                "Neue Band-Übersicht: zusammengefasste Anfangs- und Endfrequenz je Band – Fragen zu Bandgrenzen sind damit direkt beantwortbar.",
                "Übungsfortschritt übersteht App-Neustarts: Begonnene Themenblöcke werden an deiner Stelle fortgesetzt statt neu gemischt – mit „Neu starten“-Knopf für bewussten Neustart."
            )
        ),
        ChangelogEntry(
            version = "1.0.11",
            title = "Rufzeichenplan & Formelsammlung",
            features = listOf(
                "Neues Hilfsmittel: Der offizielle Rufzeichenplan (Amtsblatt-Verfügung 61/2024) mit allen Zuteilungsregeln – erscheint automatisch bei Rufzeichen-Fragen.",
                "Neues Hilfsmittel: Die komplette Formelsammlung mit 25 Formeln, Beispielrechnungen und Prüfungstipps – erscheint automatisch bei Rechenaufgaben.",
                "Im Fragenkatalog wird der passende Hilfsmittel-Tab jetzt auch für Technik- und Rufzeichen-Themen vorgeschlagen."
            )
        ),
        ChangelogEntry(
            version = "1.0.10",
            title = "Frequenzplan erweitert",
            features = listOf(
                "Im Frequenzplan siehst du jetzt die maximal belegte Bandbreite je Bereich (AFuV Anlage 1)."
            )
        ),
        ChangelogEntry(
            version = "1.0.9",
            title = "Stabilität",
            features = listOf(
                "Der aktuelle Bildschirm bleibt jetzt auch bei Drehung des Geräts erhalten."
            )
        ),
        ChangelogEntry(
            version = "1.0.8",
            title = "Hilfsmittel & Katalog-Pflege",
            features = listOf(
                "Neue Hilfsmittel: IARU-R1-Bandplan und AFuV-Frequenzplan kontextsensitiv im Fragenkatalog.",
                "Katalog-Pflege: abgeschnittene Antwortoptionen, Umlaute und weitere Fehler behoben.",
                "Neuer Hinweis-Dialog, sobald eine App-Version auf GitHub erschienen ist."
            )
        )
    )
}