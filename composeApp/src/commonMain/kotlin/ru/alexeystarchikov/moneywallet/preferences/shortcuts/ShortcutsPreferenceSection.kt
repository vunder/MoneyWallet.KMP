package ru.alexeystarchikov.moneywallet.preferences.shortcuts

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_link_24
import moneywallet.composeapp.generated.resources.prefs_shortcuts
import moneywallet.composeapp.generated.resources.prefs_shortcuts_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.preferences.PlatformSpecificPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.PreferencePlacementStrategy
import ru.alexeystarchikov.moneywallet.preferences.VisibilityClass
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutsPreferencesScreen

class ShortcutsPreferenceSection : PlatformSpecificPreferenceSection {
    override val name: String = "shortcuts"

    @Composable
    override fun title(): String =
        stringResource(Res.string.prefs_shortcuts)

    @Composable
    override fun description(): String =
        stringResource(Res.string.prefs_shortcuts_description)

    @Composable
    override fun icon() {
        Icon(painterResource(Res.drawable.baseline_link_24), null)
    }

    override val placement: PreferenceScreen = PreferenceScreen.Transactions
    override val placementStrategy: PreferencePlacementStrategy =
        PreferencePlacementStrategy.After
    override val visibilityClass: VisibilityClass = VisibilityClass.Regular
    override val navigationRoute: String = "prefs-shortcuts"

    @Composable
    override fun Preferences(
        modifier: Modifier,
        backStackEntry: NavBackStackEntry,
        navController: NavHostController
    ) {
        val shortcutsViewmodel =
            koinViewModel<ShortcutsViewModel>(viewModelStoreOwner = backStackEntry)
        ShortcutsPreferencesScreen(
            modifier = modifier,
            viewModel = shortcutsViewmodel
        ) { shortcutId ->
            navController.navigate(
                if (shortcutId.isNullOrEmpty())
                    PrefsScreen.ShortcutEditScreen.route
                else
                    PrefsScreen.ShortcutEditScreen.edit(shortcutId)
            )
        }
    }
}
