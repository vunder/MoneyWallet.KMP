package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.number
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_bolt_24
import moneywallet.composeapp.generated.resources.baseline_folder_24
import moneywallet.composeapp.generated.resources.baseline_repeat_24
import moneywallet.composeapp.generated.resources.baseline_today_24
import moneywallet.composeapp.generated.resources.dashboard_missed_times
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_today
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_tomorrow
import moneywallet.composeapp.generated.resources.recurring_execute_automatically
import moneywallet.composeapp.generated.resources.schedule_repeat
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.Tag
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid

/** Color of the day in a date tile, for tests */
internal val DateTileColorKey = SemanticsPropertyKey<Color>("DateTileColor")
private var SemanticsPropertyReceiver.dateTileColor: Color by DateTileColorKey

internal val TileWidth = 52.dp
private val TileGap = 12.dp
private val RowPadding = 16.dp

/** Where texts of a row start, dividers too */
internal val ScheduleRowTextStart = RowPadding + TileWidth + TileGap

/**
 * A scheduled transaction of the schedule tab. A later repeat, which is not [NextDaysRow.isNearest], is dimmed and compact.
 * [isOverdue] rows show how late they are.
 */
@Composable
internal fun ScheduleRow(
    row: NextDaysRow,
    today: LocalDate,
    isOverdue: Boolean,
    isMonthShown: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRepeat = !row.isNearest && !isOverdue
    PaymentRow(
        row = row,
        today = today,
        isOverdue = isOverdue,
        isRepeat = isRepeat,
        onClick = onClick,
        modifier = modifier,
        overdueColor = customColors.scheduleOverdueColor
    ) {
        DateTile(row.model.date.value.date, today, isRepeat, isMonthShown)
    }
}

/** A row with the [tile] at the start: everything about the payment, or only its main fields when [isRepeat] */
@Composable
internal fun PaymentRow(
    row: NextDaysRow,
    today: LocalDate,
    isOverdue: Boolean,
    isRepeat: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    overdueColor: Color = customColors.dashboardAmountNegativeColor,
    tile: @Composable () -> Unit
) {
    val model = row.model
    val repeatText = stringResource(Res.string.schedule_repeat)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onClick)
            .semantics { if (isRepeat) stateDescription = repeatText }
            .padding(horizontal = RowPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(TileGap)
    ) {
        tile()
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = model.title(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isRepeat) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = model.amount.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isRepeat) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (isRepeat) MaterialTheme.colorScheme.onSurfaceVariant else model.amount.color,
                    maxLines = 1
                )
            }
            // A long repeat rule goes to the next line
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Details(row, today, isOverdue, overdueColor, Modifier.padding(end = 8.dp))
                RepeatRule(model)
            }
            if (!isRepeat) Extras(model)
        }
    }
}

private data class TileColors(val container: Color, val content: Color)

/** Overdue, today, and tomorrow with the day after it stand out, as in Next 7 days of the dashboard */
@Composable
private fun tileColors(daysLeft: Int): TileColors = when {
    daysLeft < 0 -> TileColors(customColors.scheduleOverdueContainerColor, customColors.scheduleOverdueColor)
    daysLeft == 0 -> TileColors(customColors.scheduleTodayContainerColor, customColors.scheduleTodayColor)
    daysLeft <= 2 -> TileColors(customColors.scheduleSoonContainerColor, customColors.scheduleSoonColor)
    else -> TileColors(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DateTile(
    date: LocalDate,
    today: LocalDate,
    isRepeat: Boolean,
    isMonthShown: Boolean
) {
    val shape = RoundedCornerShape(12.dp)
    val daysLeft = today.daysUntil(date)
    val (container, color) = tileColors(daysLeft)
    val outline = if (daysLeft <= 2) color else MaterialTheme.colorScheme.outline
    Column(
        modifier = Modifier
            .width(TileWidth)
            .semantics { dateTileColor = color }
            .then(
                if (isRepeat) Modifier.dashedBorder(outline, 12.dp)
                else Modifier.clip(shape).background(container)
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = date.day.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isRepeat) FontWeight.Normal else FontWeight.Bold,
            color = color
        )
        Text(
            text = when {
                daysLeft == 0 -> stringResource(Res.string.notifications_schedule_reminder_today)
                daysLeft == 1 -> stringResource(Res.string.notifications_schedule_reminder_tomorrow)
                isMonthShown -> currentPlatform.getShortMonthNames()[date.month.number - 1]
                else -> currentPlatform.getShortWeekNames()[date.dayOfWeek.ordinal]
            },
            style = MaterialTheme.typography.labelSmall,
            color = color,
            // "Tomorrow" is almost as wide as the tile
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 11.sp, stepSize = .5.sp),
            letterSpacing = 0.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Outline of what is not done yet */
internal fun Modifier.dashedBorder(color: Color, cornerRadius: Dp): Modifier = drawBehind {
    val stroke = 1.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(cornerRadius.toPx()),
        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
    )
}

/** How late it is, the receiver and the account */
@Composable
private fun Details(row: NextDaysRow, today: LocalDate, isOverdue: Boolean, overdueColor: Color, modifier: Modifier) {
    val late = if (isOverdue) daysLateText(row.model.date.value.date, today) else null
    val missed =
        if (row.missed > 1) stringResource(Res.string.dashboard_missed_times, row.missed) else null
    val other = listOfNotNull(row.model.receiverText(), row.model.accountText())
    if (late == null && other.isEmpty()) return
    Text(
        modifier = modifier,
        text = buildAnnotatedString {
            listOfNotNull(late, missed).forEachIndexed { index, text ->
                if (index > 0) append(" · ")
                withStyle(
                    SpanStyle(
                        color = overdueColor,
                        fontWeight = FontWeight.SemiBold
                    )
                ) { append(text) }
            }
            if (late != null && other.isNotEmpty()) append(" · ")
            append(other.joinToString(" · "))
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun RepeatRule(model: ScheduleUiModel) {
    val rule = model.repeatRule()
    if (rule.isEmpty()) {
        // A completed payment has the time instead
        if (model.date.timeText.isNotEmpty())
            Text(
                text = model.date.timeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            modifier = Modifier.size(14.dp),
            painter = painterResource(
                when {
                    model.isExecuteAutomatically -> Res.drawable.baseline_bolt_24
                    model.type == ScheduleType.Once -> Res.drawable.baseline_today_24
                    else -> Res.drawable.baseline_repeat_24
                }
            ),
            contentDescription =
                if (model.isExecuteAutomatically) stringResource(Res.string.recurring_execute_automatically) else null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = rule,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Project and memo on one line, tags below */
@Composable
private fun Extras(model: ScheduleUiModel) {
    val project = model.projectText()
    val memo = model.memo?.ifBlank { null }
    if (project != null || memo != null)
        Row(
            modifier = Modifier.padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (project != null)
                Icon(
                    modifier = Modifier.size(14.dp),
                    painter = painterResource(Res.drawable.baseline_folder_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            Text(
                text = listOfNotNull(project, memo).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    if (model.tags.isNotEmpty())
        FlowRow(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            model.tags.forEach { Tag(it) }
        }
}

private fun row(day: Int, name: String, amount: Amount, isNearest: Boolean = true) = NextDaysRow(
    ScheduleUiModel(
        id = Uuid.random(),
        date = TransactionDate(null, "$day.12", "", LocalDateTime(2026, 12, day, 0, 0)),
        amount = amount,
        categoryName = name,
        accountName = "Checking",
        otherAccountName = "Savings",
        projectName = "Home",
        tags = listOf("fixed"),
        type = ScheduleType.EveryWeek
    ),
    isNearest = isNearest
)

@Preview
@Composable
private fun PreviewScheduleRowOverdue() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ScheduleRow(
            row = row(13, "Utilities", Amount.ExpenseAmount("-$112.20", BigDecimal.ZERO)),
            today = LocalDate(2026, 12, 15),
            isOverdue = true,
            isMonthShown = false,
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewScheduleRowToday() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ScheduleRow(
            row = row(15, "Groceries", Amount.ExpenseAmount("-$120", BigDecimal.ZERO)),
            today = LocalDate(2026, 12, 15),
            isOverdue = false,
            isMonthShown = false,
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewScheduleRowNotToday() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ScheduleRow(
            row = row(16, "Groceries", Amount.ExpenseAmount("-$120", BigDecimal.ZERO)),
            today = LocalDate(2026, 11, 15),
            isOverdue = false,
            isMonthShown = true,
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewScheduleRowFuture() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ScheduleRow(
            row = row(31, "Groceries", Amount.ExpenseAmount("-$120", BigDecimal.ZERO), false),
            today = LocalDate(2026, 12, 15),
            isOverdue = false,
            isMonthShown = true,
            onClick = {}
        )
    }
}
