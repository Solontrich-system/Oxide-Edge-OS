package com.oxideedgeos.app

import androidx.compose.runtime.mutableStateListOf

enum class OxideWindowState { NORMAL, MINIMIZED, MAXIMIZED }

data class OxideWindow(
    val id: String,
    val title: String,
    val state: OxideWindowState = OxideWindowState.NORMAL,
    val focused: Boolean = false
)

class OxideWindowManager {
    val windows = mutableStateListOf<OxideWindow>()
        private set

    fun open(id: String, title: String) {
        if (windows.none { it.id == id }) windows.add(OxideWindow(id, title))
        focus(id)
    }

    fun focus(id: String) {
        if (windows.none { it.id == id && it.state != OxideWindowState.MINIMIZED }) return
        windows.indices.forEach { index ->
            windows[index] = windows[index].copy(focused = windows[index].id == id)
        }
    }

    fun minimize(id: String) = update(id) {
        it.copy(state = OxideWindowState.MINIMIZED, focused = false)
    }

    fun maximize(id: String) = update(id) {
        it.copy(state = OxideWindowState.MAXIMIZED, focused = true)
    }

    fun restore(id: String) {
        update(id) { it.copy(state = OxideWindowState.NORMAL, focused = true) }
        focus(id)
    }

    fun close(id: String) {
        windows.removeAll { it.id == id }
        windows.lastOrNull()?.let { focus(it.id) }
    }

    private fun update(id: String, transform: (OxideWindow) -> OxideWindow) {
        val index = windows.indexOfFirst { it.id == id }
        if (index >= 0) windows[index] = transform(windows[index])
    }
}
