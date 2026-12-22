package com.bvmdebu.nodexa.app

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.bvmdebu.nodexa.app.generated.resources.Res
import com.bvmdebu.nodexa.app.generated.resources.nodexa
import org.jetbrains.compose.resources.painterResource

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Nodexa",
        icon = painterResource(Res.drawable.nodexa),
        state = rememberWindowState(
            width = 430.dp,
            height = 880.dp,
            position = WindowPosition(Alignment.Center),
        ),
    ) {
        App()
    }
}
