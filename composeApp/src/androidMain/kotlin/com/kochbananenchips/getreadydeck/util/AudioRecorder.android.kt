package com.kochbananenchips.getreadydeck.util

import android.media.MediaRecorder
import java.io.File

actual class AudioRecorder actual constructor(private val storageDir: String) {
    private var mediaRecorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var isRecording = false

    actual fun startRecording(): Boolean {
        return try {
            val dirFile = File(storageDir)
            if (!dirFile.exists()) {
                dirFile.mkdirs()
            }
            val destFile = File(dirFile, "recording_temp.m4a")
            currentFile = destFile

            // Use the standard Android MediaRecorder
            val recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(destFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            isRecording = true
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    actual fun stopRecording(): String? {
        isRecording = false
        val recorder = mediaRecorder ?: return null
        return try {
            recorder.stop()
            recorder.release()
            mediaRecorder = null
            currentFile?.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            mediaRecorder = null
            null
        }
    }

    actual fun getActiveAmplitude(): Float {
        val recorder = mediaRecorder ?: return 0.0f
        return try {
            // maxAmplitude returns the maximum absolute amplitude measured since the last call
            val maxAmp = recorder.maxAmplitude
            (maxAmp.toFloat() / 32768.0f).coerceIn(0.0f, 1.0f)
        } catch (e: Exception) {
            0.0f
        }
    }
}
