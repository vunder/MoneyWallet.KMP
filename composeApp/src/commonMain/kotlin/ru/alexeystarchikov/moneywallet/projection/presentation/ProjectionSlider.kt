package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.projection_months
import moneywallet.composeapp.generated.resources.projection_years
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.projection.domain.Period

@Composable
fun ProjectionSlider(
    modifier: Modifier = Modifier,
    period: Period,
    onFactorChange: (Float) -> Unit
) {
    Column(modifier = modifier) {
        val factor = remember(period.count) {
            when (period) {
                is Period.Months -> period.count - 1f
                is Period.Years -> period.count + 10f
            }
        }
        Row {
            val text = stringResource(
                when (period) {
                    is Period.Months -> Res.string.projection_months
                    is Period.Years -> Res.string.projection_years
                }
            )
            Text(period.count.toString())
            Spacer(Modifier.size(8.dp))
            Text(text = text)
        }
        Slider(
            modifier = Modifier.widthIn(min = 200.dp),
            value = factor,
            onValueChange = onFactorChange,
            valueRange = 1f..20f,
        )
    }
}

@Preview
@Composable
private fun PreviewProjectionSliderMonths() {
    AppTheme {
        ProjectionSlider(
            period = Period.Months(10),
            onFactorChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewProjectionSliderYears() {
    AppTheme {
        ProjectionSlider(
            period = Period.Years(2),
            onFactorChange = {}
        )
    }
}