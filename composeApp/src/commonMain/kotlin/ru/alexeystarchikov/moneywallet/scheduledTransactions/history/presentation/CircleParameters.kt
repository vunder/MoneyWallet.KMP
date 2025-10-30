package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.DrawableResource

data class CircleParameters(
    val radius: Dp,
    val backgroundColor: Color,
    val stroke: StrokeParameters? = null,
    val icon: DrawableResource? = null,
    val imageVector: ImageVector? = null
)
