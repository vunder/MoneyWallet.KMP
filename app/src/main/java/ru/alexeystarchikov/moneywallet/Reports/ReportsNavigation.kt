package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportsScreen
import ru.alexeystarchikov.moneywallet.Reports.models.EmptyReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.presentation.NewReportDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportCreationMenu
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportSettingsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportTransactionsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportViewScreen
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidget
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.reportsNavigation(navController: NavController) {
    composable(route = ReportsScreen.ReportsListScreen.route) { backStackEntry ->
        val viewModel = hiltViewModel<ReportsViewModel>(backStackEntry)
        val localContext = LocalContext.current

        val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
        LaunchedEffect(Unit) {
            viewModel.initialize(localContext)
            if (windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED
                || windowSizeClass.windowHeightSizeClass == WindowHeightSizeClass.EXPANDED
            ) {
                // Tablet mode, selecting report
                viewModel.selectReport(viewModel.reports.value.first { it.configName.isNullOrEmpty() })
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        Text(
                            text = stringResource(id = R.string.title_activity_reports),
                            maxLines = 1
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                        }
                    }
                )
            }
        ) { contentPadding ->
            val reports by viewModel.reports.collectAsState()
            ru.alexeystarchikov.moneywallet.Reports.presentation.ReportsScreen(
                modifier = Modifier.padding(contentPadding),
                reports = reports,
                onDeleteReport = { reportPresenter ->
                    viewModel.deleteCustomReport(
                        reportPresenter,
                        localContext
                    )
                },
                onSelectReport = { reportPresenter ->
                    viewModel.selectReport(reportPresenter)
                    navController.navigate(Screen.ReportScreen.route)
                }
            )
        }
    }

    composable(
        route = ReportsScreen.ReportScreen.route,
        deepLinks = listOf(navDeepLink {
            uriPattern = "mwapp://report-details/{widgetId}"
        }),
        arguments = listOf(navArgument("widgetId") {
            type = NavType.IntType
            defaultValue = AppWidgetManager.INVALID_APPWIDGET_ID
        })
    ) { backStackEntry ->
        val entry = remember(backStackEntry) {
            try {
                navController.getBackStackEntry(ReportsScreen.ReportsListScreen.route)
            } catch (e: Throwable) {
                null
            }
        }
        val viewModel = hiltViewModel<ReportsViewModel>(entry ?: backStackEntry)
        val localContext = LocalContext.current

        // Selecting report from widget
        val widgetId =
            backStackEntry.arguments?.getInt("widgetId") ?: AppWidgetManager.INVALID_APPWIDGET_ID
        var defaultModel by remember { mutableIntStateOf(-1) }
        LaunchedEffect(widgetId) {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                if (entry == null)
                    viewModel.initialize(localContext)
                val glanceId = GlanceAppWidgetManager(localContext).getGlanceIdBy(widgetId)

                var className: String?
                var config: String?
                val reports = viewModel.reports.first()
                ReportWidget().getAppWidgetState<Preferences>(localContext, glanceId).let {
                    className = it[ReportWidget.CLASS_KEY]
                    config = it[ReportWidget.CONFIG_KEY]
                    defaultModel = it[ReportWidget.VIEW_TYPE_KEY] ?: -1
                }
                reports
                    .firstOrNull { p -> p.reportType.name == className && p.configName == config }
                    ?.let { p -> viewModel.selectReport(p) }
            }
        }

//        val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
//        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID
//            && (windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED || windowSizeClass.windowHeightSizeClass == WindowHeightSizeClass.EXPANDED)
//        ) {
//            // Tablet mode, selecting report
//            LaunchedEffect(Unit) {
//                viewModel.selectReport(viewModel.reports.value.first { it.configName.isNullOrEmpty() })
//            }
//        }

        val selectedReport by viewModel.selectedReport.collectAsState()
        if (selectedReport == EmptyReportPresenter)
            return@composable
        val reportViewModel = reportsViewModelFactory(
            selectedReport.reportType,
            localContext as ComposableActivityBase
        ).apply {
            if (!backStackEntry.savedStateHandle.contains("foo")) {
                backStackEntry.savedStateHandle["foo"] = true
                Log.d(
                    "reports",
                    "Screen.ReportScreen.route getting vm ${this.hashCode()}}"
                )
                setPresenter(
                    presenter = selectedReport,
                    context = localContext,
                    reCreate = true,
                    resetSelected = true
                )
            }
        }

        Log.d("reports", "Screen.ReportScreen.route over ${viewModel.hashCode()}")
        reportViewModel.refreshIfChanged()

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        val title = reportViewModel.reportTitle().collectAsState()
                        Text(text = title.value, maxLines = 1)
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                        }
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(ReportsScreen.ReportSettingsScreen.route) }) {
                            Icon(Icons.Default.Settings, null)
                        }
                    }
                )
            },
        ) { innerPaddings ->
            ReportViewScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPaddings),
                viewModel = reportViewModel,
                defaultModel = defaultModel,
                onReportTransactionsClick = {
                    navController.navigate(Screen.ReportTransactionsScreen.route)
                }
            )
        }
    }

    composable(route = ReportsScreen.ReportSettingsScreen.route) { backStackEntry ->
        val entry = remember(backStackEntry) {
            try {
                navController.getBackStackEntry(ReportsScreen.ReportsListScreen.route)
            } catch (e: Throwable) {
                navController.getBackStackEntry(ReportsScreen.ReportScreen.route)
            }
        }
        val viewModel = hiltViewModel<ReportsViewModel>(entry)
        val selectedReport by viewModel.selectedReport.collectAsState()
        if (selectedReport == EmptyReportPresenter)
            return@composable
        val localContext = LocalContext.current
        val reportViewModel =
            reportsViewModelFactory(
                selectedReport.reportType,
                localContext as ComposableActivityBase
            ).apply {
                setPresenter(selectedReport, localContext)
            }

        var newReportDialogOpened by remember { mutableStateOf(false) }

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        val title = reportViewModel.reportTitle().collectAsState()
                        Text(text = title.value, maxLines = 1)
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                        }
                    },
                    actions = {
                        Log.d("report", "Render ReportCreationMenu for tablet")
                        val configurationChangeCounter by reportViewModel.configurationChangeCounter.collectAsState()

                        ReportCreationMenu(
                            enabled = configurationChangeCounter > 0,
                            onNewReportClick = { newReportDialogOpened = true },
                            onSaveReportClick = {
                                reportViewModel.saveCurrentConfiguration(localContext)
                            }
                        )
                    }
                )
            }
        ) { innerPaddings ->
            if (newReportDialogOpened) {
                val newViewModel = reportsViewModelFactory(
                    selectedReport.reportType,
                    localContext
                )

                NewReportDialog(
                    presenter = selectedReport,
                    onDismissRequest = { newReportDialogOpened = false },
                    onConfirm = {
                        newReportDialogOpened = false
                        newViewModel.setPresenter(
                            presenter = selectedReport,
                            context = localContext,
                            reCreate = false,
                            resetSelected = false
                        )

                        newViewModel.saveNewReport(localContext, it)
                        viewModel.addCustomReport(it, localContext)
                    }
                )
            }

            ReportSettingsScreen(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxSize(),
                viewModel = reportViewModel
            )
        }
    }

    composable(route = ReportsScreen.ReportTransactionsScreen.route) { backStackEntry ->
        val entry = remember(backStackEntry) {
            try {
                navController.getBackStackEntry(ReportsScreen.ReportsListScreen.route)
            } catch (e: Throwable) {
                navController.getBackStackEntry(ReportsScreen.ReportScreen.route)
            }
        }
        val viewModel = hiltViewModel<ReportsViewModel>(entry)
        val selectedReport by viewModel.selectedReport.collectAsState()
        if (selectedReport == EmptyReportPresenter)
            return@composable
        val localContext = LocalContext.current
        val reportViewModel =
            reportsViewModelFactory(
                selectedReport.reportType,
                localContext as ComposableActivityBase
            ).apply {
                setPresenter(selectedReport, localContext)
            }

        backStackEntry.PassViaState<Boolean>("changed") {
            if (it)
                reportViewModel.dataChanged()
        }
        val transactions = reportViewModel.getTransactionsList.collectAsLazyPagingItems()

        Log.d("report", "Screen.ReportTransactionsScreen.route")

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        val title = reportViewModel.reportTitle().collectAsState()
                        Text(
                            text = stringResource(
                                id = R.string.report_transactions,
                                title.value
                            ),
                            maxLines = 1
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                        }
                    }
                )
            }
        ) { innerPaddings ->
            ReportTransactionsScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPaddings),
                transactions = transactions,
                onClick = { navController.navigate(TransactionEditScreen.EditorScreen.edit(it)) }
            )
        }
    }
}

@Composable
private fun <T> NavBackStackEntry.PassViaState(name: String, setter: (T) -> Unit) {
    var seed by remember { mutableIntStateOf(0) }
    LaunchedEffect(seed) {
        savedStateHandle.getStateFlow<T?>(name, null)
            .filterNotNull()
            .collect {
                setter(it)
                savedStateHandle.remove<T?>(name)
                ++seed
            }
    }
}
