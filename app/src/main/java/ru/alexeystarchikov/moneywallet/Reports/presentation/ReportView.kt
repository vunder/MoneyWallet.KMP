package ru.alexeystarchikov.moneywallet.Reports.presentation

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.models.Currency

@Composable
fun ReportViewScreen(
    selectedReport: ReportPresenter,
    viewModel: CustomReportViewModel
) {
    var reportViewPresenter by remember {
        mutableStateOf(
            when {
                viewModel.hasLineView() -> ReportViewPresenter.LineChartView
                viewModel.hasBarView() -> ReportViewPresenter.BarChartView
                viewModel.hasPieView() -> ReportViewPresenter.PieChartView
                viewModel.hasListView() -> ReportViewPresenter.ListItemsView
                else -> ReportViewPresenter.LineChartView
            }
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                if (viewModel.hasLineView())
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(id = R.drawable.ic_show_chart_black_24dp),
                                contentDescription = stringResource(id = R.string.report_view_line)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_line)) },
                        selected = reportViewPresenter == ReportViewPresenter.LineChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.LineChartView }
                    )
                if (viewModel.hasBarView())
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(id = R.drawable.ic_equalizer_black_24dp),
                                contentDescription = stringResource(id = R.string.report_view_bar)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_bar)) },
                        selected = reportViewPresenter == ReportViewPresenter.BarChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.BarChartView }
                    )
                if (viewModel.hasPieView())
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(id = R.drawable.ic_pie_chart_black_24dp),
                                contentDescription = stringResource(id = R.string.report_view_pie)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_pie)) },
                        selected = reportViewPresenter == ReportViewPresenter.PieChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.PieChartView }
                    )
                if (viewModel.hasListView())
                    NavigationBarItem(
                        icon = {
                            Icon(
                                Icons.Default.List,
                                contentDescription = stringResource(id = R.string.report_view_list)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_list)) },
                        selected = reportViewPresenter == ReportViewPresenter.ListItemsView,
                        onClick = { reportViewPresenter = ReportViewPresenter.ListItemsView }
                    )
            }
        }
    ) { innerPaddings ->
        val reportCalculationProgress by viewModel.progress().collectAsStateWithLifecycle()

        Box(
            modifier = Modifier.padding(innerPaddings)
        ) {
            if (reportCalculationProgress != null) {
                Log.d("report", "progress=$reportCalculationProgress")
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    progress = (reportCalculationProgress ?: 0) / 100f
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Text(text = "class=${selectedReport.reportType.name}")
                Text(text = "name=${selectedReport.name}")
                Text(text = "config=${selectedReport.configName}")
                Spacer(modifier = Modifier.padding(16.dp))
                Text(text = "view=$reportViewPresenter")

                val reportTitle by viewModel.reportTitle().collectAsStateWithLifecycle()
                val chartItems by viewModel.chartItems().collectAsStateWithLifecycle()
                val reportCurrency by viewModel.reportCurrency()
                    .collectAsStateWithLifecycle(initialValue = Currency.UNKNOWN)

                if (reportViewPresenter == ReportViewPresenter.LineChartView)
                    ReportLineChartView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        remember { viewModel.frequency },
                        reportTitle,
                        chartItems,
                        reportCurrency
                    )

                if (reportViewPresenter == ReportViewPresenter.BarChartView)
                    ReportBarChartView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        reportTitle,
                        chartItems
                    )

                if (reportViewPresenter == ReportViewPresenter.PieChartView)
                    ReportPieChartView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        reportTitle,
                        chartItems,
                        reportCurrency
                    )
            }
        }
    }
}
