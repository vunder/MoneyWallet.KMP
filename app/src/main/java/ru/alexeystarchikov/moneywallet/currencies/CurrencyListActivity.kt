package ru.alexeystarchikov.moneywallet.currencies

import android.os.Bundle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrenciesListScreen
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyEditScreen
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toUUID

@AndroidEntryPoint
class CurrencyListActivity : ComposableActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.title_activity_currencies)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ScreenContent() {
        val navController = rememberNavController()
        val viewModel = hiltViewModel<CurrencyListViewModel>()

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = { Text(text = stringResource(id = R.string.title_activity_currencies)) },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (!navController.popBackStack())
                                onBackPressedDispatcher.onBackPressed()
                        }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null)
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.refreshCurrencies() }) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                        }
                    }
                )
            }
        ) { innerPaddings ->
            CurrenciesNavigation(
                modifier = Modifier.padding(innerPaddings),
                navController = navController,
                startDestination = Screen.CurrenciesScreen.route
            )
        }
    }

    @Composable
    fun CurrenciesNavigation(
        modifier: Modifier = Modifier,
        navController: NavHostController,
        startDestination: String
    ) {
        NavHost(
            modifier = modifier,
            navController = navController,
            startDestination = startDestination
        ) {
            composable(route = Screen.CurrenciesScreen.route) {
                CurrenciesListScreen()
            }

            composable(
                route = Screen.CurrencyEditScreen.route,
                arguments = listOf(
                    navArgument("currencyId") {
                        type = NavType.StringType
                    }
                )
            ) { backStackEntry ->
                val currencyId =
                    backStackEntry.arguments?.getString("currencyId")?.toUUID() ?: emptyGuid()

                CurrencyEditScreen(currencyId)
            }
        }
    }
}
