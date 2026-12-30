package com.spacemishka.app.amateurfunktraining.feature.practice.components

/**
 * Layout-Entscheidungen fuer Fragengrafiken.
 *
 * Hintergrund: Fragengrafiken mit grafischen Antwortoptionen (z. B. NI103 mit vier
 * Schaltungen untereinander) sind deutlich hoeher als breit. Werden sie wie breite
 * Skizzen auf eine feste Maximalhoehe gestaucht, bleibt von der Schaltung nichts
 * Lesbares uebrig. Solche Grafiken werden deshalb im Original-Seitenverhaeltnis
 * ueber die volle Breite dargestellt; der umgebende Fragentext ist scrollbar.
 */
object QuestionImageLayout {

    /**
     * Ab diesem Verhaeltnis Hoehe/Breite gilt eine Grafik als "hoch".
     *
     * Frueher 1.35 — damit fielen dichte Diagramme knapp darunter durch und wurden auf 260 dp
     * Hoehe gestaucht (z. B. diagramm_kabeldaempfung.png mit 958x1258 = 1.31: nur noch ~200 dp
     * breit, Achsenwerte und Kurvenbeschriftungen unlesbar). 1.20 nimmt genau diese Faelle mit
     * (EG404, ED103, Kabeldaempfungsdiagramm) und laesst die 165 breiten Skizzen unveraendert.
     */
    const val TALL_ASPECT_THRESHOLD = 1.20f

    /**
     * true, wenn die Grafik hoeher als [TALL_ASPECT_THRESHOLD] mal so hoch wie breit ist
     * und daher nicht auf die Standard-Maximalhoehe gestaucht werden darf.
     */
    fun isTallImage(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        return height.toFloat() / width.toFloat() > TALL_ASPECT_THRESHOLD
    }
}
