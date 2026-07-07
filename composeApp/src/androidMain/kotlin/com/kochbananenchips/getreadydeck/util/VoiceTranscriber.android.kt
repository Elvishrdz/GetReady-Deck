package com.kochbananenchips.getreadydeck.util

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import android.util.Base64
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
                val base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP)
                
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

                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                
                connection.outputStream.use { os ->
                    os.write(jsonRequestBody.toByteArray(Charsets.UTF_8))
                }

                val responseCode = connection.responseCode
                if (responseCode != HttpURLConnection.HTTP_OK) {
                    val errorDetail = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                    return@withContext "Error: API returned status $responseCode\nDetails: $errorDetail"
                }

                val responseBody = connection.inputStream.bufferedReader().use { it.readText() }

                val jsonElement = Json.parseToJsonElement(responseBody)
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
