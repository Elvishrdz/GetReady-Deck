package com.kochbananenchips.getreadydeck.util

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.kochbananenchips.getreadydeck.MainActivity

actual class PermissionHelper actual constructor() {

    private val permission = Manifest.permission.RECORD_AUDIO

    actual fun checkPermission(): PermissionState {
        val context = MainActivity.instance ?: return PermissionState.NOT_DETERMINED
        val result = ContextCompat.checkSelfPermission(context, permission)
        return if (result == PackageManager.PERMISSION_GRANTED) {
            PermissionState.GRANTED
        } else {
            PermissionState.DENIED
        }
    }

    actual fun requestPermission(onResult: (PermissionState) -> Unit) {
        val activity = MainActivity.instance
        if (activity == null) {
            onResult(PermissionState.NOT_DETERMINED)
            return
        }
        
        activity.requestRecordAudioPermission { granted ->
            if (granted) {
                onResult(PermissionState.GRANTED)
            } else {
                if (!ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
                    onResult(PermissionState.DENIED_PERMANENTLY)
                } else {
                    onResult(PermissionState.DENIED)
                }
            }
        }
    }

    actual fun openSettings() {
        val context = MainActivity.instance ?: return
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    actual val instructions: String?
        get() = null
}
