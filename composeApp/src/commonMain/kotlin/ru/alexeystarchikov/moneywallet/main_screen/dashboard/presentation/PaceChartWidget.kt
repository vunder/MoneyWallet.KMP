package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_pace_by_day
import moneywallet.composeapp.generated.resources.dashboard_pace_by_month
import moneywallet.composeapp.generated.resources.dashboard_pace_by_weekday
import moneywallet.composeapp.generated.resources.dashboard_pace_empty
import moneywallet.composeapp.generated.resources.dashboard_pace_vs
import moneywallet.composeapp.generated.resources.dashboard_pace_vs_year
import moneywallet.composeapp.generated.resources.dashboard_pace_week
import moneywallet.composeapp.generated.resources.dashboard_widget_chart
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.isoWeekNumber
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceChart
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceUiState

private val CurrentColor = Color(0xFFC2410C)
private val PreviousColor = Color(0xFFA8A2B3)

/** Pace chart (#82): cumulative expense of the current period vs the previous one. Not shown in DAY mode. */
@Composable
internal fun PaceChartWidget(pace: PaceUiState?) {
    if (pace == null) return
    val monthNames = remember { currentPlatform.getMonthNames() }
    val weekNames = remember { currentPlatform.getShortWeekNames() }
    val currentLabel = periodLabel(pace.period, pace.currentStart, monthNames)
    val previousLabel = periodLabel(pace.period, pace.previousStart, monthNames)
    val subtitle = when (pace.period) {
        DashboardPeriod.YEAR -> stringResource(Res.string.dashboard_pace_vs_year, pace.currentStart.year, pace.previousStart.year)
        DashboardPeriod.WEEK -> stringResource(Res.string.dashboard_pace_vs, currentLabel, weekNumber(pace.previousStart).toString())
        else -> stringResource(Res.string.dashboard_pace_vs, currentLabel, previousLabel)
    }
    val markText = when (val m = pace.mark) {
        is PaceChart.Mark.DayOfMonth -> stringResource(Res.string.dashboard_pace_by_day, m.day, pace.previousAtMarkText)
        is PaceChart.Mark.Weekday -> stringResource(Res.string.dashboard_pace_by_weekday, weekNames[m.day.isoDayNumber - 1], pace.previousAtMarkText)
        is PaceChart.Mark.Month -> stringResource(Res.string.dashboard_pace_by_month, monthNames[m.month.number - 1], pace.previousAtMarkText)
    }
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-pace"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(Res.string.dashboard_widget_chart), style = MaterialTheme.typography.titleMedium)
            Text(
                modifier = Modifier.testTag("dashboard-pace-subtitle"),
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (pace.isCurrentEmpty) {
                Text(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .testTag("dashboard-pace-empty"),
                    text = stringResource(Res.string.dashboard_pace_empty, currentLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    modifier = Modifier.padding(top = 8.dp),
                    text = pace.currentTotalText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                modifier = Modifier.testTag("dashboard-pace-mark"),
                text = markText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Canvas(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val max = maxOf(pace.current.lastOrNull() ?: 0f, pace.previous.lastOrNull() ?: 0f).coerceAtLeast(1f)
                val steps = pace.bucketCount.coerceAtLeast(1)
                drawLine(PreviousColor.copy(alpha = .3f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                line(pace.previous, steps, max, Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))), PreviousColor)
                line(pace.current, steps, max, Stroke(3.dp.toPx(), cap = StrokeCap.Round), CurrentColor)
            }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!pace.isCurrentEmpty) Legend("━", CurrentColor, currentLabel)
                Legend("┅", PreviousColor, previousLabel)
            }
        }
    }
}

@Composable
private fun Legend(symbol: String, color: Color, label: String) {
    Row {
        Text(symbol, color = color, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        Text(" $label", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Month name, "week N", or the year of the period start. */
@Composable
private fun periodLabel(period: DashboardPeriod, start: LocalDate, monthNames: List<String>): String = when (period) {
    DashboardPeriod.YEAR -> start.year.toString()
    DashboardPeriod.WEEK -> stringResource(Res.string.dashboard_pace_week, weekNumber(start))
    else -> monthNames[start.month.number - 1]
}

/** ISO week of the period's middle, so a Sunday-first week gets the number of its Mon–Sat. */
private fun weekNumber(start: LocalDate) = start.plus(3, DateTimeUnit.DAY).isoWeekNumber()

private fun DrawScope.line(values: List<Float>, steps: Int, max: Float, stroke: Stroke, color: Color) {
    if (values.isEmpty()) return
    val path = Path()
    // starts at zero; bucket i ends at (i + 1) / steps of the width
    path.moveTo(0f, size.height)
    values.forEachIndexed { i, v ->
        path.lineTo(size.width * (i + 1) / steps, size.height - size.height * v / max)
    }
    drawPath(path, color, style = stroke)
}
