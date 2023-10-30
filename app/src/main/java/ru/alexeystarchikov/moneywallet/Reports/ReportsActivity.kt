package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.preference.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.presentation.NewReportDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportSettingsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportTransactionsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportViewScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportsScreen
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.application.ScreenLogger
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class ReportsActivity : ComponentActivity() {
    @Inject
    lateinit var screenLogger: ScreenLogger

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    private val _viewModel: ReportsViewModel by viewModels()
    private lateinit var _dateFormat: SimpleDateFormat
    private val _timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private var _showTime = false

    class TransactionEditActivityContract : ActivityResultContract<UUID, Any>() {
        override fun createIntent(context: Context, input: UUID): Intent =
            TransactionActivity.newIntent(context, input)

        override fun parseResult(resultCode: Int, intent: Intent?): Any = true
    }

    private val editTransactionObserver =
        registerForActivityResult(TransactionEditActivityContract()) { }

    override fun onStart() {
        super.onStart()
        screenLogger.pageStart(this.javaClass.simpleName, this.javaClass.name)
    }

    override fun onStop() {
        super.onStop()
        screenLogger.pageEnd(this.javaClass.simpleName)
    }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(
            AppLanguageHelper.changeLanguage(
                newBase ?: this.applicationContext
            )
        )
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _viewModel.initialize(this)

        _dateFormat = SimpleDateFormat(
            PreferencesHelper.getTransactionDateFormat(this),
            Locale.getDefault()
        )
        _showTime = PreferenceManager.getDefaultSharedPreferences(this)
            .getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)

        val widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            ReportWidgetConfigureActivity.load(this, widgetId)
                ?.let { presenter ->
                    val reports = _viewModel.reports.value
                    reports
                        .firstOrNull { p -> p.reportType == presenter.reportType && p.configName == presenter.configName }
                        ?.let { p -> _viewModel.selectReport(p) }
                }
        }
        val route = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID)
            Screen.ReportScreen.route
        else
            Screen.ReportsListScreen.route

        setContent {
            AppTheme {
                ScreenContent(route)
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ScreenContent(startDestination: String) {
        val navController = rememberNavController()
        val selectedReport by _viewModel.selectedReport.collectAsStateWithLifecycle()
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
        val localContext = LocalContext.current

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    colors = topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Text(
                            if (isReportList)
                                stringResource(id = R.string.title_activity_reports)
                            else
                                selectedReport.name
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (!navController.popBackStack())
                                onBackPressedDispatcher.onBackPressed()
                        }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null)
                        }
                    },
                    actions = {
                        if (isReport)
                            IconButton(onClick = { navController.navigate(Screen.ReportSettingsScreen.route) }) {
                                Icon(Icons.Default.Settings, contentDescription = null)
                            }
                        else if (isReportSettings) {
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

                            var menuExpanded by remember { mutableStateOf(false) }
                            val configurationChanged by viewModel.configurationChange.collectAsStateWithLifecycle()
                            var newReportDialogOpened by remember { mutableStateOf(false) }

                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = null)
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                properties = PopupProperties(dismissOnBackPress = true)
                            ) {
                                DropdownMenuItem(
                                    enabled = configurationChanged,
                                    text = {
                                        Text(
                                            text = stringResource(R.string.report_settings_save_new_report),
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        newReportDialogOpened = true
                                    }
                                )
                                DropdownMenuItem(
                                    enabled = configurationChanged,
                                    text = {
                                        Text(
                                            text = stringResource(R.string.report_settings_replace_existing_report),
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.saveCurrentConfiguration(localContext)
                                    }
                                )
                            }

                            if (newReportDialogOpened) {
                                NewReportDialog(
                                    presenter = selectedReport,
                                    onDismissRequest = { newReportDialogOpened = false },
                                    onConfirm = {
                                        newReportDialogOpened = false
                                        viewModel.saveNewReport(localContext, it)
                                        _viewModel.addCustomReport(it, localContext)
                                    }
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            ReportsNavigation(
                modifier = Modifier.padding(innerPadding),
                navController = navController,
                startDestination = startDestination
            )
        }
    }

    @Composable
    fun ReportsNavigation(
        modifier: Modifier = Modifier,
        navController: NavHostController,
        startDestination: String
    ) {
        val context = LocalContext.current
        val selectedReport by _viewModel.selectedReport.collectAsStateWithLifecycle()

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
                val viewModel =
                    remember(selectedReport.reportType.name, selectedReport.configName) {
                        ViewModelProvider(
                            this@ReportsActivity,
                            viewModelFactory
                        )[selectedReport.reportType].apply {
                            setPresenter(selectedReport, this@ReportsActivity)
                        }
                    }

                val transactions by viewModel.getTransactionsList().collectAsState(emptyList())

                Log.d("report", "Screen.ReportTransactionsScreen.route")

                ReportTransactionsScreen(
                    transactions = transactions,
                    formatDate = { date -> _dateFormat.format(date) },
                    showTime = _showTime,
                    formatTime = { time -> _timeFormat.format(time) }
                ) { editTransactionObserver.launch(it) }
            }
        }
    }
}
