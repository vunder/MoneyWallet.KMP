package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource

object CircleParametersDefaults {
    private val defaultCircleRadius = 12.dp

    @Composable
    fun circleParameters(
        radius: Dp = defaultCircleRadius,
        backgroundColor: Color = MaterialTheme.colorScheme.primary,
        stroke: StrokeParameters? = null,
        icon: DrawableResource? = null
    ) = CircleParameters(
        radius,
        backgroundColor,
        stroke,
        icon
    )

    @Composable
    fun circleParameters(
        radius: Dp = defaultCircleRadius,
        backgroundColor: Color = MaterialTheme.colorScheme.primary,
        stroke: StrokeParameters? = null,
        icon: ImageVector
    ) = CircleParameters(
        radius,
        backgroundColor,
        stroke,
        imageVector = icon
    )
}