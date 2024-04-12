package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.util.Locale

@Composable
fun BudgetItem(
    name: String,
    balance: String,
    percent: Float,
    modifier: Modifier = Modifier
) {
    val percentText =
        remember(percent) { String.format(Locale.getDefault(), "%.2f%%", percent * 100) }
    val animatedPercent by animateFloatAsState(targetValue = percent, label = "percent")

    Row(modifier = modifier.fillMaxWidth()) {
        Text(
            modifier = Modifier.weight(.4f),
            text = name,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onBackground
        )

        Box(modifier = Modifier.weight(.3f)) {
            Row(Modifier.fillMaxWidth()) {
                Spacer(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(animatedPercent)
                        .background(customColors.amountNegativeColor)
                )
                Spacer(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1 - animatedPercent)
                        .background(customColors.amountPositiveColor)
                )
            }
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = percentText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.inverseOnSurface
            )
        }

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
        BudgetItem(name = "Some budget", balance = "$1200", percent = .34f)
    }
}
