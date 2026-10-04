package ru.alexeystarchikov.moneywallet

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_db_update_message
import moneywallet.composeapp.generated.resources.notifications_db_update_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.application.ApplicationAppearanceViewModel
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.NotificationSyncConflictResolution
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.MainNavigation
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppRateDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.TransactionsWatcherService

lateinit var localSubscriptionHelper: SubscriptionHelper

@Composable
fun App() {
    val appAppearanceVM = koinInject<ApplicationAppearanceViewModel>()
    val isDarkTheme by appAppearanceVM.isDark.collectAsState(null)

    CoroutineScope(Dispatchers.IO).launch {
        val koin = KoinPlatform.getKoin()
        val databasePreferenceAccessor = koin.get<DatabasePreferenceAccessor>()
        if (databasePreferenceAccessor.autoRunDatabaseCheckFlow.first())
            koin.get<BackgroundWorkerHelper>().runDatabaseMaintenancePeriodically()
    }
//    ScheduledTransactionsWorker.runPeriodically(this)

    AppTheme(useDarkTheme = isDarkTheme) {
        koinInject<PermissionsController>().requestNotificationsPermissions()

        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        val eventReceiver = remember { EventsReceiver() }
        val syncConflictOptions =
            remember { mutableStateOf<NotificationSyncConflictResolution?>(null) }
        val toastManager = remember { ToastManager() }
        val databaseUpdateVersion = remember { mutableStateOf("") }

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
            eventReceiver.subscribe<DatabaseMigrationStart> {
                databaseUpdateVersion.value = it.version
            }
            eventReceiver.subscribe<DatabaseMigrationFinish> { databaseUpdateVersion.value = "" }
        }

        if (databaseUpdateVersion.value.isNotBlank()) {
            AlertDialog(
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                ),
                title = { Text(stringResource(Res.string.notifications_db_update_title)) },
                text = {
                    Text(
                        stringResource(
                            Res.string.notifications_db_update_message,
                            databaseUpdateVersion.value
                        )
                    )
                },
                confirmButton = {},
                onDismissRequest = { databaseUpdateVersion.value = "" }
            )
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
                koin.get<DashboardTotalsStorage>(),
                currentPlatform,
                koin.get<WidgetHelper>(),
                koin.get<SynchronizationStatusProvider>(),
                koin.get<CrashLogger>()
            )
        }

        val mainVM = koinInject<MainViewModel>()
        val appAnalytics = koinInject<AppAnalytics>()
        LaunchedEffect(Unit) {
            navController.currentBackStackEntryFlow.collect {
//                    navController.previousBackStackEntry?.let { prev ->
//                        screenLogger.pageEnd(prev.destination.route ?: "")
//                    }
                snackbarHostState.currentSnackbarData?.dismiss()
                val listOfValues =
                    if (it.arguments != null)
                        it.destination.arguments
                            .map { a -> a.key to "${a.value.type[it.arguments!!, a.key]}" }
                            .toMap()
                    else
                        emptyMap()
                val argumentsValues = listOfValues
                    .map { a -> "${a.key}=${a.value}" }
                    .joinToString(", ")
                Log.d("", "main-navigation=${it.destination.route} | $argumentsValues")
                appAnalytics.trackScreen(
                    name = it.destination.route?.replace(
                        BuildKonfig.APPLICATION_ID,
                        ""
                    )?.trim('.') ?: "",
                    properties = listOfValues
                )
            }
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
            val securityPreferenceAccessor = koinInject<SecurityPreferenceAccessor>()
            val passwordProtection = runBlocking {
                securityPreferenceAccessor.passwordProtectionFlow.first()
            }
            var appGoBack by remember { mutableStateOf(false) }
            if (appGoBack) {
                appGoBack = false
                val appServices = koinInject<AppServices>()
                appServices.onBackPressed()
            }

            MainNavigation(
                navController = navController,
                usePinProtection = passwordProtection,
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
