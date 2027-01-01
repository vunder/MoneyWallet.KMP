package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.kizitonwose.calendar.core.daysOfWeek
import kotlinx.datetime.DayOfWeek
import ru.alexeystarchikov.moneywallet.currentPlatform

@Composable
fun DaysOfWeekTitle(
    firstDayOfWeek: DayOfWeek,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center
) {
    // Monday-first regardless of the locale
    val weekNames = currentPlatform.getShortWeekNames()
    Row(modifier = modifier) {
        for (dayOfWeek in daysOfWeek(firstDayOfWeek)) {
            Text(
                modifier = Modifier.weight(1f),
                textAlign = textAlign,
                text = weekNames[dayOfWeek.ordinal],
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}