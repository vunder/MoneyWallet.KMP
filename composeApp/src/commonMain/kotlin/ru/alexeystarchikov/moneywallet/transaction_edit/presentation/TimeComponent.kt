package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun TimeComponent(
    value: State<TransactionDate>,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme.onSurface
    val clickModifier = remember { Modifier.clickable { onClick() } }
    Row(
        modifier = Modifier
            .focusable(true)
            .then(clickModifier)
            .drawBehind {
                this.drawLine(
                    c,
                    Offset(0f, drawContext.size.height),
                    Offset(drawContext.size.width, drawContext.size.height),
                    strokeWidth = 2.5f
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.DateRange, null)
        Spacer(Modifier.size(2.dp))
        Text(
            text = value.value.timeText,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

//@PreviewLightDark
@Preview
@Composable
private fun PreviewTimeComponent() {
    AppTheme {
        TimeComponent(
            value = remember {
                mutableStateOf(
                    TransactionDate.Unknown.copy(
                        dateText = "29.05.2024",
                        timeText = "18:55"
                    )
                )
            },
            onClick = {}
        )
    }
}