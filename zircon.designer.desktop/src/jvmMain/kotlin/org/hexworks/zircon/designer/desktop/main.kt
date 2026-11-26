package org.hexworks.zircon.designer.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.hexworks.zircon.designer.ui.DesignerSession
import org.jetbrains.compose.reload.AfterHotReloadEffect
import org.jetbrains.compose.reload.DelicateHotReloadApi

@OptIn(DelicateHotReloadApi::class)
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Zircon designer",
        state = rememberWindowState(placement = WindowPlacement.Maximized),
    ) {
        val session = remember { DesignerSession(FileMockupStorage()) }
        // The screen is built once and kept, so reloaded code only shows on a rebuild;
        // bumping this after each hot reload triggers one. A no-op without hot reload.
        var reloads by remember { mutableIntStateOf(0) }
        AfterHotReloadEffect { reloads++ }
        DesignerApp(session, rebuildKey = reloads)
    }
}
