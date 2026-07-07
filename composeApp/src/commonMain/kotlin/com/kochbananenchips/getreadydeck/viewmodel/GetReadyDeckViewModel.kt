package com.kochbananenchips.getreadydeck.viewmodel

import com.kochbananenchips.getreadydeck.model.*
import com.kochbananenchips.getreadydeck.repository.CaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

data class GetReadyDeckState(
    val questions: List<UniversalQuestion> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null, // null means "All"
    val selectedCaseType: GameCaseType? = null, // null means "All"
    val groupByCategories: Boolean = false,
    val isLoading: Boolean = true,
    val questionPreviewTypes: Map<String, String> = emptyMap() // maps question.id -> caseType string
) {
    val filteredQuestions: List<UniversalQuestion>
        get() {
            var result = questions
            selectedCategory?.let { cat ->
                result = result.filter { it.category == cat }
            }
            selectedCaseType?.let { type ->
                result = result.filter { question ->
                    question.variants.keys.any { typeStr ->
                        val gameCaseType = when (typeStr) {
                            "multiple_choice", "image_choice" -> GameCaseType.MULTIPLE_CHOICE
                            "fill_in_the_blank" -> GameCaseType.FILL_IN_THE_BLANK
                            "self_evaluated" -> GameCaseType.SELF_EVALUATED
                            "voice" -> GameCaseType.VOICE
                            else -> null
                        }
                        gameCaseType == type
                    }
                }
            }
            return result
        }
}

class GetReadyDeckViewModel(
    private val repository: CaseRepository,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {
    private val _state = MutableStateFlow(GetReadyDeckState())
    val state: StateFlow<GetReadyDeckState> = _state.asStateFlow()

    init {
        loadCases()
    }

    fun loadCases() {
        _state.update { it.copy(isLoading = true) }
        scope.launch {
            try {
                val allQuestions = repository.getQuestions()
                val uniqueCats = allQuestions.map { it.category }.distinct().filter { it.isNotBlank() }
                _state.update {
                    it.copy(
                        questions = allQuestions,
                        categories = uniqueCats,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun selectCategory(category: String?) {
        _state.update { it.copy(selectedCategory = category) }
    }

    fun selectCaseType(type: GameCaseType?) {
        _state.update { it.copy(selectedCaseType = type) }
    }

    fun selectPreviewType(questionId: String, type: String) {
        _state.update {
            it.copy(
                questionPreviewTypes = it.questionPreviewTypes + (questionId to type)
            )
        }
    }

    fun toggleGroupByCategories(enabled: Boolean) {
        _state.update { it.copy(groupByCategories = enabled) }
    }

    fun deleteQuestion(id: String) {
        scope.launch {
            try {
                repository.deleteQuestion(id)
                loadCases()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
