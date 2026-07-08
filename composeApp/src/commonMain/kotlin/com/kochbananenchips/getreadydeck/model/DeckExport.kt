package com.kochbananenchips.getreadydeck.model

import kotlinx.serialization.Serializable

@Serializable
data class DeckExport(
    val schemaVersion: Int,
    val category: String,
    val questions: List<UniversalQuestion>
)
