package ru.alexeystarchikov.moneywallet.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen

@Stable
interface PlatformSpecificPreferenceSection {
    // Unique section id, also used as the navigation argument of PrefsRoutes.PlatformSection
    val name: String

    @Composable
    fun title(): String

    @Composable
    fun description(): String?

    @Composable
    fun icon()

    fun isVisible(): Boolean = false

    val placement: PreferenceScreen
    val placementStrategy: PreferencePlacementStrategy
    val visibilityClass: VisibilityClass

    @Composable
    fun Preferences(
        modifier: Modifier,
        backStackEntry: NavBackStackEntry,
        navController: NavHostController
    )
}
