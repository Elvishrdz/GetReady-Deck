package com.kochbananenchips.getreadydeck.util

import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

actual class VoiceTranscriber actual constructor() {

    actual suspend fun transcribe(audioFilePath: String, apiKey: String): String {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val file = File(audioFilePath)
                if (!file.exists()) return@withContext "Error: Audio file not found at $audioFilePath"
                
                val bytes = file.readBytes()
                val base64Data = Base64.getEncoder().encodeToString(bytes)
                
                val mimeType = when (file.extension.lowercase()) {
                    "wav" -> "audio/wav"
                    "m4a" -> "audio/mp4"
                    "aac" -> "audio/aac"
                    else -> "audio/wav"
                }

                val jsonRequestBody = """
                {
                  "contents": [{
                    "parts": [
                      {
                        "text": "Transcribe this audio exactly into text. Return ONLY the transcribed text. Do not add any greeting, explanation, or commentary."
                      },
                      {
                        "inlineData": {
                          "mimeType": "$mimeType",
                          "data": "$base64Data"
                        }
                      }
                    ]
                  }]
                }
                """.trimIndent()

                val client = HttpClient.newHttpClient()
                val request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonRequestBody))
                    .build()

                val response = client.send(request, HttpResponse.BodyHandlers.ofString())
                if (response.statusCode() != 200) {
                    return@withContext "Error: API returned status ${response.statusCode()}\nDetails: ${response.body()}"
                }

                // Decode JSON using kotlinx.serialization
                val jsonElement = Json.parseToJsonElement(response.body())
                val candidates = jsonElement.jsonObject["candidates"]?.jsonArray
                val firstCandidate = candidates?.getOrNull(0)?.jsonObject
                val content = firstCandidate?.get("content")?.jsonObject
                val parts = content?.get("parts")?.jsonArray
                val textPart = parts?.getOrNull(0)?.jsonObject?.get("text")?.jsonPrimitive?.content
                
                textPart?.trim() ?: "Error: Failed to parse transcription from response."
            } catch (e: Exception) {
                e.printStackTrace()
                "Error: ${e.message}"
            }
        }
    }
}
