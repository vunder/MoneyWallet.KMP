package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberSupportingPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.zip
import ru.alexeystarchikov.moneywallet.reports.application.ReportsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun ReportViewTabletScreen(
    reportsViewModel: ReportsViewModel,
    reportViewModel: ReportDetailsViewModel,
    onTransactionClick: (UUID) -> Unit,
    onGoBack: () -> Unit
) {
    val newReportDialogOpened = remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val title = reportViewModel.reportTitle.collectAsState()
                    Text(text = title.value, maxLines = 1)
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    val configurationChangeCounter by reportViewModel.configurationChangeCounter.collectAsState()

                    ReportCreationMenu(
                        enabled = configurationChangeCounter > 0,
                        onNewReportClick = { newReportDialogOpened.value = true },
                        onSaveReportClick = { reportViewModel.saveCurrentConfiguration() }
                    )
                }
            )
        }
    ) { innerPaddings ->
        if (newReportDialogOpened.value) {
            val sourceTitle by reportViewModel.reportTitle.collectAsState()
            val sourceDescription by reportViewModel.reportDescription.collectAsState()
            val reportType by reportViewModel.reportType.collectAsState()

            NewReportDialog(
                reportType = reportType,
                sourceName = sourceTitle,
                sourceDescription = sourceDescription,
                onDismissRequest = { newReportDialogOpened.value = false },
                onConfirm = {
                    newReportDialogOpened.value = false
                    reportsViewModel.addCustomReport(it)
                    reportViewModel.saveNewReport(it)
                }
            )
        }

        val navigator = rememberSupportingPaneScaffoldNavigator()

        BackHandler(navigator.canNavigateBack()) {
            navigator.navigateBack()
        }

        val currentView = rememberSaveable { mutableStateOf<ReportViewPresenter>(ReportViewPresenter.LineChartView) }

        SupportingPaneScaffold(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings),
            directive = navigator.scaffoldDirective,
            value = navigator.scaffoldValue,
            mainPane = {
                ReportViewScreen(
                    modifier = Modifier.fillMaxSize(),
                    viewModel = reportViewModel,
                    onReportTransactionsClick = {},
                    onReportViewPresenter = { currentView.value = it }
                )
            },
            supportingPane = {
                if (currentView.value == ReportViewPresenter.ListItemsView) {
                    val transactions = reportViewModel.transactions.collectAsLazyPagingItems()

                    ReportTransactionsScreen(
                        modifier = Modifier.fillMaxSize(),
                        transactions = transactions,
                        onClick = onTransactionClick
                    )
                } else {
                    val vm = hiltViewModel<ReportSettingsViewModel>()

                    LaunchedEffect(Unit) {
                        reportViewModel.configuration.zip(reportViewModel.calculator) { config, calculator ->
                            Pair(config, calculator)
                        }.zip(reportViewModel.reportType) { pair, type ->
                            vm.setConfiguration(type, pair.first, pair.second)
                        }.collect {}
                    }

                    ReportSettingsScreen(
                        modifier = Modifier.fillMaxSize(),
                        viewModel = vm
                    )
                }
            }
        )
    }
}