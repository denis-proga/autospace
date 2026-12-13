package com.autospace.app

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    val versionCode = System.getProperty("autospace.versionCode")?.toIntOrNull()
    val nativeRelease = versionCode?.takeIf { System.getProperty("os.name").startsWith("Windows") }
        ?.let { NativeRelease("windows", it) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "AutoSpace",
    ) {
        App(nativeRelease = nativeRelease)
    }
}
