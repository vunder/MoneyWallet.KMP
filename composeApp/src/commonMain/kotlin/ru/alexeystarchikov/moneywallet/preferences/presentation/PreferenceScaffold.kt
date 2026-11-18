package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.navigation.sharedNavBounds
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

/** Shared element key of a preferences section title, animated from the preferences list to the section */
data class PreferenceTitleSharedKey(val screen: PreferenceScreen)

/** Animates the title of the [screen] section between the preferences list and the section */
@Composable
fun Modifier.sharedPreferenceTitle(screen: PreferenceScreen): Modifier =
    sharedNavBounds(PreferenceTitleSharedKey(screen))

@Composable
fun PreferenceScaffold(
    title: String,
    onGoBack: () -> Unit,
    titleModifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(modifier = titleModifier, text = title) },
                navigationIcon = {
                    BackNavigationButton(onClick = {
//                        snackbarHostState.currentSnackbarData?.dismiss()
                        onGoBack()
                    })
                },
            )
        },
        content = content
    )
}
