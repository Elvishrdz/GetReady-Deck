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
    val cases: List<Case> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null, // null means "All"
    val selectedCaseType: GameCaseType? = null, // null means "All"
    val groupByCategories: Boolean = false,
    val isLoading: Boolean = true
) {
    val filteredCases: List<Case>
        get() {
            var result = cases
            selectedCategory?.let { cat ->
                result = result.filter { it.category == cat }
            }
            selectedCaseType?.let { type ->
                result = result.filter { case ->
                    when (type) {
                        GameCaseType.MULTIPLE_CHOICE -> case is MultipleChoiceCase || case is ImageChoiceCase
                        GameCaseType.FILL_IN_THE_BLANK -> case is FillInTheBlankCase
                        GameCaseType.SELF_EVALUATED -> case is SelfEvaluatedCase
                        GameCaseType.VOICE -> case is VoiceCase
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
                val allCases = repository.getCases()
                val uniqueCats = allCases.map { it.category }.distinct().filter { it.isNotBlank() }
                _state.update {
                    it.copy(
                        cases = allCases,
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

    fun toggleGroupByCategories(enabled: Boolean) {
        _state.update { it.copy(groupByCategories = enabled) }
    }
}
