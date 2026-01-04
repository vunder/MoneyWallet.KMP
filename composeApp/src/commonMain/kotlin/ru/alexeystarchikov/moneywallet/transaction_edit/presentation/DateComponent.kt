package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_date_range_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DateComponent(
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
        Icon(painterResource(Res.drawable.baseline_date_range_24), null)
        Spacer(Modifier.size(2.dp))
        Text(
            text = value.value.dateText,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview
@Composable
private fun PreviewDateComponent() {
    AppTheme {
        DateComponent(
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
