package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModelStoreOwner
import kotlin.reflect.KClass

/**
 * Resolves the [ViewModelStoreOwner] of a parent destination, so that the screens and dialogs of
 * one flow (e.g. an editor and its selection dialogs) share the parent's ViewModels.
 *
 * Keeps navigation code independent of the navigation library: the Nav2 implementation looks up
 * the back stack entry, a Nav3 implementation can provide the parent entry's owner from a
 * NavEntryDecorator.
 */
interface FlowScope {
    /**
     * Returns the owner of the topmost back stack entry whose route is one of [parents],
     * or `null` if there is none.
     */
    @Composable
    fun ownerOrNull(parents: List<KClass<*>>): ViewModelStoreOwner?

    /** Returns the route of the topmost back stack entry of type [parent], or `null` if there is none. */
    @Composable
    fun <T : Any> routeOrNull(parent: KClass<T>): T?
}

val LocalFlowScope = staticCompositionLocalOf<FlowScope> {
    error("No FlowScope provided")
}

@Composable
fun flowScopeOwnerOrNull(vararg parents: KClass<*>): ViewModelStoreOwner? =
    LocalFlowScope.current.ownerOrNull(parents.toList())

@Composable
fun flowScopeOwner(vararg parents: KClass<*>): ViewModelStoreOwner =
    checkNotNull(flowScopeOwnerOrNull(*parents)) {
        "No ${parents.joinToString { it.simpleName.toString() }} entry on the back stack"
    }

@Composable
inline fun <reified Parent : Any> flowScopeOwnerOrNull(): ViewModelStoreOwner? =
    flowScopeOwnerOrNull(Parent::class)

@Composable
inline fun <reified Parent : Any> flowScopeOwner(): ViewModelStoreOwner =
    flowScopeOwner(Parent::class)

@Composable
inline fun <reified Parent : Any> flowScopeRoute(): Parent =
    checkNotNull(LocalFlowScope.current.routeOrNull(Parent::class)) {
        "No ${Parent::class.simpleName} entry on the back stack"
    }
