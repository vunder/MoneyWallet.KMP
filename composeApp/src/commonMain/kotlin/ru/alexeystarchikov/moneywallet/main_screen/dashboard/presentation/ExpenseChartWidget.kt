package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_chart_pace
import moneywallet.composeapp.generated.resources.dashboard_chart_window
import moneywallet.composeapp.generated.resources.dashboard_pace_by_day
import moneywallet.composeapp.generated.resources.dashboard_pace_by_month
import moneywallet.composeapp.generated.resources.dashboard_pace_by_weekday
import moneywallet.composeapp.generated.resources.dashboard_pace_empty
import moneywallet.composeapp.generated.resources.dashboard_pace_vs
import moneywallet.composeapp.generated.resources.dashboard_pace_vs_year
import moneywallet.composeapp.generated.resources.dashboard_pace_week
import moneywallet.composeapp.generated.resources.dashboard_widget_chart
import moneywallet.composeapp.generated.resources.dashboard_window_before
import moneywallet.composeapp.generated.resources.dashboard_window_month
import moneywallet.composeapp.generated.resources.dashboard_window_week
import moneywallet.composeapp.generated.resources.dashboard_window_year
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardChartMode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceChart
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.WindowUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DayChartUiState
import moneywallet.composeapp.generated.resources.dashboard_day_average
import moneywallet.composeapp.generated.resources.dashboard_day_title
import moneywallet.composeapp.generated.resources.dashboard_day_today
import moneywallet.composeapp.generated.resources.dashboard_day_today_label
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

private val CurrentColor = Color(0xFFC2410C)
private val PreviousColor = Color(0xFFA8A2B3)
private val EarlierColor = Color(0xFFF4A27A)
private val PastDayColor = Color(0xFFD6D0E0)

/**
 * Expense chart (#82, #83): Pace (cumulative current vs previous period) or rolling Window,
 * switched in the header; the choice is persisted. Not shown in DAY mode.
 */
@Composable
internal fun ExpenseChartWidget(
    pace: PaceUiState?,
    window: WindowUiState? = null,
    mode: DashboardChartMode = DashboardChartMode.PACE,
    onModeChange: (DashboardChartMode) -> Unit = {},
    day: DayChartUiState? = null
) {
    if (day != null) {
        ChartCard {
            Text(stringResource(Res.string.dashboard_widget_chart), style = MaterialTheme.typography.titleMedium)
            DayContent(day)
        }
        return
    }
    val hasContent = when (mode) {
        DashboardChartMode.PACE -> pace != null
        DashboardChartMode.WINDOW -> window != null
    }
    if (!hasContent) return
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-pace"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.dashboard_widget_chart),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                ModeSwitch(mode, onModeChange)
            }
            when (mode) {
                DashboardChartMode.PACE -> PaceContent(pace!!)
                DashboardChartMode.WINDOW -> WindowContent(window!!)
            }
        }
    }
}

@Composable
private fun ChartCard(content: @Composable () -> Unit) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-pace"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

/** Day chart (#84): 14 daily bars (today highlighted) with a dashed average of the 13 previous days. */
@Composable
private fun DayContent(day: DayChartUiState) {
    Column {
        Text(
            text = stringResource(Res.string.dashboard_day_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                modifier = Modifier.testTag("dashboard-day-today"),
                text = stringResource(Res.string.dashboard_day_today, day.todayText),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                modifier = Modifier.padding(start = 8.dp).testTag("dashboard-day-average"),
                text = "· " + stringResource(Res.string.dashboard_day_average, day.averageText),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val averageColor = MaterialTheme.colorScheme.primary
        Canvas(
            Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .height(120.dp)
                .testTag("dashboard-day-bars")
        ) {
            val max = maxOf(day.bars.maxOrNull() ?: 0f, day.average).coerceAtLeast(1f)
            val slot = size.width / day.bars.size.coerceAtLeast(1)
            val gap = (slot * .2f).coerceAtMost(6.dp.toPx())
            day.bars.forEachIndexed { i, v ->
                val h = (size.height * v / max).coerceAtLeast(if (v > 0f) 1.dp.toPx() else 0f)
                drawRoundRect(
                    color = if (i == day.bars.lastIndex) CurrentColor else PastDayColor,
                    topLeft = Offset(i * slot + gap / 2, size.height - h),
                    size = Size(slot - gap, h),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
            drawLine(PreviousColor.copy(alpha = .3f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            if (day.average > 0f) {
                val y = size.height - size.height * day.average / max
                drawLine(averageColor, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            val small = MaterialTheme.typography.bodySmall
            Text("${day.start.day}.${day.start.month.number.pad()}", style = small, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(stringResource(Res.string.dashboard_day_today_label), style = small, color = CurrentColor, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ModeSwitch(mode: DashboardChartMode, onModeChange: (DashboardChartMode) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp)
    ) {
        listOf(
            DashboardChartMode.PACE to Res.string.dashboard_chart_pace,
            DashboardChartMode.WINDOW to Res.string.dashboard_chart_window
        ).forEach { (m, label) ->
            val selected = m == mode
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .then(if (selected) Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest) else Modifier)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onModeChange(m) })
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("dashboard-chart-mode-${m.name}")
            )
        }
    }
}

@Composable
private fun PaceContent(pace: PaceUiState) {
    val monthNames = remember { currentPlatform.getMonthNames() }
    val weekNames = remember { currentPlatform.getWeekNames() }
    val currentLabel = periodLabel(pace.period, pace.currentStart, monthNames)
    val previousLabel = periodLabel(pace.period, pace.previousStart, monthNames)
    val subtitle = when (pace.period) {
        DashboardPeriod.YEAR -> stringResource(
            Res.string.dashboard_pace_vs_year,
            pace.currentStart.year,
            pace.previousStart.year
        )

        DashboardPeriod.WEEK -> stringResource(
            Res.string.dashboard_pace_vs,
            currentLabel,
            weekNumber(pace.previousStart).toString()
        )

        else -> stringResource(Res.string.dashboard_pace_vs, currentLabel, previousLabel)
    }
    val markText = when (val m = pace.mark) {
        is PaceChart.Mark.DayOfMonth -> stringResource(
            Res.string.dashboard_pace_by_day,
            m.day,
            pace.previousAtMarkText
        )

        is PaceChart.Mark.Weekday -> stringResource(
            Res.string.dashboard_pace_by_weekday,
            weekNames[m.day.isoDayNumber - 1],
            pace.previousAtMarkText
        )

        is PaceChart.Mark.Month -> stringResource(
            Res.string.dashboard_pace_by_month,
            monthNames[m.month.number - 1],
            pace.previousAtMarkText
        )
    }
    Column {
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
            val max = maxOf(
                pace.current.lastOrNull() ?: 0f,
                pace.previous.lastOrNull() ?: 0f
            ).coerceAtLeast(1f)
            val steps = pace.bucketCount.coerceAtLeast(1)
            drawLine(
                PreviousColor.copy(alpha = .3f),
                Offset(0f, size.height),
                Offset(size.width, size.height),
                1.dp.toPx()
            )
            line(
                pace.previous,
                steps,
                max,
                Stroke(
                    2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                ),
                PreviousColor
            )
            line(pace.current, steps, max, Stroke(3.dp.toPx(), cap = StrokeCap.Round), CurrentColor)
        }
        Row(
            Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!pace.isCurrentEmpty) Legend("━", CurrentColor, currentLabel)
            Legend("┅", PreviousColor, previousLabel)
        }
    }
}

@Composable
private fun WindowContent(window: WindowUiState) {
    val monthNames = remember { currentPlatform.getMonthNames() }
    val title = when (window.period) {
        DashboardPeriod.WEEK -> Res.string.dashboard_window_week
        DashboardPeriod.YEAR -> Res.string.dashboard_window_year
        else -> Res.string.dashboard_window_month
    }
    val byMonth = window.period == DashboardPeriod.YEAR
    fun label(d: LocalDate) =
        if (byMonth) "${d.month.number.pad()}.${d.year}" else "${d.day}.${d.month.number.pad()}"
    Column {
        Text(
            modifier = Modifier.testTag("dashboard-window-subtitle"),
            text = stringResource(title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            modifier = Modifier.padding(top = 8.dp).testTag("dashboard-window-total"),
            text = window.totalText,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${label(window.start)} – ${label(window.end)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .height(120.dp)
                .testTag("dashboard-window-bars")
        ) {
            val max = (window.bars.maxOrNull() ?: 0f).coerceAtLeast(1f)
            val n = window.bars.size.coerceAtLeast(1)
            val slot = size.width / n
            val gap = (slot * .2f).coerceAtMost(4.dp.toPx())
            window.bars.forEachIndexed { i, v ->
                val h = (size.height * v / max).coerceAtLeast(if (v > 0f) 1.dp.toPx() else 0f)
                drawRoundRect(
                    color = if (i >= window.currentFrom) CurrentColor else EarlierColor,
                    topLeft = Offset(i * slot + gap / 2, size.height - h),
                    size = Size(slot - gap, h),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
            drawLine(
                PreviousColor.copy(alpha = .3f),
                Offset(0f, size.height),
                Offset(size.width, size.height),
                1.dp.toPx()
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            val small = MaterialTheme.typography.bodySmall
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            Text(label(window.start), style = small, color = muted, modifier = Modifier.weight(1f))
            if (window.currentFrom in 1 until window.bars.size) {
                Text(
                    label(window.currentStart),
                    style = small,
                    color = muted,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
            Text(
                label(window.end),
                style = small,
                color = muted,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End
            )
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend("■", CurrentColor, periodLabel(window.period, window.currentStart, monthNames))
            if (window.currentFrom > 0) Legend(
                "■",
                EarlierColor,
                stringResource(Res.string.dashboard_window_before)
            )
        }
    }
}

private fun Int.pad() = toString().padStart(2, '0')

@Composable
private fun Legend(symbol: String, color: Color, label: String) {
    Row {
        Text(
            symbol,
            color = color,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            " $label",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Month name, "week N", or the year of the period start. */
@Composable
private fun periodLabel(
    period: DashboardPeriod,
    start: LocalDate,
    monthNames: List<String>
): String = when (period) {
    DashboardPeriod.YEAR -> start.year.toString()
    DashboardPeriod.WEEK -> stringResource(Res.string.dashboard_pace_week, weekNumber(start))
    else -> monthNames[start.month.number - 1]
}

private fun weekNumber(start: LocalDate) = PaceChart.weekNumber(start)

private fun DrawScope.line(
    values: List<Float>,
    steps: Int,
    max: Float,
    stroke: Stroke,
    color: Color
) {
    if (values.isEmpty()) return
    val path = Path()
    // starts at zero; bucket i ends at (i + 1) / steps of the width
    path.moveTo(0f, size.height)
    values.forEachIndexed { i, v ->
        path.lineTo(size.width * (i + 1) / steps, size.height - size.height * v / max)
    }
    drawPath(path, color, style = stroke)
}

@Preview
@Composable
private fun PreviewModeSwitch() {
    AppTheme {
        ModeSwitch(
            mode = DashboardChartMode.WINDOW,
            onModeChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewPaceContent() {
    AppTheme {
        PaceContent(
            pace = PaceUiState(
                period = DashboardPeriod.MONTH,
                currentStart = LocalDate(2026, 6, 1),
                previousStart = LocalDate(2026, 5, 1),
                current = PreviewCurrent,
                previous = PreviewPrevious,
                bucketCount = 30,
                mark = PaceChart.Mark.DayOfMonth(14),
                currentTotalText = "-12 450 Kč",
                previousAtMarkText = "-10 120 Kč"
            )
        )
    }
}

@Preview
@Composable
private fun PreviewWindowContent() {
    AppTheme {
        WindowContent(
            window = WindowUiState(
                period = DashboardPeriod.MONTH,
                start = LocalDate(2026, 5, 16),
                end = LocalDate(2026, 6, 14),
                bars = PreviewBars,
                currentFrom = 16,
                currentStart = LocalDate(2026, 6, 1),
                totalText = "-24 960 Kč"
            )
        )
    }
}

@Preview
@Composable
private fun PreviewLegend() {
    AppTheme {
        Legend("$", Color.Red, "US Dollar")
    }
}

@Preview
@Composable
private fun PreviewExpenseChartWidgetPace() {
    AppTheme {
        ExpenseChartWidget(
            pace = PaceUiState(
                period = DashboardPeriod.MONTH,
                currentStart = LocalDate(2026, 6, 1),
                previousStart = LocalDate(2026, 5, 1),
                current = PreviewCurrent,
                previous = PreviewPrevious,
                bucketCount = 30,
                mark = PaceChart.Mark.DayOfMonth(14),
                currentTotalText = "-12 450 Kč",
                previousAtMarkText = "-10 120 Kč"
            ),
            window = null,
            mode = DashboardChartMode.PACE,
            onModeChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewExpenseChartWidgetWindow() {
    AppTheme {
        ExpenseChartWidget(
            pace = null,
            window = WindowUiState(
                period = DashboardPeriod.MONTH,
                start = LocalDate(2026, 5, 16),
                end = LocalDate(2026, 6, 14),
                bars = PreviewBars,
                currentFrom = 16,
                currentStart = LocalDate(2026, 6, 1),
                totalText = "-24 960 Kč"
            ),
            mode = DashboardChartMode.WINDOW,
            onModeChange = {}
        )
    }
}

private val PreviewCurrent = persistentListOf(320f, 1450f, 1890f, 2210f, 4870f, 5120f, 5340f, 6980f, 7410f, 8125f, 9960f, 10340f, 10790f, 12450f)
private val PreviewPrevious = persistentListOf(540f, 980f, 2310f, 2650f, 3120f, 4890f, 5230f, 5600f, 6420f, 7880f, 8150f, 8600f, 9340f, 10120f, 11870f, 12240f, 12510f, 13980f, 14350f, 15020f, 16710f, 17090f, 17460f, 18300f, 19850f, 20180f, 20640f, 21420f, 22950f, 23310f)
private val PreviewBars = persistentListOf(420f, 0f, 1350f, 280f, 640f, 2100f, 0f, 190f, 760f, 330f, 0f, 1480f, 560f, 2890f, 410f, 0f, 870f, 250f, 1120f, 390f, 0f, 3150f, 670f, 220f, 940f, 0f, 1760f, 480f, 310f, 1270f)


@Preview
@Composable
private fun PreviewDayContent() {
    AppTheme {
        DayContent(
            DayChartUiState(
                start = LocalDate(2026, 6, 1),
                bars = persistentListOf(640f, 0f, 1350f, 280f, 1920f, 960f, 0f, 430f, 4150f, 170f, 640f, 0f, 1350f, 2710f),
                average = 887f,
                todayText = "-2 710 Kč",
                averageText = "-887 Kč"
            )
        )
    }
}
