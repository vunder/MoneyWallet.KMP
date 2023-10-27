package ru.alexeystarchikov.moneywallet.Reports

import android.content.Context
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportsScreen
import ru.alexeystarchikov.moneywallet.application.ScreenLogger
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import javax.inject.Inject

@AndroidEntryPoint
class ComposeReportsActivity : ComponentActivity() {
    @Inject
    lateinit var screenLogger: ScreenLogger
    private val _viewModel: ReportsViewModel by viewModels()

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

        setContent {
            AppTheme {
                ScreenContent()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ScreenContent() {
        val navController = rememberNavController()
//        val selectedReport by _viewModel.selectedReport.collectAsStateWithLifecycle(initialValue = null)
        val currentBackStackEntry by navController.currentBackStackEntryFlow.collectAsStateWithLifecycle(
            initialValue = null
        )
        val currentReportName = currentBackStackEntry?.arguments?.getString("name")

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
                            currentReportName
                                ?: stringResource(id = R.string.title_activity_reports)
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (!navController.navigateUp())
                                onBackPressedDispatcher.onBackPressed()
                        }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null)
                        }
                    },
                    actions = {
                        if (!currentReportName.isNullOrBlank())
                            IconButton(onClick = { /*TODO*/ }) {
                                Icon(Icons.Default.Settings, contentDescription = null)
                            }
                    }
                )
            }
        ) { innerPadding ->
            ReportsNavigation(
                modifier = Modifier.padding(innerPadding),
                navController = navController
            )
        }
    }

    @Composable
    fun ReportsNavigation(
        modifier: Modifier = Modifier,
        navController: NavHostController,
        startDestination: String = Screen.ReportsListScreen.route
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
                        navController.navigate(
                            Screen.ReportScreen.withArgs(
                                reportPresenter.reportType.name,
                                reportPresenter.name,
                                reportPresenter.configName
                            )
                        )
                    }
                )
            }

            val reportArguments = listOf(
                navArgument("class") {
                    type = NavType.StringType
                    nullable = false
                },
                navArgument("name") {
                    type = NavType.StringType
                    nullable = false
                },
                navArgument("config") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )

            composable(
                route = Screen.ReportScreen.route + "/{class}/{name}?config={config}",
                arguments = reportArguments
            ) {
                val clazz = it.arguments?.getString("class") ?: ""
                val name = it.arguments?.getString("name") ?: ""
                val config = it.arguments?.getString("config") ?: ""
                Column {
                    Text(text = "class=$clazz")
                    Text(text = "name=$name")
                    Text(text = "config=$config")
                }
            }

            composable(
                route = Screen.ReportSettingsScreen.route + "/{class}/{name}?config={config}",
                arguments = reportArguments
            ) {}

            composable(
                route = Screen.ReportTransactionsScreen.route + "/{class}/{name}?config={config}",
                arguments = reportArguments
            ) {}
        }
    }
}
