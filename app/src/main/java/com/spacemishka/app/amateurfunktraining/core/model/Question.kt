package com.spacemishka.app.amateurfunktraining.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class QuestionDto(
    @SerialName("id")
    val id: String,
    @SerialName("kategorie")
    val kategorie: String,
    @SerialName("topic_id")
    val topicId: String,
    @SerialName("frage_text")
    val frageText: String,
    @SerialName("antworten")
    val antworten: List<String>,
    @SerialName("richtige_antwort")
    val richtigeAntwort: Int,
    @SerialName("erklaerung")
    val erklaerung: String,
    @SerialName("bild_svg")
    val bildSvg: String? = null
) {
    fun toDomain(): Question {
        return Question(
            id = id,
            category = Category.fromKey(kategorie),
            topicId = topicId,
            text = frageText,
            answers = antworten,
            correctAnswerIndex = richtigeAntwort,
            explanation = erklaerung,
            imageSvg = bildSvg
        )
    }
}

data class Question(
    val id: String,
    val category: Category,
    val topicId: String,
    val text: String,
    val answers: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String,
    val imageSvg: String? = null
) {
    /**
     * True nur wenn die Erklaerung inhaltlichen Wert hat. Die Mehrheit des Katalogs
     * enthaelt im Feld erklaerung nur einen Platzhalter-Satz, der die Loesung
     * wiederholt — fuer diese Fragen wird die Erklaerung-Box bewusst ausgeblendet.
     */
    val hasSubstantiveExplanation: Boolean
        get() = explanation.isNotBlank() &&
            !explanation.startsWith(PLACEHOLDER_EXPLANATION_PREFIX)

    /**
     * True fuer echte Rechenaufgaben. Diese tragen im Feld erklaerung einen
     * "Rechnung:"-Abschnitt mit der durchgerechneten Loesung samt Fallstricken.
     */
    val isCalculationProblem: Boolean
        get() = explanation.contains("Rechnung:")

    companion object {
        const val PLACEHOLDER_EXPLANATION_PREFIX = "Offizielle BNetzA-Prüfungsfrage"
    }
}
