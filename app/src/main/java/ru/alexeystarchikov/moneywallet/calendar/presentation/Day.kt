package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.time.LocalDate
import kotlin.math.min

private val Positions: List<List<Pair<Float, Float>>> = listOf(
    // count = 1, middle point
    listOf(30f to 30f),
    // count = 2, two points on the middle line
    listOf(20f to 30f, 40f to 30f),
    // count = 3, three on the middle line
    listOf(10f to 30f, 30f to 30f, 50f to 30f),
    // count = 4, two by two
    listOf(20f to 20f, 40f to 20f, 20f to 40f, 40f to 40f),
    // count = 5, two on first line, three on second line
    listOf(20f to 20f, 40f to 20f, 10f to 40f, 30f to 40f, 50f to 40f),
    // count = 6, two lines with three items
    listOf(10f to 20f, 30f to 20f, 50f to 20f, 10f to 40f, 30f to 40f, 50f to 40f),
    // count = 7, one on top line, three on middle line, three on bottom line
    listOf(30f to 10f, 10f to 30f, 30f to 30f, 50f to 30f, 10f to 50f, 30f to 50f, 50f to 50f),
    // count = 8, two on top line, three on middle line, three on bottom line
    listOf(
        20f to 10f,
        40f to 10f,
        10f to 30f,
        30f to 30f,
        50f to 30f,
        10f to 50f,
        30f to 50f,
        50f to 50f
    ),
    // count = 9, three on each line
    listOf(
        10f to 10f,
        30f to 10f,
        50f to 10f,
        10f to 30f,
        30f to 30f,
        50f to 30f,
        10f to 50f,
        30f to 50f,
        50f to 50f
    ),
)

@Composable
fun Day(
    day: CalendarDay,
    isSelected: Boolean,
    selectedBackgroundColor: Color,
    isToday: Boolean,
    todayColor: Color,
    dayTextColor: Color,
    infoProvider: () -> ImmutableList<Int>,
    onClick: (CalendarDay) -> Unit
) {
    val c0 = customColors.colorAccentLight
    val c1 = customColors.amountTransferColor
    val c2 = customColors.amountPositiveColor
    val c3 = customColors.amountNegativeColor
    val c = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(color = if (isSelected) selectedBackgroundColor else Color.Transparent)
            .clickable(
                enabled = day.position == DayPosition.MonthDate,
                onClick = { onClick(day) }
            )
            .drawBehind {
                val offsetX = (this.size.width - 60) / 2
                val offsetY = this.size.height - 80

                val dayInfo = infoProvider()
                val count = min(9, dayInfo.size)
                if (count > 0) {
                    for ((i, point) in Positions[count - 1].withIndex())
                        drawPath(
                            path = Path().apply {
                                addOval(
                                    Rect(
                                        center = Offset(
                                            x = point.first + offsetX,
                                            y = point.second + offsetY
                                        ),
                                        radius = 8f
                                    )
                                )
                            },
                            color = when (dayInfo[i]) {
                                0 -> c0
                                1 -> c1
                                2 -> c2
                                3 -> c3
                                else -> c
                            },
                            alpha = if (day.position == DayPosition.MonthDate) 1f else 0.2f
                        )
                }
//                for (i in 0 until count) {
//                    drawPath(
//                        path = Path().apply {
//                            addOval(
//                                Rect(
//                                    center = Offset(
//                                        x = centers[i % 3] + offsetX + (if (count == 5 && i > 2 || count == 8 && i > 5) 10 else 0),
//                                        y = centers[2 - i / 3] + offsetY - (if (count <= 3) 20 else if (count <= 6) 10 else 0)
//                                    ),
//                                    radius = 8f
//                                )
//                            )
//                        },
//                        color = when (dayInfo[i]) {
//                            0 -> c0
//                            1 -> c1
//                            2 -> c2
//                            3 -> c3
//                            else -> c
//                        },
//                        alpha = if (day.position == DayPosition.MonthDate) 1f else 0.2f
//                    )
//                }

                val radius = this.size.minDimension / 2 - 2
                if (isToday)
                    drawCircle(
                        color = todayColor,
                        radius = radius,
                        style = Stroke(width = 1.dp.toPx())
                    )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            modifier = Modifier.offset(y = (-12).dp),
            text = day.date.dayOfMonth.toString(),
            color = dayTextColor
        )
    }
}

@Preview(widthDp = 56, heightDp = 56)
@Composable
fun DayPreview() {
    AppTheme {
        Day(
            day = CalendarDay(LocalDate.now(), DayPosition.InDate),
            isSelected = false,
            selectedBackgroundColor = Color.Transparent,
            isToday = false,
            todayColor = Color.Transparent,
            dayTextColor = Color.Black,
            infoProvider = { persistentListOf(3, 3, 3, 3, 3, 3, 3, 3, 3) },
            onClick = {}
        )
    }
}