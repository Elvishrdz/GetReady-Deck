package com.kochbananenchips.getreadydeck.util

import java.io.File
import javax.sound.sampled.*
import kotlin.concurrent.thread
import kotlin.math.sqrt

actual class AudioRecorder actual constructor(private val storageDir: String) {
    private var line: TargetDataLine? = null
    private var isRecording = false
    private var amplitude = 0.0f
    private var currentFile: File? = null

    actual fun startRecording(): Boolean {
        return try {
            val format = AudioFormat(16000.0f, 16, 1, true, true)
            val info = DataLine.Info(TargetDataLine::class.java, format)
            if (!AudioSystem.isLineSupported(info)) {
                System.err.println("Line not supported")
                return false
            }
            val activeLine = AudioSystem.getLine(info) as TargetDataLine
            activeLine.open(format)
            activeLine.start()
            
            line = activeLine
            isRecording = true
            amplitude = 0.0f

            val dirFile = File(storageDir)
            if (!dirFile.exists()) {
                dirFile.mkdirs()
            }
            val destFile = File(dirFile, "recording_temp.wav")
            currentFile = destFile

            thread(isDaemon = true) {
                try {
                    destFile.outputStream().use { out ->
                        // Write dummy WAV header (44 bytes) first
                        val header = ByteArray(44)
                        out.write(header)

                        val buffer = ByteArray(2048)
                        var totalAudioBytes = 0

                        while (isRecording && activeLine.isOpen) {
                            val read = activeLine.read(buffer, 0, buffer.size)
                            if (read > 0) {
                                out.write(buffer, 0, read)
                                totalAudioBytes += read

                                // Calculate amplitude (RMS) from 16-bit PCM (big-endian because of format setup)
                                var sum = 0.0
                                var samplesCount = 0
                                for (i in 0 until read step 2) {
                                    if (i + 1 < read) {
                                        val sample = ((buffer[i].toInt() shl 8) or (buffer[i + 1].toInt() and 0xFF)).toShort()
                                        sum += sample.toDouble() * sample.toDouble()
                                        samplesCount++
                                    }
                                }
                                if (samplesCount > 0) {
                                    val rms = sqrt(sum / samplesCount)
                                    // Normalize RMS to 0.0f - 1.0f range. Max short value is 32767.
                                    amplitude = (rms / 32768.0).toFloat().coerceIn(0.0f, 1.0f)
                                }
                            }
                        }
                        
                        // Flush and rewrite WAV header with correct sizes
                        out.flush()
                        writeWavHeader(destFile, totalAudioBytes)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    actual fun stopRecording(): String? {
        isRecording = false
        val activeLine = line
        if (activeLine != null) {
            try {
                activeLine.stop()
                activeLine.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        line = null
        amplitude = 0.0f
        return currentFile?.absolutePath
    }

    actual fun getActiveAmplitude(): Float {
        return if (isRecording) amplitude else 0.0f
    }

    private fun writeWavHeader(file: File, totalAudioLen: Int) {
        val totalDataLen = totalAudioLen + 36
        val sampleRate = 16000.0f
        val channels = 1
        val byteRate = (16000 * 1 * 16 / 8).toLong()

        val header = ByteArray(44)
        header[0] = 'R'.code.toByte() // RIFF
        header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte()
        header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte() // WAVE
        header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte()
        header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte() // 'fmt ' chunk
        header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte()
        header[15] = ' '.code.toByte()
        header[16] = 16 // 16 for subchunk1size
        header[17] = 0
        header[18] = 0
        header[19] = 0
        header[20] = 1 // PCM = 1
        header[21] = 0
        header[22] = channels.toByte()
        header[23] = 0
        header[24] = (sampleRate.toInt() and 0xff).toByte()
        header[25] = ((sampleRate.toInt() shr 8) and 0xff).toByte()
        header[26] = ((sampleRate.toInt() shr 16) and 0xff).toByte()
        header[27] = ((sampleRate.toInt() shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = (1 * 16 / 8).toByte() // block align
        header[33] = 0
        header[34] = 16 // bits per sample
        header[35] = 0
        header[36] = 'd'.code.toByte() // data
        header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte()
        header[39] = 'a'.code.toByte()
        header[40] = (totalAudioLen and 0xff).toByte()
        header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
        header[42] = ((totalAudioLen shr 16) and 0xff).toByte()
        header[43] = ((totalAudioLen shr 24) and 0xff).toByte()

        try {
            java.io.RandomAccessFile(file, "rw").use { raf ->
                raf.seek(0)
                raf.write(header)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
