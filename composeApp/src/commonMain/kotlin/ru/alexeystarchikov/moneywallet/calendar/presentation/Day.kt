package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.now
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.math.min

private val spans: List<List<Int>> = listOf(
    // count = 1, middle point
    listOf(6),
    // count = 2, two points on the middle line
    listOf(3, 3),
    // count = 3, three on the middle line
    listOf(2, 2, 2),
    // count = 4, two by two
    listOf(
        3, 3,
        3, 3
    ),
    // count = 5, two on first line, three on second line
    listOf(
        3, 3,
        2, 2, 2
    ),
    // count = 6, two lines with three items
    listOf(
        2, 2, 2,
        2, 2, 2
    ),
    // count = 7, one on top line, three on middle line, three on bottom line
    listOf(
        6,
        2, 2, 2,
        2, 2, 2
    ),
    // count = 8, two on top line, three on middle line, three on bottom line
    listOf(
        3, 3,
        2, 2, 2,
        2, 2, 2
    ),
    // count = 9, three on each line
    listOf(
        2, 2, 2,
        2, 2, 2,
        2, 2, 2
    ),
)

@Composable
fun Day(
    day: CalendarDay,
    isSelected: Boolean,
    isToday: Boolean,
    isDayInMonth: Boolean,
    infoProvider: () -> ImmutableList<Int>,
    onClick: (CalendarDay) -> Unit
) {
    val c0 = customColors.colorAccentLight
    val c1 = customColors.amountTransferColor
    val c2 = customColors.amountPositiveColor
    val c3 = customColors.amountNegativeColor
    val c = MaterialTheme.colorScheme.primary

    val textColorActive = MaterialTheme.colorScheme.onSurface
    val textColorInactive = MaterialTheme.colorScheme.onSurface.copy(alpha = 30 / 255f)
    val selectionColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f)
    val todayColor = MaterialTheme.colorScheme.onSurface

    val density = LocalDensity.current
    var columnSize by remember { mutableStateOf(IntSize.Zero) }
    var columnDpSize by remember { mutableStateOf(DpSize.Zero) }
    var textSize by remember { mutableStateOf(IntSize.Zero) }
    var textDpSize by remember { mutableStateOf(DpSize.Zero) }
    val horizontalPadding = remember { 18.dp }
    val verticalPadding = remember { 8.dp }
    val containerSize = remember(columnSize, textSize) {
        IntSize(columnSize.width, columnSize.height - textSize.height)
    }
    val containerDpSize = remember(columnDpSize, textDpSize) {
        DpSize(columnDpSize.width, columnDpSize.height - textDpSize.height)
    }
    Column(
        modifier = Modifier
            .aspectRatio(1f)
            .onSizeChanged {
                with(density) {
                    columnDpSize = DpSize(
                        it.width.toDp() - horizontalPadding * 2,
                        it.height.toDp() - verticalPadding
                    )
                    columnSize = columnDpSize.toSize().toIntSize()
                }
            }
            .clip(CircleShape)
            .background(color = if (isSelected) selectionColor else Color.Transparent)
            .clickable(
                enabled = day.position == DayPosition.MonthDate,
                onClick = { onClick(day) }
            )
            .drawBehind {
                val radius = this.size.minDimension / 2 - 2
                if (isToday)
                    drawCircle(
                        color = todayColor,
                        radius = radius,
                        style = Stroke(width = 1.dp.toPx())
                    )
            },
//        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = verticalPadding / 2)
                .onSizeChanged {
                    textSize = it
                    with(density) {
                        textDpSize = DpSize(it.width.toDp(), it.height.toDp())
                    }
                },
            text = day.date.dayOfMonth.toString(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge.copy(color = if (isDayInMonth) textColorActive else textColorInactive)
        )
        LazyVerticalGrid(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    bottom = verticalPadding
                )
                .offset(y = (-2).dp),
            columns = GridCells.Fixed(6),
            userScrollEnabled = false,
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.Center,
        ) {
            val dayInfo = infoProvider()
            val count = min(9, dayInfo.size)
            if (count > 0) {
                val height = min(
                    containerSize.width,
                    containerSize.height
                ) / 3 - 2 // 2 pixels padding - 1 pixel padding between neighbor circles
                val sizeDp = if (containerDpSize.width > containerDpSize.height)
                    containerDpSize.height
                else
                    containerDpSize.width
                for ((i, spanSize) in spans[count - 1].withIndex()) {
                    item(
                        span = { GridItemSpan(spanSize) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.size(sizeDp / 3).drawBehind {
                                    drawPath(
                                        path = Path().apply {
                                            addOval(
                                                Rect(
                                                    center = center,
                                                    radius = height / 2f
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
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview//(widthDp = 56, heightDp = 56)
@Composable
fun DayPreview() {
    AppTheme {
        Day(
            day = CalendarDay(LocalDate.now(), DayPosition.InDate),
            isSelected = false,
            isToday = false,
            isDayInMonth = true,
            infoProvider = { persistentListOf(3, 3, 3, 3, 3, 3, 3, 3, 3) },
            onClick = {}
        )
    }
}