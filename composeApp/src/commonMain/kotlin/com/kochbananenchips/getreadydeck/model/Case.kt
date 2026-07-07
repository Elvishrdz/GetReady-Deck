package com.kochbananenchips.getreadydeck.model

import kotlinx.serialization.*
import kotlinx.serialization.json.*

@Serializable(with = CaseSerializer::class)
sealed interface Case {
    val id: String
    val type: String
    val explanation: String
    val timerSeconds: Int?
    val category: String
}

object CaseSerializer : JsonContentPolymorphicSerializer<Case>(Case::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Case> {
        val type = element.jsonObject["type"]?.jsonPrimitive?.content
        return when (type) {
            "multiple_choice" -> MultipleChoiceCase.serializer()
            "image_choice" -> ImageChoiceCase.serializer()
            "fill_in_the_blank" -> FillInTheBlankCase.serializer()
            "placeholder" -> PlaceholderCase.serializer()
            "self_evaluated" -> SelfEvaluatedCase.serializer()
            "voice" -> VoiceCase.serializer()
            else -> UnknownCase.serializer()
        }
    }
}

@Serializable
data class PlaceholderCase(
    override val id: String,
    override val type: String = "placeholder",
    override val explanation: String = "",
    override val timerSeconds: Int? = null,
    override val category: String = "Unassigned"
) : Case

@Serializable
data class UnknownCase(
    override val id: String,
    override val type: String,
    override val explanation: String = "This case type is not supported in this version of the app. Please update.",
    override val timerSeconds: Int? = null,
    override val category: String = "Unassigned"
) : Case

@Serializable
data class MultipleChoiceCase(
    override val id: String,
    val question: String,
    val options: List<String>,
    val correctIndices: List<Int>,
    override val explanation: String,
    override val type: String = "multiple_choice",
    override val timerSeconds: Int? = null,
    override val category: String = "Unassigned"
) : Case

@Serializable
data class ImageChoiceCase(
    override val id: String,
    val question: String,
    val options: List<ImageOption>,
    val correctIndices: List<Int>,
    override val explanation: String,
    override val type: String = "image_choice",
    override val timerSeconds: Int? = null,
    override val category: String = "Unassigned"
) : Case

@Serializable
data class ImageOption(
    val label: String,
    val imagePath: String
)

@Serializable
data class FillInTheBlankCase(
    override val id: String,
    val textWithBlanks: String, // e.g., "Kotlin is a [blank] language developed by [blank]."
    val options: List<String>, // Words pool
    val correctAnswers: List<String>, // Answers in order matching the blanks
    override val explanation: String,
    override val type: String = "fill_in_the_blank",
    override val timerSeconds: Int? = null,
    override val category: String = "Unassigned"
) : Case

@Serializable
data class SelfEvaluatedCase(
    override val id: String,
    val question: String,
    val expectedAnswersCount: Int,
    val solutions: List<String>,
    override val explanation: String,
    override val type: String = "self_evaluated",
    override val timerSeconds: Int? = null,
    override val category: String = "Unassigned"
) : Case

@Serializable
data class VoiceCase(
    override val id: String,
    val question: String,
    val solution: String,
    override val explanation: String,
    override val type: String = "voice",
    override val timerSeconds: Int? = null,
    override val category: String = "Unassigned"
) : Case

@Serializable
data class UniversalQuestion(
    val id: String,
    val category: String = "Unassigned",
    val defaultType: String,
    val variants: Map<String, Case>
)
