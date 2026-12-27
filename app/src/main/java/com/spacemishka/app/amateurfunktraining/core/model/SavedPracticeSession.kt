package com.spacemishka.app.amateurfunktraining.core.model

import kotlinx.serialization.Serializable

/**
 * Persistierter Schnappschuss einer laufenden Uebungssession.
 *
 * Der Fortschritt pro Frage (Leitner-Box, Fehlerzaehler, Lesezeichen) liegt
 * bereits in SQLite; nur die Session selbst — welche Fragen in welcher Reihen
 *folge, bis zu welchem Index, mit welchem Zwischenstand — leb bisher nur im
 * ViewModel und war bei einem App-Neustart (z. B. `adb install -r`) verloren.
 *
 * @param modeKey Stabiler Schluessel des Uebungsmodus (siehe PracticeMode.sessionKey),
 *   damit eine gespeicherte Session nur fuer denselben Themenblock fortgesetzt wird.
 * @param questionIds Fragen-IDs in Session-Reihenfolge (nach Mischung).
 * @param currentIndex Index der gerade angezeigten Frage.
 * @param selectedAnswerIndex Wiederherzustellende Antwortauswahl (falls schon beantwortet).
 * @param isAnswerConfirmed true, wenn die aktuelle Frage bereits beantwortet/bestaetigt wurde.
 * @param isCorrect Richtigkeit der bestaetigten Antwort (null bei offener Frage).
 */
@Serializable
data class SavedPracticeSession(
    val modeKey: String,
    val questionIds: List<String>,
    val currentIndex: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val selectedAnswerIndex: Int? = null,
    val isAnswerConfirmed: Boolean = false,
    val isCorrect: Boolean? = null,
    val savedAt: Long = 0L
)