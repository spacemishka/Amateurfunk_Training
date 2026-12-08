package com.spacemishka.app.amateurfunktraining.feature.prefix

import com.spacemishka.app.amateurfunktraining.core.data.AssetReferenceRepository
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PrefixQuizTest {

    private fun loadPrefixesFromAssets() = run {
        val refJson = File("src/main/assets/reference_data.json").readText(Charsets.UTF_8)
        val repo = AssetReferenceRepository(
            formulasJsonProvider = { "[]" },
            referenceJsonProvider = { refJson }
        )
        kotlinx.coroutines.runBlocking { repo.getCountryPrefixes() }
    }

    @Test
    fun testExamRelevantPrefixesPresentInReferenceData() = runTest(StandardTestDispatcher()) {
        val prefixes = loadPrefixesFromAssets()
        val examPrefixes = prefixes.filter { it.pruefungsrelevant }
        assertTrue("Mindestens 35 prüfungsrelevante Landeskenner erwartet", examPrefixes.size >= 35)

        val allPrefixStrings = examPrefixes.map { it.praefix }
        listOf("DA - DR", "DS - DT", "DU - DZ", "OE", "HB9", "F", "EA", "PA - PI", "ON - OT", "LX", "OZ", "SP", "OK, OL", "VK", "PY", "ZL", "LU", "BY", "XE", "CE", "VU", "ZS", "4X").forEach { required ->
            assertTrue("Prüfungsrelevanter Kenner '$required' muss vorhanden sein", allPrefixStrings.contains(required))
        }
    }

    @Test
    fun testPrefixToCountryGenerationHasUniqueFourOptions() {
        val prefixes = loadPrefixesFromAssets()
        val vm = PrefixQuizViewModel(initialPrefixes = prefixes, random = Random(42))
        vm.startQuiz(PrefixQuizMode.PREFIX_TO_COUNTRY)
        val state = vm.uiState.value

        assertEquals(PrefixQuizViewModel.ROUND_SIZE, state.questions.size)
        state.questions.forEach { q ->
            assertEquals("Jede Frage muss 4 Optionen haben", 4, q.options.size)
            assertEquals("Alle 4 Optionen müssen eindeutig sein", 4, q.options.distinct().size)
            assertTrue("Korrekter Index muss 0..3 sein", q.correctIndex in 0..3)
            val correctCountry = q.options[q.correctIndex]
            assertTrue("Erklärung muss korrektes Land enthalten", q.explanation.contains(correctCountry))
        }
    }

    @Test
    fun testCountryToPrefixGenerationHasUniqueFourOptions() {
        val prefixes = loadPrefixesFromAssets()
        val vm = PrefixQuizViewModel(initialPrefixes = prefixes, random = Random(7))
        vm.startQuiz(PrefixQuizMode.COUNTRY_TO_PREFIX)
        val state = vm.uiState.value

        assertEquals(PrefixQuizViewModel.ROUND_SIZE, state.questions.size)
        state.questions.forEach { q ->
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.correctIndex in 0..3)
            val correctPrefix = q.options[q.correctIndex]
            assertTrue("Erklärung muss korrektes Präfix enthalten", q.explanation.contains(correctPrefix))
        }
    }

    @Test
    fun testContinentModeGenerationHasUniqueFourOptions() {
        val prefixes = loadPrefixesFromAssets()
        val vm = PrefixQuizViewModel(initialPrefixes = prefixes, random = Random(99))
        vm.startQuiz(PrefixQuizMode.CONTINENT)
        val state = vm.uiState.value

        assertEquals(PrefixQuizViewModel.ROUND_SIZE, state.questions.size)
        state.questions.forEach { q ->
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.correctIndex in 0..3)
            val correctContinent = q.options[q.correctIndex]
            assertTrue("Erklärung muss korrekten Kontinent enthalten", q.explanation.contains(correctContinent))
        }
    }

    @Test
    fun testQuizWorkflowAndScoring() {
        val prefixes = loadPrefixesFromAssets()
        val vm = PrefixQuizViewModel(initialPrefixes = prefixes, random = Random(123))
        vm.startQuiz(PrefixQuizMode.PREFIX_TO_COUNTRY)

        val q1 = vm.uiState.value.currentQuestion
        assertNotNull(q1)
        vm.selectOption(q1!!.correctIndex)
        vm.submitAnswer()

        assertTrue(vm.uiState.value.isSubmitted)
        assertEquals(1, vm.uiState.value.score)

        vm.nextQuestion()
        assertFalse(vm.uiState.value.isSubmitted)
        assertEquals(1, vm.uiState.value.currentIndex)

        val q2 = vm.uiState.value.currentQuestion
        assertNotNull(q2)
        vm.selectOption((q2!!.correctIndex + 1) % 4)
        vm.submitAnswer()

        assertTrue(vm.uiState.value.isSubmitted)
        assertEquals(1, vm.uiState.value.score)
    }
}
