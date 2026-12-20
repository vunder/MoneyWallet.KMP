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
        val hosts = VisibleSnackbarHosts(backStack)
        NavEntryDecorator(
            decorate = { entry ->
                val pane = remember(entry.contentKey) { SnackbarPane(entry.contentKey, hosts) }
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
        val host = remember(pane) { VisibleSnackbarHost(pane.contentKey) }
        DisposableEffect(pane, host) {
            pane.hosts.add(host)
            onDispose { pane.hosts.remove(host) }
        }
        if (!pane.hosts.isTopmost(host)) return
    }
    SnackbarHost(hostState = LocalSnackbarHostState.current, modifier = modifier)
}

/** `null` outside of the app's `NavDisplay`, where a host always shows messages */
private val LocalSnackbarPane = staticCompositionLocalOf<SnackbarPane?> { null }

private class SnackbarPane(val contentKey: Any, val hosts: VisibleSnackbarHosts)

/** Compared by identity, as one entry may have several hosts */
private class VisibleSnackbarHost(val contentKey: Any)

private class VisibleSnackbarHosts(private val backStack: List<NavKey>) {
    private val hosts = mutableStateListOf<VisibleSnackbarHost>()

    fun add(host: VisibleSnackbarHost) {
        hosts.add(host)
    }

    fun remove(host: VisibleSnackbarHost) {
        hosts.remove(host)
    }

    // A popped entry is not on the back stack, so it yields while its exit animation is running
    fun isTopmost(host: VisibleSnackbarHost): Boolean =
        host === hosts.maxByOrNull { visible ->
            backStack.indexOfLast { contentKeyOf(it) == visible.contentKey }
        }
}
