package ru.alexeystarchikov.moneywallet.navigation

import androidx.navigation.NavController
import kotlin.reflect.KClass

/** Nav2 [AppNavigator]: delegates to the [NavController]. */
class NavControllerNavigator(private val navController: NavController) : AppNavigator {
    override fun navigate(route: Any) {
        navController.navigate(route)
    }

    override fun navigate(route: Any, popUpTo: KClass<*>, inclusive: Boolean) {
        navController.navigate(route) {
            popUpTo(popUpTo) { this.inclusive = inclusive }
        }
    }

    override fun navigateUp(): Boolean = navController.navigateUp()

    override fun popBackStack(): Boolean = navController.popBackStack()

    override fun popBackStack(route: KClass<*>, inclusive: Boolean): Boolean =
        navController.popBackStack(route, inclusive)
}
