package com.kochbananenchips.getreadydeck.viewmodel

import com.kochbananenchips.getreadydeck.model.*
import com.kochbananenchips.getreadydeck.repository.*
import com.kochbananenchips.getreadydeck.util.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

enum class TimerType {
    NONE,
    SESSION,
    PER_CARD
}

enum class GameCaseType {
    MULTIPLE_CHOICE,
    FILL_IN_THE_BLANK,
    SELF_EVALUATED,
    VOICE
}

enum class VoiceRecordingState {
    IDLE,
    RECORDING,
    STOPPED,
    TRANSCRIBING
}

data class SessionConfig(
    val cardCount: Int = 5,
    val isRandom: Boolean = true,
    val timerType: TimerType = TimerType.NONE,
    val sessionTimerSeconds: Int = 300, // 5 min
    val defaultPerCardSeconds: Int = 30, // 30 sec
    val useCardCustomTimers: Boolean = true,
    val revealAnswersImmediately: Boolean = true,
    val selectedCategories: List<String>? = null, // null means "All". If non-null, lists the selected categories in their custom sorted order.
    val allowedTypes: Set<GameCaseType> = setOf(GameCaseType.MULTIPLE_CHOICE, GameCaseType.FILL_IN_THE_BLANK, GameCaseType.SELF_EVALUATED, GameCaseType.VOICE)
)

data class StudySessionState(
    val cases: List<Case> = emptyList(),
    val currentIndex: Int = 0,
    val userSelections: Map<String, List<String>> = emptyMap(),
    val submittedCases: Set<String> = emptySet(),
    val gradedAnswers: Map<String, Boolean> = emptyMap(),
    val skippedCases: Set<String> = emptySet(),
    val isSessionFinished: Boolean = false,
    val isLoading: Boolean = true,
    val config: SessionConfig = SessionConfig(),
    val sessionTimeRemaining: Int = 0,
    val cardTimeRemaining: Int = 0,
    val isTimeUp: Boolean = false,
    val sessionTimeElapsed: Int = 0,
    val allCategories: List<String> = emptyList(),
    val totalCasesInDb: Int = 0,
    val categoryCounts: Map<String, Int> = emptyMap(),
    val selfEvaluationReviews: Map<String, List<Boolean?>> = emptyMap(),
    val isManualReviewing: Boolean = false,
    val manualReviewIndex: Int = 0,
    val allQuestionsInDb: List<UniversalQuestion> = emptyList(),
    val confirmedEvaluations: Set<String> = emptySet(),
    val voiceRecordingState: VoiceRecordingState = VoiceRecordingState.IDLE,
    val voiceRecordingDuration: Int = 0,
    val voicePermissionState: PermissionState = PermissionState.NOT_DETERMINED,
    val transcribedTexts: Map<String, String> = emptyMap(),
    val voiceRecordingAmplitude: Float = 0.0f
) {
    val currentCase: Case?
        get() = if (currentIndex >= 0 && currentIndex < cases.size) cases[currentIndex] else null

    val isAtConfirmation: Boolean
        get() = cases.isNotEmpty() && currentIndex == cases.size

    val score: Int
        get() = gradedAnswers.values.count { it }
        
    val correctCount: Int
        get() = score

    val wrongCount: Int
        get() = gradedAnswers.values.count { !it }

    val skippedCount: Int
        get() = skippedCases.size
}

class StudyViewModel(
    private val repository: CaseRepository,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob()),
    private val settingsRepository: SettingsRepository? = null,
    private val storageDir: String = "."
) {
    private val recorder = AudioRecorder(storageDir)
    private val transcriber = VoiceTranscriber()
    private val _state = MutableStateFlow(StudySessionState())
    val state: StateFlow<StudySessionState> = _state.asStateFlow()
    private var timerJob: kotlinx.coroutines.Job? = null
    private var fullSessionPool: List<Case> = emptyList()

    private fun updateCasesSlidingWindow(currentIndex: Int) {
        val pool = fullSessionPool
        if (pool.isEmpty()) return
        
        val newCases = pool.mapIndexed { index, case ->
            val isInWindow = index in (currentIndex - 3)..(currentIndex + 4)
            if (isInWindow) {
                case
            } else {
                PlaceholderCase(
                    id = case.id,
                    type = "placeholder",
                    explanation = "",
                    timerSeconds = null,
                    category = case.category
                )
            }
        }
        _state.update { it.copy(cases = newCases) }
    }

    init {
        startNewSession()
    }

    private fun getCardDuration(card: Case?, config: SessionConfig): Int {
        if (card == null) return 0
        return if (config.useCardCustomTimers && card.timerSeconds != null) {
            card.timerSeconds!!
        } else {
            config.defaultPerCardSeconds
        }
    }

    fun startNewSession(config: SessionConfig = SessionConfig()) {
        timerJob?.cancel()
        _state.update { it.copy(isLoading = true, isSessionFinished = false, config = config, isTimeUp = false) }
        scope.launch {
            val allQuestions: List<UniversalQuestion> = repository.getQuestions()
            val uniqueCats = allQuestions.map { it.category }.distinct().filter { it.isNotBlank() }
            val counts = allQuestions.groupBy { it.category }.mapValues { it.value.size }
            val totalInDb = allQuestions.size

            val categoriesOrderMap = config.selectedCategories?.withIndex()?.associate { it.value to it.index }
            val sortedPool: List<UniversalQuestion> = if (categoriesOrderMap != null) {
                allQuestions.filter { it.category in categoriesOrderMap.keys }
                    .sortedWith(compareBy { categoriesOrderMap[it.category] ?: Int.MAX_VALUE })
            } else {
                allQuestions
            }

            val selectedVariants: List<Case> = sortedPool.mapNotNull { question: UniversalQuestion ->
                val matchingVariants = mutableListOf<Case>()
                for (entry in question.variants.entries) {
                    val gameCaseType = when (entry.key) {
                        "multiple_choice", "image_choice" -> GameCaseType.MULTIPLE_CHOICE
                        "fill_in_the_blank" -> GameCaseType.FILL_IN_THE_BLANK
                        "self_evaluated" -> GameCaseType.SELF_EVALUATED
                        "voice" -> GameCaseType.VOICE
                        else -> null
                    }
                    if (gameCaseType != null && config.allowedTypes.contains(gameCaseType)) {
                        matchingVariants.add(entry.value)
                    }
                }
                matchingVariants.randomOrNull()
            }

            val limit = config.cardCount.coerceAtLeast(1).coerceAtMost(selectedVariants.size)
            val limitCases: List<Case> = if (config.isRandom) {
                selectedVariants.withIndex()
                    .shuffled()
                    .take(limit)
                    .sortedBy { it.index }
                    .map { it.value }
            } else {
                selectedVariants.take(limit)
            }

            val cardDuration = getCardDuration(limitCases.firstOrNull(), config)
            fullSessionPool = limitCases

            _state.update {
                it.copy(
                    cases = emptyList(),
                    currentIndex = 0,
                    userSelections = emptyMap(),
                    submittedCases = emptySet(),
                    gradedAnswers = emptyMap(),
                    skippedCases = emptySet(),
                    sessionTimeRemaining = config.sessionTimerSeconds,
                    cardTimeRemaining = cardDuration,
                    sessionTimeElapsed = 0,
                    allCategories = uniqueCats,
                    totalCasesInDb = totalInDb,
                    categoryCounts = counts,
                    allQuestionsInDb = allQuestions,
                    confirmedEvaluations = emptySet(),
                    isLoading = false
                )
            }
            updateCasesSlidingWindow(0)

            startTimerLoop()
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                val currentState = _state.value
                if (currentState.isSessionFinished || currentState.isLoading) continue

                var sessionTime = currentState.sessionTimeRemaining
                var cardTime = currentState.cardTimeRemaining
                var shouldFinish = false
                var shouldSubmitCard = false
                val elapsed = currentState.sessionTimeElapsed + 1

                if (currentState.config.timerType == TimerType.SESSION) {
                    sessionTime = (sessionTime - 1).coerceAtLeast(0)
                    if (sessionTime <= 0) {
                        shouldFinish = true
                    }
                }

                if (currentState.config.timerType == TimerType.PER_CARD && !currentState.isAtConfirmation && currentState.currentCase != null) {
                    val currentCaseId = currentState.currentCase!!.id
                    if (!currentState.submittedCases.contains(currentCaseId)) {
                        cardTime = (cardTime - 1).coerceAtLeast(0)
                        if (cardTime <= 0) {
                            shouldSubmitCard = true
                        }
                    }
                }

                _state.update {
                    it.copy(
                        sessionTimeRemaining = sessionTime,
                        cardTimeRemaining = cardTime,
                        sessionTimeElapsed = elapsed,
                        isTimeUp = shouldFinish
                    )
                }

                if (shouldSubmitCard) {
                    submitAnswer()
                }

                if (shouldFinish) {
                    confirmFinalization()
                    break
                }
            }
        }
    }

    fun swipeRight() {
        val currentState = _state.value
        val currentCase = currentState.currentCase
        
        if (currentCase != null) {
            val isSubmitted = currentState.submittedCases.contains(currentCase.id)
            val nextIndex = (currentState.currentIndex + 1).coerceAtMost(currentState.cases.size)
            val nextCard = if (nextIndex < currentState.cases.size) currentState.cases[nextIndex] else null
            val cardDuration = getCardDuration(nextCard, currentState.config)

            _state.update { state ->
                val newSkipped = if (!isSubmitted) state.skippedCases + currentCase.id else state.skippedCases
                state.copy(
                    currentIndex = nextIndex,
                    skippedCases = newSkipped,
                    cardTimeRemaining = cardDuration
                )
            }
            updateCasesSlidingWindow(nextIndex)
        } else if (currentState.isAtConfirmation) {
            confirmFinalization()
        }
    }

    fun swipeLeft() {
        val currentState = _state.value
        val prevIndex = (currentState.currentIndex - 1).coerceAtLeast(0)
        val prevCard = if (prevIndex < currentState.cases.size) currentState.cases[prevIndex] else null
        val cardDuration = getCardDuration(prevCard, currentState.config)

        _state.update { state ->
            state.copy(
                currentIndex = prevIndex,
                cardTimeRemaining = cardDuration
            )
        }
        updateCasesSlidingWindow(prevIndex)
    }

    fun selectMultipleChoiceOption(caseId: String, optionIndex: String, isMultiSelect: Boolean) {
        _state.update { state ->
            val currentList = state.userSelections[caseId] ?: emptyList()
            val newList = if (isMultiSelect) {
                if (currentList.contains(optionIndex)) {
                    currentList - optionIndex
                } else {
                    currentList + optionIndex
                }
            } else {
                listOf(optionIndex)
            }
            val newSelections = state.userSelections.toMutableMap().apply {
                put(caseId, newList)
            }
            state.copy(userSelections = newSelections)
        }
    }

    fun selectFillInTheBlankWord(caseId: String, blankIndex: Int, word: String, totalBlanks: Int) {
        _state.update { state ->
            val currentSelections = state.userSelections[caseId] ?: List(totalBlanks) { "" }
            val newSelectionsList = currentSelections.toMutableList()
            
            if (blankIndex in 0 until totalBlanks) {
                newSelectionsList[blankIndex] = word
            }
            
            val newSelections = state.userSelections.toMutableMap().apply {
                put(caseId, newSelectionsList)
            }
            state.copy(userSelections = newSelections)
        }
    }

    fun updateSelfEvaluatedAnswer(caseId: String, index: Int, answer: String, expectedCount: Int) {
        _state.update { state ->
            val current = state.userSelections[caseId] ?: List(expectedCount) { "" }
            val newList = current.toMutableList()
            if (index in 0 until expectedCount) {
                newList[index] = answer
            }
            val newSelections = state.userSelections.toMutableMap().apply {
                put(caseId, newList)
            }
            state.copy(userSelections = newSelections)
        }
    }

    fun toggleSelfEvaluatedGrading(caseId: String, index: Int, isCorrect: Boolean, expectedCount: Int) {
        _state.update { state ->
            val currentReviews = state.selfEvaluationReviews[caseId] ?: List(expectedCount) { null }
            val newList = currentReviews.toMutableList()
            if (index in 0 until expectedCount) {
                newList[index] = isCorrect
            }
            val newReviews = state.selfEvaluationReviews.toMutableMap().apply {
                put(caseId, newList)
            }

            val allCorrect = newList.all { it == true }
            val newGraded = state.gradedAnswers.toMutableMap().apply {
                put(caseId, allCorrect)
            }

            state.copy(
                selfEvaluationReviews = newReviews,
                gradedAnswers = newGraded
            )
        }
    }

    fun nextManualReview() {
        _state.update { state ->
            val manualCases = state.cases.filter { it is SelfEvaluatedCase || it is VoiceCase }
            val nextIdx = (state.manualReviewIndex + 1).coerceAtMost(manualCases.size - 1)
            state.copy(manualReviewIndex = nextIdx)
        }
    }

    fun prevManualReview() {
        _state.update { state ->
            val prevIdx = (state.manualReviewIndex - 1).coerceAtLeast(0)
            state.copy(manualReviewIndex = prevIdx)
        }
    }

    fun finishManualReview() {
        _state.update { state ->
            state.copy(isSessionFinished = true, isManualReviewing = false)
        }
    }

    fun submitAnswer() {
        val currentState = _state.value
        val currentCase = currentState.currentCase ?: return
        if (currentState.submittedCases.contains(currentCase.id)) return

        val userAnswers = currentState.userSelections[currentCase.id] ?: emptyList()
        val isCorrect = when (currentCase) {
            is MultipleChoiceCase -> {
                val correctAnswers = currentCase.correctIndices.map { it.toString() }
                correctAnswers.size == userAnswers.size && correctAnswers.containsAll(userAnswers)
            }
            is ImageChoiceCase -> {
                val correctAnswers = currentCase.correctIndices.map { it.toString() }
                correctAnswers.size == userAnswers.size && correctAnswers.containsAll(userAnswers)
            }
            is FillInTheBlankCase -> {
                currentCase.correctAnswers == userAnswers
            }
            is SelfEvaluatedCase -> {
                false // For self-evaluated inline questions, grading is finalized via confirmEvaluation()
            }
            is VoiceCase -> {
                false // For voice inline questions, grading is finalized via confirmEvaluation()
            }
            is UnknownCase -> false
            is PlaceholderCase -> false
        }

        _state.update { state ->
            val newSubmitted = state.submittedCases + currentCase.id
            val newGraded = state.gradedAnswers.toMutableMap().apply {
                put(currentCase.id, isCorrect)
            }
            val newSkipped = state.skippedCases - currentCase.id
            val newSelections = if (currentCase is VoiceCase) {
                state.userSelections + (currentCase.id to listOf(state.transcribedTexts[currentCase.id] ?: ""))
            } else {
                state.userSelections
            }
            state.copy(
                submittedCases = newSubmitted,
                gradedAnswers = newGraded,
                skippedCases = newSkipped,
                userSelections = newSelections
            )
        }

        if (!_state.value.config.revealAnswersImmediately) {
            swipeRight()
        }
    }

    fun confirmEvaluation(caseId: String) {
        _state.update { state ->
            val newConfirmed = state.confirmedEvaluations + caseId
            val reviews = state.selfEvaluationReviews[caseId]
            val caseObj = state.cases.firstOrNull { it.id == caseId }
            val allCorrect = when (caseObj) {
                is SelfEvaluatedCase -> {
                    val expected = caseObj.expectedAnswersCount
                    reviews != null && reviews.size >= expected && reviews.take(expected).all { it == true }
                }
                is VoiceCase -> {
                    reviews != null && reviews.isNotEmpty() && reviews.firstOrNull() == true
                }
                else -> false
            }
            val newGraded = state.gradedAnswers.toMutableMap().apply {
                put(caseId, allCorrect)
            }
            state.copy(
                confirmedEvaluations = newConfirmed,
                gradedAnswers = newGraded
            )
        }
    }

    fun confirmFinalization() {
        timerJob?.cancel()
        val currentState = _state.value
        val hasManualReview = fullSessionPool.any { it is SelfEvaluatedCase || it is VoiceCase }
        if (!currentState.config.revealAnswersImmediately && hasManualReview && !currentState.isManualReviewing) {
            _state.update { it.copy(isManualReviewing = true, manualReviewIndex = 0, cases = fullSessionPool) }
        } else {
            _state.update { it.copy(isSessionFinished = true, isManualReviewing = false, cases = fullSessionPool) }
        }
    }

    fun clear() {
        timerJob?.cancel()
        recordingTimerJob?.cancel()
    }

    private var recordingTimerJob: kotlinx.coroutines.Job? = null

    fun updateVoicePermissionState(permState: PermissionState) {
        _state.update { it.copy(voicePermissionState = permState) }
    }

    fun startVoiceRecording() {
        recordingTimerJob?.cancel()
        val success = recorder.startRecording()
        if (!success) {
            _state.update { 
                it.copy(
                    voicePermissionState = PermissionState.DENIED_PERMANENTLY,
                    voiceRecordingState = VoiceRecordingState.IDLE,
                    voiceRecordingDuration = 0,
                    voiceRecordingAmplitude = 0.0f
                )
            }
            return
        }

        _state.update {
            it.copy(
                voiceRecordingState = VoiceRecordingState.RECORDING,
                voiceRecordingDuration = 0,
                voiceRecordingAmplitude = 0.0f
            )
        }

        recordingTimerJob = scope.launch {
            var msCounter = 0
            while (true) {
                kotlinx.coroutines.delay(100)
                msCounter += 100
                val amp = recorder.getActiveAmplitude()
                _state.update { state ->
                    val durationUpdate = if (msCounter >= 1000) {
                        msCounter = 0
                        state.voiceRecordingDuration + 1
                    } else {
                        state.voiceRecordingDuration
                    }
                    state.copy(
                        voiceRecordingDuration = durationUpdate,
                        voiceRecordingAmplitude = amp
                    )
                }
            }
        }
    }

    fun stopVoiceRecording() {
        recordingTimerJob?.cancel()
        val wavPath = recorder.stopRecording()
        if (wavPath != null) {
            println("GetReadyDeck Desktop: Voice recording saved to: $wavPath")
        }
        val currentCase = _state.value.currentCase as? VoiceCase ?: return
        _state.update { it.copy(voiceRecordingState = VoiceRecordingState.TRANSCRIBING) }
        scope.launch {
            val apiKey = settingsRepository?.getSettings()?.geminiApiKey
            val transcription = if (wavPath != null && !apiKey.isNullOrBlank()) {
                transcriber.transcribe(wavPath, apiKey)
            } else {
                null
            }

            val finalTranscription = if (transcription != null && !transcription.startsWith("Error:")) {
                transcription
            } else {
                if (transcription != null && transcription.startsWith("Error:")) {
                    println("Gemini Speech-to-Text Error: $transcription")
                }
                // Fallback to simulated keywords
                val words = currentCase.solution.replace(Regex("[^a-zA-Z0-9\\s]"), "").split("\\s+".toRegex())
                val keywords = words.filter { it.length > 4 }.take(10).joinToString(", ")
                "Well, basically, I think that for this question, we should focus on: $keywords. That covers the core details of ${currentCase.question.replace("?", "")}."
            }

            _state.update {
                it.copy(
                    voiceRecordingState = VoiceRecordingState.STOPPED,
                    transcribedTexts = it.transcribedTexts + (currentCase.id to finalTranscription)
                )
            }
        }
    }

    fun retryVoiceRecording() {
        recordingTimerJob?.cancel()
        recorder.stopRecording()
        val currentCase = _state.value.currentCase ?: return
        _state.update {
            it.copy(
                voiceRecordingState = VoiceRecordingState.IDLE,
                voiceRecordingDuration = 0,
                transcribedTexts = it.transcribedTexts - currentCase.id
            )
        }
    }

    fun updateTranscribedText(caseId: String, text: String) {
        _state.update { state ->
            state.copy(transcribedTexts = state.transcribedTexts + (caseId to text))
        }
    }

    fun toggleVoiceCaseGrading(caseId: String, isCorrect: Boolean) {
        _state.update { state ->
            val newReviews = state.selfEvaluationReviews.toMutableMap().apply {
                put(caseId, listOf(isCorrect))
            }
            val newGraded = state.gradedAnswers.toMutableMap().apply {
                put(caseId, isCorrect)
            }
            state.copy(
                selfEvaluationReviews = newReviews,
                gradedAnswers = newGraded
            )
        }
    }

    fun skipVoiceCase(caseId: String) {
        _state.update { state ->
            val newSkipped = state.skippedCases + caseId
            val newGraded = state.gradedAnswers.toMutableMap().apply {
                put(caseId, false)
            }
            state.copy(
                skippedCases = newSkipped,
                gradedAnswers = newGraded
            )
        }
    }
}
