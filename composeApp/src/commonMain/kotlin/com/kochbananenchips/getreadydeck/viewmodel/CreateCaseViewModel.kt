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
import kotlin.random.Random

sealed interface SaveCaseResult {
    object Idle : SaveCaseResult
    object Success : SaveCaseResult
    data class Error(val message: String) : SaveCaseResult
}

data class CreateCaseState(
    val caseType: CaseType = CaseType.MULTIPLE_CHOICE,
    val questionText: String = "",
    val explanationText: String = "",
    val options: List<String> = listOf("", ""),
    val correctIndices: Set<Int> = emptySet(),
    val textWithBlanks: String = "Kotlin is a [blank] programming language.",
    val wordPool: List<String> = listOf("", ""),
    val correctAnswers: List<String> = listOf(""),
    val timerSecondsText: String = "",
    val category: String = "",
    val existingCategories: List<String> = emptyList(),
    val saveResult: SaveCaseResult = SaveCaseResult.Idle,
    val expectedAnswersCount: Int = 3,
    val voiceSolution: String = ""
)

enum class CaseType {
    MULTIPLE_CHOICE,
    IMAGE_CHOICE,
    FILL_IN_THE_BLANK,
    SELF_EVALUATED,
    VOICE
}

class CreateCaseViewModel(
    private val repository: CaseRepository,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {
    private val _state = MutableStateFlow(CreateCaseState())
    val state: StateFlow<CreateCaseState> = _state.asStateFlow()

    init {
        loadExistingCategories()
    }

    fun loadExistingCategories() {
        scope.launch {
            try {
                val allCases = repository.getCases()
                val uniqueCats = allCases.map { it.category }.distinct().filter { it.isNotBlank() && it != "Unassigned" }
                _state.update { it.copy(existingCategories = uniqueCats) }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateCategory(category: String) {
        _state.update { it.copy(category = category) }
    }

    fun updateCaseType(type: CaseType) {
        _state.update { it.copy(caseType = type) }
    }

    fun updateExpectedAnswersCount(count: Int) {
        _state.update { it.copy(expectedAnswersCount = count.coerceIn(1, 5)) }
    }

    fun updateQuestionText(text: String) {
        _state.update { it.copy(questionText = text) }
    }

    fun updateExplanationText(text: String) {
        _state.update { it.copy(explanationText = text) }
    }

    fun updateVoiceSolution(text: String) {
        _state.update { it.copy(voiceSolution = text) }
    }

    fun updateTimerSecondsText(text: String) {
        _state.update { it.copy(timerSecondsText = text) }
    }

    fun updateOptionText(index: Int, text: String) {
        _state.update { state ->
            val newOptions = state.options.toMutableList()
            if (index in newOptions.indices) {
                newOptions[index] = text
            }
            state.copy(options = newOptions)
        }
    }

    fun toggleCorrectIndex(index: Int) {
        _state.update { state ->
            val newIndices = state.correctIndices.toMutableSet()
            if (newIndices.contains(index)) {
                newIndices.remove(index)
            } else {
                newIndices.add(index)
            }
            state.copy(correctIndices = newIndices)
        }
    }

    fun addOption() {
        _state.update { state ->
            state.copy(options = state.options + "")
        }
    }

    fun removeOption(index: Int) {
        _state.update { state ->
            val newOptions = state.options.toMutableList()
            if (newOptions.size > 2 && index in newOptions.indices) {
                newOptions.removeAt(index)
                val newIndices = state.correctIndices.filter { it != index }
                    .map { if (it > index) it - 1 else it }
                    .toSet()
                state.copy(options = newOptions, correctIndices = newIndices)
            } else state
        }
    }

    fun updateTextWithBlanks(text: String) {
        _state.update { state ->
            val occurrences = "\\[blank\\]".toRegex().findAll(text).count()
            val newCorrectAnswers = state.correctAnswers.toMutableList()
            while (newCorrectAnswers.size < occurrences) {
                newCorrectAnswers.add("")
            }
            while (newCorrectAnswers.size > occurrences && newCorrectAnswers.isNotEmpty()) {
                newCorrectAnswers.removeAt(newCorrectAnswers.size - 1)
            }
            state.copy(textWithBlanks = text, correctAnswers = newCorrectAnswers)
        }
    }

    fun updateCorrectAnswer(index: Int, answer: String) {
        _state.update { state ->
            val newAnswers = state.correctAnswers.toMutableList()
            if (index in newAnswers.indices) {
                newAnswers[index] = answer
            }
            state.copy(correctAnswers = newAnswers)
        }
    }

    fun updateWordPoolOption(index: Int, text: String) {
        _state.update { state ->
            val newPool = state.wordPool.toMutableList()
            if (index in newPool.indices) {
                newPool[index] = text
            }
            state.copy(wordPool = newPool)
        }
    }

    fun addWordPoolOption() {
        _state.update { state ->
            state.copy(wordPool = state.wordPool + "")
        }
    }

    fun removeWordPoolOption(index: Int) {
        _state.update { state ->
            val newPool = state.wordPool.toMutableList()
            if (newPool.size > 2 && index in newPool.indices) {
                newPool.removeAt(index)
                state.copy(wordPool = newPool)
            } else state
        }
    }

    fun resetSaveResult() {
        _state.update { it.copy(saveResult = SaveCaseResult.Idle) }
    }

    fun saveCase() {
        val currentState = _state.value
        val id = "custom_" + Random.nextInt(100000)

        if (currentState.explanationText.isBlank()) {
            _state.update { it.copy(saveResult = SaveCaseResult.Error("Explanation cannot be empty")) }
            return
        }

        val timerVal = if (currentState.timerSecondsText.isNotBlank()) {
            val parsed = currentState.timerSecondsText.toIntOrNull()
            if (parsed == null || parsed <= 0) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Time Limit must be a positive number")) }
                return
            }
            parsed
        } else null

        val finalCategory = if (currentState.category.isBlank()) "Unassigned" else currentState.category.trim()

        val caseToSave: Case = when (currentState.caseType) {
            CaseType.MULTIPLE_CHOICE -> {
                if (currentState.questionText.isBlank()) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Question cannot be empty")) }
                    return
                }
                val validOptions = currentState.options.filter { it.isNotBlank() }
                if (validOptions.size < 2) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("At least 2 options are required")) }
                    return
                }
                if (currentState.correctIndices.isEmpty()) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Select at least one correct option")) }
                    return
                }
                MultipleChoiceCase(
                    id = id,
                    question = currentState.questionText,
                    options = validOptions,
                    correctIndices = currentState.correctIndices.toList(),
                    explanation = currentState.explanationText,
                    timerSeconds = timerVal,
                    category = finalCategory
                )
            }
            CaseType.IMAGE_CHOICE -> {
                if (currentState.questionText.isBlank()) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Question cannot be empty")) }
                    return
                }
                val validOptions = currentState.options.filter { it.isNotBlank() }.map { 
                    ImageOption(label = it, imagePath = "default_image.png")
                }
                if (validOptions.size < 2) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("At least 2 options are required")) }
                    return
                }
                if (currentState.correctIndices.isEmpty()) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Select at least one correct option")) }
                    return
                }
                ImageChoiceCase(
                    id = id,
                    question = currentState.questionText,
                    options = validOptions,
                    correctIndices = currentState.correctIndices.toList(),
                    explanation = currentState.explanationText,
                    timerSeconds = timerVal,
                    category = finalCategory
                )
            }
            CaseType.FILL_IN_THE_BLANK -> {
                if (!currentState.textWithBlanks.contains("[blank]")) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Text must contain at least one '[blank]'")) }
                    return
                }
                val validPool = currentState.wordPool.filter { it.isNotBlank() }
                val correct = currentState.correctAnswers.filter { it.isNotBlank() }
                
                if (correct.size != currentState.correctAnswers.size) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Please fill out all correct answers")) }
                    return
                }
                val finalPool = (validPool + correct).distinct()
                if (finalPool.size < 2) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Need at least 2 options in the word pool")) }
                    return
                }
                
                FillInTheBlankCase(
                    id = id,
                    textWithBlanks = currentState.textWithBlanks,
                    options = finalPool,
                    correctAnswers = correct,
                    explanation = currentState.explanationText,
                    timerSeconds = timerVal,
                    category = finalCategory
                )
            }
            CaseType.SELF_EVALUATED -> {
                if (currentState.questionText.isBlank()) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Question cannot be empty")) }
                    return
                }
                val validSolutions = currentState.options.filter { it.isNotBlank() }
                if (validSolutions.isEmpty()) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("At least 1 solution is required")) }
                    return
                }
                SelfEvaluatedCase(
                    id = id,
                    question = currentState.questionText,
                    expectedAnswersCount = currentState.expectedAnswersCount,
                    solutions = validSolutions,
                    explanation = currentState.explanationText,
                    timerSeconds = timerVal,
                    category = finalCategory
                )
            }
            CaseType.VOICE -> {
                if (currentState.questionText.isBlank()) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Question cannot be empty")) }
                    return
                }
                if (currentState.voiceSolution.isBlank()) {
                    _state.update { it.copy(saveResult = SaveCaseResult.Error("Official solution explanation cannot be empty")) }
                    return
                }
                VoiceCase(
                    id = id,
                    question = currentState.questionText,
                    solution = currentState.voiceSolution,
                    explanation = currentState.explanationText,
                    timerSeconds = timerVal,
                    category = finalCategory
                )
            }
        }

        scope.launch {
            try {
                repository.saveCase(caseToSave)
                _state.update { 
                    CreateCaseState(saveResult = SaveCaseResult.Success)
                }
                loadExistingCategories()
            } catch (e: Exception) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error(e.message ?: "Failed to save case")) }
            }
        }
    }
}
