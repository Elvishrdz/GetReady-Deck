package com.kochbananenchips.getreadydeck.util

import java.awt.FileDialog
import java.awt.Frame
import java.io.File

actual class FileHelper actual constructor() {
    actual fun pickAndReadText(onResult: (String?) -> Unit) {
        try {
            val fileDialog = FileDialog(null as Frame?, "Select Deck File", FileDialog.LOAD).apply {
                file = "*.json"
                isVisible = true
            }
            val directory = fileDialog.directory
            val filename = fileDialog.file
            if (directory != null && filename != null) {
                val file = File(directory, filename)
                val text = file.readText(Charsets.UTF_8)
                onResult(text)
            } else {
                onResult(null)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            onResult(null)
        }
    }

    actual fun saveText(defaultFilename: String, content: String, onResult: (Boolean) -> Unit) {
        try {
            val fileDialog = FileDialog(null as Frame?, "Save Deck File", FileDialog.SAVE).apply {
                file = defaultFilename
                isVisible = true
            }
            val directory = fileDialog.directory
            val filename = fileDialog.file
            if (directory != null && filename != null) {
                val file = File(directory, filename)
                file.writeText(content, Charsets.UTF_8)
                onResult(true)
            } else {
                onResult(false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            onResult(false)
        }
    }
}
