package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.accounts.AccountListViewModel
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutContent
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.preferences.analytics.presentation.AnalyticsContent
import ru.alexeystarchikov.moneywallet.preferences.app.presentation.ApplicationPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.confirmations.presentation.ConfirmationsPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.database.presentation.DatabasePreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.security.application.SecurityPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.PinEnterScreen
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.SecurityPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutEditPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutsPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.CategorySelectDialogContent
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation.SynchronizationLogScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation.SynchronizationPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.transactions.presentation.TransactionsPreferencesContent
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import java.math.BigDecimal

@Composable
fun PreferencesNavigation(
    navController: NavHostController,
    modifier: Modifier,
    onNavigateBack: () -> Unit
) {
    val viewModel = hiltViewModel<PreferencesViewModel>()
    val extendedPreferences by viewModel.extendedPreferences.collectAsState()
    val isProVersion by viewModel.isProVersion.collectAsState()
    val syncViewModel = hiltViewModel<SynchronizationPreferencesViewModel>()
    val syncStatus by syncViewModel.latestStatusFlow.collectAsState(initial = null)

    LaunchedEffect(Unit) {
        navController.currentBackStackEntryFlow
            .collect {
                viewModel.traceScreen(it.destination.route ?: "")
            }
    }

    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = PrefsScreen.ListScreen.route
    ) {
        composable(route = PrefsScreen.ListScreen.route) {
            PreferencesListContent(
                syncStatus = syncStatus,
                extendedPreferences = extendedPreferences,
                showPurchase = !isProVersion
            ) {
                when (it) {
                    PreferenceScreen.Security -> navController.navigate(PrefsScreen.SecurityScreen.route)
                    PreferenceScreen.Application -> navController.navigate(PrefsScreen.ApplicationScreen.route)
                    PreferenceScreen.Transactions -> navController.navigate(PrefsScreen.TransactionsScreen.route)
                    PreferenceScreen.Shortcuts -> navController.navigate(PrefsScreen.ShortcutsScreen.route)
                    PreferenceScreen.Confirmations -> navController.navigate(PrefsScreen.ConfirmationsScreen.route)
                    PreferenceScreen.Database -> navController.navigate(PrefsScreen.DatabaseScreen.route)
                    PreferenceScreen.Synchronization -> navController.navigate(PrefsScreen.SynchronizationScreen.route)
                    PreferenceScreen.SharedData -> navController.navigate(PrefsScreen.SharedDataScreen.route)
                    PreferenceScreen.Notifications -> navController.navigate(PrefsScreen.NotificationsScreen.route)
                    PreferenceScreen.Analytics -> navController.navigate(PrefsScreen.AnalyticsScreen.route)
                    PreferenceScreen.AppAbout -> navController.navigate(PrefsScreen.AboutScreen.route)
                    PreferenceScreen.Purchase -> {}
                }
            }
        }

        composable(route = PrefsScreen.SecurityScreen.route) { backStackEntry ->
            val securityPreferencesViewModel =
                hiltViewModel<SecurityPreferencesViewModel>(backStackEntry)
            SecurityPreferencesScreen(
                viewModel = securityPreferencesViewModel,
                onSecurityEnableChanged = { enableSecurity ->
                    if (enableSecurity)
                        navController.navigate(PrefsScreen.SecurityPinEnterScreen.setupNewPin())
                    else
                        navController.navigate(PrefsScreen.SecurityPinEnterScreen.askPinToDisable())
                },
                onChangePin = { navController.navigate(PrefsScreen.SecurityPinEnterScreen.change()) }
            )
        }

        composable(
            route = PrefsScreen.SecurityPinEnterScreen.route + "?mode={mode}",
            arguments = listOf(navArgument("mode") { type = NavType.StringType })
        ) { backStackEntry ->
            val securityScreenEntry =
                remember(backStackEntry) { navController.getBackStackEntry(PrefsScreen.SecurityScreen.route) }
            val securityPreferencesViewModel =
                hiltViewModel<SecurityPreferencesViewModel>(securityScreenEntry)

            val mode = PinEnterMode.valueOf(backStackEntry.arguments?.getString("mode") ?: "")
            PinEnterScreen(
                mode = mode,
                isCorrect = securityPreferencesViewModel::isCorrectPin,
                onEnter = {
                    if (it.isNotBlank()) {
                        when (mode) {
                            PinEnterMode.Create -> {
                                securityPreferencesViewModel.setPin(it)
                                securityPreferencesViewModel.setPasswordProtection(true)
                            }

                            PinEnterMode.AskToDisable -> {
                                securityPreferencesViewModel.setPasswordProtection(false)
                                securityPreferencesViewModel.setUseBiometric(false)
                            }

                            PinEnterMode.Update ->
                                securityPreferencesViewModel.setPin(it)

                            else -> {}
                        }
                    }
                    navController.popBackStack()
                },
                useBiometrics = securityPreferencesViewModel.useBiometricValue
            )
        }

        composable(route = PrefsScreen.ApplicationScreen.route) {
            ApplicationPreferencesContent()
        }

        composable(route = PrefsScreen.TransactionsScreen.route) {
            TransactionsPreferencesContent()
        }

        composable(route = PrefsScreen.ShortcutsScreen.route) { backStackEntry ->
            val shortcutsViewmodel = hiltViewModel<ShortcutsViewModel>(backStackEntry)
            ShortcutsPreferencesScreen(shortcutsViewmodel) { shortcutId ->
                navController.navigate(
                    if (shortcutId.isNullOrEmpty())
                        PrefsScreen.ShortcutEditScreen.route
                    else
                        PrefsScreen.ShortcutEditScreen.edit(shortcutId)
                )
            }
        }

        composable(
            route = PrefsScreen.ShortcutEditScreen.route + "?shortcutId={shortcutId}",
            arguments = listOf(navArgument("shortcutId") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val shortcutId = backStackEntry.arguments?.getString("shortcutId")
            val shortcutEditViewModel: ShortcutEditViewModel = hiltViewModel(backStackEntry)
            shortcutEditViewModel.setShortcutId(shortcutId)
            val shortcutsViewmodel =
                hiltViewModel<ShortcutsViewModel>(navController.previousBackStackEntry!!)

            ShortcutEditPreferencesScreen(
                viewModel = shortcutEditViewModel,
                onAmountChangeRequest = { amount, currencyId ->
                    navController.navigate(PrefsScreen.AmountSelectScreen.input(amount, currencyId))
                },
                onCategoryChangeRequest = {
                    navController.navigate(PrefsScreen.CategorySelectScreen.route)
                },
                onReceiverChangeRequest = {
                    navController.navigate(PrefsScreen.ReceiverSelectScreen.route)
                },
                onAccountSelectRequest = {
                    navController.navigate(PrefsScreen.AccountSelectScreen.route)
                },
                onProjectSelectRequest = {
                    navController.navigate(PrefsScreen.ProjectSelectScreen.route)
                },
                onGoBack = {
                    shortcutsViewmodel.refreshList()
                    navController.popBackStack()
                }
            )
        }

        dialog(
            route = PrefsScreen.AmountSelectScreen.route + "?amount={amount}&currencyId={currencyId}",
            arguments = listOf(
                navArgument("amount") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("currencyId") {
                    type = NavType.StringType
                    nullable = true
                }
            )
        ) { backStackEntry ->
            val inputAmount = BigDecimal(backStackEntry.arguments?.getString("amount") ?: "0")
            val inputCurrencyId = backStackEntry.arguments?.getUUID("currencyId") ?: emptyGuid()
            val amountViewModel = hiltViewModel<AmountViewModel>()
            amountViewModel.setup(
                inputAmount,
                inputCurrencyId,
                inputAmount <= BigDecimal.ZERO,
                NegativeSignUsage.DontCare
            )
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)
            AmountSelectDialogContent(
                viewModel = amountViewModel,
                onDismiss = { navController.popBackStack() },
                onAmountSelected = {
                    amountViewModel.equals()
                    shortcutEditViewModel.setAmount(amountViewModel.currentNumber)
                    navController.popBackStack()
                })
        }

        dialog(
            route = PrefsScreen.CategorySelectScreen.route + "?categoryId={categoryId}&accountId={accountId}",
            arguments = listOf(
                navArgument("categoryId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("accountId") {
                    type = NavType.StringType
                    nullable = true
                }
            )
        ) {
            val categoryViewModel = hiltViewModel<CategorySelectViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)
            CategorySelectDialogContent(
                viewModel = categoryViewModel,
                onCategorySelected = { categoryId ->
                    shortcutEditViewModel.setCategoryId(categoryId)
                    navController.popBackStack()
                },
                onAccountSelected = { accountId ->
                    shortcutEditViewModel.setTransferAccountId(accountId)
                    navController.popBackStack()
                }
            )
        }

        dialog(
            route = PrefsScreen.ReceiverSelectScreen.route + "?receiverId={receiverId}",
            arguments = listOf(navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            })
        ) {
            val receiversViewModel = hiltViewModel<ReceiversViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)
            ReceiverSelectDialogContent(viewModel = receiversViewModel) { receiverId ->
                shortcutEditViewModel.setReceiverId(receiverId)
                navController.popBackStack()
            }
        }

        dialog(
            route = PrefsScreen.AccountSelectScreen.route + "?accountId={accountId}",
            arguments = listOf(navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            })
        ) {
            val accountListViewModel = hiltViewModel<AccountListViewModel>()
            val accounts by accountListViewModel.accounts.collectAsState(initial = emptyList())
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)
            AccountSelectDialogContent(accounts = accounts.toImmutableList()) { accountId ->
                shortcutEditViewModel.setAccountId(accountId)
                navController.popBackStack()
            }
        }

        dialog(
            route = PrefsScreen.ProjectSelectScreen.route + "?projectId={projectId}",
            arguments = listOf(navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            })
        ) {
            val projectsViewModel = hiltViewModel<ProjectsViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)
            ProjectSelectDialogContent(viewModel = projectsViewModel) { projectId ->
                shortcutEditViewModel.setProjectId(projectId)
                navController.popBackStack()
            }
        }

        composable(route = PrefsScreen.ConfirmationsScreen.route) {
            ConfirmationsPreferencesContent()
        }

        composable(route = PrefsScreen.DatabaseScreen.route) {
            DatabasePreferencesContent()
        }

        composable(route = PrefsScreen.SynchronizationScreen.route) {
            SynchronizationPreferencesContent(
                syncViewModel,
                onLogScreen = { navController.navigate(PrefsScreen.SynchronizationLogScreen.route) },
                onGoBack = onNavigateBack
            )
        }

        composable(route = PrefsScreen.SynchronizationLogScreen.route) {
            SynchronizationLogScreen()
        }

        composable(route = PrefsScreen.SharedDataScreen.route) {
        }

        composable(route = PrefsScreen.NotificationsScreen.route) {
            NotificationsPreferencesContent()
        }

        composable(route = PrefsScreen.AnalyticsScreen.route) {
            AnalyticsContent()
        }

        composable(route = PrefsScreen.AboutScreen.route) {
            AppAboutContent()
        }
    }
}
