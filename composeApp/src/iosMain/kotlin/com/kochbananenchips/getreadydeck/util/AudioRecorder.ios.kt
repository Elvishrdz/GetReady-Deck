package com.kochbananenchips.getreadydeck.util

actual class AudioRecorder actual constructor(private val storageDir: String) {
    actual fun startRecording(): Boolean {
        return true
    }

    actual fun stopRecording(): String? {
        return null
    }

    actual fun getActiveAmplitude(): Float {
        return 0.0f
    }
}
