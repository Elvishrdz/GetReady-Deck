package com.kochbananenchips.getreadydeck.util

actual class PermissionHelper actual constructor() {

    actual fun checkPermission(): PermissionState {
        return PermissionState.GRANTED
    }

    actual fun requestPermission(onResult: (PermissionState) -> Unit) {
        onResult(PermissionState.GRANTED)
    }

    actual fun openSettings() {
        // No-op on Desktop
    }

    actual val instructions: String?
        get() = "To record audio on macOS, go to System Settings > Privacy & Security > Microphone, and check your Terminal or IDE (e.g. IntelliJ/VSCode). Then restart the app to apply the permissions changes."
}
