package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withCreated
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_backup_error_sign_in_request_error
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named
import ru.alexeystarchikov.moneywallet.ExternalUriHandler
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.accounts.accountsNavigation
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutContent
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutViewModel
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.calendar.calendarNavigation
import ru.alexeystarchikov.moneywallet.catalogs_screen.CatalogsScreen
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.currencies.currenciesNavigation
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.loanCalculator.loanCalculatorNavigation
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.application.PinAskViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.budgetsNavigation
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.domain.AuthRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.RootRoutes
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.map.mapViewNavigation
import ru.alexeystarchikov.moneywallet.navigation.DeepLinkParser
import ru.alexeystarchikov.moneywallet.navigation.LocalFlowScope
import ru.alexeystarchikov.moneywallet.navigation.LocalResultEventBus
import ru.alexeystarchikov.moneywallet.navigation.NavControllerFlowScope
import ru.alexeystarchikov.moneywallet.navigation.NavControllerNavigator
import ru.alexeystarchikov.moneywallet.navigation.ResultEventBus
import ru.alexeystarchikov.moneywallet.navigation.flowScopeOwner
import ru.alexeystarchikov.moneywallet.preferences.preferencesNavigation
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.PinEnterScreen
import ru.alexeystarchikov.moneywallet.presentation.OnLifecycleEvent
import ru.alexeystarchikov.moneywallet.projection.projectionNavigation
import ru.alexeystarchikov.moneywallet.reports.reportsNavigation
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.scheduledTransactionsHistoryNavigation
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfo
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.transaction_edit.transactionEditNavigation
import ru.alexeystarchikov.moneywallet.transactions.presentation.transactionsNavigation
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel
import kotlin.time.Duration.Companion.seconds

@Composable
fun MainNavigation(
    navController: NavHostController,
    usePinProtection: Boolean,
    onGoBack: () -> Unit,
    tabChangeCallBack: () -> Unit
) {
    val flowScope = remember(navController) { NavControllerFlowScope(navController) }
    val resultEventBus = remember { ResultEventBus() }
    CompositionLocalProvider(
        LocalFlowScope provides flowScope,
        LocalResultEventBus provides resultEventBus
    ) {
        MainNavigationContent(navController, usePinProtection, onGoBack, tabChangeCallBack)
    }
}

@Composable
private fun MainNavigationContent(
    navController: NavHostController,
    usePinProtection: Boolean,
    onGoBack: () -> Unit,
    tabChangeCallBack: () -> Unit
) {
    // Feature navigation goes through the navigator; the host below keeps using navController
    val navigator = remember(navController) { NavControllerNavigator(navController) }
    val useAuthenticationNavGraph = remember { mutableStateOf(usePinProtection) }
    val shouldNavigateToAuthentication = remember { mutableStateOf(usePinProtection) }
    val pinAskViewModel = koinViewModel<PinAskViewModel>()
    val lockInBackground = remember { mutableStateOf(false) }
    OnLifecycleEvent { _, e ->
        if (e == Lifecycle.Event.ON_RESUME
            && lockInBackground.value
            && navController.currentDestination?.hasRoute(AuthRoutes.EnterPin::class) != true
        ) {
            if (shouldNavigateToAuthentication.value)
                navController.navigate(RootRoutes.Auth)
            shouldNavigateToAuthentication.value = true
        }
    }
    LaunchedEffect(Unit) {
        pinAskViewModel.lockInBackground.collect {
            lockInBackground.value = it
        }
    }

    // The effect is produced only once, as `Unit` never changes
    DisposableEffect(Unit) {
        // Sets up the listener to navigate to the route matching the URI (iOS, desktop).
        // Android intents are still matched by Nav2 through the `navDeepLink` declarations.
        ExternalUriHandler.listener = { uri ->
            DeepLinkParser.parse(uri)
                ?.let { navController.navigate(it) }
                ?: Log.d("MainNavigation", "Unknown deep link: $uri")
        }
        // Removes the listener when the composable is no longer active
        onDispose {
            ExternalUriHandler.listener = null
        }
    }

    NavHost(
        navController = navController,
        startDestination =
            if (useAuthenticationNavGraph.value)
                RootRoutes.Auth::class
            else
                RootRoutes.Main::class
    ) {
        navigation<RootRoutes.Auth>(
            startDestination = AuthRoutes.EnterPin::class
        ) {
            composable<AuthRoutes.EnterPin> {
                val viewModel = koinViewModel<PinAskViewModel>()

                PinBackHandler()

                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
                ) { innerPaddings ->
                    val useBiometrics = runBlocking {
                        viewModel.useBiometrics.first()
                    }

                    PinEnterScreen(
                        modifier = Modifier
                            .padding(innerPaddings)
                            .fillMaxSize(),
                        mode = PinEnterMode.Ask,
                        isCorrect = viewModel::isCorrectPin,
                        onEnter = {
                            if (currentPlatform.platform == "ios") {
                                // On iOS FaceID changes lifecycle, app goes to PAUSE
                                // therefore, need to skip one round of auth navigation
                                shouldNavigateToAuthentication.value = false
                                useAuthenticationNavGraph.value = false
                            }

                            if (navController.previousBackStackEntry == null) {
                                navController.navigate(RootRoutes.Main) {
                                    popUpTo(RootRoutes.Auth) {
                                        inclusive = true
                                    }
                                }
                            } else {
                                navController.popBackStack()
                            }
                        },
                        useBiometrics = useBiometrics
                    )
                }
            }
        }
        navigation<RootRoutes.Main>(
            startDestination = MainRoutes.Main::class
        ) {
            composable<MainRoutes.Main>(
                deepLinks = listOf(navDeepLink { uriPattern = "mwapp://main/{tab}" }),
            ) { backStackEntry ->
                val mainViewModel =
                    koinViewModel<MainViewModel>(viewModelStoreOwner = backStackEntry)
                val scanViewModel =
                    koinViewModel<ScanQrCodeViewModel>(viewModelStoreOwner = backStackEntry)
                val dashboardVM = koinViewModel<DashboardViewModel>()
                val scheduleVM = koinViewModel<ScheduledTransactionsViewModel>()
                val budgetsVM =
                    koinViewModel<BudgetsViewModel>(viewModelStoreOwner = backStackEntry)
                val accountsVM = koinViewModel<AccountListViewModel>()
                val accountGroupsVM = koinViewModel<AccountGroupListViewModel>()
                val initialTab = if (!backStackEntry.savedStateHandle.contains(("foo"))) {
                    backStackEntry.savedStateHandle["foo"] = true
                    backStackEntry.toRoute<MainRoutes.Main>().tab ?: ""
                } else
                    ""

                val lifeCycleOwner = LocalLifecycleOwner.current
                LaunchedEffect(Unit) {
                    val receiptInfoReceiver = EventsReceiver()
                    navController.currentBackStackEntryFlow.collect {
                        if (it.destination.hasRoute(MainRoutes.Main::class)) {
                            Log.d("MainNavigation", "subscribe")
                            receiptInfoReceiver.unsubscribe(ReceiptInfo.Success::class)
                            receiptInfoReceiver.subscribe<ReceiptInfo.Success> { r ->
                                GlobalBus.dropEvent(r::class)
//                            delay(300)
                                lifeCycleOwner.lifecycle.withCreated {
                                    navController.navigate(
                                        TransactionEditRoutes.Editor.scanResult(r.qr)
                                    )
                                }
                            }
                        } else {
                            Log.d("MainNavigation", "unsubscribe")
                            receiptInfoReceiver.unsubscribe()
                        }
                    }
                }

                MainScreen(
                    navigator = navigator,
                    viewModel = mainViewModel,
                    scanViewModel = scanViewModel,
                    dashboardViewModel = dashboardVM,
                    scheduleViewModel = scheduleVM,
                    budgetsViewModel = budgetsVM,
                    accountListViewModel = accountsVM,
                    accountGroupsViewModel = accountGroupsVM,
                    activeTab = initialTab,
                    tabChangeCallBack = tabChangeCallBack
                )
            }

            accountsNavigation(navigator = navigator)

            budgetsNavigation(navigator = navigator)

            composable<MainRoutes.AppAbout> {
                val mainViewModel =
                    koinViewModel<MainViewModel>(viewModelStoreOwner = flowScopeOwner<MainRoutes.Main>())
                val viewModel = koinViewModel<AppAboutViewModel>()

                AppAboutContent(
                    storeName = viewModel.storeName,
                    isRussian = mainViewModel.isRussian,
                    onSendEmail = viewModel::sendEmail,
                    onSendIconAuthorEmail = viewModel::sendIconAuthorEmail,
                    onOpenVkPage = viewModel::openVkPage,
                    onOpenFbPage = viewModel::openFbPage,
                    onOpenUserGuide = viewModel::openUserGuide,
                    onGoBack = onGoBack
                )
            }

            transactionsNavigation(navigator)

            transactionEditNavigation(navigator)

            preferencesNavigation(navigator)

            composable<MainRoutes.Catalogs> {
                val receiversViewModel = koinViewModel<ReceiversViewModel>()
                val categoriesViewModel = koinViewModel<CategoriesViewModel>()
                val projectsViewModel = koinViewModel<ProjectsViewModel>()
                val tagsViewModel = koinViewModel<TagsViewModel>()

                CatalogsScreen(
                    receiversViewModel,
                    categoriesViewModel,
                    projectsViewModel,
                    tagsViewModel,
                    onGoBack = onGoBack
                )
            }

            calendarNavigation(navigator)

            loanCalculatorNavigation(navigator)

            scheduledTransactionsHistoryNavigation(navigator)

            currenciesNavigation(navigator)

            mapViewNavigation(navigator)

            reportsNavigation(
                navigator = navigator,
                onOpenTransaction = { navigator.navigate(TransactionEditRoutes.Editor.edit(it)) }
            )

            projectionNavigation(navigator)

            composable<MainRoutes.BackupSignInError>(
                deepLinks = listOf(navDeepLink { uriPattern = "mwapp://backup-sign-in-error" })
            ) {
                val authLayer =
                    koinInject<AuthLayerWrapper>(named("GenericCloudStorageAuthenticator"))
                LaunchedEffect(Unit) {

                    if (!authLayer.initialize(true)) {
                        Log.d("MainNavigation", "Resign-in: starting sign-in scope")
                        val channel = Channel<AuthState>()
                        val job = Job()
                        val scope = CoroutineScope(Dispatchers.IO + job)
                        scope.launch {
                            authLayer.state
                                .onEach { Log.d("MainNavigation", "Resign-in: wrapper.state=$it") }
                                .filter { it.isDeterministic() }
                                .collect { state ->
                                    channel.send(state)
                                    Log.d("MainNavigation", "cancelling collect")
                                    scope.cancel()
                                }
                        }
                        scope.launch {
                            Log.d("MainNavigation", "Resign-in: receiving state in channel")
                            if (channel.receive() == AuthState.SignedIn) {
                                Log.d("MainNavigation", "Resign-in: calling callback")
                                navController.navigateUp()
                                Log.d("MainNavigation", "Resign-in: stopping scope by cancelling")
                                scope.cancel()
                            }
                        }
                        scope.launch {
                            delay(60.seconds)
                            Log.d("MainNavigation", "Resign-in: cancelling await due to timeout")
                            scope.cancel()
                        }
                        Log.d(
                            "MainNavigation",
                            "Resign-in: starting to wait for sign-in to complete..."
                        )
                        try {
                            job.join()
                        } catch (e: Throwable) {
                            Log.d("MainNavigation", "Resign-in: error job wait - ${e.message}")
                        }
                        Log.d("MainNavigation", "Resign-in: sign-in to completed!")
                    } else {
                        navController.navigateUp()
                    }
                    Log.d("MainNavigation", "Resign-in: finishing activity")
                }

                Text(
                    text = stringResource(Res.string.notifications_backup_error_sign_in_request_error),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            composable<MainRoutes.QuotaError>(
                deepLinks = listOf(navDeepLink { uriPattern = "mwapp://quota-error" })
            ) {
                val appServices = koinInject<AppServices>()
                val databasePreferences = koinInject<DatabasePreferenceAccessor>()
                LaunchedEffect(Unit) {
                    val provider = databasePreferences.autoBackupAuthProviderFlow.first()
                    when (provider) {
                        CloudStorageAuthProvider.Microsoft -> appServices.openUrl("https://onedrive.live.com/?v=managestorage")
                        CloudStorageAuthProvider.Yandex -> appServices.openUrl("https://disk.yandex.ru/client/memory-management")
                    }
                }
            }
        }
    }
}
