package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute
import kotlin.reflect.KClass

/** Nav2 [FlowScope]: the parent is the topmost matching [androidx.navigation.NavBackStackEntry]. */
class NavControllerFlowScope(private val navController: NavController) : FlowScope {
    @Composable
    override fun ownerOrNull(parents: List<KClass<*>>): ViewModelStoreOwner? {
        // The calling destination's entry. Resolving once per entry keeps the owner stable
        // while the back stack changes, e.g. during the exit animation.
        val currentEntry = LocalViewModelStoreOwner.current
        return remember(currentEntry, parents) {
            navController.currentBackStack.value.lastOrNull { entry ->
                entry !== currentEntry && parents.any { entry.destination.hasRoute(it) }
            }
        }
    }

    @Composable
    override fun <T : Any> routeOrNull(parent: KClass<T>): T? {
        val entry = ownerOrNull(listOf(parent)) as? NavBackStackEntry ?: return null
        return remember(entry) { entry.toRoute(parent) }
    }
}
