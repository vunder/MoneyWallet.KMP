package ru.alexeystarchikov.moneywallet

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_db_update_message
import moneywallet.composeapp.generated.resources.notifications_db_update_title
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.window.core.layout.WindowSizeClass
import ru.alexeystarchikov.moneywallet.domain.ListDetailExperimentAccessor
import moneywallet.composeapp.generated.resources.list_detail_feedback_title
import moneywallet.composeapp.generated.resources.list_detail_feedback_text
import moneywallet.composeapp.generated.resources.list_detail_feedback_like
import moneywallet.composeapp.generated.resources.list_detail_feedback_dislike
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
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
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialog
import ru.alexeystarchikov.moneywallet.main_screen.application.StartupDialogs
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.presentation.AppRateDialog
import ru.alexeystarchikov.moneywallet.navigation.rememberAppBackStack
import ru.alexeystarchikov.moneywallet.navigation.screenInfo
import ru.alexeystarchikov.moneywallet.navigation.topEntries
import ru.alexeystarchikov.moneywallet.presentation.LocalApplyDateOnSelection
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.TransactionsWatcherService

lateinit var localSubscriptionHelper: SubscriptionHelper

/** @param startupDialogs shared with the platform, which may show its own startup dialogs over the app */
@Composable
fun App(startupDialogs: StartupDialogs = koinViewModel()) {
    val startupDialogsState by startupDialogs.state.collectAsState()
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

        val backStack = rememberAppBackStack()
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

        val database = koinInject<IMoneyWalletDatabase>()
        LaunchedEffect(Unit) { startupDialogs.checkDatabaseUpdate(database) }
        LaunchedEffect(databaseUpdateVersion.value) {
            startupDialogs.setOpen(
                StartupDialog.DatabaseUpdate,
                databaseUpdateVersion.value.isNotBlank()
            )
        }
        LaunchedEffect(syncConflictOptions.value) {
            startupDialogs.setOpen(StartupDialog.SyncConflict, syncConflictOptions.value != null)
        }

        if (databaseUpdateVersion.value.isNotBlank() &&
            startupDialogsState.isVisible(StartupDialog.DatabaseUpdate)
        ) {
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
            visible = startupDialogsState.isVisible(StartupDialog.SyncConflict),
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

        val appAnalytics = koinInject<AppAnalytics>()
        val listDetailExperiment = koinInject<ListDetailExperimentAccessor>()
        val listDetailEnabled by listDetailExperiment.enabledFlow.collectAsState(initial = false)
        LaunchedEffect(backStack) {
            topEntries(backStack).collect {
                snackbarHostState.currentSnackbarData?.dismiss()
                val screen = screenInfo(it)
                val argumentsValues = screen.arguments
                    .map { a -> "${a.key}=${a.value}" }
                    .joinToString(", ")
                Log.d("", "main-navigation=${screen.route} | $argumentsValues")
                appAnalytics.trackScreen(
                    name = screen.route.replace(BuildKonfig.APPLICATION_ID, "").trim('.'),
                    properties = screen.arguments +
                        (LIST_DETAIL_EXPERIMENT to if (listDetailEnabled) "on" else "off")
                )
            }
        }

        val isWideWindow = currentWindowAdaptiveInfoV2().windowSizeClass
            .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
        val currentIsWideWindow by rememberUpdatedState(isWideWindow)
        var showListDetailFeedback by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            startupDialogs.check(StartupDialog.ListDetailFeedback, flow {
                showListDetailFeedback = listDetailExperiment.registerSessionAndCheckFeedback()
                emit(showListDetailFeedback && currentIsWideWindow)
            })
        }
        LaunchedEffect(showListDetailFeedback, isWideWindow) {
            startupDialogs.setOpen(
                StartupDialog.ListDetailFeedback,
                showListDetailFeedback && isWideWindow
            )
        }
        if (startupDialogsState.isVisible(StartupDialog.ListDetailFeedback)) {
            ListDetailFeedbackDialog { vote ->
                showListDetailFeedback = false
                vote?.let {
                    // shortcut: AppAnalytics has no custom events, so the vote is a screen view; add trackEvent if more events appear
                    appAnalytics.trackEvent(
                        LIST_DETAIL_FEEDBACK,
                        mapOf(LIST_DETAIL_EXPERIMENT to it)
                    )
                    CoroutineScope(Dispatchers.IO).launch { listDetailExperiment.setFeedbackAsked() }
                }
            }
        }

        AppRateDialogWrapper(startupDialogs)

        val applyDateOnSelectionFlow =
            koinInject<ApplicationPreferenceAccessor>().applyDateOnSelectionFlow
        val applyDateOnSelection by applyDateOnSelectionFlow
            .collectAsState(initial = currentPlatform.isDesktop)
        CompositionLocalProvider(
            LocalSubscriptionHelper provides localSubscriptionHelper,
            LocalSnackbarHostState provides snackbarHostState,
            LocalApplyDateOnSelection provides applyDateOnSelection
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
                backStack = backStack,
                usePinProtection = passwordProtection,
                startupDialogs = startupDialogs,
                onGoBack = { appGoBack = true },
                tabChangeCallBack = {}
            )
        }
    }
}

private const val LIST_DETAIL_EXPERIMENT = "exp_list_detail"
private const val LIST_DETAIL_FEEDBACK = "feedback.list_detail"

/** Asks once whether the two-pane layout works; [onResult] gets "up", "down" or null if dismissed. */
@Composable
private fun ListDetailFeedbackDialog(onResult: (String?) -> Unit) {
    AlertDialog(
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        onDismissRequest = { onResult(null) },
        title = { Text(stringResource(Res.string.list_detail_feedback_title)) },
        text = { Text(stringResource(Res.string.list_detail_feedback_text)) },
        confirmButton = {
            TextButton(onClick = { onResult("up") }) {
                Text(stringResource(Res.string.list_detail_feedback_like))
            }
        },
        dismissButton = {
            TextButton(onClick = { onResult("down") }) {
                Text(stringResource(Res.string.list_detail_feedback_dislike))
            }
        }
    )
}

@Composable
fun AppRateDialogWrapper(startupDialogs: StartupDialogs) {
    val appRate = koinInject<AppRate>()
    LaunchedEffect(Unit) {
        startupDialogs.check(StartupDialog.AppRate, appRate.shouldShowRateDialogFlow)
    }
    val state by startupDialogs.state.collectAsState()
    if (!state.isVisible(StartupDialog.AppRate))
        return

    val onClose = { startupDialogs.setOpen(StartupDialog.AppRate, false) }
    val appReviewLauncher = koinInject<AppReviewLauncher>()
    val appRateStorage = koinInject<AppRateStorage>()

    AppRateDialog(
        onDismiss = onClose,
        onLaunchReview = {
            onClose()
            appReviewLauncher.launchReview()
        },
        onDeclineReview = {
            onClose()
            CoroutineScope(Dispatchers.IO).launch {
                appRateStorage.setAgreeShowDialog(false)
            }
        },
        onReviewLater = {
            onClose()
            CoroutineScope(Dispatchers.IO).launch {
                appRateStorage.setRemindInterval()
            }
        }
    )
}
