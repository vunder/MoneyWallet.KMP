package ru.alexeystarchikov.moneywallet.preferences

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_cloud_download_24
import moneywallet.composeapp.generated.resources.prefs_updates
import moneywallet.composeapp.generated.resources.prefs_updates_beta
import moneywallet.composeapp.generated.resources.prefs_updates_beta_description
import moneywallet.composeapp.generated.resources.prefs_updates_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.UpdateChannelPreference
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch

class UpdatesPreferenceSection(
    private val preference: UpdateChannelPreference
) : PlatformSpecificPreferenceSection {
    override val name: String = "updates"

    @Composable
    override fun title(): String = stringResource(Res.string.prefs_updates)

    @Composable
    override fun description(): String = stringResource(Res.string.prefs_updates_description)

    @Composable
    override fun icon() {
        Icon(painterResource(Res.drawable.baseline_cloud_download_24), null)
    }

    override val placement: PreferenceScreen = PreferenceScreen.Application
    override val placementStrategy = PreferencePlacementStrategy.After
    override val visibilityClass = VisibilityClass.Regular
    override val navigationRoute: String = "prefs-updates"

    @Composable
    override fun Preferences(
        modifier: Modifier,
        backStackEntry: NavBackStackEntry,
        navController: NavHostController
    ) {
        val beta = preference.betaFlow.collectAsState(false)
        val scope = rememberCoroutineScope()
        Column(modifier = modifier.fillMaxSize()) {
            SettingsSwitch(
                name = stringResource(Res.string.prefs_updates_beta),
                description = stringResource(Res.string.prefs_updates_beta_description),
                state = beta,
                onClick = { scope.launch { preference.setBeta(!beta.value) } }
            )
        }
    }
}
