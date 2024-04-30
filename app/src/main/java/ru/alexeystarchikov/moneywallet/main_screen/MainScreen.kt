package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.rememberSwipeableState
import androidx.compose.material.swipeable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.presentation.MainScreenNavigation
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun MainScreen(
    navController: NavHostController,
    builder: NavGraphBuilder,
    onGoBack: () -> Unit
) {
    var navigationSelectedItem by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(id = R.string.app_name)) }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = navigationSelectedItem == 0,
                    alwaysShowLabel = false,
                    icon = { Icon(Icons.Default.Dashboard, null) },
                    label = { Text(stringResource(id = R.string.title_review)) },
                    onClick = {
                        navigationSelectedItem = 0
                    }
                )
                NavigationBarItem(
                    selected = navigationSelectedItem == 1,
                    alwaysShowLabel = false,
                    icon = { Icon(Icons.AutoMirrored.Default.List, null) },
                    label = { Text(stringResource(id = R.string.title_accounts)) },
                    onClick = {
                        navigationSelectedItem = 1
                    }
                )
                NavigationBarItem(
                    selected = navigationSelectedItem == 2,
                    alwaysShowLabel = false,
                    icon = { Icon(Icons.Default.Schedule, null) },
                    label = { Text(stringResource(id = R.string.title_schedule)) },
                    onClick = {
                        navigationSelectedItem = 2
                    }
                )
                NavigationBarItem(
                    selected = navigationSelectedItem == 3,
                    alwaysShowLabel = false,
                    icon = {
                        Icon(
                            painterResource(id = R.drawable.ic_account_balance_wallet_black_24dp),
                            null
                        )
                    },
                    label = { Text(stringResource(id = R.string.title_budgets)) },
                    onClick = {
                        navigationSelectedItem = 3
//                        navController.navigate("main-budgets") {
//                            popUpTo("main0") {
//                                saveState = true
//                            }
//                            launchSingleTop = true
//                            restoreState = true
//                        }
                    }
                )
            }
        }
    ) { innerPaddings ->
//        MainScreenNavigation(navController, builder)
        val swipeableState = rememberSwipeableState(0)
        Box(modifier = Modifier.padding(innerPaddings).swipeable(
            state = swipeableState,
            anchors = mapOf(0f to 0),
            orientation = Orientation.Horizontal
        )) {
            when (navigationSelectedItem) {
                0 -> Text("dashboard")
                1 -> Text("accounts")
                2 -> Text("schedule")
                else -> Text("budgets")
            }
        }
    }
}
