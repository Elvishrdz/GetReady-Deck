package com.kochbananenchips.getreadydeck.util

expect class VoiceTranscriber() {
    suspend fun transcribe(audioFilePath: String, apiKey: String): String
}
