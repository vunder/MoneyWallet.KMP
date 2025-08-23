package ru.alexeystarchikov.moneywallet

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.NotificationSyncConflictResolution
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.MainNavigation
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppAnalyticsDialog
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppRateDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.TransactionsWatcherService

lateinit var localSubscriptionHelper: SubscriptionHelper

@Composable
@Preview
fun App() {
    AppTheme {
        koinInject<PermissionsController>().requestNotificationsPermissions()

        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        val eventReceiver = remember { EventsReceiver() }
        val syncConflictOptions =
            remember { mutableStateOf<NotificationSyncConflictResolution?>(null) }
        val toastManager = remember { ToastManager() }

        LaunchedEffect(Unit) {
            eventReceiver.unsubscribe()
            eventReceiver.subscribe<ShowSnackbarMessageEvent> {
                CoroutineScope(Dispatchers.Default).launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = it.message,
                        actionLabel = it.action,
                        withDismissAction = it.canDismiss,
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed)
                        it.onAction.invoke()
                }
            }
            eventReceiver.subscribe<NotificationSyncConflictResolution.Request> {
                syncConflictOptions.value = it
            }
            eventReceiver.subscribe<ToastMessageEvent> { message ->
                CoroutineScope(Dispatchers.Main).launch {
                    toastManager.showToast(message.message, message.toastDurationType)
                }
            }
        }

        val sp = koinInject<SynchronizationStatusProvider>()
        SyncConflictResolutionDialog(
            state = syncConflictOptions,
            onSyncNormal = {
                sp.syncWithOptions(syncConflictOptions.value!!.let {
                    NotificationSyncConflictResolution.NormalSync(
                        it
                    )
                })
                syncConflictOptions.value = null
            },
            onSyncRestore = {
                sp.syncWithOptions(syncConflictOptions.value!!.let {
                    NotificationSyncConflictResolution.ReplaceData(
                        it
                    )
                })
                syncConflictOptions.value = null
            },
            onDismiss = { syncConflictOptions.value = null }
        )

        remember {
            val koin = KoinPlatform.getKoin()
            TransactionsWatcherService(
                koin.get<IMoneyWalletDatabase>(),
                koin.get<ApplicationPreferenceAccessor>(),
                koin.get<SynchronizationPreferenceAccessor>(),
                koin.get<TransactionPreferenceAccessor>(),
                koin.get<DashboardTotalsStorage>(),
                currentPlatform,
                koin.get<WidgetHelper>(),
                koin.get<SynchronizationStatusProvider>()
            )
        }

        val localLifecycleOwner = LocalLifecycleOwner.current
        val mainVM = koinInject<MainViewModel>()
        val appAnalytics = koinInject<AppAnalytics>()
        LaunchedEffect(Unit) {
            localLifecycleOwner.lifecycleScope.launch {
                navController.currentBackStackEntryFlow.collect {
//                    navController.previousBackStackEntry?.let { prev ->
//                        screenLogger.pageEnd(prev.destination.route ?: "")
//                    }
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val listOfValues =
                        if (it.arguments != null)
                            it.destination.arguments
                                .map { a -> "${a.key}=${a.value.type[it.arguments!!, a.key]}" }
                        else
                            emptyList()
                    val argumentsValues = listOfValues.joinToString(", ")
                    Log.d("", "main-navigation=${it.destination.route} | $argumentsValues")
                    appAnalytics.trackScreen(
                        it.destination.route?.replace(
                            BuildKonfig.APPLICATION_ID,
                            ""
                        )?.trim('.') ?: ""
                    )
                }
            }
        }

        val showAnalyticsDialog = remember { mutableStateOf(false) }
        AppAnalyticsDialogWrapper(showAnalyticsDialog)
        LaunchedEffect(Unit) {
            mainVM.everAskedForTracking.collect {
                if (!it && !showAnalyticsDialog.value)
                    showAnalyticsDialog.value = true
            }
        }

        val analyticsPreferenceAccessor = koinInject<AnalyticsPreferenceAccessor>()
        val appTracerConfigurator = koinInject<AppTracerConfigurator>()
        runBlocking {
            val crashReports = analyticsPreferenceAccessor.crashReportsFlow.first()
            val analyticReports = analyticsPreferenceAccessor.sendAnalyticsFlow.first()
            appTracerConfigurator.init(crashReports, analyticReports)
        }

        val showAppRateDialog = remember { mutableStateOf(false) }
        AppRateDialogWrapper(showAppRateDialog)
        LaunchedEffect(Unit) {
            mainVM.shouldShowAppRateDialog.collect {
                if (it && !showAppRateDialog.value)
                    showAppRateDialog.value = true
            }
        }

        CompositionLocalProvider(
            LocalSubscriptionHelper provides localSubscriptionHelper,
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

@Composable
fun AppAnalyticsDialogWrapper(state: MutableState<Boolean>) {
    if (state.value) {
        val analyticsPreferenceAccessor = koinInject<AnalyticsPreferenceAccessor>()
        val appTracerConfigurator = koinInject<AppTracerConfigurator>()

        AppAnalyticsDialog(
            onAgree = {
                state.value = false
                CoroutineScope(Dispatchers.IO).launch {
                    analyticsPreferenceAccessor.setEverAskedForTracking(true)
                    analyticsPreferenceAccessor.setSendAnalytics(true)
                    analyticsPreferenceAccessor.setCrashReports(true)
                }
            },
            onDisagree = {
                state.value = false
                CoroutineScope(Dispatchers.IO).launch {
                    analyticsPreferenceAccessor.setEverAskedForTracking(true)
                    analyticsPreferenceAccessor.setSendAnalytics(false)
                    analyticsPreferenceAccessor.setCrashReports(false)
                    appTracerConfigurator.stop()
                }
            }
        )
    }
}

@Composable
fun AppRateDialogWrapper(state: MutableState<Boolean>) {
    if (state.value) {
        val appReviewLauncher = koinInject<AppReviewLauncher>()
        val appRateStorage = koinInject<AppRateStorage>()

        AppRateDialog(
            onDismiss = { state.value = false },
            onLaunchReview = {
                state.value = false
                appReviewLauncher.launchReview()
            },
            onDeclineReview = {
                state.value = false
                CoroutineScope(Dispatchers.IO).launch {
                    appRateStorage.setAgreeShowDialog(false)
                }
            },
            onReviewLater = {
                state.value = false
                CoroutineScope(Dispatchers.IO).launch {
                    appRateStorage.setRemindInterval()
                }
            }
        )
    }
}
