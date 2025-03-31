package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.currentPlatform

@Composable
fun DaysOfWeekTitle() {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (weekDayText in currentPlatform.getShortWeekNames()) {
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