package com.kochbananenchips.getreadydeck

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

import platform.Foundation.NSHomeDirectory

fun MainViewController(): UIViewController = ComposeUIViewController {
    App(storageDir = NSHomeDirectory() + "/Documents")
}
