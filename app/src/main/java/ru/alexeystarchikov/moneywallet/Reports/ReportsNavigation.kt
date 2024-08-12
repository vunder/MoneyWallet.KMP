package ru.alexeystarchikov.moneywallet.Reports

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.filterNotNull
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportRoutes
import ru.alexeystarchikov.moneywallet.Reports.domain.toReportType
import ru.alexeystarchikov.moneywallet.Reports.presentation.NewReportDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportCreationMenu
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportSettingsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportTransactionsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportViewPhoneScreen
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import kotlin.reflect.typeOf

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.reportsNavigation(navController: NavController) {
    composable<ReportRoutes.ReportsListScreen> { backStackEntry ->
        val viewModel = hiltViewModel<ReportsViewModel>(backStackEntry)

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
                onDeleteReport = { viewModel.deleteCustomReport(it) },
                onSelectReport = { reportPresenter ->
                    navController.navigate(
                        ReportRoutes.ReportScreen(
                            reportPresenter.reportType.toReportType(),
                            reportPresenter.configName
                        )
                    )
                }
            )
        }
    }

    composable<ReportRoutes.ReportScreen>(
        typeMap = mapOf(typeOf<ReportClassType>() to NavType.EnumType(ReportClassType::class.java)),
        deepLinks = listOf(navDeepLink {
            uriPattern = "mwapp://report-details/{reportType}?configName={configName}"
        })
    ) { backStackEntry ->
        // Selecting report from widget
        val args = backStackEntry.toRoute<ReportRoutes.ReportScreen>()
        val reportDetailsViewModel = hiltViewModel<ReportDetailsViewModel>(backStackEntry).apply {
            setReport(args.reportType, args.configName)
        }

//        val windowInfo = currentWindowAdaptiveInfo()
//        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID
//            && (windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED || windowSizeClass.windowHeightSizeClass == WindowHeightSizeClass.EXPANDED)
//        ) {
//            // Tablet mode, selecting report
//            LaunchedEffect(Unit) {
//                viewModel.selectReport(viewModel.reports.value.first { it.configName.isNullOrEmpty() })
//            }
//        }

        val reportViewModel = reportsViewModelFactory(
            args.reportType.toClass(),
            backStackEntry
        ).apply {
            if (!backStackEntry.savedStateHandle.contains("foo")) {
                backStackEntry.savedStateHandle["foo"] = true
                Log.d(
                    "reports",
                    "Screen.ReportScreen.route getting vm ${this.hashCode()}}"
                )
                load(args.reportType, args.configName)
            }
        }

        reportViewModel.refreshIfChanged()

//        if (windowInfo.windowPosture.isTabletop || (windowInfo.windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED ))
//            ReportViewTabletScreen(
//                reportViewModel = reportViewModel,
//                defaultMode = defaultMode,
//                onReportTransactions = { navController.navigate(Screen.ReportTransactionsScreen.route) },
//                onGoBack = { navController.navigateUp() }
//            )
//        else
        ReportViewPhoneScreen(
            reportViewModel = reportViewModel,
            onReportSettings = {
                navController.navigate(
                    ReportRoutes.ReportSettingsScreen(
                        reportViewModel.reportType,
                        reportViewModel.configName
                    )
                )
            },
            onReportTransactions = {
                navController.navigate(
                    ReportRoutes.ReportTransactionsScreen(
                        reportViewModel.reportType,
                        reportViewModel.configName
                    )
                )
            },
            onGoBack = { navController.navigateUp() }
        )
    }

    composable<ReportRoutes.ReportSettingsScreen>(
        typeMap = mapOf(typeOf<ReportClassType>() to NavType.EnumType(ReportClassType::class.java))
    ) { backStackEntry ->
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry<ReportRoutes.ReportScreen>()
        }
        val args = backStackEntry.toRoute<ReportRoutes.ReportSettingsScreen>()
        val reportViewModel =
            reportsViewModelFactory(
                args.reportType.toClass(),
                entry
            ).apply {
                load(args.reportType, args.configName)
            }

        var newReportDialogOpened by remember { mutableStateOf(false) }

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        val title = reportViewModel.reportTitle.collectAsState("")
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
                            onSaveReportClick = { reportViewModel.saveCurrentConfiguration() }
                        )
                    }
                )
            }
        ) { innerPaddings ->
            if (newReportDialogOpened) {
                val rootEntry = remember(backStackEntry) {
                    try {
                        navController.getBackStackEntry<ReportRoutes.ReportsListScreen>()
                    } catch (e: Throwable) {
                        null
                    }
                }
                val viewModel = hiltViewModel<ReportsViewModel>(rootEntry ?: backStackEntry)
                val newViewModel = reportsViewModelFactory(
                    reportViewModel.reportType.toClass(),
                    entry
                )

                NewReportDialog(
                    reportType = reportViewModel.reportType.toClass(),
                    sourceName = "",
                    sourceDescription = "",
                    onDismissRequest = { newReportDialogOpened = false },
                    onConfirm = {
                        newReportDialogOpened = false
                        viewModel.addCustomReport(it)
                        newViewModel.saveNewReport(it)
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

    composable<ReportRoutes.ReportTransactionsScreen>(
        typeMap = mapOf(typeOf<ReportClassType>() to NavType.EnumType(ReportClassType::class.java))
    ) { backStackEntry ->
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry<ReportRoutes.ReportScreen>()
        }
        val args = backStackEntry.toRoute<ReportRoutes.ReportTransactionsScreen>()
        val reportViewModel =
            reportsViewModelFactory(
                args.reportType.toClass(),
                entry
            ).apply {
                load(args.reportType, args.configName)
            }

        backStackEntry.PassViaState<Boolean>("changed") {
            if (it)
                reportViewModel.dataChanged()
        }

        Log.d("report", "Screen.ReportTransactionsScreen.route")

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        val title = reportViewModel.reportTitle.collectAsState("")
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
            val transactions = reportViewModel.getTransactionsList.collectAsLazyPagingItems()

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
