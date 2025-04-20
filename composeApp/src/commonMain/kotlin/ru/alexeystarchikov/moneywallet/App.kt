package ru.alexeystarchikov.moneywallet

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.main_screen.MainNavigation
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
@Preview
fun App() {
    AppTheme {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        CompositionLocalProvider(
//            LocalSubscriptionHelper provides subscriptionHelper,
            LocalSnackbarHostState provides snackbarHostState
        ) {

            var appGoBack by remember { mutableStateOf(false) }
            if (appGoBack) {
                appGoBack = false
                val appServices = koinInject<AppServices>()
                appServices.onBackPressed()
            }

            MainNavigation(
                navController = navController,
                usePinProtection = false,//passwordProtection && (isRoot || lockInBackground),
                onGoBack = {
                    if (!navController.navigateUp())
                        appGoBack = true
                },
                tabChangeCallBack = {}
            )
        }
    }
}