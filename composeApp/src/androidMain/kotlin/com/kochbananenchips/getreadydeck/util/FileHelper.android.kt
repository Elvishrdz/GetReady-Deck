package com.kochbananenchips.getreadydeck.util

import android.net.Uri
import com.kochbananenchips.getreadydeck.MainActivity
import java.io.BufferedReader
import java.io.InputStreamReader

actual class FileHelper actual constructor() {
    actual fun pickAndReadText(onResult: (String?) -> Unit) {
        val activity = MainActivity.instance
        if (activity == null) {
            onResult(null)
            return
        }

        activity.pickJsonFile { uri ->
            if (uri != null) {
                try {
                    val inputStream = activity.contentResolver.openInputStream(uri)
                    if (inputStream != null) {
                        val reader = BufferedReader(InputStreamReader(inputStream, "UTF-8"))
                        val content = reader.use { it.readText() }
                        onResult(content)
                    } else {
                        onResult(null)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    onResult(null)
                }
            } else {
                onResult(null)
            }
        }
    }

    actual fun saveText(defaultFilename: String, content: String, onResult: (Boolean) -> Unit) {
        val activity = MainActivity.instance
        if (activity == null) {
            onResult(false)
            return
        }

        activity.saveJsonFile(defaultFilename) { uri ->
            if (uri != null) {
                try {
                    val outputStream = activity.contentResolver.openOutputStream(uri)
                    if (outputStream != null) {
                        outputStream.use { os ->
                            os.write(content.toByteArray(Charsets.UTF_8))
                        }
                        onResult(true)
                    } else {
                        onResult(false)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    onResult(false)
                }
            } else {
                onResult(false)
            }
        }
    }
}
