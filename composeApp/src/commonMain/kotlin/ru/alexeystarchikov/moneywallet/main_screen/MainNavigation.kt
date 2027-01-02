package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withCreated
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ru.alexeystarchikov.moneywallet.AppSnackbarHost
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named
import ru.alexeystarchikov.moneywallet.ExternalUriHandler
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.accounts.accountsNavigation
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.UnsavedChangesGuard
import ru.alexeystarchikov.moneywallet.accounts.presentation.details.ACCOUNTS_PANES
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutContent
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutViewModel
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.calendar.calendarNavigation
import ru.alexeystarchikov.moneywallet.catalogs_screen.CatalogsScreen
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.currencies.currenciesNavigation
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
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.map.mapViewNavigation
import ru.alexeystarchikov.moneywallet.navigation.BackStackNavigator
import ru.alexeystarchikov.moneywallet.navigation.DeepLinkParser
import ru.alexeystarchikov.moneywallet.navigation.ListDetailPanes
import ru.alexeystarchikov.moneywallet.navigation.LocalResultEventBus
import ru.alexeystarchikov.moneywallet.navigation.listDetailHasTwoPanes
import ru.alexeystarchikov.moneywallet.navigation.ResultEventBus
import ru.alexeystarchikov.moneywallet.navigation.flowScopeOwner
import ru.alexeystarchikov.moneywallet.navigation.SharedNavTransitionLayout
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.sharedPreferenceTitle
import ru.alexeystarchikov.moneywallet.navigation.rememberAppListDetailSceneStrategy
import ru.alexeystarchikov.moneywallet.navigation.rememberFlowScopeNavEntryDecorator
import ru.alexeystarchikov.moneywallet.preferences.PREFERENCES_PANES
import ru.alexeystarchikov.moneywallet.preferences.preferencesNavigation
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.PinEnterScreen
import ru.alexeystarchikov.moneywallet.presentation.OnLifecycleEvent
import ru.alexeystarchikov.moneywallet.projection.projectionNavigation
import ru.alexeystarchikov.moneywallet.rememberSnackbarPaneNavEntryDecorator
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
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialogs
import ru.alexeystarchikov.moneywallet.whatsNew.application.WhatsNewViewModel
import ru.alexeystarchikov.moneywallet.whatsNew.domain.canShowWhatsNew
import ru.alexeystarchikov.moneywallet.whatsNew.domain.isOpenedForAction
import ru.alexeystarchikov.moneywallet.whatsNew.presentation.WhatsNewDialog
import ru.alexeystarchikov.moneywallet.whatsNew.presentation.WhatsNewHistoryContent
import kotlin.time.Duration.Companion.seconds

// Same as the Navigation 2 NavHost defaults
private const val TRANSITION_MILLIS = 700

/**
 * @param startupDialogs decides when What's new may open among the other startup dialogs
 * @param launchUri data of the Android intent that started the app
 * @param onGoBack called when going back from the first screen of [backStack] (leaves the app)
 */
@Composable
fun MainNavigation(
    backStack: NavBackStack<NavKey>,
    usePinProtection: Boolean,
    startupDialogs: StartupDialogs,
    launchUri: String? = null,
    onGoBack: () -> Unit,
    tabChangeCallBack: () -> Unit
) {
    val navigator = remember(backStack) { BackStackNavigator(backStack) }
    val resultEventBus = remember { ResultEventBus() }
    // Shared by the account and group editors and the main screen next to it on wide windows
    val accountEditGuard = remember { UnsavedChangesGuard() }

    // The PIN screen covers the navigation while locked; the back stack stays as it is
    val locked = rememberSaveable { mutableStateOf(usePinProtection) }
    val pinLockPolicy = remember { PinLockPolicy() }
    val pinAskViewModel = koinViewModel<PinAskViewModel>()
    val lockInBackground = remember { mutableStateOf(false) }
    OnLifecycleEvent { _, e ->
        if (pinLockPolicy.shouldLock(e, lockInBackground.value, locked.value))
            locked.value = true
    }
    LaunchedEffect(Unit) {
        pinAskViewModel.lockInBackground.collect {
            lockInBackground.value = it
        }
    }

    // Opened by a widget, notification, shortcut or link: What's new waits for the next normal launch
    val openedForAction = rememberSaveable { mutableStateOf(isOpenedForAction(backStack, launchUri)) }

    // The effect is produced only once, as `Unit` never changes
    DisposableEffect(Unit) {
        // Opens deep links arriving while the app is running (iOS, desktop)
        ExternalUriHandler.listener = { uri ->
            DeepLinkParser.parse(uri)
                ?.let {
                    openedForAction.value = true
                    navigator.navigate(it)
                }
                ?: Log.d("MainNavigation", "Unknown deep link: $uri")
        }
        // Removes the listener when the composable is no longer active
        onDispose {
            ExternalUriHandler.listener = null
        }
    }

    val whatsNewViewModel = koinViewModel<WhatsNewViewModel>()
    LaunchedEffect(Unit) { whatsNewViewModel.load() }

    val goBack = {
        if (!navigator.navigateUp())
            onGoBack()
    }

    // Read synchronously, as the PIN flag in App, so the layout doesn't flip after the first frame
    val listDetailFlow = koinInject<ApplicationPreferenceAccessor>().listDetailFlow
    val listDetailEnabled by listDetailFlow
        .collectAsState(initial = remember { runBlocking { listDetailFlow.first() } })

    CompositionLocalProvider(LocalResultEventBus provides resultEventBus) {
        SharedNavTransitionLayout(Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                onBack = { navigator.popBackStack() },
                sharedTransitionScope = this,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberFlowScopeNavEntryDecorator(backStack),
                    rememberSnackbarPaneNavEntryDecorator(backStack)
                ),
                sceneStrategies = listOf(
                    rememberAppListDetailSceneStrategy(listDetailEnabled),
                    DialogSceneStrategy()
                ),
                transitionSpec = {
                    fadeIn(tween(TRANSITION_MILLIS)) togetherWith fadeOut(tween(TRANSITION_MILLIS))
                },
                popTransitionSpec = {
                    fadeIn(tween(TRANSITION_MILLIS)) togetherWith fadeOut(tween(TRANSITION_MILLIS))
                },
                predictivePopTransitionSpec = {
                    fadeIn(tween(TRANSITION_MILLIS)) togetherWith fadeOut(tween(TRANSITION_MILLIS))
                },
                entryProvider = entryProvider {
                    // On wide windows account details opens next to the main screen
                    entry<MainRoutes.Main>(
                        metadata = ListDetailPanes.listPane(ACCOUNTS_PANES, detailPlaceholder = null)
                    ) { route ->
                        val mainViewModel = koinViewModel<MainViewModel>()
                        val scanViewModel = koinViewModel<ScanQrCodeViewModel>()
                        val dashboardVM = koinViewModel<DashboardViewModel>()
                        val scheduleVM = koinViewModel<ScheduledTransactionsViewModel>()
                        val budgetsVM = koinViewModel<BudgetsViewModel>()
                        val accountsVM = koinViewModel<AccountListViewModel>()
                        val accountGroupsVM = koinViewModel<AccountGroupListViewModel>()
                        // The deep link tab is applied only once, not after returning to the screen
                        val tabApplied = rememberSaveable { mutableStateOf(false) }
                        val initialTab = if (!tabApplied.value) {
                            tabApplied.value = true
                            route.tab ?: ""
                        } else
                            ""

                        val lifeCycleOwner = LocalLifecycleOwner.current
                        LaunchedEffect(Unit) {
                            val receiptInfoReceiver = EventsReceiver()
                            snapshotFlow { backStack.lastOrNull() is MainRoutes.Main }
                                .distinctUntilChanged()
                                .collect { isOnTop ->
                                    if (isOnTop) {
                                        Log.d("MainNavigation", "subscribe")
                                        receiptInfoReceiver.unsubscribe(ReceiptInfo.Success::class)
                                        receiptInfoReceiver.subscribe<ReceiptInfo.Success> { r ->
                                            GlobalBus.dropEvent(r::class)
                                            lifeCycleOwner.lifecycle.withCreated {
                                                navigator.navigate(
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

                        // Without the list-detail layout details always cover the main screen
                        val twoPanes = listDetailEnabled && listDetailHasTwoPanes()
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
                            accountEditGuard = accountEditGuard,
                            accountDetailsBeside = accountDetailsBesideMain(backStack, twoPanes),
                            openAccountId = openAccountBesideMain(backStack, twoPanes),
                            tabChangeCallBack = tabChangeCallBack
                        )
                    }

                    accountsNavigation(navigator = navigator, accountEditGuard = accountEditGuard)

                    budgetsNavigation(navigator = navigator)

                    // A preferences section when opened from the preferences list
                    entry<MainRoutes.AppAbout>(metadata = ListDetailPanes.detailPane(PREFERENCES_PANES)) {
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
                            onOpenWhatsNew = { navigator.navigate(MainRoutes.WhatsNew) },
                            onGoBack = goBack,
                            titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.AppAbout)
                        )
                    }

                    entry<MainRoutes.WhatsNew>(metadata = ListDetailPanes.detailPane(PREFERENCES_PANES)) {
                        WhatsNewHistoryContent(notes = whatsNewViewModel.history, onGoBack = goBack)
                    }

                    transactionsNavigation(navigator)

                    transactionEditNavigation(navigator)

                    preferencesNavigation(navigator)

                    entry<MainRoutes.Catalogs> {
                        val receiversViewModel = koinViewModel<ReceiversViewModel>()
                        val categoriesViewModel = koinViewModel<CategoriesViewModel>()
                        val projectsViewModel = koinViewModel<ProjectsViewModel>()
                        val tagsViewModel = koinViewModel<TagsViewModel>()

                        CatalogsScreen(
                            receiversViewModel,
                            categoriesViewModel,
                            projectsViewModel,
                            tagsViewModel,
                            onGoBack = goBack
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

                    entry<MainRoutes.BackupSignInError> {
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
                                        navigator.navigateUp()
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
                                navigator.navigateUp()
                            }
                            Log.d("MainNavigation", "Resign-in: finishing activity")
                        }

                        Text(
                            text = stringResource(Res.string.notifications_backup_error_sign_in_request_error),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    entry<MainRoutes.QuotaError> {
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
            )

            if (locked.value) {
                PinScreen(onUnlocked = { locked.value = false })
            }

            val whatsNew by whatsNewViewModel.pending.collectAsState()
            val whatsNewReady = whatsNew.isNotEmpty() && canShowWhatsNew(
                locked = locked.value,
                mainScreenOnTop = backStack.lastOrNull() is MainRoutes.Main,
                openedForAction = openedForAction.value
            )
            LaunchedEffect(whatsNewReady) { startupDialogs.setWhatsNewReady(whatsNewReady) }
            val startupDialogsState by startupDialogs.state.collectAsState()
            if (whatsNewReady && startupDialogsState.whatsNewOpen)
                WhatsNewDialog(notes = whatsNew, onDismiss = whatsNewViewModel::dismiss)
        }
    }
}

@Composable
private fun PinScreen(onUnlocked: () -> Unit) {
    val viewModel = koinViewModel<PinAskViewModel>()

    PinBackHandler()

    Scaffold(
        snackbarHost = { AppSnackbarHost() },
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
            onEnter = { onUnlocked() },
            useBiometrics = useBiometrics
        )
    }
}
