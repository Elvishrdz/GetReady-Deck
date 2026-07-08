@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package com.kochbananenchips.getreadydeck.util

import platform.AVFoundation.*
import platform.AVFAudio.*
import platform.Foundation.*
import platform.CoreAudioTypes.*

actual class AudioRecorder actual constructor(private val storageDir: String) {
    private var recorder: AVAudioRecorder? = null
    private var audioUrl: NSURL? = null

    actual fun startRecording(): Boolean {
        return try {
            val fileManager = NSFileManager.defaultManager
            if (!fileManager.fileExistsAtPath(storageDir)) {
                fileManager.createDirectoryAtPath(storageDir, withIntermediateDirectories = true, attributes = null, error = null)
            }
            val filePath = "$storageDir/recording_temp.m4a"
            val url = NSURL.fileURLWithPath(filePath)
            audioUrl = url

            val settings = mapOf<Any?, Any>(
                AVFormatIDKey to kAudioFormatMPEG4AAC,
                AVSampleRateKey to 16000.0,
                AVNumberOfChannelsKey to 1,
                AVEncoderAudioQualityKey to AVAudioQualityMin
            )

            val avRecorder = AVAudioRecorder(url, settings, null)
            avRecorder.meteringEnabled = true
            
            // Set up audio session
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayAndRecord, error = null)
            session.setActive(true, error = null)

            val success = avRecorder.record()
            if (success) {
                recorder = avRecorder
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    actual fun stopRecording(): String? {
        val avRecorder = recorder ?: return null
        return try {
            avRecorder.stop()
            recorder = null
            audioUrl?.path
        } catch (e: Exception) {
            e.printStackTrace()
            recorder = null
            null
        }
    }

    actual fun getActiveAmplitude(): Float {
        val avRecorder = recorder ?: return 0.0f
        return try {
            avRecorder.updateMeters()
            val decibels = avRecorder.averagePowerForChannel(0UL)
            // decibels ranges from -160 (silence) to 0 (max volume).
            // Convert to a normalized linear range 0.0f - 1.0f.
            if (decibels < -60f) {
                0.0f
            } else if (decibels >= 0f) {
                1.0f
            } else {
                (decibels + 60f) / 60f
            }
        } catch (e: Exception) {
            0.0f
        }
    }
}
