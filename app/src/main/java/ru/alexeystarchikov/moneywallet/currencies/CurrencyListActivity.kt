package ru.alexeystarchikov.moneywallet.currencies

import android.os.Bundle
import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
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
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrenciesListContent
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyEditScreen
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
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

        val lifeCycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(lifeCycleOwner.lifecycle) {
            navController.currentBackStackEntryFlow.collect { entry ->
                val entryName = entry.destination.route ?: entry.id
                screenLogger.pageStart(entryName, entryName)
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        var toolbarTextResource by remember { mutableIntStateOf(0) }

                        LaunchedEffect(lifeCycleOwner.lifecycle) {
                            navController.currentBackStackEntryFlow.collect { entry ->
                                toolbarTextResource = when {
                                    entry.destination.route == Screen.CurrenciesScreen.route ->
                                        R.string.title_activity_currencies

                                    entry.destination.route?.startsWith(Screen.CurrencyEditScreen.route) == true -> {
                                        Log.d("", "${entry.arguments?.getString("currencyId")}")
                                        val currencyId =
                                            entry.arguments?.getUUID("currencyId") ?: emptyGuid()
                                        if (currencyId.isEmpty())
                                            R.string.currency_create_title
                                        else
                                            R.string.currency_edit_title
                                    }

                                    else -> 0
                                }
                            }
                        }

                        Text(text = if (toolbarTextResource > 0) stringResource(id = toolbarTextResource) else "")
                    },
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
                val snackbarHostState = remember { SnackbarHostState() }
                val viewModel = hiltViewModel<CurrencyListViewModel>()
                val currencies by viewModel.currencies.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        FloatingActionButton(onClick = {
                            navController.navigate(Screen.CurrencyEditScreen.withArgs(emptyGuid().asString()))
                        }) {
                            Icon(Icons.Default.Add, "")
                        }
                    }
                ) { innerPaddings ->
                    CurrenciesListContent(
                        modifier = Modifier
                            .padding(innerPaddings)
                            .fillMaxSize(),
                        currencies = currencies,
                        snackbarHostState = snackbarHostState,
                        onCurrencyEdit = { navController.navigate(Screen.CurrencyEditScreen.withArgs(it.asString())) }
                    )
                }
            }

            composable(
                route = Screen.CurrencyEditScreen.route + "/{currencyId}",
                arguments = listOf(
                    navArgument("currencyId") {
                        type = NavType.StringType
                        defaultValue = null
                        nullable = true
                    }
                )
            ) { backStackEntry ->
                val currencyId =
                    backStackEntry.arguments?.getString("currencyId")?.toUUID() ?: emptyGuid()

                CurrencyEditScreen(
                    currencyId = currencyId,
                    onGoBack = { navController.popBackStack() }
                )
            }
        }
    }
}
