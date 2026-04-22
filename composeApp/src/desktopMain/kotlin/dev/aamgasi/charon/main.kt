package dev.aamgasi.charon

import ChatAppShared
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "CharonKMP",
    ) {
        ChatAppShared()
    }
}
