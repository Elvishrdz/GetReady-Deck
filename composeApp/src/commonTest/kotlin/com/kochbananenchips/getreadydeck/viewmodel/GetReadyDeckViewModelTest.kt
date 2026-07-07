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
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GetReadyDeckFakeCaseRepository : CaseRepository {
    private val questions = mutableListOf<UniversalQuestion>(
        UniversalQuestion(
            id = "q1",
            category = "CategoryA",
            defaultType = "multiple_choice",
            variants = mapOf(
                "multiple_choice" to MultipleChoiceCase(
                    id = "mc1",
                    question = "Question 1",
                    options = listOf("Opt 1", "Opt 2"),
                    correctIndices = listOf(0),
                    explanation = "Explanation 1",
                    timerSeconds = null,
                    category = "CategoryA"
                )
            )
        ),
        UniversalQuestion(
            id = "q2",
            category = "CategoryB",
            defaultType = "fill_in_the_blank",
            variants = mapOf(
                "fill_in_the_blank" to FillInTheBlankCase(
                    id = "fitb1",
                    textWithBlanks = "Kotlin is [blank]",
                    options = listOf("cool", "bad"),
                    correctAnswers = listOf("cool"),
                    explanation = "Explanation 2",
                    timerSeconds = 15,
                    category = "CategoryB"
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
class GetReadyDeckViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)
    private lateinit var repository: GetReadyDeckFakeCaseRepository
    private lateinit var viewModel: GetReadyDeckViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = GetReadyDeckFakeCaseRepository()
        viewModel = GetReadyDeckViewModel(repository, testScope)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testLoadCasesExtractsCategories() = testScope.runTest {
        testScheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(2, state.questions.size)
        assertEquals(2, state.categories.size)
        assertTrue(state.categories.contains("CategoryA"))
        assertTrue(state.categories.contains("CategoryB"))
    }

    @Test
    fun testFilterCategory() = testScope.runTest {
        testScheduler.advanceUntilIdle()

        // Initially selectedCategory is null (All)
        assertEquals(null, viewModel.state.value.selectedCategory)
        assertEquals(2, viewModel.state.value.filteredQuestions.size)

        // Select CategoryA
        viewModel.selectCategory("CategoryA")
        assertEquals("CategoryA", viewModel.state.value.selectedCategory)
        assertEquals(1, viewModel.state.value.filteredQuestions.size)
        assertEquals("q1", viewModel.state.value.filteredQuestions.first().id)

        // Select CategoryB
        viewModel.selectCategory("CategoryB")
        assertEquals(1, viewModel.state.value.filteredQuestions.size)
        assertEquals("q2", viewModel.state.value.filteredQuestions.first().id)

        // Clear filter
        viewModel.selectCategory(null)
        assertEquals(2, viewModel.state.value.filteredQuestions.size)
    }

    @Test
    fun testToggleGroupByCategories() = testScope.runTest {
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.state.value.groupByCategories)

        viewModel.toggleGroupByCategories(true)
        assertTrue(viewModel.state.value.groupByCategories)

        viewModel.toggleGroupByCategories(false)
        assertFalse(viewModel.state.value.groupByCategories)
    }
}
