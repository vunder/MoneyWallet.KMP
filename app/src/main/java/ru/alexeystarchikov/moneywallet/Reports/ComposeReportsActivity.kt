package ru.alexeystarchikov.moneywallet.Reports

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportsScreen

@AndroidEntryPoint
class ComposeReportsActivity : ComposableActivityBase() {
    private val _viewModel: ReportsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _viewModel.initialize(this)
    }

    @Composable
    override fun ScreenContent() {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            ReportsNavigation(navController = rememberNavController())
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
                        navController.navigate(
                            Screen.ReportScreen.withArgs(
                                reportPresenter.reportType.name,
                                reportPresenter.configName
                            )
                        )
//                        mViewModel?.selectReport(reportPresenter)
                    }
                )
            }

            val reportArguments = listOf(
                navArgument("class") {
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
                route = Screen.ReportScreen.route + "/{class}?config={config}",
                arguments = reportArguments
            ) {
                val clazz = it.arguments?.getString("class") ?: ""
                val config = it.arguments?.getString("config") ?: ""
                Column {
                    Text(text = "class=$clazz")
                    Text(text = "config=$config")
                }
            }

            composable(route = Screen.ReportSettingsScreen.route + "/{class}?config={config}",
                arguments = reportArguments
            ) {}

            composable(route = Screen.ReportTransactionsScreen.route + "/{class}?config={config}",
                arguments = reportArguments
            ) {}
        }
    }
}
