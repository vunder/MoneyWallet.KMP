package ru.alexeystarchikov.moneywallet.preferences

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen

interface PlatformSpecificPreferenceSection {
    val name: String

    @Composable
    fun title(): String

    @Composable
    fun description(): String?

    @Composable
    fun icon()

    val placement: PreferenceScreen
    val placementStrategy: PreferencePlacementStrategy
    val visibilityClass: VisibilityClass

    val navigationRoute: String

    @Composable
    fun Preferences(modifier: Modifier)
}