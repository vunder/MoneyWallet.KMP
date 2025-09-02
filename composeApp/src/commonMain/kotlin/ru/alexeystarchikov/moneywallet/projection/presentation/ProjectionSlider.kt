package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ProjectionSlider(
    modifier: Modifier = Modifier,
    value: Float,
    title: String,
    onFactorChange: (Float) -> Unit
) {
    Column(modifier = modifier) {
        Text(text = title)
        Slider(
            modifier = Modifier.widthIn(min = 200.dp),
            value = value,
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
            value = 7f,
            title = "8 months",
            onFactorChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewProjectionSliderYears() {
    AppTheme {
        ProjectionSlider(
            value = 14f,
            title = "3 years",
            onFactorChange = {}
        )
    }
}