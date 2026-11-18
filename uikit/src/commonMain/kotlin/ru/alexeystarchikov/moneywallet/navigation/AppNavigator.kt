package ru.alexeystarchikov.moneywallet.navigation

import kotlin.reflect.KClass

/**
 * Navigation operations used by feature code, independent of the navigation library.
 *
 * Routes are the `@Serializable` route classes and objects. Route types (e.g. `popUpTo`)
 * match the topmost back stack entry of that type.
 */
interface AppNavigator {
    fun navigate(route: Any)

    /** Pops everything above the topmost [popUpTo] entry (and that entry if [inclusive]), then navigates. */
    fun navigate(route: Any, popUpTo: KClass<*>, inclusive: Boolean = false)

    fun navigateUp(): Boolean

    fun popBackStack(): Boolean

    /** Pops everything above the topmost [route] entry (and that entry if [inclusive]). */
    fun popBackStack(route: KClass<*>, inclusive: Boolean): Boolean
}

/**
 * [AppNavigator] over a plain back stack list, e.g. a Navigation 3 `NavBackStack<NavKey>`.
 * Routes must be of the list's element type [T]. The last route is never popped.
 */
class BackStackNavigator<T : Any>(private val backStack: MutableList<T>) : AppNavigator {
    @Suppress("UNCHECKED_CAST")
    override fun navigate(route: Any) {
        backStack.add(route as T)
    }

    override fun navigate(route: Any, popUpTo: KClass<*>, inclusive: Boolean) {
        popBackStack(popUpTo, inclusive)
        navigate(route)
    }

    override fun navigateUp(): Boolean = popBackStack()

    override fun popBackStack(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    override fun popBackStack(route: KClass<*>, inclusive: Boolean): Boolean {
        val index = backStack.indexOfLast { route.isInstance(it) }
        val newSize = if (inclusive) index else index + 1
        if (index < 0 || newSize == 0) return false

        while (backStack.size > newSize) backStack.removeAt(backStack.lastIndex)
        return true
    }
}
