package ru.alexeystarchikov.moneywallet

import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import ru.alexeystarchikov.moneywallet.navigation.contentKeyOf

/**
 * Lets [AppSnackbarHost]s of the entries visible side by side agree on the one that shows messages:
 * the topmost on [backStack]. Entries must use the default content key.
 */
@Composable
fun rememberSnackbarPaneNavEntryDecorator(backStack: List<NavKey>): NavEntryDecorator<NavKey> =
    remember(backStack) {
        val registry = SnackbarHostRegistry(backStack)
        NavEntryDecorator(
            decorate = { entry ->
                val pane = remember(entry.contentKey) { SnackbarPane(entry.contentKey, registry) }
                CompositionLocalProvider(LocalSnackbarPane provides pane) {
                    entry.Content()
                }
            }
        )
    }

/**
 * Shows messages of the app-wide [LocalSnackbarHostState]. All screens share that state, so use this
 * instead of a plain [SnackbarHost]: with several panes on the screen only the topmost one that has
 * a host shows the message.
 */
@Composable
fun AppSnackbarHost(modifier: Modifier = Modifier) {
    val pane = LocalSnackbarPane.current
    if (pane != null) {
        val host = remember(pane) { RegisteredSnackbarHost(pane.contentKey) }
        DisposableEffect(pane, host) {
            pane.registry.add(host)
            onDispose { pane.registry.remove(host) }
        }
        if (!pane.registry.isTopmost(host)) return
    }
    SnackbarHost(hostState = LocalSnackbarHostState.current, modifier = modifier)
}

/** `null` outside of the app's `NavDisplay`, where a host always shows messages */
private val LocalSnackbarPane = staticCompositionLocalOf<SnackbarPane?> { null }

private class SnackbarPane(val contentKey: Any, val registry: SnackbarHostRegistry)

/** Compared by identity, as one entry may have several hosts */
private class RegisteredSnackbarHost(val contentKey: Any)

private class SnackbarHostRegistry(private val backStack: List<NavKey>) {
    private val hosts = mutableStateListOf<RegisteredSnackbarHost>()

    fun add(host: RegisteredSnackbarHost) {
        hosts.add(host)
    }

    fun remove(host: RegisteredSnackbarHost) {
        hosts.remove(host)
    }

    fun isTopmost(host: RegisteredSnackbarHost): Boolean =
        host === hosts.maxByOrNull { positionOf(it.contentKey) }

    // A popped entry is off the back stack but on the screen until its exit animation ends. It keeps
    // its messages till then, so they don't flash in the pane below.
    private fun positionOf(contentKey: Any): Int =
        backStack.indexOfLast { contentKeyOf(it) == contentKey }.takeIf { it >= 0 } ?: Int.MAX_VALUE
}
