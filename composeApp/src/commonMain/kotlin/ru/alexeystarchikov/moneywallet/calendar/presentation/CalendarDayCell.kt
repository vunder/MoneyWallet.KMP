package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_swap_horiz_24
import moneywallet.composeapp.generated.resources.calendar_more
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarDayUiModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.dashedBorder
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.title
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

private val CellShape = RoundedCornerShape(12.dp)
private val CompactCellHeight = 52.dp
private val NamesCellHeight = 96.dp
private const val MAX_NAMES = 2

/** A day of the shown month; [areNamesShown]: there is room for the first payments */
@Composable
internal fun CalendarDayCell(
    date: LocalDate,
    today: LocalDate,
    day: CalendarDayUiModel?,
    isSelected: Boolean,
    areNamesShown: Boolean,
    onClick: () -> Unit
) {
    val description = dayDescription(date, today, day)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (areNamesShown) NamesCellHeight else CompactCellHeight)
            .padding(1.dp)
            .clip(CellShape)
            .then(
                if (isSelected) Modifier
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = .16f))
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CellShape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
            }
            .padding(horizontal = if (areNamesShown) 6.dp else 0.dp, vertical = 3.dp),
        horizontalAlignment = if (areNamesShown) Alignment.Start else Alignment.CenterHorizontally
    ) {
        if (areNamesShown) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DayNumber(date, isToday = date == today)
                if (day != null) DayAmount(day)
            }
            if (day != null) DayNames(day)
        } else {
            DayNumber(date, isToday = date == today)
            if (day != null) DayAmount(day)
        }
    }
}

/** A day of a month next to the shown one; it is there only to fill the week */
@Composable
internal fun CalendarOtherMonthDayCell(date: LocalDate, areNamesShown: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (areNamesShown) NamesCellHeight else CompactCellHeight)
            .clearAndSetSemantics {}
            .padding(horizontal = if (areNamesShown) 7.dp else 0.dp, vertical = 4.dp),
        contentAlignment = if (areNamesShown) Alignment.TopStart else Alignment.TopCenter
    ) {
        Box(Modifier.height(DayNumberSize), contentAlignment = Alignment.Center) {
            Text(
                text = date.day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = .38f)
            )
        }
    }
}

private val DayNumberSize = 24.dp

@Composable
private fun DayNumber(date: LocalDate, isToday: Boolean) {
    Box(
        modifier = Modifier
            .height(DayNumberSize)
            .then(
                if (isToday) Modifier
                    .defaultMinSize(minWidth = DayNumberSize)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.day.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

/** The total or the transfer icon, outlined when something is planned */
@Composable
private fun DayAmount(day: CalendarDayUiModel) {
    val color = if (day.shortTotal == null) customColors.dashboardAmountTransferColor else amountColor(day.sign)
    Box(
        modifier = Modifier
            .height(20.dp)
            .paymentMark(isPlanned = day.planned.isNotEmpty(), isOverdue = day.hasOverdue, color = color)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (day.shortTotal == null) TransferIcon()
        else Text(
            text = day.shortTotal,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun TransferIcon() = Icon(
    modifier = Modifier.size(14.dp),
    painter = painterResource(Res.drawable.baseline_swap_horiz_24),
    contentDescription = null,
    tint = customColors.dashboardAmountTransferColor
)

private val MarkRadius = 6.dp

/** Dashed outline of planned payments, tint of overdue ones; the legend has the same marks */
@Composable
internal fun Modifier.paymentMark(isPlanned: Boolean, isOverdue: Boolean, color: Color): Modifier {
    val overdueColor = customColors.dashboardAmountNegativeColor
    return when {
        isOverdue -> background(overdueColor.copy(alpha = .14f), RoundedCornerShape(MarkRadius))
            .border(1.dp, overdueColor, RoundedCornerShape(MarkRadius))

        isPlanned -> dashedBorder(color, MarkRadius)
        else -> this
    }
}

@Composable
private fun DayNames(day: CalendarDayUiModel) {
    val rows = day.planned + day.done
    rows.take(MAX_NAMES).forEach { DayText(it.row.model.title().substringAfterLast(':')) }
    if (rows.size > MAX_NAMES) DayText(stringResource(Res.string.calendar_more, rows.size - MAX_NAMES))
}

@Composable
private fun DayText(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
)
