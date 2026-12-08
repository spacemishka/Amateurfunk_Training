package com.spacemishka.app.amateurfunktraining.feature.prefix

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spacemishka.app.amateurfunktraining.core.data.ReferenceRepository
import com.spacemishka.app.amateurfunktraining.core.model.CountryPrefix
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class PrefixQuizMode(val displayName: String) {
    PREFIX_TO_COUNTRY("Präfix ➔ Land"),
    COUNTRY_TO_PREFIX("Land ➔ Präfix"),
    CONTINENT("Kontinent-Check")
}

data class PrefixQuizQuestion(
    val prompt: String,
    val subtitle: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val isNeighbor: Boolean = false
)

data class PrefixQuizUiState(
    val mode: PrefixQuizMode = PrefixQuizMode.PREFIX_TO_COUNTRY,
    val questions: List<PrefixQuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isSubmitted: Boolean = false,
    val score: Int = 0,
    val isFinished: Boolean = false,
    val totalExamPrefixes: Int = 0
) {
    val currentQuestion: PrefixQuizQuestion?
        get() = questions.getOrNull(currentIndex)
}

class PrefixQuizViewModel(
    private val referenceRepository: ReferenceRepository? = null,
    private val initialPrefixes: List<CountryPrefix> = emptyList(),
    private val random: Random = Random.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrefixQuizUiState())
    val uiState: StateFlow<PrefixQuizUiState> = _uiState.asStateFlow()

    private var examPrefixes: List<CountryPrefix> = initialPrefixes.filter { it.pruefungsrelevant }

    init {
        if (examPrefixes.isNotEmpty()) {
            startQuiz(PrefixQuizMode.PREFIX_TO_COUNTRY)
        } else if (referenceRepository != null) {
            loadAndStart()
        }
    }

    private fun loadAndStart() {
        viewModelScope.launch {
            val all = referenceRepository?.getCountryPrefixes().orEmpty()
            val relevant = all.filter { it.pruefungsrelevant }
            examPrefixes = relevant.ifEmpty { all }
            startQuiz(_uiState.value.mode)
        }
    }

    fun setMode(mode: PrefixQuizMode) {
        startQuiz(mode)
    }

    fun startQuiz(mode: PrefixQuizMode = _uiState.value.mode) {
        if (examPrefixes.isEmpty()) {
            if (referenceRepository != null) {
                _uiState.update { it.copy(mode = mode) }
                loadAndStart()
            }
            return
        }

        val questions = when (mode) {
            PrefixQuizMode.PREFIX_TO_COUNTRY -> generatePrefixToCountryQuestions(ROUND_SIZE)
            PrefixQuizMode.COUNTRY_TO_PREFIX -> generateCountryToPrefixQuestions(ROUND_SIZE)
            PrefixQuizMode.CONTINENT -> generateContinentQuestions(ROUND_SIZE)
        }

        _uiState.value = PrefixQuizUiState(
            mode = mode,
            questions = questions,
            currentIndex = 0,
            selectedOptionIndex = null,
            isSubmitted = false,
            score = 0,
            isFinished = false,
            totalExamPrefixes = examPrefixes.size
        )
    }

    fun selectOption(index: Int) {
        if (_uiState.value.isSubmitted || _uiState.value.isFinished) return
        _uiState.update { it.copy(selectedOptionIndex = index) }
    }

    fun submitAnswer() {
        val state = _uiState.value
        val selected = state.selectedOptionIndex ?: return
        if (state.isSubmitted || state.isFinished) return

        val current = state.currentQuestion ?: return
        val isCorrect = selected == current.correctIndex
        val newScore = if (isCorrect) state.score + 1 else state.score

        _uiState.update {
            it.copy(
                isSubmitted = true,
                score = newScore
            )
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (!state.isSubmitted) return

        if (state.currentIndex + 1 < state.questions.size) {
            _uiState.update {
                it.copy(
                    currentIndex = it.currentIndex + 1,
                    selectedOptionIndex = null,
                    isSubmitted = false
                )
            }
        } else {
            _uiState.update { it.copy(isFinished = true) }
        }
    }

    private fun generatePrefixToCountryQuestions(count: Int): List<PrefixQuizQuestion> {
        val pool = examPrefixes.shuffled(random).take(count)
        return pool.map { entry ->
            val distractors = examPrefixes
                .filter { it.land != entry.land && !it.land.startsWith("Deutschland") || (entry.land.startsWith("Deutschland") && !it.land.startsWith("Deutschland")) }
                .distinctBy { it.land }
                .shuffled(random)
                .take(3)
                .map { it.land }

            val options = (distractors + entry.land).shuffled(random)
            val correctIdx = options.indexOf(entry.land)

            PrefixQuizQuestion(
                prompt = entry.praefix,
                subtitle = "Welchem Land bzw. Gebiet ist dieser Landeskenner zugeordnet?",
                options = options,
                correctIndex = correctIdx,
                explanation = buildExplanation(entry),
                isNeighbor = entry.nachbarland
            )
        }
    }

    private fun generateCountryToPrefixQuestions(count: Int): List<PrefixQuizQuestion> {
        val pool = examPrefixes
            .distinctBy { it.land }
            .shuffled(random)
            .take(count)

        return pool.map { entry ->
            val distractors = examPrefixes
                .filter { it.praefix != entry.praefix && it.land != entry.land }
                .distinctBy { it.praefix }
                .shuffled(random)
                .take(3)
                .map { it.praefix }

            val options = (distractors + entry.praefix).shuffled(random)
            val correctIdx = options.indexOf(entry.praefix)

            PrefixQuizQuestion(
                prompt = entry.land,
                subtitle = "Welcher Landeskenner gehört zu diesem Land?",
                options = options,
                correctIndex = correctIdx,
                explanation = buildExplanation(entry),
                isNeighbor = entry.nachbarland
            )
        }
    }

    private fun generateContinentQuestions(count: Int): List<PrefixQuizQuestion> {
        val validContinents = listOf("Europa", "Asien", "Nordamerika", "Südamerika", "Afrika", "Ozeanien")
        val pool = examPrefixes
            .filter { it.kontinent in validContinents }
            .shuffled(random)
            .take(count)

        return pool.map { entry ->
            val distractors = validContinents
                .filter { it != entry.kontinent }
                .shuffled(random)
                .take(3)

            val options = (distractors + entry.kontinent).shuffled(random)
            val correctIdx = options.indexOf(entry.kontinent)

            PrefixQuizQuestion(
                prompt = entry.praefix,
                subtitle = "Welchem Kontinent ist dieser Landeskenner zuzuordnen?",
                options = options,
                correctIndex = correctIdx,
                explanation = buildExplanation(entry),
                isNeighbor = entry.nachbarland
            )
        }
    }

    private fun buildExplanation(entry: CountryPrefix): String {
        val neighborTag = if (entry.nachbarland) " • Nachbarland Deutschlands" else ""
        return "Richtig: ${entry.praefix} ➔ ${entry.land} (${entry.kontinent}, ITU-Zone ${entry.ituZone}, CQ-Zone ${entry.cqZone}$neighborTag)"
    }

    companion object {
        const val ROUND_SIZE = 10
    }
}
