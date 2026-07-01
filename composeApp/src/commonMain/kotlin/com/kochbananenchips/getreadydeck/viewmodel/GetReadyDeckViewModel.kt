package com.kochbananenchips.getreadydeck.viewmodel

import com.kochbananenchips.getreadydeck.model.Case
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
    val groupByCategories: Boolean = false,
    val isLoading: Boolean = true
) {
    val filteredCases: List<Case>
        get() = if (selectedCategory == null) {
            cases
        } else {
            cases.filter { it.category == selectedCategory }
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

    fun toggleGroupByCategories(enabled: Boolean) {
        _state.update { it.copy(groupByCategories = enabled) }
    }
}
