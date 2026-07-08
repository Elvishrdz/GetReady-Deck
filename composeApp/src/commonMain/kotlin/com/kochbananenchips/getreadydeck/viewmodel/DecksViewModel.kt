package com.kochbananenchips.getreadydeck.viewmodel

import com.kochbananenchips.getreadydeck.model.*
import com.kochbananenchips.getreadydeck.repository.CaseRepository
import com.kochbananenchips.getreadydeck.util.FileHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.*
import kotlinx.serialization.builtins.ListSerializer

data class DecksState(
    val categories: List<String> = emptyList(),
    val categoryCounts: Map<String, Int> = emptyMap(),
    val isLoading: Boolean = false,
    
    // Warning state for migration
    val showMigrationWarning: Boolean = false,
    val migrationWarningMessage: String = "",
    
    // Dialog state
    val showMessageDialog: Boolean = false,
    val messageDialogTitle: String = "",
    val messageDialogBody: String = ""
)

class DecksViewModel(
    private val repository: CaseRepository,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {
    private val _state = MutableStateFlow(DecksState())
    val state: StateFlow<DecksState> = _state.asStateFlow()
    
    private val fileHelper = FileHelper()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Temporary storage for parsed questions before migration approval
    private var pendingQuestionsToImport: List<UniversalQuestion>? = null

    init {
        loadDecks()
    }

    fun loadDecks() {
        _state.update { it.copy(isLoading = true) }
        scope.launch {
            try {
                val questions = repository.getQuestions()
                val uniqueCats = questions.map { it.category }.distinct().filter { it.isNotBlank() }
                val counts = questions.groupBy { it.category }.mapValues { it.value.size }
                _state.update {
                    it.copy(
                        categories = uniqueCats,
                        categoryCounts = counts,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun exportDeck(category: String) {
        scope.launch {
            try {
                val allQuestions = repository.getQuestions()
                val categoryQuestions = allQuestions.filter { it.category == category }
                if (categoryQuestions.isEmpty()) {
                    showDialog("Export Error", "No questions found in category '$category'.")
                    return@launch
                }
                
                val deckExport = DeckExport(
                    schemaVersion = 1,
                    category = category,
                    questions = categoryQuestions
                )
                val jsonString = json.encodeToString(DeckExport.serializer(), deckExport)
                
                val defaultFilename = "deck_${category.lowercase().replace(" ", "_")}.json"
                fileHelper.saveText(defaultFilename, jsonString) { success ->
                    if (success) {
                        showDialog("Export Success", "Deck '$category' exported successfully.")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showDialog("Export Error", "Failed to export deck: ${e.message}")
            }
        }
    }

    fun importDeck() {
        scope.launch {
            fileHelper.pickAndReadText { jsonString ->
                if (jsonString.isNullOrBlank()) return@pickAndReadText
                
                try {
                    val root = json.parseToJsonElement(jsonString)
                    if (root is JsonObject) {
                        val versionElement = root["schemaVersion"]?.jsonPrimitive?.intOrNull
                        if (versionElement == null) {
                            // Older schema without version
                            prepareMigration(jsonString, "unknown", isLegacyFormat = true)
                        } else {
                            when {
                                versionElement == 1 -> {
                                    val deckExport = json.decodeFromString(DeckExport.serializer(), jsonString)
                                    executeImport(deckExport.questions)
                                }
                                versionElement > 1 -> {
                                    showDialog(
                                        "Unsupported Version",
                                        "This deck uses a newer schema version (version $versionElement) that is not supported by this version of the app. Please update your application."
                                    )
                                }
                                else -> {
                                    // Older schema version < 1
                                    prepareMigration(jsonString, versionElement.toString(), isLegacyFormat = false)
                                }
                            }
                        }
                    } else if (root is JsonArray) {
                        // Old direct array of cases (version 0 / legacy format)
                        prepareMigration(jsonString, "legacy array", isLegacyFormat = true)
                    } else {
                        showDialog("Import Error", "Invalid deck file structure.")
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    showDialog("Import Error", "Failed to parse deck file: ${e.message}")
                }
            }
        }
    }

    private fun prepareMigration(jsonString: String, version: String, isLegacyFormat: Boolean) {
        try {
            val questions = if (isLegacyFormat) {
                // Try decoding as legacy list of cases
                val legacyCases = json.decodeFromString(ListSerializer(CaseSerializer), jsonString)
                legacyCases.map { case ->
                    UniversalQuestion(
                        id = case.id,
                        category = case.category,
                        defaultType = case.type,
                        variants = mapOf(case.type to case)
                    )
                }
            } else {
                // Older schema with questions list
                val jsonObject = json.parseToJsonElement(jsonString).jsonObject
                val questionsArray = jsonObject["questions"] ?: throw Exception("Missing questions field in deck")
                json.decodeFromJsonElement(ListSerializer(UniversalQuestion.serializer()), questionsArray)
            }
            
            pendingQuestionsToImport = questions
            
            _state.update {
                it.copy(
                    showMigrationWarning = true,
                    migrationWarningMessage = "Este deck utiliza un formato (schema) de una versión anterior ($version). Intentaremos migrar el formato para que funcione en esta versión, pero te recomendamos hacer una copia de seguridad de tus datos por si ocurren daños durante la migración. ¿Deseas continuar?"
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            showDialog("Import Error", "Failed to parse and migrate legacy schema: ${e.message}")
        }
    }

    fun confirmMigration() {
        val questions = pendingQuestionsToImport
        pendingQuestionsToImport = null
        _state.update { it.copy(showMigrationWarning = false) }
        
        if (questions != null) {
            executeImport(questions)
        }
    }

    fun cancelMigration() {
        pendingQuestionsToImport = null
        _state.update { it.copy(showMigrationWarning = false) }
    }

    private fun executeImport(questions: List<UniversalQuestion>) {
        _state.update { it.copy(isLoading = true) }
        scope.launch {
            try {
                // Let's check how many are new vs updated (comparing content)
                val currentQuestions = repository.getQuestions()
                
                var addedCount = 0
                var updatedCount = 0
                val totalReviewed = questions.size
                
                for (q in questions) {
                    val existingQ = currentQuestions.firstOrNull { it.id == q.id }
                    if (existingQ == null) {
                        addedCount++
                    } else if (existingQ != q) {
                        updatedCount++
                    }
                }
                
                repository.saveQuestions(questions)
                loadDecks()
                
                val affectedCount = addedCount + updatedCount
                showDialog(
                    "Import Success",
                    "Deck imported successfully!\n\n" +
                    "Total reviewed: $totalReviewed questions\n" +
                    "Really affected: $affectedCount questions\n" +
                    "Added (new): $addedCount questions\n" +
                    "Updated (modified): $updatedCount questions"
                )
            } catch (e: Exception) {
                e.printStackTrace()
                showDialog("Import Error", "Failed to import questions: ${e.message}")
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun dismissMessageDialog() {
        _state.update { it.copy(showMessageDialog = false) }
    }

    private fun showDialog(title: String, body: String) {
        _state.update {
            it.copy(
                showMessageDialog = true,
                messageDialogTitle = title,
                messageDialogBody = body
            )
        }
    }
}
