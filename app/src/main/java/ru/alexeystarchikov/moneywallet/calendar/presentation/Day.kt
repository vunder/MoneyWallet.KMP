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
import androidx.compose.ui.unit.dp
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.math.min

@Composable
fun Day(
    day: CalendarDay,
    isSelected: Boolean,
    selectedBackgroundColor: Color,
    isToday: Boolean,
    todayColor: Color,
    dayTextColor: Color,
    infoProvider: () -> PersistentList<Int>,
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
                val centers = listOf(10f, 30f, 50f)
                val offsetX = (this.size.width - 60) / 2
                val offsetY = this.size.height - 80

                val dayInfo = infoProvider()
                val count = min(9, dayInfo.size)
                for (i in 0 until count) {
                    drawPath(
                        path = Path().apply {
                            addOval(
                                Rect(
                                    center = Offset(
                                        x = centers[i % 3] + offsetX,
                                        y = centers[i / 3] + offsetY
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
            modifier = Modifier.offset(y = (-16).dp),
            text = day.date.dayOfMonth.toString(),
            color = dayTextColor
        )
    }
}
