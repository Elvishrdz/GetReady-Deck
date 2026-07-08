@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package com.kochbananenchips.getreadydeck.util

import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionRecordPermissionDenied
import platform.AVFAudio.AVAudioSessionRecordPermissionGranted
import platform.AVFAudio.AVAudioSessionRecordPermissionUndetermined
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

actual class PermissionHelper actual constructor() {

    actual fun checkPermission(): PermissionState {
        val permission = AVAudioSession.sharedInstance().recordPermission
        return when (permission) {
            AVAudioSessionRecordPermissionGranted -> PermissionState.GRANTED
            AVAudioSessionRecordPermissionDenied -> PermissionState.DENIED_PERMANENTLY
            AVAudioSessionRecordPermissionUndetermined -> PermissionState.NOT_DETERMINED
            else -> PermissionState.DENIED
        }
    }

    actual fun requestPermission(onResult: (PermissionState) -> Unit) {
        AVAudioSession.sharedInstance().requestRecordPermission { granted ->
            if (granted) {
                onResult(PermissionState.GRANTED)
            } else {
                onResult(PermissionState.DENIED_PERMANENTLY)
            }
        }
    }

    actual fun openSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString)
        if (url != null) {
            UIApplication.sharedApplication.openURL(url)
        }
    }

    actual val instructions: String?
        get() = null
}
