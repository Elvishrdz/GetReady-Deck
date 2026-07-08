@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
package com.kochbananenchips.getreadydeck.util

import platform.Foundation.*
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

actual class VoiceTranscriber actual constructor() {

    actual suspend fun transcribe(audioFilePath: String, apiKey: String): String {
        return withContext(Dispatchers.Default) {
            try {
                val fileManager = NSFileManager.defaultManager
                if (!fileManager.fileExistsAtPath(audioFilePath)) {
                    return@withContext "Error: Audio file not found at $audioFilePath"
                }

                val data = NSData.dataWithContentsOfFile(audioFilePath) ?: return@withContext "Error: Could not read audio file"
                val base64Data = data.base64EncodedStringWithOptions(0UL)

                val fileExtension = audioFilePath.substringAfterLast(".").lowercase()
                val mimeType = when (fileExtension) {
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

                val urlString = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"
                val url = NSURL.URLWithString(urlString) ?: return@withContext "Error: Invalid API URL"

                val request = NSMutableURLRequest.requestWithURL(url).apply {
                    setHTTPMethod("POST")
                    setValue("application/json", forHTTPHeaderField = "Content-Type")
                    val bodyData = (jsonRequestBody as NSString).dataUsingEncoding(NSUTF8StringEncoding)
                    setHTTPBody(bodyData)
                }

                val result = kotlinx.coroutines.suspendCancellableCoroutine<String> { continuation ->
                    val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { taskData, response, error ->
                        if (error != null) {
                            continuation.resumeWith(Result.success("Error: ${error.localizedDescription}"))
                            return@dataTaskWithRequest
                        }
                        if (taskData == null) {
                            continuation.resumeWith(Result.success("Error: No response data received"))
                            return@dataTaskWithRequest
                        }
                        val httpResponse = response as? NSHTTPURLResponse
                        val statusCode = httpResponse?.statusCode ?: 0
                        val rawBody = NSString.create(data = taskData, encoding = NSUTF8StringEncoding)?.toString() ?: ""
                        
                        if (statusCode != 200L) {
                            continuation.resumeWith(Result.success("Error: API returned status $statusCode\nDetails: $rawBody"))
                            return@dataTaskWithRequest
                        }

                        try {
                            val jsonElement = Json.parseToJsonElement(rawBody)
                            val candidates = jsonElement.jsonObject["candidates"]?.jsonArray
                            val firstCandidate = candidates?.getOrNull(0)?.jsonObject
                            val content = firstCandidate?.get("content")?.jsonObject
                            val parts = content?.get("parts")?.jsonArray
                            val textPart = parts?.getOrNull(0)?.jsonObject?.get("text")?.jsonPrimitive?.content
                            
                            val textResult = textPart?.trim() ?: "Error: Failed to parse transcription from response."
                            continuation.resumeWith(Result.success(textResult))
                        } catch (e: Exception) {
                            continuation.resumeWith(Result.success("Error: ${e.message}"))
                        }
                    }
                    task.resume()
                    continuation.invokeOnCancellation {
                        task.cancel()
                    }
                }
                result
            } catch (e: Exception) {
                e.printStackTrace()
                "Error: ${e.message}"
            }
        }
    }
}
