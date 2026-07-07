package com.kochbananenchips.getreadydeck.util

expect class AudioRecorder(storageDir: String) {
    fun startRecording(): Boolean
    fun stopRecording(): String?
    fun getActiveAmplitude(): Float
}
