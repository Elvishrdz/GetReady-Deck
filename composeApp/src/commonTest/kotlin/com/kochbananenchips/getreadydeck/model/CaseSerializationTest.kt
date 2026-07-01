package com.kochbananenchips.getreadydeck.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CaseSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun testMultipleChoiceCaseSerialization() {
        val original = MultipleChoiceCase(
            id = "mc1",
            question = "Speed of light?",
            options = listOf("300k", "150k"),
            correctIndices = listOf(0),
            explanation = "Light travels fast",
            timerSeconds = 45
        )
        val jsonString = json.encodeToString(CaseSerializer, original)
        val deserialized = json.decodeFromString(CaseSerializer, jsonString)
        
        assertTrue(deserialized is MultipleChoiceCase)
        assertEquals(original.id, deserialized.id)
        assertEquals(original.question, deserialized.question)
        assertEquals(original.options, deserialized.options)
        assertEquals(original.correctIndices, deserialized.correctIndices)
        assertEquals(45, deserialized.timerSeconds)
    }

    @Test
    fun testFillInTheBlankCaseSerialization() {
        val original = FillInTheBlankCase(
            id = "fitb1",
            textWithBlanks = "Kotlin is [blank]",
            options = listOf("nice", "bad"),
            correctAnswers = listOf("nice"),
            explanation = "Indeed nice",
            timerSeconds = null
        )
        val jsonString = json.encodeToString(CaseSerializer, original)
        val deserialized = json.decodeFromString(CaseSerializer, jsonString)
        
        assertTrue(deserialized is FillInTheBlankCase)
        assertEquals(original.id, deserialized.id)
        assertEquals(original.textWithBlanks, deserialized.textWithBlanks)
        assertEquals(original.correctAnswers, deserialized.correctAnswers)
        assertEquals(null, deserialized.timerSeconds)
    }

    @Test
    fun testFallbackToUnknownCase() {
        val futureJson = """
            {
                "id": "future1",
                "type": "drag_and_drop_matching",
                "explanation": "Matching games are awesome",
                "leftColumn": ["A", "B"],
                "rightColumn": ["1", "2"]
            }
        """.trimIndent()
        
        val deserialized = json.decodeFromString(CaseSerializer, futureJson)
        
        assertTrue(deserialized is UnknownCase)
        assertEquals("future1", deserialized.id)
        assertEquals("drag_and_drop_matching", deserialized.type)
        assertEquals("Matching games are awesome", deserialized.explanation)
        assertEquals(null, deserialized.timerSeconds)
    }
}
