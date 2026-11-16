package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.SavedState
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import androidx.savedstate.savedState
import androidx.savedstate.serialization.SavedStateConfiguration
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.modules.SerializersModule
import kotlin.reflect.KClass

/**
 * Gives every entry its own `ViewModelStore` (replacing `rememberViewModelStoreNavEntryDecorator`)
 * and provides a [FlowScope] that resolves a parent entry by type on [backStack].
 *
 * All stores live in one provider keyed by the entry's content key and are cleared only when their
 * own entry is popped, so a parent's ViewModels outlive its children
 * (see the Navigation 3 "Shared ViewModel" recipe). Entries must use the default content key.
 *
 * As with Navigation 2, an entry's `SavedStateHandle` starts with the fields of its key, encoded
 * with [serializersModule].
 */
@Composable
fun rememberFlowScopeNavEntryDecorator(
    backStack: List<NavKey>,
    serializersModule: SerializersModule = navSavedStateConfig.serializersModule,
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    },
): NavEntryDecorator<NavKey> {
    val viewModelStoreProvider = rememberViewModelStoreProvider(viewModelStoreOwner)
    return remember(viewModelStoreProvider, backStack, serializersModule) {
        val owners = EntryOwners(backStack, viewModelStoreProvider, serializersModule)
        NavEntryDecorator(
            onPop = { contentKey -> viewModelStoreProvider.clearKey(contentKey) },
            decorate = { entry ->
                val owner = owners.rememberOwner(entry.contentKey)
                val flowScope = remember(entry.contentKey) {
                    BackStackFlowScope(entry.contentKey, owners)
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

private class EntryOwners(
    val backStack: List<NavKey>,
    private val viewModelStoreProvider: ViewModelStoreProvider,
    private val serializersModule: SerializersModule,
) {
    // Navigation 2 passed every argument, including those left at their default value
    private val configuration = SavedStateConfiguration {
        serializersModule = this@EntryOwners.serializersModule
        encodeDefaults = true
    }

    fun keyOf(contentKey: Any): NavKey? = backStack.lastOrNull { contentKeyOf(it) == contentKey }

    @Composable
    fun rememberOwner(contentKey: Any): ViewModelStoreOwner {
        val owner = rememberViewModelStoreOwner(
            contentKey,
            viewModelStoreProvider,
            savedStateRegistryOwner = LocalSavedStateRegistryOwner.current,
        )
        return remember(owner) {
            ArgumentsViewModelStoreOwner(owner, keyOf(contentKey)?.let(::argumentsOf) ?: savedState())
        }
    }

    private fun argumentsOf(key: NavKey): SavedState {
        val serializer = serializersModule.getPolymorphic(NavKey::class, key) ?: return savedState()
        return encodeToSavedState(serializer, key, configuration)
    }
}

/** Adds the entry key's fields as default arguments, which seed a new `SavedStateHandle`. */
private class ArgumentsViewModelStoreOwner(
    private val owner: ViewModelStoreOwner,
    private val arguments: SavedState,
) : ViewModelStoreOwner by owner, HasDefaultViewModelProviderFactory {
    override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = (owner as HasDefaultViewModelProviderFactory).defaultViewModelProviderFactory

    override val defaultViewModelCreationExtras: CreationExtras
        get() = MutableCreationExtras(
            (owner as HasDefaultViewModelProviderFactory).defaultViewModelCreationExtras
        ).apply { set(DEFAULT_ARGS_KEY, arguments) }
}

private class BackStackFlowScope(
    private val contentKey: Any,
    private val owners: EntryOwners,
) : FlowScope {
    // Topmost key below the calling entry that is one of the parent types
    private fun parentKey(parents: List<KClass<*>>): NavKey? {
        val index = owners.backStack.indexOfLast { contentKeyOf(it) == contentKey }
        if (index < 0) return null
        return owners.backStack.subList(0, index).lastOrNull { key -> parents.any { it.isInstance(key) } }
    }

    @Composable
    override fun ownerOrNull(parents: List<KClass<*>>): ViewModelStoreOwner? {
        val parent = remember(parents) { parentKey(parents) } ?: return null
        return owners.rememberOwner(contentKeyOf(parent))
    }

    @Suppress("UNCHECKED_CAST")
    @Composable
    override fun <T : Any> routeOrNull(parent: KClass<T>): T? =
        remember(parent) { parentKey(listOf(parent)) } as T?
}

// Same as Navigation 3's internal default content key of a NavEntry
private fun contentKeyOf(key: NavKey): Any = "$key:${key::class}"
