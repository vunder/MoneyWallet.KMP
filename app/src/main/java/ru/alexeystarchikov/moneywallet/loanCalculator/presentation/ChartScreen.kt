package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.m3.style.m3ChartStyle
import com.patrykandpatrick.vico.compose.style.ProvideChartStyle
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.chart.scale.AutoScaleUp
import com.patrykandpatrick.vico.core.entry.entriesOf
import com.patrykandpatrick.vico.core.entry.entryModelOf
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData
import java.time.YearMonth

@Composable
fun ChartContent(
    entries: PersistentList<LoanData>,
    modifier: Modifier = Modifier
) {
    val model = entryModelOf(
        entriesOf(*entries.map { it.amountLeft }.toTypedArray()),
        entriesOf(*entries.map { it.amount }.toTypedArray())
    )
    val horizontalAxisValueFormatter  = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
        YearMonth.now().plusMonths(value.toLong()).toString()
    }
    ProvideChartStyle(m3ChartStyle()) {
        Chart(
            chart = columnChart(),
            model = model,
            startAxis = rememberStartAxis(),
            bottomAxis = rememberBottomAxis(valueFormatter = horizontalAxisValueFormatter),
            autoScaleUp = AutoScaleUp.Full,
            modifier = modifier
        )
    }
}
