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

enum class CaseType {
    MULTIPLE_CHOICE,
    IMAGE_CHOICE,
    FILL_IN_THE_BLANK,
    SELF_EVALUATED,
    VOICE
}

data class CreateCaseState(
    val defaultType: CaseType = CaseType.MULTIPLE_CHOICE,
    val activeTab: CaseType = CaseType.MULTIPLE_CHOICE,
    val questionText: String = "",
    val explanationText: String = "",
    val timerSecondsText: String = "",
    val category: String = "",
    val existingCategories: List<String> = emptyList(),
    val saveResult: SaveCaseResult = SaveCaseResult.Idle,

    // Multiple Choice
    val mcOptions: List<String> = listOf("", ""),
    val mcCorrectIndices: Set<Int> = emptySet(),

    // Fill in the Blank
    val textWithBlanks: String = "Kotlin is a [blank] programming language.",
    val wordPool: List<String> = listOf("", ""),
    val correctAnswers: List<String> = listOf(""),

    // Self Evaluated
    val selfSolutions: List<String> = listOf("", ""),
    val selfExpectedAnswersCount: Int = 3,

    // Voice
    val voiceSolution: String = "",

    // Toggled / Enabled variants
    val enabledVariants: Set<CaseType> = setOf(CaseType.MULTIPLE_CHOICE),

    val editingQuestionId: String? = null
) {
    // Expose fields dynamically for legacy UI layout compatibility
    val options: List<String>
        get() = when (activeTab) {
            CaseType.SELF_EVALUATED -> selfSolutions
            else -> mcOptions
        }

    val correctIndices: Set<Int>
        get() = mcCorrectIndices

    val expectedAnswersCount: Int
        get() = selfExpectedAnswersCount

    val caseType: CaseType
        get() = activeTab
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

    fun resetStateForNewQuestion() {
        _state.value = CreateCaseState()
    }

    fun loadQuestionForEditing(question: UniversalQuestion) {
        val firstCase = question.variants.values.firstOrNull()
        val defaultTypeEnum = when (question.defaultType) {
            "multiple_choice" -> CaseType.MULTIPLE_CHOICE
            "fill_in_the_blank" -> CaseType.FILL_IN_THE_BLANK
            "self_evaluated" -> CaseType.SELF_EVALUATED
            "voice" -> CaseType.VOICE
            else -> CaseType.MULTIPLE_CHOICE
        }

        val questionText = firstCase?.let {
            when (it) {
                is MultipleChoiceCase -> it.question
                is SelfEvaluatedCase -> it.question
                is VoiceCase -> it.question
                else -> ""
            }
        } ?: ""

        val explanationText = firstCase?.explanation ?: ""
        val timerSecondsText = firstCase?.timerSeconds?.toString() ?: ""
        val category = question.category

        val mcCase = question.variants["multiple_choice"] as? MultipleChoiceCase
        val mcOptions = mcCase?.options ?: listOf("", "")
        val mcCorrectIndices = mcCase?.correctIndices?.toSet() ?: emptySet()

        val fitbCase = question.variants["fill_in_the_blank"] as? FillInTheBlankCase
        val textWithBlanks = fitbCase?.textWithBlanks ?: "Kotlin is a [blank] programming language."
        val wordPool = fitbCase?.options ?: listOf("", "")
        val correctAnswers = fitbCase?.correctAnswers ?: listOf("")

        val selfCase = question.variants["self_evaluated"] as? SelfEvaluatedCase
        val selfSolutions = selfCase?.solutions ?: listOf("", "")
        val selfExpectedAnswersCount = selfCase?.expectedAnswersCount ?: 3

        val voiceCase = question.variants["voice"] as? VoiceCase
        val voiceSolution = voiceCase?.solution ?: ""

        val enabledVariants = question.variants.keys.mapNotNull { typeStr ->
            when (typeStr) {
                "multiple_choice" -> CaseType.MULTIPLE_CHOICE
                "fill_in_the_blank" -> CaseType.FILL_IN_THE_BLANK
                "self_evaluated" -> CaseType.SELF_EVALUATED
                "voice" -> CaseType.VOICE
                else -> null
            }
        }.toSet()

        _state.update {
            CreateCaseState(
                editingQuestionId = question.id,
                defaultType = defaultTypeEnum,
                activeTab = defaultTypeEnum,
                questionText = questionText,
                explanationText = explanationText,
                timerSecondsText = timerSecondsText,
                category = category,
                existingCategories = it.existingCategories,
                saveResult = SaveCaseResult.Idle,
                mcOptions = mcOptions,
                mcCorrectIndices = mcCorrectIndices,
                textWithBlanks = textWithBlanks,
                wordPool = wordPool,
                correctAnswers = correctAnswers,
                selfSolutions = selfSolutions,
                selfExpectedAnswersCount = selfExpectedAnswersCount,
                voiceSolution = voiceSolution,
                enabledVariants = enabledVariants
            )
        }
    }

    fun loadExistingCategories() {
        scope.launch {
            try {
                val allQuestions = repository.getQuestions()
                val uniqueCats = allQuestions.map { it.category }.distinct().filter { it.isNotBlank() && it != "Unassigned" }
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
        _state.update { it.copy(activeTab = type) }
    }

    fun updateDefaultType(type: CaseType) {
        _state.update { 
            it.copy(
                defaultType = type,
                enabledVariants = it.enabledVariants + type
            )
        }
    }

    fun toggleVariantEnabled(type: CaseType) {
        _state.update { state ->
            val newEnabled = if (state.enabledVariants.contains(type)) {
                if (type == state.defaultType) state.enabledVariants else state.enabledVariants - type
            } else {
                state.enabledVariants + type
            }
            state.copy(enabledVariants = newEnabled)
        }
    }

    fun updateExpectedAnswersCount(count: Int) {
        _state.update { it.copy(selfExpectedAnswersCount = count.coerceIn(1, 5)) }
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
            if (state.activeTab == CaseType.SELF_EVALUATED) {
                val newSolutions = state.selfSolutions.toMutableList()
                if (index in newSolutions.indices) {
                    newSolutions[index] = text
                }
                state.copy(selfSolutions = newSolutions)
            } else {
                val newOptions = state.mcOptions.toMutableList()
                if (index in newOptions.indices) {
                    newOptions[index] = text
                }
                state.copy(mcOptions = newOptions)
            }
        }
    }

    fun toggleCorrectIndex(index: Int) {
        _state.update { state ->
            val newIndices = state.mcCorrectIndices.toMutableSet()
            if (newIndices.contains(index)) {
                newIndices.remove(index)
            } else {
                newIndices.add(index)
            }
            state.copy(mcCorrectIndices = newIndices)
        }
    }

    fun addOption() {
        _state.update { state ->
            if (state.activeTab == CaseType.SELF_EVALUATED) {
                state.copy(selfSolutions = state.selfSolutions + "")
            } else {
                state.copy(mcOptions = state.mcOptions + "")
            }
        }
    }

    fun removeOption(index: Int) {
        _state.update { state ->
            if (state.activeTab == CaseType.SELF_EVALUATED) {
                val newSolutions = state.selfSolutions.toMutableList()
                if (newSolutions.size > 1 && index in newSolutions.indices) {
                    newSolutions.removeAt(index)
                    state.copy(selfSolutions = newSolutions)
                } else state
            } else {
                val newOptions = state.mcOptions.toMutableList()
                if (newOptions.size > 2 && index in newOptions.indices) {
                    newOptions.removeAt(index)
                    val newIndices = state.mcCorrectIndices.filter { it != index }
                        .map { if (it > index) it - 1 else it }
                        .toSet()
                    state.copy(mcOptions = newOptions, mcCorrectIndices = newIndices)
                } else state
            }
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
        val questionId = currentState.editingQuestionId ?: ("q_" + Random.nextLong(1000000000000L).toString())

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
        val variants = mutableMapOf<String, Case>()

        // 1. Build Multiple Choice if enabled
        if (currentState.enabledVariants.contains(CaseType.MULTIPLE_CHOICE)) {
            if (currentState.questionText.isBlank()) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Question text cannot be empty")) }
                return
            }
            val validOptions = currentState.mcOptions.filter { it.isNotBlank() }
            if (validOptions.size < 2) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Multiple Choice needs at least 2 non-empty options")) }
                return
            }
            if (currentState.mcCorrectIndices.isEmpty()) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Please select at least one correct option for Multiple Choice")) }
                return
            }
            variants["multiple_choice"] = MultipleChoiceCase(
                id = "${questionId}_mc",
                question = currentState.questionText,
                options = validOptions,
                correctIndices = currentState.mcCorrectIndices.toList(),
                explanation = currentState.explanationText,
                timerSeconds = timerVal,
                category = finalCategory
            )
        }

        // 2. Build Fill in the Blank if enabled
        if (currentState.enabledVariants.contains(CaseType.FILL_IN_THE_BLANK)) {
            if (!currentState.textWithBlanks.contains("[blank]")) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Fill in the Blank text must contain '[blank]'")) }
                return
            }
            val validPool = currentState.wordPool.filter { it.isNotBlank() }
            val correct = currentState.correctAnswers.filter { it.isNotBlank() }
            if (correct.size != currentState.correctAnswers.size) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Please fill all correct answers for blanks")) }
                return
            }
            val finalPool = (validPool + correct).distinct()
            variants["fill_in_the_blank"] = FillInTheBlankCase(
                id = "${questionId}_blank",
                textWithBlanks = currentState.textWithBlanks,
                options = finalPool,
                correctAnswers = correct,
                explanation = currentState.explanationText,
                timerSeconds = timerVal,
                category = finalCategory
            )
        }

        // 3. Build Self Evaluated if enabled
        if (currentState.enabledVariants.contains(CaseType.SELF_EVALUATED)) {
            if (currentState.questionText.isBlank()) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Question text cannot be empty")) }
                return
            }
            val validSolutions = currentState.selfSolutions.filter { it.isNotBlank() }
            if (validSolutions.isEmpty()) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Self Evaluated needs at least 1 solution")) }
                return
            }
            variants["self_evaluated"] = SelfEvaluatedCase(
                id = "${questionId}_self",
                question = currentState.questionText,
                expectedAnswersCount = currentState.selfExpectedAnswersCount,
                solutions = validSolutions,
                explanation = currentState.explanationText,
                timerSeconds = timerVal,
                category = finalCategory
            )
        }

        // 4. Build Voice if enabled
        if (currentState.enabledVariants.contains(CaseType.VOICE)) {
            if (currentState.questionText.isBlank()) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Question text cannot be empty")) }
                return
            }
            if (currentState.voiceSolution.isBlank()) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error("Voice solution explanation cannot be empty")) }
                return
            }
            variants["voice"] = VoiceCase(
                id = "${questionId}_voice",
                question = currentState.questionText,
                solution = currentState.voiceSolution,
                explanation = currentState.explanationText,
                timerSeconds = timerVal,
                category = finalCategory
            )
        }

        // Validate that default representation is fully configured and enabled
        val defaultTypeStr = when (currentState.defaultType) {
            CaseType.MULTIPLE_CHOICE -> "multiple_choice"
            CaseType.IMAGE_CHOICE -> "image_choice"
            CaseType.FILL_IN_THE_BLANK -> "fill_in_the_blank"
            CaseType.SELF_EVALUATED -> "self_evaluated"
            CaseType.VOICE -> "voice"
        }
        if (!variants.containsKey(defaultTypeStr)) {
            _state.update { it.copy(saveResult = SaveCaseResult.Error("Default representation type (${currentState.defaultType.name}) must be enabled and fully configured")) }
            return
        }

        val question = UniversalQuestion(
            id = questionId,
            category = finalCategory,
            defaultType = defaultTypeStr,
            variants = variants
        )

        scope.launch {
            try {
                repository.saveQuestion(question)
                _state.update { 
                    CreateCaseState(saveResult = SaveCaseResult.Success)
                }
                loadExistingCategories()
            } catch (e: Exception) {
                _state.update { it.copy(saveResult = SaveCaseResult.Error(e.message ?: "Failed to save question")) }
            }
        }
    }
}
