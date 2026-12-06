package starx.app.gitdesk.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember

@Stable
class OverlayBackStack<T : Any> {
    private val _entries = mutableStateListOf<T>()
    val entries: List<T> get() = _entries
    val current: T? get() = _entries.lastOrNull()
    val isEmpty: Boolean get() = _entries.isEmpty()

    fun push(route: T) {
        if (_entries.lastOrNull() == route) return
        _entries.remove(route)
        _entries.add(route)
    }

    fun pop(): T? {
        if (_entries.isEmpty()) return null
        return _entries.removeAt(_entries.lastIndex)
    }

    fun clear() {
        _entries.clear()
    }
}

@Composable
fun <T : Any> rememberOverlayBackStack(): OverlayBackStack<T> {
    val stack = remember { OverlayBackStack<T>() }
    BackHandler(enabled = !stack.isEmpty) {
        stack.pop()
    }
    return stack
}
