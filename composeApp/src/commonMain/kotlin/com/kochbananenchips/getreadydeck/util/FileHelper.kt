package com.kochbananenchips.getreadydeck.util

expect class FileHelper() {
    fun pickAndReadText(onResult: (String?) -> Unit)
    fun saveText(defaultFilename: String, content: String, onResult: (Boolean) -> Unit)
}
