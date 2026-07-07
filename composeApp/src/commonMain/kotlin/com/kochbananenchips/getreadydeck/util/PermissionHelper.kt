package com.kochbananenchips.getreadydeck.util

enum class PermissionState {
    GRANTED,
    DENIED,
    DENIED_PERMANENTLY,
    NOT_DETERMINED
}

expect class PermissionHelper() {
    fun checkPermission(): PermissionState
    fun requestPermission(onResult: (PermissionState) -> Unit)
    fun openSettings()
    val instructions: String?
}
