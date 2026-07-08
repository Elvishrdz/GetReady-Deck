package com.kochbananenchips.getreadydeck

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    companion object {
        var instance: MainActivity? = null
    }

    private var permissionCallback: ((Boolean) -> Unit)? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        permissionCallback?.invoke(isGranted)
        permissionCallback = null
    }

    private var filePickerCallback: ((Uri?) -> Unit)? = null
    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        filePickerCallback?.invoke(uri)
        filePickerCallback = null
    }

    fun pickJsonFile(callback: (Uri?) -> Unit) {
        filePickerCallback = callback
        openDocumentLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
    }

    private var fileSaverCallback: ((Uri?) -> Unit)? = null
    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        fileSaverCallback?.invoke(uri)
        fileSaverCallback = null
    }

    fun saveJsonFile(defaultFilename: String, callback: (Uri?) -> Unit) {
        fileSaverCallback = callback
        createDocumentLauncher.launch(defaultFilename)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        super.onCreate(savedInstanceState)
        instance = this
        setContent {
            App(storageDir = filesDir.absolutePath)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
    }

    fun requestRecordAudioPermission(onResult: (Boolean) -> Unit) {
        permissionCallback = onResult
        requestPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
    }
}
