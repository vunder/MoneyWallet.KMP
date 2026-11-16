package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import kotlin.reflect.KClass

/**
 * Gives every entry its own `ViewModelStore` (replacing `rememberViewModelStoreNavEntryDecorator`)
 * and provides a [FlowScope] that resolves a parent entry by type on [backStack].
 *
 * All stores live in one provider keyed by the entry's content key and are cleared only when their
 * own entry is popped, so a parent's ViewModels outlive its children
 * (see the Navigation 3 "Shared ViewModel" recipe). Entries must use the default content key.
 */
@Composable
fun rememberFlowScopeNavEntryDecorator(
    backStack: List<NavKey>,
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    },
): NavEntryDecorator<NavKey> {
    val viewModelStoreProvider = rememberViewModelStoreProvider(viewModelStoreOwner)
    return remember(viewModelStoreProvider, backStack) {
        NavEntryDecorator(
            onPop = { contentKey -> viewModelStoreProvider.clearKey(contentKey) },
            decorate = { entry ->
                val owner = rememberViewModelStoreOwner(
                    entry.contentKey,
                    viewModelStoreProvider,
                    savedStateRegistryOwner = LocalSavedStateRegistryOwner.current,
                )
                val flowScope = remember(entry.contentKey) {
                    BackStackFlowScope(backStack, entry.contentKey, viewModelStoreProvider)
                }
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides owner,
                    LocalFlowScope provides flowScope
                ) {
                    entry.Content()
                }
            }
        )
    }
}

private class BackStackFlowScope(
    private val backStack: List<NavKey>,
    private val contentKey: Any,
    private val viewModelStoreProvider: ViewModelStoreProvider,
) : FlowScope {
    // Topmost key below the calling entry that is one of the parent types
    private fun parentKey(parents: List<KClass<*>>): NavKey? {
        val index = backStack.indexOfLast { contentKeyOf(it) == contentKey }
        if (index < 0) return null
        return backStack.subList(0, index).lastOrNull { key -> parents.any { it.isInstance(key) } }
    }

    @Composable
    override fun ownerOrNull(parents: List<KClass<*>>): ViewModelStoreOwner? {
        val parent = remember(parents) { parentKey(parents) } ?: return null
        return rememberViewModelStoreOwner(
            contentKeyOf(parent),
            viewModelStoreProvider,
            savedStateRegistryOwner = LocalSavedStateRegistryOwner.current,
        )
    }

    @Suppress("UNCHECKED_CAST")
    @Composable
    override fun <T : Any> routeOrNull(parent: KClass<T>): T? =
        remember(parent) { parentKey(listOf(parent)) } as T?
}

// Same as Navigation 3's internal default content key of a NavEntry
private fun contentKeyOf(key: NavKey): Any = "$key:${key::class}"
