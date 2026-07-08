package com.kochbananenchips.getreadydeck.util

actual class FileHelper actual constructor() {
    actual fun pickAndReadText(onResult: (String?) -> Unit) {
        onResult(null)
    }

    actual fun saveText(defaultFilename: String, content: String, onResult: (Boolean) -> Unit) {
        onResult(false)
    }
}
