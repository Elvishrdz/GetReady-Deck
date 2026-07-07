package com.kochbananenchips.getreadydeck.viewmodel

import com.kochbananenchips.getreadydeck.model.*
import com.kochbananenchips.getreadydeck.repository.CaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FakeCaseRepository : CaseRepository {
    private val questions = mutableListOf<UniversalQuestion>(
        UniversalQuestion(
            id = "mc1",
            category = "Unassigned",
            defaultType = "multiple_choice",
            variants = mapOf(
                "multiple_choice" to MultipleChoiceCase(
                    id = "mc1",
                    question = "Question 1",
                    options = listOf("Opt 1", "Opt 2"),
                    correctIndices = listOf(0),
                    explanation = "Explanation 1",
                    timerSeconds = null
                )
            )
        ),
        UniversalQuestion(
            id = "fitb1",
            category = "Unassigned",
            defaultType = "fill_in_the_blank",
            variants = mapOf(
                "fill_in_the_blank" to FillInTheBlankCase(
                    id = "fitb1",
                    textWithBlanks = "Kotlin is [blank]",
                    options = listOf("cool", "bad"),
                    correctAnswers = listOf("cool"),
                    explanation = "Explanation 2",
                    timerSeconds = 15
                )
            )
        ),
        UniversalQuestion(
            id = "se1",
            category = "Unassigned",
            defaultType = "self_evaluated",
            variants = mapOf(
                "self_evaluated" to SelfEvaluatedCase(
                    id = "se1",
                    question = "Question 3",
                    expectedAnswersCount = 2,
                    solutions = listOf("Sol 1", "Sol 2"),
                    explanation = "Explanation 3",
                    category = "Unassigned"
                )
            )
        )
    )

    override suspend fun getQuestions(): List<UniversalQuestion> = questions
    override suspend fun saveQuestion(question: UniversalQuestion) {
        questions.removeAll { it.id == question.id }
        questions.add(question)
    }
    override suspend fun deleteQuestion(id: String) {
        questions.removeAll { it.id == id }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)
    private lateinit var repository: FakeCaseRepository
    private lateinit var viewModel: StudyViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeCaseRepository()
        viewModel = StudyViewModel(repository, testScope)
    }

    @kotlin.test.AfterTest
    fun tearDown() {
        viewModel.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun testStartSessionLoadsCases() = testScope.runTest {
        testScheduler.runCurrent()
        
        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(3, state.cases.size)
        assertEquals(0, state.currentIndex)
        
        viewModel.clear()
    }

    @Test
    fun testSubmitMultipleChoiceAnswer() = testScope.runTest {
        testScheduler.runCurrent()
        
        val stateBefore = viewModel.state.value
        val mcCaseIndex = stateBefore.cases.indexOfFirst { it is MultipleChoiceCase }
        assertTrue(mcCaseIndex != -1)
        
        for (i in 0 until mcCaseIndex) {
            viewModel.swipeRight()
        }
        
        val currentCase = viewModel.state.value.currentCase
        assertTrue(currentCase is MultipleChoiceCase)
        
        viewModel.selectMultipleChoiceOption(currentCase.id, "0", isMultiSelect = false)
        viewModel.submitAnswer()
        
        val state = viewModel.state.value
        assertTrue(state.submittedCases.contains(currentCase.id))
        assertEquals(true, state.gradedAnswers[currentCase.id])
        assertEquals(1, state.score)
        
        viewModel.clear()
    }

    @Test
    fun testSwipeActionsAndConfirmation() = testScope.runTest {
        testScheduler.runCurrent()
        
        val firstCaseId = viewModel.state.value.currentCase!!.id
        viewModel.swipeRight()
        
        assertEquals(1, viewModel.state.value.currentIndex)
        assertTrue(viewModel.state.value.skippedCases.contains(firstCaseId))
        
        viewModel.swipeLeft()
        assertEquals(0, viewModel.state.value.currentIndex)
        
        viewModel.swipeRight()
        assertEquals(1, viewModel.state.value.currentIndex)
        
        viewModel.swipeRight()
        assertEquals(2, viewModel.state.value.currentIndex)
        
        viewModel.swipeRight()
        assertEquals(3, viewModel.state.value.currentIndex)
        assertTrue(viewModel.state.value.isAtConfirmation)
        
        viewModel.confirmFinalization()
        assertTrue(viewModel.state.value.isSessionFinished)
        
        viewModel.clear()
    }

    @Test
    fun testSessionConfigCardCount() = testScope.runTest {
        testScheduler.runCurrent()
        
        val config = SessionConfig(cardCount = 1, isRandom = false)
        viewModel.startNewSession(config)
        testScheduler.runCurrent()
        
        val state = viewModel.state.value
        assertEquals(1, state.cases.size)
        
        viewModel.clear()
    }

    @Test
    fun testSessionTimerTimeout() = testScope.runTest {
        testScheduler.runCurrent()
        
        // Start a session with a 2-second session timer
        val config = SessionConfig(timerType = TimerType.SESSION, sessionTimerSeconds = 2)
        viewModel.startNewSession(config)
        testScheduler.runCurrent()
        
        // Advance virtual time by 2.5 seconds to trigger ticking twice
        testScheduler.advanceTimeBy(2500)
        
        val state = viewModel.state.value
        assertTrue(state.isTimeUp)
        assertTrue(state.isSessionFinished)
        
        viewModel.clear()
    }

    @Test
    fun testPerCardTimerTimeout() = testScope.runTest {
        testScheduler.runCurrent()
        
        // Start a session with a 2-second per-card timer
        val config = SessionConfig(timerType = TimerType.PER_CARD, defaultPerCardSeconds = 2, isRandom = false)
        viewModel.startNewSession(config)
        testScheduler.runCurrent()
        
        val currentCase = viewModel.state.value.currentCase
        assertFalse(viewModel.state.value.submittedCases.contains(currentCase!!.id))
        
        // Advance time by 2.5 seconds to trigger card timeout
        testScheduler.advanceTimeBy(2500)
        
        val state = viewModel.state.value
        assertTrue(state.submittedCases.contains(currentCase.id))
        assertEquals(false, state.gradedAnswers[currentCase.id]) // Fails because nothing was selected
        
        viewModel.clear()
    }

    @Test
    fun testDelayedRevealAnswersMode() = testScope.runTest {
        testScheduler.runCurrent()
        
        // Start a session where answers are revealed at the end of the session
        val config = SessionConfig(revealAnswersImmediately = false, isRandom = false)
        viewModel.startNewSession(config)
        testScheduler.runCurrent()
        
        val firstCaseId = viewModel.state.value.currentCase!!.id
        
        // Select an option and submit
        viewModel.selectMultipleChoiceOption(firstCaseId, "0", isMultiSelect = false)
        viewModel.submitAnswer()
        
        // Expect index to automatically advance to 1 immediately
        val state = viewModel.state.value
        assertEquals(1, state.currentIndex)
        assertTrue(state.submittedCases.contains(firstCaseId))
        
        viewModel.clear()
    }

    @Test
    fun testSessionConfigCategoryFilteringAndSorting() = testScope.runTest {
        testScheduler.runCurrent()
        
        val state = viewModel.state.value
        assertTrue(state.allCategories.contains("Unassigned"))
        assertEquals(3, state.categoryCounts["Unassigned"])
        
        viewModel.clear()
    }

    @Test
    fun testSessionConfigTypeFiltering() = testScope.runTest {
        testScheduler.runCurrent()
        
        val config = SessionConfig(
            allowedTypes = setOf(GameCaseType.FILL_IN_THE_BLANK),
            isRandom = false
        )
        viewModel.startNewSession(config)
        testScheduler.runCurrent()
        
        val state = viewModel.state.value
        assertEquals(1, state.cases.size)
        assertTrue(state.cases[0] is FillInTheBlankCase)
        
        viewModel.clear()
    }

    @Test
    fun testSelfEvaluatedCaseGradingAndReviewFlow() = testScope.runTest {
        testScheduler.runCurrent()
        
        // Start a session with immediate answers reveal disabled so we enter manual review at the end
        val config = SessionConfig(
            revealAnswersImmediately = false,
            isRandom = false,
            cardCount = 3
        )
        viewModel.startNewSession(config)
        testScheduler.runCurrent()
        
        // Let's navigate to the third case, which is our SelfEvaluatedCase se1
        viewModel.swipeRight() // goes to index 1
        viewModel.swipeRight() // goes to index 2 (the se1 card)
        
        val currentCase = viewModel.state.value.currentCase
        assertTrue(currentCase is SelfEvaluatedCase)
        
        // Submit user responses
        viewModel.updateSelfEvaluatedAnswer(currentCase.id, 0, "Response 1", 2)
        viewModel.updateSelfEvaluatedAnswer(currentCase.id, 1, "Response 2", 2)
        viewModel.submitAnswer() // marks as submitted, swipes right to confirmation index 3
        
        assertTrue(viewModel.state.value.isAtConfirmation)
        
        // Complete the round (should trigger Manual Review instead of final summary)
        viewModel.confirmFinalization()
        
        val stateAfterFinal = viewModel.state.value
        assertTrue(stateAfterFinal.isManualReviewing)
        assertFalse(stateAfterFinal.isSessionFinished)
        assertEquals(0, stateAfterFinal.manualReviewIndex)
        
        // Now toggle grading: check that both are needed for total question correctness
        viewModel.toggleSelfEvaluatedGrading(currentCase.id, 0, true, 2)
        viewModel.toggleSelfEvaluatedGrading(currentCase.id, 1, false, 2)
        assertFalse(viewModel.state.value.gradedAnswers[currentCase.id] ?: true)
        
        viewModel.toggleSelfEvaluatedGrading(currentCase.id, 1, true, 2)
        assertTrue(viewModel.state.value.gradedAnswers[currentCase.id] ?: false)
        
        // Finish manual review
        viewModel.finishManualReview()
        assertTrue(viewModel.state.value.isSessionFinished)
        assertFalse(viewModel.state.value.isManualReviewing)
        
        viewModel.clear()
    }
}
