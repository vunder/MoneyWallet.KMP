package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.util.Locale
import kotlin.math.min

@Composable
fun BudgetItem(
    modifier: Modifier = Modifier,
    name: String,
    balance: String,
    percent: Float,
    onClick: () -> Unit
) {
    val percentText =
        remember(percent) { String.format(Locale.getDefault(), "%.2f%%", percent * 100) }
    val animatedPercent by animateFloatAsState(targetValue = min(percent, 1f), label = "percent")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(modifier)
    ) {
        Text(
            modifier = Modifier.weight(.4f),
            text = name,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            modifier = Modifier
                .weight(.3f)
                .drawBehind {
                    drawRect(
                        color = customColors.amountNegativeColor,
                        size = size.copy(width = size.width * animatedPercent)
                    )
                    drawRect(
                        color = customColors.amountPositiveColor,
                        topLeft = Offset(size.width * animatedPercent, 0f)
                    )
                },
            text = percentText,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.inverseOnSurface
        )

        Text(
            modifier = Modifier.weight(.3f),
            text = balance,
            maxLines = 1,
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Preview(heightDp = 20, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(heightDp = 20, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PreviewBudgetItem() {
    AppTheme {
        BudgetItem(name = "Some budget", balance = "$1200", percent = .34f, onClick = {})
    }
}
