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

    /** Ab diesem Verhaeltnis Hoehe/Breite gilt eine Grafik als "hoch". */
    const val TALL_ASPECT_THRESHOLD = 1.35f

    /**
     * true, wenn die Grafik hoeher als [TALL_ASPECT_THRESHOLD] mal so hoch wie breit ist
     * und daher nicht auf die Standard-Maximalhoehe gestaucht werden darf.
     */
    fun isTallImage(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        return height.toFloat() / width.toFloat() > TALL_ASPECT_THRESHOLD
    }
}
