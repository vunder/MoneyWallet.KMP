package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object LineParametersDefaults {
    private val defaultStrokeWidth = 5.dp

    @Composable
    fun linearGradient(
        strokeWidth: Dp = defaultStrokeWidth,
        startColor: Color,
        endColor: Color,
        startY: Float = 0.0f,
        endY: Float = Float.POSITIVE_INFINITY
    ): LineParameters {
        val brush = Brush.verticalGradient(
            colors = listOf(startColor, endColor),
            startY = startY,
            endY = endY
        )
        return LineParameters(strokeWidth, brush)
    }

    @Composable
    fun solid(
        color: Color = MaterialTheme.colorScheme.primary,
        strokeWidth: Dp = defaultStrokeWidth
    ): LineParameters {
        val brush = SolidColor(value = color)
        return LineParameters(strokeWidth, brush)
    }

    @Composable
    fun dash(
        color: Color = MaterialTheme.colorScheme.primary,
        strokeWidth: Dp = defaultStrokeWidth
    ): LineParameters {
        val brush = SolidColor(value = color)
        return LineParameters(strokeWidth, brush, true)
    }
}