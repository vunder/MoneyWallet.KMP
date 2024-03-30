package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.LocalBillingHelper
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

val LocalSnackbarHostState =
    staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesScreen(onNavigateBack: () -> Unit) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val billingHelper = LocalBillingHelper.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(true) {
        billingHelper.showErrorHandler = { errorMessage ->
            snackbarHostState.currentSnackbarData?.dismiss()
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = errorMessage,
                    duration = SnackbarDuration.Long,
                    withDismissAction = true
                )
            }
        }
    }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        var toolbarTextResource by remember { mutableIntStateOf(R.string.prefs_activity_title) }

                        val lifeCycleOwner = LocalLifecycleOwner.current
                        LaunchedEffect(lifeCycleOwner.lifecycle) {
                            navController.currentBackStackEntryFlow.collect { entry ->
                                toolbarTextResource = when (entry.destination.route) {
                                    PrefsScreen.SecurityScreen.route -> R.string.prefs_security
                                    PrefsScreen.ApplicationScreen.route -> R.string.prefs_application
                                    PrefsScreen.TransactionsScreen.route -> R.string.prefs_transactions
                                    PrefsScreen.ShortcutsScreen.route -> R.string.prefs_shortcuts
                                    PrefsScreen.ConfirmationsScreen.route -> R.string.prefs_confirmations
                                    PrefsScreen.DatabaseScreen.route -> R.string.prefs_database
                                    PrefsScreen.SynchronizationScreen.route, PrefsScreen.SynchronizationLogScreen.route -> R.string.prefs_sync
                                    PrefsScreen.SharedDataScreen.route -> R.string.prefs_shared_data
                                    PrefsScreen.NotificationsScreen.route -> R.string.prefs_notifications
                                    PrefsScreen.AnalyticsScreen.route -> R.string.prefs_app_analytics
                                    PrefsScreen.AboutScreen.route -> R.string.prefs_about
//                                    PrefsScreen.PurchaseScreen.route -> R.string.prefs_purchase

                                    else -> {
                                        if (entry.destination.route?.startsWith(PrefsScreen.ShortcutEditScreen.route) == true) {
                                            if (entry.arguments?.getString("shortcutId")
                                                    .isNullOrBlank()
                                            )
                                                R.string.prefs_shortcuts_create
                                            else
                                                R.string.prefs_shortcuts_edit
                                        } else if (entry.destination.route?.startsWith(PrefsScreen.SecurityPinEnterScreen.route) == true)
                                            R.string.prefs_security
                                        else
                                            R.string.prefs_activity_title
                                    }
                                }
                            }
                        }

                        Text(text = stringResource(id = toolbarTextResource))
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            if (!navController.popBackStack())
                                onNavigateBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    },
                )
            }
        ) { innerPaddings ->
            PreferencesNavigation(
                modifier = Modifier.padding(innerPaddings),
                navController = navController,
                onNavigateBack = onNavigateBack
            )
        }
    }
}
