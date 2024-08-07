package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.window.core.layout.WindowWidthSizeClass
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportItemTransaction
import ru.alexeystarchikov.moneywallet.models.Currency

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun ReportListViewContent(
    modifier: Modifier = Modifier,
    viewModel: CustomReportViewModel
) {
    val navigator = rememberListDetailPaneScaffoldNavigator<Any>(
        scaffoldDirective = PaneScaffoldDirective.Default.copy(
            maxHorizontalPartitions = if (viewModel is ReportItemTransaction && currentWindowAdaptiveInfo().windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED) 2 else 1
        )
    )
    BackHandler(navigator.canNavigateBack()) {
        navigator.navigateBack()
    }
    ListDetailPaneScaffold(
        modifier = modifier,
        directive = navigator.scaffoldDirective,
        value = navigator.scaffoldValue,
        listPane = {
            val chartItems by viewModel.chartItems().collectAsState()
            val reportCurrency by viewModel.reportCurrency()
                .collectAsState(initial = Currency.UNKNOWN)
            val totalValueText by viewModel.totalValueText().collectAsState()

            AnimatedPane {
                ReportListView(
                    modifier = Modifier.fillMaxWidth(),
                    list = chartItems,
                    reportCurrency = reportCurrency,
                    totalValueText = totalValueText,
                    onItemClick = {
                        if (viewModel is ReportItemTransaction) {
                            viewModel.setChartItem(it)
                            navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, it.Title)
                        }
                    }
                )
            }
        },
        detailPane = {
            if (viewModel !is ReportItemTransaction || navigator.currentDestination?.content == null)
                return@ListDetailPaneScaffold

            AnimatedPane {
                val title = navigator.currentDestination?.content?.toString() ?:  ""
                val transactions = viewModel.getTransactionsList.collectAsLazyPagingItems()

                ReportTransactionsScreen(
                    transactions = transactions,
                    onClick = {
                        // TODO: Edit transaction and refresh viewmodel if changed
//                    onEditTransaction
//                    if (it) {
//                        val selectedReport = _viewModel.selectedReport.value
//                        ViewModelProvider(
//                            this@ReportsActivity,
//                            viewModelFactory
//                        )[selectedReport.reportType].apply {
//                            dataChanged()
//                        }
//                    }
                    }
                )
            }
        }
    )
}