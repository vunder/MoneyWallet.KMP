package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.kizitonwose.calendar.core.daysOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DaysOfWeekTitle() {
    val daysOfWeek = remember { daysOfWeek() }

    Row(modifier = Modifier.fillMaxWidth()) {
        for (dayOfWeek in daysOfWeek) {
            val weekDayText = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                .replaceFirstChar { it.uppercaseChar() }
            Text(
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                text = weekDayText,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}