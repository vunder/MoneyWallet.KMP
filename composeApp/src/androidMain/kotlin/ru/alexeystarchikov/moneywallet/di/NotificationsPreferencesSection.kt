package ru.alexeystarchikov.moneywallet.di

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.PlatformSpecificPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.PreferencePlacementStrategy
import ru.alexeystarchikov.moneywallet.preferences.VisibilityClass
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.NotificationsPreferencesContent

class NotificationsPreferencesSection : PlatformSpecificPreferenceSection {
    override val name: String = "notifications"

    @Composable
    override fun title(): String =
        stringResource(ru.alexeystarchikov.moneywallet.R.string.prefs_notifications)

    @Composable
    override fun description(): String =
        stringResource(ru.alexeystarchikov.moneywallet.R.string.prefs_notifications_description)

    @Composable
    override fun icon() {
        Icon(painterResource(R.drawable.baseline_notifications_24), null)
    }

    override val placement: PreferenceScreen = PreferenceScreen.Analytics
    override val placementStrategy: PreferencePlacementStrategy =
        PreferencePlacementStrategy.Before
    override val visibilityClass: VisibilityClass = VisibilityClass.Extended
    override val navigationRoute: String = "prefs-notifications"

    @Composable
    override fun Preferences(
        modifier: Modifier,
        backStackEntry: NavBackStackEntry,
        navController: NavHostController
    ) {
        NotificationsPreferencesContent(modifier)
    }
}
