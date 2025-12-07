package sk.ainet.vision.app.llama.llama

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "llama",
    ) {
        App()
    }
}