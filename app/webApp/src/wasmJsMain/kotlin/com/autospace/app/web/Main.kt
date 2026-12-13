package com.autospace.app.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.window.ComposeViewport
import com.autospace.app.App
import kotlinx.browser.document
import org.w3c.dom.HTMLElement

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val mount = document.getElementById("app") as? HTMLElement ?: document.body!!
    ComposeViewport(mount) {
        App()
        SideEffect { document.getElementById("boot-splash")?.remove() }
    }
}
