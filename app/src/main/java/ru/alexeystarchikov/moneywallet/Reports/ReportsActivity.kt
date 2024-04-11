package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.paging.compose.collectAsLazyPagingItems
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.EmptyReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.presentation.NewReportDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportCreationMenu
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportSettingsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportSimpleSelector
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportTransactionsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportViewScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportsScreen
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidget
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class ReportsActivity : ComposableActivityBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    private val _viewModel: ReportsViewModel by viewModels()

    class TransactionEditActivityContract : ActivityResultContract<UUID, Boolean>() {
        override fun createIntent(context: Context, input: UUID): Intent =
            TransactionActivity.newIntent(context, input)

        override fun parseResult(resultCode: Int, intent: Intent?): Boolean =
            intent?.getBooleanExtra("Changed", false) == true
    }

    private val editTransactionObserver =
        registerForActivityResult(TransactionEditActivityContract()) {
            if (it) {
                val selectedReport = _viewModel.selectedReport.value
                ViewModelProvider(
                    this@ReportsActivity,
                    viewModelFactory
                )[selectedReport.reportType].apply {
                    dataChanged()
                }
            }
        }

    override fun onSettingContent(savedInstanceState: Bundle?) {
        super.onSettingContent(savedInstanceState)

        if (savedInstanceState == null)
            _viewModel.initialize(this)

        val widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val manager = GlanceAppWidgetManager(applicationContext)
            val glanceId = manager.getGlanceIdBy(widgetId)
            CoroutineScope(Dispatchers.IO).launch {
                var className: String? = null
                var config: String? = null
                val reports = _viewModel.reports.first()
                ReportWidget().getAppWidgetState<Preferences>(this@ReportsActivity, glanceId)?.let {
                    className = it[ReportWidget.CLASS_KEY]
                    config = it[ReportWidget.CONFIG_KEY]
                }
                reports
                    .firstOrNull { p -> p.reportType.name == className && p.configName == config }
                    ?.let { p -> _viewModel.selectReport(p) }
            }
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    @Composable
    override fun ScreenContent() {
        val widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val windowSizeClass = calculateWindowSizeClass(this)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID
            && (windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded || windowSizeClass.heightSizeClass == WindowHeightSizeClass.Expanded)
        ) {
            // Tablet mode, selecting report
            LaunchedEffect(true) {
                _viewModel.selectReport(_viewModel.reports.value.first { it.configName.isNullOrEmpty() })
            }
        }

        val launchedFromWidget = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID

        ScreenContent(windowSizeClass, launchedFromWidget)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ScreenContent(windowSizeClass: WindowSizeClass, launchedFromWidget: Boolean) {
        val navController = rememberNavController()
        var newReportDialogOpened by remember { mutableStateOf(false) }
        val selectedReport by _viewModel.selectedReport.collectAsState()

        val lifeCycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(lifeCycleOwner.lifecycle) {
            navController.currentBackStackEntryFlow.collect { entry ->
                val entryName = entry.destination.route ?: entry.id
                screenLogger.pageStart(entryName, entryName)
            }
        }

        if (windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded || windowSizeClass.heightSizeClass == WindowHeightSizeClass.Expanded) {
            // Tablet, landscape
            val viewModel = remember(selectedReport.reportType.name, selectedReport.configName) {
                Log.d(
                    "reports",
                    "Tablet mode, getting vm ${selectedReport.reportType}"
                )
                ViewModelProvider(
                    this@ReportsActivity,
                    viewModelFactory
                )[selectedReport.reportType].apply {
                    setPresenter(
                        presenter = selectedReport,
                        context = this@ReportsActivity,
                        reCreate = true,
                        resetSelected = true
                    )
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        colors = topAppBarColorsDefault(),
                        title = {
                            val reports by _viewModel.reports.collectAsState()
                            val sortedReports = remember(reports) {
                                reports
                                    .sortedBy { it.configName.isNullOrBlank() }
                                    .toPersistentList()
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = stringResource(id = R.string.title_activity_reports))
                                val entry by navController.currentBackStackEntryFlow.collectAsState(
                                    initial = null
                                )
                                if (entry?.destination?.route?.startsWith(Screen.ReportTransactionsScreen.route) != true)
                                    ReportSimpleSelector(
                                        modifier = Modifier
                                            .padding(start = 16.dp),
                                        selectedReport = selectedReport,
                                        reports = sortedReports
                                    ) { _viewModel.selectReport(it) }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = {
                                if (!navController.popBackStack())
                                    onBackPressedDispatcher.onBackPressed()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            }
                        },
                        actions = {
                            Log.d("report", "Render ReportCreationMenu for tablet")
                            val localContext = LocalContext.current
                            val configurationChangeCounter by viewModel.configurationChangeCounter.collectAsState()

                            ReportCreationMenu(
                                enabled = configurationChangeCounter > 0,
                                onNewReportClick = { newReportDialogOpened = true },
                                onSaveReportClick = {
                                    viewModel.saveCurrentConfiguration(localContext)
                                }
                            )
                        }
                    )
                }
            ) { innerPaddings ->
                ReportsTabletNavigation(
                    navController = navController,
                    startDestination = Screen.ReportsListScreen.route,
                    windowSizeClass = windowSizeClass,
                    modifier = Modifier.padding(innerPaddings),
                )
            }
        } else {
            // Using phone's layout
            val currentBackStackEntry by navController.currentBackStackEntryAsState()
            val isReportList = remember(currentBackStackEntry) {
                currentBackStackEntry?.destination?.route == Screen.ReportsListScreen.route
            }
            val isReport = remember(currentBackStackEntry) {
                currentBackStackEntry?.destination?.route == Screen.ReportScreen.route
            }
            val isReportSettings = remember(currentBackStackEntry) {
                currentBackStackEntry?.destination?.route == Screen.ReportSettingsScreen.route
            }
            val isReportTransactions = remember(currentBackStackEntry) {
                currentBackStackEntry?.destination?.route == Screen.ReportTransactionsScreen.route
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        colors = topAppBarColorsDefault(),
                        title = {
                            Text(
                                if (isReportList)
                                    stringResource(id = R.string.title_activity_reports)
                                else if (isReportTransactions)
                                    stringResource(
                                        id = R.string.report_transactions,
                                        selectedReport.name
                                    )
                                else
                                    selectedReport.name,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = {
                                if (!navController.popBackStack())
                                    onBackPressedDispatcher.onBackPressed()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            }
                        },
                        actions = {
                            if (isReport)
                                IconButton(onClick = { navController.navigate(Screen.ReportSettingsScreen.route) }) {
                                    Icon(Icons.Default.Settings, contentDescription = null)
                                }
                            else if (isReportSettings) {
                                Log.d("report", "Render ReportCreationMenu for phone")
                                val viewModel = ViewModelProvider(
                                    this@ReportsActivity,
                                    viewModelFactory
                                )[selectedReport.reportType].apply {
                                    setPresenter(
                                        presenter = selectedReport,
                                        context = this@ReportsActivity,
                                        reCreate = false,
                                        resetSelected = false
                                    )
                                }
                                val localContext = LocalContext.current
                                val configurationChangeCounter by viewModel.configurationChangeCounter.collectAsState()

                                ReportCreationMenu(
                                    enabled = configurationChangeCounter > 0,
                                    onNewReportClick = { newReportDialogOpened = true },
                                    onSaveReportClick = {
                                        viewModel.saveCurrentConfiguration(localContext)
                                    }
                                )
                            }
                        }
                    )
                }
            ) { innerPadding ->
                ReportsPhoneNavigation(
                    modifier = Modifier.padding(innerPadding),
                    navController = navController,
                    startDestination = if (launchedFromWidget) Screen.ReportScreen.route else Screen.ReportsListScreen.route
                )
            }
        }

        if (newReportDialogOpened) {
            val localContext = LocalContext.current

            NewReportDialog(
                presenter = selectedReport,
                onDismissRequest = { newReportDialogOpened = false },
                onConfirm = {
                    newReportDialogOpened = false
                    val viewModel = ViewModelProvider(
                        this@ReportsActivity,
                        viewModelFactory
                    )[selectedReport.reportType]
                    viewModel.setPresenter(
                        presenter = selectedReport,
                        context = this@ReportsActivity,
                        reCreate = false,
                        resetSelected = false
                    )

                    viewModel.saveNewReport(localContext, it)
                    _viewModel.addCustomReport(it, localContext)
                }
            )
        }
    }

    @Composable
    fun ReportsTabletNavigation(
        navController: NavHostController,
        startDestination: String,
        windowSizeClass: WindowSizeClass,
        modifier: Modifier = Modifier,
    ) {
        NavHost(
            modifier = modifier,
            navController = navController,
            startDestination = startDestination
        ) {
            composable(route = Screen.ReportsListScreen.route) {
                val selectedReport by _viewModel.selectedReport.collectAsStateWithLifecycle()
                if (selectedReport == EmptyReportPresenter)
                    return@composable

                val viewModel =
                    remember(selectedReport.reportType.name, selectedReport.configName) {
                        ViewModelProvider(
                            this@ReportsActivity,
                            viewModelFactory
                        )[selectedReport.reportType].apply {
                            setPresenter(selectedReport, this@ReportsActivity)
                        }
                    }

                val configurationChangeCounter by viewModel.configurationChangeCounter.collectAsState()
                val configurationChanged =
                    remember(configurationChangeCounter) { viewModel.needToRefreshReport }
                if (configurationChanged)
                    viewModel.refreshIfChanged()
                val reportCalculationProgress by viewModel.progress()
                    .collectAsStateWithLifecycle()

                if (windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded) {
                    // Landscape mode
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(.7f)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (reportCalculationProgress != null) {
                                    LinearProgressIndicator(
                                        progress = { (reportCalculationProgress ?: 0) / 100f },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                ReportViewScreen(navController, viewModel)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(.3f)
                        ) {
                            ReportSettingsScreen(viewModel, database)
                        }
                    }
                } else {
                    // Portrait mode
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(.4f)
                                .padding(bottom = 16.dp)
                        ) {
                            ReportSettingsScreen(viewModel, database)
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .weight(1f)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (reportCalculationProgress != null) {
                                    LinearProgressIndicator(
                                        progress = { (reportCalculationProgress ?: 0) / 100f },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                ReportViewScreen(navController, viewModel)
                            }
                        }
                    }
                }
            }

            composable(route = Screen.ReportTransactionsScreen.route) {
                val selectedReport by _viewModel.selectedReport.collectAsStateWithLifecycle()
                if (selectedReport == EmptyReportPresenter)
                    return@composable

                val viewModel =
                    remember(selectedReport.reportType.name, selectedReport.configName) {
                        ViewModelProvider(
                            this@ReportsActivity,
                            viewModelFactory
                        )[selectedReport.reportType].apply {
                            setPresenter(selectedReport, this@ReportsActivity)
                        }
                    }

                val transactions = viewModel.getTransactionsList.collectAsLazyPagingItems()

                Log.d("report", "Screen.ReportTransactionsScreen.route")

                ReportTransactionsScreen(transactions = transactions) {
                    editTransactionObserver.launch(it)
                }
            }
        }
    }

    @Composable
    fun ReportsPhoneNavigation(
        modifier: Modifier = Modifier,
        navController: NavHostController,
        startDestination: String
    ) {
        val context = LocalContext.current

        NavHost(
            modifier = modifier,
            navController = navController,
            startDestination = startDestination
        ) {
            composable(route = Screen.ReportsListScreen.route) {
                val reports by _viewModel.reports.collectAsStateWithLifecycle()

                ReportsScreen(
                    reports = reports,
                    onDeleteReport = { reportPresenter ->
                        _viewModel.deleteCustomReport(
                            reportPresenter,
                            context
                        )
                    },
                    onSelectReport = { reportPresenter ->
                        _viewModel.selectReport(reportPresenter)
                        navController.navigate(Screen.ReportScreen.route)
                    }
                )
            }

            composable(route = Screen.ReportScreen.route) {
                val selectedReport by _viewModel.selectedReport.collectAsStateWithLifecycle()
                if (selectedReport == EmptyReportPresenter)
                    return@composable
                val viewModel =
                    remember(selectedReport.reportType.name, selectedReport.configName) {
                        ViewModelProvider(
                            this@ReportsActivity,
                            viewModelFactory
                        )[selectedReport.reportType].apply {
                            if (!it.savedStateHandle.contains("foo")) {
                                it.savedStateHandle["foo"] = true
                                Log.d(
                                    "reports",
                                    "Screen.ReportScreen.route getting vm ${this.hashCode()}}"
                                )
                                setPresenter(
                                    presenter = selectedReport,
                                    context = this@ReportsActivity,
                                    reCreate = true,
                                    resetSelected = true
                                )
                            }
                        }
                    }
                Log.d("reports", "Screen.ReportScreen.route over ${viewModel.hashCode()}")
                viewModel.refreshIfChanged()

                ReportViewScreen(navController, viewModel)
            }

            composable(route = Screen.ReportSettingsScreen.route) {
                val selectedReport by _viewModel.selectedReport.collectAsStateWithLifecycle()
                if (selectedReport == EmptyReportPresenter)
                    return@composable
                val viewModel =
                    remember(selectedReport.reportType.name, selectedReport.configName) {
                        ViewModelProvider(
                            this@ReportsActivity,
                            viewModelFactory
                        )[selectedReport.reportType].apply {
                            setPresenter(selectedReport, this@ReportsActivity)
                        }
                    }

                ReportSettingsScreen(viewModel, database)
            }

            composable(route = Screen.ReportTransactionsScreen.route) {
                val selectedReport by _viewModel.selectedReport.collectAsStateWithLifecycle()
                if (selectedReport == EmptyReportPresenter)
                    return@composable
                val viewModel =
                    remember(selectedReport.reportType.name, selectedReport.configName) {
                        ViewModelProvider(
                            this@ReportsActivity,
                            viewModelFactory
                        )[selectedReport.reportType].apply {
                            setPresenter(selectedReport, this@ReportsActivity)
                        }
                    }

                val transactions = viewModel.getTransactionsList.collectAsLazyPagingItems()

                Log.d("report", "Screen.ReportTransactionsScreen.route")

                ReportTransactionsScreen(transactions = transactions) {
                    editTransactionObserver.launch(it)
                }
            }
        }
    }
}
