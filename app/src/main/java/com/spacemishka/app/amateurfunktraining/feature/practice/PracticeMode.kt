package com.spacemishka.app.amateurfunktraining.feature.practice

import com.spacemishka.app.amateurfunktraining.core.model.Category

sealed interface PracticeMode {
    val title: String

    /**
     * Stabiler Schluessel fuer die Session-Persistenz: Eine gespeicherte
     * Uebungssession wird nur fuer denselben Themenblock/Modus fortgesetzt.
     * Dynamische Sätze (Pruefungsfehler, Suche) fuehren ihren Inhalt im
     * Schluessel, damit verschiedene Laeufe sich nicht verwechseln.
     */
    val sessionKey: String
        get() = when (this) {
            is CategoryMode -> "CATEGORY:${category.idKey}"
            is DueLeitner -> "DUE_LEITNER"
            is Bookmarks -> "BOOKMARKS"
            is ProblemQuestions -> "PROBLEM_QUESTIONS"
            is CalculationProblems -> "CALCULATION_PROBLEMS"
            is ExamMistakes -> "EXAM_MISTAKES:${questionIds.hashCode()}"
            is TopicQuestions -> "TOPIC:$topicId"
            is SearchResults -> "SEARCH:$query"
        }

    data class CategoryMode(val category: Category) : PracticeMode {
        override val title: String = category.displayName
    }

    data object DueLeitner : PracticeMode {
        override val title: String = "Fällige Wiederholungen"
    }

    data object Bookmarks : PracticeMode {
        override val title: String = "Lesezeichen"
    }

    data object ProblemQuestions : PracticeMode {
        override val title: String = "Problemfragen"
    }

    /**
     * Berechnungstraining: bündelt alle echten Rechenaufgaben
     * (Question.isCalculationProblem) für gezieltes Üben mit
     * Schritt-für-Schritt-Erklärungen.
     */
    data object CalculationProblems : PracticeMode {
        override val title: String = "Berechnungstraining"
    }

    data class ExamMistakes(
        val questionIds: List<String>,
        override val title: String = "Fehlertraining (Prüfung)"
    ) : PracticeMode

    data class TopicQuestions(
        val topicId: String,
        val topicTitle: String,
        override val title: String = "Thema: $topicTitle"
    ) : PracticeMode

    data class SearchResults(
        val questionIds: List<String>,
        val query: String = "",
        val initialQuestionId: String? = null,
        override val title: String = if (query.isNotBlank()) "Suche: $query" else "Suchergebnisse"
    ) : PracticeMode
}
