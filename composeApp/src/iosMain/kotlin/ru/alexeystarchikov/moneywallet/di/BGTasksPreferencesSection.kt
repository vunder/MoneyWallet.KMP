package ru.alexeystarchikov.moneywallet.di

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import ru.alexeystarchikov.moneywallet.preferences.PlatformSpecificPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.PreferencePlacementStrategy
import ru.alexeystarchikov.moneywallet.preferences.VisibilityClass
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.BGTasksPreferencesContent
import kotlin.experimental.ExperimentalNativeApi

class BGTasksPreferencesSection : PlatformSpecificPreferenceSection {
    override val name: String = "bg-tasks"

    @Composable
    override fun title(): String = "BGAppRefreshTask"

    @Composable
    override fun description(): String? = null

    @Composable
    override fun icon() {
        Text("!")
//        Icon(painterResource(Res.d), null)
    }

    override val placement: PreferenceScreen = PreferenceScreen.Synchronization
    override val placementStrategy: PreferencePlacementStrategy = PreferencePlacementStrategy.After
    override val visibilityClass: VisibilityClass = VisibilityClass.Custom

    @OptIn(ExperimentalNativeApi::class)
    override fun isVisible(): Boolean = Platform.isDebugBinary
    override val navigationRoute: String = "prefs-bg-tasks"

    @Composable
    override fun Preferences(
        modifier: Modifier,
        backStackEntry: NavBackStackEntry,
        navController: NavHostController
    ) {
        BGTasksPreferencesContent(modifier)
    }
}
