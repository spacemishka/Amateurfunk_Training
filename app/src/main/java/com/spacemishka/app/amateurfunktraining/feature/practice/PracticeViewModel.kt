package com.spacemishka.app.amateurfunktraining.feature.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spacemishka.app.amateurfunktraining.core.data.PracticeSessionStore
import com.spacemishka.app.amateurfunktraining.core.data.ProgressRepository
import com.spacemishka.app.amateurfunktraining.core.data.QuestionRepository
import com.spacemishka.app.amateurfunktraining.core.data.TopicRepository
import com.spacemishka.app.amateurfunktraining.core.leitner.LeitnerCalculator
import com.spacemishka.app.amateurfunktraining.core.model.Category
import com.spacemishka.app.amateurfunktraining.core.model.Question
import com.spacemishka.app.amateurfunktraining.core.model.SavedPracticeSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PracticeViewModel(
    private val questionRepository: QuestionRepository,
    private val progressRepository: ProgressRepository,
    private val sessionStore: PracticeSessionStore? = null,
    private val topicRepository: TopicRepository? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    private val wrongQuestionsPool = mutableListOf<Question>()

    fun startPractice(category: Category, shuffle: Boolean = true) {
        startPractice(PracticeMode.CategoryMode(category), shuffle)
    }

    fun startPractice(mode: PracticeMode, shuffle: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, practiceMode = mode, errorMessage = null) }
            try {
                // Gespeicherte Session fortsetzen (z. B. nach App-Neustart),
                // statt einen neuen Mischlauf zu beginnen.
                if (restoreSavedSession(mode)) return@launch

                val allQuestions = questionRepository.getAllQuestions()
                val loadedQuestions = when (mode) {
                    is PracticeMode.CategoryMode -> questionRepository.getQuestionsByCategory(mode.category)
                    is PracticeMode.DueLeitner -> {
                        val dueIds = progressRepository.getDueLeitnerQuestionIds().toSet()
                        allQuestions.filter { it.id in dueIds }
                    }
                    is PracticeMode.Bookmarks -> {
                        val bookmarkIds = progressRepository.getBookmarkedQuestionIds().toSet()
                        allQuestions.filter { it.id in bookmarkIds }
                    }
                    is PracticeMode.ProblemQuestions -> {
                        val problemIds = progressRepository.getProblemQuestionIds().toSet()
                        allQuestions.filter { it.id in problemIds }
                    }
                    is PracticeMode.ExamMistakes -> {
                        val mistakeIds = mode.questionIds.toSet()
                        allQuestions.filter { it.id in mistakeIds }
                    }
                    is PracticeMode.TopicQuestions -> {
                        questionRepository.getQuestionsByTopic(mode.topicId)
                    }
                    is PracticeMode.CalculationProblems -> {
                        allQuestions.filter { it.isCalculationProblem }
                    }
                    is PracticeMode.SearchResults -> {
                        val questionsMap = allQuestions.associateBy { it.id }
                        val ordered = mode.questionIds.mapNotNull { questionsMap[it] }
                        if (mode.initialQuestionId != null) {
                            val target = ordered.find { it.id == mode.initialQuestionId }
                            if (target != null) {
                                listOf(target) + (ordered - target)
                            } else ordered
                        } else {
                            ordered
                        }
                    }
                }

                val preparedQuestions = if (shuffle && mode !is PracticeMode.ProblemQuestions && mode !is PracticeMode.SearchResults) {
                    loadedQuestions.shuffled()
                } else {
                    loadedQuestions
                }

                wrongQuestionsPool.clear()

                val firstQuestion = preparedQuestions.firstOrNull()
                val firstProgress = firstQuestion?.let { progressRepository.getProgressForQuestion(it.id) }
                val firstTopic = firstQuestion?.let { topicRepository?.getTopicById(it.topicId) }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        questions = preparedQuestions,
                        currentIndex = 0,
                        selectedAnswerIndex = null,
                        isAnswerConfirmed = false,
                        isCorrect = null,
                        correctCount = 0,
                        wrongCount = 0,
                        isFinished = false,
                        resumedFromSave = false,
                        isBookmarked = firstProgress?.isBookmarked ?: false,
                        currentLeitnerBox = firstProgress?.leitnerBox ?: 1,
                        currentErrorCount = firstProgress?.errorCount ?: 0,
                        currentTopic = firstTopic
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Fehler beim Laden der Fragen: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun selectAnswer(index: Int) {
        val currentState = _uiState.value
        if (currentState.isAnswerConfirmed || currentState.currentQuestion == null) return

        val question = currentState.currentQuestion ?: return
        val isCorrect = (index == question.correctAnswerIndex)

        if (!isCorrect) {
            wrongQuestionsPool.add(question)
        }

        viewModelScope.launch {
            progressRepository.recordAnswer(question.id, isCorrect)
            val updatedProgress = progressRepository.getProgressForQuestion(question.id)

            _uiState.update {
                it.copy(
                    selectedAnswerIndex = index,
                    isAnswerConfirmed = true,
                    isCorrect = isCorrect,
                    correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                    wrongCount = if (!isCorrect) it.wrongCount + 1 else it.wrongCount,
                    currentLeitnerBox = updatedProgress?.leitnerBox ?: if (isCorrect) (it.currentLeitnerBox + 1).coerceAtMost(5) else 1,
                    currentErrorCount = updatedProgress?.errorCount ?: if (!isCorrect) it.currentErrorCount + 1 else it.currentErrorCount
                )
            }
            saveCurrentSession()
        }
    }

    fun toggleBookmark() {
        val question = _uiState.value.currentQuestion ?: return
        viewModelScope.launch {
            val newStatus = progressRepository.toggleBookmark(question.id)
            _uiState.update { it.copy(isBookmarked = newStatus) }
        }
    }

    fun nextQuestion() {
        val currentState = _uiState.value
        val nextIndex = currentState.currentIndex + 1

        if (nextIndex < currentState.questions.size) {
            val nextQuestion = currentState.questions[nextIndex]
            viewModelScope.launch {
                val nextProgress = progressRepository.getProgressForQuestion(nextQuestion.id)
                val nextTopic = topicRepository?.getTopicById(nextQuestion.topicId)
                _uiState.update {
                    it.copy(
                        currentIndex = nextIndex,
                        selectedAnswerIndex = null,
                        isAnswerConfirmed = false,
                        isCorrect = null,
                        isBookmarked = nextProgress?.isBookmarked ?: false,
                        currentLeitnerBox = nextProgress?.leitnerBox ?: 1,
                        currentErrorCount = nextProgress?.errorCount ?: 0,
                        currentTopic = nextTopic
                    )
                }
                saveCurrentSession()
            }
        } else {
            _uiState.update {
                it.copy(
                    isFinished = true,
                    selectedAnswerIndex = null,
                    isAnswerConfirmed = false
                )
            }
            // Block abgeschlossen: gespeicherte Session wird nicht mehr gebraucht.
            val modeKey = _uiState.value.practiceMode?.sessionKey
            if (modeKey != null) sessionStore?.clear(modeKey)
        }
    }

    fun retryWrongQuestions() {
        if (wrongQuestionsPool.isEmpty()) return
        val retryList = wrongQuestionsPool.toList().shuffled()
        wrongQuestionsPool.clear()

        viewModelScope.launch {
            val firstQuestion = retryList.firstOrNull()
            val firstProgress = firstQuestion?.let { progressRepository.getProgressForQuestion(it.id) }
            val firstTopic = firstQuestion?.let { topicRepository?.getTopicById(it.topicId) }

            _uiState.update {
                it.copy(
                    questions = retryList,
                    currentIndex = 0,
                    selectedAnswerIndex = null,
                    isAnswerConfirmed = false,
                    isCorrect = null,
                    correctCount = 0,
                    wrongCount = 0,
                    isFinished = false,
                    isBookmarked = firstProgress?.isBookmarked ?: false,
                    currentLeitnerBox = firstProgress?.leitnerBox ?: 1,
                    currentErrorCount = firstProgress?.errorCount ?: 0,
                    currentTopic = firstTopic
                )
            }
            saveCurrentSession()
        }
    }

    /**
     * Stellt eine gespeicherte Uebungssession fuer [mode] wieder her, wenn
     * eine passende existiert. Gibt true zurueck, wenn fortgesetzt wurde —
     * sonst laeuft der normale (neue) Startpfad weiter.
     */
    private suspend fun restoreSavedSession(mode: PracticeMode): Boolean {
        val store = sessionStore ?: return false
        val saved = store.load(mode.sessionKey) ?: return false
        if (saved.questionIds.isEmpty()) return false

        val allQuestions = questionRepository.getAllQuestions()
        val byId = allQuestions.associateBy { it.id }
        // Katalogaenderungen abfedern: Fragen, die es nicht mehr gibt,
        // werden ignoriert; der Index wird geklemmt.
        val questions = saved.questionIds.mapNotNull { byId[it] }
        if (questions.isEmpty()) {
            store.clear(mode.sessionKey)
            return false
        }

        val index = saved.currentIndex.coerceIn(0, questions.size - 1)
        val question = questions[index]
        val progress = progressRepository.getProgressForQuestion(question.id)
        val topic = topicRepository?.getTopicById(question.topicId)

        _uiState.update {
            it.copy(
                isLoading = false,
                questions = questions,
                currentIndex = index,
                selectedAnswerIndex = saved.selectedAnswerIndex,
                isAnswerConfirmed = saved.isAnswerConfirmed,
                isCorrect = saved.isCorrect,
                correctCount = saved.correctCount,
                wrongCount = saved.wrongCount,
                isFinished = false,
                resumedFromSave = true,
                isBookmarked = progress?.isBookmarked ?: false,
                currentLeitnerBox = progress?.leitnerBox ?: 1,
                currentErrorCount = progress?.errorCount ?: 0,
                currentTopic = topic
            )
        }
        return true
    }

    /** Sichert den aktuellen Stand der laufenden Uebungssession. */
    private fun saveCurrentSession() {
        val store = sessionStore ?: return
        val state = _uiState.value
        val mode = state.practiceMode ?: return
        if (state.questions.isEmpty()) return
        store.save(
            SavedPracticeSession(
                modeKey = mode.sessionKey,
                questionIds = state.questions.map { it.id },
                currentIndex = state.currentIndex,
                correctCount = state.correctCount,
                wrongCount = state.wrongCount,
                selectedAnswerIndex = state.selectedAnswerIndex,
                isAnswerConfirmed = state.isAnswerConfirmed,
                isCorrect = state.isCorrect,
                savedAt = System.currentTimeMillis()
            )
        )
    }

    /** Bricht die fortgesetzte Session ab und startet einen neuen Lauf. */
    fun restartPractice() {
        val mode = _uiState.value.practiceMode ?: return
        sessionStore?.clear(mode.sessionKey)
        startPractice(mode)
    }

    fun markTopicAsViewed(topicId: String) {
        viewModelScope.launch {
            topicRepository?.markTopicAsViewed(topicId)
        }
    }
}
