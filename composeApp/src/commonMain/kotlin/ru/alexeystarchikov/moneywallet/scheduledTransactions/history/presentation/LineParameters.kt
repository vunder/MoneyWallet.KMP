package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp

data class LineParameters(
    val strokeWidth: Dp,
    val brush: Brush,
    val isDash: Boolean = false
)
